package io.github.sorry4nothing.cevios.lager

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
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
import io.github.sorry4nothing.cevios.ui.ReselectToTop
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

}

/**
 * Der Reiter «Einteilung» (Board E0): eine Zeile je Teil, den die Person lesen darf, mit den offenen Punkten.
 * Die Zahlen stammen aus dem Stand, den die Seiten laden; die Einteilung steht nie im Zwischenspeicher (Namen von Kindern), ohne
 * Netz steht «Geht ohne Netz nicht» (F-46).
 */
@Composable
fun PlanOverviewScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    permissions: CampPermissions,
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
                }
            }
        }
    }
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
