package io.github.sorry4nothing.cevios.ui

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Karte für ein Objekt in einer Liste (Programm, Anlass, Aufgabe, Mitteilung): Fläche `surfaceContainerLow`, Rand 1 dp
 * `outlineVariant`, Ecken 16, Innenabstand 16, kein Schatten. Mit `onClick` ist die ganze Karte tippbar (mindestens 48 dp) und
 * trägt rechts einen Chevron; TalkBack liest sie als einen Satz (`description`, sonst der zusammengeführte Inhalt).
 * Keine Karten in Karten, keine farbige Seitenkante; höchstens zwei Chips ([MAX_CHIPS_PER_CARD]).
 */
@Composable
fun CeviCard(
    modifier: Modifier = Modifier,
    description: String? = null,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .pressedOverlay(source, shape)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier)
            .then(
                if (description != null) Modifier.semantics(mergeDescendants = true) { contentDescription = description }
                else if (onClick != null) Modifier.semantics(mergeDescendants = true) {}
                else Modifier,
            ),
    ) {
        Column(
            Modifier.fillMaxWidth().padding(start = Spacing.s4, top = Spacing.s4, bottom = Spacing.s4, end = if (onClick != null) 44.dp else Spacing.s4),
            verticalArrangement = Arrangement.spacedBy(Spacing.s2),
            content = content,
        )
        if (onClick != null) {
            Icon(
                painterResource(R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.CenterEnd).padding(end = Spacing.s3).size(Metrics.icon.dp()),
            )
        }
    }
}

/** Abschnittstitel (`title`) als Überschrift für den Screenreader. */
@Composable
fun SectionTitle(text: String, modifier: Modifier = Modifier) {
    Text(text, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface, modifier = modifier.semantics { heading() })
}

@Composable
fun SectionTitle(@StringRes text: Int, modifier: Modifier = Modifier) = SectionTitle(stringResource(text), modifier)

/**
 * Kopf eines Abschnitts (`sec__h`): Titel als Überschrift, rechts ein ruhiger Textknopf («Alle 7», «Pinnwand»). Der Knopf sagt
 * dem Screenreader den Abschnitt mit, sonst hiesse er in jedem Abschnitt gleich.
 */
@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, actionLabel: String? = null, onAction: (() -> Unit)? = null) {
    Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
        SectionTitle(title, Modifier.weight(1f))
        if (actionLabel != null && onAction != null) TextActionButton(actionLabel, onAction, Modifier.rowAction(actionLabel, title))
    }
}
