package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

/** «Dezember» im laufenden Jahr, «Januar 2027» in einem anderen: Das Jahr steht nur, wenn der Monat nicht im laufenden Jahr liegt. */
fun monthHeading(date: LocalDate, today: LocalDate): String {
    val month = date.month.getDisplayName(TextStyle.FULL_STANDALONE, Locale.GERMAN)
    return if (date.year == today.year) month else "$month ${date.year}"
}

/** Ab so grosser Schrift (nahe 200 %) steht das Datum über den Karten statt links daneben. */
fun timelineStacks(fontScale: Float): Boolean = fontScale >= Metrics.TIMELINE_STACKS_AT

/** Ob vor diesem Tag eine neue Monatsüberschrift steht: beim ersten Tag und bei jedem Wechsel des Monats. */
fun startsNewMonth(previous: LocalDate?, current: LocalDate?): Boolean =
    current != null && (previous == null || previous.year != current.year || previous.month != current.month)

/** Monatsüberschrift in der Zeitleiste; eine Überschrift für den Screenreader. */
@Composable
fun TimelineMonth(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        modifier = modifier.padding(start = Spacing.s1, top = Spacing.s1, bottom = Spacing.s2).semantics { heading() },
    )
}

/**
 * Ein Tag der Zeitleiste: links Wochentag in `accent` und Datum, darunter eine senkrechte Linie bis zum nächsten Tag, rechts die
 * Karten dieses Tages. Bei 200 % Schrift steht das Datum über den Karten in einer Zeile («Sa 28») und die Linie entfällt.
 * `spokenDate` ist der ausgeschriebene Tag für den Screenreader («Mittwoch, 25. November»): «MI 25» läse er sonst als Kürzel.
 */
@Composable
fun TimelineDay(
    weekday: String?,
    dayOfMonth: String?,
    spokenDate: String?,
    isLast: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val stacked = timelineStacks(LocalDensity.current.fontScale)
    val dateModifier = if (spokenDate != null) Modifier.clearAndSetSemantics { contentDescription = spokenDate } else Modifier
    if (stacked) {
        Column(modifier, verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            if (weekday != null && dayOfMonth != null) {
                Row(dateModifier.padding(horizontal = Spacing.s1), horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.Bottom) {
                    Text(weekday, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.cevi.accent)
                    Text(dayOfMonth, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Column(Modifier.padding(bottom = if (isLast) 0.dp else Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) { content() }
        }
    } else {
        Row(modifier.height(IntrinsicSize.Min), horizontalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            Column(Modifier.width(52.dp).fillMaxHeight().then(dateModifier), horizontalAlignment = Alignment.CenterHorizontally) {
                if (weekday != null && dayOfMonth != null) {
                    Text(weekday, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.cevi.accent)
                    Text(
                        dayOfMonth,
                        style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (!isLast) {
                    Box(
                        Modifier.padding(vertical = 8.dp).width(2.dp).weight(1f)
                            .background(MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(1.dp)),
                    )
                }
            }
            Column(Modifier.weight(1f).padding(bottom = if (isLast) 0.dp else 18.dp), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) { content() }
        }
    }
}
