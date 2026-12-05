package io.github.sorry4nothing.cevios.programs

import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.GroupChip
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ProgramsLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun program(
        id: String = "p",
        status: String = "aktiv",
        groups: List<String> = listOf("Wölfe"),
        children: List<String?> = emptyList(),
        own: String? = null,
    ) = Program(
        id = id, title = "T$id", status = status, allDay = true, dayFrom = "2027-05-08", dayTo = "2027-05-08",
        tags = groups.map { ProgramTag("t-$it", it, "stufe") },
        children = children.mapIndexed { i, s -> ProgramChild("c$i", "K$i", s) },
        ownRegistration = own,
    )

    @Test
    fun theFilterListsEachGroupOnceAndOnlyShowsWithMoreThanOne() {
        val list = listOf(program("a", groups = listOf("Wölfe")), program("b", groups = listOf("Adler", "Wölfe")))
        val groups = filterGroups(list)
        assertEquals(listOf("Wölfe", "Adler"), groups.map { it.name })
        assertTrue(showsFilter(groups))
        assertFalse(showsFilter(filterGroups(listOf(program("a"), program("b")))))
    }

    @Test
    fun theFilterKeepsTheProgramsOfTheChosenGroupAndIgnoresAGroupThatIsGone() {
        val list = listOf(program("a", groups = listOf("Wölfe")), program("b", groups = listOf("Adler")))
        assertEquals(listOf("b"), filterPrograms(list, "Adler").map { it.id })
        assertEquals(listOf("a", "b"), filterPrograms(list, null).map { it.id })
        assertEquals(listOf("a", "b"), filterPrograms(list, "Biber").map { it.id })
    }

    @Test
    fun theAnswerChipSaysWhatIsOpenFirst() {
        assertEquals(Answer(AnswerText.CHILDREN_OPEN, ChipKind.PENDING, 1), programAnswer(program(children = listOf("ja", null))))
        assertEquals(Answer(AnswerText.CHILDREN_YES, ChipKind.YES, 2), programAnswer(program(children = listOf("ja", "ja"))))
        assertEquals(Answer(AnswerText.CHILDREN_NO, ChipKind.NO, 1), programAnswer(program(children = listOf("nein"))))
        assertEquals(Answer(AnswerText.CHILDREN_MIXED, ChipKind.PENDING, 1, 1), programAnswer(program(children = listOf("ja", "nein"))))
    }

    @Test
    fun aLeadersOwnAnswerCountsAndAnOpenOneWinsOverAYesOfTheChildren() {
        assertEquals(Answer(AnswerText.OWN_YES, ChipKind.YES), programAnswer(program(own = "ja")))
        assertEquals(Answer(AnswerText.OWN_OPEN, ChipKind.PENDING), programAnswer(program(own = "offen")))
        assertEquals(Answer(AnswerText.OWN_OPEN, ChipKind.PENDING), programAnswer(program(children = listOf("ja"), own = "offen")))
        assertNull(programAnswer(program()))
    }

    @Test
    fun aCancelledProgramHasNoAnswerAndTheCardShowsAtMostTwoChips() {
        assertNull(programAnswer(program(status = "abgesagt", children = listOf(null))))
        val cancelled = cardChips(program(status = "abgesagt", groups = listOf("Wölfe", "Adler")))
        assertEquals(listOf(CardChip.Group(GroupChip("Wölfe", "t-Wölfe")), CardChip.Cancelled), cancelled)
        assertEquals(2, cardChips(program(groups = listOf("A", "B", "C"))).size)
        val withAnswer = cardChips(program(groups = listOf("A", "B"), children = listOf(null)))
        assertEquals(2, withAnswer.size)
        assertTrue(withAnswer.last() is CardChip.Status)
        assertEquals(CardChip.Review, cardChips(program(status = "pruefen")).last())
    }

    @Test
    fun theOpenOnesComeFirstInTheListOfWhoComes() {
        val people = listOf("a" to "ja", "b" to "offen", "c" to "nein", "d" to "ja", "e" to "irgendwas")
        val sections = sectionsByAnswer(people) { it.second }
        assertEquals(listOf(AnswerGroup.OPEN, AnswerGroup.YES, AnswerGroup.NO), sections.map { it.first })
        assertEquals(listOf("b", "e"), sections[0].second.map { it.first })
        assertEquals(listOf("a", "d"), sections[1].second.map { it.first })
        assertTrue(sectionsByAnswer(emptyList<String>()) { it }.isEmpty())
    }

    @Test
    fun theSummaryUnderTheButtonCountsTheChildren() {
        assertNull(childSummary(null))
        val data = Registrations(RegistrationCounts(Counts(9, 2, 3), Counts(3, 0, 1)), emptyList(), emptyList())
        assertEquals(RegistrationSummary(9, 2, 3, 14), childSummary(data))
    }

    @Test
    fun theServerAnswerForSeeingRegistrationsDecidesWhenItIsThere() {
        val base = program()
        val profile: io.github.sorry4nothing.cevios.chat.Profile? = null
        assertFalse(RegistrationsRules.maySee(base, profile))
        assertTrue(RegistrationsRules.maySee(base.copy(mayOpenRegistrations = true), profile))
        assertFalse(RegistrationsRules.maySee(base.copy(mayOpenRegistrations = false), profile))
    }
}
