package io.github.sorry4nothing.cevios.lager

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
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
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.ActionRowsSheet
import io.github.sorry4nothing.cevios.ui.CardSkeleton
import io.github.sorry4nothing.cevios.ui.CeviSheet
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.ListDivider
import io.github.sorry4nothing.cevios.ui.ListGroup
import io.github.sorry4nothing.cevios.ui.PickPill
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.SearchField
import io.github.sorry4nothing.cevios.ui.SectionTitle
import io.github.sorry4nothing.cevios.ui.SheetAction
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.pickGroup
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/**
 * Die Teilnehmenden des Lagers (Board B6-01): Suche, Filter nach Stufe, Zeilen mit Avatar, Stufe und «Nicht dabei». Wer
 * `teilnehmer.bearbeiten` hat (Standard: Lagerleitung), sieht den Cevi-Namen und erfasst, ändert, löscht und importiert; wer einteilen darf,
 * wählt ab und weist Zimmer und Fahrt zu. Das Team sieht alle mit Name und Stufe (F-52). Nur Vorname, Nachname und Stufe: Der Server
 * kennt weder Gesundheitsangaben noch Telefon oder Adresse, und ein Teilnehmender hat nie ein Bild.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ParticipantsScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onBack: () -> Unit,
) {
    val state by vm.participants.collectAsState()
    var stage by remember { mutableStateOf<String?>(null) }
    var query by remember { mutableStateOf("") }
    var editor by remember { mutableStateOf<Participant?>(null) }
    var creating by remember { mutableStateOf(false) }
    var importing by remember { mutableStateOf(false) }
    var actions by remember { mutableStateOf<Participant?>(null) }
    var deleting by remember { mutableStateOf<Participant?>(null) }
    var roomFor by remember { mutableStateOf<Participant?>(null) }
    var tripFor by remember { mutableStateOf<Participant?>(null) }
    LaunchedEffect(camp?.id) { vm.loadParticipants() }

    CampPage(
        title = stringResource(R.string.participants_title),
        subtitle = (state as? ApiResult.Ok)?.value?.let { pluralStringResource(R.plurals.plan_people_count, it.size, it.size) },
        camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = vm.writer,
        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_plan), onBack),
        banners = { PlanNoticeBanner(vm) },
    ) {
        when (val result = state) {
            null -> CardSkeleton(stringResource(R.string.participants_loading))
            is ApiResult.Failure -> PlanErrorState(result.error) { vm.loadParticipants() }
            is ApiResult.Ok -> {
                val all = PlanRules.sortedParticipants(result.value)
                val stages = PlanRules.stages(all)
                val shown = PlanRules.filterParticipants(all, stage, query, rights.editParticipants)
                if (all.isEmpty()) {
                    StatePage(R.drawable.ic_group, stringResource(R.string.participants_empty_title), stringResource(R.string.participants_empty_text)) {
                        if (rights.editParticipants) PrimaryButton(stringResource(R.string.participants_add), { creating = true }, icon = R.drawable.ic_plus)
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            SearchField(query, { query = it }, stringResource(R.string.participants_search), Modifier.fillMaxWidth())
                            if (stages.isNotEmpty()) {
                                FlowRow(Modifier.pickGroup(stringResource(R.string.group_filter_stage)), horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
                                    PickPill(stringResource(R.string.filter_all), stage == null, { stage = null })
                                    stages.forEach { s -> PickPill(s, stage == s, { stage = s }) }
                                }
                            }
                            if (shown.isEmpty()) {
                                Text(stringResource(R.string.participants_no_match), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            } else {
                                ListGroup {
                                    shown.forEachIndexed { index, person ->
                                        if (index > 0) ListDivider()
                                        ParticipantRow(person, rights) { actions = person }
                                    }
                                }
                            }
                        }
                        if (rights.editParticipants) {
                            ActionBar(
                                stringResource(R.string.participants_add), { creating = true },
                                secondaryLabel = stringResource(R.string.participants_import), onSecondary = { vm.clearImport(); importing = true },
                            )
                        }
                    }
                }
            }
        }
    }

    actions?.let { person ->
        val list = buildList {
            if (rights.editParticipants) add(SheetAction(stringResource(R.string.participants_edit_short), { editor = person }, R.drawable.ic_edit))
            if (rights.edit && !person.excluded) {
                add(SheetAction(stringResource(R.string.participants_assign_room), { vm.loadRooms(silent = true); roomFor = person }, R.drawable.ic_bed))
                add(SheetAction(stringResource(R.string.participants_assign_trip), { vm.loadTrips(silent = true); tripFor = person }, R.drawable.ic_car))
            }
            if (rights.edit) {
                val label = if (person.excluded) R.string.participants_include else R.string.participants_exclude
                add(SheetAction(stringResource(label), { vm.setExcluded(listOf(person.id), !person.excluded, person.fullName) }, if (person.excluded) R.drawable.ic_check else R.drawable.ic_cross))
            }
            if (rights.editParticipants) add(SheetAction(stringResource(R.string.participants_delete), { deleting = person }, R.drawable.ic_trash, danger = true))
        }
        ActionRowsSheet(person.fullName, list) { actions = null }
    }
    roomFor?.let { person -> AssignRoomOrTrip(vm, person, room = true, onDismiss = { roomFor = null }) }
    tripFor?.let { person -> AssignRoomOrTrip(vm, person, room = false, onDismiss = { tripFor = null }) }
    if (creating || editor != null) {
        ParticipantEditorSheet(
            editor, PlanRules.stages((state as? ApiResult.Ok)?.value.orEmpty()),
            onSave = { first, last, stageText, cevi ->
                val existing = editor
                if (existing == null) {
                    vm.createParticipant(first, last, stageText, cevi)
                } else {
                    val fields = buildMap<String, JsonElement> {
                        if (first.trim() != existing.firstName) put("vorname", JsonPrimitive(first.trim()))
                        if (last.trim() != existing.lastName) put("nachname", JsonPrimitive(last.trim()))
                        if (stageText.trim() != existing.stage.orEmpty()) put("stufe", textField(stageText))
                        if (cevi.trim() != existing.ceviName.orEmpty()) put("ceviName", textField(cevi))
                    }
                    if (fields.isNotEmpty()) vm.changeParticipant(existing, fields, existing.fullName)
                }
                creating = false; editor = null
            },
            onDismiss = { creating = false; editor = null },
        )
    }
    deleting?.let { person ->
        ConfirmDialog(
            stringResource(R.string.participants_delete_title, person.fullName), stringResource(R.string.participants_delete_text, person.firstName), stringResource(R.string.participants_delete),
            onConfirm = { deleting = null; vm.deleteParticipant(person) }, onDismiss = { deleting = null }, destructive = true,
        )
    }
    if (importing) ImportSheet(vm, onDismiss = { importing = false; vm.clearImport() })
}

@Composable
private fun ParticipantRow(person: Participant, rights: PlanRights, onOpen: () -> Unit) {
    val excluded = stringResource(R.string.participants_excluded)
    val cevi = person.ceviName?.takeIf { rights.editParticipants && it.isNotBlank() }
    val spoken = joinDetail(person.fullName, cevi?.let { stringResource(R.string.participants_cevi_spoken, it) }, person.stage, if (person.excluded) excluded else null).orEmpty()
    val manage = rights.edit || rights.editParticipants
    AvatarRow(
        person.fullName, null, spoken,
        subtitle = cevi?.let { stringResource(R.string.participants_cevi_spoken, it) }, modifier = Modifier.padding(horizontal = Spacing.s3),
        onClick = if (manage) onOpen else null, clickLabel = stringResource(R.string.participants_actions),
        trailing = {
            person.stage?.takeIf { it.isNotBlank() }?.let { StatusChip(ChipKind.AGE_GROUP, it) }
            if (person.excluded) StatusChip(ChipKind.NO, excluded)
        },
    )
}

/** «Zimmer zuweisen» und «Fahrt zuweisen» aus der Person heraus (Board B6-01.1): ein Ziel wählen; wer schon sitzt, wird verschoben. */
@Composable
private fun AssignRoomOrTrip(vm: PlanningViewModel, person: Participant, room: Boolean, onDismiss: () -> Unit) {
    val rooms = (vm.rooms.collectAsState().value as? ApiResult.Ok)?.value?.rooms.orEmpty()
    val trips = (vm.trips.collectAsState().value as? ApiResult.Ok)?.value.orEmpty()
    val roomWord = stringResource(R.string.rooms_kind_room)
    val tentWord = stringResource(R.string.rooms_kind_tent)
    val car = stringResource(R.string.trips_car)
    val pt = stringResource(R.string.trips_pt)
    val there = stringResource(R.string.trips_there)
    val back = stringResource(R.string.trips_back)
    val here = stringResource(R.string.participants_here_now)
    if (room) {
        val current = rooms.firstOrNull { r -> r.members.any { it.isParticipant && it.id == person.id } }
        val targets = rooms.map { r -> MoveTarget(r.id, PlanOverviewRules.roomTitle(r, roomWord, tentWord), if (r.id == current?.id) here else r.seats?.let { stringResource(R.string.rooms_fill, r.occupied, it) }, here = r.id == current?.id) }
        MoveSheet(
            stringResource(R.string.participants_room_title, person.fullName), stringResource(R.string.rooms_search), targets,
            onApply = { key ->
                onDismiss()
                val to = rooms.firstOrNull { it.id == key } ?: return@MoveSheet
                val member = RoomMember("teilnehmer", person.id, person.fullName)
                if (current != null) vm.moveToRoom(current.id, to.id, member) else vm.assignToRoom(to.id, listOf(person.id), emptyList())
            },
            onDismiss = onDismiss,
        )
    } else {
        val targets = trips.sortedWith(compareBy({ it.direction.ordinal }, { it.date.orEmpty() }, { it.time.orEmpty() })).map { t ->
            val who = t.name?.takeIf { it.isNotBlank() } ?: t.driver?.name.orEmpty()
            val mine = t.passengers.any { it.teilnehmerId == person.id }
            val title = (if (t.isCar) car else pt).format(who).trim()
            MoveTarget(t.id, (if (t.direction == TripDirection.THERE) there else back) + ": " + title, if (mine) here else null, here = mine)
        }
        MoveSheet(
            stringResource(R.string.participants_trip_title, person.fullName), stringResource(R.string.trips_search), targets,
            onApply = { key ->
                onDismiss()
                val to = trips.firstOrNull { it.id == key } ?: return@MoveSheet
                val from = trips.firstOrNull { t -> t.direction == to.direction && t.passengers.any { it.teilnehmerId == person.id } }
                val seated = from?.passengers?.firstOrNull { it.teilnehmerId == person.id }
                if (from != null && seated != null) vm.movePassenger(from, seated, to) else vm.addPassengers(to, listOf(TripCandidate(null, person.id, person.fullName, person.stage)))
            },
            onDismiss = onDismiss,
        )
    }
}

@Composable
private fun ParticipantEditorSheet(initial: Participant?, stages: List<String>, onSave: (String, String, String, String) -> Unit, onDismiss: () -> Unit) {
    var first by remember { mutableStateOf(initial?.firstName.orEmpty()) }
    var last by remember { mutableStateOf(initial?.lastName.orEmpty()) }
    var stage by remember { mutableStateOf(initial?.stage.orEmpty()) }
    var cevi by remember { mutableStateOf(initial?.ceviName.orEmpty()) }
    var showErrors by remember { mutableStateOf(false) }
    CeviSheet(
        onDismiss, stringResource(if (initial == null) R.string.participants_add else R.string.participants_edit),
        footer = {
            PrimaryButton(stringResource(R.string.save), { if (first.isBlank() || last.isBlank()) showErrors = true else onSave(first, last, stage, cevi) }, Modifier.fillMaxWidth())
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        LabeledTextField(
            stringResource(R.string.participants_first_name), first, { first = it }, 100, Modifier.fillMaxWidth(),
            hint = if (showErrors && first.isBlank()) stringResource(R.string.error_field_required) else null,
        )
        LabeledTextField(
            stringResource(R.string.participants_last_name), last, { last = it }, 100, Modifier.fillMaxWidth(),
            hint = if (showErrors && last.isBlank()) stringResource(R.string.error_field_required) else null,
        )
        LabeledTextField(stringResource(R.string.participants_cevi_name), cevi, { cevi = it }, 50, Modifier.fillMaxWidth(), hint = stringResource(R.string.participants_cevi_name_hint))
        // Die Stufen, die es schon gibt, als Pillen; eine neue Stufe schreibt die Person ins Feld (der Server führt keine Stufenliste).
        if (stages.isNotEmpty()) {
            PillChoice(stringResource(R.string.participants_stage_pick), stages.map { it to it }, stage.takeIf { it in stages }, onPick = { stage = it })
        }
        LabeledTextField(stringResource(R.string.participants_stage), stage, { stage = it }, 50, Modifier.fillMaxWidth())
    }
}

/** Teilnehmende aus eingefügtem Text: zuerst die Vorschau mit «Neu», «Doppelt» und Fehlern, dann «n Personen übernehmen». */
@Composable
private fun ImportSheet(vm: PlanningViewModel, onDismiss: () -> Unit) {
    var text by remember { mutableStateOf("") }
    val preview by vm.importPreview.collectAsState()
    val busy by vm.busy.collectAsState()
    val result = preview
    val ready = result?.rows?.isNotEmpty() == true
    CeviSheet(
        onDismiss, stringResource(R.string.participants_import),
        footer = {
            if (ready && result != null) {
                PrimaryButton(pluralStringResource(R.plurals.participants_import_apply, result.rows.size, result.rows.size), { vm.applyImport(text, onDismiss) }, Modifier.fillMaxWidth(), loading = busy, loadingText = stringResource(R.string.plan_saving))
            } else {
                PrimaryButton(stringResource(R.string.plan_preview), { vm.previewImport(text) }, Modifier.fillMaxWidth(), enabled = text.isNotBlank(), loading = busy, loadingText = stringResource(R.string.plan_loading_preview))
            }
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        LabeledTextField(
            stringResource(R.string.participants_import_field), text, { text = it; vm.clearImport() }, 40000, Modifier.fillMaxWidth(), minLines = 6,
            hint = stringResource(R.string.participants_import_hint),
        )
        result?.let { r ->
            val count = r.rows.size + r.duplicates.size + r.failures.size
            SectionTitle(pluralStringResource(R.plurals.participants_import_preview, count, count))
            ListGroup {
                var first = true
                @Composable fun divider() { if (!first) ListDivider(); first = false }
                r.rows.forEach { row ->
                    divider()
                    AvatarRow(
                        "${row.firstName} ${row.lastName}", null, joinDetail("${row.firstName} ${row.lastName}", row.stage, stringResource(R.string.participants_import_new_word)).orEmpty(),
                        subtitle = row.stage, modifier = Modifier.padding(horizontal = Spacing.s3),
                        trailing = { StatusChip(ChipKind.INFO, stringResource(R.string.participants_import_new_word)) },
                    )
                }
                r.duplicates.forEach { dup ->
                    divider()
                    val why = stringResource(if (dup.reason == "vorhanden") R.string.participants_import_known else R.string.participants_import_twice)
                    AvatarRow(
                        stringResource(R.string.participants_import_line, dup.line), null, joinDetail(stringResource(R.string.participants_import_line, dup.line), why).orEmpty(),
                        subtitle = why, modifier = Modifier.padding(horizontal = Spacing.s3),
                        trailing = { StatusChip(ChipKind.REVIEW, stringResource(R.string.participants_import_double_word)) },
                    )
                }
                r.failures.forEach { f ->
                    divider()
                    val why = stringResource(importFailureText(f.code))
                    AvatarRow(
                        stringResource(R.string.participants_import_line, f.line), null, joinDetail(stringResource(R.string.participants_import_line, f.line), why).orEmpty(),
                        subtitle = why, modifier = Modifier.padding(horizontal = Spacing.s3),
                        trailing = { StatusChip(ChipKind.NO, stringResource(R.string.participants_import_error_word)) },
                    )
                }
            }
        }
    }
}

@StringRes
private fun importFailureText(code: String): Int = when (code) {
    "ZU_WENIG_SPALTEN" -> R.string.import_error_few_columns
    "ZU_VIELE_SPALTEN" -> R.string.import_error_many_columns
    "VORNAME_FEHLT" -> R.string.import_error_first_name
    "NACHNAME_FEHLT" -> R.string.import_error_last_name
    "ZU_LANG" -> R.string.import_error_too_long
    else -> R.string.import_error_characters
}
