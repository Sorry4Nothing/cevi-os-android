package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.DashedButton
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * T4: «Meine Anfragen», die eigenen Terminvorschläge und Raumanfragen, ein Reiter je Art. Oben steht die Aktion zum Neuanlegen (gestrichelt).
 * Der Reiter «Terminvorschläge» und seine Aktion fehlen, wenn die Person keine Termine vorschlagen darf (nicht ausgegraut). Zurückgezogene
 * Raumanfragen (`storniert`) stehen nicht in der Liste. Eine bestätigte Buchung abzusagen fragt nach (D2).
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
        Header(title = stringResource(R.string.requests_title), back = back, profile = null, titleStyle = MaterialTheme.typography.headlineSmall, focusOnTitle = true)
        // Mit einem einzigen Reiter gibt es nichts zu wählen: Die Leiste fehlt.
        if (tabs.size > 1) {
            val name = stringResource(R.string.requests_kind)
            FlowRow(
                Modifier.fillMaxWidth().padding(horizontal = Spacing.s5).pickGroup(name),
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            ) {
                tabs.forEach { entry -> PickPill(stringResource(tabTitle(entry)), entry == tab, { onTab(entry) }, role = Role.Tab) }
            }
        }
        Box(Modifier.weight(1f).padding(top = if (tabs.size > 1) Spacing.s3 else 0.dp)) {
            when (tab) {
                RequestTab.PROPOSALS -> ProposalList(proposals, proposalSend, mayPropose == true, onNewProposal, onWithdraw, onDismissProposal, onRetryProposals, onBack)
                RequestTab.ROOMS -> RoomList(rooms, roomList, onAskRoom, onCancel = { request ->
                    // Eine bestätigte Buchung abzusagen fragt nach; eine offene Anfrage zurückzuziehen nicht (sie lässt sich neu stellen).
                    if (roomStatus(request.status) == RoomStatus.CONFIRMED) confirming = request else onCancelRoom(request)
                }, onDismissRoom, onRetryRooms, onBack)
            }
        }
    }
    confirming?.let { request ->
        ConfirmDialog(
            stringResource(R.string.room_cancel_title),
            stringResource(R.string.room_cancel_text, request.roomName, roomWhen(request.start, request.end)),
            stringResource(R.string.room_cancel_booking),
            onConfirm = { confirming = null; onCancelRoom(request) },
            onDismiss = { confirming = null },
            destructive = true,
            dismissLabel = stringResource(R.string.room_cancel_keep),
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
    mayPropose: Boolean,
    onNew: () -> Unit,
    onWithdraw: (String) -> Unit,
    onDismiss: () -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
) {
    when (mine) {
        null -> CardSkeleton(stringResource(R.string.requests_proposals_loading))
        is ApiResult.Failure -> ErrorState(mine.error, onRetry, onToPrograms = onBack, homeLabel = R.string.requests_back_profile)
        is ApiResult.Ok ->
            Column(Modifier.fillMaxSize()) {
                if (mayPropose) DashedButton(stringResource(R.string.proposal_new), onNew, Modifier.fillMaxWidth().padding(horizontal = Spacing.s5).padding(bottom = Spacing.s3), icon = R.drawable.ic_plus)
                if (mine.value.proposals.isEmpty() && send.error == null) {
                    Box(Modifier.weight(1f)) { StatePage(R.drawable.ic_calendar_plus, stringResource(R.string.requests_proposals_empty_title), stringResource(R.string.proposal_mine_empty)) }
                } else {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        // Zurückziehen ging schief: Die Meldung bleibt, bis die Person sie schliesst.
                        if (send.error != null) ActionBanner(NoticeKind.ERROR, stringResource(R.string.proposal_withdraw_failed), null, null, onDismiss)
                        mine.value.proposals.forEach { ProposalCard(it, onWithdraw) }
                    }
                }
            }
    }
}

@Composable
private fun RoomList(
    mine: ApiResult<RoomRequestPage>?,
    list: RoomsViewModel.ListState,
    onAsk: () -> Unit,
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
            Column(Modifier.fillMaxSize()) {
                DashedButton(stringResource(R.string.room_ask), onAsk, Modifier.fillMaxWidth().padding(horizontal = Spacing.s5).padding(bottom = Spacing.s3), icon = R.drawable.ic_plus)
                if (shown.isEmpty() && list.notice == null) {
                    Box(Modifier.weight(1f)) { StatePage(R.drawable.ic_door, stringResource(R.string.room_list_empty_title), stringResource(R.string.room_list_empty_text)) }
                } else {
                    Column(
                        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        ListBanner(list.notice, onDismiss)
                        shown.forEach { request -> RequestCard(request, running = list.cancelling == request.id, onCancel = { onCancel(request) }) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ListBanner(notice: RoomsViewModel.ListNotice?, onClose: () -> Unit) {
    when (notice) {
        null -> Unit
        RoomsViewModel.ListNotice.WITHDRAWN -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.room_notice_withdrawn), null, null, onClose)
        RoomsViewModel.ListNotice.CANCELLED -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.room_notice_cancelled), null, null, onClose)
        RoomsViewModel.ListNotice.FAILED -> ActionBanner(NoticeKind.ERROR, stringResource(R.string.room_notice_failed), null, null, onClose)
        RoomsViewModel.ListNotice.NOT_POSSIBLE -> ActionBanner(NoticeKind.ERROR, stringResource(R.string.room_notice_not_possible), null, null, onClose)
    }
}

/** Das Etikett einer Anfrage: Symbol und Wort («Wartet auf Entscheid», «Bestätigt», «Abgelehnt»), nie nur Farbe. */
@Composable
private fun RequestChip(state: RequestState) = when (state) {
    RequestState.WAITING -> StatusChip(ChipKind.WAITING, stringResource(R.string.request_waiting))
    RequestState.CONFIRMED -> StatusChip(ChipKind.YES, stringResource(R.string.request_confirmed))
    RequestState.REJECTED -> StatusChip(ChipKind.REJECTED)
}

@Composable
private fun requestStateWord(state: RequestState): String = stringResource(
    when (state) {
        RequestState.WAITING -> R.string.request_waiting
        RequestState.CONFIRMED -> R.string.request_confirmed
        RequestState.REJECTED -> R.string.change_rejected
    },
)

/** Die Karte eines eigenen Vorschlags: Titel, Zeit, für wen, Stand; «Zurückziehen» nur, solange er offen ist. Bei Ablehnung steht die Begründung da. */
@Composable
internal fun ProposalCard(proposal: Proposal, onWithdraw: (String) -> Unit) {
    val state = proposalState(proposal.status)
    val whenText = eventWhen(Program("", proposal.title, "aktiv", proposal.allDay, proposal.start, proposal.end, proposal.dayFrom, proposal.dayTo), stringResource(R.string.word_until))
    val (kind, names) = proposalAudience(proposal.tags)
    val and = stringResource(R.string.word_and)
    val joined = joinNames(names, and)
    val audience = when (kind) {
        AudienceKind.STAGES -> stringResource(R.string.proposal_for_stages, joined)
        AudienceKind.LEADERS -> stringResource(R.string.proposal_for_leaders, joined)
        AudienceKind.GROUPS -> stringResource(R.string.proposal_for_groups, joined)
        AudienceKind.NONE -> null
    }
    val inCalendar = proposal.status == "in_outlook_eingetragen"
    val reason = proposal.reason?.takeIf { it.isNotBlank() && state == RequestState.REJECTED }?.let { stringResource(R.string.proposal_reason, it) }
    val note = if (inCalendar) stringResource(R.string.proposal_in_calendar) else null
    val spoken = listOfNotNull(proposal.title, whenText.ifEmpty { null }, audience, requestStateWord(state), note, reason).joinToString(". ")
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
        CeviCard(description = spoken) {
            Text(proposal.title, style = MaterialTheme.typography.titleMedium)
            if (whenText.isNotEmpty()) Text(whenText, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
            audience?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            Row(Modifier.padding(top = Spacing.s1)) { RequestChip(state) }
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            reason?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            if (proposal.status == "offen") {
                val description = stringResource(R.string.proposal_withdraw_label, proposal.title)
                TextActionButton(stringResource(R.string.proposal_withdraw), { onWithdraw(proposal.id) }, Modifier.semantics { contentDescription = description })
            }
        }
    }
}

/** Die Karte einer Raumanfrage: Raum, Zeit, Zweck, Stand; «Zurückziehen» (offen) oder «Buchung absagen» (bestätigt), solange die Zeit nicht vorbei ist. */
@Composable
internal fun RequestCard(request: RoomRequest, running: Boolean, onCancel: () -> Unit) {
    val state = roomRequestState(request.status)
    val whenText = roomWhen(request.start, request.end)
    val reason = request.reason?.takeIf { it.isNotBlank() && state == RequestState.REJECTED }?.let { stringResource(R.string.room_reason, it) }
    val spoken = listOfNotNull(request.roomName, whenText, request.purpose, requestStateWord(state), reason).joinToString(". ")
    // Der Text der Karte ist ein Satz für den Screenreader; der Knopf darunter bleibt eigenständig.
    CeviCard(description = spoken) {
        Text(request.roomName, style = MaterialTheme.typography.titleMedium)
        Text(whenText, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(request.purpose, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(Modifier.padding(top = Spacing.s1)) { RequestChip(state) }
        reason?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
        when {
            running -> Row(
                Modifier.heightIn(min = 48.dp).semantics { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spinner(size = 20.dp, color = MaterialTheme.cevi.accent)
                Text(stringResource(R.string.room_cancelling), style = MaterialTheme.typography.bodyMedium)
            }
            canCancelRequest(request) -> {
                val open = roomStatus(request.status) == RoomStatus.OPEN
                val description = stringResource(if (open) R.string.room_withdraw_label else R.string.room_cancel_booking_label, request.roomName)
                TextActionButton(
                    stringResource(if (open) R.string.room_withdraw else R.string.room_cancel_booking), onCancel,
                    Modifier.semantics { contentDescription = description },
                )
            }
        }
    }
}
