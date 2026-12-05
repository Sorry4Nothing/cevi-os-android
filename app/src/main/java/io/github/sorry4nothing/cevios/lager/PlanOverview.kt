package io.github.sorry4nothing.cevios.lager

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.DotMark
import io.github.sorry4nothing.cevios.ui.EmptyState
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.ListRow
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.ReselectToTop
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.theme.Spacing

/**
 * Die Seiten der Einteilung in der Reihenfolge des Boards E0 (Teilnehmende, Zimmer und Zelte, Fahrten, Programmgruppen,
 * Schichtplan, Diensttausch, Abzählen), die diese Rolle sehen darf. Die Rechte kommen aus dem Lagerdetail (`rechte`), nie aus der Rolle.
 */
object PlanOverviewRules {
    fun areas(p: CampPermissions): List<PlanArea> = buildList {
        if (p.may("teilnehmer.lesen")) add(PlanArea.PARTICIPANTS)
        if (p.may("einteilung.lesen")) addAll(listOf(PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS, PlanArea.SHIFTS))
        if (p.may("diensttausch.anfragen", "diensttausch.entscheiden")) add(PlanArea.SWAPS)
        if (p.may("teilnehmer.lesen")) add(PlanArea.COUNT)
    }

    /** Ob der Reiter «Einteilung» im Dock steht: Solange das Lagerdetail fehlt (`known` ist `false`), steht er, danach nur mit mindestens einer Seite. */
    fun showTab(known: Boolean, p: CampPermissions): Boolean = !known || areas(p).isNotEmpty()

    @StringRes
    fun title(area: PlanArea): Int = when (area) {
        PlanArea.PARTICIPANTS -> R.string.participants_title
        PlanArea.ROOMS -> R.string.rooms_title
        PlanArea.TRIPS -> R.string.trips_title
        PlanArea.GROUPS -> R.string.groups_title
        PlanArea.SHIFTS -> R.string.shifts_title
        PlanArea.SWAPS -> R.string.swaps_title
        PlanArea.COUNT -> R.string.count_title
    }

    @DrawableRes
    fun icon(area: PlanArea): Int = when (area) {
        PlanArea.PARTICIPANTS -> R.drawable.ic_profile
        PlanArea.ROOMS -> R.drawable.ic_tent
        PlanArea.TRIPS -> R.drawable.ic_car
        PlanArea.GROUPS -> R.drawable.ic_group
        PlanArea.SHIFTS -> R.drawable.ic_list_check
        PlanArea.SWAPS -> R.drawable.ic_swap
        PlanArea.COUNT -> R.drawable.ic_check
    }

    /** «Zimmer Eiger», «Zelt Mönch»: das Wort der Art steht vor dem Namen, ausser der Name enthält es schon. */
    fun roomTitle(room: Room, roomWord: String, tentWord: String): String {
        val word = if (room.kind == RoomKind.TENT) tentWord else roomWord
        return if (room.name.contains(word, ignoreCase = true)) room.name else "$word ${room.name}"
    }

    /** «Gruppe Fuchs»: wie bei den Zimmern, das Wort steht nur einmal. */
    fun groupTitle(group: Group, word: String): String = if (group.name.contains(word, ignoreCase = true)) group.name else "$word ${group.name}"

    /** Zimmer und Zelte getrennt gezählt. */
    fun roomCounts(rooms: List<Room>): Pair<Int, Int> = rooms.count { it.kind == RoomKind.ROOM } to rooms.count { it.kind == RoomKind.TENT }

    /** Wie viele verschiedene Personen in mindestens einer Richtung ohne Fahrt sind (eine Person zählt einmal). */
    fun withoutTrip(map: Map<TripDirection, List<TripCandidate>>): Int = map.values.flatten().map { it.key }.toSet().size

    /** Wie viele Dienste an einem Tag nicht voll besetzt sind, über den ganzen Plan. */
    fun openDuties(plan: ShiftPlan, schedule: Schedule): Int = PlanRules.cells(plan, schedule).sumOf { PlanRules.gaps(it) }

    fun openSwaps(swaps: List<Swap>): Int = swaps.count { it.status == SwapStatus.OPEN }

    /** Die Gruppe, in der die Person Leitung oder Mitglied ist (das Team sieht die Gruppen). */
    fun groupOf(groups: List<Group>, personId: String): Group? = groups.firstOrNull { g -> g.people.any { it.personId == personId } }

    /** Die eigenen Schichten, nach Datum. */
    fun ownShifts(plan: ShiftPlan, personId: String): List<Shift> = PlanRules.shiftsOf(plan, personId).sortedBy { it.date }
}

/**
 * Der Reiter «Einteilung» (Board E0). Wer alles sieht (Lagerleitung, Leitung, Lesen), bekommt die Übersicht mit einer Zeile je Teil und
 * den offenen Punkten; das Team sieht «Dein Platz» (Zimmer, Fahrten, Gruppe), die eigenen Dienste und die Seiten, die es lesen darf.
 * Die Zahlen stammen aus dem Stand, den die Seiten laden; die Einteilung steht nie im Zwischenspeicher (Namen von Kindern), ohne
 * Netz steht «Geht ohne Netz nicht» (F-46).
 */
@Composable
fun PlanOverviewScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    permissions: CampPermissions,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onOpen: (PlanArea) -> Unit,
) {
    val areas = PlanOverviewRules.areas(permissions)
    val participants by vm.participants.collectAsState()
    val rooms by vm.rooms.collectAsState()
    val trips by vm.trips.collectAsState()
    val without by vm.withoutTrip.collectAsState()
    val groups by vm.groups.collectAsState()
    val plan by vm.plan.collectAsState()
    val schedule by vm.schedule.collectAsState()
    val swaps by vm.swaps.collectAsState()
    var swapShift by remember { mutableStateOf<Shift?>(null) }
    var pickShift by remember { mutableStateOf(false) }
    LaunchedEffect(camp?.id, areas) { if (camp != null) vm.loadOverview(areas.toSet()) }

    CampPage(
        title = stringResource(R.string.tab_plan), camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = vm.writer,
        banners = { PlanNoticeBanner(vm) },
    ) {
        val states = listOfNotNull(
            participants.takeIf { PlanArea.PARTICIPANTS in areas }, rooms.takeIf { PlanArea.ROOMS in areas }, trips.takeIf { PlanArea.TRIPS in areas },
            groups.takeIf { PlanArea.GROUPS in areas }, plan.takeIf { PlanArea.SHIFTS in areas },
        )
        val failure = states.filterIsInstance<ApiResult.Failure>().takeIf { it.isNotEmpty() && it.size == states.size }?.first()
        when {
            camp == null -> CardSkeleton(stringResource(R.string.camp_loading), count = 2)
            areas.isEmpty() -> EmptyState(R.drawable.ic_bed, stringResource(R.string.plan_empty_title), stringResource(R.string.plan_empty_text))
            failure != null -> PlanErrorState(failure.error) { vm.loadOverview(areas.toSet(), force = true) }
            else -> {
                val scroll = rememberScrollState()
                ReselectToTop(scroll)
                Column(
                    Modifier.verticalScroll(scroll).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
                    verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                ) {
                    if (rights.seeAll) {
                        Text(
                            stringResource(R.string.plan_intro), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = Spacing.s2),
                        )
                        ListGroup {
                            areas.forEachIndexed { index, area ->
                                if (index > 0) ListDivider()
                                OverviewRow(
                                    area, onOpen,
                                    participants = (participants as? ApiResult.Ok)?.value, rooms = (rooms as? ApiResult.Ok)?.value, trips = (trips as? ApiResult.Ok)?.value,
                                    without = without, groups = (groups as? ApiResult.Ok)?.value, plan = (plan as? ApiResult.Ok)?.value,
                                    schedule = (schedule as? ApiResult.Ok)?.value, swaps = (swaps as? ApiResult.Ok)?.value,
                                )
                            }
                        }
                    } else {
                        TeamPlace(
                            vm.selfId, areas, onOpen, participants = (participants as? ApiResult.Ok)?.value, rooms = (rooms as? ApiResult.Ok)?.value,
                            trips = (trips as? ApiResult.Ok)?.value, groups = (groups as? ApiResult.Ok)?.value, plan = (plan as? ApiResult.Ok)?.value,
                            canSwap = rights.requestSwap, onSwap = { own -> if (own.size == 1) swapShift = own.first() else pickShift = true },
                        )
                    }
                }
            }
        }
    }
    if (pickShift) {
        val planValue = (plan as? ApiResult.Ok)?.value
        val own = planValue?.let { PlanOverviewRules.ownShifts(it, vm.selfId) }.orEmpty()
        val duties = planValue?.duties.orEmpty().associateBy { it.id }
        ChoiceSheet(
            stringResource(R.string.plan_ov_pick_shift), own.map { Choice(it.id, stringResource(R.string.shifts_sheet_title, duties[it.dienstId]?.name.orEmpty(), formatMeetingShortDay(it.date))) }, initial = null,
            onApply = { key -> pickShift = false; swapShift = own.firstOrNull { it.id == key } },
            onDismiss = { pickShift = false },
        )
    }
    swapShift?.let { shift -> SwapRequestSheet(vm, shift, (plan as? ApiResult.Ok)?.value, onDismiss = { swapShift = null }) }
}

@Composable
private fun OverviewRow(
    area: PlanArea,
    onOpen: (PlanArea) -> Unit,
    participants: List<Participant>?,
    rooms: RoomList?,
    trips: List<Trip>?,
    without: Map<TripDirection, List<TripCandidate>>,
    groups: GroupList?,
    plan: ShiftPlan?,
    schedule: Schedule?,
    swaps: List<Swap>?,
) {
    var subtitle: String? = null
    var chip: String? = null
    var dot = false
    when (area) {
        PlanArea.PARTICIPANTS -> if (participants != null) {
            val out = participants.count { it.excluded }
            subtitle = listOfNotNull(
                pluralStringResource(R.plurals.plan_people_count, participants.size, participants.size),
                if (out > 0) stringResource(R.string.plan_ov_excluded, out) else null,
            ).joinToString(", ")
        }
        PlanArea.ROOMS -> if (rooms != null) {
            val (r, t) = PlanOverviewRules.roomCounts(rooms.rooms)
            subtitle = listOfNotNull(
                if (r > 0) pluralStringResource(R.plurals.plan_ov_rooms, r, r) else null,
                if (t > 0) pluralStringResource(R.plurals.plan_ov_tents, t, t) else null,
            ).joinToString(", ").ifBlank { null }
            val open = rooms.open?.let { it.participants + it.team } ?: 0
            if (open > 0) chip = stringResource(R.string.plan_ov_open, open)
        }
        PlanArea.TRIPS -> if (trips != null) {
            subtitle = stringResource(R.string.plan_ov_trips, PlanRules.tripsOf(trips, TripDirection.THERE).size, PlanRules.tripsOf(trips, TripDirection.BACK).size)
            val missing = PlanOverviewRules.withoutTrip(without)
            if (missing > 0) chip = pluralStringResource(R.plurals.trips_without_short, missing, missing)
        }
        PlanArea.GROUPS -> if (groups != null) subtitle = pluralStringResource(R.plurals.plan_ov_groups, groups.groups.size, groups.groups.size)
        PlanArea.SHIFTS -> if (plan != null && schedule != null) {
            subtitle = stringResource(
                R.string.plan_ov_shifts,
                pluralStringResource(R.plurals.plan_ov_days, schedule.days.size, schedule.days.size),
                pluralStringResource(R.plurals.plan_ov_duties, plan.duties.size, plan.duties.size),
            )
            val open = PlanOverviewRules.openDuties(plan, schedule)
            if (open > 0) chip = pluralStringResource(R.plurals.plan_ov_duties_open, open, open)
        }
        PlanArea.SWAPS -> if (swaps != null) {
            val open = PlanOverviewRules.openSwaps(swaps)
            if (open > 0) {
                subtitle = pluralStringResource(R.plurals.plan_ov_swaps_open, open, open)
                dot = true
            }
        }
        PlanArea.COUNT -> subtitle = stringResource(R.string.plan_ov_count)
    }
    ListRow(
        PlanOverviewRules.icon(area), stringResource(PlanOverviewRules.title(area)), subtitle = subtitle, onClick = { onOpen(area) }, chevron = true,
        trailing = if (chip != null || dot) ({
            chip?.let { StatusChip(ChipKind.REVIEW, it) }
            if (dot) DotMark()
        }) else null,
    )
}

/** Das Team: «Dein Platz», «Meine Dienste» und die Seiten, die es lesen darf (Board E0, Team). */
@Composable
private fun TeamPlace(
    selfId: String,
    areas: List<PlanArea>,
    onOpen: (PlanArea) -> Unit,
    participants: List<Participant>?,
    rooms: RoomList?,
    trips: List<Trip>?,
    groups: GroupList?,
    plan: ShiftPlan?,
    canSwap: Boolean,
    onSwap: (List<Shift>) -> Unit,
) {
    val roomWord = stringResource(R.string.rooms_kind_room)
    val tentWord = stringResource(R.string.rooms_kind_tent)
    val place = buildList<@Composable () -> Unit> {
        // Das Team bekommt vom Server nur das eigene Zimmer, die eigene Fahrt und die Gruppen.
        rooms?.rooms?.firstOrNull()?.let { room ->
            val others = (room.members.size - 1).coerceAtLeast(0)
            add {
                ListRow(
                    PlanOverviewRules.icon(PlanArea.ROOMS), PlanOverviewRules.roomTitle(room, roomWord, tentWord),
                    subtitle = if (others > 0) pluralStringResource(R.plurals.plan_ov_with_others, others, others) else null, onClick = { onOpen(PlanArea.ROOMS) }, chevron = true,
                )
            }
        }
        trips?.sortedBy { it.direction.ordinal }?.forEach { trip ->
            val title = stringResource(if (trip.isCar) R.string.trips_car else R.string.trips_pt, trip.name?.takeIf { it.isNotBlank() } ?: trip.driver?.name.orEmpty()).trim()
            val whenText = listOfNotNull(trip.date?.let(::formatMeetingShortDay), trip.time?.takeIf { it.isNotBlank() }).joinToString(", ")
            val from = trip.from?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.trips_from, it) }
            add {
                ListRow(
                    PlanOverviewRules.icon(PlanArea.TRIPS),
                    stringResource(R.string.plan_ov_trip_title, stringResource(if (trip.direction == TripDirection.THERE) R.string.trips_there else R.string.trips_back), title),
                    subtitle = listOfNotNull(whenText.ifBlank { null }, from).joinToString(" ").ifBlank { null }, onClick = { onOpen(PlanArea.TRIPS) }, chevron = true,
                )
            }
        }
        groups?.groups?.let { PlanOverviewRules.groupOf(it, selfId) }?.let { group ->
            val leaders = group.people.filter { it.role == "leitung" }.joinToString(", ") { it.name }
            add {
                ListRow(
                    PlanOverviewRules.icon(PlanArea.GROUPS), PlanOverviewRules.groupTitle(group, stringResource(R.string.plan_ov_group_word)),
                    subtitle = leaders.takeIf { it.isNotBlank() }?.let { stringResource(R.string.groups_leadership, it) }, onClick = { onOpen(PlanArea.GROUPS) }, chevron = true,
                )
            }
        }
    }
    if (place.isNotEmpty()) {
        SectionTitle(stringResource(R.string.plan_ov_your_place))
        ListGroup { place.forEachIndexed { index, row -> if (index > 0) ListDivider(); row() } }
    }
    val own = plan?.let { PlanOverviewRules.ownShifts(it, selfId) }.orEmpty()
    if (own.isNotEmpty()) {
        val duties = plan?.duties.orEmpty().associateBy { it.id }
        SectionTitle(stringResource(R.string.plan_ov_my_shifts))
        ListGroup {
            own.forEachIndexed { index, shift ->
                if (index > 0) ListDivider()
                val duty = duties[shift.dienstId]
                ListRow(
                    PlanOverviewRules.icon(PlanArea.SHIFTS), duty?.name.orEmpty(), subtitle = formatMeetingShortDay(shift.date), onClick = { onOpen(PlanArea.SHIFTS) }, chevron = true,
                )
            }
        }
        if (canSwap) OutlinedPillButton(stringResource(R.string.shifts_request_swap), { onSwap(own) }, Modifier.fillMaxWidth(), icon = R.drawable.ic_swap)
    }
    val all = areas.filter { it == PlanArea.PARTICIPANTS || it == PlanArea.SHIFTS || it == PlanArea.SWAPS || it == PlanArea.COUNT }
    if (all.isNotEmpty()) {
        SectionTitle(stringResource(R.string.plan_ov_all))
        ListGroup {
            all.forEachIndexed { index, area ->
                if (index > 0) ListDivider()
                ListRow(
                    PlanOverviewRules.icon(area), stringResource(PlanOverviewRules.title(area)),
                    subtitle = when (area) {
                        PlanArea.PARTICIPANTS -> participants?.let { pluralStringResource(R.plurals.plan_people_count, it.size, it.size) }
                        PlanArea.COUNT -> stringResource(R.string.plan_ov_count)
                        else -> null
                    },
                    onClick = { onOpen(area) }, chevron = true,
                )
            }
        }
    }
}
