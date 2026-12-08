package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.ActionRowsSheet
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviCard
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SheetAction
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.rowAction
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

private data class SeatedPassenger(val trip: Trip, val passenger: TripPerson)

/** Wohin die Person Leute ohne Fahrt setzt: eine Richtung und, wenn die Person eine Fahrt gewählt hat, diese Fahrt. */
private data class TripAssign(val direction: TripDirection, val tripId: String?)

/**
 * Fahrten (Board B6-03): je Richtung ein Abschnitt, Karten mit Abfahrt, Ziel und «Route öffnen» (F-42). Wer einteilen darf, weist
 * Personen ohne Fahrt zu, nimmt sie heraus (mit «Rückgängig») oder verschiebt sie («Verschieben nach …», nie Ziehen). Das Team sieht
 * nur die eigene Fahrt. Mehr Mitfahrende als Plätze ist eine Warnung, keine Sperre.
 */
@Composable
fun TripsScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onBack: () -> Unit,
) {
    val state by vm.trips.collectAsState()
    val without by vm.withoutTrip.collectAsState()
    val people by vm.people.collectAsState()
    var editor by remember { mutableStateOf<Trip?>(null) }
    var creating by remember { mutableStateOf(false) }
    var assigning by remember { mutableStateOf<TripAssign?>(null) }
    var passengerActions by remember { mutableStateOf<SeatedPassenger?>(null) }
    var moving by remember { mutableStateOf<SeatedPassenger?>(null) }
    var deleting by remember { mutableStateOf<Trip?>(null) }
    LaunchedEffect(camp?.id) { vm.loadTrips() }
    val car = stringResource(R.string.trips_car)
    val pt = stringResource(R.string.trips_pt)
    fun title(trip: Trip) = (if (trip.isCar) car else pt).format(trip.name?.takeIf { it.isNotBlank() } ?: trip.driver?.name.orEmpty()).trim()

    CampPage(
        title = stringResource(R.string.trips_title),
        camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = vm.writer,
        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_plan), onBack),
        banners = { PlanNoticeBanner(vm) },
    ) {
        when (val result = state) {
            null -> CardSkeleton(stringResource(R.string.trips_loading))
            is ApiResult.Failure -> PlanErrorState(result.error) { vm.loadTrips() }
            is ApiResult.Ok -> {
                val trips = result.value
                if (trips.isEmpty()) {
                    StatePage(R.drawable.ic_location, stringResource(R.string.trips_empty_title), stringResource(if (rights.edit) R.string.trips_empty_text else R.string.trips_empty_team)) {
                        if (rights.edit) PrimaryButton(stringResource(R.string.trips_add), { creating = true }, icon = R.drawable.ic_plus)
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            TripDirection.entries.forEach { direction ->
                                val list = PlanRules.tripsOf(trips, direction)
                                val missing = without[direction].orEmpty()
                                if (list.isEmpty() && missing.isEmpty()) return@forEach
                                SectionTitle(stringResource(if (direction == TripDirection.THERE) R.string.trips_there else R.string.trips_back), Modifier.padding(top = Spacing.s2))
                                if (missing.isNotEmpty() && rights.seeAll) {
                                    Column {
                                        NoticeBanner(NoticeKind.WARNING, pluralStringResource(R.plurals.trips_without, missing.size, missing.size))
                                        TextActionButton(stringResource(if (rights.edit) R.string.trips_assign else R.string.trips_show_without), { assigning = TripAssign(direction, null) })
                                    }
                                }
                                list.forEach { trip ->
                                    TripCard(
                                        trip, title(trip), rights,
                                        onAssign = { assigning = TripAssign(direction, trip.id) },
                                        onEdit = { editor = trip },
                                        onPassenger = { passengerActions = SeatedPassenger(trip, it) },
                                    )
                                }
                            }
                        }
                        if (rights.edit) ActionBar(stringResource(R.string.trips_add), { creating = true }, quiet = true)
                    }
                }
            }
        }
    }

    assigning?.let { target ->
        val trips = (state as? ApiResult.Ok)?.value.orEmpty()
        AssignToTripSheet(vm, target, trips, without[target.direction].orEmpty(), rights.edit, onDismiss = { assigning = null })
    }
    passengerActions?.let { seated ->
        val others = (state as? ApiResult.Ok)?.value.orEmpty().filter { it.direction == seated.trip.direction && it.id != seated.trip.id }
        val place = title(seated.trip)
        val list = buildList {
            if (others.isNotEmpty()) add(SheetAction(stringResource(R.string.rooms_move), { moving = seated }, R.drawable.ic_arrow_right))
            add(SheetAction(stringResource(R.string.trips_take_out), { vm.removePassenger(seated.trip, seated.passenger, place) }, R.drawable.ic_cross))
        }
        ActionRowsSheet(stringResource(R.string.rooms_member_title, seated.passenger.name, place), list) { passengerActions = null }
    }
    moving?.let { seated ->
        val targets = (state as? ApiResult.Ok)?.value.orEmpty().filter { it.direction == seated.trip.direction }.map { t ->
            val here = t.id == seated.trip.id
            val fill = if (t.isCar) t.seats?.let { stringResource(R.string.rooms_fill_short, t.occupied, it) } else null
            MoveTarget(t.id, title(t), if (here) joinDetail(stringResource(R.string.participants_here_now), fill) else fill, here)
        }
        MoveSheet(
            stringResource(R.string.rooms_move_title, seated.passenger.name), stringResource(R.string.trips_search), targets,
            onApply = { key ->
                moving = null
                val target = (state as? ApiResult.Ok)?.value.orEmpty().firstOrNull { it.id == key }
                if (target != null) vm.movePassenger(seated.trip, seated.passenger, target)
            },
            onDismiss = { moving = null },
        )
    }
    if (creating || editor != null) {
        TripEditorSheet(
            editor, people,
            onCreate = { body -> creating = false; vm.createTrip(body) },
            onChange = { trip, fields -> editor = null; vm.changeTrip(trip, fields, trip.name ?: trip.driver?.name.orEmpty()) },
            onDelete = editor?.let { trip -> { deleting = trip; editor = null } },
            onDismiss = { creating = false; editor = null },
        )
    }
    deleting?.let { trip ->
        ConfirmDialog(
            stringResource(R.string.trips_delete_title_named, title(trip)), stringResource(R.string.trips_delete_text), stringResource(R.string.task_delete),
            onConfirm = { deleting = null; vm.deleteTrip(trip) }, onDismiss = { deleting = null }, destructive = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripCard(trip: Trip, title: String, rights: PlanRights, onAssign: () -> Unit, onEdit: () -> Unit, onPassenger: (TripPerson) -> Unit) {
    val fill = if (trip.isCar) trip.seats?.let { stringResource(R.string.trips_fill, trip.occupied, it) } else pluralStringResource(R.plurals.trips_people, trip.occupied, trip.occupied)
    val over = stringResource(R.string.rooms_overbooked)
    val whenText = listOfNotNull(trip.date?.let(::formatMeetingShortDay), trip.time?.takeIf { it.isNotBlank() }).joinToString(", ").ifBlank { null }
    val from = trip.from?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.trips_from, it) }
    val departure = listOfNotNull(whenText, from).joinToString(" ").ifBlank { null }
    val target = trip.zielBezeichnung?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.trips_target, it) }
    val to = trip.to?.takeIf { it.isNotBlank() && trip.zielBezeichnung.isNullOrBlank() }?.let { stringResource(R.string.trips_to, it) }
    val meeting = trip.meetingPoint?.takeIf { it.isNotBlank() }?.let { stringResource(R.string.trips_meeting_point, it) }
    val lines = listOfNotNull(fill, departure, target ?: to, meeting)
    val spoken = joinDetail(title, if (trip.overbooked) over else null, *lines.toTypedArray()).orEmpty()
    val uri = LocalUriHandler.current
    val route = TripRoute.uri(trip)
    val timetable = trip.link?.takeIf { it.startsWith("https://") }
    val openLink = rememberLinkOpener()
    CeviCard {
        Column(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken }, verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            if (trip.overbooked) FlowRow { StatusChip(ChipKind.NO, over) }
            lines.forEach { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        trip.passengers.forEach { passenger ->
            AvatarRow(
                passenger.name, passenger.imageUrl, joinDetail(passenger.name, passenger.stage).orEmpty(),
                menu = if (rights.edit) HeaderButton(R.drawable.ic_more, stringResource(R.string.rooms_actions_named, passenger.name)) { onPassenger(passenger) } else null,
            )
        }
        if (route != null || timetable != null || rights.edit) {
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                if (route != null) {
                    val open = stringResource(R.string.trips_open_route)
                    OutlinedPillButton(open, { runCatching { uri.openUri(route) } }, Modifier.rowAction(open, title))
                }
                if (timetable != null) {
                    val open = stringResource(R.string.trips_open_timetable)
                    OutlinedPillButton(open, { openLink(timetable) }, Modifier.rowAction(open, title))
                }
                if (rights.edit) {
                    val assign = stringResource(R.string.trips_assign)
                    val edit = stringResource(R.string.trips_edit)
                    TextActionButton(assign, onAssign, Modifier.rowAction(assign, title))
                    TextActionButton(edit, onEdit, Modifier.rowAction(edit, title))
                }
            }
        }
    }
}

/** Leute ohne Fahrt wählen und einer Fahrt zuteilen; ohne vorgegebene Fahrt wählt die Person sie zuerst. Ohne das Recht zu ändern nur die Liste. */
@Composable
private fun AssignToTripSheet(vm: PlanningViewModel, target: TripAssign, trips: List<Trip>, candidates: List<TripCandidate>, canEdit: Boolean, onDismiss: () -> Unit) {
    var tripId by remember { mutableStateOf(target.tripId) }
    val busy by vm.busy.collectAsState()
    val ofDirection = PlanRules.tripsOf(trips, target.direction)
    val car = stringResource(R.string.trips_car)
    val pt = stringResource(R.string.trips_pt)
    val titleRes = if (target.direction == TripDirection.THERE) R.string.trips_without_there else R.string.trips_without_back
    if (!canEdit) {
        CeviSheet(onDismiss, stringResource(titleRes), footer = { OutlinedPillButton(stringResource(R.string.close), onDismiss, Modifier.fillMaxWidth()) }) {
            candidates.forEach { person ->
                Text(joinDetail(person.name, person.stage).orEmpty(), style = MaterialTheme.typography.bodyLarge, modifier = Modifier.heightIn(min = Sizes.touchTarget).padding(top = Spacing.s2))
            }
        }
        return
    }
    PickPeopleSheet(
        stringResource(titleRes), stringResource(R.string.participants_search),
        candidates.map { PickItem(it.key, it.name, joinDetail(it.stage)) },
        confirmLabel = { n -> pluralStringResource(R.plurals.rooms_assign_n, n.coerceAtLeast(1), n) },
        onConfirm = { picked ->
            val trip = ofDirection.firstOrNull { it.id == tripId } ?: return@PickPeopleSheet
            vm.addPassengers(trip, candidates.filter { it.key in picked }, onDismiss)
        },
        onDismiss = onDismiss, emptyText = stringResource(R.string.trips_nobody_open), busy = busy, enabledExtra = tripId != null,
        header = {
            Text(stringResource(R.string.trips_pick_trip), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            PillChoice(
                stringResource(R.string.trips_pick_trip),
                ofDirection.map { it.id to (if (it.isCar) car else pt).format(it.name?.takeIf { n -> n.isNotBlank() } ?: it.driver?.name.orEmpty()).trim() }, tripId, onPick = { tripId = it },
            )
        },
    )
}

/** Neue Fahrt oder Änderung. Richtung und Art lassen sich nach dem Anlegen nicht mehr ändern (der Server verlangt: löschen und neu anlegen). */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TripEditorSheet(
    initial: Trip?,
    people: List<RessortPerson>,
    onCreate: (kotlinx.serialization.json.JsonObject) -> Unit,
    onChange: (Trip, Map<String, JsonElement>) -> Unit,
    onDelete: (() -> Unit)?,
    onDismiss: () -> Unit,
) {
    var direction by remember { mutableStateOf(initial?.direction ?: TripDirection.THERE) }
    var car by remember { mutableStateOf(initial?.isCar ?: true) }
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var driver by remember { mutableStateOf(initial?.fahrerPersonId) }
    var seats by remember { mutableStateOf(initial?.seats?.toString().orEmpty()) }
    var date by remember { mutableStateOf(initial?.date) }
    var time by remember { mutableStateOf(initial?.time.orEmpty()) }
    var from by remember { mutableStateOf(initial?.from.orEmpty()) }
    var to by remember { mutableStateOf(initial?.to.orEmpty()) }
    var point by remember { mutableStateOf(initial?.meetingPoint.orEmpty()) }
    var link by remember { mutableStateOf(initial?.link.orEmpty()) }
    var target by remember { mutableStateOf(initial?.zielBezeichnung.orEmpty()) }
    var targetAddress by remember { mutableStateOf(initial?.zielAdresse.orEmpty()) }
    var datePicking by remember { mutableStateOf(false) }
    var showErrors by remember { mutableStateOf(false) }
    val seatCount = seats.trim().toIntOrNull()
    val seatsOk = !car || (seatCount != null && seatCount in 1..99)
    val timeOk = isValidTime(time)
    val linkOk = car || link.isBlank() || isValidFileLink(link)
    // Das Ziel braucht eine Bezeichnung und dazu eine Adresse (oder Koordinaten oder Link, die die App nicht erfasst).
    val targetOk = target.isBlank() == targetAddress.isBlank() || (target.isNotBlank() && initial?.zielLat != null)
    val isNew = initial == null
    CeviSheet(
        onDismiss, stringResource(if (isNew) R.string.trips_add else R.string.trips_edit),
        footer = {
            PrimaryButton(
                stringResource(R.string.save),
                {
                    if (!seatsOk || !timeOk || !linkOk || !targetOk) {
                        showErrors = true
                    } else if (initial == null) {
                        onCreate(
                            buildJsonObject {
                                put("richtung", direction.wire); put("art", if (car) "auto" else "oev")
                                name.takeIf { it.isNotBlank() }?.let { put("name", it.trim()) }
                                if (car) {
                                    driver?.let { put("fahrerPersonId", it) }
                                    put("plaetze", seatCount!!)
                                }
                                date?.let { put("datum", it) }
                                time.takeIf { it.isNotBlank() }?.let { put("zeit", it.trim()) }
                                from.takeIf { it.isNotBlank() }?.let { put("von", it.trim()) }
                                to.takeIf { it.isNotBlank() }?.let { put("nach", it.trim()) }
                                point.takeIf { it.isNotBlank() }?.let { put("treffpunkt", it.trim()) }
                                if (!car) link.takeIf { it.isNotBlank() }?.let { put("link", it.trim()) }
                                if (target.isNotBlank()) { put("zielBezeichnung", target.trim()); put("zielAdresse", targetAddress.trim()) }
                            },
                        )
                    } else {
                        val fields = buildMap<String, JsonElement> {
                            if (name.trim() != initial.name.orEmpty()) put("name", textField(name))
                            if (car && driver != initial.fahrerPersonId) put("fahrerPersonId", driver?.let(::JsonPrimitive) ?: JsonNull)
                            if (car && seatCount != initial.seats) put("plaetze", JsonPrimitive(seatCount))
                            if (date != initial.date) put("datum", date?.let(::JsonPrimitive) ?: JsonNull)
                            if (time.trim() != initial.time.orEmpty()) put("zeit", textField(time))
                            if (from.trim() != initial.from.orEmpty()) put("von", textField(from))
                            if (to.trim() != initial.to.orEmpty()) put("nach", textField(to))
                            if (point.trim() != initial.meetingPoint.orEmpty()) put("treffpunkt", textField(point))
                            if (!car && link.trim() != initial.link.orEmpty()) put("link", textField(link))
                            if (target.trim() != initial.zielBezeichnung.orEmpty() || targetAddress.trim() != initial.zielAdresse.orEmpty()) {
                                put("zielBezeichnung", textField(target)); put("zielAdresse", textField(targetAddress))
                            }
                        }
                        if (fields.isEmpty()) onDismiss() else onChange(initial, fields)
                    }
                },
                Modifier.fillMaxWidth(),
            )
            onDelete?.let { TextActionButton(stringResource(R.string.trips_delete), it, Modifier.fillMaxWidth()) }
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        if (isNew) {
            PillChoice(
                stringResource(R.string.group_trip_direction), listOf("hin" to stringResource(R.string.trips_there), "rueck" to stringResource(R.string.trips_back)),
                direction.wire, onPick = { direction = TripDirection.from(it) },
            )
            PillChoice(
                stringResource(R.string.group_trip_kind), listOf("auto" to stringResource(R.string.trips_kind_car), "oev" to stringResource(R.string.trips_kind_pt)),
                if (car) "auto" else "oev", onPick = { car = it == "auto" },
            )
        }
        LabeledTextField(stringResource(R.string.trips_field_name), name, { name = it }, 100, Modifier.fillMaxWidth())
        if (car) {
            Text(stringResource(R.string.trips_field_driver), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
            FlowRow(Modifier.pickGroup(stringResource(R.string.trips_field_driver)), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                io.github.sorry4nothing.cevios.ui.PickPill(stringResource(R.string.trips_no_driver), driver == null, { driver = null })
                people.forEach { person -> io.github.sorry4nothing.cevios.ui.PickPill(person.display, driver == person.id, { driver = person.id }) }
            }
            LabeledTextField(
                stringResource(R.string.trips_field_seats), seats, { seats = it.filter(Char::isDigit) }, 2, Modifier.fillMaxWidth(),
                keyboardType = KeyboardType.Number,
                hint = if (showErrors && !seatsOk) stringResource(R.string.error_trip_seats) else stringResource(R.string.trips_field_seats_hint),
            )
        }
        OutlinedPillButton(date?.let(::formatMeetingDay) ?: stringResource(R.string.trips_field_date), { datePicking = true }, Modifier.fillMaxWidth(), icon = R.drawable.ic_calendar)
        LabeledTextField(
            stringResource(R.string.trips_field_time), time, { time = it }, 5, Modifier.fillMaxWidth(), keyboardType = KeyboardType.Number,
            hint = if (showErrors && !timeOk) stringResource(R.string.error_time_format) else stringResource(R.string.meeting_field_time_hint),
        )
        LabeledTextField(stringResource(R.string.trips_field_from), from, { from = it }, 200, Modifier.fillMaxWidth())
        LabeledTextField(stringResource(R.string.trips_field_to), to, { to = it }, 200, Modifier.fillMaxWidth())
        LabeledTextField(stringResource(R.string.trips_field_point), point, { point = it }, 200, Modifier.fillMaxWidth())
        LabeledTextField(stringResource(R.string.trips_field_target), target, { target = it }, 200, Modifier.fillMaxWidth(), hint = stringResource(R.string.trips_field_target_hint))
        LabeledTextField(
            stringResource(R.string.trips_field_target_address), targetAddress, { targetAddress = it }, 300, Modifier.fillMaxWidth(),
            hint = if (showErrors && !targetOk) stringResource(R.string.error_trip_target) else null,
        )
        if (!car) {
            LabeledTextField(
                stringResource(R.string.trips_field_link), link, { link = it }, 2048, Modifier.fillMaxWidth(),
                hint = if (showErrors && !linkOk) stringResource(R.string.error_file_link) else stringResource(R.string.trips_field_link_hint),
            )
        }
    }
    // Das Datum einer Fahrt entfernt «Datum entfernen», nicht die Frist einer Aufgabe.
    if (datePicking) DateDialog(initial = date, onPick = { date = it; datePicking = false }, onDismiss = { datePicking = false }, clearText = R.string.trips_date_clear)
}
