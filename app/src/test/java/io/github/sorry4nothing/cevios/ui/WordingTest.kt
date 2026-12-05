package io.github.sorry4nothing.cevios.ui

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/**
 * Die Texte der Bausteine folgen dem Wörterbuch des Design Systems («Mitteilungen» = Push-Schalter, «Neuigkeiten» = Lager-Feed,
 * «Blockiert» = Aufgabenstatus) und den Textregeln (kein «·» zwischen Angaben). Geprüft werden die Ressourcen selbst.
 */
class WordingTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val values = listOf(File("src/main/res/values"), File("app/src/main/res/values")).first { it.isDirectory }

    private fun strings(): Map<String, String> {
        val all = mutableMapOf<String, String>()
        values.listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }!!.forEach { file ->
            Regex("<string name=\"([^\"]+)\"[^>]*>([^<]*)</string>").findAll(file.readText()).forEach { all[it.groupValues[1]] = it.groupValues[2] }
        }
        return all
    }

    @Test
    fun theDictionaryWordsAreFixed() {
        val s = strings()
        assertEquals("Mitteilungen", s["word_push_switch"])
        assertEquals("Neuigkeiten", s["word_camp_feed"])
        assertEquals("Blockiert", s["word_task_blocked"])
        assertEquals("Wartet", s["word_waiting"])
        assertEquals("Nicht gesendet", s["word_not_sent"])
    }

    @Test
    fun thePlacesThatUseTheWordsUseThem() {
        val s = strings()
        // Der Aufgabenstatus heisst «Blockiert», «Wartet» bleibt für Änderungen, die noch nicht gesendet sind.
        assertEquals("Blockiert", s["task_status_waiting"])
        assertEquals("Wartet", s["change_waiting"])
        assertEquals("Mitteilungen", s["profile_notifications"])
        assertEquals("Mitteilungen", s["notifications_title"])
        assertEquals("Neuigkeiten", s["notif_title"])
        assertEquals("Nicht gesendet", s["bubble_not_sent"])
    }

    @Test
    fun theSendingWordSetMatchesTheChips() {
        val s = strings()
        assertEquals("Gesendet", s["change_sent"])
        assertEquals("Konflikt", s["change_conflict"])
        assertEquals("Abgelehnt", s["change_rejected"])
        assertEquals("Stand von %1\$s", s["stand_of"])
    }

    @Test
    fun noSeparatorDotsBetweenFacts() {
        val withDot = strings().filterValues { it.contains("·") }
        assertTrue("Trennpunkte gefunden: ${withDot.keys}", withDot.isEmpty())
    }

    @Test
    fun theStandAndConflictTextsAreReadable() {
        val s = strings()
        assertEquals("Ohne Netz, Stand von %1\$s", s["stand_offline_at"])
        assertEquals("anders", s["conflict_differs"])
        assertEquals("Später entscheiden", s["conflict_later"])
        assertEquals("Meine behalten", s["conflict_keep_mine"])
        assertEquals("Aktuelle übernehmen", s["conflict_take_current"])
        assertFalse(s["slow_hint"].isNullOrBlank())
        assertEquals("Das dauert länger als sonst.", s["busy_slow"])
    }

    @Test
    fun noGermanEszettAndNoEmoji() {
        val bad = strings().filterValues { it.contains('ß') || it.any { c -> Character.getType(c) == Character.SURROGATE.toInt() } }
        assertTrue("Unzulässige Zeichen: ${bad.keys}", bad.isEmpty())
    }
}
