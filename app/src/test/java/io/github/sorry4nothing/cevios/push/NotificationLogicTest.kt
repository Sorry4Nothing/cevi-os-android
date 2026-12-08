package io.github.sorry4nothing.cevios.push

import io.github.sorry4nothing.cevios.lager.NOTIFICATION_KINDS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class NotificationLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun everyKindOfTheServerBelongsToExactlyOneRow() {
        val all = LAGER_GROUPS.flatMap { it.kinds }
        assertEquals("keine Art doppelt", all.size, all.toSet().size)
        assertEquals("keine Art ohne Schalter", NOTIFICATION_KINDS.toSet(), all.toSet())
    }

    @Test
    fun missingKindsCountAsOn() {
        val tasks = LAGER_GROUPS.first()
        assertTrue(tasks.isOn(emptyMap()))
        assertFalse(tasks.isOn(mapOf("frist" to false)))
        assertTrue(tasks.isPartial(mapOf("frist" to false)))
        assertFalse("alles aus ist nicht teilweise", tasks.isPartial(tasks.kinds.associateWith { false }))
    }

    @Test
    fun aRowSetsOnlyTheKindsThatStillDiffer() {
        val tasks = LAGER_GROUPS.first()
        assertEquals(listOf("frist"), tasks.kindsToSet(mapOf("frist" to false), on = true))
        assertEquals(tasks.kinds, tasks.kindsToSet(emptyMap(), on = false))
        assertEquals(emptyList<String>(), tasks.kindsToSet(emptyMap(), on = true))
    }

    @Test
    fun theAnswersSwitchWritesOneFieldPerRequest() {
        assertEquals(listOf(PushSwitchesRequest(roomDecision = false)), answerRequests(on = false, withProposals = false))
        assertEquals(
            listOf(PushSwitchesRequest(proposalDecision = true), PushSwitchesRequest(roomDecision = true)),
            answerRequests(on = true, withProposals = true),
        )
    }

    @Test
    fun theAnswersSwitchIsOnOnlyWhenEverySwitchBehindItIsOn() {
        val switches = PushViewModel.Switches(chat = true, programs = true, proposalDecision = false, roomDecision = true)
        assertTrue(switches.answersOn(withProposals = false))
        assertFalse(switches.answersOn(withProposals = true))
    }
}
