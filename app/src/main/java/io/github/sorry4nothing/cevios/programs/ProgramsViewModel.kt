package io.github.sorry4nothing.cevios.programs

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.contacts.ContactList
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.Background
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * Zustand beim Speichern einer Antwort («ja» oder «nein»). `sentAt` merkt sich pro Kind (ID) oder für die eigene
 * Anmeldung ([LEADER_KEY]) die Uhrzeit des letzten Sendens: «Gesendet 12:10».
 */
data class RsvpState(
    val running: Boolean = false,
    val error: ApiError? = null,
    val sentAt: Map<String, String> = emptyMap(),
    /** Was gerade gespeichert wird: Schlüssel (Kind oder [LEADER_KEY]) und die gewählte Antwort. */
    val pendingKey: String? = null,
    val pendingAttending: Boolean? = null,
    /** Für wen die Zusage nicht ankam (Kind oder [LEADER_KEY]), damit die Meldung den Namen nennt. */
    val failedKey: String? = null,
)

const val LEADER_KEY = "leitung"

private val TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm")

/** `null` heisst: wird geladen. Die Daten bleiben nur im Arbeitsspeicher. */
class ProgramsViewModel(
    private val api: ProgramsApi,
    /** Das Konto eines Kindes sieht keine Kontakte (P2-K): Es fragt auch nicht danach. */
    private val child: Boolean = false,
    private val onAnswered: () -> Unit = {},
) : ViewModel() {
    private val _list = MutableStateFlow<ApiResult<ProgramList>?>(null)
    val list: StateFlow<ApiResult<ProgramList>?> = _list.asStateFlow()

    /** Wahr, solange die Liste per Herunterziehen neu lädt; sie bleibt dabei sichtbar. */
    /**
     * Wann der Stand der Liste ist, wenn das Netz beim Neuladen fehlte und die App den letzten Stand der Sitzung zeigt; sonst `null`.
     * Der Stand bleibt nur im Arbeitsspeicher.
     */
    private val _staleSince = MutableStateFlow<Long?>(null)
    val staleSince: StateFlow<Long?> = _staleSince.asStateFlow()

    private var listFetchedAt: Long = 0L

    private val _refreshing = MutableStateFlow(false)
    val refreshing: StateFlow<Boolean> = _refreshing.asStateFlow()

    private val _detail = MutableStateFlow<ApiResult<Program>?>(null)
    val detail: StateFlow<ApiResult<Program>?> = _detail.asStateFlow()

    private val _rsvp = MutableStateFlow(RsvpState())
    val rsvp: StateFlow<RsvpState> = _rsvp.asStateFlow()

    private val _contacts = MutableStateFlow<ApiResult<ContactList>?>(null)
    val contacts: StateFlow<ApiResult<ContactList>?> = _contacts.asStateFlow()

    private val _registrations = MutableStateFlow<ApiResult<Registrations>?>(null)
    val registrations: StateFlow<ApiResult<Registrations>?> = _registrations.asStateFlow()

    /** Für die Rechte bei den Anmeldungen (Abteilungsleitung, Entwickler, Stufenleitung, Leitung); `null`, solange es lädt. */
    private val _profile = MutableStateFlow<ApiResult<Profile>?>(null)
    val profile: StateFlow<ApiResult<Profile>?> = _profile.asStateFlow()

    private var detailJob: Job? = null
    private var openedId: String? = null

    init {
        loadList()
        viewModelScope.launch { _profile.value = api.profile() }
    }

    fun loadList() {
        // Ein Stand, den die Person schon sieht, bleibt stehen; nur ein Fehler weicht dem Skelett.
        if (_list.value !is ApiResult.Ok) _list.value = null
        fetchList()
    }

    fun refreshList() {
        if (_refreshing.value) return
        _refreshing.value = true
        fetchList()
    }

    private fun fetchList() {
        viewModelScope.launch {
            val today = LocalDate.now(SWISS_ZONE)
            val result = api.list(today, today.plusMonths(WINDOW_MONTHS))
            val previous = _list.value
            if (result is ApiResult.Failure && result.error == io.github.sorry4nothing.cevios.net.ApiError.NETWORK && previous is ApiResult.Ok) {
                _staleSince.value = listFetchedAt
            } else {
                _staleSince.value = null
                if (result is ApiResult.Ok) listFetchedAt = System.currentTimeMillis()
                _list.value = result
            }
            _refreshing.value = false
        }
    }

    /** Liest die Zahlen der Anmeldungen still (für die Zeile unter «Wer kommt?» im Detail); ein Fehler lässt den Stand, wie er ist. */
    fun refreshRegistrations(programId: String) {
        viewModelScope.launch(Background()) {
            val result = api.registrations(programId)
            if (result is ApiResult.Ok) _registrations.value = result
        }
    }

    /** Lädt die Übersicht der Anmeldungen neu; bis die Antwort da ist, zeigt der Bildschirm das Laden. */
    fun loadRegistrations(programId: String) {
        _registrations.value = null
        viewModelScope.launch { _registrations.value = api.registrations(programId) }
    }

    /**
     * Liest Programm und Kontakte im Takt still neu: Es gibt keinen Ladezustand, ein Fehler lässt den alten Stand stehen, und
     * während eine Antwort gespeichert wird, bleibt der Stand, den die Person gerade bestätigt.
     */
    fun refreshDetail() {
        val id = openedId ?: return
        viewModelScope.launch(Background()) {
            val program = api.read(id)
            val contacts = if (child) null else api.contacts(id)
            if (openedId != id || _rsvp.value.running) return@launch
            if (program is ApiResult.Ok) _detail.value = program
            if (contacts is ApiResult.Ok) _contacts.value = contacts
        }
    }

    /** Die Kalenderdatei des Termins; `null`, wenn der Server sie nicht liefert (Netz, 404): Dann bleibt der Weg über den Kalender des Geräts. */
    suspend fun calendarFile(id: String): ByteArray? = (api.calendarFile(id) as? ApiResult.Ok)?.value

    /** Schliesst die Meldung zu einer nicht gesendeten Zusage. */
    fun dismissRsvpError() {
        if (!_rsvp.value.running) _rsvp.value = _rsvp.value.copy(error = null, failedKey = null)
    }

    fun loadDetail(id: String) {
        detailJob?.cancel()
        openedId = id
        _registrations.value = null
        _detail.value = null
        _rsvp.value = RsvpState()
        _contacts.value = null
        detailJob = viewModelScope.launch { _detail.value = api.read(id) }
        // Die Kontakte stören das Programm nicht: Ein Fehler dort zeigt nur keinen Abschnitt.
        if (child) return
        viewModelScope.launch {
            val result = api.contacts(id)
            if (openedId == id) _contacts.value = result
        }
    }

    fun rsvpChild(programId: String, childId: String, attending: Boolean) =
        save(programId, childId, attending) { api.setAttendance(programId, childId, attending) }

    fun rsvpLeader(programId: String, attending: Boolean) =
        save(programId, LEADER_KEY, attending) { api.setLeaderRsvp(programId, attending) }

    /**
     * Speichert und liest das Programm danach neu: Der Server ist die einzige Wahrheit über den Stand. Bei einem Fehler
     * bleibt der alte Stand sichtbar, die Pillen springen also zurück.
     */
    private fun save(programId: String, key: String, attending: Boolean, block: suspend () -> ApiResult<Unit>) {
        if (_rsvp.value.running) return
        val existing = _rsvp.value.sentAt
        _rsvp.value = RsvpState(running = true, sentAt = existing, pendingKey = key, pendingAttending = attending)
        viewModelScope.launch {
            when (val result = block()) {
                is ApiResult.Failure -> _rsvp.value = RsvpState(error = result.error, sentAt = existing, failedKey = key)
                is ApiResult.Ok -> {
                    _rsvp.value = RsvpState(sentAt = existing + (key to TIME_FORMAT.format(LocalTime.now(SWISS_ZONE))))
                    onAnswered()
                    // Die Liste zeigt die Zusagen als Chips: Sie liest still neu, damit sie nicht veralten (F-22).
                    fetchList()
                    val fresh = api.read(programId)
                    if (openedId == programId) _detail.value = fresh
                    // Wer mit «nein» absagt, fehlt in den Kontakten: Antwortet eine SL, ändert sich die Karte sofort.
                    if (key == LEADER_KEY) {
                        val contacts = api.contacts(programId)
                        if (openedId == programId) _contacts.value = contacts
                    }
                }
            }
        }
    }

    private companion object {
        const val WINDOW_MONTHS = 6L
    }
}
