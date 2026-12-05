package io.github.sorry4nothing.cevios.auth

import android.graphics.Bitmap
import android.net.Uri
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathOperation
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.images.ProfileImageEncoder
import io.github.sorry4nothing.cevios.images.ProfileImageEncoder.Crop
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.ButtonKind
import io.github.sorry4nothing.cevios.ui.CeviButton
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.RoundButton
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.util.Locale

/** Ein Schritt der Knöpfe und der Aktionen für den Screenreader: Anteil des sichtbaren Ausschnitts. */
private const val MOVE_STEP = 0.1f

/** Ein Schritt der Knöpfe «Vergrössern» und «Verkleinern». */
private const val ZOOM_STEP = 1.25f

private sealed interface Preview {
    data object Loading : Preview
    data object Failed : Preview
    class Ready(val bitmap: Bitmap) : Preview
}

/**
 * Der Ausschnitt des gewählten Fotos (Board PR3): ein Quadrat, mit Fingern verschieben und zoomen; der Kreis zeigt, wie das
 * Profilbild später aussieht. Jede Geste hat sichtbare Knöpfe als Alternative (Vergrössern, Verkleinern, vier Pfeile); für den
 * Screenreader hat das Foto dieselben Aktionen. Das Dock fehlt, die Seite hat «Abbrechen» im Kopf und «Bild übernehmen» unten.
 */
@Composable
fun CropImageScreen(uri: Uri, onCancel: () -> Unit, onConfirm: (Crop) -> Unit) {
    val resolver = LocalContext.current.contentResolver
    val preview by produceState<Preview>(Preview.Loading, uri) {
        value = withContext(Dispatchers.Default) { ProfileImageEncoder.preview(resolver, uri) }?.let { Preview.Ready(it) } ?: Preview.Failed
    }
    val header: @Composable () -> Unit = {
        Header(
            title = stringResource(R.string.crop_title),
            back = HeaderButton(R.drawable.ic_cross, stringResource(R.string.cancel), onCancel),
            titleStyle = MaterialTheme.typography.headlineMedium,
            focusOnTitle = true,
        )
    }
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        when (val state = preview) {
            Preview.Loading -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                header()
                val loading = stringResource(R.string.crop_loading)
                Box(Modifier.fillMaxWidth().padding(Spacing.s6).semantics { contentDescription = loading; liveRegion = LiveRegionMode.Polite }, contentAlignment = Alignment.Center) { Spinner(size = 28.dp) }
            }
            Preview.Failed -> Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
                header()
                Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
                    NoticeBanner(NoticeKind.ERROR, stringResource(R.string.crop_failed))
                    OutlinedPillButton(stringResource(R.string.back_to_profile), onCancel, Modifier.fillMaxWidth())
                }
            }
            is Preview.Ready -> CropEditor(state.bitmap, header, onConfirm)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun androidx.compose.foundation.layout.ColumnScope.CropEditor(bitmap: Bitmap, header: @Composable () -> Unit, onConfirm: (Crop) -> Unit) {
    val width = bitmap.width
    val height = bitmap.height
    val image = remember(bitmap) { bitmap.asImageBitmap() }
    var crop by remember(bitmap) { mutableStateOf(Crop()) }
    var viewport by remember { mutableFloatStateOf(0f) }
    val square = ProfileImageEncoder.squareCrop(width, height, crop)
    val step = square.side * MOVE_STEP
    val area = stringResource(R.string.crop_area)
    val zoomState = stringResource(R.string.crop_zoom_state, String.format(Locale.GERMAN, "%.1f", crop.zoom))
    val moves = listOf(
        Triple(stringResource(R.string.crop_left), R.drawable.ic_back, -step to 0f),
        Triple(stringResource(R.string.crop_right), R.drawable.ic_arrow_right, step to 0f),
        Triple(stringResource(R.string.crop_up), R.drawable.ic_arrow_up, 0f to -step),
        Triple(stringResource(R.string.crop_down), R.drawable.ic_arrow_down, 0f to step),
    )
    Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
        header()
        Column(Modifier.padding(horizontal = Spacing.s4), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
            Canvas(
                Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .onSizeChanged { viewport = it.width.toFloat() }
                    .semantics {
                        contentDescription = area
                        stateDescription = zoomState
                        customActions = moves.map { (label, _, move) ->
                            CustomAccessibilityAction(label) { crop = crop.moved(move.first, move.second, width, height); true }
                        }
                    }
                    .pointerInput(bitmap) {
                        detectTransformGestures { _, pan, zoomChange, _ ->
                            val zoomed = crop.zoomed(zoomChange, width, height)
                            // Ein Pixel des Bildschirms sind so viele Pixel des Fotos, wie das Quadrat breit ist, geteilt durch die Fläche.
                            val perPixel = if (viewport > 0f) ProfileImageEncoder.squareCrop(width, height, zoomed).side / viewport else 0f
                            crop = zoomed.moved(-pan.x * perPixel, -pan.y * perPixel, width, height)
                        }
                    },
            ) {
                drawImage(
                    image,
                    srcOffset = IntOffset(square.x, square.y),
                    srcSize = IntSize(square.side, square.side),
                    dstSize = IntSize(size.width.toInt(), size.height.toInt()),
                    filterQuality = FilterQuality.Medium,
                )
                val all = Path().apply { addRect(Rect(Offset.Zero, size)) }
                val circle = Path().apply { addOval(Rect(Offset.Zero, size)) }
                drawPath(Path.combine(PathOperation.Difference, all, circle), Color.Black.copy(alpha = 0.55f))
                drawCircle(Color.White, radius = size.minDimension / 2 - 1.dp.toPx(), style = Stroke(2.dp.toPx()))
            }
            Text(stringResource(R.string.crop_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                CeviButton(
                    ButtonKind.SECONDARY, stringResource(R.string.crop_zoom_in), { crop = crop.zoomed(ZOOM_STEP, width, height) },
                    icon = R.drawable.ic_plus, enabled = crop.zoom < ProfileImageEncoder.MAX_ZOOM,
                )
                CeviButton(
                    ButtonKind.SECONDARY, stringResource(R.string.crop_zoom_out), { crop = crop.zoomed(1f / ZOOM_STEP, width, height) },
                    icon = R.drawable.ic_minus, enabled = crop.zoom > 1f,
                )
            }
            // Verschieben ohne Ziehen: vier Pfeile (WCAG 2.5.7); jeder bewegt den Ausschnitt um einen Zehntel.
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                moves.forEach { (label, icon, move) ->
                    RoundButton(HeaderButton(icon, label) { crop = crop.moved(move.first, move.second, width, height) })
                }
            }
        }
    }
    ActionBar(label = stringResource(R.string.crop_confirm), onClick = { onConfirm(crop) })
}
