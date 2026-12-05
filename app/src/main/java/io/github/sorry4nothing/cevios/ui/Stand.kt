package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.cevi
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** Was die Stand-Leiste sagt: ohne Netz mit Stand, Änderungen warten (ohne Netz), werden gesendet, oder sie brauchen die Person. */
enum class StandKind(@DrawableRes val icon: Int) {
    NONE(R.drawable.ic_check),
    OFFLINE(R.drawable.ic_cloud_off),
    WAITING_OFFLINE(R.drawable.ic_cloud_off),
    SENDING(R.drawable.ic_hourglass),
    NEEDS_YOU(R.drawable.ic_warning),
}

/**
 * Ein einziger Zustand für die ganze App, in dieser Rangfolge: Entscheidungen zuerst, dann wartende Änderungen, dann das fehlende
 * Netz. [StandKind.NONE]: Die Leiste fehlt.
 */
fun standKind(decisions: Int, waiting: Int, offline: Boolean): StandKind = when {
    decisions > 0 -> StandKind.NEEDS_YOU
    waiting > 0 && offline -> StandKind.WAITING_OFFLINE
    waiting > 0 -> StandKind.SENDING
    offline -> StandKind.OFFLINE
    else -> StandKind.NONE
}

private val STAND_TIME = DateTimeFormatter.ofPattern("HH:mm")

/** «14:05»: die Uhrzeit des Stands, in der Zeitzone des Geräts. */
fun standTime(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): String = STAND_TIME.format(Instant.ofEpochMilli(epochMillis).atZone(zone))

/** Der Satz der Leiste («Ohne Netz, Stand von 14:05», «2 Änderungen warten», «1 Änderung braucht dich»). `staleSince` ist die Zeit des Stands. */
@Composable
fun standText(kind: StandKind, count: Int, staleSince: Long?): String = when (kind) {
    StandKind.NEEDS_YOU -> pluralStringResource(R.plurals.queue_banner_decision, count, count)
    StandKind.WAITING_OFFLINE -> pluralStringResource(R.plurals.queue_banner_offline, count, count)
    StandKind.SENDING -> pluralStringResource(R.plurals.queue_banner_sending, count, count)
    StandKind.OFFLINE -> staleSince?.let { stringResource(R.string.stand_offline_at, standTime(it)) } ?: stringResource(R.string.stand_offline_unknown)
    StandKind.NONE -> ""
}

/**
 * Stand-Leiste: ein einziger Zustand unter dem Kopf, nicht je Seite wiederholt. Fläche `warningContainer`, Icon und Wort, polite
 * Live-Region. Mit `onClick` tippbar (zur Warteschlange), erkennbar am unterstrichenen Wort «Öffnen».
 */
@Composable
fun StandBar(
    text: String,
    @DrawableRes icon: Int,
    modifier: Modifier = Modifier,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
) {
    val extra = MaterialTheme.cevi
    val shape = MaterialTheme.shapes.small
    val source = remember { MutableInteractionSource() }
    Row(
        modifier
            .fillMaxWidth()
            .heightIn(min = 40.dp)
            .focusRing(shape)
            .clip(shape)
            .background(extra.warningContainer)
            .pressedOverlay(source, shape)
            .then(if (onClick != null) Modifier.clickable(interactionSource = source, indication = null, onClickLabel = onClickLabel, role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp)
            .semantics { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(icon), contentDescription = null, tint = extra.onWarningContainer, modifier = Modifier.size(Metrics.smallIcon.dp()))
        Text(text, style = MaterialTheme.typography.bodyMedium, color = extra.onWarningContainer, modifier = Modifier.weight(1f))
        if (onClick != null) {
            Text(
                stringResource(R.string.stand_open),
                style = MaterialTheme.typography.labelLarge.copy(textDecoration = TextDecoration.Underline),
                color = extra.onWarningContainer,
            )
        }
    }
}
