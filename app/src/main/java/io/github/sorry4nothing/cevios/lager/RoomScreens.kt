package io.github.sorry4nothing.cevios.lager

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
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
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.SheetAction
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.StatusChip
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.ActionBanner
import io.github.sorry4nothing.cevios.ui.rowAction
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive

/** Eine Person in einem Zimmer, die die Person gerade verwaltet (Aktionen oder Verschieben). */
private data class SeatedMember(val room: Room, val member: RoomMember)

/**
 * Zimmer und Zelte (Board B6-02): Karten mit Belegung und den Namen der Leute, je Person ein Knopf «Aktionen für …». Wer einteilen
 * darf, ordnet Personen zu, nimmt sie heraus (mit «Rückgängig») oder verschiebt sie («Verschieben nach …» mit Suche, nie Ziehen).
 * Das Team sieht nur das eigene Zimmer mit den Mitbewohnern. Überbelegung ist eine Warnung, keine Sperre.
 */
@Composable
fun RoomsScreen(
    vm: PlanningViewModel,
    camp: Camp?,
    rights: PlanRights,
    queue: QueueState,
    online: Boolean,
    onOpenQueue: () -> Unit,
    onBack: () -> Unit,
) {
    val state by vm.rooms.collectAsState()
    var editor by remember { mutableStateOf<Room?>(null) }
    var creating by remember { mutableStateOf(false) }
    var assigning by remember { mutableStateOf<String?>(null) }
    var assignOpen by remember { mutableStateOf(false) }
    var memberActions by remember { mutableStateOf<SeatedMember?>(null) }
    var moving by remember { mutableStateOf<SeatedMember?>(null) }
    var deleting by remember { mutableStateOf<Room?>(null) }
    LaunchedEffect(camp?.id) { vm.loadRooms() }
    val roomWord = stringResource(R.string.rooms_kind_room)
    val tentWord = stringResource(R.string.rooms_kind_tent)

    CampPage(
        title = stringResource(R.string.rooms_title),
        camp = camp, queue = queue, online = online, onOpenQueue = onOpenQueue, writer = vm.writer,
        back = HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_plan), onBack),
        banners = { PlanNoticeBanner(vm) },
    ) {
        when (val result = state) {
            null -> CardSkeleton(stringResource(R.string.rooms_loading))
            is ApiResult.Failure -> PlanErrorState(result.error) { vm.loadRooms() }
            is ApiResult.Ok -> {
                val rooms = result.value.rooms.sortedWith(compareBy({ it.order }, { it.name.lowercase() }))
                val open = result.value.open?.let { it.participants + it.team } ?: 0
                if (rooms.isEmpty()) {
                    StatePage(R.drawable.ic_tent, stringResource(R.string.rooms_empty_title), stringResource(if (rights.edit) R.string.rooms_empty_text else R.string.rooms_empty_team)) {
                        if (rights.edit) PrimaryButton(stringResource(R.string.rooms_add), { creating = true }, icon = R.drawable.ic_plus)
                    }
                } else {
                    Column(Modifier.fillMaxSize()) {
                        Column(
                            Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal = Spacing.s3, vertical = Spacing.s2),
                            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
                        ) {
                            if (!rights.seeAll) Text(stringResource(R.string.rooms_team_hint), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            if (open > 0 && rights.edit) {
                                Column {
                                    NoticeBanner(NoticeKind.WARNING, pluralStringResource(R.plurals.rooms_open, open, open))
                                    TextActionButton(stringResource(R.string.rooms_assign), { assigning = null; assignOpen = true })
                                }
                            }
                            rooms.forEach { room ->
                                RoomCard(
                                    room, PlanOverviewRules.roomTitle(room, roomWord, tentWord), rights,
                                    onAssign = { assigning = room.id; assignOpen = true },
                                    onEdit = { editor = room },
                                    onMember = { memberActions = SeatedMember(room, it) },
                                )
                            }
                        }
                        if (rights.edit) ActionBar(stringResource(R.string.rooms_add), { creating = true }, quiet = true)
                    }
                }
                if (assignOpen) {
                    AssignToRoomSheet(vm, rooms, assigning, onDismiss = { assignOpen = false; vm.clearOpenAll() })
                }
            }
        }
    }

    memberActions?.let { seated ->
        val otherRooms = (state as? ApiResult.Ok)?.value?.rooms.orEmpty().filter { it.id != seated.room.id }
        val title = PlanOverviewRules.roomTitle(seated.room, roomWord, tentWord)
        val list = buildList {
            if (otherRooms.isNotEmpty()) add(SheetAction(stringResource(R.string.rooms_move), { moving = seated }, R.drawable.ic_arrow_right))
            add(SheetAction(stringResource(R.string.rooms_take_out), { vm.removeFromRoom(seated.room.id, seated.member, title) }, R.drawable.ic_cross))
        }
        ActionRowsSheet(stringResource(R.string.rooms_member_title, seated.member.name, title), list) { memberActions = null }
    }
    moving?.let { seated ->
        val targets = (state as? ApiResult.Ok)?.value?.rooms.orEmpty().map { r ->
            val here = r.id == seated.room.id
            val fill = r.seats?.let { stringResource(R.string.rooms_fill_short, r.occupied, it) }
            val detail = when {
                here -> joinDetail(stringResource(R.string.participants_here_now), fill)
                r.seats != null && r.occupied >= r.seats -> joinDetail(stringResource(R.string.rooms_full_word), fill)
                else -> fill
            }
            MoveTarget(r.id, PlanOverviewRules.roomTitle(r, roomWord, tentWord), detail, here)
        }
        MoveSheet(
            stringResource(R.string.rooms_move_title, seated.member.name), stringResource(R.string.rooms_search), targets,
            onApply = { key -> moving = null; vm.moveToRoom(seated.room.id, key, seated.member) },
            onDismiss = { moving = null },
        )
    }
    if (creating || editor != null) {
        RoomEditorSheet(
            editor,
            onSave = { name, kind, seats, note ->
                val existing = editor
                if (existing == null) {
                    vm.createRoom(name, kind, seats, note)
                } else {
                    val fields = buildMap<String, JsonElement> {
                        if (name.trim() != existing.name) put("name", JsonPrimitive(name.trim()))
                        if (kind != existing.kind) put("art", JsonPrimitive(kind.wire))
                        if (seats != existing.seats) put("plaetze", JsonPrimitive(seats))
                        if (note.trim() != existing.note.orEmpty()) put("notiz", textField(note))
                    }
                    if (fields.isNotEmpty()) vm.changeRoom(existing, fields, existing.name)
                }
                creating = false; editor = null
            },
            onDelete = editor?.let { room -> { deleting = room; editor = null } },
            onDismiss = { creating = false; editor = null },
        )
    }
    deleting?.let { room ->
        ConfirmDialog(
            stringResource(R.string.rooms_delete_title, room.name), stringResource(R.string.rooms_delete_text), stringResource(R.string.task_delete),
            onConfirm = { deleting = null; vm.deleteRoom(room) }, onDismiss = { deleting = null }, destructive = true,
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomCard(room: Room, title: String, rights: PlanRights, onAssign: () -> Unit, onEdit: () -> Unit, onMember: (RoomMember) -> Unit) {
    val kindText = stringResource(if (room.kind == RoomKind.TENT) R.string.rooms_kind_tent else R.string.rooms_kind_room)
    val fill = room.seats?.let { stringResource(R.string.rooms_fill, room.occupied, it) }
    val over = stringResource(R.string.rooms_overbooked)
    val spoken = joinDetail(title, kindText, fill, if (room.overbooked) over else null)
    CeviCard {
        Column(Modifier.semantics(mergeDescendants = true) { contentDescription = spoken.orEmpty() }, verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            Text(title, style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
            FlowRow(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
                StatusChip(ChipKind.AGE_GROUP, kindText)
                if (room.overbooked) StatusChip(ChipKind.NO, over)
            }
            fill?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
            room.note?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        if (room.members.isEmpty()) {
            Text(stringResource(R.string.rooms_nobody), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        room.members.forEach { member ->
            AvatarRow(
                member.name, member.imageUrl, member.name,
                menu = if (rights.edit) HeaderButton(R.drawable.ic_more, stringResource(R.string.rooms_actions_named, member.name)) { onMember(member) } else null,
            )
        }
        if (rights.edit) {
            val assign = stringResource(R.string.rooms_assign)
            val edit = stringResource(R.string.rooms_edit)
            Row(horizontalArrangement = Arrangement.spacedBy(Spacing.s2), verticalAlignment = Alignment.CenterVertically) {
                OutlinedPillButton(assign, onAssign, Modifier.rowAction(assign, title))
                TextActionButton(edit, onEdit, Modifier.rowAction(edit, title))
            }
        }
    }
}

/**
 * Offene Personen wählen und einem Zimmer zuteilen (Board B6-02.3): Teilnehmende und Team in einer Liste mit Suche; ohne
 * vorgegebenes Zimmer wählt die Person es zuerst.
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AssignToRoomSheet(vm: PlanningViewModel, rooms: List<Room>, preselected: String?, onDismiss: () -> Unit) {
    var roomId by remember { mutableStateOf(preselected) }
    val open by vm.openAll.collectAsState()
    val busy by vm.busy.collectAsState()
    LaunchedEffect(Unit) { vm.loadOpenAll() }
    val roomWord = stringResource(R.string.rooms_kind_room)
    val tentWord = stringResource(R.string.rooms_kind_tent)
    val wordTeam = stringResource(R.string.rooms_tab_team)
    val without = stringResource(R.string.rooms_without_room)
    val entries = (open as? ApiResult.Ok)?.value.orEmpty()
    val items = entries.sortedBy { it.person.display.lowercase() }.map { e ->
        PickItem((if (e.team) "p:" else "t:") + e.person.id, e.person.display, joinDetail(if (e.team) wordTeam else e.person.stage, without))
    }
    val title = preselected?.let { id -> rooms.firstOrNull { it.id == id } }?.let { stringResource(R.string.rooms_assign_titled, PlanOverviewRules.roomTitle(it, roomWord, tentWord)) } ?: stringResource(R.string.rooms_assign)
    PickPeopleSheet(
        title, stringResource(R.string.participants_search), items,
        confirmLabel = { n -> pluralStringResource(R.plurals.rooms_assign_n, n.coerceAtLeast(1), n) },
        onConfirm = { picked ->
            val id = roomId ?: return@PickPeopleSheet
            vm.assignToRoom(id, picked.filter { it.startsWith("t:") }.map { it.drop(2) }, picked.filter { it.startsWith("p:") }.map { it.drop(2) }, onDismiss)
        },
        onDismiss = onDismiss, emptyText = stringResource(R.string.rooms_nobody_open),
        loading = open == null || (open is ApiResult.Failure), busy = busy, enabledExtra = roomId != null,
        header = {
            if (preselected == null) {
                Text(stringResource(R.string.rooms_pick_room), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                PillChoice(stringResource(R.string.rooms_pick_room), rooms.map { it.id to PlanOverviewRules.roomTitle(it, roomWord, tentWord) }, roomId, onPick = { roomId = it })
            }
            if (open is ApiResult.Failure) Text(stringResource(R.string.task_error), color = MaterialTheme.colorScheme.error)
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RoomEditorSheet(initial: Room?, onSave: (String, RoomKind, Int, String) -> Unit, onDelete: (() -> Unit)?, onDismiss: () -> Unit) {
    var name by remember { mutableStateOf(initial?.name.orEmpty()) }
    var kind by remember { mutableStateOf(initial?.kind ?: RoomKind.ROOM) }
    var seats by remember { mutableStateOf(initial?.seats?.toString().orEmpty()) }
    var note by remember { mutableStateOf(initial?.note.orEmpty()) }
    var showErrors by remember { mutableStateOf(false) }
    val seatCount = seats.trim().toIntOrNull()
    val seatsValid = seatCount != null && seatCount in 1..1000
    CeviSheet(
        onDismiss, stringResource(if (initial == null) R.string.rooms_add else R.string.rooms_edit),
        footer = {
            PrimaryButton(stringResource(R.string.save), { if (name.isBlank() || !seatsValid) showErrors = true else onSave(name, kind, seatCount!!, note) }, Modifier.fillMaxWidth())
            onDelete?.let { TextActionButton(stringResource(R.string.rooms_delete), it, Modifier.fillMaxWidth()) }
            TextActionButton(stringResource(R.string.cancel), onDismiss, Modifier.fillMaxWidth())
        },
    ) {
        LabeledTextField(
            stringResource(R.string.rooms_field_name), name, { name = it }, 100, Modifier.fillMaxWidth(),
            hint = if (showErrors && name.isBlank()) stringResource(R.string.error_field_required) else null,
        )
        PillChoice(
            stringResource(R.string.group_rooms_kind), listOf("room" to stringResource(R.string.rooms_kind_room), "tent" to stringResource(R.string.rooms_kind_tent)),
            if (kind == RoomKind.TENT) "tent" else "room", onPick = { kind = if (it == "tent") RoomKind.TENT else RoomKind.ROOM },
        )
        LabeledTextField(
            stringResource(R.string.rooms_field_seats), seats, { seats = it.filter(Char::isDigit) }, 4, Modifier.fillMaxWidth(),
            keyboardType = androidx.compose.ui.text.input.KeyboardType.Number,
            hint = if (showErrors && !seatsValid) stringResource(R.string.error_seats) else null,
        )
        LabeledTextField(stringResource(R.string.rooms_field_note), note, { note = it }, 500, Modifier.fillMaxWidth(), minLines = 2)
    }
}
