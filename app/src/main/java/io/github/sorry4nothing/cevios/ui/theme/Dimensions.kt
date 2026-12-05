package io.github.sorry4nothing.cevios.ui.theme

import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/** Abstände aus dem Design (4-dp-Raster). */
object Spacing {
    val s1 = 4.dp // Icon und Text in Chips
    val s2 = 8.dp // zwischen Kacheln und Pillen
    val s3 = 12.dp // zwischen Karten in Listen, Footer-Rand
    val s4 = 16.dp // Karten-Innenabstand
    val s5 = 20.dp // Seitenrand im Hochformat
    val s6 = 24.dp // zwischen Abschnitten, Dialog-Innenabstand
    val s8 = 32.dp // über grossen Titeln
}

/** Feste Grössen aus dem Design. Jedes bedienbare Element ist mindestens `touchTarget` gross. */
object Sizes {
    val touchTarget = 48.dp
    val icon = 24.dp
    val dock = 68.dp // Mindesthöhe des Docks (bei 200 %: 84)
    val button = 56.dp // Haupt-Buttons
    val textField = 52.dp // Textfelder
    val contentMaxWidth = 640.dp // maximale Textbreite im Querformat
    val dockWidth = 96.dp // Dock links ab 600 dp
}

/** Ab dieser Breite steht das Dock links und Liste und Detail stehen nebeneinander. */
val WideBreakpoint = 600.dp

/** Ecken aus `tokens.json`: Felder und Kacheln `sm`, Karten und Banner `md`, Chat-Blasen `lg`, Dock, Dialog, Blatt und Menü `xl`. */
object Radius {
    val sm = 12.dp
    val md = 16.dp
    val lg = 20.dp
    val xl = 24.dp
}

internal val CeviShapes = Shapes(
    extraSmall = RoundedCornerShape(Radius.sm),
    small = RoundedCornerShape(Radius.sm),
    medium = RoundedCornerShape(Radius.md),
    large = RoundedCornerShape(Radius.lg),
    extraLarge = RoundedCornerShape(Radius.xl),
)

/** Knöpfe, Pillen, Chips und Avatare (`radius-pill`). */
val Pill = CircleShape
