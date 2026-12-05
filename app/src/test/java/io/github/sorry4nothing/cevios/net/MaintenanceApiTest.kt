package io.github.sorry4nothing.cevios.net

import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.Instant
import java.util.concurrent.TimeUnit

private class NoStorage : SessionStorage {
    override fun read(): String? = null
    override fun write(value: String?) = Unit
}

/** SYS10: Die Wartung (503) nennt Text und Ende; den Bereich schliesst die App aus der Route. */
class MaintenanceApiTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private lateinit var server: MockWebServer

    @Before
    fun start() {
        server = MockWebServer().apply { start() }
    }

    @After
    fun stop() = server.close()

    private fun client() = ApiClient(server.url("/").toString(), ApiClient.httpClient(NoStorage(), "1.2.3"))

    private fun maintenance(body: String) =
        MockResponse.Builder().code(503).body(body).addHeader("Content-Type", "application/json").build()

    @Test
    fun hintEndAndAreaComeFromBodyAndRoute() {
        server.enqueue(maintenance("""{"code":"IN_WARTUNG","message":"x","hinweis":"  Der Chat wird aktualisiert.  ","ende":"2026-12-05T21:00:00Z"}"""))
        val api = client()
        val failure = runBlocking { api.get<Unit>("/api/v1/chats") } as ApiResult.Failure
        assertEquals(ApiError.MAINTENANCE, failure.error)
        assertEquals(Maintenance(MaintenanceArea.CHAT, "Der Chat wird aktualisiert.", Instant.parse("2026-12-05T21:00:00Z")), failure.maintenance)
        assertEquals(failure.maintenance, api.maintenance.value)
    }

    @Test
    fun emptyHintAndNoEndStayEmpty() {
        server.enqueue(maintenance("""{"code":"IN_WARTUNG","message":"x","hinweis":"  ","ende":null}"""))
        val failure = runBlocking { client().get<Unit>("/api/v1/lager/abc") } as ApiResult.Failure
        assertEquals(Maintenance(MaintenanceArea.CAMP, null, null), failure.maintenance)
    }

    @Test
    fun anUnreadableEndIsIgnoredAndALongHintIsCut() {
        val long = "x".repeat(900)
        server.enqueue(maintenance("""{"code":"IN_WARTUNG","message":"x","hinweis":"$long","ende":"bald"}"""))
        val failure = runBlocking { client().get<Unit>("/api/v1/programme") } as ApiResult.Failure
        assertEquals(500, failure.maintenance?.hint?.length)
        assertNull(failure.maintenance?.end)
        assertEquals(MaintenanceArea.PROGRAMS, failure.maintenance?.area)
    }

    @Test
    fun otherFailuresCarryNoMaintenance() {
        server.enqueue(MockResponse.Builder().code(503).body("""{"code":"APP_NACHWEIS_NICHT_ERREICHBAR","message":"x"}""").build())
        val failure = runBlocking { client().get<Unit>("/api/v1/ich") } as ApiResult.Failure
        assertNull(failure.maintenance)
        assertEquals(ApiError.APP_PROOF_UNREACHABLE, failure.error)
    }

    @Test
    fun areaFollowsTheRoute() {
        assertEquals(MaintenanceArea.CHAT, MaintenanceArea.forPath("/api/v1/chats/1/nachrichten"))
        assertEquals(MaintenanceArea.CAMP, MaintenanceArea.forPath("/api/v1/lager/1/aufgaben"))
        assertEquals(MaintenanceArea.PROGRAMS, MaintenanceArea.forPath("/api/v1/anlaesse/1"))
        assertEquals(MaintenanceArea.OTHER, MaintenanceArea.forPath("/api/v1/laden"))
        assertNotNull(MaintenanceArea.entries)
    }
}
