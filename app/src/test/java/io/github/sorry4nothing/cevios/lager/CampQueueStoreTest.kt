package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.net.AesGcmSealer
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.rules.Timeout
import java.io.File
import java.util.concurrent.TimeUnit
import javax.crypto.KeyGenerator

private const val CAMP_A = "11111111-1111-4111-8111-111111111111"
private const val CAMP_B = "22222222-2222-4222-8222-222222222222"

/** F-45: Die Warteschlange liegt verschlüsselt auf dem Gerät, überlebt das Schliessen der App und geht mit dem Lager weg. */
class CampQueueStoreTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)
    @get:Rule val folder = TemporaryFolder()

    private lateinit var dir: File
    private lateinit var cache: CampCache

    @Before
    fun setUp() {
        dir = folder.newFolder("lagercache")
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        cache = CampCache(dir, AesGcmSealer { key })
    }

    private fun files(): List<File> = dir.walkTopDown().filter { it.isFile }.toList()

    private fun change(id: String, state: ChangeState = ChangeState.WAITING) = QueuedChange(
        clientOpId = id, type = "aufgabe.status",
        payload = buildJsonObject { put("id", "t-1"); put("version", 3); put("status", "erledigt") },
        summary = "Aufgabe «Zelte trocknen» erledigt", createdAt = 1_000L, state = state,
    )

    @Test
    fun waitingChangesSurviveARestart() {
        CampQueueStore(cache).save(CAMP_A, listOf(change("op-1"), change("op-2", ChangeState.REJECTED)))
        // Ein neuer Speicher ohne Arbeitsspeicher: so liest die App nach dem Schliessen.
        val restarted = CampQueueStore(cache).load(CAMP_A)
        assertEquals(listOf(change("op-1"), change("op-2", ChangeState.REJECTED)), restarted)
    }

    @Test
    fun conflictsKeepTheirCurrentStateAcrossARestart() {
        val conflict = change("op-1", ChangeState.CONFLICT).copy(
            code = "VERSION_KONFLIKT", current = buildJsonObject { put("version", 5) }, differing = listOf("status"), fieldLabels = mapOf("status" to "Status"),
        )
        CampQueueStore(cache).save(CAMP_A, listOf(conflict))
        assertEquals(listOf(conflict), CampQueueStore(cache).load(CAMP_A))
    }

    @Test
    fun sentChangesAreNotKeptOnTheDevice() {
        CampQueueStore(cache).save(CAMP_A, listOf(change("op-1", ChangeState.SENT)))
        assertTrue(files().isEmpty())
        CampQueueStore(cache).save(CAMP_A, listOf(change("op-1", ChangeState.SENT), change("op-2")))
        assertEquals(listOf("op-2"), CampQueueStore(cache).load(CAMP_A).map { it.clientOpId })
    }

    @Test
    fun theFileOnTheDeviceIsEncrypted() {
        CampQueueStore(cache).save(CAMP_A, listOf(change("op-1")))
        val raw = files().single().readBytes().toString(Charsets.ISO_8859_1)
        assertFalse(raw.contains("Zelte"))
        assertFalse(raw.contains("erledigt"))
        assertFalse(raw.contains("op-1"))
    }

    @Test
    fun nothingWaitingLeavesNothingOnTheDevice() {
        val store = CampQueueStore(cache)
        store.save(CAMP_A, listOf(change("op-1")))
        assertEquals(1, files().size)
        store.save(CAMP_A, emptyList())
        assertTrue(files().isEmpty())
    }

    @Test
    fun clearAndDeleteCampRemoveTheQueue() {
        val store = CampQueueStore(cache)
        store.save(CAMP_A, listOf(change("op-1")))
        store.save(CAMP_B, listOf(change("op-2")))
        store.clear(CAMP_A)
        assertEquals(1, files().size)
        assertTrue(CampQueueStore(cache).load(CAMP_A).isEmpty())
        // Lager gelöscht oder Zugriff entzogen: Der Zwischenspeicher räumt den ganzen Ordner.
        cache.deleteCamp(CAMP_B)
        assertTrue(CampQueueStore(cache).load(CAMP_B).isEmpty())
    }

    @Test
    fun aCampThatIsNoLongerOpenLosesItsQueueAndIsNeverWrittenAgain() {
        val store = CampQueueStore(cache)
        store.save(CAMP_A, listOf(change("op-1")))
        store.save(CAMP_B, listOf(change("op-2")))
        // Die frische Lagerliste kennt nur noch Lager B (A ist abgeschlossen oder weg).
        store.retainOnly(setOf(CAMP_B))
        assertEquals(1, files().size)
        assertTrue(CampQueueStore(cache).load(CAMP_A).isEmpty())
        // Eine abgelehnte Änderung bleibt im Arbeitsspeicher sichtbar, kommt aber nie wieder auf das Gerät.
        store.save(CAMP_A, listOf(change("op-1", ChangeState.REJECTED)))
        assertEquals(1, files().size)
        assertEquals(1, store.load(CAMP_A).size)
        assertEquals(listOf("op-2"), CampQueueStore(cache).load(CAMP_B).map { it.clientOpId })
    }

    @Test
    fun aBrokenFileIsAnEmptyQueueAndGetsDeleted() {
        cache.storeLocal(CAMP_A, "warteschlange", "das ist kein json")
        assertTrue(CampQueueStore(cache).load(CAMP_A).isEmpty())
        assertNull(cache.loadLocal(CAMP_A, "warteschlange"))
    }

    @Test
    fun aFileFromAnotherCampIsNotOpened() {
        CampQueueStore(cache).save(CAMP_A, listOf(change("op-1")))
        // Die Datei von A unter dem Namen von B: Die Verschlüsselung bindet sie an ihren Ort.
        val source = files().single()
        val target = File(File(dir, CAMP_B), source.name).also { it.parentFile.mkdirs() }
        source.copyTo(target)
        assertTrue(CampQueueStore(cache).load(CAMP_B).isEmpty())
    }

    @Test
    fun aRestartedQueueSendsTheSameOperationIdAgain() {
        // Die Antwort ging verloren, die App wurde geschlossen: Nach dem Neustart geht dieselbe `clientOpId` hinaus, der Server schreibt nur einmal.
        val ids = mutableListOf<String>()
        var offline = true
        val api = QueueSender { _, ops ->
            ids += ops.map { it.clientOpId }
            if (offline) ApiResult.Failure(ApiError.NETWORK)
            else ApiResult.Ok(QueueResponse(ops.map { QueueResult(it.clientOpId, "ok") }))
        }
        val first = OfflineQueue(CAMP_A, CampQueueStore(cache), api, newId = { "op-1" })
        first.enqueue("aufgabe.status", buildJsonObject { put("id", "t-1") }, "Aufgabe erledigt")
        runBlocking { first.flush() }
        assertEquals(1, first.state.value.waiting)

        val second = OfflineQueue(CAMP_A, CampQueueStore(cache), api, newId = { "op-2" })
        assertEquals(1, second.state.value.waiting)
        offline = false
        runBlocking { second.flush() }
        assertEquals(listOf("op-1", "op-1"), ids)
        assertEquals(ChangeState.SENT, second.state.value.changes.single().state)
        // Angekommen: Auf dem Gerät liegt nichts mehr.
        assertTrue(CampQueueStore(cache).load(CAMP_A).isEmpty())
    }

    @Test
    fun aGoneCampIsNotRetriedForever() {
        var calls = 0
        val api = QueueSender { _, _ ->
            calls++
            ApiResult.Failure(ApiError.NOT_FOUND)
        }
        val queue = OfflineQueue(CAMP_A, CampQueueStore(cache), api)
        queue.enqueue("aufgabe.status", buildJsonObject { put("id", "t-1") }, "Aufgabe erledigt")
        runBlocking { queue.flush(); queue.flush() }
        assertEquals(1, calls)
        assertEquals(ChangeState.REJECTED, queue.state.value.changes.single().state)
    }
}
