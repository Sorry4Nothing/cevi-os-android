package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.Avatar
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ChoiceField
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

private const val TEXT_LIMIT = 500

/**
 * T2: Anmeldung zu einem Anlass. Je Teilnehmende (ein Kind oder die Person selbst) ein Abschnitt; wer schon angemeldet ist, steht
 * zusammengeklappt unter «Schon angemeldet». Die Zusatzfelder der Leitung zeigen Fehler am Feld, die Hauptaktion steht fest unten (bei
 * einer einzigen Person in der Aktionsleiste, sonst am Abschnitt). Ist die Anmeldung zu, bleiben die abgegebenen Antworten lesbar. Kein Dock.
 */
@Composable
fun EventScreen(
    form: ApiResult<EventForm>?,
    states: Map<String, EventViewModel.ParticipantState>,
    place: String?,
    backLabel: String,
    onAnswer: (childId: String?, key: String, value: JsonElement) -> Unit,
    onText: (childId: String?, key: String, text: String) -> Unit,
    onSubmit: (childId: String?) -> Unit,
    onUnregister: (childId: String?) -> Unit,
    onDismiss: (childId: String?) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
) {
    val back = HeaderButton(R.drawable.ic_back, backLabel, onBack)
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        when (form) {
            null -> {
                Header(title = null, back = back, profile = null)
                CardSkeleton(stringResource(R.string.anlass_loading), count = 2)
            }
            is ApiResult.Failure -> {
                Header(title = null, back = back, profile = null)
                ErrorState(form.error, onRetry, onToPrograms = onBack, homeLabel = R.string.back_label_plain, notFoundText = R.string.anlass_gone_text)
            }
            is ApiResult.Ok -> EventContent(form.value, states, place, back, onAnswer, onText, onSubmit, onUnregister, onDismiss)
        }
    }
}

@Composable
private fun ColumnScope.EventContent(
    form: EventForm,
    states: Map<String, EventViewModel.ParticipantState>,
    place: String?,
    back: HeaderButton,
    onAnswer: (String?, String, JsonElement) -> Unit,
    onText: (String?, String, String) -> Unit,
    onSubmit: (String?) -> Unit,
    onUnregister: (String?) -> Unit,
    onDismiss: (String?) -> Unit,
) {
    val anyRegistered = form.participants.any { it.registration?.registered == true }
    val subtitle = listOf(eventWhenForm(form, stringResource(R.string.word_until)), place.orEmpty()).filter { it.isNotEmpty() }.joinToString(", ").ifEmpty { null }
    // Wer zum Ändern aufgeklappt ist: Der Schlüssel ist die Kind-ID, für die Person selbst «person».
    var editing by rememberSaveable { mutableStateOf(setOf<String>()) }
    val stateOf = { person: EventParticipant -> states[EventViewModel.keyOf(person.childId)] ?: EventViewModel.ParticipantState() }
    // Nach einer gespeicherten Änderung klappt der Abschnitt wieder zu.
    form.participants.forEach { person ->
        val key = EventViewModel.keyOf(person.childId)
        LaunchedEffect(stateOf(person).done) { if (stateOf(person).done == EventViewModel.Done.CHANGED) editing = editing - key }
    }
    Header(title = form.title, subtitle = subtitle, back = back, profile = null, titleStyle = MaterialTheme.typography.headlineSmall, focusOnTitle = true)
    when {
        // Zu und niemand angemeldet: nur der Satz, kein Knopf.
        !form.open && !anyRegistered -> StatePage(R.drawable.ic_lock, stringResource(R.string.anlass_closed_title), stringResource(R.string.anlass_closed_text))
        form.participants.isEmpty() -> StatePage(R.drawable.ic_group, stringResource(R.string.anlass_no_participants_title), stringResource(R.string.anlass_no_participants_text))
        else -> {
            val editable = if (form.open) form.participants.filter { it.registration?.registered != true || EventViewModel.keyOf(it.childId) in editing } else emptyList()
            val single = editable.singleOrNull()
            Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                IntroLine(form)
                form.participants.forEach { person ->
                    ResultBanner(person, stateOf(person), { retry(stateOf(person), person.childId, onSubmit, onUnregister) }, { onSubmit(person.childId) }, { onUnregister(person.childId) }, { onDismiss(person.childId) })
                }
                val registered = form.participants.filter { it.registration?.registered == true }
                if (form.open && registered.isNotEmpty()) {
                    SectionTitle(R.string.anlass_already_registered)
                    registered.forEach { person ->
                        val key = EventViewModel.keyOf(person.childId)
                        val state = stateOf(person)
                        RegisteredRow(person, state.running, key in editing, { editing = editing + key }, { onUnregister(person.childId) })
                        if (key in editing) PersonForm(form, person, state, single != person, onAnswer, onText, onSubmit, true)
                    }
                }
                form.participants.filter { it.registration?.registered != true }.forEach { person ->
                    if (form.open) PersonForm(form, person, stateOf(person), single != person, onAnswer, onText, onSubmit, false) else ClosedPerson(form, person)
                }
                if (!form.open) registered.forEach { ClosedPerson(form, it) }
                Spacer(Modifier.height(Spacing.s4))
            }
            if (single != null) {
                val registered = single.registration?.registered == true
                val state = stateOf(single)
                ActionBar(
                    label = if (registered) stringResource(R.string.anlass_submit_change) else stringResource(R.string.anlass_register_named, single.name),
                    onClick = { onSubmit(single.childId) },
                    note = stringResource(R.string.anlass_no_mail),
                    loading = state.running && state.action == EventAction.SUBMIT,
                    loadingText = stringResource(R.string.anlass_saving),
                )
            }
        }
    }
}

private fun retry(state: EventViewModel.ParticipantState, childId: String?, submit: (String?) -> Unit, unregister: (String?) -> Unit) {
    if (state.action == EventAction.UNREGISTER) unregister(childId) else submit(childId)
}

@Composable
private fun IntroLine(form: EventForm) {
    val deadline = form.deadline?.let { eventDeadlineShort(it) }
    val perChild = form.participants.count { it.childId != null } > 1
    val text = when {
        !form.open -> {
            val closed = if (deadline != null) stringResource(R.string.anlass_closed_since, deadline) else stringResource(R.string.anlass_closed_plain)
            stringResource(R.string.anlass_closed_ask, closed)
        }
        deadline != null && perChild -> stringResource(R.string.anlass_deadline_children, deadline)
        deadline != null -> stringResource(R.string.anlass_deadline_short, deadline)
        else -> null
    }
    if (text != null) {
        if (!form.open) NoticeBanner(NoticeKind.INFO, text)
        else Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Eine schon angemeldete Person: Name, Tag der Anmeldung, Stand als Wort; «Antworten ändern» klappt das Formular auf, «Abmelden» meldet ab. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RegisteredRow(person: EventParticipant, running: Boolean, expanded: Boolean, onChange: () -> Unit, onUnregister: () -> Unit) {
    val day = registrationDay(person.registration?.changedAt)
    val sub = day?.let { stringResource(R.string.anlass_registered_on, it) }
    val registered = stringResource(R.string.anlass_registered)
    CeviCard(description = listOfNotNull(person.name, sub, registered).joinToString(", ")) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
            Avatar(person.name, size = 40.dp)
            Column(Modifier.weight(1f)) {
                Text(person.name, style = MaterialTheme.typography.titleMedium)
                sub?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            }
            StatusChip(ChipKind.YES, registered)
        }
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            if (!expanded) OutlinedPillButton(stringResource(R.string.anlass_change_answers), onChange, enabled = !running)
            TextActionButton(stringResource(R.string.anlass_unregister_named, person.name), onUnregister, enabled = !running)
        }
    }
}

/** Der Abschnitt einer Person: Name, Stand, «Aus deinem Konto», die Felder der Leitung und, wenn mehrere Personen offen sind, die eigene Aktion. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun PersonForm(
    form: EventForm,
    person: EventParticipant,
    state: EventViewModel.ParticipantState,
    ownButton: Boolean,
    onAnswer: (String?, String, JsonElement) -> Unit,
    onText: (String?, String, String) -> Unit,
    onSubmit: (String?) -> Unit,
    registered: Boolean,
) {
    val id = person.childId
    val problems = state.problems.orEmpty()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        if (!registered) {
            SectionTitle(person.name)
            StatusChip(ChipKind.PENDING, stringResource(R.string.event_not_registered))
        }
        if (problems.isNotEmpty()) NoticeBanner(NoticeKind.ERROR, stringResource(R.string.anlass_check))
        if (!registered && person.account.isNotEmpty()) AccountCard(person.account)
        val firstProblem = form.fields.firstOrNull { it.key in problems }?.key
        form.fields.forEach { field ->
            FieldInput(field, state.answers[field.key], field.key in problems, field.key == firstProblem, state.attempts, state.running, { onAnswer(id, field.key, it) }, { onText(id, field.key, it) })
        }
        NoticeBanner(NoticeKind.INFO, stringResource(R.string.anlass_no_health))
        if (ownButton) {
            PrimaryButton(
                if (registered) stringResource(R.string.anlass_submit_change) else stringResource(R.string.anlass_register_named, person.name),
                { onSubmit(id) }, Modifier.fillMaxWidth(),
                loading = state.running && state.action == EventAction.SUBMIT, loadingText = stringResource(R.string.anlass_saving),
            )
            Text(stringResource(R.string.anlass_no_mail), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        SlowHint(state.running)
    }
}

/** Nach dem Anmeldeschluss: Name, Stand und die abgegebenen Antworten, nur lesen. */
@Composable
private fun ClosedPerson(form: EventForm, person: EventParticipant) {
    val registered = person.registration?.registered == true
    val yes = stringResource(R.string.anlass_yes)
    val no = stringResource(R.string.anlass_no)
    val answers = if (registered) form.fields.mapNotNull { f -> answerShown(f, person.registration?.answers.orEmpty()[f.key], yes, no)?.let { f.label to it } } else emptyList()
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        SectionTitle(person.name)
        if (registered) StatusChip(ChipKind.YES, stringResource(R.string.anlass_registered)) else StatusChip(ChipKind.NO, stringResource(R.string.anlass_not_registered_closed))
        if (answers.isNotEmpty()) {
            CeviCard(description = answers.joinToString(". ") { "${it.first}: ${it.second}" }) {
                answers.forEach { (label, value) ->
                    Text("$label: $value", style = MaterialTheme.typography.bodyLarge)
                }
            }
        }
    }
}

/** Erfolg mit «Rückgängig», Fehler mit eigenem Satz je Grund; «Nochmals versuchen» nur, wo es helfen kann, und es wiederholt die letzte Aktion. */
@Composable
private fun ResultBanner(
    person: EventParticipant,
    state: EventViewModel.ParticipantState,
    onRetry: () -> Unit,
    onUndoRegister: () -> Unit,
    onUndoUnregister: () -> Unit,
    onClose: () -> Unit,
) {
    val error = state.error
    when {
        error != null -> {
            val failure = eventFailure(error, state.rejected)
            val text = when (failure) {
                EventFailure.CLOSED -> stringResource(R.string.anlass_closed_text)
                EventFailure.NOT_TARGET -> stringResource(R.string.anlass_not_target, person.name)
                EventFailure.GONE -> stringResource(R.string.anlass_gone_text)
                EventFailure.TOO_MANY -> stringResource(R.string.anlass_too_many)
                EventFailure.REJECTED -> stringResource(R.string.anlass_rejected)
                EventFailure.OFFLINE -> stringResource(R.string.anlass_offline)
                EventFailure.OTHER -> stringResource(R.string.anlass_failed)
            }
            ActionBanner(NoticeKind.ERROR, text, if (failure.retryable()) stringResource(R.string.retry) else null, if (failure.retryable()) onRetry else null, onClose)
        }
        state.done == EventViewModel.Done.REGISTERED -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.anlass_done_registered, person.name), stringResource(R.string.undo), onUndoUnregister, onClose)
        state.done == EventViewModel.Done.CHANGED -> ActionBanner(NoticeKind.SUCCESS, stringResource(R.string.anlass_done_changed), null, null, onClose)
        state.done == EventViewModel.Done.UNREGISTERED -> ActionBanner(NoticeKind.INFO, stringResource(R.string.anlass_done_unregistered, person.name), stringResource(R.string.undo), onUndoRegister, onClose)
    }
}

/** «Aus deinem Konto»: nur lesbar. Was nicht stimmt, ändert die Person im Profil. */
@Composable
private fun AccountCard(values: List<AccountValue>) {
    CeviCard {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
            Icon(painterResource(R.drawable.ic_lock), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(20.dp))
            SectionTitle(R.string.anlass_account)
        }
        values.forEach { value -> Text("${value.label}: ${value.value}", style = MaterialTheme.typography.bodyLarge) }
        Text(stringResource(R.string.anlass_account_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/**
 * Ein Feld der Leitung: Pflicht trägt das Wort «Pflicht», Freiwilliges «(freiwillig)». Der Fehler steht am Feld; beim ersten Fehlerfeld
 * springt die Ansicht hin und, bei einem Textfeld, der Fokus.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun FieldInput(
    field: EventField,
    answer: JsonElement?,
    problem: Boolean,
    first: Boolean,
    attempt: Int,
    busy: Boolean,
    onAnswer: (JsonElement) -> Unit,
    onText: (String) -> Unit,
) {
    val label = if (field.required) field.label else stringResource(R.string.anlass_optional, field.label)
    val scroll = remember { BringIntoViewRequester() }
    val focus = remember { FocusRequester() }
    LaunchedEffect(attempt, first) {
        if (first && problem) {
            scroll.bringIntoView()
            if (field.type == "text") runCatching { focus.requestFocus() }
        }
    }
    Column(Modifier.bringIntoViewRequester(scroll)) {
        when (field.type) {
            "text" -> LabeledTextField(
                label, answer?.asAnswerText().orEmpty(), onText, TEXT_LIMIT, enabled = !busy, required = field.required,
                error = if (problem) stringResource(R.string.anlass_error_text) else null, focusRequester = focus,
            )
            "ja_nein" -> {
                val yes = stringResource(R.string.anlass_yes)
                val no = stringResource(R.string.anlass_no)
                val chosen = answer?.asAnswerBoolean()?.let { if (it) yes else no }
                ChoiceField(
                    label, listOf(yes, no), chosen, { onAnswer(JsonPrimitive(it == yes)) }, required = field.required, enabled = !busy,
                    error = if (problem) stringResource(R.string.anlass_error_choice) else null,
                )
            }
            else -> ChoiceField(
                label, field.options, answer?.asAnswerText(), { onAnswer(JsonPrimitive(it)) }, required = field.required, enabled = !busy,
                error = if (problem) stringResource(R.string.anlass_error_choice) else null,
            )
        }
    }
}
