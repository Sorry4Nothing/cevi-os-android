package io.github.sorry4nothing.cevios.auth

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewModelScope
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.lager.OfflineEntry
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.Background
import io.github.sorry4nothing.cevios.security.LockState
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

private const val OFFLINE_RETRY_MS = 15_000L

/**
 * Die ViewModels (Programme, Chat) einer angemeldeten Person. Sie liegen in einem eigenen Speicher, der beim Abmelden
 * geleert wird: Die nächste Person sieht nichts von der vorherigen, auch nicht im Arbeitsspeicher.
 */
class SessionScope : ViewModelStoreOwner {
    override val viewModelStore = ViewModelStore()
}

/**
 * Der Speicher der angemeldeten Person und was nach dem Sperren mit ihm geschieht. Beim Sperren bleibt er stehen (`keepForRelock`),
 * damit Chat-Entwürfe und angefangene Formulare nach dem Entsperren noch da sind (F-62); das nächste Betreten (`enter`) nimmt ihn
 * wieder auf. In jedem anderen Fall (Abmelden, Sitzungsende, anderer Schritt) wird er geleert (`drop`).
 */
class SessionScopes {
    var current: SessionScope? = null
        private set
    private var keep = false

    /** Ob das letzte [enter] den Speicher von vor dem Sperren wieder aufgenommen hat: Dann laden die Listen vom Server neu. */
    var resumed = false
        private set

    fun keepForRelock() {
        keep = current != null
    }

    /** Der Speicher fürs Betreten der App: der bestehende nach dem Sperren, sonst ein frischer (der alte wird geleert). */
    fun enter(): SessionScope {
        val existing = current
        val reuse = keep && existing != null
        keep = false
        resumed = reuse
        if (reuse) return existing!!
        existing?.viewModelStore?.clear()
        return SessionScope().also { current = it }
    }

    /** Der Speicher endet: Die nächste Person oder der nächste Schritt sieht nichts davon. */
    fun drop() {
        keep = false
        current?.viewModelStore?.clear()
        current = null
    }
}

sealed interface AuthState {
    /** Die App fragt den Server, ob eine Sitzung besteht. */
    data object Loading : AuthState

    /** Die Person hat das Entsperren mit Fingerabdruck oder Gesicht eingeschaltet: Bis sie sich ausgewiesen hat, zeigt die App nichts. */
    data object Locked : AuthState

    /** Die Antwort kam nicht (offline, Fehler); `error` sagt warum. */
    data class Failed(
        val error: ApiError,
        val retryAfterSeconds: Int? = null,
        /** Ohne Netz, aber mit gespeichertem Lager: «Lager ohne Netz öffnen» (F-45). */
        val offline: OfflineEntry? = null,
    ) : AuthState

    /**
     * Niemand angemeldet. `expired`: Die Sitzung ist abgelaufen oder wurde beendet. `biometricChanged`: Fingerabdruck oder Gesicht
     * auf dem Gerät haben sich geändert; die Person meldet sich einmal mit dem Passwort an (Board AU7).
     */
    data class SignedOut(val expired: Boolean, val biometricChanged: Boolean = false) : AuthState

    /** Die Person hat noch ein Startpasswort und muss ein eigenes wählen. */
    data object MustChangePassword : AuthState

    /** Erster Start: Die Person nimmt die Datenschutzerklärung zur Kenntnis. */
    data class Welcome(val profile: Profile) : AuthState

    /** `resumed`: Die App kommt aus der Sperre und hat den Speicher von vorher wieder (F-62); die Listen laden neu. */
    data class SignedIn(val profile: Profile, val scope: SessionScope, val resumed: Boolean = false) : AuthState

    /**
     * Kaltstart ohne Netz mit gespeicherter Sitzung (F-45): Die App öffnet das zuletzt benutzte Lager aus dem verschlüsselten
     * Zwischenspeicher, mit dem Stand von damals. Sie fragt im Hintergrund nach dem Netz und wechselt dann in die volle App.
     */
    data class Offline(val profile: Profile, val campId: String, val scope: SessionScope) : AuthState
}

/** Zustand eines Formulars (Anmelden, Passwort, Datenschutz): läuft gerade etwas, und was ging schief. */
data class FormState(val running: Boolean = false, @StringRes val error: Int? = null, val waitSeconds: Int? = null)

/** Der Fehler einer Anfrage als Zustand eines Formulars; bei «zu viele Anfragen» mit der Wartezeit des Servers. */
internal fun failureForm(failure: ApiResult.Failure, @StringRes text: Int) =
    if (failure.error == ApiError.TOO_MANY_REQUESTS && failure.retryAfterSeconds != null) {
        FormState(error = R.string.error_too_many_wait, waitSeconds = failure.retryAfterSeconds)
    } else {
        FormState(error = text)
    }

/**
 * Wer ist angemeldet, und was muss die Person noch tun. Passwörter liegen nie hier: Die Eingabe bleibt im Bildschirm und
 * geht direkt an den Server.
 */
class AuthViewModel(
    private val api: AuthApi,
    unauthorized: Flow<Unit>,
    forbidden: Flow<Unit>,
    private val forgetSession: () -> Unit,
    private val lock: LockState,
    private val hasSession: () -> Boolean,
    /** Das Lager, das die App ohne Netz öffnen kann (verschlüsselter Zwischenspeicher); `null`: es bleibt bei der Fehlerseite. */
    private val offlineEntry: () -> OfflineEntry? = { null },
) : ViewModel() {
    private val _state = MutableStateFlow<AuthState>(AuthState.Loading)
    val state: StateFlow<AuthState> = _state.asStateFlow()

    private val _form = MutableStateFlow(FormState())
    val form: StateFlow<FormState> = _form.asStateFlow()

    /** Die Person hat gerade ihr Passwort gespeichert (Hinweis im Willkommen und im Profil). */
    private val _passwordSaved = MutableStateFlow(false)
    val passwordSaved: StateFlow<Boolean> = _passwordSaved.asStateFlow()

    /** Zustand von «Profilbild ändern» und «Profilbild entfernen» (getrennt von Abmelden und Passwort). */
    private val _imageForm = MutableStateFlow(FormState())
    val imageForm: StateFlow<FormState> = _imageForm.asStateFlow()

    /** Nach «Bild entfernen»: Das Bild von vorher steht bereit, damit «Rückgängig» es zurückbringt (nur im Arbeitsspeicher). */
    private val _imageRemoved = MutableStateFlow<ImageRemoved?>(null)
    val imageRemoved: StateFlow<ImageRemoved?> = _imageRemoved.asStateFlow()

    /**
     * Das Passwort des Logins, nur im Arbeitsspeicher und nur, bis der Pflichtwechsel durch ist: Der Server verlangt zum Ändern
     * das bisherige Passwort, und die Person hat es gerade getippt. Nie in `rememberSaveable`, Logs oder auf dem Gerät.
     */
    private var startPassword: String? = null
    private val _startPasswordKnown = MutableStateFlow(false)
    val startPasswordKnown: StateFlow<Boolean> = _startPasswordKnown.asStateFlow()

    private fun rememberStartPassword(value: String?) {
        startPassword = value
        _startPasswordKnown.value = value != null
    }

    private val _lockEnabled = MutableStateFlow(lock.enabled)

    /** Ob die App sich beim Start mit Fingerabdruck oder Gesicht entsperrt. */
    val lockEnabled: StateFlow<Boolean> = _lockEnabled.asStateFlow()

    /** Gilt ab dem Entsperren, bis der Prozess endet: Danach fragt der Start wieder. */
    private var unlocked = false

    private val scopes = SessionScopes()
    private fun sessionScope() = scopes.enter()
    private fun dropScope() = scopes.drop()

    init {
        start()
        viewModelScope.launch {
            unauthorized.collect { if (_state.value !is AuthState.SignedOut) leave(expired = true) }
        }
        viewModelScope.launch { forbidden.collect { recheckAfterForbidden() } }
    }

    fun start() {
        if (lock.enabled && !unlocked && hasSession()) {
            _state.value = AuthState.Locked
            return
        }
        _state.value = AuthState.Loading
        viewModelScope.launch { resolve() }
    }

    /**
     * Die App war eine Weile im Hintergrund: Mit eingeschaltetem Entsperren zeigt sie wieder den Sperrbildschirm. Angefangene
     * Eingaben (Chat-Entwurf, Formulare) bleiben nach dem Entsperren erhalten (F-62): Der Speicher der Sitzung bleibt, nur die
     * Daten vom Server lädt die App neu. Er endet mit Abmelden, Sitzungsende und Wechsel der Person.
     */
    fun relock() {
        if (!lock.enabled || (_state.value !is AuthState.SignedIn && _state.value !is AuthState.Offline)) return
        unlocked = false
        scopes.keepForRelock()
        _imageForm.value = FormState()
        _imageRemoved.value = null
        _form.value = FormState()
        _passwordSaved.value = false
        _state.value = AuthState.Locked
    }

    /** Die Person hat sich ausgewiesen: Jetzt fragt die App den Server. */
    fun unlock() {
        unlocked = true
        _form.value = FormState()
        start()
    }

    /** Das Entsperren hat nicht geklappt (Gerätefehler, zu viele Versuche); die App bleibt gesperrt. */
    fun unlockFailed() {
        _form.value = FormState(error = R.string.lock_failed)
    }

    /** Die Biometrie des Geräts hat sich geändert: Der Schlüssel gilt nicht mehr, die Anmeldung mit Passwort folgt. */
    fun lockInvalidated() {
        turnLockOff()
        leave(expired = false)
        _state.value = AuthState.SignedOut(expired = false, biometricChanged = true)
    }

    /** Die Person hat das Entsperren eingeschaltet (der Schlüssel ist angelegt und einmal benutzt). */
    fun lockTurnedOn() {
        _form.value = FormState()
        _lockEnabled.value = true
    }

    fun turnLockOff() {
        lock.disable()
        _lockEnabled.value = false
    }

    fun signIn(username: String, password: String) {
        if (_form.value.running) return
        _form.value = FormState(running = true)
        viewModelScope.launch {
            when (val result = api.signIn(username.trim(), password)) {
                is ApiResult.Failure -> _form.value = failureForm(result, signInErrorText(result))
                is ApiResult.Ok -> {
                    // Das Passwort ist ein Ausweis wie die Biometrie: Wer sich damit anmeldet, wird nicht gleich noch einmal gefragt.
                    unlocked = true
                    rememberStartPassword(password)
                    resolve()
                    // Wer nicht zum Pflichtwechsel kommt, braucht es nicht.
                    if (_state.value !is AuthState.MustChangePassword) rememberStartPassword(null)
                    _form.value = FormState()
                }
            }
        }
    }

    /** `current` ist `null`, wenn die App das Startpasswort schon vom Login kennt. */
    fun changePassword(current: String?, new: String) {
        if (_form.value.running) return
        val bisher = current ?: startPassword ?: return
        _form.value = FormState(running = true)
        viewModelScope.launch {
            when (val result = api.changePassword(bisher, new)) {
                is ApiResult.Failure -> if (result.error != ApiError.NOT_SIGNED_IN) {
                    // Stimmt es nicht, fragt der Bildschirm danach, statt dasselbe noch einmal zu senden.
                    if (result.code == "INVALID_PASSWORD") rememberStartPassword(null)
                    _form.value = failureForm(result, PasswordRules.errorText(result))
                }
                is ApiResult.Ok -> {
                    rememberStartPassword(null)
                    _passwordSaved.value = true
                    resolve()
                    _form.value = FormState()
                }
            }
        }
    }

    fun acceptPrivacy() {
        val welcome = _state.value as? AuthState.Welcome ?: return
        if (_form.value.running) return
        _form.value = FormState(running = true)
        viewModelScope.launch {
            when (val result = api.acceptPrivacy()) {
                is ApiResult.Failure -> if (result.error != ApiError.NOT_SIGNED_IN) _form.value = failureForm(result, result.error.text)
                is ApiResult.Ok -> {
                    _form.value = FormState()
                    _passwordSaved.value = false
                    enter(welcome.profile)
                }
            }
        }
    }

    /**
     * Lädt ein neues Profilbild hoch. `prepare` liest und verkleinert das gewählte Foto (kann dauern, läuft nicht auf dem
     * Hauptthread) und liefert `null`, wenn es sich nicht lesen lässt. Danach lädt die App das Profil neu: Die `bildUrl` hat
     * eine neue Fassung.
     */
    fun uploadImage(prepare: suspend () -> ByteArray?) {
        if (_imageForm.value.running) return
        _imageForm.value = FormState(running = true)
        _imageRemoved.value = null
        viewModelScope.launch {
            val jpeg = prepare()
            if (jpeg == null) {
                _imageForm.value = FormState(error = R.string.error_image_unreadable)
                return@launch
            }
            finishImageChange(api.uploadImage(jpeg))
        }
    }

    /**
     * Entfernt das Profilbild sofort beim Server. Vorher holt die App das Bild, damit «Rückgängig» es wieder setzen kann; geht das
     * nicht, steht der Hinweis ohne «Rückgängig».
     */
    fun removeImage() {
        if (_imageForm.value.running) return
        val path = (_state.value as? AuthState.SignedIn)?.profile?.imageUrl
        _imageRemoved.value = null
        _imageForm.value = FormState(running = true)
        viewModelScope.launch {
            val previous = path?.let { (api.currentImage(it) as? ApiResult.Ok)?.value }
            val result = api.removeImage()
            finishImageChange(result)
            if (result is ApiResult.Ok) _imageRemoved.value = ImageRemoved(previous)
        }
    }

    /** «Rückgängig» nach «Bild entfernen»: setzt das Bild von vorher wieder. */
    fun undoRemoveImage() {
        val previous = _imageRemoved.value?.previous ?: return
        uploadImage { previous }
    }

    fun closeImageNotice() {
        _imageRemoved.value = null
    }

    private suspend fun finishImageChange(result: ApiResult<Unit>) {
        when (result) {
            is ApiResult.Failure -> _imageForm.value = if (result.error == ApiError.NOT_SIGNED_IN) FormState() else failureForm(result, imageErrorText(result))
            is ApiResult.Ok -> {
                val fresh = (api.profile() as? ApiResult.Ok)?.value
                val current = _state.value
                if (fresh != null && current is AuthState.SignedIn) _state.value = current.copy(profile = fresh)
                _imageForm.value = FormState()
            }
        }
    }

    fun clearImageError() {
        _imageForm.value = FormState()
    }

    /** Beendet die Sitzung auf dem Server und leert alles auf dem Gerät. Offline geht es auch: Dann endet sie dort mit ihrem Ablauf. */
    fun signOut() {
        if (_form.value.running) return
        _form.value = FormState(running = true)
        viewModelScope.launch {
            api.signOut()
            leave(expired = false)
        }
    }

    /** Das Profil lädt neu: Danach zeigt die App, ob noch ein Schritt fehlt (Passwort, Datenschutz). */
    private suspend fun resolve() {
        when (val result = api.session()) {
            is ApiResult.Failure -> fail(result)
            is ApiResult.Ok -> {
                val session = result.value
                if (session == null) leave(expired = false)
                else if (session.user.mussPasswortAendern) { dropScope(); _state.value = AuthState.MustChangePassword }
                else loadProfile()
            }
        }
    }

    private suspend fun loadProfile() {
        when (val result = api.profile()) {
            is ApiResult.Failure -> fail(result)
            is ApiResult.Ok -> {
                val profile = result.value
                when {
                    profile.mustChangePassword -> { dropScope(); _state.value = AuthState.MustChangePassword }
                    profile.privacyReadAt == null -> { dropScope(); _state.value = AuthState.Welcome(profile) }
                    else -> enter(profile)
                }
            }
        }
    }

    /**
     * Fehlt nur das Netz und gibt es ein gespeichertes Lager, bietet die Fehlerseite «Lager ohne Netz öffnen» an (F-45, Board
     * SYS1/AU2); die App öffnet es nicht von selbst. Bei 429 trägt der Zustand die Wartezeit, damit sie sichtbar abläuft.
     */
    private fun fail(failure: ApiResult.Failure) {
        val error = failure.error
        when {
            error == ApiError.NOT_SIGNED_IN -> leave(expired = true)
            error == ApiError.NETWORK && hasSession() -> _state.value = AuthState.Failed(error, offline = offlineEntry())
            else -> _state.value = AuthState.Failed(error, failure.retryAfterSeconds)
        }
    }

    /** «Lager ohne Netz öffnen»: das zuletzt benutzte Lager aus dem verschlüsselten Zwischenspeicher. */
    fun openOfflineCamp() {
        (_state.value as? AuthState.Failed)?.offline?.let(::enterOffline)
    }

    private var retry: Job? = null

    private fun enterOffline(entry: OfflineEntry) {
        // Schon offen: Das Netz fehlt weiter, die App bleibt, wie sie ist (ein neuer Speicher der Sitzung liesse alles neu laden).
        if (_state.value is AuthState.Offline) return
        val fresh = sessionScope()
        _state.value = AuthState.Offline(entry.profile, entry.campId, fresh)
        retry?.cancel()
        // Alle 15 Sekunden still fragen, ob das Netz da ist; die Anfrage zählt nicht als Aktion der Person (kein Ladekreis über der App).
        retry = viewModelScope.launch(Background()) {
            while (_state.value is AuthState.Offline) {
                delay(OFFLINE_RETRY_MS)
                if (_state.value !is AuthState.Offline) break
                val result = api.session()
                if (result is ApiResult.Failure && result.error == ApiError.NETWORK) continue
                resolve()
            }
        }
    }

    private fun enter(profile: Profile) {
        val scope = sessionScope()
        _state.value = AuthState.SignedIn(profile, scope, scopes.resumed)
    }

    private var rechecking = false

    /**
     * Ein 403 unter `/api/v1` heisst auch «Passwortwechsel offen». Das Profil (`GET /ich`) bleibt dann erreichbar und sagt es:
     * Dann geht es zur Passwortseite, sonst bleibt es bei der Meldung der Stelle. Mehrere 403 gleichzeitig prüfen einmal.
     */
    private fun recheckAfterForbidden() {
        if (rechecking || _state.value !is AuthState.SignedIn) return
        rechecking = true
        viewModelScope.launch {
            try {
                val profile = (api.profile() as? ApiResult.Ok)?.value
                if (profile != null && profile.mustChangePassword) {
                    dropScope()
                    _state.value = AuthState.MustChangePassword
                }
            } finally {
                rechecking = false
            }
        }
    }

    /** Verlässt die Sitzung: Cookie, Daten im Arbeitsspeicher und Formular sind weg. */
    private fun leave(expired: Boolean) {
        rememberStartPassword(null)
        forgetSession()
        dropScope()
        _imageForm.value = FormState()
        _imageRemoved.value = null
        _form.value = FormState()
        _passwordSaved.value = false
        _state.value = AuthState.SignedOut(expired)
    }

    /** Beim Wechsel des Bildschirms: ein Fehler des vorigen gehört nicht auf den nächsten. */
    fun clearError() {
        _form.value = FormState()
    }

    fun clearPasswordSaved() {
        _passwordSaved.value = false
    }

    override fun onCleared() {
        scopes.drop()
    }
}
