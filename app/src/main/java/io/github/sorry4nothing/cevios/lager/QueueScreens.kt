package io.github.sorry4nothing.cevios.lager

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.LocalAreaSubtitle
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StandKind
import io.github.sorry4nothing.cevios.ui.standKind
import io.github.sorry4nothing.cevios.ui.standText
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.rowAction
import io.github.sorry4nothing.cevios.ui.theme.cevi
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.ConflictActions
import io.github.sorry4nothing.cevios.ui.ConflictCompare
import io.github.sorry4nothing.cevios.ui.ConflictField
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val TIME = DateTimeFormatter.ofPattern("HH:mm")
private val DAY = DateTimeFormatter.ofPattern("d.M.")
private val SWISS_ZONE = ZoneId.of("Europe/Zurich")

@Composable
private fun timeText(millis: Long): String {
    val at = Instant.ofEpochMilli(millis).atZone(SWISS_ZONE)
    val time = TIME.format(at)
    return if (at.toLocalDate() == LocalDate.now(SWISS_ZONE)) stringResource(R.string.change_time_today, time) else "${DAY.format(at)} $time"
}

@StringRes
private fun reasonText(code: String?) = when (code) {
    "KEINE_BERECHTIGUNG" -> R.string.change_reason_forbidden
    "NICHT_GEFUNDEN" -> R.string.change_reason_not_found
    "LAGER_GESCHLOSSEN" -> R.string.change_reason_closed
    "UNGUELTIGE_EINGABE", "OPERATION_UNBEKANNT" -> R.string.change_reason_invalid
    else -> R.string.change_reason_unknown
}

@Composable
private fun StateChip(change: QueuedChange) = when (change.state) {
    ChangeState.WAITING -> StatusChip(ChipKind.WAITING)
    ChangeState.SENT -> StatusChip(ChipKind.SENT)
    ChangeState.CONFLICT -> StatusChip(ChipKind.CONFLICT)
    ChangeState.REJECTED -> StatusChip(ChipKind.REJECTED)
}

/**
 * Warteschlange (Entwurf U6): Was ohne Netz entstanden ist, mit dem Stand je Änderung. Gesendete Änderungen bleiben sichtbar, bis
 * die Person den Bildschirm verlässt. Konflikte und Ablehnungen bleiben, bis sie entschieden sind.
 */
@Composable
fun QueueScreen(
    queue: QueueState,
    online: Boolean,
    onSendNow: () -> Unit,
    onDecide: (QueuedChange) -> Unit,
    onDiscard: (QueuedChange) -> Unit,
    onBack: () -> Unit,
) {
    val offline = !online || queue.offline
    Column(Modifier.fillMaxSize()) {
        Header(
            title = stringResource(R.string.queue_title),
            subtitle = LocalAreaSubtitle.current,
            back = HeaderButton(R.drawable.ic_back, LocalMoreBack.current ?: stringResource(R.string.back_to_camp), onBack),
            focusOnTitle = true,
        )
        if (queue.changes.isEmpty()) {
            StatePage(R.drawable.ic_check, stringResource(R.string.queue_empty_title), stringResource(R.string.queue_empty_text))
            return@Column
        }
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s3),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            // Eine Stand-Leiste statt eines Banners (Board U6): «Ohne Netz, 2 Änderungen warten».
            val kind = standKind(queue.needsDecision.size, queue.waiting, offline)
            if (kind != StandKind.NONE) {
                StandBar(standText(kind, if (queue.needsDecision.isNotEmpty()) queue.needsDecision.size else queue.waiting, LocalStaleSince.current), kind.icon)
            }
            ListGroup {
                queue.changes.forEachIndexed { index, change ->
                    if (index > 0) ListDivider()
                    ChangeRow(change, onDecide, onDiscard)
                }
            }
            Text(
                stringResource(R.string.queue_memory_hint),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = Spacing.s2),
            )
        }
        Column(
            Modifier.fillMaxWidth().padding(horizontal = Spacing.s5, vertical = Spacing.s3),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            // Ohne wartende Änderung gibt es nichts zu senden: Der Knopf fehlt, statt grau dazustehen.
            if (queue.waiting > 0 || queue.sending) {
                PrimaryButton(
                    stringResource(R.string.queue_send_now),
                    onSendNow,
                    Modifier.fillMaxWidth(),
                    loading = queue.sending,
                    loadingText = stringResource(R.string.queue_sending),
                )
            }
            if (offline && queue.waiting > 0) {
                Text(stringResource(R.string.queue_send_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun ChangeRow(change: QueuedChange, onDecide: (QueuedChange) -> Unit, onDiscard: (QueuedChange) -> Unit) {
    val decides = change.state == ChangeState.CONFLICT
    val reason = if (change.state == ChangeState.REJECTED) stringResource(reasonText(change.code)) else null
    val time = timeText(change.createdAt)
    val shape = MaterialTheme.shapes.medium
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .then(if (decides) Modifier.focusRing(shape).clickable(onClickLabel = stringResource(R.string.change_decide), role = Role.Button) { onDecide(change) } else Modifier)
            .padding(horizontal = Spacing.s4, vertical = Spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(change.summary, style = MaterialTheme.typography.bodyLarge)
            Text(listOfNotNull(time, reason).joinToString(". "), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        StateChip(change)
        if (decides) {
            val decide = stringResource(R.string.change_decide)
            TextActionButton(decide, { onDecide(change) }, Modifier.rowAction(decide, change.summary))
        }
        if (change.state == ChangeState.REJECTED) {
            val discard = stringResource(R.string.change_discard)
            TextActionButton(discard, { onDiscard(change) }, Modifier.rowAction(discard, change.summary))
        }
    }
}

/**
 * Konflikt (Entwurf U7): «Deine Fassung» und «Aktuelle Fassung» untereinander, Unterschiede mit Fläche und dem Wort «anders».
 * Dazu drei Wege: «Meine behalten» (Haupt), «Aktuelle übernehmen» und «Später entscheiden» (zurück, die Änderung bleibt in der
 * Warteschlange). Ohne Warteschlange (Konflikt bei einer direkten Änderung) gibt es keinen Weg zurück: Die Person entscheidet.
 */
@Composable
fun ConflictScreen(change: QueuedChange, onKeepMine: () -> Unit, onTakeCurrent: () -> Unit, onBack: (() -> Unit)?) {
    val empty = stringResource(R.string.conflict_empty_value)
    val fields = conflictRows(change).map { row ->
        ConflictField(
            row.label,
            row.mine?.let { conflictValue(row.key, it) } ?: empty,
            row.current?.let { conflictValue(row.key, it) } ?: empty,
            row.differs,
        )
    }
    val mineMeta = stringResource(R.string.conflict_meta_mine, timeText(change.createdAt))
    Column(Modifier.fillMaxSize()) {
        Header(
            title = stringResource(R.string.conflict_title),
            subtitle = change.summary,
            // Der Weg zurück heisst, was er tut (Board U7): «Später entscheiden». Die Änderung bleibt, wo sie war.
            back = onBack?.let { HeaderButton(R.drawable.ic_back, stringResource(R.string.conflict_later), it) },
            titleStyle = MaterialTheme.typography.headlineSmall,
            focusOnTitle = true,
        )
        Column(
            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s5),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Text(stringResource(R.string.conflict_intro), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
            ConflictCompare(fields, mineMeta = mineMeta)
        }
        // Der dritte Weg, «Später entscheiden», ist der Zurück-Knopf im Kopf (Board U7), nicht noch einmal ein Knopf unten.
        ConflictActions(onKeepMine, onTakeCurrent, null, Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s3))
    }
}

/** Werte, die die API als Wort der Maschine schickt, in Worten der Person: Status, Ja und Nein, Daten. */
@Composable
private fun conflictValue(key: String, raw: String): String = when (key) {
    "status" -> stringResource(
        when (raw) {
            "besprochen" -> R.string.agenda_done
            "neu" -> R.string.inbox_status_new
            "in_arbeit" -> R.string.inbox_status_progress
            else -> statusText(TaskStatus.from(raw))
        },
    )
    "art" -> when (raw) {
        "lagerleitung" -> stringResource(R.string.meeting_kind_leadership)
        "team" -> stringResource(R.string.meeting_kind_team)
        else -> raw
    }
    "stern", "laufend", "wichtig", "angeheftet", "geschlossen" -> stringResource(if (raw == "true") R.string.button_yes else R.string.button_no)
    "frist", "spaeterAb", "datum" -> formatDayLong(raw)
    "sichtbarAb", "sichtbarBis" -> instantToDay(raw)?.let(::formatDayLong) ?: raw
    else -> raw
}
