package io.github.sorry4nothing.cevios.lager

import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Reine Logik der Bildschirme des Pakets 6a: Stand je Ressort, Hinweise im Check, Tag einer Neuigkeit. */
class LagerArbeitLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val json = Json { ignoreUnknownKeys = true }
    private val today = LocalDate.of(2026, 12, 5)

    private fun task(id: String, ressort: String?, status: String, due: String?): CampTask = json.decodeFromString(
        """{"id":"$id","version":1,"titel":"Aufgabe $id","status":"$status","reihenfolge":0,${if (ressort != null) "\"ressortId\":\"$ressort\"," else ""}"frist":${if (due != null) "\"$due\"" else "null"}}""",
    )

    @Test
    fun `Ressort zaehlt erledigte, alle und ueberfaellige`() {
        val tasks = listOf(
            task("1", "r1", "erledigt", "2026-12-01"),
            task("2", "r1", "offen", "2026-12-01"),
            task("3", "r1", "offen", "2027-01-10"),
            task("4", "r2", "laeuft", null),
            task("5", null, "offen", "2026-11-01"),
        )
        val stats = ressortStats(tasks, today)
        assertEquals(RessortStats(done = 1, total = 3, overdue = 1), stats["r1"])
        assertEquals(RessortStats(done = 0, total = 1, overdue = 0), stats["r2"])
        assertEquals(2, stats.size)
    }

    @Test
    fun `Hinweise im Check zaehlen nur, was das Lager nicht aufhaelt`() {
        val check: CampCheck = json.decodeFromString(
            """{"stand":"offen","datum":"2026-12-05","pruefer":[
              {"id":"aufgaben","titel":"Aufgaben","stand":"offen","hinweise":[{"code":"a","schwere":"offen","text":"x"},{"code":"b","schwere":"hinweis","text":"y"}]},
              {"id":"packliste","titel":"Packliste","stand":"hinweise","hinweise":[{"code":"c","schwere":"hinweis","text":"z"}]}]}""",
        )
        assertEquals(1, CheckRules.blockingCount(check))
        assertEquals(2, CheckRules.noteCount(check))
    }

    @Test
    fun `Tag einer Neuigkeit in der Zeit des Lagers`() {
        // 23:30 UTC ist in Zürich schon der nächste Tag.
        assertEquals(LocalDate.of(2026, 12, 6), notificationDay("2026-12-05T23:30:00Z"))
        assertNull(notificationDay("kein Datum"))
    }
}
