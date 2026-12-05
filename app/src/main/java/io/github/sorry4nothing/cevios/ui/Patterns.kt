package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

// ---------------------------------------------------------------------------------------------------------------------
// Konflikt
// ---------------------------------------------------------------------------------------------------------------------

/** Ein Feld in der Gegenüberstellung: lesbare Werte (nie IDs) und ob sie sich unterscheiden. */
class ConflictField(val label: String, val mine: String, val current: String, val differs: Boolean)

/** Der Satz, den TalkBack zu einem Feld liest: «Titel: Küche putzen, anders». */
fun conflictFieldSpoken(label: String, value: String, differs: Boolean, differsWord: String): String =
    "$label: $value" + if (differs) ", $differsWord" else ""

/**
 * Konflikt: zwei Fassungen **untereinander**, «Deine Fassung» und «Aktuelle Fassung», jeweils mit Person und Zeit (`meta`), wo sie
 * bekannt sind. Abweichende Felder haben die Fläche `warningContainer` und das Wort «anders», damit der Unterschied nie nur in der
 * Farbe steht.
 */
@Composable
fun ConflictCompare(
    fields: List<ConflictField>,
    modifier: Modifier = Modifier,
    mineMeta: String? = null,
    currentMeta: String? = null,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        ConflictVersion(stringResource(R.string.conflict_mine), mineMeta, fields, mine = true)
        ConflictVersion(stringResource(R.string.conflict_current), currentMeta, fields, mine = false)
    }
}

@Composable
private fun ConflictVersion(title: String, meta: String?, fields: List<ConflictField>, mine: Boolean) {
    val scheme = MaterialTheme.colorScheme
    val differs = stringResource(R.string.conflict_differs)
    val shape = MaterialTheme.shapes.medium
    Column(
        Modifier.fillMaxWidth().background(scheme.surfaceContainerLow, shape).border(1.dp, scheme.outlineVariant, shape).padding(horizontal = Spacing.s4, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface, modifier = Modifier.semantics { heading() })
            meta?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
        }
        fields.forEach { field ->
            val value = if (mine) field.mine else field.current
            Column(
                Modifier
                    .fillMaxWidth()
                    .then(if (field.differs) Modifier.background(MaterialTheme.cevi.warningContainer, MaterialTheme.shapes.small).padding(horizontal = 10.dp, vertical = 8.dp) else Modifier)
                    .semantics(mergeDescendants = true) { contentDescription = conflictFieldSpoken(field.label, value, field.differs, differs) },
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                val content = if (field.differs) MaterialTheme.cevi.onWarningContainer else scheme.onSurface
                Text(field.label, style = MaterialTheme.typography.bodyMedium, color = if (field.differs) content else scheme.onSurfaceVariant)
                Text(value, style = MaterialTheme.typography.bodyLarge, color = content)
                if (field.differs) Text(differs, style = MaterialTheme.typography.labelMedium, color = content)
            }
        }
    }
}

/**
 * Die drei Wege: «Meine behalten» (Haupt), «Aktuelle übernehmen» (Neben), «Später entscheiden» (zurück; die Änderung bleibt in der
 * Warteschlange). Es gibt immer einen Weg zurück, wo es eine Warteschlange gibt: Ohne `onLater` fehlt der dritte Weg.
 */
@Composable
fun ConflictActions(onKeepMine: () -> Unit, onTakeCurrent: () -> Unit, onLater: (() -> Unit)?, modifier: Modifier = Modifier) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        PrimaryButton(stringResource(R.string.conflict_keep_mine), onKeepMine, Modifier.fillMaxWidth())
        OutlinedPillButton(stringResource(R.string.conflict_take_current), onTakeCurrent, Modifier.fillMaxWidth())
        onLater?.let { TextActionButton(stringResource(R.string.conflict_later), it, Modifier.fillMaxWidth()) }
    }
}

// ---------------------------------------------------------------------------------------------------------------------
// Raster (Zeitplan, Schichtplan)
// ---------------------------------------------------------------------------------------------------------------------

/** Breite der Zeitspalte im Raster. */
val SlotTimeWidth = 64.dp

/**
 * Ein Eintrag im einspaltigen Raster: links die Zeit (64 dp, tabellarische Ziffern), rechts die Karte. Bei grosser Schrift steht
 * die Zeit über der Karte. Kein Raster mit mehreren Spalten, keine Tablet-Fassung; Tage stehen als Abschnitte mit Überschrift.
 */
@Composable
fun ScheduleSlot(time: String, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val timeStyle = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum")
    if (rememberStacked()) {
        Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Text(time, style = timeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(horizontal = Spacing.s1))
            content()
        }
    } else {
        Row(modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Text(time, style = timeStyle, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.width(SlotTimeWidth).padding(top = 14.dp))
            Box(Modifier.weight(1f)) { content() }
        }
    }
}

/** Lücken und offene Dienste als Chip «n Dienste offen»: mit Wort, nie nur Farbe. */
@Composable
fun OpenDutiesChip(count: Int, modifier: Modifier = Modifier) {
    StatusChip(ChipKind.REVIEW, pluralStringResource(R.plurals.duties_open, count, count), modifier)
}

// ---------------------------------------------------------------------------------------------------------------------
// Kanban in einer Spalte
// ---------------------------------------------------------------------------------------------------------------------

/** Die Abschnitte des Kanbans in dieser Reihenfolge; «Blockiert» heisst der Aufgabenstatus, der auf etwas wartet. */
enum class KanbanSectionKind(val key: String) { OPEN("offen"), IN_PROGRESS("in_arbeit"), BLOCKED("blockiert"), DONE("erledigt") }

/**
 * Abschnitt des Kanbans: aufklappbare Überschrift mit Zahl (Offen, In Arbeit, Blockiert, Erledigt). Der Knopf ist eine Zeile von
 * mindestens 48 dp; TalkBack hört «eingeklappt» oder «ausgeklappt». Die Karten darin wechseln den Status über [KanbanMoveButton].
 */
@Composable
fun KanbanSection(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val scheme = MaterialTheme.colorScheme
    val state = stringResource(if (expanded) R.string.state_expanded else R.string.state_collapsed)
    val source = remember { MutableInteractionSource() }
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .focusRing(MaterialTheme.shapes.small)
                .clip(MaterialTheme.shapes.small)
                .pressedOverlay(source, MaterialTheme.shapes.small)
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onToggle)
                .semantics(mergeDescendants = true) {
                    stateDescription = state
                    heading()
                },
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = scheme.onSurface)
            Box(
                Modifier.heightIn(min = Metrics.count.dp()).widthIn(min = Metrics.count.dp()).background(scheme.surfaceContainerHigh, Pill).padding(horizontal = 6.dp),
                contentAlignment = Alignment.Center,
            ) { Text(count.toString(), style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"), color = scheme.onSurface) }
            Box(Modifier.weight(1f))
            Icon(
                painterResource(if (expanded) R.drawable.ic_chevron_up else R.drawable.ic_chevron_down),
                contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(Metrics.icon.dp()),
            )
        }
        if (expanded) content()
    }
}

/** «Verschieben nach …»: der sichtbare Knopf, mit dem eine Karte den Status wechselt (öffnet ein Blatt), nie nur durch Ziehen. */
@Composable
fun KanbanMoveButton(taskTitle: String?, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val label = stringResource(R.string.kanban_move)
    OutlinedPillButton(label, onClick, modifier.rowAction(label, taskTitle), icon = R.drawable.ic_swap)
}

// ---------------------------------------------------------------------------------------------------------------------
// Fortschritt
// ---------------------------------------------------------------------------------------------------------------------

/** Anteil eines Downloads in Prozent, 0 bis 100; `null`, wenn die Grösse nicht bekannt ist (dann steht ein Ladekreis mit Wort). */
fun progressPercent(done: Long, total: Long?): Int? =
    if (total == null || total <= 0L) null else (done.coerceIn(0L, total) * 100L / total).toInt()

/**
 * Fortschritt für Downloads: mit bekannter Grösse ein Balken `accent` auf `surfaceContainerHigh`, die Prozent als Wort und
 * «Abbrechen»; ohne bekannte Grösse ein Ladekreis mit Wort. Der Screenreader hört den Wert als Bereich (0 bis 100).
 */
@Composable
fun CeviProgress(label: String, percent: Int?, onCancel: (() -> Unit)?, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        if (percent == null) {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                Spinner(size = Metrics.icon.dp(), color = MaterialTheme.cevi.accent)
                Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface)
            }
        } else {
            val shown = percent.coerceIn(0, 100)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(label, style = MaterialTheme.typography.bodyLarge, color = scheme.onSurface, modifier = Modifier.weight(1f))
                Text(stringResource(R.string.progress_percent, shown), style = MaterialTheme.typography.bodyMedium.copy(fontFeatureSettings = "tnum"), color = scheme.onSurfaceVariant)
            }
            Box(
                Modifier
                    .fillMaxWidth()
                    .heightIn(min = 8.dp)
                    .background(scheme.surfaceContainerHigh, Pill)
                    .semantics { progressBarRangeInfo = ProgressBarRangeInfo(shown / 100f, 0f..1f) },
            ) {
                Box(Modifier.fillMaxWidth(shown / 100f).heightIn(min = 8.dp).background(MaterialTheme.cevi.accent, Pill))
            }
        }
        onCancel?.let { TextActionButton(stringResource(R.string.cancel), it) }
    }
}
