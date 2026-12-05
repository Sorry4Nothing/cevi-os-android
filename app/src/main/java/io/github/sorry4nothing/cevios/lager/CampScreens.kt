package io.github.sorry4nothing.cevios.lager

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.CountBadge
import io.github.sorry4nothing.cevios.chat.unreadBadgeText
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.paneTitle
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviMenu
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.DotMark
import io.github.sorry4nothing.cevios.ui.MenuItem
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StandKind
import io.github.sorry4nothing.cevios.ui.TileRow
import io.github.sorry4nothing.cevios.ui.rememberStacked
import io.github.sorry4nothing.cevios.ui.standKind
import io.github.sorry4nothing.cevios.ui.standText
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import io.github.sorry4nothing.cevios.ui.SectionTitle
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@StringRes
private fun roleText(role: CampRole) = when (role) {
    CampRole.LEADERSHIP -> R.string.camp_role_leadership
    CampRole.LEADER -> R.string.camp_role_leader
    CampRole.TEAM -> R.string.camp_role_team
    CampRole.READ_ONLY -> R.string.camp_role_read_only
}

@StringRes
private fun statusText(camp: Camp) = when (camp.status) {
    "aktiv" -> R.string.camp_status_active
    "abgeschlossen" -> R.string.camp_status_closed
    "archiviert" -> R.string.camp_status_archived
    else -> R.string.camp_status_draft
}

private fun statusKind(camp: Camp) = when (camp.status) {
    "aktiv" -> ChipKind.YES
    "abgeschlossen", "archiviert" -> ChipKind.PENDING
    else -> ChipKind.AGE_GROUP
}

/** Lagerwahl (Entwurf L1): meine Lager als Karten, aktive zuerst, abgeschlossene und Übungslager unter ihrem eigenen Abschnitt. */
@Composable
fun CampListScreen(
    state: ApiResult<List<Camp>>?,
    pushMissing: Boolean,
    onDismissPushMissing: () -> Unit,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
) {
    Column(Modifier.fillMaxSize()) {
        Header(title = stringResource(R.string.camps_title), focusOnTitle = true)
        if (pushMissing) {
            Column(Modifier.padding(horizontal = Spacing.s3), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                NoticeBanner(NoticeKind.INFO, stringResource(R.string.camp_push_missing), Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                TextActionButton(stringResource(R.string.close), onDismissPushMissing)
            }
        }
        when (state) {
            null -> CardSkeleton(stringResource(R.string.camps_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry)
            is ApiResult.Ok ->
                if (state.value.isEmpty()) {
                    StatePage(R.drawable.ic_tent, stringResource(R.string.camps_empty_title), stringResource(R.string.camps_empty_text))
                } else {
                    val (open, closed, practice) = state.value.inSections()
                    LazyColumn(
                        contentPadding = PaddingValues(start = Spacing.s3, end = Spacing.s3, bottom = Spacing.s4),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                    ) {
                        items(open, key = { it.id }) { CampCard(it, onOpen) }
                        if (closed.isNotEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.camps_section_closed),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(start = Spacing.s2, top = Spacing.s4).semantics { heading() },
                                )
                            }
                            items(closed, key = { it.id }) { CampCard(it, onOpen) }
                        }
                        if (practice.isNotEmpty()) {
                            item {
                                Text(
                                    stringResource(R.string.camps_section_practice),
                                    style = MaterialTheme.typography.titleMedium,
                                    modifier = Modifier.padding(start = Spacing.s2, top = Spacing.s4).semantics { heading() },
                                )
                            }
                            items(practice, key = { it.id }) { CampCard(it, onOpen) }
                        }
                    }
                }
        }
    }
}

/** Eine Karte der Lagerwahl; TalkBack liest sie als ganzen Satz (Titel, Zustand, Zeitraum, Ort, Rolle). */
@Composable
private fun CampCard(camp: Camp, onOpen: (String) -> Unit) {
    val shape = MaterialTheme.shapes.medium
    val muted = MaterialTheme.colorScheme.onSurfaceVariant
    Column(
        Modifier
            .fillMaxWidth()
            .focusRing(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerLow)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, shape)
            .clickable(onClickLabel = stringResource(R.string.camp_open)) { onOpen(camp.id) }
            .padding(Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.Top) {
            Text(camp.title, style = MaterialTheme.typography.titleLarge, modifier = Modifier.weight(1f))
            if (camp.practice) StatusChip(ChipKind.PRACTICE, stringResource(R.string.camp_practice_chip))
            else StatusChip(statusKind(camp), stringResource(statusText(camp)))
        }
        if (camp.practice) {
            Text(stringResource(R.string.camp_practice_text), style = MaterialTheme.typography.bodyMedium, color = muted)
        } else {
            Text(campDates(camp.from, camp.until), style = MaterialTheme.typography.bodyMedium)
            camp.place?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = muted) }
            Text(
                stringResource(R.string.camp_role, stringResource(roleText(camp.role))),
                style = MaterialTheme.typography.bodyMedium,
                color = muted,
            )
        }
    }
}

/**
 * Der Rahmen des Starts eines Lagers: Kopf, Banner (Warteschlange, abgeschlossenes Lager) und je nach Rolle der Inhalt (`body`;
 * Schnitt A1: Start der Lagerleitung, Start des Teams). Ohne `body` zeigt er, was das Lager selbst hergibt: Zeitraum, Ort, Rolle.
 * `fab` ist die eine Hauptaktion, die über dem Inhalt schwebt.
 */
@Composable
fun CampStartScreen(
    detail: ApiResult<Camp>?,
    queue: QueueState,
    online: Boolean,
    onRetry: () -> Unit,
    onToCamps: () -> Unit,
    onOpenQueue: () -> Unit,
    @StringRes title: Int = R.string.tab_start,
    fab: (@Composable () -> Unit)? = null,
    body: @Composable ColumnScope.(Camp) -> Unit = { camp -> CampInfo(camp) },
) {
    Column(Modifier.fillMaxSize()) {
        when (detail) {
            null -> {
                Header(title = stringResource(title), focusOnTitle = true)
                CardSkeleton(stringResource(R.string.camp_loading), count = 2)
            }
            is ApiResult.Failure -> {
                // Das Lager gibt es für die Person nicht, auch wenn es existiert: Der Server verrät es nicht (404).
                val error = if (detail.error == ApiError.NOT_FOUND) ApiError.FORBIDDEN else detail.error
                Header(title = stringResource(title), focusOnTitle = true)
                ErrorState(error, onRetry, onToPrograms = onToCamps, noAccessText = R.string.state_camp_access_text, homeLabel = R.string.to_camps)
            }
            is ApiResult.Ok -> {
                val camp = detail.value
                Header(title = stringResource(title), subtitle = camp.title, focusOnTitle = true)
                val scroll = rememberScrollState()
                ReselectToTop(scroll)
                Box(Modifier.weight(1f)) {
                    Column(
                        Modifier
                            .fillMaxSize()
                            .verticalScroll(scroll)
                            .padding(horizontal = Spacing.s3, vertical = Spacing.s2)
                            .padding(bottom = if (fab != null) 88.dp else 0.dp),
                        verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                    ) {
                        QueueBanner(queue, online, onOpenQueue)
                        if (camp.practice) {
                            NoticeBanner(
                                NoticeKind.INFO,
                                stringResource(R.string.camp_practice_title) + ". " + stringResource(R.string.camp_practice_text),
                                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        if (camp.readOnly) {
                            NoticeBanner(
                                NoticeKind.INFO,
                                stringResource(R.string.camp_closed_title) + ". " + stringResource(R.string.camp_closed_text),
                                Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                            )
                        }
                        body(camp)
                    }
                    fab?.let { Box(Modifier.align(Alignment.BottomCenter).padding(bottom = Spacing.s3)) { it() } }
                }
            }
        }
    }
}

/** Zeitraum, Ort und Rolle des Lagers in einer Karte (die Fassung des Gerüsts, solange der Inhalt der Rolle fehlt). */
@Composable
fun CampInfo(camp: Camp) {
    Column(
        Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerLow, MaterialTheme.shapes.medium)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, MaterialTheme.shapes.medium)
            .padding(Spacing.s4),
        verticalArrangement = Arrangement.spacedBy(Spacing.s1),
    ) {
        Text(campDates(camp.from, camp.until), style = MaterialTheme.typography.titleMedium)
        camp.place?.let { Text(it, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        Text(
            stringResource(R.string.camp_role, stringResource(roleText(camp.role))),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/** Wann der Stand ist, den die App aus dem Zwischenspeicher zeigt (das Netz fehlt); `null`, wenn alles frisch vom Server kommt. */
val LocalStaleSince = compositionLocalOf<Long?> { null }

/**
 * Stand-Leiste über dem Inhalt eines Lagers: «Ohne Netz, Stand von 14:05», «2 Änderungen warten» (tippen öffnet die Warteschlange)
 * oder «1 Änderung braucht dich». Ein einziger Zustand, als Live-Region angesagt.
 */
@Composable
fun QueueBanner(queue: QueueState, online: Boolean, onOpenQueue: () -> Unit, modifier: Modifier = Modifier) {
    val decisions = queue.needsDecision.size
    val waiting = queue.waiting
    val kind = standKind(decisions, waiting, offline = !online || queue.offline)
    if (kind == StandKind.NONE) return
    val opens = decisions > 0 || waiting > 0
    StandBar(
        standText(kind, if (decisions > 0) decisions else waiting, LocalStaleSince.current),
        kind.icon,
        modifier,
        onClick = if (opens) onOpenQueue else null,
        onClickLabel = stringResource(R.string.queue_open),
    )
}

/**
 * Das Menü «Bereich wechseln» (Board N0): «Programme» mit dem Namen der Abteilung, die aktiven Lager mit Zeitraum (und «n neu»),
 * «Alle Lager». Das Wort des Bereichs steht oben, der Name darunter.
 */
@Composable
fun ModeMenu(
    inCamp: String?,
    camps: List<Camp>,
    unread: Map<String, Int>,
    onDepartment: () -> Unit,
    onCamp: (String) -> Unit,
    onAllCamps: () -> Unit,
    onDismiss: () -> Unit,
) {
    CeviMenu(stringResource(R.string.mode_menu_title), onDismiss) {
        MenuItem(R.drawable.ic_calendar, stringResource(R.string.mode_area_programs), onDepartment, subtitle = stringResource(R.string.department), selected = inCamp == null)
        // Übungslager stehen nach den echten, mit gedämpftem Icon (Entwurf B3).
        camps.filter { it.active }.sortedBy { it.practice }.forEach { camp ->
            val news = (unread[camp.id] ?: 0).takeIf { it > 0 }?.let { pluralStringResource(R.plurals.mode_camp_news, it, it) }
            MenuItem(
                R.drawable.ic_tent, camp.title, { onCamp(camp.id) },
                subtitle = if (camp.practice) stringResource(R.string.mode_practice_sub) else campDates(camp.from, camp.until),
                selected = inCamp == camp.id,
                muted = camp.practice,
                mark = news?.let { text -> { StatusChip(ChipKind.PENDING, text) } },
            )
        }
        MenuItem(R.drawable.ic_tent, stringResource(R.string.mode_all_camps), onAllCamps, radio = false)
    }
}

/**
 * Das Suchfeld oben im Blatt «Mehr» (Board L37). Es ist eine Zeile, die die Suche öffnet: Dort tippt die Person, das Blatt
 * bleibt ein Menü. Mindestens 48 dp, TalkBack nennt sie eine Schaltfläche.
 */
@Composable
private fun MoreSearch(onClick: () -> Unit) {
    val shape = MaterialTheme.shapes.small
    val label = stringResource(R.string.more_search_label)
    Row(
        Modifier
            .fillMaxWidth()
            .heightIn(min = Sizes.touchTarget)
            .focusRing(shape)
            .clip(shape)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .border(1.dp, MaterialTheme.colorScheme.outline, shape)
            .clickable(onClickLabel = label, role = Role.Button, onClick = onClick)
            .padding(horizontal = Spacing.s3),
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(painterResource(R.drawable.ic_search), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(Sizes.icon))
        Text(stringResource(R.string.more_search_hint), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** Ein Eintrag des Blatts «Mehr». `news` zeigt den Punkt «Neues», `count` die Zahl der ungelesenen Nachrichten (nur der Chat). */
class MoreEntry(@StringRes val text: Int, val icon: Int, val news: Boolean = false, val count: Int = 0, val onClick: () -> Unit)

/**
 * Das Blatt «Mehr» (Entwurf L37, B7): Einträge in Abschnitten als Kacheln, zwei Spalten, bei grosser Schrift eine. Dieses Gerüst
 * bringt den Abschnitt «Du»; die Schnitte der Module hängen ihre Abschnitte (Planen, Im Lager, Ablage) an.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun MoreSheet(sections: List<Pair<Int, List<MoreEntry>>>, onDismiss: () -> Unit, onSearch: (() -> Unit)? = null) {
    val singleColumn = rememberStacked()
    CeviSheet(onDismiss, stringResource(R.string.more_title)) {
        onSearch?.let { MoreSearch(it) }
        sections.forEach { (title, entries) ->
            Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                SectionTitle(title)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                    maxItemsInEachRow = if (singleColumn) 1 else 2,
                ) {
                    entries.forEach { entry ->
                        // Zahl und Punkt sind für den Screenreader stumm: Der Satz steht am Eintrag.
                        val state = when {
                            entry.count > 0 -> pluralStringResource(R.plurals.unread_messages, entry.count, entry.count)
                            entry.news -> stringResource(R.string.more_news)
                            else -> null
                        }
                        TileRow(
                            entry.icon, stringResource(entry.text), entry.onClick,
                            Modifier.weight(1f).semantics { state?.let { stateDescription = it } },
                            mark = when {
                                entry.count > 0 -> ({ CountBadge(unreadBadgeText(entry.count).orEmpty()) })
                                entry.news -> ({ DotMark(ring = MaterialTheme.colorScheme.surfaceContainer) })
                                else -> null
                            },
                        )
                    }
                }
            }
        }
    }
}
