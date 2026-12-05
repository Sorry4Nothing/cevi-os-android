package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import androidx.compose.material3.MaterialTheme
import io.github.sorry4nothing.cevios.images.LocalProfileImages
import io.github.sorry4nothing.cevios.images.LocalStageLogos
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Das Logo einer Stufe aus der API, eingepasst in ein Quadrat, ohne Hintergrund und Rahmen. Fehlt es oder solange es lädt, steht
 * die Initiale des Stufennamens (`name`) auf `stufe-container`: nie das Cevi-Logo, umgefärbt oder nicht, als Ersatz. Für den
 * Screenreader dekorativ: Der Stufenname steht immer daneben.
 */
@Composable
fun StageLogo(ageGroupId: String, modifier: Modifier = Modifier, size: Dp, name: String = "") {
    val path = LocalStageLogos.current[ageGroupId]
    val images = LocalProfileImages.current
    val bitmap by produceState<ImageBitmap?>(null, path, images) {
        value = if (path != null && images != null) images.get(path)?.asImageBitmap() else null
    }
    val scaled = scaledWithFont(size)
    Box(modifier.size(scaled).clearAndSetSemantics {}, contentAlignment = Alignment.Center) {
        val shown = bitmap
        if (shown != null) {
            Image(shown, contentDescription = null, contentScale = ContentScale.Fit, modifier = Modifier.fillMaxSize())
        } else {
            Box(Modifier.fillMaxSize().background(MaterialTheme.cevi.ageGroupContainer, Pill), contentAlignment = Alignment.Center) {
                InitialText(avatarInitial(name), (size.value * 0.45f).sp, MaterialTheme.cevi.onAgeGroupContainer)
            }
        }
    }
}
