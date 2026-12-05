package io.github.sorry4nothing.cevios.info

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** IN1: Das Inhaltsverzeichnis springt zu den Überschriften der zweiten Ebene. */
class TableOfContentsTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun heading(level: Int, text: String) = Block.Heading(level, listOf(Span(text)))
    private fun paragraph(text: String) = Block.Paragraph(listOf(Span(text)))

    @Test
    fun listsTheSecondLevelWithTheirPlace() {
        val doc = InfoDocument(
            listOf(
                heading(1, "Datenschutz"), paragraph("a"),
                heading(2, "1. Wer wir sind"), paragraph("b"),
                heading(3, "Unterpunkt"),
                heading(2, "2. Welche Daten die App zeigt"), paragraph("c"),
                heading(2, "3. Deine Rechte"),
            ),
        )
        assertEquals(
            listOf(TocEntry("1. Wer wir sind", 2), TocEntry("2. Welche Daten die App zeigt", 5), TocEntry("3. Deine Rechte", 7)),
            doc.tableOfContents(),
        )
    }

    @Test
    fun aShortTextNeedsNoContents() {
        val doc = InfoDocument(listOf(heading(2, "Eins"), paragraph("a"), heading(2, "Zwei"), paragraph("b")))
        assertTrue(doc.tableOfContents().isEmpty())
        assertTrue(InfoDocument(emptyList()).tableOfContents().isEmpty())
    }

    @Test
    fun linkedAndBoldPartsJoinToOneTitle() {
        val title = Block.Heading(2, listOf(Span("4. "), Span("Deine ", bold = true), Span("Rechte")))
        val doc = InfoDocument(listOf(heading(2, "a"), heading(2, "b"), title))
        assertEquals("4. Deine Rechte", doc.tableOfContents().last().title)
    }

    @Test
    fun emptyHeadingsAreSkipped() {
        val doc = InfoDocument(listOf(heading(2, "a"), heading(2, "  "), heading(2, "b")))
        assertTrue(doc.tableOfContents().isEmpty())
    }
}
