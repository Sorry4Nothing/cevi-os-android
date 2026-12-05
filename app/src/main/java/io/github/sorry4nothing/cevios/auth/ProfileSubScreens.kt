package io.github.sorry4nothing.cevios.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.CeviRadio
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.Metrics
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SwitchRow
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.pressedOverlay
import io.github.sorry4nothing.cevios.ui.theme.Appearance
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * «Darstellung» (Board PR9, F-09): «Wie das Telefon» (Standard), «Dunkel» oder «Hell». Die Wahl gilt sofort; den Wechsel erledigt
 * der Aufrufer (`changeAppearance` baut die Activity neu auf, der Zustand der Oberfläche bleibt erhalten). Widgets folgen immer dem
 * Telefon, das sagt der Satz darunter.
 */
@Composable
fun AppearanceScreen(current: Appearance, onChoose: (Appearance) -> Unit, back: HeaderButton) {
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(title = stringResource(R.string.appearance_title), back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true)
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            ListGroup(Modifier.selectableGroup()) {
                Appearance.entries.forEachIndexed { index, appearance ->
                    if (index > 0) ListDivider()
                    AppearanceRow(appearance, selected = appearance == current, onSelect = { onChoose(appearance) })
                }
            }
            Text(stringResource(R.string.appearance_note), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@DrawableRes
private fun appearanceIcon(appearance: Appearance): Int = when (appearance) {
    Appearance.System -> R.drawable.ic_device
    Appearance.Dark -> R.drawable.ic_moon
    Appearance.Light -> R.drawable.ic_sun
}

/** Eine Zeile der Auswahl: Symbol, Wort, Satz, Radio. Die ganze Zeile ist die Trefferfläche; der Zustand steht auch im Radio, nicht nur in der Farbe. */
@Composable
private fun AppearanceRow(appearance: Appearance, selected: Boolean, onSelect: () -> Unit) {
    val source = remember { MutableInteractionSource() }
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .focusRing(RectangleShape)
            .pressedOverlay(source, RectangleShape)
            .selectable(selected = selected, role = Role.RadioButton, interactionSource = source, indication = null, onClick = onSelect)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(appearanceIcon(appearance)), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.icon.dp()))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(stringResource(appearanceText(appearance)), style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
            Text(stringResource(appearanceHint(appearance)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        CeviRadio(selected)
    }
}

/**
 * «Entsperren und Kalender-Link» (Board PR1c): der Schalter fürs Entsperren (nur mit starker Biometrie auf dem Gerät) und der
 * Kalender-Link mit Rückfrage bei «neu erzeugen» und «widerrufen». Der frische Link erscheint einmal und ist weg, sobald die Person
 * die Seite verlässt (`onLeave`).
 */
@Composable
fun LockCalendarScreen(
    back: HeaderButton,
    lockAvailable: Boolean,
    lockEnabled: Boolean,
    lockBusy: Boolean,
    onLockChange: (Boolean) -> Unit,
    lockError: String?,
    onLeave: () -> Unit,
    calendar: @Composable () -> Unit,
) {
    DisposableEffect(Unit) { onDispose(onLeave) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(
            title = stringResource(if (lockAvailable) R.string.lock_calendar_title else R.string.profile_calendar_only),
            back = back, titleStyle = MaterialTheme.typography.headlineMedium, focusOnTitle = true,
        )
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            if (lockAvailable) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    SectionTitle(R.string.lock_section)
                    ListGroup {
                        SwitchRow(
                            R.drawable.ic_lock, stringResource(R.string.lock_switch), stringResource(R.string.lock_switch_hint),
                            lockEnabled, enabled = !lockBusy, onChange = onLockChange,
                        )
                    }
                    lockError?.let { NoticeBanner(NoticeKind.ERROR, it) }
                }
            }
            calendar()
        }
    }
}
