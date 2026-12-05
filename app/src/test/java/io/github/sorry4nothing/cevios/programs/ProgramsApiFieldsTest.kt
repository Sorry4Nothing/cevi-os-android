package io.github.sorry4nothing.cevios.programs

import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.SessionStorage
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Die Felder, die das Backend für den Design-Neustart nachliefert (BE-07, BE-08), und `stufeId` bei «Wer kommt?»: Die App liest sie, wenn sie da sind. */
class ProgramsApiFieldsTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private lateinit var server: MockWebServer
    private lateinit var programs: ProgramsApi

    @Before
    fun start() {
        server = MockWebServer().apply { start() }
        val storage = object : SessionStorage {
            override fun read(): String? = null
            override fun write(value: String?) = Unit
        }
        programs = ProgramsApi(ApiClient(server.url("/").toString(), ApiClient.httpClient(storage, "1.0.0")))
    }

    @After
    fun stop() = server.close()

    private fun json(body: String) = MockResponse.Builder().code(200).body(body).build()

    @Test
    fun theFinerRegistrationStateAndTheNumbersAreReadWhenThere() {
        server.enqueue(
            json(
                """{"id":"p","titel":"Kerzenziehen","status":"aktiv","ganztaegig":true,"tagVon":"2027-03-01","tagBis":"2027-03-01","darfAnmeldungenSehen":true,
                    "anlass":{"id":"e","anmeldeschluss":null,"anmeldungOffen":false,"angemeldet":false,"anmeldungStatus":"noch_nicht_offen",
                    "anmeldungAb":"2027-01-01T08:00:00Z","anmeldungen":1,"teilnehmendeZahl":2},"kinder":[]}""",
            ),
        )
        val program = (runBlocking { programs.read("p") } as ApiResult.Ok).value
        assertEquals("GET /api/v1/termine/p HTTP/1.1", server.takeRequest().requestLine)
        assertEquals(true, program.mayOpenRegistrations)
        assertEquals(ProgramEvent("e", null, false, false, "noch_nicht_offen", "2027-01-01T08:00:00Z", 1, 2), program.event)
    }

    @Test
    fun withoutThemTheFieldsStayEmptyAndTheOldRuleApplies() {
        server.enqueue(json("""{"id":"p","titel":"T","status":"aktiv","ganztaegig":true,"tagVon":"2027-03-01","tagBis":"2027-03-01","kinder":[]}"""))
        val program = (runBlocking { programs.read("p") } as ApiResult.Ok).value
        assertNull(program.mayOpenRegistrations)
        assertNull(program.event)
    }

    @Test
    fun whoComesKnowsTheStageOfEachPerson() {
        server.enqueue(
            json(
                """{"zahlen":{"kinder":{"ja":1,"nein":0,"offen":1},"leitende":{"ja":0,"nein":0,"offen":0}},
                    "kinder":[{"id":"k1","vorname":"A","nachname":"B","status":"ja","stufeId":"s1"},{"id":"k2","vorname":"C","nachname":"D","status":"offen"}],
                    "leitende":[]}""",
            ),
        )
        val data = (runBlocking { programs.registrations("p") } as ApiResult.Ok).value
        assertEquals("GET /api/v1/programme/p/teilnahmen HTTP/1.1", server.takeRequest().requestLine)
        assertEquals(listOf("s1", null), data.children.map { it.ageGroupId })
        assertTrue(data.leaders.isEmpty())
    }
}
