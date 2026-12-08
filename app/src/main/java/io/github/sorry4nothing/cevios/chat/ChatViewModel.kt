package io.github.sorry4nothing.cevios.chat

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.Background
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import kotlin.coroutines.EmptyCoroutineContext

/**
 * Zustand beim Senden einer Nachricht. `running`: Eine Nachricht ist unterwegs (Knopf mit Ladekreis, die Blase sagt «Wird gesendet»).
 * `error`: Der Server hat abgelehnt (zu viele, kein Recht); die Nachricht wurde sicher nicht gesendet. `maybeSent`: Es kam keine Antwort,
 * die Nachricht kann angekommen sein.
 */
data class SendState(val running: Boolean = false, val error: ApiError? = null, val maybeSent: Boolean = false)

/** Zustand beim Speichern der eigenen Telefonnummer. */
data class PhoneState(val running: Boolean = false, val error: ApiError? = null)

/** Zustand beim Öffnen eines Einzelchats. */
data class ActionState(val running: Boolean = false, val error: ApiError? = null)

/**
 * Ohne Antwort weiss die App nicht, ob eine Nachricht ankam: Das gilt bei fehlendem Netz und bei einer Antwort, die sich nicht lesen
 * lässt oder ein Serverfehler ist. Eine klare Absage des Servers (zu viele, kein Recht, Wartung) heisst: nicht gesendet.
 */
fun isUnsure(error: ApiError): Boolean = error == ApiError.NETWORK || error == ApiError.UNKNOWN

/** `null` heisst: wird geladen. Nachrichten und Namen bleiben nur im Arbeitsspeicher. */
class ChatViewModel(
    private val api: ChatApi,
    private val clock: () -> Long = System::currentTimeMillis,
    /** Falsch im Konto eines Kindes mit Chat «aus»: Es fragt dann nichts beim Chat an (K0). */
    enabled: Boolean = true,
) : ViewModel() {
    private val _list = MutableStateFlow<ApiResult<ChatList>?>(null)
    val list: StateFlow<ApiResult<ChatList>?> = _list.asStateFlow()

    /** Wann der Stand der Liste ist, wenn das Netz fehlt und die letzte Liste stehen bleibt; sonst `null`. */
    private val _listStale = MutableStateFlow<Long?>(null)
    val listStale: StateFlow<Long?> = _listStale.asStateFlow()
    private var listFetchedAt = 0L

    private val _unread = MutableStateFlow<Int?>(null)

    /** Die Zahl der ungelesenen Nachrichten aus `GET /chats/ungelesen`; `null`, solange sie fehlt (dann zählt die Chatliste). */
    val unread: StateFlow<Int?> = _unread.asStateFlow()

    private val _conversation = MutableStateFlow<ApiResult<Conversation>?>(null)
    val conversation: StateFlow<ApiResult<Conversation>?> = _conversation.asStateFlow()

    /** Wann der Verlauf ist, wenn das Netz fehlt und der letzte Verlauf stehen bleibt (Hinweis über dem Verlauf, F-28); sonst `null`. */
    private val _conversationStale = MutableStateFlow<Long?>(null)
    val conversationStale: StateFlow<Long?> = _conversationStale.asStateFlow()
    private var conversationFetchedAt = 0L

    private val _loadingOlder = MutableStateFlow(false)
    val loadingOlder: StateFlow<Boolean> = _loadingOlder.asStateFlow()

    private val _olderError = MutableStateFlow<ApiError?>(null)

    /** Warum die älteren Nachrichten nicht kamen; bleibt, bis die Person es schliesst oder nochmals versucht. */
    val olderError: StateFlow<ApiError?> = _olderError.asStateFlow()

    private val _send = MutableStateFlow(SendState())
    val send: StateFlow<SendState> = _send.asStateFlow()

    private val _outbox = MutableStateFlow<Map<String, Outbox>>(emptyMap())

    /** Nachrichten, die noch nicht beim Server sind, je Chat. Nur im Arbeitsspeicher der Sitzung. */
    val outbox: StateFlow<Map<String, Outbox>> = _outbox.asStateFlow()

    private val _action = MutableStateFlow(ActionState())
    val action: StateFlow<ActionState> = _action.asStateFlow()

    private val _profile = MutableStateFlow<ApiResult<Profile>?>(null)
    val profile: StateFlow<ApiResult<Profile>?> = _profile.asStateFlow()

    private val _phone = MutableStateFlow(PhoneState())
    val phone: StateFlow<PhoneState> = _phone.asStateFlow()

    private var openedId: String? = null
    private var conversationJob: Job? = null
    private val drafts = mutableMapOf<String, String>()

    /** Der angefangene Text eines Chats, nur im Arbeitsspeicher der Sitzung. */
    fun draft(chatId: String): String = drafts[chatId].orEmpty()

    fun setDraft(chatId: String, text: String) {
        if (text.isEmpty()) drafts.remove(chatId) else drafts[chatId] = text
    }

    init {
        if (enabled) {
            loadList()
            loadProfile()
        }
    }

    /** Das Profil entscheidet, welche Aktionen die App anbietet (Stufenleitung, Kinder). */
    fun loadProfile() {
        viewModelScope.launch { _profile.value = api.profile() }
    }

    fun resetPhone() {
        _phone.value = PhoneState()
    }

    /** Speichert die eigene Nummer (leer entfernt sie), liest danach das Profil neu und meldet den Erfolg. */
    fun savePhone(phone: String, onSaved: () -> Unit) {
        if (_phone.value.running) return
        _phone.value = PhoneState(running = true)
        viewModelScope.launch {
            when (val result = api.setPhone(phone.trim())) {
                is ApiResult.Failure -> _phone.value = PhoneState(error = result.error)
                is ApiResult.Ok -> {
                    _phone.value = PhoneState()
                    _profile.value = api.profile()
                    onSaved()
                }
            }
        }
    }

    /**
     * Liest die Chatliste. Mit `silent` (im Takt) bleibt die alte Liste sichtbar, bis die neue da ist, auch wenn das Lesen scheitert:
     * Fehlt das Netz, steht sie mit «Ohne Netz, Stand von …» da (Board CH1), nie ersetzt durch eine Fehlerseite.
     */
    fun loadList(silent: Boolean = false) {
        if (!silent) _list.value = null
        viewModelScope.launch(if (silent) Background() else EmptyCoroutineContext) {
            val result = api.chats()
            val previous = _list.value
            if (result is ApiResult.Failure && previous is ApiResult.Ok) {
                if (result.error == ApiError.NETWORK) _listStale.value = listFetchedAt
                return@launch
            }
            if (result is ApiResult.Ok) {
                _listStale.value = null
                listFetchedAt = clock()
                // Die Liste ist genauer als der letzte Zähler: Er gilt ab jetzt wieder von ihr.
                _unread.value = result.value.chats.sumOf { it.unread }
            }
            _list.value = result
        }
    }

    /** Liest still nur den Zähler (kleiner Aufruf statt der Liste); ein Fehler lässt den letzten Stand stehen. */
    fun refreshUnread() {
        viewModelScope.launch(Background()) { (api.unread() as? ApiResult.Ok)?.let { _unread.value = it.value.count } }
    }

    fun openChat(id: String) {
        conversationJob?.cancel()
        openedId = id
        _conversation.value = null
        _conversationStale.value = null
        _loadingOlder.value = false
        _olderError.value = null
        _send.value = SendState()
        _action.value = ActionState()
        conversationJob = viewModelScope.launch {
            val result = api.messages(id)
            if (result is ApiResult.Ok) conversationFetchedAt = clock()
            _conversation.value = result.mapConversation(Conversation())
            if (result is ApiResult.Ok) markRead(id)
        }
    }

    fun closeChat() {
        conversationJob?.cancel()
        openedId = null
        _action.value = ActionState()
    }

    /** Holt die neueste Seite und führt sie mit dem Geladenen zusammen (von Hand oder im Takt). */
    fun refresh() {
        val id = openedId ?: return
        viewModelScope.launch(Background()) {
            val result = api.messages(id)
            if (openedId != id) return@launch
            // Ein Fehler im Takt ersetzt einen guten Verlauf nicht; nur ein fehlender Verlauf zeigt den Fehler.
            val existing = (_conversation.value as? ApiResult.Ok)?.value
            if (existing != null && result is ApiResult.Failure) {
                // Ohne Netz bleibt der Verlauf stehen, mit dem Hinweis über ihm.
                if (result.error == ApiError.NETWORK) _conversationStale.value = conversationFetchedAt
                return@launch
            }
            if (result is ApiResult.Ok) {
                _conversationStale.value = null
                conversationFetchedAt = clock()
            }
            val merged = result.mapConversation(existing ?: Conversation())
            _conversation.value = merged
            // Was im offenen Chat neu eintrifft, ist sofort gesehen: Der Zähler in der Liste soll es nicht mitzählen.
            val fresh = (merged as? ApiResult.Ok)?.value
            if (existing != null && result is ApiResult.Ok && fresh != null && fresh.newFromOthers(existing.messages.firstOrNull()?.id) > 0) {
                markRead(id)
            }
        }
    }

    /** Meldet dem Server, bis wohin gelesen wurde. Ein Fehler stört das Lesen nicht, der Zähler stimmt dann etwas später. */
    private fun markRead(chatId: String) {
        viewModelScope.launch(Background()) { api.markRead(chatId) }
    }

    fun loadOlder() {
        val id = openedId ?: return
        val existing = (_conversation.value as? ApiResult.Ok)?.value ?: return
        val cursor = existing.next ?: return
        if (_loadingOlder.value) return
        _loadingOlder.value = true
        _olderError.value = null
        viewModelScope.launch(Background()) {
            val result = api.messages(id, before = cursor)
            if (openedId == id) {
                // Der Stand kann sich seit dem Start geändert haben (neue Nachrichten im Takt): Die ältere Seite hängt am aktuellen.
                val current = (_conversation.value as? ApiResult.Ok)?.value ?: existing
                when (result) {
                    is ApiResult.Ok -> _conversation.value = ApiResult.Ok(current.withOlder(result.value))
                    is ApiResult.Failure -> _olderError.value = result.error
                }
                _loadingOlder.value = false
            }
        }
    }

    fun dismissOlderError() {
        _olderError.value = null
    }

    /**
     * Sendet eine Nachricht. Sie steht sofort als eigene Blase im Verlauf («Wird gesendet …»). `onOutcome` sagt der Eingabe, ob das
     * Feld leer wird: bei angenommen und bei «ohne Antwort» (der Text steht dann in der Blase), nicht bei einer klaren Absage.
     * Die App sendet nie von selbst nochmals; der Server kennt für Chat-Nachrichten keinen `Idempotency-Key` («Route fehlt»),
     * darum bleibt die Wiederholung bei einer Blase «Nicht gesendet» ein Tipp der Person, nachdem sie den Verlauf geprüft hat.
     */
    fun send(text: String, onOutcome: (SendOutcome) -> Unit) {
        val id = openedId ?: return
        val trimmed = text.trim()
        if (_send.value.running || trimmed.isEmpty()) return
        val localId = UUID.randomUUID().toString()
        updateOutbox(id) { it.add(PendingMessage(localId, trimmed, PendingState.SENDING)) }
        transmit(id, localId, trimmed, onOutcome = onOutcome)
    }

    /** «Nochmals senden» an einer Blase «Nicht gesendet»: nur auf einen Tipp der Person. */
    fun retry(localId: String) {
        val id = openedId ?: return
        val pending = _outbox.value[id]?.find(localId) ?: return
        if (_send.value.running || pending.state != PendingState.NOT_SENT) return
        updateOutbox(id) { it.retry(localId) }
        transmit(id, localId, pending.text, retrying = true) { }
    }

    /** Wirft eine nicht gesendete Nachricht weg (der Text geht verloren; er lässt sich vorher kopieren). */
    fun discard(localId: String) {
        val id = openedId ?: return
        updateOutbox(id) { it.remove(localId) }
    }

    private fun transmit(chatId: String, localId: String, text: String, retrying: Boolean = false, onOutcome: (SendOutcome) -> Unit) {
        _send.value = SendState(running = true)
        viewModelScope.launch {
            when (val result = api.send(chatId, text)) {
                is ApiResult.Ok -> {
                    updateOutbox(chatId) { it.remove(localId) }
                    _send.value = SendState()
                    onOutcome(SendOutcome.SENT)
                    refresh()
                }
                is ApiResult.Failure ->
                    if (isUnsure(result.error)) {
                        updateOutbox(chatId) { it.mark(localId, PendingState.NOT_SENT) }
                        _send.value = SendState(maybeSent = true)
                        onOutcome(SendOutcome.UNSURE)
                    } else {
                        // Eine klare Absage: Eine neue Nachricht bleibt im Feld (keine Blase); eine Blase «Nicht gesendet» bleibt, wie sie war.
                        updateOutbox(chatId) { if (retrying) it.mark(localId, PendingState.NOT_SENT) else it.remove(localId) }
                        _send.value = SendState(error = result.error)
                        onOutcome(SendOutcome.REFUSED)
                    }
            }
        }
    }

    private fun updateOutbox(chatId: String, change: (Outbox) -> Outbox) {
        _outbox.update { all ->
            val next = change(all[chatId] ?: Outbox())
            if (next.isEmpty) all - chatId else all + (chatId to next)
        }
    }

    fun dismissSendNotice() {
        if (!_send.value.running) _send.value = SendState()
    }

    /** «Verlauf neu laden» im Hinweis «vielleicht nicht angekommen»: liest den Verlauf, die Person prüft und entscheidet selbst. */
    fun reloadHistory() {
        _send.value = SendState()
        refresh()
    }

    fun dismissAction() {
        if (!_action.value.running) _action.value = ActionState()
    }

    /**
     * Öffnet den Einzelchat der Stufe (für Stufenleitungen mit dem Elternteil) und lädt die Chatliste neu,
     * damit der Titel stimmt. `onChat` bekommt die ID des Chats.
     */
    fun openDirectChat(ageGroupId: String, parentUserId: String?, onChat: (String) -> Unit) {
        if (_action.value.running) return
        _action.value = ActionState(running = true)
        viewModelScope.launch {
            when (val result = api.directChat(ageGroupId, parentUserId)) {
                is ApiResult.Failure -> _action.value = ActionState(error = result.error)
                is ApiResult.Ok -> {
                    _action.value = ActionState()
                    // Schlägt das Lesen der Liste fehl, bleibt die alte stehen: Der Chat existiert, das Gespräch öffnet sich trotzdem.
                    (api.chats() as? ApiResult.Ok)?.let { _list.value = it }
                    onChat(result.value.id)
                }
            }
        }
    }

    private fun ApiResult<MessagePage>.mapConversation(existing: Conversation): ApiResult<Conversation> = when (this) {
        is ApiResult.Ok -> ApiResult.Ok(existing.withNewestPage(value))
        is ApiResult.Failure -> this
    }
}
