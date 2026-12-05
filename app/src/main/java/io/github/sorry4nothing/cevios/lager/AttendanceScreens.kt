package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.rowAction
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.pickGroup
import androidx.compose.ui.res.pluralStringResource
import java.time.Instant

/** Das Wort zu einem Wert der Anwesenheit: Da, Frei, Offen. */
@Composable
private fun Attendance.word(): String = stringResource(
    when (this) {
        Attendance.PRESENT -> R.string.att_present
        Attendance.ABSENT -> R.string.att_absent
        Attendance.OPEN -> R.string.att_open
    },
)

/**
 * Anwesenheit (Entwurf L26): die eigene Zeile als Raster aus Tagen und Abschnitten. Ein Tipp auf ein Feld wechselt zwischen Da, Frei
 * und Offen, «Ganzer Tag» setzt alle Abschnitte mit einem Tipp. «Speichern» trägt offene Felder bis zur Frist direkt ein; ein
 * schon bestätigtes Feld (oder jedes nach der Frist) braucht eine Anfrage an die Lagerleitung. Die Lagerleitung entscheidet die
 * Anfragen und setzt die Frist; wer alle lesen darf, sieht die Zusammenfassung. Der Server kennt dafür keine Warteschlange: Ohne
 * Netz scheitert das Speichern, der Entwurf bleibt.
 */
@Composable
fun AttendanceScreen(frame: LiveFrame) {
    val vm = frame.vm
    val rights = frame.rights
    val ownState by vm.own.collectAsState()
    val draft by vm.draft.collectAsState()
    val scheduleState by vm.schedule.collectAsState()
    val teamState by vm.team.collectAsState()
    val requestsState by vm.requests.collectAsState()
    val busy by vm.busy.collectAsState()
    var deadlineDialog by remember { mutableStateOf(false) }
    var requestNote by remember { mutableStateOf(false) }
    // Wer das Recht `anwesenheit.eigene` nicht hat (Rolle «Lesen»), hat keine eigene Zeile; der Server antwortet dort 403.
    val loadsOwn = frame.camp?.permissions()?.may("anwesenheit.eigene") == true
    LaunchedEffect(frame.camp?.id) {
        vm.loadSchedule(silent = vm.schedule.value is ApiResult.Ok)
        if (loadsOwn) vm.loadOwn(silent = vm.own.value is ApiResult.Ok)
        if (rights.readAttendance) vm.loadTeam(silent = vm.team.value is ApiResult.Ok)
        if (rights.decideAttendance) vm.loadRequests(silent = vm.requests.value is ApiResult.Ok)
    }

    LivePage(frame, stringResource(R.string.att_title), stringResource(R.string.att_subtitle)) {
        val schedule = (scheduleState as? ApiResult.Ok)?.value
        when {
            scheduleState == null || (ownState == null && loadsOwn) -> CardSkeleton(stringResource(R.string.att_loading))
            scheduleState is ApiResult.Failure -> NoNetErrorState((scheduleState as ApiResult.Failure).error, R.string.state_no_net_attendance) { vm.loadSchedule() }
            schedule == null || schedule.days.isEmpty() || schedule.sections.isEmpty() ->
                StatePage(R.drawable.ic_calendar, stringResource(R.string.att_no_days_title), stringResource(R.string.att_no_days_text))
            else -> {
                val own = (ownState as? ApiResult.Ok)?.value
                val ownError = ownState as? ApiResult.Failure
                LiveColumn {
                    if (ownError != null && own == null) {
                        ErrorState(ownError.error, { vm.loadOwn() }, Modifier.heightIn(min = ERROR_MIN))
                    }
                    if (own != null) {
                        OwnAttendance(frame, schedule, own, draft, busy, onRequest = { requestNote = true }, onDeadline = { deadlineDialog = true })
                    }
                    if (rights.decideAttendance) {
                        when (val result = requestsState) {
                            is ApiResult.Ok -> RequestsSection(frame, result.value, busy)
                            is ApiResult.Failure -> ErrorState(result.error, { vm.loadRequests() }, Modifier.heightIn(min = ERROR_MIN))
                            null -> Unit
                        }
                        if (own == null) DeadlineRow(frame, null, { deadlineDialog = true })
                    }
                    if (rights.readAttendance) {
                        when (val result = teamState) {
                            is ApiResult.Ok -> TeamSection(LiveRules.team(result.value, schedule, (requestsState as? ApiResult.Ok)?.value.orEmpty()))
                            is ApiResult.Failure -> NoNetErrorState(result.error, R.string.state_no_net_attendance, Modifier.heightIn(min = ERROR_MIN)) { vm.loadTeam() }
                            null -> Unit
                        }
                    }
                }
            }
        }
    }
    if (deadlineDialog) {
        val current = LiveRules.deadlineDate((ownState as? ApiResult.Ok)?.value?.deadline)
        DateDialog(
            initial = current?.toString(),
            onPick = { date ->
                deadlineDialog = false
                vm.setDeadline(date?.let(::parseDay))
            },
            onDismiss = { deadlineDialog = false },
            clearText = R.string.att_deadline_clear,
        )
    }
    if (requestNote) {
        TextDialog(
            stringResource(R.string.att_request_title), stringResource(R.string.att_request_note), "", maxChars = NOTE_CHARS,
            confirmText = stringResource(R.string.att_request_send), allowEmpty = true, multiline = true,
            onConfirm = { text -> requestNote = false; vm.requestAttendance(text) }, onDismiss = { requestNote = false },
        )
    }
}

private val ERROR_MIN = 320.dp
private const val NOTE_CHARS = 500

/** Die eigene Zeile: Name, Raster, Hinweis zur Frist, «Speichern» und die Anfragen. */
@Composable
private fun OwnAttendance(frame: LiveFrame, schedule: Schedule, own: AttendanceOwn, draft: Map<AttendanceKey, Attendance>, busy: Boolean, onRequest: () -> Unit, onDeadline: () -> Unit) {
    val vm = frame.vm
    val now = remember { Instant.now() }
    val passed = LiveRules.deadlinePassed(own.deadline, now)
    val plan = LiveRules.plan(own, draft, passed)
    val editable = frame.rights.ownAttendance
    val sections = schedule.sections.sortedBy { it.order }

    Text(frame.self.display, style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
    own.deadline?.let { deadline ->
        val date = LiveRules.deadlineDate(deadline)
        Text(
            stringResource(if (passed) R.string.att_deadline_passed else R.string.att_deadline_until, date?.let { formatDay(it.toString()) } ?: deadline),
            style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
    if (frame.rights.decideAttendance) DeadlineRow(frame, own.deadline, onDeadline)

    schedule.days.sortedBy { it.date }.forEachIndexed { index, day ->
        val title = stringResource(R.string.att_day_numbered, formatMeetingShortDay(day.date), index + 1)
        val values = sections.map { s ->
            val key = AttendanceKey(day.id, s.id)
            draft[key] ?: LiveRules.valueOf(own, day.id, s.id)
        }
        Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f).semantics { heading() })
                if (editable) {
                    val wholeDay = stringResource(R.string.att_whole_day)
                    TextActionButton(wholeDay, { vm.tapDay(day.id, sections, values) }, Modifier.rowAction(wholeDay, title))
                }
            }
            sections.forEachIndexed { i, section ->
                val key = AttendanceKey(day.id, section.id)
                val stored = LiveRules.valueOf(own, day.id, section.id)
                AttendanceSegment(
                    title, section.name, values[i], changed = key in draft, waiting = LiveRules.waitingFor(own, key) != null, editable = editable,
                ) { value -> vm.setCell(key, values[i].takeIf { key in draft } ?: stored, value) }
            }
        }
    }
    if (editable) {
        Text(stringResource(R.string.att_hint), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (plan.requests.isNotEmpty()) {
            NoticeBanner(NoticeKind.WARNING, stringResource(R.string.att_request_needed_title) + ". " + stringResource(R.string.att_request_needed_text))
            OutlinedPillButton(stringResource(R.string.att_request_send), onRequest, Modifier.fillMaxWidth(), loading = busy)
        }
        PrimaryButton(stringResource(R.string.save), vm::saveAttendance, Modifier.fillMaxWidth(), enabled = plan.direct.isNotEmpty(), loading = busy)
        if (draft.isNotEmpty()) TextActionButton(stringResource(R.string.att_discard), vm::discardDraft)
    }
    OwnRequests(own.requests)
}

private const val LARGE_FONT_SCALE = 1.3f

/**
 * Ein Abschnitt eines Tages: Name, darunter «Da» und «Frei» als Auswahl (Board B6-08). Der Wert steht als Wort (auch «Offen»), «geändert»
 * und «Anfrage wartet» ebenso, nie nur in Farbe. Wer den gewählten Wert nochmals tippt, nimmt ihn zurück.
 */
@OptIn(androidx.compose.foundation.layout.ExperimentalLayoutApi::class)
@Composable
private fun AttendanceSegment(day: String, section: String, value: Attendance, changed: Boolean, waiting: Boolean, editable: Boolean, onSet: (Attendance) -> Unit) {
    val state = listOfNotNull(
        if (value == Attendance.OPEN) stringResource(R.string.att_open) else null,
        if (changed) stringResource(R.string.att_changed) else null,
        if (waiting) stringResource(R.string.att_request_waiting) else null,
    ).joinToString(", ")
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
        Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
            Text(section, style = MaterialTheme.typography.bodyLarge)
            if (state.isNotBlank()) Text(state, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        androidx.compose.foundation.layout.FlowRow(
            Modifier.pickGroup("$day, $section"),
            horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2),
        ) {
            PickPill(stringResource(R.string.att_present), value == Attendance.PRESENT, { if (editable) onSet(Attendance.PRESENT) })
            PickPill(stringResource(R.string.att_absent), value == Attendance.ABSENT, { if (editable) onSet(Attendance.ABSENT) })
        }
    }
}

/** Die Frist des Teams (nur die Lagerleitung ändert sie). */
@Composable
private fun DeadlineRow(frame: LiveFrame, deadline: String?, onChange: () -> Unit) {
    val date = LiveRules.deadlineDate(deadline)
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
        Text(
            if (date != null) stringResource(R.string.att_deadline_value, formatDay(date.toString())) else stringResource(R.string.att_deadline_none),
            style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f),
        )
        if (frame.rights.decideAttendance) TextActionButton(stringResource(R.string.att_deadline_change), onChange)
    }
}

/** Die eigenen Anfragen mit ihrem Stand als Wort. */
@Composable
private fun OwnRequests(requests: List<AttendanceRequest>) {
    if (requests.isEmpty()) return
    LiveSection(stringResource(R.string.att_my_requests)) {
        requests.take(REQUEST_LIST_MAX).forEach { request ->
            val kind = when (request.status) {
                RequestStatus.OPEN -> ChipKind.WAITING
                RequestStatus.ACCEPTED -> ChipKind.YES
                RequestStatus.DECLINED -> ChipKind.NO
            }
            val status = stringResource(
                when (request.status) {
                    RequestStatus.OPEN -> R.string.att_status_open
                    RequestStatus.ACCEPTED -> R.string.att_status_accepted
                    RequestStatus.DECLINED -> R.string.att_status_declined
                },
            )
            val line = stringResource(R.string.att_request_line, request.value.word())
            CeviCard(description = "$line, $status") {
                Text(line, style = MaterialTheme.typography.bodyLarge)
                StatusChip(kind, status)
            }
        }
    }
}

private const val REQUEST_LIST_MAX = 10

/** Die offenen Anfragen des Teams (nur die Lagerleitung): annehmen oder ablehnen, einzeln oder alle. */
@Composable
private fun RequestsSection(frame: LiveFrame, requests: List<AttendanceRequest>, busy: Boolean) {
    val vm = frame.vm
    val names = remember(frame.people) { frame.people.associate { it.id to it.display } }
    LiveSection(stringResource(R.string.att_requests_title)) {
        if (requests.isEmpty()) {
            Text(stringResource(R.string.att_requests_empty), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            return@LiveSection
        }
        requests.forEach { request ->
            val who = names[request.personId] ?: stringResource(R.string.att_person_unknown)
            val line = stringResource(R.string.att_requests_line, who, request.value.word())
            CeviCard(description = line) {
                Text(line, style = MaterialTheme.typography.bodyLarge)
                request.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                    val accept = stringResource(R.string.att_accept)
                    val decline = stringResource(R.string.att_decline)
                    TextActionButton(accept, { vm.decide(true, listOf(request)) }, Modifier.rowAction(accept, line))
                    TextActionButton(decline, { vm.decide(false, listOf(request)) }, Modifier.rowAction(decline, line))
                }
            }
        }
        if (requests.size > 1) {
            val batch = requests.take(DECIDE_MAX)
            PrimaryButton(stringResource(R.string.att_accept_all, batch.size), { vm.decide(true, batch) }, Modifier.fillMaxWidth(), loading = busy)
            OutlinedPillButton(stringResource(R.string.att_decline_all, batch.size), { vm.decide(false, batch) }, Modifier.fillMaxWidth(), loading = busy)
        }
    }
}

private const val DECIDE_MAX = 50

/** Das Team mit Namen (F-40): je Person die Tage mit «Da», dazu «n frei» und offene Anfragen; nie Kinder. */
@Composable
private fun TeamSection(team: List<TeamAttendance>) {
    if (team.isEmpty()) return
    LiveSection(stringResource(R.string.att_team_title)) {
        io.github.sorry4nothing.cevios.ui.ListGroup {
            team.forEachIndexed { index, person ->
                if (index > 0) io.github.sorry4nothing.cevios.ui.ListDivider()
                val days = if (person.daysTotal > 0) stringResource(R.string.att_team_days, person.daysPresent, person.daysTotal) else null
                val open = if (person.openRequests > 0) pluralStringResource(R.plurals.att_team_requests, person.openRequests, person.openRequests) else null
                val free = if (person.daysFree > 0) stringResource(R.string.att_team_free, person.daysFree) else null
                AvatarRow(
                    person.name, null, joinDetail(person.name, days, free, open).orEmpty(), modifier = Modifier.padding(horizontal = Spacing.s3),
                    subtitle = joinDetail(days.takeIf { open == null || person.daysPresent > 0 }, open.takeIf { days == null || person.daysPresent == 0 }) ?: open ?: days,
                    trailing = { free?.let { StatusChip(ChipKind.INFO, it) } },
                )
            }
        }
    }
}
