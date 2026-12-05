package io.github.sorry4nothing.cevios.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.sorry4nothing.cevios.chat.initials
import io.github.sorry4nothing.cevios.images.LocalProfileImages
import io.github.sorry4nothing.cevios.ui.theme.Pill

/** Anfangsbuchstabe des ersten Wortes, gross; leer, wenn der Name leer ist. */
fun avatarInitial(name: String): String = initials(name).take(1)

/**
 * Grösse eines Avatars bei 200 % Schrift, nach dem Design: 32 → 48, 40 → 52 (im Profil-Knopf), 72 → 96 (Profil). Andere Grössen
 * wachsen um ein Drittel. `fontScale` 1 bis 2, dazwischen linear.
 */
fun avatarSize(normalDp: Float, fontScale: Float): Float {
    val large = when (normalDp) {
        32f -> 48f
        40f -> 52f
        72f -> 96f
        else -> normalDp * 4f / 3f
    }
    return Metric(normalDp, large).at(fontScale)
}

/**
 * Runder Avatar: das Profilbild, solange es da ist und lädt, sonst die Initiale auf `secondary`. Er ist für den Screenreader
 * dekorativ: Der Name steht immer daneben, das Bild trägt nie allein eine Information. `imageUrl` ist die `bildUrl` der API;
 * geladen wird über [LocalProfileImages] (nur Arbeitsspeicher, mit der Sitzung). Standard 32 dp, im Profil 72 dp; er wächst mit
 * der Schrift (`scaled`).
 */
@Composable
fun Avatar(
    name: String,
    modifier: Modifier = Modifier,
    size: Dp = 32.dp,
    imageUrl: String? = null,
    initialSize: TextUnit = 12.sp,
    scaled: Boolean = true,
) {
    val scheme = MaterialTheme.colorScheme
    val images = LocalProfileImages.current
    val bitmap by produceState<ImageBitmap?>(null, imageUrl, images) {
        value = if (imageUrl != null && images != null) images.get(imageUrl)?.asImageBitmap() else null
    }
    val fontScale = LocalDensity.current.fontScale
    val shown = if (scaled) avatarSize(size.value, fontScale).dp else size
    Box(
        modifier.size(shown).background(scheme.secondary, Pill).clip(Pill).clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        val image = bitmap
        if (image != null) {
            Image(image, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
        } else {
            InitialText(avatarInitial(name), initialSize, scheme.onSecondary)
        }
    }
}

/** Grösse eines Kreises mit Initiale: wächst mit der Schrift (bei 200 % um ein Drittel), damit die Initiale hineinpasst. */
@Composable
fun scaledWithFont(size: Dp): Dp = avatarSize(size.value, LocalDensity.current.fontScale).dp

/** Initiale im Kreis. Der Kreis wächst mit der Schrift (siehe [scaledWithFont]), die Schrift selbst hat kein Limit. */
@Composable
internal fun InitialText(text: String, fontSize: TextUnit, color: Color) {
    Text(text, style = MaterialTheme.typography.labelMedium.copy(fontSize = fontSize, fontWeight = FontWeight.ExtraBold), color = color)
}
