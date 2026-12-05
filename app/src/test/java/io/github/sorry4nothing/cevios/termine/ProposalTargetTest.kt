package io.github.sorry4nothing.cevios.termine

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ProposalTargetTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val tags = listOf(
        ProposalTag("s1", "Stufe A", "stufe"),
        ProposalTag("s2", "Stufe B", "stufe"),
        ProposalTag("f1", "Funktion", "funktion"),
        ProposalTag("t1", "Team", "team"),
        ProposalTag("l1", "Lager", "lager"),
        ProposalTag("a1", "Anlass", "anlass"),
        ProposalTag("x1", "Unbekannt", ""),
    )

    @Test
    fun sectionsFollowTheFixedOrderAndMergeFunctionAndTeam() {
        val sections = proposalTagSections(tags.reversed())
        assertEquals(listOf(TagSection.STAGES, TagSection.LEADERS, TagSection.CAMP, TagSection.EVENT, TagSection.OTHER), sections.map { it.section })
        assertEquals(listOf("Team", "Funktion"), sections[1].tags.map { it.name })
    }

    @Test
    fun emptySectionsAreLeftOut() {
        assertEquals(listOf(TagSection.LEADERS), proposalTagSections(tags.filter { it.type == "team" }).map { it.section })
        assertTrue(proposalTagSections(emptyList()).isEmpty())
    }

    @Test
    fun allStagesPicksOnlyStagesAndKeepsOtherChoices() {
        assertEquals(setOf("s1", "s2", "f1"), toggleAllStages(tags, setOf("f1")))
        // Eine halb gewählte Auswahl wird vollständig.
        assertEquals(setOf("s1", "s2"), toggleAllStages(tags, setOf("s1")))
    }

    @Test
    fun allStagesClearsOnlyStagesWhenAllAreChosen() {
        assertEquals(setOf("f1"), toggleAllStages(tags, setOf("s1", "s2", "f1")))
        assertTrue(toggleAllStages(tags, setOf("s1", "s2")).isEmpty())
    }

    @Test
    fun allStagesStateNeedsEveryStageAndAtLeastOne() {
        assertFalse(allStagesChosen(tags, setOf("s1")))
        assertTrue(allStagesChosen(tags, setOf("s1", "s2", "l1")))
        // Ohne Stufen gibt es keine Schnellwahl, die «gewählt» sein könnte.
        assertFalse(allStagesChosen(tags.filter { it.type != "stufe" }, emptySet()))
        assertEquals(setOf("f1"), toggleAllStages(tags.filter { it.type != "stufe" }, setOf("f1")))
    }

    @Test
    fun visibilityFollowsTheChosenTypes() {
        assertEquals(ProposalVisibility.NONE, proposalVisibility(tags, emptySet()))
        assertEquals(ProposalVisibility.NONE, proposalVisibility(tags, setOf("gibt-es-nicht")))
        assertEquals(ProposalVisibility.STAGES, proposalVisibility(tags, setOf("s1", "s2")))
        assertEquals(ProposalVisibility.LEADERS, proposalVisibility(tags, setOf("f1")))
        assertEquals(ProposalVisibility.LEADERS, proposalVisibility(tags, setOf("f1", "t1")))
        assertEquals(ProposalVisibility.STAGES_AND_LEADERS, proposalVisibility(tags, setOf("s1", "t1")))
        assertEquals(ProposalVisibility.MEMBERS, proposalVisibility(tags, setOf("l1")))
        assertEquals(ProposalVisibility.MEMBERS, proposalVisibility(tags, setOf("a1", "x1")))
        assertEquals(ProposalVisibility.MIXED, proposalVisibility(tags, setOf("s1", "l1")))
        assertEquals(ProposalVisibility.MIXED, proposalVisibility(tags, setOf("f1", "a1")))
    }

    @Test
    fun noChoiceStaysAProblem() {
        val draft = ProposalDraft(title = "x", day = java.time.LocalDate.of(2027, 5, 8), from = "14:00", to = "15:00")
        assertTrue(ProposalProblem.TAGS in proposalProblems(draft, java.time.LocalDate.of(2027, 5, 1)))
    }
}
