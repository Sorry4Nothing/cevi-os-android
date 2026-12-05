package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class RequestsLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun proposal(status: String) = Proposal(id = status, status = status, title = "T", allDay = true)

    private fun room(status: String) = RoomRequest(
        id = status, roomId = "r", roomName = "Raum", start = "2027-05-08T12:00:00Z", end = "2027-05-08T14:00:00Z", purpose = "Z", status = status,
    )

    private fun proposals(vararg status: String) = ApiResult.Ok(ProposalPage(status.map(::proposal)))

    private fun rooms(vararg status: String) = ApiResult.Ok(RoomRequestPage(status.map(::room)))

    @Test
    fun tabsFollowTheRightToPropose() {
        assertEquals(listOf(RequestTab.PROPOSALS, RequestTab.ROOMS), requestTabs(true))
        assertEquals(listOf(RequestTab.ROOMS), requestTabs(false))
        // Unbekannt (lädt oder Fehler): beide Reiter, damit ein Push nicht ins Leere führt.
        assertEquals(listOf(RequestTab.PROPOSALS, RequestTab.ROOMS), requestTabs(null))
    }

    @Test
    fun aMissingTabFallsBackToTheFirst() {
        assertEquals(RequestTab.ROOMS, requestTab(RequestTab.PROPOSALS, requestTabs(false)))
        assertEquals(RequestTab.PROPOSALS, requestTab(RequestTab.PROPOSALS, requestTabs(true)))
        assertEquals(RequestTab.ROOMS, requestTab(RequestTab.ROOMS, requestTabs(true)))
    }

    @Test
    fun onlyOpenRequestsCount() {
        assertEquals(2, openProposalCount(proposals("offen", "freigegeben", "offen", "abgelehnt", "in_outlook_eingetragen")))
        assertEquals(1, openRoomRequestCount(rooms("angefragt", "bestaetigt", "abgelehnt", "storniert")))
    }

    @Test
    fun aListThatIsLoadingOrFailedCountsNothing() {
        assertEquals(0, openProposalCount(null))
        assertEquals(0, openRoomRequestCount(null))
        assertEquals(0, openProposalCount(ApiResult.Failure(ApiError.NETWORK)))
        assertEquals(0, openRoomRequestCount(ApiResult.Failure(ApiError.NETWORK)))
    }

    @Test
    fun theTotalAddsBothListsAndSkipsAHiddenTab() {
        val p = proposals("offen", "offen")
        val r = rooms("angefragt")
        assertEquals(3, openRequestCount(true, p, r))
        assertEquals(3, openRequestCount(null, p, r))
        assertEquals(1, openRequestCount(false, p, r))
        assertEquals(0, openRequestCount(true, null, null))
    }
}
