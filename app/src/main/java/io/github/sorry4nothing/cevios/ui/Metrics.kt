package io.github.sorry4nothing.cevios.ui

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Ein Mass aus dem Design System: der Wert bei normaler Schrift und der bei 200 %. Dazwischen wächst es linear mit der
 * Schriftgrösse des Systems (`fontScale` 1 bis 2), darüber und darunter bleibt es bei den Grenzwerten.
 */
class Metric(val normal: Float, val atLarge: Float) {
    fun at(fontScale: Float): Float = normal + (atLarge - normal) * (fontScale - 1f).coerceIn(0f, 1f)

    @Composable
    fun dp(): Dp = at(LocalDensity.current.fontScale).dp
}

/** Masse der Bausteine nach `bundle.css` des Design Systems (normal, bei 200 %). */
object Metrics {
    /** Rundknopf im Kopf (`cv-round`). */
    val roundButton = Metric(48f, 56f)

    /** Pille (`cv-pill`) und Nebenknopf (`cv-btn`). */
    val pill = Metric(48f, 64f)
    val button = Metric(48f, 64f)

    /** Hauptknopf (`cv-btn--primary`). */
    val primaryButton = Metric(56f, 72f)

    /** Gestrichelter Knopf (`cv-btn--dashed`): 56, bei 200 % wie jeder Knopf 64. */
    val dashedButton = Metric(56f, 64f)

    /** Dock (`cv-dock`) und sein Ziel (`cv-dock__item`). */
    val dock = Metric(68f, 84f)
    val dockItem = Metric(56f, 72f)
    val dockIcon = Metric(24f, 28f)

    /** Strich-Icon (`ic`): 24, bei 200 % mit Faktor 1.25 (30). */
    val icon = Metric(24f, 30f)

    /** Kleine Icons in Chips, Pillen und Knöpfen (`ic--16`, `ic--20`): bei 200 % 28 (Chips 24). */
    val chipIcon = Metric(16f, 24f)
    val smallIcon = Metric(20f, 28f)

    /** Zähler an einem Ziel (`cv-count`). */
    val count = Metric(20f, 28f)

    /** Avatar (`cv-avatar`): 32 und 72 (Profil), bei 200 % 48 und 96; im Profil-Knopf 40 und 52. */
    val avatar = Metric(32f, 48f)
    val avatarLarge = Metric(72f, 96f)
    val avatarInButton = Metric(40f, 52f)

    /** Textfeld (`cv-field__box`). */
    val textField = Metric(52f, 72f)

    /** Schalter (`cv-switch`): wächst mit Faktor 1.25. */
    val switchWidth = Metric(52f, 65f)
    val switchHeight = Metric(32f, 40f)

    /** Kästchen und Radio (`cv-box`, `cv-radio`). */
    val box = Metric(24f, 32f)

    /** Sende-Knopf im Chat (`cv-send`). */
    val sendButton = Metric(48f, 64f)

    /** Zeitleiste: Breite der Datumsspalte; ab 200 % steht das Datum über den Karten. */
    const val TIMELINE_STACKS_AT = 1.75f

    /** Ab dieser Schriftgrösse stellen Zeilen, Kacheln und Raster auf eine Spalte um. */
    const val STACK_AT = 1.5f
}

/** Ob Spalten untereinander stehen (grosse Schrift): Zeile mit Wert, Kacheln im Blatt «Mehr», Zeitplan. */
fun stacksAt(fontScale: Float): Boolean = fontScale >= Metrics.STACK_AT

@Composable
fun rememberStacked(): Boolean = stacksAt(LocalDensity.current.fontScale)
