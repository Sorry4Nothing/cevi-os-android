package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Label über einem Feld, mit dem Wort «Pflicht» daneben, wenn es eins ist (kein Sternchen). */
@Composable
private fun FieldLabel(label: String, required: Boolean) {
    val scheme = MaterialTheme.colorScheme
    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.Bottom) {
        Text(label, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface)
        if (required) Text(stringResource(R.string.field_required), style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
}

/** Eine Fehlermeldung am Feld: Warnsymbol und ein Satz mit Ursache und Lösung, sofort angesagt. */
@Composable
fun FieldMessage(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier.semantics { liveRegion = LiveRegionMode.Assertive },
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(painterResource(R.drawable.ic_warning), contentDescription = null, tint = scheme.error, modifier = Modifier.padding(top = 1.dp).size(Metrics.smallIcon.dp()))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = scheme.error)
    }
}

/**
 * Auswahlfeld für wenige Werte (Ja und Nein, eine Option): das Label mit «Pflicht», darunter Pillen, bei Fehler der Satz am Feld. Die
 * Gruppe trägt das Label als Namen, jede Pille ist eine Auswahl aus der Gruppe.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ChoiceField(
    label: String,
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier,
    required: Boolean = false,
    enabled: Boolean = true,
    error: String? = null,
) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        FlowRow(
            Modifier.pickGroup(label).semantics { error?.let { this.error(it) } },
            horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            options.forEach { option -> PickPill(option, selected == option, { onSelect(option) }, enabled = enabled) }
        }
        if (error != null) FieldMessage(error)
    }
}

/**
 * Feld, das einen Dialog öffnet (Datum wählen): wie ein Textfeld gezeichnet, der Wert steht als Text im Feld und für den Screenreader als
 * Zustand, rechts das Symbol. Ohne Wert steht `placeholder` da. Fehler und Hinweis stehen darunter wie beim Textfeld.
 */
@Composable
fun PickerField(
    label: String,
    value: String?,
    placeholder: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int = R.drawable.ic_calendar,
    clickLabel: String? = null,
    required: Boolean = false,
    enabled: Boolean = true,
    error: String? = null,
    hint: String? = null,
) {
    val scheme = MaterialTheme.colorScheme
    val colors = MaterialTheme.cevi
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    val shown = value ?: placeholder
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        FieldLabel(label, required)
        Row(
            Modifier
                .fillMaxWidth()
                .heightIn(min = Metrics.textField.dp())
                .focusRing(shape)
                .clip(shape)
                .background(scheme.surfaceContainerLow, shape)
                .border(if (error != null) 2.dp else 1.dp, if (error != null) scheme.error else scheme.outline, shape)
                .pressedOverlay(source, shape)
                .clickable(interactionSource = source, indication = null, enabled = enabled, onClickLabel = clickLabel, role = Role.Button, onClick = onClick)
                .semantics {
                    contentDescription = label
                    stateDescription = shown
                    error?.let { this.error(it) }
                }
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(shown, style = MaterialTheme.typography.bodyLarge, color = if (value == null) scheme.onSurfaceVariant else scheme.onSurface, modifier = Modifier.weight(1f))
            Icon(painterResource(icon), contentDescription = null, tint = colors.accent, modifier = Modifier.size(Metrics.icon.dp()))
        }
        if (error != null) FieldMessage(error)
        else if (hint != null) Text(hint, style = MaterialTheme.typography.bodyMedium, color = scheme.onSurfaceVariant)
    }
}
