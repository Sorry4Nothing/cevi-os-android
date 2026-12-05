package io.github.sorry4nothing.cevios.ui.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import io.github.sorry4nothing.cevios.R

/**
 * Archivo, mitgeliefert (variable Schrift, Open Font License, siehe `assets/licenses`). Es wird nichts nachgeladen.
 * Grössen in sp: Die Schriftgrösse des Systems greift bis 200 %.
 */
val Archivo = FontFamily(
    listOf(400, 700, 800).map { weight ->
        Font(
            R.font.archivo,
            weight = FontWeight(weight),
            variationSettings = FontVariation.Settings(FontVariation.weight(weight)),
        )
    },
)

/**
 * Ein Stil aus `tokens.json`: Grösse und Zeile in sp, dazu die Werte, die das Design bei 200 % Schrift zeigt.
 * Android 14+ skaliert grosse Schrift nicht linear; das System rechnet die sp selbst um, `atLarge*` ist die Soll-Grösse.
 */
internal class TypeToken(
    val size: Int,
    val line: Int,
    val weight: Int,
    val atLargeSize: Int,
    val atLargeLine: Int,
    val spacing: Float = 0f,
) {
    /** Erst beim Gebrauch: Die Schrift (`Archivo`) lädt Ressourcen, die ein reiner Test der Werte nicht braucht. */
    val style by lazy {
        TextStyle(
            fontFamily = Archivo,
            fontSize = size.sp,
            lineHeight = line.sp,
            fontWeight = FontWeight(weight),
            letterSpacing = spacing.em,
        )
    }
}

/** Die Stile des Design Systems, benannt wie in `tokens.json` (`type`). */
internal object CeviType {
    val display = TypeToken(40, 44, 800, 56, 62, -0.01f) // Begrüssung auf Anmelden, Willkommen, Sperre
    val headline = TypeToken(32, 38, 800, 48, 56) // Titel im Kopf der Hauptbildschirme
    val headlineSmall = TypeToken(28, 34, 800, 42, 50) // Titel auf Detailseiten
    val titleLarge = TypeToken(22, 28, 800, 36, 44) // Dialog-, Blatt- und Zustandsseiten-Titel
    val title = TypeToken(16, 22, 700, 32, 40) // Kartentitel, Zeilentitel, Abschnittstitel, Namen
    val body = TypeToken(16, 24, 400, 32, 44) // Fliesstext, Werte, Nachrichten
    val bodySmall = TypeToken(14, 20, 400, 28, 38) // Metadaten, Hinweise unter Feldern
    val caption = TypeToken(12, 16, 400, 24, 32) // Zeit unter Chat-Blasen, Legenden
    val label = TypeToken(15, 20, 700, 30, 38) // Knöpfe, Pillen, Feldbeschriftung
    val labelSmall = TypeToken(12, 16, 700, 24, 30) // Chips, Zähler, Wochentag
    val dockLabel = TypeToken(12, 16, 700, 16, 20) // Wort im Dock

    val all = mapOf(
        "display" to display, "headline" to headline, "headline-small" to headlineSmall, "title-large" to titleLarge,
        "title" to title, "body" to body, "body-small" to bodySmall, "caption" to caption, "label" to label,
        "label-small" to labelSmall, "dock-label" to dockLabel,
    )

    /** Das Dock-Wort wächst nur bis 16 sp, damit vier Ziele bei 200 % einzeilig bleiben. */
    const val DOCK_LABEL_MAX_SP = 16
}

/** Die Stile aus dem Design (`tokens.json`), den Material-Rollen zugeordnet. */
internal val CeviTypography = Typography(
    displayLarge = CeviType.display.style,
    displayMedium = CeviType.display.style,
    displaySmall = CeviType.headline.style,
    headlineLarge = CeviType.headline.style,
    headlineMedium = CeviType.headlineSmall.style,
    headlineSmall = CeviType.headlineSmall.style,
    titleLarge = CeviType.titleLarge.style,
    titleMedium = CeviType.title.style,
    titleSmall = CeviType.title.style,
    bodyLarge = CeviType.body.style,
    bodyMedium = CeviType.bodySmall.style,
    bodySmall = CeviType.caption.style,
    labelLarge = CeviType.label.style,
    labelMedium = CeviType.labelSmall.style,
    labelSmall = CeviType.labelSmall.style,
)

/** Grösse des Dock-Worts in dp: die der Systemschrift ([scaledDp]), höchstens 16. */
internal fun dockLabelSize(scaledDp: Float): Float = minOf(scaledDp, CeviType.DOCK_LABEL_MAX_SP.toFloat())

/**
 * Stil des Dock-Worts: so gross wie die Systemschrift ihn macht, aber höchstens 16 sp.
 * Gerechnet in dp des aktuellen Systems, damit die nicht lineare Skalierung (Android 14+) stimmt.
 */
@Composable
fun dockLabelStyle(): TextStyle = with(LocalDensity.current) {
    val token = CeviType.dockLabel
    val size = dockLabelSize(token.size.sp.toDp().value).dp.toSp()
    token.style.copy(fontSize = size, lineHeight = size * (token.line.toFloat() / token.size))
}

/** Überzeile über Titeln: in Grossbuchstaben setzen und in `accent` färben. */
val Eyebrow: TextStyle = TextStyle(
    fontFamily = Archivo,
    fontSize = 13.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight(700),
    letterSpacing = 0.08f.em,
)
