package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.SectionHeader
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

/** Die eine Hauptaktion des Starts: «Schnell erfassen». Es gibt sie nur, wo die Rolle Aufgaben anlegen darf. */
@Composable
fun StartFab(vm: TasksViewModel, rights: TaskRights) {
    if (rights.edit) PrimaryButton(stringResource(R.string.start_quick), vm::openQuick, icon = R.drawable.ic_plus)
}

/**
 * Start der Lagerleitung und der Leitung (Board L2): Fortschritt, Lager-Check, «Für dich», Pinnwand und «Kommt als Nächstes».
 * Was die Rolle nicht lesen darf, fehlt.
 */
@Composable
fun ColumnScope.LeadershipStart(
    vm: TasksViewModel,
    camp: Camp,
    check: CheckViewModel,
    comms: CommsViewModel,
    readCheck: Boolean,
    readPinboard: Boolean,
    onOpenTask: (String) -> Unit,
    onOpenTasks: () -> Unit,
    onOpenCheck: () -> Unit,
    onOpenPinboard: () -> Unit,
    onOpenMeeting: (String) -> Unit = {},
    onOpenTimeline: (() -> Unit)? = null,
) {
    val data by vm.start.collectAsState()
    val reloads by vm.reloads.collectAsState()
    val today = remember { todayInCamp() }
    LaunchedEffect(camp.id, reloads) { vm.loadStart(silent = reloads > 0) }

    when (val start = data.start) {
        null -> CardSkeleton(stringResource(R.string.camp_start_loading), count = 2)
        is ApiResult.Failure -> ErrorState(start.error, { vm.loadStart(silent = false) }, Modifier.heightIn(min = 420.dp))
        is ApiResult.Ok -> {
            val value = start.value
            ProgressCard(value, camp)
            if (readCheck) CheckCard(check, onOpenCheck)
            nextWeatherWarning(data.weather, today)?.let { (day, warnings) ->
                val names = warnings.map { stringResource(weatherText(it)) }
                NoticeBanner(
                    NoticeKind.WARNING,
                    stringResource(R.string.start_weather, weatherDayName(day, today), names.joinToString(", ")),
                    Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                )
            }
            // Ohne Wetter sagt der Satz, warum (Ort fehlt, nicht gefunden, Dienst nicht erreichbar); mit Wetter bleibt er weg.
            if (data.weather?.days.isNullOrEmpty()) WeatherPlaceNotice(data.weather?.place)
            value.own?.let { own ->
                val sorted = own.sortedWith(compareBy({ TaskRules.dueDate(it) ?: LocalDate.MAX }, { it.order }))
                StartSection(
                    stringResource(R.string.start_for_you),
                    actionLabel = if (own.size > START_TASKS) stringResource(R.string.start_all_count, own.size) else null,
                    onAction = onOpenTasks,
                ) {
                    if (own.isEmpty()) {
                        Text(stringResource(R.string.start_nothing_open), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        TaskListGroup(sorted.take(START_TASKS), today, onOpenTask)
                    }
                }
            }
            if (readPinboard) PinboardSection(comms, camp.id, onOpenPinboard)
            val meeting = data.meeting
            val milestone = value.progress.milestones?.next
            if (meeting != null || milestone != null) {
                StartSection(stringResource(R.string.start_next_up)) {
                    ListGroup {
                        if (meeting != null) {
                            val whenText = when (val label = dayLabel(meeting.date, today)) {
                                DayLabel.Today -> stringResource(R.string.day_today)
                                DayLabel.Tomorrow -> stringResource(R.string.day_tomorrow)
                                is DayLabel.Name -> label.text
                            }
                            val line = listOfNotNull(whenText, meeting.time?.takeIf { it.isNotBlank() }, meeting.place?.takeIf { it.isNotBlank() }).joinToString(", ")
                            ListRow(R.drawable.ic_calendar, meeting.title, subtitle = line, onClick = { onOpenMeeting(meeting.id) }, clickLabel = stringResource(R.string.meetings_open), chevron = true)
                        }
                        if (meeting != null && milestone != null) ListDivider()
                        if (milestone != null) {
                            ListRow(
                                R.drawable.ic_flag, stringResource(R.string.start_milestone_row, milestone.title), subtitle = formatDayLong(milestone.date),
                                onClick = onOpenTimeline, clickLabel = stringResource(R.string.timeline_title), chevron = onOpenTimeline != null,
                            )
                        }
                    }
                }
            }
        }
    }
}

private const val START_TASKS = 5

/** Der Überblick des Lagers: Check-Karte mit einem Satz und dem Stand als Wort (F-35). Fehlt der Check, fehlt die Karte. */
@Composable
private fun CheckCard(check: CheckViewModel, onOpen: () -> Unit) {
    val data by check.data.collectAsState()
    LaunchedEffect(Unit) { check.load(silent = check.data.value != null) }
    val result = (data as? ApiResult.Ok)?.value?.check ?: return
    val open = CheckRules.blockingCount(result)
    val notes = CheckRules.noteCount(result)
    val summary = listOfNotNull(
        if (open > 0) pluralStringResource(R.plurals.start_check_open, open, open) else null,
        if (notes > 0) pluralStringResource(R.plurals.start_check_notes, notes, notes) else null,
    ).joinToString(", ").ifEmpty { stringResource(R.string.start_check_ok) }
    val kind = when (result.level) {
        CheckLevel.READY -> ChipKind.YES to R.string.check_level_ready
        CheckLevel.NOTES -> ChipKind.REVIEW to R.string.check_level_notes
        CheckLevel.OPEN -> ChipKind.REVIEW to R.string.check_level_open
    }
    CeviCard(description = stringResource(R.string.check_title) + ", " + summary + ", " + stringResource(kind.second), onClick = onOpen, onClickLabel = stringResource(R.string.check_title)) {
        Text(stringResource(R.string.check_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(summary, style = MaterialTheme.typography.bodyMedium)
        StatusChip(kind.first, stringResource(kind.second))
    }
}

/** Die jüngsten zwei Mitteilungen der Pinnwand mit Weg zur ganzen Pinnwand (Board L2, L3). */
@Composable
private fun PinboardSection(comms: CommsViewModel, campId: String, onOpen: () -> Unit) {
    val posts by comms.posts.collectAsState()
    LaunchedEffect(campId) { comms.loadPosts(silent = comms.posts.value != null) }
    val list = (posts as? ApiResult.Ok)?.value.orEmpty()
    StartSection(stringResource(R.string.pinboard_title), actionLabel = stringResource(R.string.start_open_pinboard), onAction = onOpen) {
        when {
            posts == null -> Unit
            list.isEmpty() -> Text(stringResource(R.string.start_pinboard_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            else -> ListGroup {
                list.take(START_POSTS).forEachIndexed { index, post ->
                    if (index > 0) ListDivider()
                    val who = post.author?.display
                    val whenText = post.createdAt?.let { newsTime(it) }
                    ListRow(
                        R.drawable.ic_pin, post.title,
                        subtitle = listOfNotNull(who, whenText).joinToString(", ").ifBlank { null },
                        onClick = onOpen, clickLabel = stringResource(R.string.start_open_pinboard), chevron = true,
                        trailing = if (post.important) ({ StatusChip(ChipKind.REVIEW, stringResource(R.string.post_important)) }) else null,
                    )
                }
            }
        }
    }
}

private const val START_POSTS = 2

/**
 * Start des Teams (Board L3): «Dein Platz» (Heute, Dienste, Packliste), eigene Aufgaben, Pinnwand und Notfall in Reichweite.
 * Das Team erfasst keine Aufgaben (F-48): Es gibt keinen Knopf dafür. Zimmer, Fahrt und Gruppe stehen hier noch nicht
 * (Route fehlt: Sammelaufruf «Mein Bereich» mit Zimmer, Fahrt und Gruppe).
 */
@Composable
fun ColumnScope.TeamStart(
    vm: TasksViewModel,
    camp: Camp,
    comms: CommsViewModel,
    readPinboard: Boolean,
    readPacking: Boolean,
    readEmergency: Boolean,
    onOpenTask: (String) -> Unit,
    onOpenTasks: () -> Unit,
    live: LiveViewModel? = null,
    onOpenToday: () -> Unit = {},
    onOpenShifts: () -> Unit = {},
    onOpenPacking: () -> Unit = {},
    onOpenPinboard: () -> Unit = {},
    onOpenEmergency: () -> Unit = {},
) {
    val reloads by vm.reloads.collectAsState()
    val tasks by vm.tasks.collectAsState()
    val today = remember { todayInCamp() }
    LaunchedEffect(camp.id, reloads) { vm.loadStart(silent = reloads > 0) }

    when (val state = tasks) {
        null -> CardSkeleton(stringResource(R.string.camp_start_loading), count = 2)
        is ApiResult.Failure -> ErrorState(state.error, vm::retryTasks, Modifier.heightIn(min = 420.dp))
        is ApiResult.Ok -> {
            val own = TaskRules.mine(state.value, vm.self.id, MineSort.DUE, today).filterNot { it.done }
            if (live != null) TeamPlace(live, camp, today, readPacking, onOpenToday, onOpenShifts, onOpenPacking)
            if (own.isNotEmpty()) {
                StartSection(
                    stringResource(R.string.team_my_tasks),
                    actionLabel = if (own.size > START_TASKS) stringResource(R.string.start_all_count, own.size) else null,
                    onAction = onOpenTasks,
                ) { TaskListGroup(own.take(START_TASKS), today, onOpenTask) }
            }
            if (readPinboard) PinboardSection(comms, camp.id, onOpenPinboard)
            if (readEmergency) {
                ListGroup {
                    ListRow(
                        R.drawable.ic_phone, stringResource(R.string.emerg_title), subtitle = stringResource(R.string.start_emergency_sub),
                        onClick = onOpenEmergency, clickLabel = stringResource(R.string.emerg_title), chevron = true,
                    )
                }
            }
            if (own.isEmpty() && live == null && !readPinboard && !readEmergency) {
                Column(Modifier.fillMaxWidth().padding(vertical = Spacing.s6), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    Text(stringResource(R.string.team_empty_title), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                    Text(stringResource(R.string.team_empty_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
    }
}

/** «Dein Platz»: Heute, meine nächsten Dienste und der Stand der Packliste, je eine Zeile; was die Rolle nicht lesen darf, fehlt. */
@Composable
private fun TeamPlace(live: LiveViewModel, camp: Camp, today: LocalDate, readPacking: Boolean, onToday: () -> Unit, onShifts: () -> Unit, onPacking: () -> Unit) {
    val week by live.myWeek.collectAsState()
    val pack by live.pack.collectAsState()
    LaunchedEffect(camp.id) {
        live.loadMyWeek()
        if (readPacking) live.loadPack(silent = live.pack.value is ApiResult.Ok)
    }
    val shifts = week?.shifts.orEmpty().sortedBy { it.date }
    val packCount = (pack as? ApiResult.Ok)?.value?.let(LiveRules::packCount)
    val started = parseDay(camp.from)?.let { !today.isBefore(it) } ?: false
    StartSection(stringResource(R.string.start_your_place)) {
        ListGroup {
            ListRow(
                R.drawable.ic_home, stringResource(R.string.today_title),
                subtitle = if (started) dayTitle(today.toString()) else stringResource(R.string.start_today_sub_none),
                onClick = onToday, clickLabel = stringResource(R.string.today_title), chevron = true,
            )
            shifts.firstOrNull()?.let { first ->
                ListDivider()
                val line = stringResource(R.string.team_duty_line, first.duty?.name ?: stringResource(R.string.today_duty_unknown), dayTitle(first.date))
                ListRow(R.drawable.ic_clock, stringResource(R.string.team_my_duties), subtitle = line, onClick = onShifts, clickLabel = stringResource(R.string.team_my_duties), chevron = true)
            }
            if (readPacking) {
                ListDivider()
                ListRow(
                    R.drawable.ic_bring_along, stringResource(R.string.pack_title),
                    subtitle = packCount?.let { (done, total) -> stringResource(R.string.team_pack_row, done, total) },
                    onClick = onPacking, clickLabel = stringResource(R.string.pack_title), chevron = true,
                )
            }
        }
    }
}

/** Abschnitt des Starts: Überschrift mit Textknopf, darunter der Inhalt. */
@Composable
private fun StartSection(title: String, actionLabel: String? = null, onAction: (() -> Unit)? = null, content: @Composable ColumnScope.() -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionHeader(title, actionLabel = actionLabel, onAction = onAction)
        content()
    }
}

/** Aufgaben als eine Gruppe von Zeilen mit Trennern. */
@Composable
internal fun TaskListGroup(tasks: List<CampTask>, today: LocalDate, onOpen: (String) -> Unit) {
    ListGroup {
        tasks.forEachIndexed { index, task ->
            if (index > 0) ListDivider()
            TaskListRow(task, today, onOpen = { onOpen(task.id) })
        }
    }
}

/** Countdown, Fortschrittsbalken und die Zähler (Board L2). Der Balken sagt dem Screenreader den Anteil in Prozent. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgressCard(start: CampStart, camp: Camp) {
    val label = when (val label = countdownLabel(start.countdown)) {
        is CountdownLabel.DaysToGo -> pluralStringResource(R.plurals.start_days_to_go, label.days, label.days)
        CountdownLabel.StartsToday -> stringResource(R.string.start_starts_today)
        is CountdownLabel.DayOf -> stringResource(R.string.start_day_of, label.day, label.total)
        CountdownLabel.Over -> stringResource(R.string.start_over)
    }
    val tasks = start.progress.tasks
    CeviCard {
        Text(label, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
        Text(campDates(camp.from, camp.until), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (tasks != null && tasks.total > 0) {
            val percent = percentDone(tasks)
            val name = stringResource(R.string.start_progress_label)
            val text = stringResource(R.string.start_percent_done, percent)
            Box(
                Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(Pill)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .semantics(mergeDescendants = true) {
                        contentDescription = name
                        stateDescription = text
                        progressBarRangeInfo = ProgressBarRangeInfo(percent / 100f, 0f..1f)
                    },
            ) {
                Box(Modifier.fillMaxWidth(percent / 100f).fillMaxHeight().clip(Pill).background(MaterialTheme.cevi.accent))
            }
            Text(text, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                if (tasks.overdue > 0) StatusChip(ChipKind.NO, stringResource(R.string.start_overdue_count, tasks.overdue))
                start.own?.size?.takeIf { it > 0 }?.let { StatusChip(ChipKind.PENDING, stringResource(R.string.start_own_count, it)) }
            }
        }
    }
}

/** Eine Aufgabe in einer Liste (Heute): eigene Gruppe mit einer Zeile. */
@Composable
internal fun StartTaskRow(task: CampTask, today: LocalDate, onOpen: () -> Unit) {
    ListGroup { TaskListRow(task, today, onOpen) }
}



@Composable
internal fun newsText(kind: String, title: String?): String = when (kind) {
    "aufgabe_zugeteilt" -> if (title != null) stringResource(R.string.news_assigned, title) else stringResource(R.string.news_assigned_generic)
    "aufgabe_geaendert" -> if (title != null) stringResource(R.string.news_changed, title) else stringResource(R.string.news_changed_generic)
    "frist" -> if (title != null) stringResource(R.string.news_due, title) else stringResource(R.string.news_due_generic)
    "erwaehnung" -> stringResource(R.string.news_mention)
    "pinnwand_wichtig" -> stringResource(R.string.news_pinboard)
    "eingang_antwort" -> stringResource(R.string.news_reply)
    "diensttausch_anfrage" -> stringResource(R.string.news_swap_request)
    "diensttausch_entscheid" -> stringResource(R.string.news_swap_decision)
    "anwesenheit_anfrage" -> stringResource(R.string.news_attendance)
    else -> stringResource(R.string.news_other)
}

/** Der Tag einer Benachrichtigung in der Zeit des Lagers; `null`, wenn die Zeit nicht lesbar ist. */
internal fun notificationDay(iso: String): LocalDate? = runCatching { Instant.parse(iso).atZone(ZoneId.of("Europe/Zurich")).toLocalDate() }.getOrNull()

/** «Heute, 20:14», «Gestern, 20:14» oder «15. März, 20:14» in der Zeit des Lagers. */
@Composable
internal fun newsTime(iso: String): String {
    val zone = ZoneId.of("Europe/Zurich")
    val moment = runCatching { Instant.parse(iso).atZone(zone) }.getOrNull() ?: return iso
    val time = "%02d:%02d".format(moment.hour, moment.minute)
    val today = LocalDate.now(zone)
    return when (moment.toLocalDate()) {
        today -> stringResource(R.string.time_today, time)
        today.minusDays(1) -> stringResource(R.string.time_yesterday, time)
        else -> formatDay(moment.toLocalDate().toString()) + ", " + time
    }
}

@Composable
internal fun weatherDayName(day: LocalDate, today: LocalDate): String = when (java.time.temporal.ChronoUnit.DAYS.between(today, day)) {
    0L -> stringResource(R.string.day_today)
    1L -> stringResource(R.string.day_tomorrow)
    else -> weekdayName(day)
}

@androidx.annotation.StringRes
internal fun weatherText(code: String): Int = when (code) {
    "gewitter" -> R.string.weather_thunder
    "boeen" -> R.string.weather_gusts
    "hitze" -> R.string.weather_heat
    "regen" -> R.string.weather_rain
    else -> R.string.weather_other
}
