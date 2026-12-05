package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviDateDialog
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.FieldMessage
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.PickerField
import io.github.sorry4nothing.cevios.ui.RadioRow
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import java.time.LocalDate

private const val BUSY = "RAUM_BELEGT"

/**
 * T5: «Raum anfragen»: Raum aus der Liste, Zeit am selben Tag, Zweck, die Hauptaktion fest unten. Die Eingabe bleibt bei jedem Fehler stehen;
 * eine Meldung bleibt, bis die Person sie schliesst. Ohne Räume steht ein Satz statt des Formulars. Kein Dock.
 */
@Composable
fun RoomRequestScreen(
    rooms: ApiResult<RoomPage>?,
    draft: RoomDraft,
    send: RoomsViewModel.SendState,
    onEdit: ((RoomDraft) -> RoomDraft) -> Unit,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.room_back_list), onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Header(title = stringResource(R.string.room_ask), back = back, profile = null, titleStyle = MaterialTheme.typography.headlineSmall, focusOnTitle = true)
        when (rooms) {
            null -> CardSkeleton(stringResource(R.string.room_loading), count = 2)
            is ApiResult.Failure -> ErrorState(rooms.error, onRetry, onToPrograms = onBack, homeLabel = R.string.room_back_list)
            is ApiResult.Ok ->
                if (rooms.value.rooms.isEmpty()) {
                    StatePage(R.drawable.ic_door, stringResource(R.string.room_empty_title), stringResource(R.string.room_empty_text))
                } else {
                    RoomForm(rooms.value.rooms, draft, send, onEdit, onSubmit, onUndo, onDismiss)
                }
        }
    }
}

@Composable
private fun ColumnScope.RoomForm(
    rooms: List<Room>,
    draft: RoomDraft,
    send: RoomsViewModel.SendState,
    onEdit: ((RoomDraft) -> RoomDraft) -> Unit,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val problems = send.problems.orEmpty()
    var pickingDay by remember { mutableStateOf(false) }
    val enabled = !send.running
    val timeError = if (RoomProblem.FROM in problems || RoomProblem.TO in problems) stringResource(R.string.room_error_time) else null
    val fromError = when {
        RoomProblem.FROM in problems -> timeError
        send.code == BUSY -> stringResource(R.string.room_busy_field)
        RoomProblem.PAST in problems -> stringResource(R.string.room_error_past)
        else -> null
    }
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        RoomSendBanner(send, onSubmit, onUndo, onDismiss)
        if (problems.isNotEmpty()) NoticeBanner(NoticeKind.ERROR, stringResource(R.string.room_check))
        NoticeBanner(NoticeKind.INFO, stringResource(R.string.room_info))
        SectionTitle(R.string.room_field_room)
        val roomName = stringResource(R.string.room_field_room)
        Column(Modifier.pickGroup(roomName)) {
            rooms.forEach { room ->
                val approver = room.team?.let { stringResource(R.string.room_confirmed_by_team, it.name) } ?: stringResource(R.string.room_confirmed_by_leadership)
                val detail = listOfNotNull(approver, room.place?.takeIf { it.isNotBlank() }).joinToString(", ")
                RadioRow(room.name, detail, room.id == draft.roomId, { if (enabled) onEdit { it.copy(roomId = room.id) } }, enabled = enabled)
            }
        }
        if (RoomProblem.ROOM in problems) FieldMessage(stringResource(R.string.room_error_room))
        SectionTitle(R.string.room_section_when, Modifier.padding(top = Spacing.s2))
        PickerField(
            stringResource(R.string.room_field_date), draft.day?.let { pickedDay(it) }, stringResource(R.string.proposal_pick_date),
            { pickingDay = true }, clickLabel = stringResource(R.string.proposal_pick_date), required = true, enabled = enabled,
            error = if (RoomProblem.DAY in problems) stringResource(R.string.room_error_day) else null,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            LabeledTextField(
                stringResource(R.string.room_field_from), draft.from, { v -> onEdit { it.copy(from = v) } }, 5,
                Modifier.weight(1f), hint = stringResource(R.string.room_field_time_hint), keyboardType = KeyboardType.Number, enabled = enabled, error = fromError,
            )
            LabeledTextField(
                stringResource(R.string.room_field_to), draft.to, { v -> onEdit { it.copy(to = v) } }, 5,
                Modifier.weight(1f), keyboardType = KeyboardType.Number, enabled = enabled, error = timeError.takeIf { RoomProblem.TO in problems },
            )
        }
        if (RoomProblem.ORDER in problems) FieldMessage(stringResource(R.string.room_error_order))
        SectionTitle(R.string.room_field_purpose, Modifier.padding(top = Spacing.s2))
        LabeledTextField(
            stringResource(R.string.room_field_purpose), draft.purpose, { v -> onEdit { it.copy(purpose = oneLine(v)) } }, ROOM_PURPOSE_MAX,
            hint = stringResource(R.string.room_field_purpose_hint), enabled = enabled, required = true, showCounter = true,
            error = if (RoomProblem.PURPOSE in problems) stringResource(R.string.room_error_purpose) else null,
        )
        SlowHint(send.running)
        Spacer(Modifier.height(Spacing.s4))
    }
    ActionBar(label = stringResource(R.string.room_send), onClick = onSubmit, loading = send.running, loadingText = stringResource(R.string.room_sending))
    if (pickingDay) {
        CeviDateDialog(
            initial = draft.day,
            today = LocalDate.now(SWISS_ZONE),
            onPick = { day -> onEdit { it.copy(day = day) }; pickingDay = false },
            onDismiss = { pickingDay = false },
        )
    }
}

@Composable
private fun RoomSendBanner(send: RoomsViewModel.SendState, onRetry: () -> Unit, onUndo: () -> Unit, onClose: () -> Unit) {
    when {
        // «Belegt» steht am Zeitfeld, nicht als Banner.
        send.error != null && send.code == BUSY -> Unit
        send.error != null -> {
            val (kind, text) = when {
                send.code == "ANFRAGE_LIMIT" -> NoticeKind.ERROR to R.string.room_limit
                send.code == "ZEIT_VERGANGEN" -> NoticeKind.ERROR to R.string.room_error_past
                send.code == "ZEIT_ZU_LANG" -> NoticeKind.ERROR to R.string.room_too_long
                send.error == ApiError.NOT_FOUND -> NoticeKind.ERROR to R.string.room_gone
                send.error == ApiError.NETWORK -> NoticeKind.WARNING to R.string.room_offline
                else -> NoticeKind.ERROR to R.string.room_failed
            }
            // Ein zweiter Versuch hilft nur, wenn nichts an der Eingabe zu ändern ist: bei Netz und bei unbekannten Fehlern.
            val retry = send.code == null && send.error != ApiError.NOT_FOUND && send.error != ApiError.FORBIDDEN
            ActionBanner(kind, stringResource(text), if (retry) stringResource(R.string.retry) else null, if (retry) onRetry else null, onClose)
        }
        send.sentId != null -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.room_sent), stringResource(R.string.room_undo), onUndo, onClose)
        send.undone -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.room_undone), null, null, onClose)
    }
}
