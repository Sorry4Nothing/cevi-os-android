package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

private const val DISABLED_ALPHA = 0.5f

/**
 * Schalter nach dem Entwurf (`cv-switch`): 52 × 32 dp. An ist `accent` mit einem Häkchen im Daumen, aus ist ein ruhiger Rand mit
 * kleinem Daumen. Der Zustand steht in Stellung, Grösse des Daumens und Häkchen, nie nur in der Farbe. Er selbst nimmt keine
 * Berührung an: Die ganze Zeile ist die Trefferfläche ([SwitchRow], [ToggleRow]).
 */
@Composable
fun CeviSwitch(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val scheme = MaterialTheme.colorScheme
    val colors = MaterialTheme.cevi
    val height = Metrics.switchHeight.dp()
    val factor = height.value / 32f
    val track = if (checked) colors.accent else scheme.surfaceContainerHigh
    val line = if (checked) colors.accent else scheme.outline
    Box(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .size(Metrics.switchWidth.dp(), height)
            .background(track, Pill)
            .border(2.dp, line, Pill),
    ) {
        Box(
            Modifier.fillMaxSize().padding(if (checked) (2 * factor).dp else (4 * factor).dp),
            contentAlignment = if (checked) Alignment.CenterEnd else Alignment.CenterStart,
        ) {
            if (checked) {
                Box(Modifier.size((24 * factor).dp).background(colors.onAccent, Pill), contentAlignment = Alignment.Center) {
                    Icon(painterResource(R.drawable.ic_check_selected), contentDescription = null, tint = colors.accent, modifier = Modifier.size((16 * factor).dp))
                }
            } else {
                Box(Modifier.size((20 * factor).dp).background(scheme.outline, Pill))
            }
        }
    }
}

/** Kästchen (`cv-box`): 24 dp, Rand `outline`; gewählt `accent` mit Häkchen. */
@Composable
fun CeviCheckbox(checked: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.cevi
    val size = Metrics.box.dp()
    val shape = RoundedCornerShape(6.dp)
    Box(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .size(size)
            .then(
                if (checked) Modifier.background(colors.accent, shape).border(2.dp, colors.accent, shape)
                else Modifier.border(2.dp, MaterialTheme.colorScheme.outline, shape),
            ),
        contentAlignment = Alignment.Center,
    ) {
        if (checked) Icon(painterResource(R.drawable.ic_check_selected), contentDescription = null, tint = colors.onAccent, modifier = Modifier.size(size * 0.75f))
    }
}

/** Radio (`cv-radio`): Ring `outline`; gewählt `accent` mit Punkt. */
@Composable
fun CeviRadio(selected: Boolean, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val colors = MaterialTheme.cevi
    val size = Metrics.box.dp()
    Box(
        modifier
            .alpha(if (enabled) 1f else DISABLED_ALPHA)
            .size(size)
            .border(2.dp, if (selected) colors.accent else MaterialTheme.colorScheme.outline, Pill),
        contentAlignment = Alignment.Center,
    ) {
        if (selected) Box(Modifier.size(size * 0.5f).background(colors.accent, Pill))
    }
}

/** Zeile mit Schalter: Die ganze Zeile ist die Trefferfläche (mindestens 48 dp); der Screenreader hört «Schalter» und den Zustand. */
@Composable
fun SwitchRow(
    @DrawableRes icon: Int,
    title: String,
    hint: String?,
    checked: Boolean,
    enabled: Boolean,
    onChange: (Boolean) -> Unit,
) {
    val shape = MaterialTheme.shapes.medium
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .pressedOverlay(source, shape)
            .toggleable(value = checked, enabled = enabled, role = Role.Switch, interactionSource = source, indication = null, onValueChange = onChange)
            .padding(horizontal = 14.dp, vertical = Spacing.s2),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.icon.dp()))
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            hint?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        CeviSwitch(checked, enabled = enabled)
    }
}

/** Ein Schalter mit Text ohne Icon (Rolle «Schalter»); der Zustand steht im Schalter selbst, nicht nur in der Farbe. */
@Composable
fun ToggleRow(label: String, checked: Boolean, onChange: (Boolean) -> Unit, modifier: Modifier = Modifier) {
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .pressedOverlay(source, shape)
            .toggleable(value = checked, role = Role.Switch, interactionSource = source, indication = null, onValueChange = onChange),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        CeviSwitch(checked)
    }
}

/** Eine Zeile mit Kästchen (mindestens 48 dp); der Screenreader hört Name, Angabe und Zustand als einen Satz. */
@Composable
fun CheckRow(label: String, detail: String?, checked: Boolean, onToggle: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .pressedOverlay(source, shape)
            .toggleable(value = checked, enabled = enabled, role = Role.Checkbox, interactionSource = source, indication = null, onValueChange = { onToggle() })
            .padding(horizontal = Spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CeviCheckbox(checked, enabled = enabled)
        Column(Modifier.weight(1f).padding(vertical = Spacing.s2)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}

/** Eine Zeile mit Radio, Teil einer `selectableGroup()` (Auswahl aus wenigen festen Werten, zum Beispiel «Darstellung»). */
@Composable
fun RadioRow(label: String, detail: String?, selected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) {
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .pressedOverlay(source, shape)
            .selectable(selected = selected, enabled = enabled, role = Role.RadioButton, interactionSource = source, indication = null, onClick = onSelect)
            .padding(horizontal = Spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CeviRadio(selected, enabled = enabled)
        Column(Modifier.weight(1f).padding(vertical = Spacing.s2)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            detail?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
