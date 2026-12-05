package io.github.sorry4nothing.cevios.termine

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.ProgramList
import io.github.sorry4nothing.cevios.programs.dayAndMonth
import io.github.sorry4nothing.cevios.programs.listTime
import io.github.sorry4nothing.cevios.programs.startDay
import io.github.sorry4nothing.cevios.programs.weekdayLong
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.EmptyState
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.LoadingSkeleton
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * «Anlässe»: die Termine mit Anmeldung aus «Mein Kalender» in drei Abschnitten (offen, angemeldet, geschlossen). Die Liste ist die der
 * Programme; dieser Bildschirm lädt nichts selbst. Ein Tipp auf eine Karte öffnet die Anmeldung (K4); bei geschlossener Anmeldung zeigt
 * sie nur den Stand.
 */
@Composable
fun EventsScreen(
    state: ApiResult<ProgramList>?,
    refreshing: Boolean,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
) {
    val refreshLabel = stringResource(R.string.refresh)
    // Das Herunterziehen erreichen nicht alle; für TalkBack und Schalterzugriff gibt es dieselbe Aktion als Menüeintrag.
    Column(Modifier.fillMaxSize().semantics { customActions = listOf(CustomAccessibilityAction(refreshLabel) { onRefresh(); true }) }) {
        Header(title = stringResource(R.string.events_title), focusOnTitle = true)
        when (state) {
            null -> LoadingSkeleton(stringResource(R.string.events_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry)
            is ApiResult.Ok -> {
                val sections = eventSections(state.value.programs)
                if (sections.isEmpty) {
                    EmptyState(R.drawable.ic_calendar_plus, stringResource(R.string.events_empty_title), stringResource(R.string.events_empty_text), actionLabel = stringResource(R.string.refresh), onAction = onRefresh)
                } else {
                    PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh) {
                        EventList(sections, onOpen)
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
        section(R.string.events_section_open, sections.open, onOpen)
        section(R.string.events_section_registered, sections.registered, onOpen)
        section(R.string.events_section_closed, sections.closed, onOpen)
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.section(title: Int, entries: List<EventEntry>, onOpen: (String) -> Unit) {
    if (entries.isEmpty()) return
    item(key = "section-$title") {
        Text(
            stringResource(title), style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(top = Spacing.s2).semantics { heading() },
        )
    }
    items(entries, key = { "$title-${it.program.id}" }) { EventCard(it, onOpen) }
}

/** Titel, Zeit, Ort und der Stand der Anmeldung als Chip (Symbol und Wort); bei offener Anmeldung der Anmeldeschluss. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun EventCard(entry: EventEntry, onOpen: (String) -> Unit) {
    val program = entry.program
    val event = entry.event
    val shape = MaterialTheme.shapes.medium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .fillMaxWidth()
            .focusRing(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = stringResource(R.string.events_open)) { onOpen(event.id) }
            .padding(horizontal = Spacing.s4, vertical = Spacing.s3),
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
    ) {
        Text(program.title, style = MaterialTheme.typography.titleMedium)
        val day = program.startDay()
        val whenText = listOfNotNull(day?.let { "${weekdayLong(it)}, ${dayAndMonth(it)}" }, listTime(program)).joinToString(", ")
        Text(whenText, style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = muted)
        program.location?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
        FlowRow(Modifier.padding(top = Spacing.s1), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            when {
                event.registered -> StatusChip(ChipKind.YES, stringResource(R.string.event_registered))
                event.open -> StatusChip(ChipKind.PENDING, stringResource(R.string.event_not_registered))
                else -> StatusChip(ChipKind.NO, stringResource(R.string.event_closed))
            }
            if (program.cancelled) StatusChip(ChipKind.NO, stringResource(R.string.status_cancelled))
        }
        event.deadline?.let { Text(stringResource(R.string.event_deadline, eventDeadlineText(it)), style = MaterialTheme.typography.bodyMedium, color = muted) }
    }
}
