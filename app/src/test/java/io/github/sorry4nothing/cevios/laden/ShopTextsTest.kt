package io.github.sorry4nothing.cevios.laden

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/**
 * Die Texte des Lädelis und des Chats stehen wie im Board und in der Bereichsnotiz 4 (elf Meldungen zur Bestellung), ohne Trennpunkt,
 * Emoji oder «ß». Geprüft werden die Ressourcen selbst.
 */
class ShopTextsTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val values = listOf(File("src/main/res/values"), File("app/src/main/res/values")).first { it.isDirectory }

    private val strings: Map<String, String> by lazy {
        val all = mutableMapOf<String, String>()
        values.listFiles { f -> f.name.startsWith("strings") && f.extension == "xml" }!!.forEach { file ->
            Regex("<string name=\"([^\"]+)\"[^>]*>([^<]*)</string>").findAll(file.readText()).forEach { all[it.groupValues[1]] = it.groupValues[2] }
        }
        all
    }

    @Test
    fun everyKindOfOrderNoticeHasItsOwnSentence() {
        val notices = listOf(
            "store_notice_closed", "store_notice_price", "store_notice_minimum", "store_notice_unavailable", "store_notice_limit",
            "store_notice_lines", "store_notice_much", "store_notice_changed", "store_notice_fast", "store_notice_unsure", "store_notice_failed",
        )
        assertEquals(11, notices.size)
        val sentences = notices.map { strings.getValue(it) }
        assertEquals("Meldungen sind verschieden", sentences.size, sentences.toSet().size)
        // Wo nichts bestellt wurde, sagt es der Satz; wo es offen ist, sagt er das («Keine Antwort», «vielleicht»).
        listOf("store_notice_closed", "store_notice_price", "store_notice_minimum", "store_notice_unavailable", "store_notice_changed").forEach {
            assertTrue(it, strings.getValue(it).contains("Es wurde nichts bestellt"))
        }
        assertTrue(strings.getValue("store_notice_unsure").contains("offen"))
        assertTrue(strings.getValue("store_notice_unsure").contains("«Meine Bestellungen»"))
        assertTrue(strings.getValue("store_notice_failed").contains("Dein Warenkorb ist noch da"))
    }

    @Test
    fun theDetailsOfTheServerFitIntoTheSentences() {
        assertEquals("Ein Preis hat sich geändert. Es wurde nichts bestellt. Die neue Summe ist CHF 55.00. Prüfe sie und bestelle nochmals.", strings.getValue("store_notice_price_total").replace("%1\$s", "CHF 55.00"))
        assertEquals("Die Summe liegt unter der Mindestbestellung von CHF 10.00. Es wurde nichts bestellt.", strings.getValue("store_notice_minimum_amount").replace("%1\$s", "CHF 10.00"))
        assertTrue(strings.getValue("store_notice_unavailable_names").contains("Aus dem Warenkorb genommen: %1\$s."))
    }

    @Test
    fun theBoardWordsAreUsed() {
        assertEquals("Meine Bestellungen", strings["store_orders_action"])
        assertEquals("Wie bekommst du die Bestellung?", strings["store_handover"])
        assertEquals("Bestellen, %1\$s", strings["store_order_bar"])
        assertEquals("Warenkorb ansehen (%1\$d Stück, %2\$s)", strings["store_cart_open_summary"])
        assertEquals("Bestellung gesendet", strings["store_sent_title"])
        assertEquals("Behalten", strings["store_order_cancel_keep"])
        assertEquals("Stornieren", strings["store_order_cancel_confirm"])
        assertEquals("Weitere laden", strings["store_orders_more"])
        assertEquals("Noch kein Chat für dich", strings["chat_empty_parent_title"])
        assertEquals("Elternteil von %1\$s", strings["chat_parent_of"])
        assertEquals("Verlauf neu laden", strings["chat_reload_history"])
        assertEquals("Nochmals senden", strings["bubble_retry"])
        assertEquals("Mit Eltern", strings["chat_section_parents"])
    }

    @Test
    fun noSeparatorDotsNoEmojiNoEszett() {
        val mine = strings.filterKeys { it.startsWith("store_") || it.startsWith("chat_") || it.startsWith("message_") || it.startsWith("action_direct") }
        assertTrue(mine.size > 60)
        assertFalse(mine.filterValues { it.contains("·") }.keys.toString(), mine.values.any { it.contains("·") })
        assertFalse(mine.filterValues { it.contains("ß") }.keys.toString(), mine.values.any { it.contains("ß") })
        assertFalse(mine.values.any { text -> text.any { Character.getType(it) == Character.SURROGATE.toInt() } })
    }
}
