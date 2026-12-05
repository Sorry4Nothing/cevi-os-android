package io.github.sorry4nothing.cevios.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider

/**
 * Das Aussehen aus dem Design System «Cevi OS Android» (`ds/tokens.json` Version 3, Entwurf «Design-Neustart»).
 *
 * Zwei gleichwertige Themen: [CeviNight] (Hauptrichtung, Standard der Fenster- und Widget-Farben) und [CeviDay].
 * `dark` folgt standardmässig der Nacht-Einstellung der Activity: «Wie das Telefon» (Standard), «Dunkel» oder «Hell»
 * (siehe [Appearance]). Kein Dynamic Color. Die Zuordnung Baustein → Compose steht in `docs/design.md`.
 */
@Composable
fun CeviTheme(dark: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    val palette = if (dark) CeviNight else CeviDay
    CompositionLocalProvider(LocalCeviColors provides palette.extra) {
        MaterialTheme(
            colorScheme = palette.scheme,
            typography = CeviTypography,
            shapes = CeviShapes,
            content = content,
        )
    }
}
