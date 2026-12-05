package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Radius
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import kotlinx.coroutines.delay

/** So lange läuft eine Anfrage, bevor der Ladezustand die App sperrt: Schnelle Antworten sollen nicht flackern. */
const val BUSY_SHOW_AFTER_MS = 250L

/** Nach so langer Sperre steht zusätzlich «Das dauert länger als sonst.». */
const val BUSY_SLOW_AFTER_MS = 4_000L

/** Ob die Sperrschicht nach `elapsedMs` schon zu sehen ist (ab 250 ms). */
fun busyVisible(elapsedMs: Long): Boolean = elapsedMs >= BUSY_SHOW_AFTER_MS

/** Ob der Satz zur langen Wartezeit schon dasteht (ab 4 s). */
fun busySlow(elapsedMs: Long): Boolean = elapsedMs >= BUSY_SLOW_AFTER_MS

/**
 * Die Sperrschicht: Betrifft eine Aktion der Person die ganze Seite (Formular senden, Bestellung), liegt sie nach 250 ms über dem
 * Inhalt, fängt alle Berührungen ab und zeigt in einer Karte den Ladekreis mit einem Wort (`label`, zum Beispiel «Wird gesendet»).
 * Nach 4 s steht zusätzlich «Das dauert länger als sonst.». Der Fokus verlässt das Feld, damit die Tastatur nichts mehr annimmt.
 * Der Screenreader hört das Wort einmal; was dahinter liegt (`content`), ist in dieser Zeit für Bedienhilfen und Tastatur verborgen.
 * Senden im Chat oder ein Schalter sperrt nie die ganze App: Dort bleibt die Ladeanzeige am Element.
 */
@Composable
fun BusyOverlay(busy: Boolean, label: String = stringResource(R.string.working), content: @Composable () -> Unit) {
    var shown by remember { mutableStateOf(false) }
    var slow by remember { mutableStateOf(false) }
    LaunchedEffect(busy) {
        slow = false
        if (busy) {
            delay(BUSY_SHOW_AFTER_MS)
            shown = true
            delay(BUSY_SLOW_AFTER_MS - BUSY_SHOW_AFTER_MS)
            slow = true
        } else {
            shown = false
        }
    }
    // Der Inhalt bleibt in der Zusammensetzung (Zustand, Scrollstand); nur für Bedienhilfen und Tastatur ist er in dieser Zeit weg.
    Box(Modifier.fillMaxSize()) {
        Box(
            if (shown) Modifier.fillMaxSize().focusProperties { canFocus = false }.clearAndSetSemantics { } else Modifier.fillMaxSize(),
        ) { content() }
        if (shown) Overlay(label, slow)
    }
}

@Composable
private fun Overlay(label: String, slow: Boolean) {
    val focus = LocalFocusManager.current
    LaunchedEffect(Unit) { focus.clearFocus() }
    Box(
        Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.scrim)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) awaitPointerEvent().changes.forEach { it.consume() }
                }
            }
            .semantics {
                liveRegion = LiveRegionMode.Polite
                contentDescription = label
            },
        contentAlignment = Alignment.Center,
    ) {
        // Die Sperrschicht ist der einzige zentrierte Zustand der App.
        Column(
            Modifier
                .widthIn(max = 240.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh, androidx.compose.foundation.shape.RoundedCornerShape(Radius.lg))
                .padding(Spacing.s6),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Spinner(size = 32.dp, color = MaterialTheme.cevi.accent)
            Text(label, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface, textAlign = TextAlign.Center)
            if (slow) Text(stringResource(R.string.busy_slow), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center)
        }
    }
}
