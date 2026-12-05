package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.ProgramList
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.standTime
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * T1: die Termine mit Anmeldung aus «Mein Kalender» in vier Abschnitten (offen, angemeldet, noch nicht offen, geschlossen). Die Liste ist
 * die der Programme; dieser Bildschirm lädt nichts selbst. Ein Satz erklärt den Unterschied zu «Programme». Ein Tipp auf eine Karte öffnet
 * die Anmeldung (T2); bei geschlossener Anmeldung zeigt sie die abgegebenen Antworten.
 */
@Composable
fun EventsScreen(
    state: ApiResult<ProgramList>?,
    refreshing: Boolean,
    staleSince: Long?,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    /** Konto eines Kindes (T1-K): nur Stand; ein Tipp öffnet das Programm (`onOpen` bekommt dessen ID), nie die Anmeldung. */
    child: Boolean = false,
) {
    val refreshLabel = stringResource(R.string.refresh)
    // Das Herunterziehen erreichen nicht alle; für TalkBack und Schalterzugriff gibt es dieselbe Aktion als Menüeintrag.
    Column(Modifier.fillMaxSize().semantics { customActions = listOf(CustomAccessibilityAction(refreshLabel) { onRefresh(); true }) }) {
        Header(title = stringResource(R.string.events_title), focusOnTitle = true)
        when (state) {
            null -> CardSkeleton(stringResource(R.string.events_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry)
            is ApiResult.Ok -> {
                val sections = eventSections(state.value.programs)
                val childSections = if (child) childEventSections(state.value.programs) else null
                if (if (childSections != null) childSections.isEmpty else sections.isEmpty) {
                    StatePage(R.drawable.ic_calendar_plus, stringResource(R.string.events_empty_title), stringResource(R.string.events_empty_text)) {
                        OutlinedPillButton(refreshLabel, onRefresh)
                    }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                        if (staleSince != null) {
                            StandBar(stringResource(R.string.stand_offline_at, standTime(staleSince)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5))
                        }
                        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) { if (childSections != null) ChildEventList(childSections, onOpen) else EventList(sections, onOpen) }
                    }
                }
            }
        }
    }
}

@Composable
private fun EventList(sections: EventSections, onOpen: (String) -> Unit) {
    val listState = rememberLazyListState()
    ReselectToTop(listState)
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        item(key = "intro") { Text(stringResource(R.string.events_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        section(R.string.events_section_open, sections.open, onOpen)
        section(R.string.events_section_registered, sections.registered, onOpen)
        section(R.string.events_section_not_yet, sections.notYet, onOpen)
        section(R.string.events_section_closed, sections.closed, onOpen)
    }
}

/** T1-K: ein Satz zum Anmelden, dann «Du bist angemeldet» und «Bald». */
@Composable
private fun ChildEventList(sections: ChildEventSections, onOpenProgram: (String) -> Unit) {
    val listState = rememberLazyListState()
    ReselectToTop(listState)
    LazyColumn(
        Modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
    ) {
        item(key = "intro") { Text(stringResource(R.string.child_events_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        childSection(R.string.child_events_section_registered, sections.registered, onOpenProgram)
        childSection(R.string.child_events_section_soon, sections.soon, onOpenProgram)
    }
}

private fun LazyListScope.childSection(title: Int, entries: List<EventEntry>, onOpenProgram: (String) -> Unit) {
    if (entries.isEmpty()) return
    item(key = "section-$title") { SectionTitle(title, Modifier.padding(top = Spacing.s2)) }
    items(entries, key = { "$title-${it.program.id}" }) { EventCard(it, onOpen = { _ -> onOpenProgram(it.program.id) }, child = true) }
}

private fun LazyListScope.section(title: Int, entries: List<EventEntry>, onOpen: (String) -> Unit) {
    if (entries.isEmpty()) return
    item(key = "section-$title") { SectionTitle(title, Modifier.padding(top = Spacing.s2)) }
    items(entries, key = { "$title-${it.program.id}" }) { EventCard(it, onOpen) }
}

/** Das Etikett als Satz: «2 Kinder angemeldet», «1 von 2 angemeldet», «Ab Fr 1.1.2027». */
@Composable
internal fun eventChipText(chip: EventChip): String = when (chip.text) {
    EventChipText.REGISTERED -> stringResource(R.string.event_registered)
    EventChipText.ALL_REGISTERED -> pluralStringResource(R.plurals.event_children_registered, chip.count, chip.count)
    EventChipText.PARTLY -> stringResource(R.string.event_partly_registered, chip.count, chip.total)
    EventChipText.NOT_REGISTERED -> stringResource(R.string.event_not_registered)
    EventChipText.NOT_YET_FROM -> stringResource(R.string.event_not_yet_from, chip.date.orEmpty())
    EventChipText.NOT_YET -> stringResource(R.string.event_not_yet)
    EventChipText.CLOSED -> stringResource(R.string.event_closed)
}

/** Titel, Zeit, Ort, ein Etikett zum Stand der Anmeldung und der Anmeldeschluss. TalkBack liest die Karte als einen Satz. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCard(entry: EventEntry, onOpen: (String) -> Unit, child: Boolean = false) {
    val program = entry.program
    val event = entry.event
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    val whenText = eventWhen(program, stringResource(R.string.word_until))
    val chip = if (child) childEventChip(event) else eventChip(event)
    val chipText = eventChipText(chip)
    val cancelled = stringResource(R.string.status_cancelled)
    // Das Kind meldet nichts an: Der Anmeldeschluss ist Sache der Eltern.
    val deadline = event.deadline?.takeIf { !child && (event.open || event.status == "noch_nicht_offen") }?.let { stringResource(R.string.event_deadline_short, eventDeadlineShort(it)) }
    val spoken = listOfNotNull(program.title, whenText.ifEmpty { null }, program.location, chipText, if (program.cancelled) cancelled else null, deadline).joinToString(", ")
    CeviCard(description = spoken, onClick = { onOpen(event.id) }, onClickLabel = stringResource(if (child) R.string.program_open else R.string.events_open)) {
        Text(program.title, style = MaterialTheme.typography.titleMedium)
        if (whenText.isNotEmpty()) Text(whenText, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = muted)
        program.location?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
        FlowRow(Modifier.padding(top = Spacing.s1), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            StatusChip(chip.kind, chipText)
            if (program.cancelled) StatusChip(io.github.sorry4nothing.cevios.ui.ChipKind.NO, cancelled)
        }
        deadline?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
    }
}
