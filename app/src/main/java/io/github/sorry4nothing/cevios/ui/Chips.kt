package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.images.LocalStageLogos
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Zustand eines Etiketts. Immer Icon und Wort: Ein Zustand steht nie nur als Farbe da.
 * Das feste Wortset «Senden und Stand» hat eigene Arten: [WAITING] («Wartet»), [SENT] («Gesendet»), [CONFLICT] («Konflikt»),
 * [REJECTED] («Abgelehnt») und [STAND] («Stand von HH:mm»); `defaultText` nennt das Wort. Der Aufgabenstatus heisst «Blockiert»
 * und gehört nicht dazu.
 */
enum class ChipKind(@DrawableRes val icon: Int?, @StringRes val defaultText: Int? = null) {
    YES(R.drawable.ic_check),
    NO(R.drawable.ic_cross),
    PENDING(R.drawable.ic_question),
    REVIEW(R.drawable.ic_warning),
    AGE_GROUP(null),

    /** Ein Übungslager (Entwurf L1: «Übung»); mit Zelt-Icon, damit es nie nur an der Farbe hängt. */
    PRACTICE(R.drawable.ic_tent),

    /** Eine Änderung ist noch nicht gesendet (Sanduhr). */
    WAITING(R.drawable.ic_hourglass, R.string.change_waiting),

    /** Eine Änderung ist beim Server angekommen. */
    SENT(R.drawable.ic_check, R.string.change_sent),

    /** Zwei Fassungen widersprechen sich; die Person entscheidet. */
    CONFLICT(R.drawable.ic_warning, R.string.change_conflict),

    /** Der Server hat die Änderung abgelehnt. */
    REJECTED(R.drawable.ic_cross, R.string.change_rejected),

    /** Der Stand stammt aus dem Zwischenspeicher: «Stand von 14:05». */
    STAND(R.drawable.ic_clock),

    /** Ruhiger Hinweis (Hinweis, Info). */
    INFO(R.drawable.ic_info),
}

/** Eine Gruppe als Etikett. `stageId` ist nur bei einer echten Stufe gesetzt, nie bei «Alle Stufen». */
data class GroupChip(val name: String, val stageId: String? = null)

/** Fläche und Wort eines Etiketts als Rollen; getrennt von der Zeichnung, damit die Zuordnung prüfbar bleibt. */
enum class ChipTone { SUCCESS, ERROR, WARNING, GROUP, INFO, OPEN }

/** Die Farbfamilie je Art: Ja und Gesendet grün, Nein, Konflikt und Abgelehnt rot, Wartet, Prüfen und Stand gelb, Gruppe türkis. */
fun ChipKind.tone(): ChipTone = when (this) {
    ChipKind.YES, ChipKind.SENT -> ChipTone.SUCCESS
    ChipKind.NO, ChipKind.CONFLICT, ChipKind.REJECTED -> ChipTone.ERROR
    ChipKind.PENDING -> ChipTone.OPEN
    ChipKind.REVIEW, ChipKind.WAITING, ChipKind.STAND -> ChipTone.WARNING
    ChipKind.AGE_GROUP, ChipKind.PRACTICE -> ChipTone.GROUP
    ChipKind.INFO -> ChipTone.INFO
}

/** Auf einer Karte stehen höchstens zwei Chips; alles Weitere gehört ins Detail. */
const val MAX_CHIPS_PER_CARD = 2

/**
 * Kleines Etikett für einen Zustand. Nicht bedienbar; bedienbar ist die Karte, auf der es sitzt.
 * Mit `stageId` steht vor dem Namen das Logo der Stufe, aber nur, wenn sie ein eigenes hat (sonst bleibt das Etikett wie es war;
 * das Cevi-Logo als Ersatz wäre auf jedem Etikett Wiederholung). Das Logo ist dekorativ, der Name steht daneben.
 */
@Composable
fun StatusChip(kind: ChipKind, text: String, modifier: Modifier = Modifier, stageId: String? = null) {
    val logoId = stageId?.takeIf { kind == ChipKind.AGE_GROUP && it in LocalStageLogos.current }
    val colors = MaterialTheme.cevi
    val scheme = MaterialTheme.colorScheme
    val (surfaceColor, contentColor) = when (kind.tone()) {
        ChipTone.SUCCESS -> colors.successContainer to colors.onSuccessContainer
        ChipTone.ERROR -> scheme.errorContainer to scheme.onErrorContainer
        ChipTone.OPEN -> Color.Transparent to scheme.onSurface
        ChipTone.WARNING -> colors.warningContainer to colors.onWarningContainer
        ChipTone.GROUP -> colors.ageGroupContainer to colors.onAgeGroupContainer
        ChipTone.INFO -> scheme.secondaryContainer to scheme.onSecondaryContainer
    }
    Row(
        modifier
            .heightIn(min = 28.dp)
            .background(surfaceColor, Pill)
            .then(if (kind == ChipKind.PENDING) Modifier.border(1.dp, scheme.outline, Pill) else Modifier)
            .padding(horizontal = 10.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.s1),
    ) {
        logoId?.let { StageLogo(it, size = 20.dp, name = text) }
        kind.icon?.let { Icon(painterResource(it), contentDescription = null, tint = contentColor, modifier = Modifier.size(Metrics.chipIcon.dp())) }
        Text(text, style = MaterialTheme.typography.labelMedium, color = contentColor)
    }
}

/** Etikett aus dem festen Wortset («Wartet», «Gesendet», «Konflikt», «Abgelehnt»). */
@Composable
fun StatusChip(kind: ChipKind, modifier: Modifier = Modifier) {
    val word = requireNotNull(kind.defaultText) { "$kind hat kein festes Wort" }
    StatusChip(kind, stringResource(word), modifier)
}

/** Etikett «Stand von 14:05» für Inhalt aus dem Zwischenspeicher. */
@Composable
fun StandChip(time: String, modifier: Modifier = Modifier) = StatusChip(ChipKind.STAND, stringResource(R.string.stand_of, time), modifier)

/** Marke «Zahl»: nur ungelesene Nachrichten. Weisse Ziffer auf `primary`, ab 100 «99+», stumm für Screenreader. */
@Composable
fun CountBadge(text: String, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val size = Metrics.count.dp()
    Box(
        modifier
            .heightIn(min = size)
            .widthIn(min = size)
            .background(scheme.primary, Pill)
            .padding(horizontal = 6.dp)
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center,
    ) {
        Text(text, style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.ExtraBold, fontFeatureSettings = "tnum"), color = scheme.onPrimary)
    }
}

/**
 * Marke «Punkt»: Neues, das man noch nicht gesehen hat (offene Anmeldung, neue Antwort, Neues im anderen Bereich). 10 dp `primary`
 * mit einem Ring in der Farbe des Untergrunds (`ring`), damit er auch auf der aktiven Fläche sichtbar bleibt. Stumm für Screenreader:
 * Der Satz am Ziel nennt es («Chat, 3 ungelesen»).
 */
@Composable
fun DotMark(modifier: Modifier = Modifier, ring: Color = MaterialTheme.colorScheme.surface) {
    // Der Ring liegt ausserhalb der 10 dp (wie `box-shadow` im Entwurf), darum ist die Fläche 14 dp gross.
    Box(
        modifier
            .size(14.dp)
            .background(ring, Pill)
            .padding(2.dp)
            .background(MaterialTheme.colorScheme.primary, Pill)
            .clearAndSetSemantics {},
    )
}
