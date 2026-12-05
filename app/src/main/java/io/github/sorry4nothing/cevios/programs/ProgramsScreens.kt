package io.github.sorry4nothing.cevios.programs

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.contacts.ContactCard
import io.github.sorry4nothing.cevios.contacts.ContactList
import io.github.sorry4nothing.cevios.lager.openCalendarFile
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.termine.eventDeadlineText
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.DetailSkeleton
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LoadingSkeleton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.StandBar
import io.github.sorry4nothing.cevios.ui.StateTone
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TimelineDay
import io.github.sorry4nothing.cevios.ui.TimelineMonth
import io.github.sorry4nothing.cevios.ui.monthHeading
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.standTime
import io.github.sorry4nothing.cevios.ui.startsNewMonth
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

/**
 * P1: die Programme in einer Zeitleiste. Der Filter nach Gruppe steht nur bei mehr als einer Gruppe (F-18). Fehlt beim Neuladen das Netz,
 * bleibt der letzte Stand der Sitzung stehen und die Stand-Leiste nennt seine Zeit (`staleSince`).
 */
@Composable
fun ProgramListScreen(
    state: ApiResult<ProgramList>?,
    refreshing: Boolean,
    staleSince: Long?,
    onOpen: (String) -> Unit,
    onRetry: () -> Unit,
    onRefresh: () -> Unit,
    /** Konto eines Kindes (P1-K): ohne Filter, der Chip nennt die Antwort der Eltern für das Kind selbst. */
    child: Boolean = false,
) {
    val refreshLabel = stringResource(R.string.refresh)
    // Das Herunterziehen erreichen nicht alle; für TalkBack und Schalterzugriff gibt es dieselbe Aktion als Menüeintrag.
    Column(Modifier.fillMaxSize().semantics { customActions = listOf(CustomAccessibilityAction(refreshLabel) { onRefresh(); true }) }) {
        Header(title = stringResource(R.string.programs_title), focusOnTitle = true)
        when (state) {
            null -> LoadingSkeleton(stringResource(R.string.programs_loading))
            is ApiResult.Failure -> ErrorState(state.error, onRetry)
            is ApiResult.Ok ->
                if (state.value.programs.isEmpty()) {
                    StatePage(R.drawable.ic_calendar, stringResource(R.string.programs_empty_title), stringResource(R.string.programs_empty_text)) {
                        OutlinedPillButton(refreshLabel, onRefresh)
                    }
                } else {
                    Column(Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                        if (staleSince != null) {
                            StandBar(stringResource(R.string.stand_offline_at, standTime(staleSince)), R.drawable.ic_cloud_off, Modifier.padding(horizontal = Spacing.s5))
                        }
                        PullToRefreshBox(isRefreshing = refreshing, onRefresh = onRefresh, modifier = Modifier.weight(1f)) { ProgramTimeline(state.value.programs, onOpen, child) }
                    }
                }
        }
    }
}

/** Filter und Zeitleiste: links das Datum an einer Linie, rechts die Programme dieses Tages als Karten; vor jedem neuen Monat steht seine Überschrift. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramTimeline(all: List<Program>, onOpen: (String) -> Unit, child: Boolean) {
    val today = remember { LocalDate.now() }
    val listState = rememberLazyListState()
    ReselectToTop(listState)
    val groups = remember(all) { filterGroups(all) }
    var chosen by rememberSaveable { mutableStateOf<String?>(null) }
    val shown = filterPrograms(all, chosen, groups)
    val days = groupByDay(shown)
    LazyColumn(state = listState, contentPadding = PaddingValues(start = Spacing.s5, end = Spacing.s5, bottom = Spacing.s4)) {
        if (showsFilter(groups) && !child) {
            item(key = "filter") {
                val label = stringResource(R.string.programs_filter)
                FlowRow(
                    Modifier.fillMaxWidth().padding(bottom = Spacing.s3).pickGroup(label),
                    horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    PickPill(stringResource(R.string.programs_filter_all), chosen == null || groups.none { it.name == chosen }, { chosen = null })
                    groups.forEach { PickPill(it.name, chosen == it.name, { chosen = it.name }) }
                }
            }
        }
        itemsIndexed(days, key = { _, day -> day.programs.first().id }) { index, day ->
            val date = day.date
            if (startsNewMonth(days.getOrNull(index - 1)?.date, date) && date != null) TimelineMonth(monthHeading(date, today))
            TimelineDay(
                weekday = date?.let { weekdayShort(it) },
                dayOfMonth = date?.dayOfMonth?.toString(),
                // «MI 25» liest TalkBack sonst als Kürzel und Zahl: Der Tag wird ausgeschrieben gesprochen.
                spokenDate = date?.let { "${weekdayLong(it)}, ${dayAndMonth(it)}" },
                isLast = index == days.lastIndex,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) { day.programs.forEach { ProgramCard(it, onOpen, child) } }
            }
        }
    }
}

/** Der Satz eines Antwort-Chips («Zusage für 1 Kind offen», «Du kommst»). */
@Composable
internal fun answerText(answer: Answer): String = when (answer.text) {
    AnswerText.CHILDREN_YES -> pluralStringResource(R.plurals.children_yes, answer.count, answer.count)
    AnswerText.CHILDREN_NO -> pluralStringResource(R.plurals.children_no, answer.count, answer.count)
    AnswerText.CHILDREN_OPEN -> pluralStringResource(R.plurals.children_open, answer.count, answer.count)
    AnswerText.CHILDREN_MIXED -> stringResource(R.string.children_mixed, answer.count, answer.second)
    AnswerText.OWN_YES -> stringResource(R.string.own_yes)
    AnswerText.OWN_NO -> stringResource(R.string.own_no)
    AnswerText.OWN_OPEN -> stringResource(R.string.own_open)
}

/** Zeit, Titel, Ort; darunter höchstens zwei Etiketten (Gruppe und Antwort). TalkBack liest die Karte als einen Satz. Namen der Kinder stehen nie darauf. */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramCard(program: Program, onOpen: (String) -> Unit, child: Boolean = false) {
    val time = listTime(program)
    val chips = cardChips(program, child)
    val chipTexts = chips.map { chip ->
        when (chip) {
            is CardChip.Group -> chip.chip.name
            is CardChip.Status -> answerText(chip.answer)
            CardChip.Cancelled -> stringResource(R.string.status_cancelled)
            CardChip.Review -> stringResource(R.string.status_review)
        }
    }
    val spoken = (listOf(program.title, time, program.location) + chipTexts).filterNotNull().joinToString(", ")
    CeviCard(description = spoken, onClick = { onOpen(program.id) }, onClickLabel = stringResource(R.string.program_open)) {
        Text(time, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum"), color = MaterialTheme.colorScheme.onSurface)
        Text(program.title, style = MaterialTheme.typography.titleMedium)
        program.location?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        FlowRow(Modifier.padding(top = Spacing.s1), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            chips.forEachIndexed { i, chip ->
                when (chip) {
                    is CardChip.Group -> StatusChip(ChipKind.AGE_GROUP, chipTexts[i], stageId = chip.chip.stageId)
                    is CardChip.Status -> StatusChip(chip.answer.kind, chipTexts[i])
                    CardChip.Cancelled -> StatusChip(ChipKind.NO, chipTexts[i])
                    CardChip.Review -> StatusChip(ChipKind.REVIEW, chipTexts[i])
                }
            }
        }
    }
}

/** «14:00 bis 17:00», bei mehreren Tagen der Beginn, bei ganztägigen «Ganztägig». */
@Composable
internal fun listTime(program: Program): String = when (val time = program.time()) {
    null -> stringResource(R.string.time_pending)
    is Timing.AllDay ->
        if (time.from == time.until) {
            stringResource(R.string.time_list_all_day)
        } else {
            stringResource(R.string.time_list_until, DateTimeFormatter.ofPattern("d.M.").format(time.until))
        }
    is Timing.Timed ->
        if (time.start.toLocalDate() == time.end.toLocalDate()) {
            stringResource(R.string.time_range, TIME_FORMAT.format(time.start), TIME_FORMAT.format(time.end))
        } else {
            TIME_FORMAT.format(time.start)
        }
}

/** «14:00 bis 17:00» für den Kopf des Details; leer ohne lesbare Zeit oder bei ganztägigen Terminen. */
@Composable
private fun detailTime(program: Program): String? = when (val time = program.time()) {
    is Timing.Timed -> stringResource(R.string.time_range, TIME_FORMAT.format(time.start), TIME_FORMAT.format(time.end))
    else -> null
}

/** P2: das Programm mit den Zusagen zuoberst. */
@Composable
fun ProgramDetailScreen(
    state: ApiResult<Program>?,
    rsvp: RsvpState,
    canSeeRegistrations: Boolean,
    summary: RegistrationSummary?,
    contacts: ApiResult<ContactList>?,
    account: Profile,
    onChild: (childId: String, attending: Boolean) -> Unit,
    onLeader: (attending: Boolean) -> Unit,
    onDismissRsvpError: () -> Unit,
    onRegistrations: () -> Unit,
    onEvent: (String) -> Unit,
    onBack: () -> Unit,
    onRetry: () -> Unit,
    /** Die Kalenderdatei des Termins vom Server (`GET /termine/{id}.ics`); `null`, wenn es sie nicht gibt: Dann trägt die App über den Kalender des Geräts ein. */
    calendarFile: suspend (String) -> ByteArray? = { null },
    /** Konto eines Kindes (P2-K): keine Zusage-Pillen, ein Satz zur Antwort der Eltern; kein Kontakt, kein Anlass, keine Leitungsansicht. */
    child: Boolean = false,
    /** Wohin Zurück führt, wenn nicht zu «Programme» (zum Beispiel «Anlässe»). */
    backLabel: String? = null,
) {
    val back = HeaderButton(R.drawable.ic_back, backLabel ?: stringResource(R.string.back_to_programs), onBack)
    Column(Modifier.fillMaxSize()) {
        when (state) {
            null -> {
                Header(title = null, back = back)
                DetailSkeleton(stringResource(R.string.program_loading))
            }
            is ApiResult.Failure -> {
                Header(title = null, back = back)
                if (state.error == ApiError.NOT_FOUND) {
                    StatePage(R.drawable.ic_not_found, stringResource(R.string.program_gone_title), stringResource(R.string.program_gone_text)) {
                        OutlinedPillButton(stringResource(R.string.to_programs), onBack)
                    }
                } else {
                    ErrorState(state.error, onRetry, onToPrograms = onBack)
                }
            }
            is ApiResult.Ok ->
                if (child) ChildProgramContent(state.value, back) else ProgramContent(state.value, rsvp, canSeeRegistrations, summary, contacts, account, back, onChild, onLeader, onDismissRsvpError, onRegistrations, onEvent, calendarFile)
        }
    }
}

@Composable
private fun ProgramContent(
    program: Program,
    rsvp: RsvpState,
    canSeeRegistrations: Boolean,
    summary: RegistrationSummary?,
    contacts: ApiResult<ContactList>?,
    account: Profile,
    back: HeaderButton,
    onChild: (childId: String, attending: Boolean) -> Unit,
    onLeader: (attending: Boolean) -> Unit,
    onDismissRsvpError: () -> Unit,
    onRegistrations: () -> Unit,
    onEvent: (String) -> Unit,
    calendarFile: suspend (String) -> ByteArray?,
) {
    val date = program.startDay()?.let { "${weekdayLong(it)}, ${dayAndMonth(it)}" }
    val subtitle = listOfNotNull(date, detailTime(program)).joinToString(", ").ifEmpty { null }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(
            title = program.title,
            subtitle = subtitle,
            groups = groupChips(program).takeUnless { program.cancelled }.orEmpty(),
            back = back,
            titleStyle = MaterialTheme.typography.headlineSmall,
            focusOnTitle = true,
        )
        Column(Modifier.padding(horizontal = Spacing.s5), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            ProgramStatus(program)
            if (!program.cancelled) Registrations(program, rsvp, account, onChild, onLeader, onDismissRsvpError)
            Tiles(program)
            Facts(program)
            CalendarButton(program, calendarFile)
            program.event?.let { EventCard(it, program.cancelled, onEvent) }
            ContactSection(contacts)
            LeaderSection(canSeeRegistrations, summary, onRegistrations)
            Box(Modifier.height(Spacing.s4))
        }
    }
}

/**
 * P2-K: das Programm im Konto eines Kindes. Eine Karte sagt «Du kommst» und wer es ändern kann (die Eltern); es gibt keine Pillen zum
 * Antworten, keinen Kontakt mit Telefonnummer, keinen Kalenderknopf, keinen Anlass und nichts für Leitende.
 */
@Composable
private fun ChildProgramContent(program: Program, back: HeaderButton) {
    val date = program.startDay()?.let { "${weekdayLong(it)}, ${dayAndMonth(it)}" }
    val subtitle = listOfNotNull(date, detailTime(program)).joinToString(", ").ifEmpty { null }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        Header(
            title = program.title,
            subtitle = subtitle,
            groups = groupChips(program).takeUnless { program.cancelled }.orEmpty(),
            back = back,
            titleStyle = MaterialTheme.typography.headlineSmall,
            focusOnTitle = true,
        )
        Column(Modifier.padding(horizontal = Spacing.s5), verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
            ProgramStatus(program)
            val answer = childAnswer(program)
            if (answer != null) {
                val title = answerText(answer)
                val note = stringResource(
                    when (answer.text) {
                        AnswerText.OWN_YES -> R.string.child_rsvp_yes
                        AnswerText.OWN_NO -> R.string.child_rsvp_no
                        else -> R.string.child_rsvp_open
                    },
                )
                CeviCard(description = "$title. $note") {
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(note, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Tiles(program, child = true)
            Facts(program, child = true)
            Box(Modifier.height(Spacing.s4))
        }
    }
}

/**
 * Abgesagt: ein Etikett und der Satz, dass nichts mehr zu tun ist. «Wird noch geprüft»: ein Etikett. Ein aktives Programm braucht beides nicht.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ProgramStatus(program: Program) {
    if (!program.cancelled && !program.inReview) return
    if (program.cancelled) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) { StatusChip(ChipKind.NO, stringResource(R.string.status_cancelled)) }
        NoticeBanner(NoticeKind.WARNING, stringResource(R.string.program_cancelled_text))
    } else {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) { StatusChip(ChipKind.REVIEW, stringResource(R.string.status_review)) }
    }
}

/**
 * Die Zusagen: Ja oder Nein für jedes eigene Kind, als Leitung für sich. Die Pillen stehen nur, solange `attendanceOpen` gilt; danach steht
 * der Stand je Kind mit dem Satz, warum. Schlägt das Senden fehl, bleibt die Meldung mit dem Namen stehen und die Pille springt zurück.
 */
@Composable
private fun Registrations(
    program: Program,
    rsvp: RsvpState,
    account: Profile,
    onChild: (childId: String, attending: Boolean) -> Unit,
    onLeader: (attending: Boolean) -> Unit,
    onDismissError: () -> Unit,
) {
    val leader = program.ownRegistration
    if (program.children.isEmpty() && leader == null) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        if (!program.attendanceOpen) {
            SectionTitle(R.string.section_rsvp_closed)
            NoticeBanner(NoticeKind.INFO, stringResource(R.string.rsvp_closed_started))
            program.children.forEach { ClosedAnswer(it.firstName, it.status) }
            if (leader != null) ClosedAnswer(stringResource(R.string.message_you), leader)
            return@Column
        }
        SectionTitle(if (program.children.isEmpty()) R.string.rsvp_section_self else R.string.section_children)
        rsvp.error?.let { error ->
            val name = when (rsvp.failedKey) {
                null -> null
                LEADER_KEY -> stringResource(R.string.rsvp_you_accusative)
                else -> program.children.firstOrNull { it.id == rsvp.failedKey }?.firstName
            }
            val text = if (error == ApiError.NETWORK && name != null) stringResource(R.string.rsvp_not_sent_offline, name) else stringResource(error.text)
            ActionBanner(NoticeKind.ERROR, text, null, null, onDismissError)
        }
        program.children.forEach { child ->
            io.github.sorry4nothing.cevios.ui.RsvpCard(
                name = child.firstName,
                question = stringResource(R.string.rsvp_question, child.firstName),
                answer = child.status,
                isOpen = true,
                locked = rsvp.running,
                pendingAnswer = rsvp.pendingAttending.takeIf { rsvp.pendingKey == child.id },
                sentAt = rsvp.sentAt[child.id],
                closedReason = null,
                onAnswer = { onChild(child.id, it) },
                avatarName = child.firstName,
            )
        }
        if (leader != null) {
            io.github.sorry4nothing.cevios.ui.RsvpCard(
                name = stringResource(R.string.message_you),
                question = stringResource(R.string.rsvp_card_self),
                answer = leader.takeIf { it == "ja" || it == "nein" },
                isOpen = true,
                locked = rsvp.running,
                pendingAnswer = rsvp.pendingAttending.takeIf { rsvp.pendingKey == LEADER_KEY },
                sentAt = rsvp.sentAt[LEADER_KEY],
                closedReason = null,
                onAnswer = onLeader,
                avatarName = account.name,
                avatarUrl = account.imageUrl,
            )
        }
        io.github.sorry4nothing.cevios.ui.SlowHint(rsvp.running)
    }
}

/** Eine Zusage nach dem Beginn: Name und Stand als Wort, nie nur Farbe. */
@Composable
private fun ClosedAnswer(name: String, status: String?) {
    val kind = childAnswerChip(status)
    val word = stringResource(
        when (kind) {
            ChipKind.YES -> R.string.rsvp_yes
            ChipKind.NO -> R.string.rsvp_no
            else -> R.string.registrations_chip_open
        },
    )
    CeviCard(description = "$name, $word") {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(Spacing.s3), verticalAlignment = Alignment.CenterVertically) {
            Text(name, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
            StatusChip(kind, word)
        }
    }
}

/** «In den Kalender»: ein Knopf mit Wort. Ohne lesbare Zeit gibt es nichts einzutragen, dann fehlt er. */
@Composable
private fun CalendarButton(program: Program, calendarFile: suspend (String) -> ByteArray?) {
    if (program.calendarEntry() == null) return
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var noCalendar by remember(program.id) { mutableStateOf(false) }
    var adding by remember(program.id) { mutableStateOf(false) }
    // Erst die Datei des Servers (gleiche Kennung wie im Kalenderabo, also kein Doppel), fehlt sie oder nimmt keine App sie an, der Eintrag
    // aus den Daten der App. Ein zweiter Tipp während des Ladens tut nichts.
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        OutlinedPillButton(
            stringResource(R.string.program_add_to_calendar),
            {
                if (!adding) {
                    adding = true
                    noCalendar = false
                    scope.launch {
                        val opened = calendarFile(program.id)?.let { openCalendarFile(context, it) } == true
                        noCalendar = !opened && !addToCalendar(context, program)
                        adding = false
                    }
                }
            },
            Modifier.fillMaxWidth(),
            icon = R.drawable.ic_calendar_plus,
            loading = adding,
            loadingText = stringResource(R.string.program_calendar_loading),
        )
        if (noCalendar) NoticeBanner(NoticeKind.ERROR, stringResource(R.string.program_no_calendar_app))
    }
}

/** Der Anlass zum Termin: Stand der Anmeldung als Etikett (Symbol und Wort) und der Weg zum Formular. */
@Composable
private fun EventCard(event: ProgramEvent, cancelled: Boolean, onOpen: (String) -> Unit) {
    CeviCard {
        SectionTitle(R.string.event_section)
        when {
            event.registered -> StatusChip(ChipKind.YES, stringResource(R.string.event_registered))
            event.open && !cancelled -> StatusChip(ChipKind.PENDING, stringResource(R.string.event_not_registered))
            else -> StatusChip(ChipKind.NO, stringResource(R.string.event_closed))
        }
        event.deadline?.let { Text(stringResource(R.string.event_deadline, eventDeadlineText(it)), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        // Wer angemeldet ist, sieht und ändert die Anmeldung; wer nicht kann, hat keinen Knopf.
        if (event.registered || (event.open && !cancelled)) {
            OutlinedPillButton(stringResource(if (event.registered) R.string.event_show else R.string.event_register), { onOpen(event.id) }, Modifier.fillMaxWidth())
        }
    }
}

/** «Kontakt» mit den Stufenleitungen des Programms (wer abgesagt hat, fehlt). Ein Fehler beim Laden zeigt keinen Abschnitt. */
@Composable
private fun ContactSection(contacts: ApiResult<ContactList>?) {
    if (contacts !is ApiResult.Ok) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s3)) {
        SectionTitle(R.string.contact_title, Modifier.padding(top = 6.dp))
        ContactCard(contacts.value.contacts)
    }
}

/** «Für Leitende»: «Wer kommt?» mit den Zahlen. Der Knopf fehlt, wenn die Person die Anmeldungen nicht ansehen darf. */
@Composable
private fun LeaderSection(canSeeRegistrations: Boolean, summary: RegistrationSummary?, onRegistrations: () -> Unit) {
    if (!canSeeRegistrations) return
    Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        SectionTitle(R.string.section_leaders, Modifier.padding(top = 6.dp))
        OutlinedPillButton(stringResource(R.string.registrations_action), onRegistrations, Modifier.fillMaxWidth(), icon = R.drawable.ic_group)
        summary?.let {
            Text(
                pluralStringResource(R.plurals.registrations_summary_children, it.total, it.yes, it.no, it.open, it.total),
                style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
    }
}

/** Zwei Kacheln, die Eltern am häufigsten suchen: wann und wo man sich trifft, wann und wo es endet. */
@Composable
private fun Tiles(program: Program, child: Boolean = false) {
    val closing = program.closingTime?.let { runCatching { LocalTime.parse(it) }.getOrNull() }
    val meeting = parseMeetingPoint(program.meetingPoint)
    // Nennt die Webseite eine Zeit, gilt sie; sonst der Beginn aus dem Kalender.
    val meetingTime = meeting.time ?: when (val time = program.time()) {
        is Timing.Timed -> TIME_FORMAT.format(time.start)
        is Timing.AllDay -> stringResource(R.string.time_list_all_day)
        null -> null
    }
    val meetingPoint = meeting.place
    // Im Konto eines Kindes steht bei einem Schluss ohne eigenen Ort «Gleicher Ort» (P2-K).
    val closingLocation = program.closingLocation?.takeIf { it.isNotBlank() } ?: if (child && closing != null) stringResource(R.string.child_same_place) else null
    Row(Modifier.height(IntrinsicSize.Max), horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
        if (meetingTime != null || meetingPoint != null) {
            Tile(stringResource(R.string.section_meeting_point), meetingTime, meetingPoint, Modifier.weight(1f).fillMaxHeight())
        }
        if (closing != null || closingLocation != null) {
            Tile(stringResource(R.string.section_closing), closing?.let { TIME_FORMAT.format(it) }, closingLocation, Modifier.weight(1f).fillMaxHeight())
        }
    }
}

@Composable
private fun Tile(label: String, time: String?, location: String?, modifier: Modifier) {
    CeviCard(modifier = modifier, description = listOfNotNull(label, time, location).joinToString(", ")) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        time?.let { Text(it, style = MaterialTheme.typography.titleLarge.copy(fontFeatureSettings = "tnum")) }
        location?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
    }
}

/** Ort und Mitnehmen, je mit Symbol. Felder ohne Inhalt fallen weg. */
@Composable
private fun Facts(program: Program, child: Boolean = false) {
    // Im Konto eines Kindes steht der Ort schon im Treffpunkt (P2-K).
    val place = program.calendarLocation.takeUnless { child && parseMeetingPoint(program.meetingPoint).place != null }
    val rows = listOf(
        Triple(R.drawable.ic_location, R.string.fact_location, place),
        Triple(R.drawable.ic_bring_along, R.string.section_bring_along, program.bringAlong?.takeIf { it.isNotBlank() }),
    ).filter { it.third != null }
    if (rows.isEmpty()) return
    io.github.sorry4nothing.cevios.ui.ListGroup {
        rows.forEachIndexed { index, (icon, label, value) ->
            io.github.sorry4nothing.cevios.ui.ListRow(icon = icon, title = stringResource(label), subtitle = value.orEmpty())
            if (index < rows.lastIndex) io.github.sorry4nothing.cevios.ui.ListDivider()
        }
    }
}
