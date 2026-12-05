package io.github.sorry4nothing.cevios.termine

import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class RequestsPresentationTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun aProposalWaitsUntilTheLeadershipHasDecided() {
        assertEquals(RequestState.WAITING, proposalState("offen"))
        assertEquals(RequestState.CONFIRMED, proposalState("freigegeben"))
        assertEquals(RequestState.CONFIRMED, proposalState("in_outlook_eingetragen"))
        assertEquals(RequestState.REJECTED, proposalState("abgelehnt"))
    }

    @Test
    fun aRoomRequestShowsTheSameThreeStates() {
        assertEquals(RequestState.WAITING, roomRequestState("angefragt"))
        assertEquals(RequestState.CONFIRMED, roomRequestState("bestaetigt"))
        assertEquals(RequestState.REJECTED, roomRequestState("abgelehnt"))
    }

    @Test
    fun namesJoinWithCommasAndAnAnd() {
        assertEquals("", joinNames(emptyList(), "und"))
        assertEquals("Wölfe", joinNames(listOf("Wölfe"), "und"))
        assertEquals("Wölfe und Adler", joinNames(listOf("Wölfe", "Adler"), "und"))
        assertEquals("Wölfe, Adler und Biber", joinNames(listOf("Wölfe", "Adler", "Biber"), "und"))
    }

    @Test
    fun theAudienceFollowsTheKindOfGroup() {
        val stage = ProposalTag("1", "Wölfe", "stufe")
        val team = ProposalTag("2", "Team Mat", "team")
        assertEquals(AudienceKind.STAGES to listOf("Wölfe"), proposalAudience(listOf(stage)))
        assertEquals(AudienceKind.LEADERS to listOf("Team Mat"), proposalAudience(listOf(team)))
        assertEquals(AudienceKind.GROUPS to listOf("Wölfe", "Team Mat"), proposalAudience(listOf(stage, team)))
        assertEquals(AudienceKind.NONE to emptyList<String>(), proposalAudience(emptyList()))
    }
}
