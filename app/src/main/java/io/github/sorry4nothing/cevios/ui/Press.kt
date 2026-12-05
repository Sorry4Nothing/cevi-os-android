package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawOutline
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Überlagerung beim Drücken (`state-pressed`): auf jeder Fläche dasselbe, statt einer Welle. Der Baustein reicht dieselbe
 * `source` an `clickable`, `selectable` oder `toggleable` weiter (dort `indication = null`).
 * Gesetzt wird sie innerhalb von `clip`, aber ausserhalb von `clickable`, damit sie über dem Inhalt liegt.
 */
fun Modifier.pressedOverlay(source: InteractionSource, shape: Shape): Modifier = composed {
    val pressed by source.collectIsPressedAsState()
    val color = MaterialTheme.cevi.statePressed
    drawWithContent {
        drawContent()
        if (pressed) drawOutline(shape.createOutline(size, layoutDirection, this), color)
    }
}
