package io.github.sorry4nothing.cevios.ui

import androidx.annotation.DrawableRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/**
 * Der Bereichswechsel im Kopf: Programme oder Lager. `name` ist nur das Wort des Bereichs («Programme», «Lager»), nicht der Name der
 * Abteilung oder des Lagers (der steht als Untertitel unter dem Titel). `news` setzt den Punkt, wenn es im anderen Bereich Neues gibt;
 * er steht immer auch im Satz für den Screenreader. `icon`: Kalender für Programme, Zelt für Lager.
 */
class ModeSwitch(
    val name: String,
    val otherAreaName: String,
    val news: Boolean,
    @DrawableRes val icon: Int = R.drawable.ic_tent,
    val onClick: () -> Unit,
)

/** Den Bereichswechsel zeigen die Hauptbildschirme (ohne Zurück-Knopf); `MainContent` setzt ihn nur dort. */
val LocalModeSwitch = compositionLocalOf<ModeSwitch?> { null }

/** Runder Knopf im Kopf. Die Beschreibung ist Pflicht: Der Knopf hat kein Wort. */
class HeaderButton(@DrawableRes val icon: Int, val description: String, val onClick: () -> Unit)

/**
 * Eine Aktion im Kopf mit Wort («Meine Bestellungen»): Was wichtig ist und Platz hat, bekommt ein Wort statt eines Symbols. Bei grosser
 * Schrift steht sie unter dem Titel, damit nichts abgeschnitten wird.
 */
class HeaderWord(val text: String, val onClick: () -> Unit)

/**
 * Der Profil-Knopf: Avatar rechts im Kopf jedes Bildschirms, in beiden Bereichen gleich. Er öffnet das Profil, ohne den Bereich zu
 * wechseln. `news` ist der Punkt für Neues bei «Meine Anfragen» oder «Raumanfragen entscheiden».
 */
class ProfileEntry(val name: String, val imageUrl: String?, val news: Boolean, val onClick: () -> Unit)

val LocalProfileEntry = compositionLocalOf<ProfileEntry?> { null }

/** Der Name des offenen Lagers: Er steht als Untertitel unter dem Titel der Hauptbildschirme des Bereichs «Lager» (Board N0). */
val LocalAreaSubtitle = compositionLocalOf<String?> { null }

/** Der Satz für den Screenreader am Profil-Knopf: «Profil» und, wenn es Neues gibt, «Neues». */
fun profileButtonDescription(profile: String, news: String, hasNews: Boolean): String = if (hasNews) "$profile, $news" else profile

/** Der Satz für den Screenreader an der Bereichspille: «Bereich Lager. Wechseln. Neues im Bereich Programme». */
fun modePillDescription(areaSentence: String, newsSentence: String, hasNews: Boolean): String = if (hasNews) areaSentence + newsSentence else areaSentence

/**
 * Derselbe Kopf auf jedem Bildschirm: oben eine Zeile (48 dp) mit Bereichspille (Hauptbildschirme) oder Zurück links, rechts
 * höchstens zwei Rundknöpfe und immer der Profil-Knopf; darunter der Titel mit höchstens einer Zeile Meta. Keine Überzeile.
 * Der Titel ist eine Überschrift, bricht um und wird nie gekürzt; nach dem Öffnen springt der Fokus auf ihn (`focusOnTitle`).
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Header(
    title: String?,
    modifier: Modifier = Modifier,
    /** Kontext als Satzteil unter dem Titel (Datum, Programm); keine Überzeile über dem Titel. */
    subtitle: String? = null,
    /** Stufe, deren Logo vor dem Untertitel steht (dekorativ, der Name steht im Untertitel). */
    subtitleStageId: String? = null,
    /** Gruppen (Stufe, Team) als Chips unter dem Untertitel; höchstens zwei. */
    groups: List<GroupChip> = emptyList(),
    back: HeaderButton? = null,
    action: HeaderButton? = null,
    /** Eine zweite Aktion links neben `action` (zum Beispiel «Merken» vor «Weitere Aktionen»). */
    extraAction: HeaderButton? = null,
    mode: ModeSwitch? = if (back == null) LocalModeSwitch.current else null,
    titleStyle: TextStyle = MaterialTheme.typography.headlineLarge,
    focusOnTitle: Boolean = false,
    profile: ProfileEntry? = LocalProfileEntry.current,
    /** Eine Aktion mit Wort links neben dem Profil-Knopf; bei grosser Schrift unter dem Titel. */
    wordAction: HeaderWord? = null,
) {
    val stacked = rememberStacked()
    Column(
        modifier.fillMaxWidth().padding(start = Spacing.s3, top = Spacing.s2, end = Spacing.s3, bottom = Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
    ) {
        // Ohne Knopf fällt die Zeile weg: Auf den Startscreens steht der Titel direkt oben.
        if (back != null || action != null || extraAction != null || mode != null || profile != null || (wordAction != null && !stacked)) {
            Row(Modifier.fillMaxWidth().heightIn(min = Metrics.roundButton.dp()), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                back?.let { RoundButton(it) }
                mode?.let { ModePill(it, Modifier.weight(1f, fill = false)) }
                Spacer(Modifier.weight(1f))
                extraAction?.let { RoundButton(it) }
                action?.let { RoundButton(it) }
                if (!stacked) wordAction?.let { TextActionButton(it.text, it.onClick) }
                profile?.let { ProfileButton(it) }
            }
        }
        if (title != null) {
            Column(Modifier.padding(horizontal = Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                val focus = remember { FocusRequester() }
                if (focusOnTitle) LaunchedEffect(title) { focus.requestFocus() }
                Text(
                    title,
                    style = titleStyle,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .then(if (focusOnTitle) Modifier.focusRequester(focus).focusTarget() else Modifier)
                        .semantics { heading() },
                )
                (subtitle ?: if (mode != null) LocalAreaSubtitle.current else null)?.let {
                    Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                        subtitleStageId?.let { id -> StageLogo(id, size = 24.dp, name = it) }
                        Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.weight(1f, fill = false))
                    }
                }
            }
            if (stacked) wordAction?.let { Box(Modifier.padding(horizontal = Spacing.s1)) { TextActionButton(it.text, it.onClick) } }
            if (groups.isNotEmpty()) {
                FlowRow(
                    Modifier.padding(horizontal = Spacing.s2),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) { groups.take(MAX_CHIPS_PER_CARD).forEach { StatusChip(ChipKind.AGE_GROUP, it.name, stageId = it.stageId) } }
            }
        }
    }
}

/**
 * Runder Kopf-Knopf (Rundknopf): 48 dp (bei 200 %: 56), Fläche `surfaceContainerLow`, Rand `outlineVariant`, Icon 24. Nur mit
 * sprechender Beschreibung («Zurück zu Programme»). `plain` ist ohne Fläche und Rand (Schliessen im Blatt, Aktion in einer Zeile).
 */
@Composable
fun RoundButton(button: HeaderButton, modifier: Modifier = Modifier, plain: Boolean = false) {
    val size = Metrics.roundButton.dp()
    val source = remember { MutableInteractionSource() }
    Box(
        modifier
            .size(size)
            .focusRing(Pill)
            .clip(Pill)
            .then(
                if (plain) Modifier else Modifier.background(MaterialTheme.colorScheme.surfaceContainerLow).border(1.dp, MaterialTheme.colorScheme.outlineVariant, Pill),
            )
            .pressedOverlay(source, Pill)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = button.onClick)
            .semantics { contentDescription = button.description },
        contentAlignment = Alignment.Center,
    ) {
        Icon(painterResource(button.icon), contentDescription = null, tint = MaterialTheme.colorScheme.onSurface, modifier = Modifier.size(Metrics.icon.dp()))
    }
}

/** Der Profil-Knopf: 48 dp Trefferfläche, Avatar 40 dp, oben rechts der Punkt bei Neuem. */
@Composable
fun ProfileButton(profile: ProfileEntry, modifier: Modifier = Modifier) {
    val size = Metrics.roundButton.dp()
    val source = remember { MutableInteractionSource() }
    val description = profileButtonDescription(stringResource(R.string.profile_button), stringResource(R.string.profile_button_news), profile.news)
    Box(
        modifier
            .size(size)
            .focusRing(Pill)
            .clip(Pill)
            .pressedOverlay(source, Pill)
            .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = profile.onClick)
            .semantics { contentDescription = description },
        contentAlignment = Alignment.Center,
    ) {
        Avatar(profile.name, size = Metrics.avatarInButton.dp(), imageUrl = profile.imageUrl, scaled = false)
        if (profile.news) DotMark(Modifier.align(Alignment.TopEnd))
    }
}

/** Der Bereichswechsel als Pille: Icon, Wort des Bereichs, Pfeil; ein roter Punkt oben rechts, wenn es im anderen Bereich Neues gibt. */
@Composable
private fun ModePill(mode: ModeSwitch, modifier: Modifier = Modifier) {
    val scheme = MaterialTheme.colorScheme
    val description = modePillDescription(stringResource(R.string.mode_description, mode.name), stringResource(R.string.mode_news, mode.otherAreaName), mode.news)
    val source = remember { MutableInteractionSource() }
    Box(modifier.heightIn(min = Metrics.roundButton.dp())) {
        Row(
            Modifier
                .heightIn(min = Metrics.roundButton.dp())
                .focusRing(Pill)
                .clip(Pill)
                .background(scheme.surfaceContainerLow)
                .border(1.dp, scheme.outlineVariant, Pill)
                .pressedOverlay(source, Pill)
                .clickable(interactionSource = source, indication = null, role = Role.Button, onClick = mode.onClick)
                .semantics { contentDescription = description }
                .padding(start = Spacing.s3, end = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            Icon(painterResource(mode.icon), contentDescription = null, tint = MaterialTheme.cevi.accent, modifier = Modifier.size(Metrics.icon.dp()))
            Text(mode.name, style = MaterialTheme.typography.labelLarge, color = scheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
            Icon(painterResource(R.drawable.ic_chevron_down), contentDescription = null, tint = scheme.onSurface, modifier = Modifier.size(Metrics.icon.dp()))
        }
        if (mode.news) DotMark(Modifier.align(Alignment.TopEnd).padding(2.dp))
    }
}
