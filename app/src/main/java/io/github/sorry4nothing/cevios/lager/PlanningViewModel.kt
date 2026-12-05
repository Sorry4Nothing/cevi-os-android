package io.github.sorry4nothing.cevios.lager

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.Background
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonNull
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put

/** Ein Hinweis nach einer Aktion (kein Rückgängig: Der Server bietet dafür keine Route). */
enum class PlanNotice { SWAP_ACCEPTED, SWAP_DECLINED, SWAP_REQUESTED, SWAP_WITHDRAWN, SWAP_REVERTED, COUNT_RESET, MIX_APPLIED, SUGGESTION_APPLIED, IMPORTED }

/** Ein Hinweis mit «Rückgängig» nach einer Aktion, die sich umkehren lässt (aus dem Zimmer genommen, «Nicht dabei»). */
class PlanUndo(val kind: Kind, val name: String, val place: String?, val undo: () -> Unit) {
    enum class Kind { TAKEN_OUT, EXCLUDED }
}

/** Wer in keinem Zimmer liegt, mit der Angabe, ob es Team ist (Board B6-02.3: eine Liste für beide). */
class OpenEntry(val person: OpenPerson, val team: Boolean)

/**
 * Die Einteilung eines Lagers: Teilnehmende, Zimmer, Fahrten, Gruppen, Schichtplan, Diensttausch und Abzählliste. Der Stand kommt vom
 * Server (nur im Arbeitsspeicher). Der Server nimmt diese Objekte nicht über die Warteschlange an: Jede Änderung geht direkt hinaus,
 * ein Konflikt erscheint über [writer] im Konfliktbildschirm, ein anderer Fehler als Banner mit «Nochmals versuchen».
 */
class PlanningViewModel(
    private val api: PlanningApi,
    private val camp: CampViewModel,
    private val texts: CommsTexts,
    /** Die ID der eigenen Person (für «deine Dienste» und «meine Anfragen»). */
    val selfId: String,
) : ViewModel() {
    private val openCamp = MutableStateFlow<String?>(null)
    private val campId: String? get() = openCamp.value

    val writer = DirectWriter(viewModelScope) { texts.fieldLabels() }

    /** Die Rechte der Rolle im offenen Lager; die Oberfläche setzt sie. */
    var rights: PlanRights = PlanRights.of(NO_PERMISSIONS)

    private val _participants = MutableStateFlow<ApiResult<List<Participant>>?>(null)
    val participants: StateFlow<ApiResult<List<Participant>>?> = _participants.asStateFlow()

    private val _rooms = MutableStateFlow<ApiResult<RoomList>?>(null)
    val rooms: StateFlow<ApiResult<RoomList>?> = _rooms.asStateFlow()

    private val _openPeople = MutableStateFlow<ApiResult<List<OpenPerson>>?>(null)
    val openPeople: StateFlow<ApiResult<List<OpenPerson>>?> = _openPeople.asStateFlow()

    private val _trips = MutableStateFlow<ApiResult<List<Trip>>?>(null)
    val trips: StateFlow<ApiResult<List<Trip>>?> = _trips.asStateFlow()

    private val _withoutTrip = MutableStateFlow<Map<TripDirection, List<TripCandidate>>>(emptyMap())

    /** Personen ohne Fahrt je Richtung; leer für das Team (der Server lässt es nicht zu). */
    val withoutTrip: StateFlow<Map<TripDirection, List<TripCandidate>>> = _withoutTrip.asStateFlow()

    private val _groups = MutableStateFlow<ApiResult<GroupList>?>(null)
    val groups: StateFlow<ApiResult<GroupList>?> = _groups.asStateFlow()

    private val _mix = MutableStateFlow<MixResult?>(null)

    /** Die Vorschau der gemischten Einteilung, solange die Person sie ansieht. */
    val mix: StateFlow<MixResult?> = _mix.asStateFlow()

    private val _plan = MutableStateFlow<ApiResult<ShiftPlan>?>(null)
    val plan: StateFlow<ApiResult<ShiftPlan>?> = _plan.asStateFlow()

    private val _schedule = MutableStateFlow<ApiResult<Schedule>?>(null)
    val schedule: StateFlow<ApiResult<Schedule>?> = _schedule.asStateFlow()

    private val _suggestion = MutableStateFlow<ShiftSuggestion?>(null)

    /** Der Vorschlag für die leeren Dienste, solange die Person ihn ansieht. */
    val suggestion: StateFlow<ShiftSuggestion?> = _suggestion.asStateFlow()

    private val _swaps = MutableStateFlow<ApiResult<List<Swap>>?>(null)
    val swaps: StateFlow<ApiResult<List<Swap>>?> = _swaps.asStateFlow()

    /** Wer in der Abzählliste steht (vom Server, nur Lesen). */
    private val _count = MutableStateFlow<ApiResult<CountPage>?>(null)

    /** Die eigenen Haken: nur IDs, nur auf diesem Gerät (siehe [CountStore]), nie beim Server. */
    private val _checked = MutableStateFlow<Set<String>>(emptySet())
    private val store = CountStore(api.cache)

    /** Die Liste mit den eigenen Haken; «x von y» zählt über die ganze Liste. */
    val count: StateFlow<ApiResult<CountPage>?> =
        combine(_count, _checked) { list, checked -> if (list is ApiResult.Ok) ApiResult.Ok(CountRules.page(list.value.entries, checked)) else list }
            .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val _selection = MutableStateFlow(CountSelection())
    val selection: StateFlow<CountSelection> = _selection.asStateFlow()

    private val _importPreview = MutableStateFlow<ImportResult?>(null)
    val importPreview: StateFlow<ImportResult?> = _importPreview.asStateFlow()

    private val _notice = MutableStateFlow<PlanNotice?>(null)
    val notice: StateFlow<PlanNotice?> = _notice.asStateFlow()

    private val _undo = MutableStateFlow<PlanUndo?>(null)

    /** Der Hinweis mit «Rückgängig»; er bleibt, bis die Person ihn schliesst oder ein neuer ihn ersetzt. */
    val undo: StateFlow<PlanUndo?> = _undo.asStateFlow()

    private val _openAll = MutableStateFlow<ApiResult<List<OpenEntry>>?>(null)
    val openAll: StateFlow<ApiResult<List<OpenEntry>>?> = _openAll.asStateFlow()

    private val _busy = MutableStateFlow(false)

    /** Wahr, solange eine Aktion läuft (Knöpfe zeigen den Ladekreis). */
    val busy: StateFlow<Boolean> = _busy.asStateFlow()

    private val _people = MutableStateFlow<List<RessortPerson>>(emptyList())

    /** Die bekannten Konten des Lagers für Auswahlen (es gibt keine Route mit allen Mitgliedern). */
    val people: StateFlow<List<RessortPerson>> = _people.asStateFlow()
    private var extraPeople: List<RessortPerson> = emptyList()

    private val _members = MutableStateFlow<List<RessortPerson>?>(null)

    /** Die Mitglieder des Lagers vom Server; solange sie fehlen (kein Recht, Fehler), gelten die bekannten Personen. */
    val members: StateFlow<List<RessortPerson>?> = _members.asStateFlow()

    init {
        viewModelScope.launch { camp.changes.collect(::onChange) }
    }

    fun open(id: String) {
        if (openCamp.value == id) return
        reset()
        openCamp.value = id
        _checked.value = store.load(id)
    }

    fun close() {
        reset()
        openCamp.value = null
    }

    private fun reset() {
        _participants.value = null; _rooms.value = null; _openPeople.value = null; _trips.value = null; _withoutTrip.value = emptyMap()
        _groups.value = null; _mix.value = null; _plan.value = null; _schedule.value = null; _suggestion.value = null; _swaps.value = null
        _count.value = null; _checked.value = emptySet(); _selection.value = CountSelection(); _importPreview.value = null; _notice.value = null; _busy.value = false
        _people.value = emptyList(); _members.value = null; _undo.value = null; _openAll.value = null
        writer.clear()
    }

    /** Personen, die andere Module schon kennen (Aufgaben, Höck-Modus); sie ergänzen die Auswahl. */
    fun setExtraPeople(list: List<RessortPerson>) {
        if (list == extraPeople) return
        extraPeople = list
        recomputePeople()
    }

    /** Lädt die Mitglieder für die Personenauswahl. Ein Fehler lässt die bekannten Personen stehen; es wird nichts geloggt. */
    fun loadMembers() {
        val id = campId ?: return
        viewModelScope.launch(Background()) {
            val result = api.members(id)
            if (campId != id) return@launch
            if (result is ApiResult.Ok) {
                _members.value = result.value.members.map { RessortPerson(it.personId, it.name) }
                recomputePeople()
            }
        }
    }

    private fun recomputePeople() {
        _members.value?.let { _people.value = it; return }
        _people.value = PlanRules.knownPeople(
            (_plan.value as? ApiResult.Ok)?.value, (_groups.value as? ApiResult.Ok)?.value, (_rooms.value as? ApiResult.Ok)?.value,
            (_trips.value as? ApiResult.Ok)?.value, extraPeople,
        )
    }

    private fun onChange(change: CampChange) {
        if (campId == null) return
        // Gelöschte Teilnehmende (Kinder) verschwinden sofort aus der Liste; Zimmer, Fahrten und Gruppen laden darauf neu.
        change.deletedIds.takeIf { it.isNotEmpty() }?.let { gone -> _participants.update { it.withoutIds(gone) { p -> p.id } } }
        if (change.reload && _members.value != null) loadMembers()
        fun touches(vararg prefixes: String) = change.reload || CampChange.QUEUE_SENT in change.types || change.types.any { t -> prefixes.any { t.startsWith(it) } }
        if (touches("teilnehmer") && _participants.value != null) loadParticipants(silent = true)
        if (touches("zimmer", "teilnehmer") && _rooms.value != null) loadRooms(silent = true)
        if (touches("fahrt", "teilnehmer") && _trips.value != null) loadTrips(silent = true)
        if (touches("gruppe", "teilnehmer") && _groups.value != null) loadGroups(silent = true)
        if (touches("dienst", "schicht") && _plan.value != null) loadPlan(silent = true)
        if (touches("diensttausch", "schicht") && _swaps.value != null) loadSwaps(silent = true)
        // Wer in der Liste steht, ändert sich mit den Teilnehmenden und Gruppen; die Haken anderer gehen uns nichts an.
        if (touches("teilnehmer", "gruppe") && _count.value != null) loadCount(silent = true)
    }

    /**
     * Lädt, was die Übersicht «Einteilung» (E0) braucht: Teilnehmende, Zimmer, Fahrten, Gruppen, Schichtplan und Diensttausch, je nach
     * Recht. Wo schon ein Stand da ist, lädt es still nach (kein Aufblitzen des Skeletts); `force` (Nochmals versuchen) lädt neu.
     */
    fun loadOverview(areas: Set<PlanArea>, force: Boolean = false) {
        fun quiet(loaded: Any?) = !force && loaded != null
        if (PlanArea.PARTICIPANTS in areas) loadParticipants(silent = quiet(_participants.value))
        if (PlanArea.ROOMS in areas) loadRooms(silent = quiet(_rooms.value))
        if (PlanArea.TRIPS in areas) loadTrips(silent = quiet(_trips.value))
        if (PlanArea.GROUPS in areas) loadGroups(silent = quiet(_groups.value))
        if (PlanArea.SHIFTS in areas) loadPlan(silent = quiet(_plan.value))
        if (PlanArea.SWAPS in areas) loadSwaps(silent = quiet(_swaps.value))
    }

    fun dismissNotice() {
        _notice.value = null
        _undo.value = null
    }

    /** `current` fragt, ob die Antwort noch zur Anfrage passt (zum Beispiel der Filter der Abzählliste); sonst fällt sie weg. */
    private fun <T> launchLoad(
        target: MutableStateFlow<ApiResult<T>?>, silent: Boolean, fetch: suspend (String) -> ApiResult<T>,
        after: () -> Unit = {}, current: () -> Boolean = { true },
    ) {
        val id = campId ?: return
        viewModelScope.launch(Background()) {
            if (!silent) target.value = null
            val result = fetch(id)
            if (campId != id || !current()) return@launch
            if (replacesState(result, silent, target.value != null)) target.value = result
            after()
        }
    }

    /** Sendet eine Änderung ohne Version (Zuordnung, Besetzung, Haken, Anlegen) und zeigt einen Fehler mit «Nochmals versuchen». */
    private fun <T> send(retry: () -> Unit, call: suspend (String) -> ApiResult<T>, check: (() -> Unit)? = null, onOk: (T) -> Unit = {}) {
        val id = campId ?: return
        writer.dismissError()
        _busy.value = true
        viewModelScope.launch {
            val result = call(id)
            _busy.value = false
            // Das Lager ist unterdessen zu oder gewechselt: Weder Fehler noch Folgeaktion gehören noch zu dieser Ansicht.
            if (campId != id) return@launch
            when (result) {
                is ApiResult.Ok -> onOk(result.value)
                // Anlegen ohne `Idempotency-Key`: nach einem Netzfehler «Prüfen» statt «Nochmals versuchen» (siehe `failCreate`).
                is ApiResult.Failure -> if (check != null) writer.failCreate(result, retry, check) else writer.fail(result, retry)
            }
        }
    }

    /** Ändert eine Zeile mit Version; ein Konflikt erscheint im Konfliktbildschirm. */
    private fun <T> submit(summary: String, fields: Map<String, JsonElement>, version: Long, call: suspend (String, JsonObject) -> ApiResult<T>, onCurrent: () -> Unit, onOk: (T) -> Unit = {}) {
        val id = campId ?: return
        writer.submit(summary, fields, version, call = { v -> call(id, JsonObject(mapOf("version" to JsonPrimitive(v)) + fields)) }, onCurrent = onCurrent, onOk = onOk)
    }

    /** Löscht eine Zeile mit Version. */
    private fun <T> remove(version: Long, call: suspend (String, Long) -> ApiResult<T>, onCurrent: () -> Unit, onOk: () -> Unit = {}) {
        val id = campId ?: return
        writer.submit("", emptyMap(), version, call = { v -> call(id, v) }, onCurrent = onCurrent) { onOk() }
    }

    // ---- Teilnehmende ----

    fun loadParticipants(silent: Boolean = false): Unit = launchLoad(_participants, silent, api::participants)

    fun createParticipant(first: String, last: String, stage: String, cevi: String, onDone: () -> Unit = {}) {
        send({ createParticipant(first, last, stage, cevi, onDone) }, {
            api.createParticipant(it, buildJsonObject {
                put("vorname", first.trim()); put("nachname", last.trim())
                stage.takeIf { s -> s.isNotBlank() }?.let { s -> put("stufe", s.trim()) }
                cevi.takeIf { s -> s.isNotBlank() }?.let { s -> put("ceviName", s.trim()) }
            })
        }, check = { loadParticipants(silent = true) }) { loadParticipants(silent = true); onDone() }
    }

    fun changeParticipant(participant: Participant, fields: Map<String, JsonElement>, summary: String, onDone: () -> Unit = {}): Unit =
        submit(summary, fields, participant.version, { id, body -> api.changeParticipant(id, participant.id, body) }, { loadParticipants() }) { loadParticipants(silent = true); onDone() }

    fun deleteParticipant(participant: Participant, onDone: () -> Unit = {}): Unit =
        remove(participant.version, { id, v -> api.deleteParticipant(id, participant.copy(version = v)) }, { loadParticipants() }) { loadParticipants(silent = true); onDone() }

    /** «Nicht dabei» oder wieder dabei; der Server nimmt Abgewählte aus ihrer Gruppe. */
    fun setExcluded(ids: List<String>, excluded: Boolean, name: String? = null) {
        send({ setExcluded(ids, excluded, name) }, { api.setExcluded(it, ids, excluded) }) {
            loadParticipants(silent = true); loadGroups(silent = true)
            // «Nicht dabei» nimmt die Person aus ihrer Gruppe; das Rückgängig bringt sie nur zurück zu «dabei», nicht in die Gruppe.
            _undo.value = if (excluded && name != null) PlanUndo(PlanUndo.Kind.EXCLUDED, name, null) { setExcluded(ids, false) } else null
        }
    }

    fun previewImport(text: String): Unit = send({ previewImport(text) }, { api.importParticipants(it, text, apply = false) }) { _importPreview.value = it }

    fun applyImport(text: String, onDone: () -> Unit): Unit =
        send({ applyImport(text, onDone) }, { api.importParticipants(it, text, apply = true) }, check = { loadParticipants(silent = true) }) {
            _importPreview.value = null
            _notice.value = PlanNotice.IMPORTED
            loadParticipants(silent = true)
            onDone()
        }

    fun clearImport() {
        _importPreview.value = null
    }

    // ---- Zimmer und Zelte ----

    fun loadRooms(silent: Boolean = false): Unit = launchLoad(_rooms, silent, api::rooms, ::recomputePeople)

    /** Lädt die Personen, die noch in keinem Zimmer liegen (nur Rollen mit dem Recht zu ändern). */
    fun loadOpenPeople(team: Boolean): Unit = launchLoad(_openPeople, false, { api.openPeople(it, team) })

    fun clearOpenPeople() {
        _openPeople.value = null
    }

    fun createRoom(name: String, kind: RoomKind, seats: Int, note: String, onDone: () -> Unit = {}): Unit =
        send({ createRoom(name, kind, seats, note, onDone) }, {
            api.createRoom(it, buildJsonObject {
                put("name", name.trim()); put("art", kind.wire); put("plaetze", seats)
                note.takeIf { s -> s.isNotBlank() }?.let { s -> put("notiz", s.trim()) }
            })
        }, check = { loadRooms(silent = true) }) { loadRooms(silent = true); onDone() }

    fun changeRoom(room: Room, fields: Map<String, JsonElement>, summary: String, onDone: () -> Unit = {}): Unit =
        submit(summary, fields, room.version, { id, body -> api.changeRoom(id, room.id, body) }, { loadRooms() }) { loadRooms(silent = true); onDone() }

    fun deleteRoom(room: Room, onDone: () -> Unit = {}): Unit =
        remove(room.version, { id, v -> api.deleteRoom(id, room.copy(version = v)) }, { loadRooms() }) { loadRooms(silent = true); onDone() }

    fun assignToRoom(roomId: String, participantIds: List<String>, personIds: List<String>, onDone: () -> Unit = {}): Unit =
        send({ assignToRoom(roomId, participantIds, personIds, onDone) }, { api.assignToRoom(it, roomId, participantIds, personIds) }) { loadRooms(silent = true); onDone() }

    fun removeFromRoom(roomId: String, member: RoomMember, roomName: String? = null): Unit =
        send({ removeFromRoom(roomId, member, roomName) }, { api.removeFromRoom(it, roomId, ids(member, true), ids(member, false)) }) {
            loadRooms(silent = true)
            _undo.value = roomName?.let { place ->
                PlanUndo(PlanUndo.Kind.TAKEN_OUT, member.name, place) { assignToRoom(roomId, ids(member, true), ids(member, false)) }
            }
        }

    /** Wer in keinem Zimmer liegt, Teilnehmende und Team in einer Liste (die Seiten sind Lesen und brauchen das Recht zu ändern). */
    fun loadOpenAll() {
        val id = campId ?: return
        _openAll.value = null
        viewModelScope.launch(Background()) {
            val children = async { api.openPeople(id, team = false) }
            val team = async { api.openPeople(id, team = true) }
            val a = children.await()
            val b = team.await()
            if (campId != id) return@launch
            _openAll.value = when {
                a is ApiResult.Failure -> a
                b is ApiResult.Failure -> b
                else -> ApiResult.Ok((a as ApiResult.Ok).value.map { OpenEntry(it, false) } + (b as ApiResult.Ok).value.map { OpenEntry(it, true) })
            }
        }
    }

    fun clearOpenAll() {
        _openAll.value = null
    }

    /**
     * Verschiebt eine Person in ein anderes Zimmer: erst heraus, dann hinein (der Server lässt niemanden in zwei Zimmern liegen).
     * Scheitert das Hinein, wiederholt «Nochmals versuchen» nur noch das Hinein; die Liste lädt neu und zeigt, wo die Person liegt.
     */
    fun moveToRoom(fromId: String, toId: String, member: RoomMember, removed: Boolean = false) {
        var gone = removed
        send({ moveToRoom(fromId, toId, member, gone) }, { id ->
            moveInTwoSteps(
                gone,
                { api.removeFromRoom(id, fromId, ids(member, true), ids(member, false)) },
                { api.assignToRoom(id, toId, ids(member, true), ids(member, false)) },
                { gone = true },
            ).also { if (it is ApiResult.Failure && gone) loadRooms(silent = true) }
        }) { loadRooms(silent = true) }
    }

    private fun ids(member: RoomMember, participants: Boolean): List<String> = if (member.isParticipant == participants) listOf(member.id) else emptyList()

    // ---- Fahrten ----

    fun loadTrips(silent: Boolean = false) {
        launchLoad(_trips, silent, api::trips, ::recomputePeople)
        if (rights.seeAll) loadWithoutTrip()
    }

    private fun loadWithoutTrip() {
        val id = campId ?: return
        viewModelScope.launch(Background()) {
            val map = buildMap {
                TripDirection.entries.forEach { d -> (api.withoutTrip(id, d) as? ApiResult.Ok)?.let { put(d, it.value) } }
            }
            if (campId == id) _withoutTrip.value = map
        }
    }

    fun createTrip(body: JsonObject, onDone: () -> Unit = {}): Unit =
        send({ createTrip(body, onDone) }, { api.createTrip(it, body) }, check = { loadTrips(silent = true) }) { loadTrips(silent = true); onDone() }

    fun changeTrip(trip: Trip, fields: Map<String, JsonElement>, summary: String, onDone: () -> Unit = {}): Unit =
        submit(summary, fields, trip.version, { id, body -> api.changeTrip(id, trip.id, body) }, { loadTrips() }) { loadTrips(silent = true); onDone() }

    fun deleteTrip(trip: Trip, onDone: () -> Unit = {}): Unit =
        remove(trip.version, { id, v -> api.deleteTrip(id, trip.copy(version = v)) }, { loadTrips() }) { loadTrips(silent = true); onDone() }

    fun addPassengers(trip: Trip, candidates: List<TripCandidate>, onDone: () -> Unit = {}): Unit =
        send({ addPassengers(trip, candidates, onDone) }, { id ->
            var last: ApiResult<TripPassengerAdded> = ApiResult.Ok(TripPassengerAdded("", 0))
            for (candidate in candidates) {
                last = api.addPassenger(id, trip.id, candidate)
                if (last is ApiResult.Failure) break
            }
            last
        }, check = { loadTrips(silent = true) }) { loadTrips(silent = true); onDone() }

    fun removePassenger(trip: Trip, passenger: TripPerson, tripName: String? = null): Unit =
        remove(passenger.version, { id, v -> api.removePassenger(id, trip.id, passenger.copy(version = v)) }, { loadTrips() }) {
            loadTrips(silent = true)
            _undo.value = tripName?.let { place ->
                PlanUndo(PlanUndo.Kind.TAKEN_OUT, passenger.name, place) { addPassengers(trip, listOf(TripCandidate(passenger.personId, passenger.teilnehmerId, passenger.name, passenger.stage))) }
            }
        }

    /**
     * Verschiebt eine mitfahrende Person in eine andere Fahrt derselben Richtung (erst heraus, dann hinein). Scheitert das Hinein,
     * wiederholt «Nochmals versuchen» nur noch das Hinein (die alte Zeile gibt es nicht mehr); die Liste lädt neu.
     */
    fun movePassenger(from: Trip, passenger: TripPerson, to: Trip, removed: Boolean = false) {
        var gone = removed
        send({ movePassenger(from, passenger, to, gone) }, { id ->
            moveInTwoSteps(
                gone,
                { api.removePassenger(id, from.id, passenger) },
                { api.addPassenger(id, to.id, TripCandidate(passenger.personId, passenger.teilnehmerId, passenger.name, passenger.stage)) },
                { gone = true },
            ).also { if (it is ApiResult.Failure && gone) loadTrips(silent = true) }
        }) { loadTrips(silent = true) }
    }

    // ---- Gruppen ----

    fun loadGroups(silent: Boolean = false): Unit = launchLoad(_groups, silent, api::groups, ::recomputePeople)

    fun createGroup(name: String, onDone: () -> Unit = {}): Unit =
        send({ createGroup(name, onDone) }, { api.createGroup(it, name.trim()) }, check = { loadGroups(silent = true) }) { loadGroups(silent = true); onDone() }

    fun changeGroup(group: Group, fields: Map<String, JsonElement>, summary: String, onDone: () -> Unit = {}): Unit =
        submit(summary, fields, group.version, { id, body -> api.changeGroup(id, group.id, body) }, { loadGroups() }) { loadGroups(silent = true); onDone() }

    fun deleteGroup(group: Group, onDone: () -> Unit = {}): Unit =
        remove(group.version, { id, v -> api.deleteGroup(id, group.copy(version = v)) }, { loadGroups() }) { loadGroups(silent = true); onDone() }

    /** `groupId` null nimmt die Personen aus ihrer Gruppe. */
    fun assignToGroup(groupId: String?, participantIds: List<String>, personIds: List<String>, leader: Boolean, onDone: () -> Unit = {}): Unit =
        send({ assignToGroup(groupId, participantIds, personIds, leader, onDone) }, { api.assignToGroup(it, groupId, participantIds, personIds, leader) }) {
            loadGroups(silent = true)
            onDone()
        }

    fun previewMix(count: Int): Unit = send({ previewMix(count) }, { api.mixGroups(it, count, apply = false, seed = null) }) { _mix.value = it }

    /** Übernimmt die Vorschau mit demselben Startwert, damit die Einteilung der Vorschau entspricht. */
    fun applyMix(count: Int, seed: Long, onDone: () -> Unit = {}): Unit =
        send({ applyMix(count, seed, onDone) }, { api.mixGroups(it, count, apply = true, seed = seed) }) {
            _mix.value = null
            _notice.value = PlanNotice.MIX_APPLIED
            loadGroups(silent = true)
            onDone()
        }

    fun clearMix() {
        _mix.value = null
    }

    // ---- Schichtplan ----

    fun loadPlan(silent: Boolean = false) {
        launchLoad(_plan, silent, api::shiftPlan, ::recomputePeople)
        launchLoad(_schedule, silent, api::schedule)
    }

    fun createDuty(name: String, sectionId: String, minimum: Int, night: Boolean, onDone: () -> Unit = {}): Unit =
        send({ createDuty(name, sectionId, minimum, night, onDone) }, {
            api.createDuty(it, buildJsonObject {
                put("name", name.trim()); put("tagesabschnittId", sectionId); put("mindestbesetzung", minimum); put("nacht", night)
            })
        }, check = { loadPlan(silent = true) }) { loadPlan(silent = true); onDone() }

    fun changeDuty(duty: Duty, fields: Map<String, JsonElement>, summary: String, onDone: () -> Unit = {}): Unit =
        submit(summary, fields, duty.version, { id, body -> api.changeDuty(id, duty.id, body) }, { loadPlan() }) { loadPlan(silent = true); onDone() }

    fun deleteDuty(duty: Duty, onDone: () -> Unit = {}): Unit =
        remove(duty.version, { id, v -> api.deleteDuty(id, duty.copy(version = v)) }, { loadPlan() }) { loadPlan(silent = true); onDone() }

    /** Setzt die Besetzung eines Dienstes an einem Tag auf genau diese Personen. */
    fun staffDuty(dayId: String, dutyId: String, personIds: List<String>, participantIds: List<String>, onDone: () -> Unit = {}): Unit =
        send({ staffDuty(dayId, dutyId, personIds, participantIds, onDone) }, { api.staffDuty(it, dayId, dutyId, personIds, participantIds) }) { loadPlan(silent = true); onDone() }

    fun previewSuggestion(withParticipants: Boolean, onlyPresent: Boolean): Unit =
        send({ previewSuggestion(withParticipants, onlyPresent) }, { api.suggestShifts(it, apply = false, seed = null, withParticipants = withParticipants, onlyPresent = onlyPresent) }) { _suggestion.value = it }

    fun applySuggestion(seed: Long, withParticipants: Boolean, onlyPresent: Boolean, onDone: () -> Unit = {}): Unit =
        send({ applySuggestion(seed, withParticipants, onlyPresent, onDone) }, { api.suggestShifts(it, apply = true, seed = seed, withParticipants = withParticipants, onlyPresent = onlyPresent) }) {
            _suggestion.value = null
            _notice.value = PlanNotice.SUGGESTION_APPLIED
            loadPlan(silent = true)
            onDone()
        }

    fun clearSuggestion() {
        _suggestion.value = null
    }

    // ---- Diensttausch ----

    /** Die Leitung sieht alle Anfragen, alle anderen die eigenen. */
    fun loadSwaps(silent: Boolean = false): Unit = launchLoad(_swaps, silent, { if (rights.decideSwap) api.swaps(it) else api.ownSwaps(it) })

    fun requestSwap(shiftId: String, withShiftId: String?, withPersonId: String?, note: String?, onDone: () -> Unit = {}): Unit =
        send({ requestSwap(shiftId, withShiftId, withPersonId, note, onDone) }, { api.requestSwap(it, shiftId, withShiftId, withPersonId, note) }, check = { loadSwaps(silent = true) }) {
            _notice.value = PlanNotice.SWAP_REQUESTED
            loadSwaps(silent = true)
            onDone()
        }

    fun decideSwap(swap: Swap, accept: Boolean, takeOverBy: String? = null) {
        val id = campId ?: return
        writer.submit(
            "", emptyMap(), swap.version, call = { v -> api.decideSwap(id, swap, v, accept, takeOverBy) },
            onCurrent = { loadSwaps() },
        ) {
            _notice.value = if (accept) PlanNotice.SWAP_ACCEPTED else PlanNotice.SWAP_DECLINED
            loadSwaps(silent = true)
            if (accept) loadPlan(silent = true)
        }
    }

    /** «Rückgängig»: Die Anfrage ist wieder offen; war sie angenommen, stehen die Schichten wieder wie vorher. */
    fun revertSwap(swap: Swap) {
        val id = campId ?: return
        val wasAccepted = swap.status == SwapStatus.ACCEPTED
        writer.submit("", emptyMap(), swap.version, call = { v -> api.revertSwap(id, swap, v) }, onCurrent = { loadSwaps() }) {
            _notice.value = PlanNotice.SWAP_REVERTED
            loadSwaps(silent = true)
            if (wasAccepted) loadPlan(silent = true)
        }
    }

    fun withdrawSwap(swap: Swap) {
        val id = campId ?: return
        writer.submit("", emptyMap(), swap.version, call = { v -> api.withdrawSwap(id, swap, v) }, onCurrent = { loadSwaps() }) {
            _notice.value = PlanNotice.SWAP_WITHDRAWN
            loadSwaps(silent = true)
        }
    }

    // ---- Abzählliste ----

    /** Holt, wer gezählt wird, aus den gewählten Quellen (nur Lesen beim Server). Die Haken stehen nur hier auf dem Gerät. */
    fun loadCount(silent: Boolean = false) {
        val selection = _selection.value
        launchLoad(_count, silent, { id -> fetchCount(id, selection) }, current = { _selection.value == selection })
    }

    private suspend fun fetchCount(campId: String, selection: CountSelection): ApiResult<CountPage> = coroutineScope {
        val results = CountRules.queries(selection).map { q -> async { api.count(campId, q.team, q.stage, q.groupId) } }.awaitAll()
        results.filterIsInstance<ApiResult.Failure>().firstOrNull()
            ?: ApiResult.Ok(CountPage(CountRules.merge(results.mapNotNull { (it as? ApiResult.Ok)?.value }), null, 0, 0))
    }

    /** Wählt eine Quelle an oder ab; mehrere zugleich, mindestens eine bleibt. */
    fun toggleSource(source: CountSource) {
        val next = _selection.value.toggled(source)
        if (next == _selection.value) return
        _selection.value = next
        loadCount(silent = false)
    }

    /** Der Haken ist sofort da und bleibt auf diesem Gerät: kein Aufruf beim Server, nichts in der Warteschlange, kein Konflikt. */
    fun toggleCount(entry: CountEntry) {
        val id = campId ?: return
        val next = CountRules.toggle(_checked.value, entry.id)
        _checked.value = next
        store.save(id, next)
    }

    /** Nimmt nur die eigenen Haken zurück; niemand sonst merkt es. */
    fun resetCount() {
        val id = campId ?: return
        _checked.value = emptySet()
        store.save(id, emptySet())
        _notice.value = PlanNotice.COUNT_RESET
    }
}

private fun nullableString(value: String?): JsonElement = value?.takeIf { it.isNotBlank() }?.let { JsonPrimitive(it.trim()) } ?: JsonNull

/** Ein Feld mit Text für eine Änderung: leer wird zu `null` und leert das Feld beim Server. */
fun textField(value: String): JsonElement = nullableString(value)
