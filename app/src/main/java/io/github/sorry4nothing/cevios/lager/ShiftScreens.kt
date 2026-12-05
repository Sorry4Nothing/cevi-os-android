package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionRowsSheet
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.ScheduleSlot
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SheetAction
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.ToggleRow
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Der Schichtplan (Board B6-05): einspaltig, je Tag eine Überschrift und je Dienst eine Karte mit Zeit, Namen und «2 von 2» (kein
 * Raster, keine Tablet-Fassung). Offene Dienste stehen mit Wort («1 von 3, 2 offen»), der eigene Dienst mit «Dein Dienst». Jede
 * Karte ist für den Screenreader ein ganzer Satz. Die Lagerleitung teilt per Tipp auf einen Dienst ein («Person wählen», kein Ziehen)
 * und lässt leere Dienste als Vorschlag füllen; wer eine eigene Schicht hat, fragt einen Tausch an.
 */
@Composable
fun ShiftPlanScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onOpenSwaps: () -> Unit,
    onBack: () -> Unit,
) {
    val planState by vm.plan.collectAsState()
    val scheduleState by vm.schedule.collectAsState()
    val suggestion by vm.suggestion.collectAsState()
    val busy by vm.busy.collectAsState()
    var staffing by remember { mutableStateOf<ShiftCell?>(null) }
    var swapping by remember { mutableStateOf<Shift?>(null) }
    var dutyEditor by remember { mutableStateOf<Duty?>(null) }
    var dutyCreating by remember { mutableStateOf(false) }
    var dutyPick by remember { mutableStateOf(false) }
    var menu by remember { mutableStateOf(false) }
    var deleting by remember { mutableStateOf<Duty?>(null) }
    var withParticipants by remember { mutableStateOf(false) }
    var onlyPresent by remember { mutableStateOf(true) }
    LaunchedEffect(camp?.id) { vm.loadPlan() }

    CampPage(
        title = stringResource(R.string.shifts_title),
        subtitle = camp?.title,
        camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = vm.writer,
        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_plan), onBack),
        action = if (rights.edit) HeaderButton(R.drawable.ic_more_horizontal, stringResource(R.string.shifts_more)) { menu = true } else null,
        banners = { PlanNoticeBanner(vm) },
    ) {
        val plan = (planState as? ApiResult.Ok)?.value
        val schedule = (scheduleState as? ApiResult.Ok)?.value
        val failure = (planState as? ApiResult.Failure) ?: (scheduleState as? ApiResult.Failure)
        when {
            failure != null -> PlanErrorState(failure.error) { vm.loadPlan() }
            plan == null || schedule == null -> CardSkeleton(stringResource(R.string.shifts_loading))
            plan.duties.isEmpty() -> StatePage(R.drawable.ic_list_check, stringResource(R.string.shifts_empty_title), stringResource(if (rights.edit) R.string.shifts_empty_text else R.string.shifts_empty_team)) {
                if (rights.edit) PrimaryButton(stringResource(R.string.shifts_add_duty), { dutyCreating = true }, icon = R.drawable.ic_plus)
            }
            schedule.days.isEmpty() -> StatePage(R.drawable.ic_calendar, stringResource(R.string.shifts_no_days_title), stringResource(R.string.shifts_no_days_text))
            else -> {
                val rows = PlanRules.cells(plan, schedule)
                val canTap: (ShiftCell) -> Boolean = { cell -> rights.edit || (rights.requestSwap && cell.shifts.any { it.personId == vm.selfId }) }
                val list = rememberLazyListState()
                ReselectToTop(list)
                LazyColumn(
                    Modifier.fillMaxWidth(), list,
                    contentPadding = PaddingValues(start = Spacing.s3, end = Spacing.s3, top = Spacing.s2, bottom = Spacing.s4),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s2),
                ) {
                    rows.forEach { row ->
                        val day = row.first().day
                        item(key = "d-" + day.id) {
                            val gaps = PlanRules.gaps(row)
                            Column(Modifier.padding(top = Spacing.s2)) {
                                Text(formatMeetingShortDay(day.date), style = MaterialTheme.typography.titleLarge, modifier = Modifier.semantics { heading() })
                                if (gaps > 0) Text(pluralStringResource(R.plurals.shifts_gaps, gaps, gaps), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        items(row, key = { it.day.id + it.duty.id }) { cell ->
                            ScheduleSlot(cell.section?.time.orEmpty()) { ShiftCard(cell, vm.selfId, canTap(cell)) { staffing = cell } }
                        }
                    }
                    if (plan.stats.isNotEmpty()) {
                        item { SectionTitle(stringResource(R.string.shifts_distribution), Modifier.padding(top = Spacing.s3)) }
                        items(plan.stats.sortedByDescending { it.count }, key = { (it.personId ?: it.teilnehmerId).orEmpty() }) { stat ->
                            val text = pluralStringResource(R.plurals.shifts_stat, stat.count, stat.name, stat.count) +
                                if (stat.nights > 0) ", " + pluralStringResource(R.plurals.shifts_stat_nights, stat.nights, stat.nights) else ""
                            Text(text, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.heightIn(min = Sizes.touchTarget).padding(top = Spacing.s2))
                        }
                    }
                }
            }
        }
    }

    if (menu) {
        val plan = (planState as? ApiResult.Ok)?.value
        val list = buildList {
            add(SheetAction(stringResource(R.string.shifts_add_duty), { dutyCreating = true }, R.drawable.ic_plus))
            if (plan?.duties?.isNotEmpty() == true) {
                add(SheetAction(stringResource(R.string.shifts_edit_duty), { dutyPick = true }, R.drawable.ic_edit))
                add(SheetAction(stringResource(R.string.shifts_fill_title), { vm.previewSuggestion(withParticipants, onlyPresent) }, R.drawable.ic_list_check))
            }
            add(SheetAction(stringResource(R.string.swaps_title), onOpenSwaps, R.drawable.ic_swap))
        }
        ActionRowsSheet(stringResource(R.string.shifts_title), list) { menu = false }
    }
    if (dutyPick) {
        val plan = (planState as? ApiResult.Ok)?.value
        ChoiceSheet(
            stringResource(R.string.shifts_edit_duty), plan?.duties.orEmpty().map { Choice(it.id, it.name) }, initial = null,
            onApply = { key -> dutyPick = false; dutyEditor = plan?.duties?.firstOrNull { it.id == key } },
            onDismiss = { dutyPick = false },
        )
    }
    if (dutyCreating || dutyEditor != null) {
        val sections = (scheduleState as? ApiResult.Ok)?.value?.sections.orEmpty().sortedBy { it.order }
        DutyEditorSheet(
            dutyEditor, sections,
            onCreate = { name, sectionId, minimum, night -> dutyCreating = false; vm.createDuty(name, sectionId, minimum, night) },
            onChange = { duty, fields -> dutyEditor = null; vm.changeDuty(duty, fields, duty.name) },
            onDelete = dutyEditor?.let { duty -> { deleting = duty; dutyEditor = null } },
            onDismiss = { dutyCreating = false; dutyEditor = null },
        )
    }
    deleting?.let { duty ->
        ConfirmDialog(
            stringResource(R.string.shifts_delete_title, duty.name), stringResource(R.string.shifts_delete_text), stringResource(R.string.task_delete),
            onConfirm = { deleting = null; vm.deleteDuty(duty) }, onDismiss = { deleting = null }, destructive = true,
        )
    }
    staffing?.let { cell ->
        val plan = (planState as? ApiResult.Ok)?.value
        StaffSheet(vm, cell, plan, rights, onSwap = { shift -> staffing = null; swapping = shift }, onDismiss = { staffing = null })
    }
    swapping?.let { shift ->
        val plan = (planState as? ApiResult.Ok)?.value
        SwapRequestSheet(vm, shift, plan, onDismiss = { swapping = null })
    }
    suggestion?.let { result ->
        val plan = (planState as? ApiResult.Ok)?.value
        SuggestionSheet(
            result, plan, busy, withParticipants, onlyPresent,
            onOptions = { w, o -> withParticipants = w; onlyPresent = o; vm.previewSuggestion(w, o) },
            onApply = { vm.applySuggestion(result.seed, withParticipants, onlyPresent) },
            onDismiss = vm::clearSuggestion,
        )
    }
}

/** Der Satz zu einer Zelle für den Screenreader: Dienst, Tag mit Abschnitt, wer eingeteilt ist und wie viele Plätze frei sind. */
@Composable
private fun cellSpoken(cell: ShiftCell, selfId: String): String {
    val day = parseDay(cell.day.date)?.let { weekdayName(it) } ?: cell.day.date
    val dayText = listOfNotNull(day, cell.section?.name).joinToString(" ")
    val you = stringResource(R.string.shifts_you)
    val people = if (cell.shifts.isEmpty()) {
        stringResource(R.string.shifts_nobody)
    } else {
        cell.shifts.joinToString(", ") { if (it.personId == selfId) "${it.name} ($you)" else it.name }
    }
    val vacancy = if (cell.isFull) stringResource(R.string.shifts_full) else pluralStringResource(R.plurals.shifts_free, cell.missing, cell.missing)
    return stringResource(R.string.shifts_cell_spoken, cell.duty.name, dayText, people, vacancy)
}

/** Die Zahl «2 von 2» oder «1 von 3, 2 offen»: mit Wort, nie nur Farbe. */
@Composable
private fun fillText(cell: ShiftCell): String =
    if (cell.isFull) stringResource(R.string.shifts_count, cell.shifts.size, cell.duty.minimum)
    else stringResource(R.string.shifts_count_open, cell.shifts.size, cell.duty.minimum, cell.missing)

/** Eine Karte je Dienst: «Küche, Frühstück», Namen mit «(du)», Zahl und bei eigenem Dienst «Dein Dienst». */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShiftCard(cell: ShiftCell, selfId: String, tappable: Boolean, onClick: () -> Unit) {
    val mine = cell.shifts.any { it.personId == selfId }
    val you = stringResource(R.string.shifts_you)
    val title = listOfNotNull(cell.duty.name, cell.section?.name).joinToString(", ")
    val names = if (cell.shifts.isEmpty()) stringResource(R.string.shifts_empty_cell) else cell.shifts.joinToString(", ") { if (it.personId == selfId) "${it.name} ($you)" else it.name }
    CeviCard(
        description = cellSpoken(cell, selfId) + if (mine) ", " + stringResource(R.string.shifts_your_duty) else "",
        onClick = if (tappable) onClick else null, onClickLabel = stringResource(R.string.shifts_open),
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium)
        Text(names, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            StatusChip(if (cell.isFull) ChipKind.YES else ChipKind.REVIEW, fillText(cell))
            if (mine) StatusChip(ChipKind.INFO, stringResource(R.string.shifts_your_duty))
        }
    }
}

/**
 * Eintragen in einem Dienst an einem Tag (Board B6-05.1): Suche, eine Zeile je Person mit «eingeteilt», «frei» oder «hat schon
 * Küche»; für die eigene Schicht «Tausch anfragen».
 */
@Composable
private fun StaffSheet(vm: PlanningViewModel, cell: ShiftCell, plan: ShiftPlan?, rights: PlanRights, onSwap: (Shift) -> Unit, onDismiss: () -> Unit) {
    val people by vm.people.collectAsState()
    val participantsState by vm.participants.collectAsState()
    val busy by vm.busy.collectAsState()
    var withParticipants by remember { mutableStateOf(cell.shifts.any { it.teilnehmerId != null }) }
    LaunchedEffect(withParticipants) { if (withParticipants) vm.loadParticipants(silent = true) }
    val mine = cell.shifts.firstOrNull { it.personId == vm.selfId }
    val time = cell.section?.time?.takeIf { it.isNotBlank() }
    val title = listOfNotNull(cell.duty.name, formatMeetingShortDay(cell.day.date), time).joinToString(", ")
    val initial = cell.shifts.map { it.personId?.let { id -> "p:$id" } ?: "t:${it.teilnehmerId}" }.toSet()
    val dutyNames = plan?.duties.orEmpty().associate { it.id to it.name }
    val assigned = stringResource(R.string.shifts_assigned)
    val free = stringResource(R.string.shifts_free_word)
    val hasOther = stringResource(R.string.shifts_has_other)
    val words = stringResource(R.string.shifts_participant)
    fun status(key: String, personId: String?): String {
        if (key in initial) return assigned
        val other = personId?.let { id -> plan?.shifts.orEmpty().firstOrNull { it.personId == id && it.lagertagId == cell.day.id && it.tagesabschnittId == cell.duty.tagesabschnittId && it.dienstId != cell.duty.id } }
        return other?.let { dutyNames[it.dienstId] }?.let { hasOther.format(it) } ?: free
    }
    val items = buildList {
        people.forEach { add(PickItem("p:${it.id}", it.display, status("p:${it.id}", it.id))) }
        cell.shifts.filter { it.teilnehmerId != null }.forEach { add(PickItem("t:${it.teilnehmerId}", it.name, words)) }
        if (withParticipants) {
            PlanRules.sortedParticipants((participantsState as? ApiResult.Ok)?.value.orEmpty().filter { !it.excluded }).forEach { p ->
                if (none { it.key == "t:${p.id}" }) add(PickItem("t:${p.id}", p.fullName, joinDetail(words, p.stage)))
            }
        }
    }.sortedBy { it.label.lowercase() }
    if (!rights.edit) {
        // Nur der eigene Dienst: «Tausch anfragen», keine Besetzung.
        CeviSheet(onDismiss, title) {
            Text(stringResource(R.string.shifts_minimum, cell.duty.minimum), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (mine != null && rights.requestSwap) PrimaryButton(stringResource(R.string.shifts_request_swap), { onSwap(mine) }, Modifier.fillMaxWidth())
            TextActionButton(stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth())
        }
        return
    }
    PickPeopleSheet(
        title, stringResource(R.string.shifts_search), items,
        confirmLabel = { stringResource(R.string.task_apply) },
        onConfirm = { picked ->
            vm.staffDuty(cell.day.id, cell.duty.id, picked.filter { it.startsWith("p:") }.map { it.drop(2) }, picked.filter { it.startsWith("t:") }.map { it.drop(2) }, onDismiss)
        },
        onDismiss = onDismiss, emptyText = stringResource(R.string.groups_nobody_known), busy = busy,
        initial = initial, canConfirm = { it != initial },
        header = {
            Text(stringResource(R.string.shifts_minimum, cell.duty.minimum), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (mine != null && rights.requestSwap) OutlinedPillButton(stringResource(R.string.shifts_request_swap), { onSwap(mine) }, Modifier.fillMaxWidth())
            ToggleRow(stringResource(R.string.shifts_fill_participants), withParticipants, { withParticipants = it })
        },
    )
}

/**
 * Einen Tausch anfragen (Board B6-05.2): «Tauschen» oder «Abgeben», dazu freiwillig, mit wem. Ob die Wunschperson zustimmt, klärt
 * die Lagerleitung; Cevi OS fragt sie nicht. Wählt die Person auch einen Dienst der anderen Person, geht er als Tauschschicht mit.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SwapRequestSheet(vm: PlanningViewModel, shift: Shift, plan: ShiftPlan?, onDismiss: () -> Unit) {
    val people by vm.people.collectAsState()
    val busy by vm.busy.collectAsState()
    var swap by remember { mutableStateOf(true) }
    var person by remember { mutableStateOf<String?>(null) }
    var other by remember { mutableStateOf<String?>(null) }
    var note by remember { mutableStateOf("") }
    val others = people.filter { it.id != vm.selfId }
    val duties = plan?.duties.orEmpty().associateBy { it.id }
    val theirs = plan?.shifts.orEmpty().filter { it.personId != null && it.personId == person && it.id != shift.id }.sortedBy { it.date }
    val title = stringResource(R.string.swaps_request_title_short, duties[shift.dienstId]?.name.orEmpty(), formatMeetingShortDay(shift.date))
    CeviSheet(
        onDismiss, title,
        footer = {
            PrimaryButton(
                stringResource(R.string.swaps_send),
                { vm.requestSwap(shift.id, if (swap) other else null, if (swap) person else null, note, onDismiss) },
                Modifier.fillMaxWidth(), loading = busy, loadingText = stringResource(R.string.plan_saving),
            )
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        Text(stringResource(R.string.swaps_request_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(stringResource(R.string.swaps_how), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        FlowRow(Modifier.pickGroup(stringResource(R.string.group_swap_form)), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            PickPill(stringResource(R.string.swaps_form_swap), swap, { swap = true })
            PickPill(stringResource(R.string.swaps_form_give), !swap, { swap = false; person = null; other = null })
        }
        if (swap) {
            Text(stringResource(R.string.swaps_with_whom), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.pickGroup(stringResource(R.string.group_swap_person)), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                others.forEach { p -> PickPill(p.display, person == p.id, { person = if (person == p.id) null else p.id; other = null }) }
            }
            if (others.isEmpty()) Text(stringResource(R.string.groups_nobody_known), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            if (theirs.isNotEmpty()) {
                Text(stringResource(R.string.swaps_which_shift), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Column(Modifier.pickGroup(stringResource(R.string.group_swap_shift))) {
                    theirs.forEach { s ->
                        PickPill(stringResource(R.string.shifts_sheet_title, duties[s.dienstId]?.name.orEmpty(), formatMeetingShortDay(s.date)), other == s.id, { other = if (other == s.id) null else s.id }, Modifier.padding(bottom = Spacing.s2))
                    }
                }
            }
        }
        LabeledTextField(stringResource(R.string.swaps_note), note, { note = it }, 500, Modifier.fillMaxWidth(), minLines = 2)
    }
}

/** Die leeren Dienste als Vorschlag (Board B6-05.3): je Dienst und Tag die vorgeschlagenen Personen; «Vorschlag übernehmen» schreibt genau das. */
@Composable
private fun SuggestionSheet(
    result: ShiftSuggestion,
    plan: ShiftPlan?,
    busy: Boolean,
    withParticipants: Boolean,
    onlyPresent: Boolean,
    onOptions: (Boolean, Boolean) -> Unit,
    onApply: () -> Unit,
    onDismiss: () -> Unit,
) {
    val duties = plan?.duties.orEmpty().associateBy { it.id }
    val groups = result.shifts.groupBy { it.dienstId to it.lagertagId }.entries.sortedWith(compareBy({ it.value.first().date }, { duties[it.key.first]?.name.orEmpty() }))
    CeviSheet(
        onDismiss, pluralStringResource(R.plurals.shifts_suggestion_title, groups.size, groups.size),
        footer = {
            PrimaryButton(stringResource(R.string.shifts_apply), onApply, Modifier.fillMaxWidth(), enabled = result.shifts.isNotEmpty(), loading = busy, loadingText = stringResource(R.string.plan_saving))
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        val missing = result.unfilled.sumOf { it.missing }
        if (missing > 0) NoticeBanner(NoticeKind.WARNING, pluralStringResource(R.plurals.shifts_suggestion_unfilled, missing, missing))
        if (result.truncated) NoticeBanner(NoticeKind.INFO, stringResource(R.string.shifts_suggestion_truncated))
        if (groups.isNotEmpty()) {
            ListGroup {
                groups.forEachIndexed { index, (key, list) ->
                    if (index > 0) ListDivider()
                    ListRow(null, listOfNotNull(duties[key.first]?.name, formatMeetingShortDay(list.first().date)).joinToString(", "), subtitle = list.joinToString(", ") { it.name })
                }
            }
        }
        Text(stringResource(R.string.shifts_suggestion_spread), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        ToggleRow(stringResource(R.string.shifts_fill_participants), withParticipants, { onOptions(it, onlyPresent) })
        ToggleRow(stringResource(R.string.shifts_fill_open), !onlyPresent, { onOptions(withParticipants, !it) })
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DutyEditorSheet(
    initial: Duty?,
    sections: List<DaySection>,
    onCreate: (String, String, Int, Boolean) -> Unit,
    onChange: (Duty, Map<String, JsonElement>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var sectionId by remember { mutableStateOf(initial?.tagesabschnittId ?: sections.firstOrNull()?.id) }
    var minimum by remember { mutableStateOf((initial?.minimum ?: 1).toString()) }
    var night by remember { mutableStateOf(initial?.night ?: false) }
    var showErrors by remember { mutableStateOf(false) }
    val min = minimum.toIntOrNull()
    val minOk = min != null && min in 1..20
    CeviSheet(
        onDismiss, stringResource(if (initial == null) R.string.shifts_add_duty else R.string.shifts_edit_duty),
        footer = {
            PrimaryButton(
                stringResource(R.string.save),
                {
                    if (name.isBlank() || !minOk || (initial == null && sectionId == null)) {
                        showErrors = true
                    } else if (initial == null) {
                        onCreate(name, sectionId!!, min!!, night)
                    } else {
                        val fields = buildMap<String, JsonElement> {
                            if (name.trim() != initial.name) put("name", JsonPrimitive(name.trim()))
                            if (min != initial.minimum) put("mindestbesetzung", JsonPrimitive(min))
                            if (night != initial.night) put("nacht", JsonPrimitive(night))
                        }
                        if (fields.isEmpty()) onDismiss() else onChange(initial, fields)
                    }
                },
                Modifier.fillMaxWidth(),
            )
            onDelete?.let { TextActionButton(stringResource(R.string.shifts_delete_duty), it, Modifier.fillMaxWidth()) }
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        LabeledTextField(
            stringResource(R.string.shifts_field_name), name, { name = it }, 100, Modifier.fillMaxWidth(),
            hint = if (showErrors && name.isBlank()) stringResource(R.string.error_field_required) else null,
        )
        if (initial == null) {
            Text(stringResource(R.string.shifts_field_section), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.pickGroup(stringResource(R.string.shifts_field_section)), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                sections.forEach { s -> PickPill(s.name, sectionId == s.id, { sectionId = s.id }) }
            }
            if (sections.isEmpty()) Text(stringResource(R.string.shifts_no_sections), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.error)
        }
        LabeledTextField(
            stringResource(R.string.shifts_field_minimum), minimum, { minimum = it.filter(Char::isDigit) }, 2, Modifier.fillMaxWidth(),
            keyboardType = KeyboardType.Number,
            hint = if (showErrors && !minOk) stringResource(R.string.error_minimum) else stringResource(R.string.shifts_field_minimum_hint),
        )
        ToggleRow(stringResource(R.string.shifts_field_night), night, { night = it })
    }
}
