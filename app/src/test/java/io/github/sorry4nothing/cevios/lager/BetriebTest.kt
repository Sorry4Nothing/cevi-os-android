package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiClient
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.SessionStorage
import io.github.sorry4nothing.cevios.ui.Area
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Design-Neustart Paket 6c: Übersicht der Einteilung, Zeilen und Texte der Boards B6-01 bis B6-17, Fahrt mit Ziel, Team in der Anwesenheit. */
class BetriebTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)
    private lateinit var server: MockWebServer
    private lateinit var planning: PlanningApi
    private lateinit var live: LiveApi
    private val camp = "7c9e6679-7425-40de-944b-e07fc1f90ae7"
    private val a = "11111111-1111-4111-8111-111111111111"
    private val b = "22222222-2222-4222-8222-222222222222"

    @Before
    fun start() {
        server = MockWebServer().apply { start() }
        val storage = object : SessionStorage {
            override fun read(): String? = null
            override fun write(value: String?) = Unit
        }
        val client = ApiClient(server.url("/").toString(), ApiClient.httpClient(storage, "1.0.0"))
        planning = PlanningApi(client)
        live = LiveApi(client)
    }

    @After
    fun stop() = server.close()

    private fun json(code: Int, body: String) = MockResponse.Builder().code(code).body(body).build()

    // ---- E0: Übersicht ----

    @Test
    fun `Titel von Zimmer und Gruppe tragen das Wort der Art nur einmal`() {
        val room = Room("r", 1, "Eiger", "zimmer")
        val tent = Room("t", 1, "Zelt Mönch", "zelt")
        assertEquals("Zimmer Eiger", PlanOverviewRules.roomTitle(room, "Zimmer", "Zelt"))
        assertEquals("Zelt Mönch", PlanOverviewRules.roomTitle(tent, "Zimmer", "Zelt"))
        assertEquals("Gruppe Fuchs", PlanOverviewRules.groupTitle(Group("g", 1, "Fuchs"), "Gruppe"))
        assertEquals("Gruppe Dachs", PlanOverviewRules.groupTitle(Group("g", 1, "Gruppe Dachs"), "Gruppe"))
    }

    @Test
    fun `die Zahlen der Uebersicht zaehlen Zimmer, Zelte, offene Fahrten, Dienste und Anfragen`() {
        assertEquals(2 to 1, PlanOverviewRules.roomCounts(listOf(Room("1", 1, "A", "zimmer"), Room("2", 1, "B", "zimmer"), Room("3", 1, "C", "zelt"))))
        val anna = TripCandidate(personId = null, teilnehmerId = a, name = "Anna")
        val ben = TripCandidate(personId = null, teilnehmerId = b, name = "Ben")
        // Wer in beiden Richtungen ohne Fahrt ist, zählt einmal.
        assertEquals(2, PlanOverviewRules.withoutTrip(mapOf(TripDirection.THERE to listOf(anna, ben), TripDirection.BACK to listOf(anna))))
        val open = Swap("s1", 1, a, "x", statusWire = "offen", createdAt = "2026-12-04T19:40:00Z")
        assertEquals(1, PlanOverviewRules.openSwaps(listOf(open, open.copy(id = "s2", statusWire = "angenommen"))))
        val plan = ShiftPlan(
            duties = listOf(Duty("d1", 1, "Küche", minimum = 2, tagesabschnittId = "s1")),
            shifts = listOf(Shift("sh", 1, "d1", "t1", "2027-07-13", "s1", personId = a, name = "Mara")),
            stats = emptyList(),
        )
        val schedule = Schedule(listOf(CampDay("t1", "2027-07-13"), CampDay("t2", "2027-07-14")), listOf(DaySection("s1", "Morgen", "07:00")))
        // Tag 1 hat 1 von 2, Tag 2 hat 0 von 2: zwei Dienste offen.
        assertEquals(2, PlanOverviewRules.openDuties(plan, schedule))
    }

    @Test
    fun `die Gruppe der Person und ihre Dienste kommen aus dem Stand`() {
        val group = Group("g", 1, "Wölfe", people = listOf(GroupPerson(a, "Kiesel", null, "leitung")))
        assertEquals(group, PlanOverviewRules.groupOf(listOf(group), a))
        assertNull(PlanOverviewRules.groupOf(listOf(group), b))
        val shifts = listOf(Shift("2", 1, "d", "t", "2027-07-15", "s", personId = a, name = "A"), Shift("1", 1, "d", "t", "2027-07-13", "s", personId = a, name = "A"), Shift("3", 1, "d", "t", "2027-07-14", "s", personId = b, name = "B"))
        assertEquals(listOf("1", "2"), PlanOverviewRules.ownShifts(ShiftPlan(emptyList(), shifts, emptyList()), a).map { it.id })
    }

    // ---- B6-01: Suche und Filter ----

    @Test
    fun `Suche und Stufe filtern die Teilnehmenden, der Cevi-Name zaehlt nur mit Recht`() {
        val list = listOf(
            Participant("1", 1, "Lia", "Keller", "Wölfe", ceviName = "Fuchs"),
            Participant("2", 1, "Noe", "Keller", "Adler"),
            Participant("3", 1, "Mila", "Roth", "Wölfe", excluded = true),
        )
        assertEquals(listOf("1", "2"), PlanRules.filterParticipants(list, null, "keller", false).map { it.id })
        assertEquals(listOf("1"), PlanRules.filterParticipants(list, "Wölfe", "keller", false).map { it.id })
        assertEquals(listOf("1"), PlanRules.filterParticipants(list, null, "fuchs", true).map { it.id })
        assertTrue(PlanRules.filterParticipants(list, null, "fuchs", false).isEmpty())
    }

    // ---- B6-03: Fahrt mit Ziel ----

    @Test
    fun `die Route oeffnet den Link, sonst die Koordinaten, sonst die Adresse`() {
        val base = Trip("t", 1, "hin", "auto")
        assertNull(TripRoute.uri(base))
        assertFalse(base.hasRoute)
        assertEquals("https://karte.example/ziel", TripRoute.uri(base.copy(zielLink = "https://karte.example/ziel", zielBezeichnung = "Lagerhaus")))
        assertEquals("geo:46.5,7.9?q=46.5,7.9(Lagerhaus)", TripRoute.uri(base.copy(zielLat = 46.5, zielLon = 7.9, zielBezeichnung = "Lagerhaus")))
        assertEquals("geo:0,0?q=Dorfstrasse%201%2C%20Lagerhaus", TripRoute.uri(base.copy(zielAdresse = "Dorfstrasse 1", zielBezeichnung = "Lagerhaus")))
        // Ein Link ohne https gilt nicht.
        assertNull(TripRoute.uri(base.copy(zielLink = "http://karte.example/ziel")))
    }

    @Test
    fun `eine Fahrt mit Kartenpunkt wird gelesen und mit Ziel angelegt`() {
        server.enqueue(
            json(200, """{"fahrten":[{"id":"$a","version":1,"richtung":"hin","art":"auto","plaetze":4,"mitfahrer":[],"belegt":0,"frei":4,"ueberbelegt":false,"zielBezeichnung":"Lagerhaus","zielAdresse":"Dorfstrasse 1","zielLat":null,"zielLon":null,"zielLink":null}]}"""),
        )
        val trips = (runBlocking { planning.trips(camp) } as ApiResult.Ok).value
        assertEquals("Lagerhaus", trips.single().zielBezeichnung)
        assertTrue(trips.single().hasRoute)
        server.takeRequest()
        server.enqueue(json(201, """{"id":"$b","version":1,"richtung":"hin","art":"auto","plaetze":4,"mitfahrer":[],"belegt":0,"frei":4,"ueberbelegt":false}"""))
        val body = buildJsonObject { put("richtung", "hin"); put("art", "auto"); put("plaetze", 4); put("zielBezeichnung", "Lagerhaus"); put("zielAdresse", "Dorfstrasse 1") }
        runBlocking { planning.createTrip(camp, body) }
        val sent = Json.parseToJsonElement(server.takeRequest().body!!.utf8()).jsonObject
        assertEquals("Lagerhaus", sent["zielBezeichnung"]!!.toString().trim('"'))
        assertEquals("Dorfstrasse 1", sent["zielAdresse"]!!.toString().trim('"'))
    }

    // ---- B6-06: Diensttausch mit Dienst und Tag der Schicht ----

    @Test
    fun `der Diensttausch liefert Dienst und Tag der Schicht mit`() {
        server.enqueue(
            json(
                200,
                """{"tausche":[{"id":"$a","version":3,"vonPersonId":"$b","schichtId":"$b","mitPersonId":null,"mitSchichtId":null,"notiz":null,"status":"offen","entschiedenVon":null,"entschiedenAm":null,"erstelltAm":"2026-12-04T19:40:00Z","vonName":"Jona","mitName":null,"schicht":{"dienst":"Küche","datum":"2027-07-13","tagesabschnitt":"Morgen"},"mitSchicht":null}]}""",
            ),
        )
        val swap = (runBlocking { planning.ownSwaps(camp) } as ApiResult.Ok).value.single()
        assertEquals("Küche", swap.schicht?.dienst)
        assertEquals("2027-07-13", swap.schicht?.date)
        assertNull(swap.mitSchicht)
    }

    // ---- B6-08: Team mit Namen in der Anwesenheit ----

    @Test
    fun `die Matrix der Anwesenheit wird mit Namen gelesen`() {
        server.enqueue(
            json(
                200,
                """{"eintraege":[{"id":"e1","version":1,"personId":"$a","teilnehmerId":null,"lagertagId":"t1","tagesabschnittId":"s1","wert":"A"}],"naechster":"$b","namen":{"$a":"Lea"},"frist":null}""",
            ),
        )
        server.enqueue(
            json(
                200,
                """{"eintraege":[{"id":"e2","version":1,"personId":null,"teilnehmerId":"$b","lagertagId":"t1","tagesabschnittId":"s1","wert":"A"}],"naechster":null,"namen":{"$b":"Kind"},"frist":null}""",
            ),
        )
        val page = (runBlocking { live.attendanceMatrix(camp) } as ApiResult.Ok).value
        assertTrue(server.takeRequest().requestLine.startsWith("GET /api/v1/lager/$camp/anwesenheit?limit="))
        assertTrue(server.takeRequest().requestLine.contains("nach=$b"))
        assertEquals(2, page.entries.size)
        assertEquals("Lea", page.names[a])
    }

    @Test
    fun `das Team zeigt nur Konten mit Namen, nie Kinder, und zaehlt Tage und Anfragen`() {
        val page = AttendanceMatrixPage(
            entries = listOf(
                AttendanceMatrixEntry(personId = a, lagertagId = "t1", tagesabschnittId = "s1", valueWire = "A"),
                AttendanceMatrixEntry(personId = a, lagertagId = "t2", tagesabschnittId = "s1", valueWire = "F"),
                AttendanceMatrixEntry(teilnehmerId = b, lagertagId = "t1", tagesabschnittId = "s1", valueWire = "A"),
            ),
            names = mapOf(a to "Lea", b to "Kind", "c" to "Jona"),
        )
        val schedule = Schedule(listOf(CampDay("t1", "2027-07-13"), CampDay("t2", "2027-07-14")), listOf(DaySection("s1", "Morgen")))
        val request = AttendanceRequest("r", 1, "c", "t1", "s1", "F")
        val team = LiveRules.team(page, schedule, listOf(request))
        assertEquals(listOf("Jona", "Lea"), team.map { it.name })
        val lea = team.first { it.name == "Lea" }
        assertEquals(1, lea.daysPresent)
        assertEquals(1, lea.daysFree)
        assertEquals(2, lea.daysTotal)
        assertEquals(1, team.first { it.name == "Jona" }.openRequests)
        assertFalse(team.any { it.name == "Kind" })
    }

    // ---- Fehler, Anlegen ohne Idempotency-Key, Erinnerung ----

    @Test
    fun `der Linkfehler des Servers und die zu grosse PDF haben eigene Saetze`() {
        assertEquals(R.string.error_file_link, writeErrorRes(ActionError(ApiError.UNKNOWN, null, "LINK_HOST_NICHT_ERLAUBT")))
        assertEquals(R.string.error_too_large, writeErrorRes(ActionError(ApiError.UNKNOWN, null, "ZU_GROSS")))
        assertEquals(R.string.error_trip_target, writeErrorRes(ActionError(ApiError.UNKNOWN, null, "KARTENPUNKT_UNVOLLSTAENDIG")))
    }

    @Test
    fun `413 mit ZU_GROSS kommt als Code an`() {
        server.enqueue(json(413, """{"code":"ZU_GROSS","message":"x"}"""))
        val failure = runBlocking { live.attendanceMatrix(camp) } as ApiResult.Failure
        assertEquals("ZU_GROSS", failure.code)
    }

    @Test
    fun `ein Anlegen nach einem Netzfehler fragt, statt blind zu wiederholen`() {
        val writer = DirectWriter(CoroutineScope(Dispatchers.Unconfined)) { emptyMap() }
        var checked = 0
        var retried = 0
        writer.failCreate(ApiResult.Failure(ApiError.NETWORK), { retried++ }, { checked++ })
        val network = writer.error.value!!
        assertNull(network.retry)
        assertNotNull(network.check)
        network.check!!.invoke()
        assertEquals(1, checked)
        assertEquals(0, retried)
        // Jeder andere Fehler wiederholt wie bisher.
        writer.failCreate(ApiResult.Failure(ApiError.FORBIDDEN), { retried++ }, { checked++ })
        assertNull(writer.error.value!!.check)
        assertNotNull(writer.error.value!!.retry)
    }

    @Test
    fun `die Erinnerung Adressbuch aufraeumen oeffnet das Adressbuch`() {
        assertEquals(CampTarget.AddressBook, campTargetFor("lager_pinnwand", "adressbuch", camp))
        assertEquals(CampTarget.Pinboard, campTargetFor("lager_pinnwand", "pinnwand", camp))
        assertEquals(Area.CAMP, placementOf(CampTarget.AddressBook).area)
    }

    @Test
    fun `Datum der Tauschanfrage steht mit Wochentag`() {
        // 4.12.2026 ist ein Freitag; 20:40 Zürcher Zeit sind 19:40 UTC.
        assertEquals("Fr 4.12., 20:40", swapTime("2026-12-04T19:40:00Z"))
    }
}
