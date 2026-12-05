package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Gruppe von Auswahlpillen mit Namen für den Screenreader: kurz, als Satzteil («Kommst du?»). Reiterleisten (`Role.Tab`) brauchen
 * keinen Namen, wenn die Beschriftung schon im Titel steht: dort genügt `selectableGroup()`.
 */
fun Modifier.pickGroup(name: String): Modifier = selectableGroup().semantics { contentDescription = name }

/** Ab so vielen Werten öffnet statt der Pillen ein Auswahlblatt mit Suche (Design System, Komponente «Pille»). */
const val PILLS_MAX_VALUES = 5

/** Pillen für wenige feste Werte, Blatt mit Suche ab sechs. */
fun fitsAsPills(valueCount: Int): Boolean = valueCount <= PILLS_MAX_VALUES

/**
 * Auswahlpille: offen mit Rand `outline`, gewählt in `accent` mit Häkchen. Der Zustand steht in Farbe, Häkchen und für den
 * Screenreader als «ausgewählt»; die Pille ist mindestens 48 dp hoch (bei 200 %: 64). Gedrückt zeigt `state-pressed`, deaktiviert
 * einen ruhigen Rand und graue Schrift. `role` bestimmt, wie TalkBack sie ansagt (Auswahl aus einer Gruppe: [Role.RadioButton],
 * Reiter: [Role.Tab]).
 */
@Composable
fun PickPill(
    text: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    role: Role = Role.RadioButton,
    enabled: Boolean = true,
) {
    val colors = MaterialTheme.cevi
    val scheme = MaterialTheme.colorScheme
    val content = when {
        !enabled -> colors.onDisabled
        selected -> colors.onAccent
        else -> scheme.onSurface
    }
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .heightIn(min = Metrics.pill.dp())
            .focusRing(Pill)
            .clip(Pill)
            .then(
                when {
                    selected && enabled -> Modifier.background(colors.accent)
                    enabled -> Modifier.border(1.dp, scheme.outline, Pill)
                    else -> Modifier.border(1.dp, scheme.outlineVariant, Pill)
                },
            )
            .pressedOverlay(source, Pill)
            .selectable(selected = selected, enabled = enabled, role = role, interactionSource = source, indication = null, onClick = onClick)
            .padding(start = if (selected) Spacing.s3 else Spacing.s4, end = Spacing.s4),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (selected) Icon(painterResource(R.drawable.ic_check_selected), contentDescription = null, tint = content, modifier = Modifier.size(Metrics.smallIcon.dp()))
        Text(text, style = MaterialTheme.typography.labelLarge, color = content, fontWeight = FontWeight.Bold)
    }
}
