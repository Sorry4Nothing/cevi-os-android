package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.cevi

private val ListRowHeight = 56.dp

/** Eine gruppierte Liste (Profil, Einstellungen, «Mehr», Auswahlblätter): Fläche `surfaceContainerLow`, Rand 1 dp, Ecken 16. */
@Composable
fun ListGroup(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    val shape = MaterialTheme.shapes.medium
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape),
    ) { content() }
}

/** Trennlinie zwischen zwei Zeilen einer [ListGroup]. */
@Composable
fun ListDivider() = HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

/**
 * Zeile in einer [ListGroup]: mindestens 56 dp, Icon links in `accent`, Titel und eine Zeile Zweittext, rechts ein Wert, Chevron,
 * Schalter (`trailing`) oder Ladekreis. Ohne `onClick` ist sie nur Anzeige. `danger` setzt Titel und Icon in `error` (Abmelden,
 * immer zuletzt). Bei grosser Schrift rutschen Zweittext und Wert unter den Titel.
 */
@Composable
fun ListRow(
    @DrawableRes icon: Int?,
    title: String,
    value: String? = null,
    onClick: (() -> Unit)? = null,
    clickLabel: String? = null,
    chevron: Boolean = false,
    loading: Boolean = false,
    subtitle: String? = null,
    danger: Boolean = false,
    trailing: (@Composable () -> Unit)? = null,
) {
    val working = stringResource(R.string.working)
    val scheme = MaterialTheme.colorScheme
    val accent = MaterialTheme.cevi.accent
    val tint = if (danger) scheme.error else accent
    val stacked = rememberStacked()
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = ListRowHeight)
            .then(
                if (onClick != null) {
                    Modifier
                        .focusRing(RectangleShape)
                        .pressedOverlay(source, RectangleShape)
                        .clickable(interactionSource = source, indication = null, enabled = !loading, onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                        .semantics { if (loading) stateDescription = working }
                } else {
                    Modifier.semantics(mergeDescendants = true) {}
                },
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (loading) Spinner(size = Metrics.icon.dp(), color = accent)
        else icon?.let { Icon(painterResource(it), contentDescription = null, tint = tint, modifier = Modifier.size(Metrics.icon.dp())) }
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = if (danger) scheme.error else scheme.onSurface)
            subtitle?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
            if (stacked) value?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
        }
        if (!stacked) value?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant) }
        trailing?.invoke()
        if (chevron) Icon(painterResource(R.drawable.ic_chevron_right), contentDescription = null, tint = scheme.onSurfaceVariant, modifier = Modifier.size(Metrics.icon.dp()))
    }
}

/** Kachel im Blatt «Mehr» und in Menüs (`cv-tile`): 52 dp hoch, Ecken 12, Fläche `surfaceContainer`, Icon in `accent`, rechts Marke. */
@Composable
fun TileRow(
    @DrawableRes icon: Int,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    mark: (@Composable () -> Unit)? = null,
) {
    val shape = RoundedCornerShape(12.dp)
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = 52.dp)
            .focusRing(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .pressedOverlay(source, shape)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.icon.dp()))
        Text(text, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
        mark?.invoke()
    }
}
