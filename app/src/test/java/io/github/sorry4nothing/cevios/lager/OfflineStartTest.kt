package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.AesGcmSealer
import io.github.sorry4nothing.cevios.ui.Area
import io.github.sorry4nothing.cevios.ui.Destination
import io.github.sorry4nothing.cevios.ui.NavMemory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

/** F-45: Der Kaltstart ohne Netz öffnet das zuletzt benutzte Lager aus dem verschlüsselten Speicher. */
class OfflineStartTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)
    @get:Rule val folder = TemporaryFolder()

    private lateinit var dir: File
    private lateinit var cache: CampCache
    private lateinit var start: OfflineStart

    @Before
    fun setUp() {
        dir = folder.newFolder("lagercache")
        val key = KeyGenerator.getInstance("AES").apply { init(256) }.generateKey()
        cache = CampCache(dir, AesGcmSealer { key })
        start = OfflineStart(cache)
    }

    private fun camp(id: String, status: String = "aktiv") = Camp(id, "Sommerlager", "2027-07-10", "2027-07-24", null, status, "team")

    private fun person(child: Boolean = false) = Profile(id = "p-1", name = "Mara Test", ceviName = "Funke", phone = "079 000 00 00")

    private fun memory(id: String?) = NavMemory(Area.CAMP, Destination.START, id)

    @Test
    fun withoutAStoredPersonThereIsNoOfflineStart() {
        cache.applyList(listOf(camp(CAMP_A)))
        assertNull(start.entry(memory(CAMP_A)))
    }

    @Test
    fun theLastUsedCampOpensWithTheStoredPerson() {
        cache.applyList(listOf(camp(CAMP_A), camp(CAMP_B)))
        start.remember(CAMP_A, person())
        start.remember(CAMP_B, person())
        val entry = start.entry(memory(CAMP_B))
        assertNotNull(entry)
        assertEquals(CAMP_B, entry!!.campId)
        assertEquals("p-1", entry.profile.id)
        assertEquals("Mara Test", entry.profile.name)
    }

    @Test
    fun withoutARememberedCampTheFirstOpenCampWithAPersonOpens() {
        cache.applyList(listOf(camp(CAMP_A), camp(CAMP_B)))
        start.remember(CAMP_B, person())
        assertEquals(CAMP_B, start.entry(NavMemory())!!.campId)
    }

    @Test
    fun onlyTheIdAndTheNameAreStored() {
        cache.applyList(listOf(camp(CAMP_A)))
        start.remember(CAMP_A, person())
        val entry = start.entry(memory(CAMP_A))!!
        assertNull(entry.profile.phone)
        assertTrue(entry.profile.children.isEmpty())
        assertTrue(entry.profile.roles.isEmpty())
        // Auch auf dem Gerät: verschlüsselt, nichts davon im Klartext.
        val raw = dir.walkTopDown().filter { it.isFile }.joinToString("") { it.readBytes().toString(Charsets.ISO_8859_1) }
        assertFalse(raw.contains("Mara"))
        assertFalse(raw.contains("079"))
    }

    @Test
    fun aCampThatIsNoLongerOpenTakesThePersonWithIt() {
        cache.applyList(listOf(camp(CAMP_A)))
        start.remember(CAMP_A, person())
        // Das Lager ist abgeschlossen: Zwischenspeicher und Person gehen weg.
        cache.applyList(listOf(camp(CAMP_A, "abgeschlossen")))
        assertNull(start.entry(memory(CAMP_A)))
    }

    @Test
    fun signingOutClearsThePerson() {
        cache.applyList(listOf(camp(CAMP_A)))
        start.remember(CAMP_A, person())
        cache.clear()
        assertNull(start.entry(memory(CAMP_A)))
    }

    @Test
    fun aChildAccountIsNeverStored() {
        cache.applyList(listOf(camp(CAMP_A)))
        val child = person().copy(child = io.github.sorry4nothing.cevios.child.ChildAccount("k-1", "s-1", true, "lesen"))
        start.remember(CAMP_A, child)
        assertNull(start.entry(memory(CAMP_A)))
    }

    @Test
    fun withoutACacheThereIsNoOfflineStart() {
        assertNull(OfflineStart(null).entry(memory(CAMP_A)))
    }
}
