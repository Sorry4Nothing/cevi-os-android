package io.github.sorry4nothing.cevios.child

import io.github.sorry4nothing.cevios.programs.AnswerText
import io.github.sorry4nothing.cevios.programs.CardChip
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramChild
import io.github.sorry4nothing.cevios.programs.ProgramEvent
import io.github.sorry4nothing.cevios.programs.ProgramTag
import io.github.sorry4nothing.cevios.programs.cardChips
import io.github.sorry4nothing.cevios.programs.childAnswer
import io.github.sorry4nothing.cevios.termine.EventChipText
import io.github.sorry4nothing.cevios.termine.childEventChip
import io.github.sorry4nothing.cevios.termine.childEventSections
import io.github.sorry4nothing.cevios.ui.ChipKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class ChildViewsTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val now = ZonedDateTime.of(2027, 5, 1, 10, 0, 0, 0, ZoneId.of("Europe/Zurich"))

    private fun program(status: String = "aktiv", own: String? = null, withChild: Boolean = true, event: ProgramEvent? = null, id: String = "p1") =
        Program(
            id = id, title = "Titel", status = status, allDay = true, dayFrom = "2027-05-08", dayTo = "2027-05-08",
            tags = listOf(ProgramTag("s1", "Wölfe", "stufe")),
            children = if (withChild) listOf(ProgramChild("k1", "Kind", own)) else emptyList(),
            event = event,
        )

    @Test
    fun theCardSaysWhatTheParentsAnsweredForTheChild() {
        assertEquals(AnswerText.OWN_YES, childAnswer(program(own = "ja"))?.text)
        assertEquals(ChipKind.YES, childAnswer(program(own = "ja"))?.kind)
        assertEquals(AnswerText.OWN_NO, childAnswer(program(own = "nein"))?.text)
        assertEquals(AnswerText.OWN_OPEN, childAnswer(program(own = null))?.text)
    }

    @Test
    fun noChildEntryOrACancelledProgramHasNoAnswerChip() {
        assertNull(childAnswer(program(withChild = false)))
        assertNull(childAnswer(program(status = "abgesagt", own = "ja")))
    }

    @Test
    fun theCardShowsTheGroupAndTheOwnAnswerAtMost() {
        val chips = cardChips(program(own = "ja"), child = true)
        assertEquals(2, chips.size)
        assertTrue(chips[0] is CardChip.Group)
        assertEquals(AnswerText.OWN_YES, (chips[1] as CardChip.Status).answer.text)
    }

    @Test
    fun anAdultCardStaysAsItWas() {
        // Eltern lesen die Zusagen ihrer Kinder, nicht «Du kommst».
        val chips = cardChips(program(own = "ja"))
        assertEquals(AnswerText.CHILDREN_YES, (chips[1] as CardChip.Status).answer.text)
    }

    @Test
    fun eventsAreSplitIntoRegisteredAndSoon() {
        val registered = program(id = "a", event = ProgramEvent("ea", registered = true, open = false))
        val open = program(id = "b", event = ProgramEvent("eb", open = true))
        val noEvent = program(id = "c")
        val sections = childEventSections(listOf(open, noEvent, registered), now)
        assertEquals(listOf("a"), sections.registered.map { it.program.id })
        assertEquals(listOf("b"), sections.soon.map { it.program.id })
    }

    @Test
    fun aCancelledEventShowsOnlyIfTheChildIsRegistered() {
        val cancelledOpen = program(id = "x", status = "abgesagt", event = ProgramEvent("ex", open = true))
        val cancelledRegistered = program(id = "y", status = "abgesagt", event = ProgramEvent("ey", registered = true))
        val sections = childEventSections(listOf(cancelledOpen, cancelledRegistered), now)
        assertEquals(listOf("y"), sections.registered.map { it.program.id })
        assertTrue(sections.soon.isEmpty())
    }

    @Test
    fun theEventChipNeverCountsChildren() {
        val chip = childEventChip(ProgramEvent("e", registered = true, registrations = 1, participantCount = 3))
        assertEquals(EventChipText.REGISTERED, chip.text)
        assertEquals(EventChipText.NOT_REGISTERED, childEventChip(ProgramEvent("e", open = true)).text)
    }
}
