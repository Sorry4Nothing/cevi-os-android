package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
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
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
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
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PickerField
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.ToggleRow
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import java.time.LocalDate

private const val TITLE_MAX = 120

/**
 * T3: «Termin vorschlagen» in zwei Abschnitten, «Wann und was» und «Wer soll den Termin sehen?», die Hauptaktion fest unten. Wer nicht
 * vorschlagen darf, sieht «Kein Zugriff» statt des Formulars. Die Eingabe bleibt bei jedem Fehler stehen; eine Meldung bleibt, bis die
 * Person sie schliesst. Kein Dock.
 */
@Composable
fun ProposalScreen(
    options: ApiResult<ProposalOptions>?,
    draft: ProposalDraft,
    send: ProposalsViewModel.SendState,
    onEdit: ((ProposalDraft) -> ProposalDraft) -> Unit,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_proposal), onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Header(title = stringResource(R.string.proposal_title), back = back, profile = null, titleStyle = MaterialTheme.typography.headlineSmall, focusOnTitle = true)
        when (options) {
            null -> CardSkeleton(stringResource(R.string.proposal_loading), count = 2)
            is ApiResult.Failure -> ErrorState(options.error, onRetry, onToPrograms = onBack, homeLabel = R.string.back_to_proposal)
            is ApiResult.Ok ->
                if (!options.value.mayPropose) {
                    StatePage(R.drawable.ic_lock, stringResource(R.string.proposal_denied_title), stringResource(R.string.proposal_denied_text))
                } else {
                    ProposalForm(options.value.tags, draft, send, onEdit, onSubmit, onUndo, onDismiss)
                }
        }
    }
}

@Composable
private fun ColumnScope.ProposalForm(
    tags: List<ProposalTag>,
    draft: ProposalDraft,
    send: ProposalsViewModel.SendState,
    onEdit: ((ProposalDraft) -> ProposalDraft) -> Unit,
    onSubmit: () -> Unit,
    onUndo: () -> Unit,
    onDismiss: () -> Unit,
) {
    val problems = send.problems.orEmpty()
    var pickingDay by remember { mutableStateOf<DayTarget?>(null) }
    val enabled = !send.running
    Column(
        Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        SendBanner(send, onSubmit, onUndo, onDismiss)
        if (problems.isNotEmpty()) NoticeBanner(NoticeKind.ERROR, stringResource(R.string.proposal_check))
        NoticeBanner(NoticeKind.INFO, stringResource(R.string.proposal_info))
        SectionTitle(R.string.proposal_section_when)
        LabeledTextField(
            stringResource(R.string.proposal_field_title), draft.title, { v -> onEdit { it.copy(title = v) } }, TITLE_MAX,
            enabled = enabled, required = true, showCounter = true, error = if (ProposalProblem.TITLE in problems) stringResource(R.string.proposal_error_title) else null,
        )
        ToggleRow(stringResource(R.string.proposal_field_all_day), draft.allDay, { on -> if (enabled) onEdit { it.copy(allDay = on) } })
        PickerField(
            stringResource(R.string.proposal_field_date), draft.day?.let { pickedDay(it) }, stringResource(R.string.proposal_pick_date),
            { pickingDay = DayTarget.DAY }, clickLabel = stringResource(R.string.proposal_pick_date), required = true, enabled = enabled,
            error = if (ProposalProblem.DAY in problems) stringResource(R.string.proposal_error_day) else null,
        )
        if (draft.allDay) {
            PickerField(
                stringResource(R.string.proposal_field_last_day), (draft.lastDay ?: draft.day)?.let { pickedDay(it) }, stringResource(R.string.proposal_pick_date),
                { pickingDay = DayTarget.LAST }, clickLabel = stringResource(R.string.proposal_pick_date), enabled = enabled,
            )
        } else {
            val timeError = if (ProposalProblem.FROM in problems || ProposalProblem.TO in problems) stringResource(R.string.proposal_error_time) else null
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                LabeledTextField(
                    stringResource(R.string.proposal_field_from), draft.from, { v -> onEdit { it.copy(from = v) } }, 5,
                    Modifier.weight(1f), hint = stringResource(R.string.proposal_field_time_hint), keyboardType = KeyboardType.Number,
                    enabled = enabled, error = timeError.takeIf { ProposalProblem.FROM in problems },
                )
                LabeledTextField(
                    stringResource(R.string.proposal_field_to), draft.to, { v -> onEdit { it.copy(to = v) } }, 5,
                    Modifier.weight(1f), keyboardType = KeyboardType.Number, enabled = enabled, error = timeError.takeIf { ProposalProblem.TO in problems },
                )
            }
        }
        if (ProposalProblem.ORDER in problems) FieldMessage(stringResource(R.string.proposal_error_order))
        if (ProposalProblem.PAST in problems) FieldMessage(stringResource(R.string.proposal_error_past))
        LabeledTextField(
            stringResource(R.string.proposal_field_place), draft.place, { v -> onEdit { it.copy(place = v) } }, TITLE_MAX,
            hint = stringResource(R.string.field_optional), enabled = enabled,
        )
        LabeledTextField(
            stringResource(R.string.proposal_field_description), draft.description, { v -> onEdit { it.copy(description = v) } }, 2000,
            minLines = 3, hint = stringResource(R.string.field_optional), enabled = enabled,
        )
        TargetPicker(tags, draft.tagIds, enabled, onEdit, ProposalProblem.TAGS in problems)
        SlowHint(send.running)
        Spacer(Modifier.height(Spacing.s4))
    }
    ActionBar(
        label = stringResource(R.string.proposal_send), onClick = onSubmit,
        loading = send.running, loadingText = stringResource(R.string.proposal_sending),
    )
    pickingDay?.let { target ->
        CeviDateDialog(
            initial = if (target == DayTarget.DAY) draft.day else draft.lastDay ?: draft.day,
            today = LocalDate.now(SWISS_ZONE),
            onPick = { day -> onEdit { if (target == DayTarget.DAY) it.copy(day = day) else it.copy(lastDay = day) }; pickingDay = null },
            onDismiss = { pickingDay = null },
        )
    }
}

private enum class DayTarget { DAY, LAST }

/**
 * Wer soll den Termin sehen: Abschnitte je Gruppenart, dazu die Schnellwahl «Alle Stufen» und eine Zeile, wer ihn mit der Auswahl
 * sieht. Wer einen Termin sieht, hängt allein an den Gruppen (ODER); es gibt keine Sammelgruppe «alle Stufen».
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TargetPicker(tags: List<ProposalTag>, chosen: Set<String>, enabled: Boolean, onEdit: ((ProposalDraft) -> ProposalDraft) -> Unit, problem: Boolean) {
    SectionTitle(R.string.proposal_field_groups, Modifier.padding(top = Spacing.s2))
    val stagesCount = tags.count { tagSection(it.type) == TagSection.STAGES }
    proposalTagSections(tags).forEach { part ->
        val name = stringResource(sectionTitle(part.section))
        Text(name, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
        FlowRow(Modifier.pickGroup(name), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            // Eine einzige Stufe braucht keine Schnellwahl: Sie wäre dieselbe Wahl zweimal.
            if (part.section == TagSection.STAGES && stagesCount > 1) {
                PickPill(
                    stringResource(R.string.proposal_all_stages), allStagesChosen(tags, chosen),
                    { onEdit { it.copy(tagIds = toggleAllStages(tags, it.tagIds)) } },
                    role = Role.Checkbox, enabled = enabled,
                )
            }
            part.tags.forEach { tag ->
                val picked = tag.id in chosen
                PickPill(tag.name, picked, { onEdit { it.copy(tagIds = if (picked) it.tagIds - tag.id else it.tagIds + tag.id) } }, role = Role.Checkbox, enabled = enabled)
            }
        }
    }
    if (problem) FieldMessage(stringResource(R.string.proposal_error_tags))
    val seen = proposalVisibility(tags, chosen)
    if (seen != ProposalVisibility.NONE) {
        Text(
            stringResource(visibilityText(seen)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

private fun sectionTitle(section: TagSection): Int = when (section) {
    TagSection.STAGES -> R.string.proposal_section_stages
    TagSection.LEADERS -> R.string.proposal_section_leaders
    TagSection.CAMP -> R.string.proposal_section_camp
    TagSection.EVENT -> R.string.proposal_section_event
    TagSection.OTHER -> R.string.proposal_section_other
}

private fun visibilityText(seen: ProposalVisibility): Int = when (seen) {
    ProposalVisibility.STAGES -> R.string.proposal_seen_stages
    ProposalVisibility.LEADERS -> R.string.proposal_seen_leaders
    ProposalVisibility.MEMBERS -> R.string.proposal_seen_members
    ProposalVisibility.STAGES_AND_LEADERS -> R.string.proposal_seen_stages_leaders
    else -> R.string.proposal_seen_mixed
}

@Composable
private fun SendBanner(send: ProposalsViewModel.SendState, onRetry: () -> Unit, onUndo: () -> Unit, onClose: () -> Unit) {
    when {
        send.error != null -> {
            // Beim Limit und ohne Recht hilft ein zweiter Versuch nicht; bei allem anderen bleibt die Eingabe und «Nochmals versuchen» sendet sie erneut.
            val retry = send.code != "VORSCHLAG_LIMIT" && send.error != ApiError.FORBIDDEN
            val text = when {
                send.code == "VORSCHLAG_LIMIT" -> R.string.proposal_limit
                send.error == ApiError.NETWORK -> R.string.proposal_offline
                else -> R.string.proposal_failed
            }
            ActionBanner(if (send.error == ApiError.NETWORK) NoticeKind.WARNING else NoticeKind.ERROR, stringResource(text), if (retry) stringResource(R.string.retry) else null, if (retry) onRetry else null, onClose)
        }
        send.sentId != null -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.proposal_sent), stringResource(R.string.proposal_undo), onUndo, onClose)
        send.undone -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.proposal_undone), null, null, onClose)
    }
}
