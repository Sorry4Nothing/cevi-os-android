package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.border
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Die fünf Arten des Knopfs im Design System (Komponente «Knopf»). */
enum class ButtonKind { PRIMARY, SECONDARY, TEXT, DASHED, DANGER }

/** Farben eines Knopfs: Fläche, Wort und Rand, jeweils bedienbar und deaktiviert. */
internal class ButtonColors(val container: Color, val content: Color, val border: Color?)

@Composable
internal fun buttonColors(kind: ButtonKind, enabled: Boolean): ButtonColors {
    val scheme = MaterialTheme.colorScheme
    val extra = MaterialTheme.cevi
    return when (kind) {
        ButtonKind.PRIMARY ->
            if (enabled) ButtonColors(scheme.primary, scheme.onPrimary, null) else ButtonColors(extra.disabledContainer, extra.onDisabled, null)
        ButtonKind.SECONDARY ->
            ButtonColors(Color.Transparent, if (enabled) scheme.onSurface else extra.onDisabled, if (enabled) scheme.outline else scheme.outlineVariant)
        ButtonKind.TEXT -> ButtonColors(Color.Transparent, if (enabled) extra.accent else extra.onDisabled, null)
        ButtonKind.DASHED -> ButtonColors(Color.Transparent, if (enabled) scheme.onSecondaryContainer else extra.onDisabled, null)
        ButtonKind.DANGER ->
            ButtonColors(Color.Transparent, if (enabled) scheme.error else extra.onDisabled, if (enabled) scheme.error else scheme.outlineVariant)
    }
}

/**
 * Das Wort auf dem Knopf: Beim Laden wechselt es zu `loadingText` («Wird gesendet …»), falls es eines gibt. Reine Logik, damit
 * sie sich ohne Oberfläche prüfen lässt.
 */
fun buttonLabel(text: String, loading: Boolean, loadingText: String?): String = if (loading && loadingText != null) loadingText else text

/**
 * Ein Knopf löst eine Handlung aus. `loading`: Statt des Symbols dreht ein Ladekreis, das Wort wechselt zu `loadingText`, der
 * Knopf nimmt keinen zweiten Tipp an, und der Screenreader hört den Zustand. `enabled` ist nur für «geht gerade technisch
 * nicht, der Grund steht daneben»; fehlt das Recht, fehlt der Knopf. Gedrückt zeigt `state-pressed`, der Fokus einen Ring.
 */
@Composable
fun CeviButton(
    kind: ButtonKind,
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
) {
    val colors = buttonColors(kind, enabled)
    val source = remember { MutableInteractionSource() }
    val minHeight = when (kind) {
        ButtonKind.PRIMARY -> Metrics.primaryButton
        ButtonKind.DASHED -> Metrics.dashedButton
        else -> Metrics.button
    }.dp()
    val horizontal = when (kind) {
        ButtonKind.PRIMARY, ButtonKind.DASHED -> 24.dp
        ButtonKind.TEXT -> 12.dp
        else -> 18.dp
    }
    Row(
        modifier
            .heightIn(min = minHeight)
            .focusRing(Pill)
            .clip(Pill)
            .background(colors.container)
            .then(colors.border?.let { Modifier.border(1.dp, it, Pill) } ?: Modifier)
            .then(if (kind == ButtonKind.DASHED) Modifier.dashedBorder(if (enabled) MaterialTheme.colorScheme.outline else MaterialTheme.colorScheme.outlineVariant, Pill) else Modifier)
            .pressedOverlay(source, Pill)
            .loadingState(loading, loadingText)
            .clickable(interactionSource = source, indication = null, enabled = enabled, role = Role.Button, onClick = if (loading) ({}) else onClick)
            .padding(horizontal = horizontal),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CompositionLocalProvider(LocalContentColor provides colors.content) {
            if (loading) {
                Spinner(size = Metrics.smallIcon.dp())
                Spacer(Modifier.width(8.dp))
            } else {
                icon?.let {
                    Icon(painterResource(it), contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                }
            }
            Text(buttonLabel(text, loading, loadingText), style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center, color = colors.content)
        }
    }
}

/** Die eine Hauptaktion pro Bildschirm, in Cevi-Rot: 56 dp hoch (bei 200 % 72), pillenförmig. Nie zwei rote Knöpfe zugleich. */
@Composable
fun PrimaryButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
) = CeviButton(ButtonKind.PRIMARY, text, onClick, modifier, icon, enabled, loading, loadingText)

/** Nebenaktion mit Rand `outline`, z. B. «Nochmals versuchen». `loading` wie bei [PrimaryButton]. */
@Composable
fun OutlinedPillButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
) = CeviButton(ButtonKind.SECONDARY, text, onClick, modifier, icon, enabled, loading, loadingText)

/** Ruhige Aktion in `accent`, z. B. «Abbrechen» oder «Zu den Programmen». */
@Composable
fun TextActionButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, enabled: Boolean = true) =
    CeviButton(ButtonKind.TEXT, text, onClick, modifier, enabled = enabled)

/** Gestrichelter Knopf für «etwas Neues anlegen», z. B. einen Einzelchat starten. `loading` wie bei [PrimaryButton]. */
@Composable
fun DashedButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
) = CeviButton(ButtonKind.DASHED, text, onClick, modifier, icon, enabled, loading, loadingText)

/** «Gefahr»: Rand und Wort in `error`, nie rot gefüllt. Für die zerstörende Bestätigung im Dialog (Löschen, Abmelden). */
@Composable
fun DangerButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
) = CeviButton(ButtonKind.DANGER, text, onClick, modifier, icon, enabled, loading, loadingText)

/** Der Screenreader hört, dass die Aktion läuft (`loadingText`, sonst «Einen Moment»), solange `loading` gilt. */
@Composable
internal fun Modifier.loadingState(loading: Boolean, loadingText: String?): Modifier {
    val description = loadingText ?: stringResource(R.string.working)
    return semantics { if (loading) stateDescription = description }
}
