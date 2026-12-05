package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Feste Leiste am unteren Rand für die Hauptaktion langer Formulare (Anlass-Anmeldung, Termin vorschlagen, Raum anfragen,
 * Warenkorb, Mitteilung). Fläche `surfaceContainer`, Linie oben; optional ein Satz zur Folge. Das Dock fehlt auf diesen Seiten.
 * Die Aktion folgt dem Knopf: `loading` zeigt den Ladekreis, ungültige Formulare bleiben bedienbar (der Tipp zeigt die Fehler am
 * Feld), `enabled = false` nur, wenn der Grund daneben steht.
 */
@Composable
fun ActionBar(
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    note: String? = null,
    @DrawableRes icon: Int? = null,
    enabled: Boolean = true,
    loading: Boolean = false,
    loadingText: String? = null,
    /** Was der Screenreader statt des Wortes liest (ein Betrag in Franken statt «CHF»). */
    spoken: String? = null,
    /** Eine zweite, ruhige Aktion unter der Hauptaktion («Wie der letzte»). */
    secondaryLabel: String? = null,
    onSecondary: (() -> Unit)? = null,
    /** Die einzige Aktion der Leiste ist keine Hauptaktion der Seite (Einteilung: «Zimmer anlegen»): ruhiger Knopf mit Rand. */
    quiet: Boolean = false,
    /** Eine dritte, leise Textaktion unter den Knöpfen («Abmelden», «Mit Passwort anmelden»). */
    textLabel: String? = null,
    onText: (() -> Unit)? = null,
) {
    Column(modifier.fillMaxWidth().background(MaterialTheme.colorScheme.surfaceContainer)) {
        HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
        Column(Modifier.padding(start = Spacing.s5, end = Spacing.s5, top = Spacing.s3, bottom = Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            val button = Modifier.fillMaxWidth().then(if (spoken != null) Modifier.semantics { contentDescription = spoken } else Modifier)
            if (quiet) {
                OutlinedPillButton(label, onClick, button, icon = icon, enabled = enabled, loading = loading, loadingText = loadingText)
            } else {
                PrimaryButton(label, onClick, button, icon = icon, enabled = enabled, loading = loading, loadingText = loadingText)
            }
            if (secondaryLabel != null && onSecondary != null) OutlinedPillButton(secondaryLabel, onSecondary, Modifier.fillMaxWidth())
            if (textLabel != null && onText != null) TextActionButton(textLabel, onText, Modifier.fillMaxWidth())
            note?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
    }
}
