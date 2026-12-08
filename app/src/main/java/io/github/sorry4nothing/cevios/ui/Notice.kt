package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Die vier Arten des Banners: Info, Erfolg, Warnung, Fehler. Immer mit Icon und Satz, nie nur Farbe. */
enum class NoticeKind(@DrawableRes val icon: Int) {
    /** Bleibt stehen und wird angesagt. */
    ERROR(R.drawable.ic_warning),
    INFO(R.drawable.ic_info),
    WARNING(R.drawable.ic_warning),

    /** Eine Aktion hat geklappt; mit Symbol und Wort, nie nur Farbe. */
    SUCCESS(R.drawable.ic_check),
}

/** Fehler sind eine assertive Live-Region, alles andere eine polite (Komponente «Banner»). */
fun NoticeKind.liveRegionMode(): LiveRegionMode = if (this == NoticeKind.ERROR) LiveRegionMode.Assertive else LiveRegionMode.Polite

/** Fläche und Wort eines Banners nach Art. */
@Composable
internal fun noticeColors(kind: NoticeKind): Pair<Color, Color> {
    val scheme = MaterialTheme.colorScheme
    val extra = MaterialTheme.cevi
    return when (kind) {
        NoticeKind.ERROR -> scheme.errorContainer to scheme.onErrorContainer
        NoticeKind.INFO -> scheme.secondaryContainer to scheme.onSecondaryContainer
        NoticeKind.WARNING -> extra.warningContainer to extra.onWarningContainer
        NoticeKind.SUCCESS -> extra.successContainer to extra.onSuccessContainer
    }
}

/**
 * Banner im Inhalt: erklärt oder meldet, immer mit Icon und Satz. Höchstens eines je Ort, ein neues ersetzt das alte (das sorgt der
 * Aufrufer, indem er nur einen Zustand zeigt). Fehler und Warnungen verschwinden nie von selbst. Ohne `onClose` ist der Banner
 * Teil des Inhalts (zum Beispiel ein Hinweis, der gilt, solange der Zustand gilt).
 */
@Composable
fun NoticeBanner(kind: NoticeKind, text: String, modifier: Modifier = Modifier, title: String? = null) =
    BannerRow(kind, text, modifier, null, null, null, title)

/**
 * Banner mit einer Aktion («Rückgängig», «Prüfen», «Nochmals versuchen») und einem Knopf zum Schliessen. Er verschwindet nie von
 * selbst: Er bleibt, bis die Person ihn schliesst oder die App ihn ersetzt. Wird als Live-Region angesagt.
 */
@Composable
fun ActionBanner(
    kind: NoticeKind,
    text: String,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onClose: () -> Unit,
    modifier: Modifier = Modifier,
) = BannerRow(kind, text, modifier, actionLabel, onAction, onClose)

/** «Rückgängig» im Banner: für häufige, umkehrbare Aktionen (Bild oder Datei entfernt, Aufgabe gelöscht). Seltene, folgenreiche fragen vorher im Dialog. */
@Composable
fun UndoBanner(text: String, onUndo: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier) =
    ActionBanner(NoticeKind.INFO, text, stringResource(R.string.undo), onUndo, onClose, modifier)

/**
 * «Vielleicht angekommen»: Nach einem Netzfehler bei einer schreibenden Aktion sagt die Warnung ehrlich, was unklar ist, und
 * bietet das Prüfen an. Die App sendet nie still nochmals.
 */
@Composable
fun MaybeSentBanner(text: String, onCheck: () -> Unit, onClose: () -> Unit, modifier: Modifier = Modifier, actionLabel: String? = null) =
    ActionBanner(NoticeKind.WARNING, text, actionLabel ?: stringResource(R.string.maybe_sent_check), onCheck, onClose, modifier)

@Composable
private fun BannerRow(
    kind: NoticeKind,
    text: String,
    modifier: Modifier,
    actionLabel: String?,
    onAction: (() -> Unit)?,
    onClose: (() -> Unit)?,
    title: String? = null,
) {
    val (surfaceColor, contentColor) = noticeColors(kind)
    val closeLabel = stringResource(R.string.notice_close)
    val live = kind.liveRegionMode()
    Row(
        modifier
            .fillMaxWidth()
            .background(surfaceColor, MaterialTheme.shapes.medium)
            .padding(start = Spacing.s4, top = if (onClose != null) Spacing.s2 else Spacing.s3, bottom = if (onClose != null) Spacing.s2 else Spacing.s3, end = if (onClose != null) Spacing.s2 else Spacing.s4)
            .semantics { liveRegion = live },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
        verticalAlignment = Alignment.Top,
    ) {
        val topInset = if (onClose != null) Spacing.s3 else 0.dp
        Icon(painterResource(kind.icon), contentDescription = null, tint = contentColor, modifier = Modifier.padding(top = topInset).size(Metrics.icon.dp()))
        Column(Modifier.weight(1f).padding(top = topInset), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            if (title != null) Text(title, style = MaterialTheme.typography.labelLarge, color = contentColor)
            Text(text, style = MaterialTheme.typography.bodyMedium, color = contentColor)
            if (actionLabel != null && onAction != null) {
                val source = remember { MutableInteractionSource() }
                Text(
                    actionLabel,
                    style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                    color = contentColor,
                    modifier = Modifier
                        .focusRing(MaterialTheme.shapes.small)
                        .clip(MaterialTheme.shapes.small)
                        .pressedOverlay(source, MaterialTheme.shapes.small)
                        .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onAction)
                        .heightIn(min = Sizes.touchTarget)
                        .wrapContentHeight(Alignment.CenterVertically),
                )
            }
        }
        if (onClose != null) {
            val source = remember { MutableInteractionSource() }
            Box(
                Modifier
                    .size(Sizes.touchTarget)
                    .focusRing(CircleShape)
                    .clip(CircleShape)
                    .pressedOverlay(source, CircleShape)
                    .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = onClose)
                    .semantics { contentDescription = closeLabel },
                contentAlignment = Alignment.Center,
            ) {
                Icon(painterResource(R.drawable.ic_cross), contentDescription = null, tint = contentColor, modifier = Modifier.size(20.dp))
            }
        }
    }
}
