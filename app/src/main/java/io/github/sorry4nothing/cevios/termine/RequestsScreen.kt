package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.lager.ConfirmDialog
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * «Meine Anfragen»: die eigenen Terminvorschläge und Raumanfragen auf einem Bildschirm, ein Reiter je Art. Jeder Reiter hat unten die
 * Aktion zum Neuanlegen, die in das jeweilige Formular führt. Der Reiter «Terminvorschläge» und seine Aktion fehlen, wenn die Person
 * keine Termine vorschlagen darf (nicht ausgegraut). Zurückgezogene Raumanfragen (`storniert`) stehen nicht in der Liste.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RequestsScreen(
    wantedTab: RequestTab,
    mayPropose: Boolean?,
    onTab: (RequestTab) -> Unit,
    proposals: ApiResult<ProposalPage>?,
    proposalSend: ProposalsViewModel.SendState,
    rooms: ApiResult<RoomRequestPage>?,
    roomList: RoomsViewModel.ListState,
    onNewProposal: () -> Unit,
    onWithdraw: (String) -> Unit,
    onDismissProposal: () -> Unit,
    onAskRoom: () -> Unit,
    onCancelRoom: (RoomRequest) -> Unit,
    onDismissRoom: () -> Unit,
    onRetryProposals: () -> Unit,
    onRetryRooms: () -> Unit,
    onBack: () -> Unit,
) {
    val tabs = requestTabs(mayPropose)
    val tab = requestTab(wantedTab, tabs)
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.requests_back_profile), onBack)
    var confirming by remember { mutableStateOf<RoomRequest?>(null) }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Header(title = stringResource(R.string.requests_title), back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true)
        // Mit einem einzigen Reiter gibt es nichts zu wählen: Die Leiste fehlt.
        if (tabs.size > 1) {
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.s5).selectableGroup(),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                tabs.forEach { entry ->
                    PickPill(stringResource(tabTitle(entry)), entry == tab, { onTab(entry) }, role = Role.Tab)
                }
            }
        }
        Box(Modifier.weight(1f).padding(top = if (tabs.size > 1) Spacing.s3 else 0.dp)) {
            when (tab) {
                RequestTab.PROPOSALS -> ProposalList(proposals, proposalSend, onWithdraw, onDismissProposal, onRetryProposals, onBack)
                RequestTab.ROOMS -> RoomList(rooms, roomList, onCancel = { request ->
                    // Eine bestätigte Buchung abzusagen fragt nach; eine offene Anfrage zurückzuziehen nicht (sie lässt sich neu stellen).
                    if (roomStatus(request.status) == RoomStatus.CONFIRMED) confirming = request else onCancelRoom(request)
                }, onDismissRoom, onRetryRooms, onBack)
            }
        }
        // Die Aktion gehört zum Reiter; bei einem Ladefehler der Liste fehlt sie, wie bisher.
        val action = when (tab) {
            RequestTab.PROPOSALS -> if (mayPropose == true && proposals !is ApiResult.Failure) R.string.proposal_new to onNewProposal else null
            RequestTab.ROOMS -> if (rooms !is ApiResult.Failure) R.string.room_ask to onAskRoom else null
        }
        action?.let { (label, onClick) ->
            Box(Modifier.fillMaxWidth().padding(horizontal = Spacing.s5, vertical = Spacing.s3)) {
                PrimaryButton(stringResource(label), onClick, Modifier.fillMaxWidth(), icon = R.drawable.ic_plus)
            }
        }
    }
    confirming?.let { request ->
        ConfirmDialog(
            stringResource(R.string.room_cancel_title),
            stringResource(R.string.room_cancel_text, request.roomName, roomWhenSpoken(request.start, request.end)),
            stringResource(R.string.room_cancel_booking),
            onConfirm = { confirming = null; onCancelRoom(request) },
            onDismiss = { confirming = null },
        )
    }
}

private fun tabTitle(tab: RequestTab): Int = when (tab) {
    RequestTab.PROPOSALS -> R.string.requests_tab_proposals
    RequestTab.ROOMS -> R.string.requests_tab_rooms
}

@Composable
private fun ProposalList(
    mine: ApiResult<ProposalPage>?,
    send: ProposalsViewModel.SendState,
    onWithdraw: (String) -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    when (mine) {
        null -> CardSkeleton(stringResource(R.string.requests_proposals_loading))
        is ApiResult.Failure -> ErrorState(mine.error, onRetry, onToPrograms = onBack, homeLabel = R.string.requests_back_profile)
        is ApiResult.Ok ->
            if (mine.value.proposals.isEmpty() && send.error == null) {
                StatePage(R.drawable.ic_calendar_plus, stringResource(R.string.requests_proposals_empty_title), stringResource(R.string.proposal_mine_empty))
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    // Zurückziehen ging schief: Die Meldung bleibt, bis die Person sie schliesst.
                    if (send.error != null) {
                        ActionBanner(NoticeKind.ERROR, stringResource(R.string.proposal_withdraw_failed), null, null, onDismiss)
                    }
                    mine.value.proposals.forEach { ProposalCard(it, onWithdraw) }
                    Spacer(Modifier.height(Spacing.s2))
                }
            }
    }
}

@Composable
private fun RoomList(
    mine: ApiResult<RoomRequestPage>?,
    list: RoomsViewModel.ListState,
    onCancel: (RoomRequest) -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    when (mine) {
        null -> CardSkeleton(stringResource(R.string.room_list_loading))
        is ApiResult.Failure -> ErrorState(mine.error, onRetry, onToPrograms = onBack, homeLabel = R.string.requests_back_profile)
        is ApiResult.Ok -> {
            val shown = mine.value.requests.filter { roomStatus(it.status) != RoomStatus.CANCELLED }
            if (shown.isEmpty() && list.notice == null) {
                StatePage(R.drawable.ic_door, stringResource(R.string.room_list_empty_title), stringResource(R.string.room_list_empty_text))
            } else {
                Column(
                    Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    ListBanner(list.notice, onDismiss)
                    shown.forEach { request -> RequestCard(request, running = list.cancelling == request.id, onCancel = { onCancel(request) }) }
                    Spacer(Modifier.height(Spacing.s2))
                }
            }
        }
    }
}
