package io.github.sorry4nothing.cevios.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.focusTarget
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.ui.ActionBar
import io.github.sorry4nothing.cevios.ui.CheckRow
import io.github.sorry4nothing.cevios.ui.ConfirmDialog
import io.github.sorry4nothing.cevios.ui.ErrorState
import io.github.sorry4nothing.cevios.ui.FieldMessage
import io.github.sorry4nothing.cevios.ui.Header
import io.github.sorry4nothing.cevios.ui.HeaderButton
import io.github.sorry4nothing.cevios.ui.LabeledTextField
import io.github.sorry4nothing.cevios.ui.NoticeBanner
import io.github.sorry4nothing.cevios.ui.NoticeKind
import io.github.sorry4nothing.cevios.ui.OutlinedPillButton
import io.github.sorry4nothing.cevios.ui.PrimaryButton
import io.github.sorry4nothing.cevios.ui.SlowHint
import io.github.sorry4nothing.cevios.ui.Spinner
import io.github.sorry4nothing.cevios.ui.StatePage
import io.github.sorry4nothing.cevios.ui.SwitchRow
import io.github.sorry4nothing.cevios.ui.TextActionButton
import io.github.sorry4nothing.cevios.ui.countdownText
import io.github.sorry4nothing.cevios.ui.focusRing
import io.github.sorry4nothing.cevios.ui.rememberCountdown
import io.github.sorry4nothing.cevios.ui.StateTone
import io.github.sorry4nothing.cevios.ui.theme.Pill
import io.github.sorry4nothing.cevios.ui.theme.Sizes
import io.github.sorry4nothing.cevios.ui.theme.Spacing
import io.github.sorry4nothing.cevios.ui.theme.cevi

/** Das Logo oben links, klein und fest (Boards SYS1, AU4 bis AU7): Es bleibt stehen, nichts gleitet herein. */
@Composable
private fun AuthLogo(modifier: Modifier = Modifier) {
    Image(
        painterResource(R.drawable.ic_logo),
        contentDescription = null,
        modifier = modifier.padding(start = 28.dp, top = Spacing.s8).size(64.dp),
    )
}

/**
 * Seite vor der Anmeldung: Logo oben links, Inhalt (scrollt, wenn die Schrift gross ist), unten die feste Aktionsleiste, auch bei
 * offener Tastatur sichtbar (Boards AU4 bis AU7).
 */
@Composable
private fun AuthPage(
    bottom: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            AuthLogo()
            Column(
                Modifier.fillMaxWidth().padding(start = 28.dp, end = 28.dp, top = Spacing.s6, bottom = Spacing.s6),
                verticalArrangement = Arrangement.spacedBy(Spacing.s4),
                content = content,
            )
        }
        bottom?.invoke()
    }
}

/** Zeile unter dem grossen Titel: Name der Abteilung. */
@Composable
private fun DepartmentLine() {
    Text(stringResource(R.string.department), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
}

/** Startbildschirm, solange die App den Server fragt, ob eine Sitzung besteht (SYS1): Das Logo bleibt stehen, unten läuft der Satz. */
@Composable
fun StartScreen() {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        AuthLogo(Modifier.align(Alignment.TopStart))
        Column(
            Modifier.align(Alignment.BottomStart).padding(start = 28.dp, end = 28.dp, bottom = 40.dp),
            verticalArrangement = Arrangement.spacedBy(Spacing.s3),
        ) {
            Row(
                Modifier.semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(Spacing.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Spinner(size = 20.dp, color = MaterialTheme.cevi.accent)
                Text(stringResource(R.string.start_loading), style = MaterialTheme.typography.bodyLarge)
            }
            DepartmentLine()
        }
    }
}

/**
 * Der Start ist gescheitert (AU2): Das Logo steht oben, darunter die Zustandsseite zur Art des Fehlers. Ohne Netz mit gespeichertem
 * Lager bietet sie «Lager ohne Netz öffnen» an (F-45). Programme und Chat brauchen Netz.
 */
@Composable
fun StartFailedScreen(failed: AuthState.Failed, onRetry: () -> Unit, onOpenCamp: () -> Unit) {
    Box(Modifier.fillMaxSize().safeDrawingPadding()) {
        AuthLogo(Modifier.align(Alignment.TopStart))
        if (failed.error == ApiError.NETWORK && failed.offline != null) {
            StatePage(R.drawable.ic_offline, stringResource(R.string.state_offline_title), stringResource(R.string.start_offline_text), tone = StateTone.WARN) {
                PrimaryButton(stringResource(R.string.retry), onRetry, icon = R.drawable.ic_refresh)
                OutlinedPillButton(stringResource(R.string.start_open_camp), onOpenCamp, icon = R.drawable.ic_tent)
            }
            Text(
                stringResource(R.string.start_offline_note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.align(Alignment.BottomStart).padding(start = 28.dp, end = 28.dp, bottom = Spacing.s6),
            )
        } else {
            ErrorState(failed.error, onRetry, retryAfterSeconds = failed.retryAfterSeconds)
        }
    }
}

/**
 * Anmelden mit Benutzername und Passwort (AU4). Das Passwort bleibt nur im Bildschirm (`remember`, nicht `rememberSaveable`): Es
 * landet nie in gespeichertem Zustand. Kein Weg zu Support und Datenschutz (F-10). «Benutzername oder Passwort stimmt nicht» steht
 * am Passwortfeld; Netz, Wartezeit und anderes stehen als Banner darüber. Nach 429 läuft die Wartezeit sichtbar ab.
 */
@Composable
fun LoginScreen(form: FormState, onSignIn: (String, String) -> Unit) {
    var username by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var visible by remember { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }
    val usernameFocus = remember { FocusRequester() }
    val passwordFocus = remember { FocusRequester() }
    val left = rememberCountdown(form.waitSeconds)
    val blocked = form.waitSeconds != null && left > 0
    val submit = {
        if (!form.running && !blocked) {
            if (username.isBlank() || password.isEmpty()) {
                tried = true
                (if (username.isBlank()) usernameFocus else passwordFocus).requestFocus()
            } else {
                tried = false
                onSignIn(username, password)
            }
        }
    }
    val atField = signInErrorAtField(form.error)
    AuthPage(
        bottom = {
            ActionBar(
                label = stringResource(R.string.login_submit),
                onClick = submit,
                enabled = !blocked,
                loading = form.running,
                loadingText = stringResource(R.string.login_running),
            )
        },
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s2)) {
            Text(stringResource(R.string.login_title), style = MaterialTheme.typography.displayMedium, modifier = Modifier.semantics { heading() })
            Text(stringResource(R.string.login_subtitle), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (form.waitSeconds != null) {
            if (blocked) RateLimitBanner(form.waitSeconds, left)
        } else if (form.error != null && !atField) {
            formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
        }
        LabeledTextField(
            label = stringResource(R.string.login_username),
            value = username,
            onValueChange = { username = it },
            maxChars = USERNAME_MAX_LENGTH,
            keyboardType = KeyboardType.Ascii,
            autofill = ContentType.Username,
            imeAction = ImeAction.Next,
            enabled = !form.running,
            error = if (tried && username.isBlank()) stringResource(R.string.login_username_missing) else null,
            focusRequester = usernameFocus,
        )
        LabeledTextField(
            label = stringResource(R.string.login_password),
            value = password,
            onValueChange = { password = it },
            maxChars = PasswordRules.MAX_LENGTH,
            keyboardType = KeyboardType.Password,
            masked = !visible,
            autofill = ContentType.Password,
            imeAction = ImeAction.Done,
            onImeAction = submit,
            enabled = !form.running,
            trailing = { ShowPasswordSwitch(visible) { visible = it } },
            error = when {
                atField -> stringResource(form.error!!)
                tried && password.isEmpty() -> stringResource(R.string.login_password_missing)
                else -> null
            },
            focusRequester = passwordFocus,
        )
        // Kein Link, kein Knopf: Wer das Passwort vergessen hat, fragt die Leitung (der Server unterscheidet die Gründe nicht).
        Text(stringResource(R.string.login_forgot), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        SlowHint(form.running)
    }
}

private const val USERNAME_MAX_LENGTH = 64

/**
 * «Kurz warten»: Die Wartezeit nach 429 läuft sichtbar ab. Der Screenreader hört den Satz einmal mit der Zeit von Anfang an, nicht
 * jede Sekunde neu.
 */
@Composable
private fun RateLimitBanner(total: Int, left: Int) {
    val announced = stringResource(R.string.login_rate_title) + ". " + stringResource(R.string.login_rate_text, countdownText(total))
    NoticeBanner(
        NoticeKind.ERROR,
        stringResource(R.string.login_rate_text, countdownText(left)),
        title = stringResource(R.string.login_rate_title),
        modifier = Modifier.clearAndSetSemantics {
            contentDescription = announced
            liveRegion = LiveRegionMode.Assertive
        },
    )
}

/** «Passwort anzeigen» als Schalter: Der Screenreader sagt an, ob das Passwort gerade sichtbar ist. */
@Composable
private fun ShowPasswordSwitch(visible: Boolean, onChange: (Boolean) -> Unit) {
    val label = stringResource(R.string.password_show)
    Box(
        Modifier
            .size(Sizes.touchTarget)
            .focusRing(Pill)
            .clip(Pill)
            .toggleable(value = visible, role = Role.Switch, onValueChange = onChange)
            .semantics { contentDescription = label },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painterResource(if (visible) R.drawable.ic_eye_off else R.drawable.ic_eye),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

/**
 * Passwort ändern: der Pflichtwechsel nach dem Startpasswort (`first`, AU5, mit «Abmelden» als Ausweg, F-12) und der freiwillige
 * aus dem Profil (AU9). Der Server verlangt auch das bisherige Passwort. Es gibt kein Feld zum Wiederholen: «Passwort anzeigen»
 * ersetzt es (Checkliste 9.7). Fehler stehen am Feld; die Regel «nicht aus einem Datenleck» kann erst der Server prüfen.
 */
@Composable
fun PasswordScreen(
    first: Boolean,
    form: FormState,
    onSave: (String?, String) -> Unit,
    onBack: (() -> Unit)? = null,
    /** Die App kennt das Startpasswort vom Login: Dann steht das Feld gesperrt da, statt noch einmal zu fragen. */
    startPasswordKnown: Boolean = false,
    /** «Abmelden» beim Pflichtwechsel (falsches Konto, Konto eines Kindes auf dem Telefon der Eltern). */
    onSignOut: (() -> Unit)? = null,
) {
    var current by remember { mutableStateOf("") }
    var new by remember { mutableStateOf("") }
    var currentVisible by remember { mutableStateOf(false) }
    var newVisible by remember { mutableStateOf(false) }
    var tried by remember { mutableStateOf(false) }
    val currentFocus = remember { FocusRequester() }
    val newFocus = remember { FocusRequester() }
    val askCurrent = !(first && startPasswordKnown)
    val bisher = if (askCurrent) current else null
    val save = {
        if (!form.running) {
            if (PasswordRules.canSave(bisher, new)) {
                tried = false
                onSave(bisher, new)
            } else {
                tried = true
                (if (askCurrent && current.isEmpty()) currentFocus else newFocus).requestFocus()
            }
        }
    }
    val serverField = form.error?.let(::passwordErrorField)
    val currentError = when {
        serverField == PasswordField.CURRENT -> stringResource(form.error!!)
        tried && askCurrent && current.isEmpty() -> stringResource(R.string.password_current_missing)
        else -> null
    }
    val newError = when {
        serverField == PasswordField.NEW -> stringResource(form.error!!)
        tried && !PasswordRules.longEnough(new) -> stringResource(R.string.password_err_short)
        tried && askCurrent && !PasswordRules.different(current, new) -> stringResource(R.string.password_err_same)
        else -> null
    }
    val leaked = form.error == R.string.password_err_leaked
    Column(Modifier.fillMaxSize().safeDrawingPadding()) {
        Column(Modifier.weight(1f).verticalScroll(rememberScrollState())) {
            Header(
                title = stringResource(if (first) R.string.password_title_first else R.string.password_title),
                back = onBack?.let { HeaderButton(R.drawable.ic_back, stringResource(R.string.back_to_profile), it) },
                titleStyle = MaterialTheme.typography.headlineMedium,
                focusOnTitle = true,
            )
            Column(Modifier.padding(horizontal = Spacing.s5, vertical = Spacing.s1), verticalArrangement = Arrangement.spacedBy(Spacing.s4)) {
                if (first) {
                    Text(stringResource(R.string.password_intro_first), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                if (form.error != null && serverField == null) formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
                LabeledTextField(
                    label = stringResource(if (first) R.string.password_current_first else R.string.password_current),
                    value = if (askCurrent) current else KNOWN_PLACEHOLDER,
                    onValueChange = { current = it },
                    maxChars = PasswordRules.MAX_LENGTH,
                    keyboardType = KeyboardType.Password,
                    masked = askCurrent && !currentVisible || !askCurrent,
                    autofill = ContentType.Password,
                    imeAction = ImeAction.Next,
                    enabled = askCurrent && !form.running,
                    trailing = if (askCurrent && !first) ({ ShowPasswordSwitch(currentVisible) { currentVisible = it } }) else null,
                    hint = if (first) stringResource(R.string.password_current_first_hint) else null,
                    error = currentError,
                    focusRequester = currentFocus,
                )
                LabeledTextField(
                    label = stringResource(R.string.password_new),
                    value = new,
                    onValueChange = { new = it },
                    maxChars = PasswordRules.MAX_LENGTH,
                    keyboardType = KeyboardType.Password,
                    masked = !newVisible,
                    autofill = ContentType.NewPassword,
                    imeAction = ImeAction.Done,
                    onImeAction = save,
                    enabled = !form.running,
                    trailing = { ShowPasswordSwitch(newVisible) { newVisible = it } },
                    error = newError,
                    focusRequester = newFocus,
                )
                PasswordRule(R.string.password_rule_length, if (PasswordRules.longEnough(new)) RuleState.MET else RuleState.OPEN)
                PasswordRule(R.string.password_rule_leak, if (leaked) RuleState.OPEN else RuleState.UNCHECKED)
                if (!first) Text(stringResource(R.string.password_other_devices), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                SlowHint(form.running)
            }
        }
        ActionBar(
            label = stringResource(R.string.password_save),
            onClick = save,
            loading = form.running,
            loadingText = stringResource(R.string.saving),
            textLabel = if (first && onSignOut != null) stringResource(R.string.profile_sign_out) else null,
            onText = onSignOut,
        )
    }
}

/** Gesperrtes Feld des Startpassworts, das die App schon vom Login kennt: Punkte statt des Passworts. */
private const val KNOWN_PLACEHOLDER = "••••••••"

/** Wie eine Regel für das Passwort dasteht: erfüllt, offen oder erst beim Speichern zu prüfen (Datenleck). */
enum class RuleState { MET, OPEN, UNCHECKED }

/** Eine Regel für das Passwort: Haken, Kreuz oder Info-Zeichen mit Text, nie nur Farbe. Der Screenreader hört den Zustand als Wort. */
@Composable
private fun PasswordRule(@StringRes text: Int, ruleState: RuleState) {
    val words = stringResource(text)
    val state = stringResource(
        when (ruleState) {
            RuleState.MET -> R.string.password_rule_met
            RuleState.OPEN -> R.string.password_rule_open
            RuleState.UNCHECKED -> R.string.password_rule_unchecked
        },
    )
    val color = if (ruleState == RuleState.MET) MaterialTheme.cevi.onSuccessContainer else MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        Modifier.semantics(mergeDescendants = true) { stateDescription = state },
        horizontalArrangement = Arrangement.spacedBy(Spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        Icon(
            painterResource(
                when (ruleState) {
                    RuleState.MET -> R.drawable.ic_check
                    RuleState.OPEN -> R.drawable.ic_cross
                    RuleState.UNCHECKED -> R.drawable.ic_info
                },
            ),
            contentDescription = null,
            tint = color,
            modifier = Modifier.padding(top = 2.dp).size(18.dp),
        )
        Text("$words, $state", style = MaterialTheme.typography.bodyMedium, color = color)
    }
}

/**
 * Gesperrt (AU7): Die Person weist sich mit Fingerabdruck oder Gesicht aus. Die Abfrage startet von selbst; der Knopf fragt noch
 * einmal. «Mit Passwort anmelden» beendet die Sitzung und fragt vorher nach (F-15): Ein Entwurf im Chat geht dabei verloren. Nach dem
 * Entsperren bleiben Eingaben erhalten (F-62).
 */
@Composable
fun LockedScreen(form: FormState, onUnlock: () -> Unit, onUsePassword: () -> Unit) {
    LaunchedEffect(Unit) { onUnlock() }
    var asking by rememberSaveable { mutableStateOf(false) }
    AuthPage(
        bottom = {
            ActionBar(
                label = stringResource(R.string.lock_unlock),
                onClick = onUnlock,
                icon = R.drawable.ic_lock,
                textLabel = stringResource(R.string.lock_use_password),
                onText = { asking = true },
            )
        },
    ) {
        Text(stringResource(R.string.lock_title), style = MaterialTheme.typography.displayMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.lock_text), style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
        formErrorText(form)?.let { NoticeBanner(NoticeKind.ERROR, it) }
    }
    if (asking) {
        ConfirmDialog(
            title = stringResource(R.string.lock_ask_title),
            text = stringResource(R.string.lock_ask_text),
            confirmLabel = stringResource(R.string.lock_ask_confirm),
            onConfirm = { asking = false; onUsePassword() },
            onDismiss = { asking = false },
        )
    }
}

/** Fingerabdruck oder Gesicht haben sich geändert (AU7): Die Person meldet sich einmal mit dem Passwort an. */
@Composable
fun BiometricChangedScreen(onSignIn: () -> Unit) {
    AuthPage(bottom = { ActionBar(label = stringResource(R.string.login_submit), onClick = onSignIn) }) {
        Text(stringResource(R.string.lock_changed_title), style = MaterialTheme.typography.displayMedium, modifier = Modifier.semantics { heading() })
        Text(
            stringResource(R.string.lock_changed_text),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * Willkommen beim ersten Start (AU6): persönliche Begrüssung, ein Satz zur App für die eigene Rolle, die Datenschutzerklärung zur
 * Kenntnis (Kenntnisnahme, keine Einwilligung; das Kästchen ist nicht vorangekreuzt) und das Entsperren als Angebot. Der Text der
 * Erklärung steht auf dem Backend; die App zeigt ihn selbst (`info/InfoScreen.kt`).
 */
@Composable
fun WelcomeScreen(
    profile: Profile,
    passwordSaved: Boolean,
    form: FormState,
    onReadPrivacy: () -> Unit,
    onAccept: () -> Unit,
    /** Das Gerät kann Fingerabdruck oder Gesicht; dann bietet der Schalter das Entsperren an. */
    lockAvailable: Boolean = false,
    lockEnabled: Boolean = false,
    onLockChange: (Boolean) -> Unit = {},
) {
    var acknowledged by rememberSaveable { mutableStateOf(false) }
    var tried by rememberSaveable { mutableStateOf(false) }
    val accept = {
        if (!form.running) {
            if (acknowledged) onAccept() else tried = true
        }
    }
    val and = stringResource(R.string.welcome_and)
    AuthPage(
        bottom = {
            ActionBar(label = stringResource(R.string.welcome_start), onClick = accept, loading = form.running)
        },
    ) {
        if (passwordSaved) {
            Row(
                Modifier
                    .background(MaterialTheme.cevi.successContainer, Pill)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
                    .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(painterResource(R.drawable.ic_check), null, tint = MaterialTheme.cevi.onSuccessContainer, modifier = Modifier.size(18.dp))
                Text(stringResource(R.string.password_saved), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.cevi.onSuccessContainer)
            }
        }
        val focus = remember { FocusRequester() }
        LaunchedEffect(Unit) { focus.requestFocus() }
        val first = firstName(profile.name)
        Text(
            if (first.isEmpty()) stringResource(R.string.welcome_title_plain) else stringResource(R.string.welcome_title, first),
            style = MaterialTheme.typography.displayMedium,
            modifier = Modifier.focusRequester(focus).focusTarget().semantics { heading() },
        )
        Text(
            welcomeSentence(profile, and),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(stringResource(R.string.welcome_privacy_title), style = MaterialTheme.typography.titleMedium, modifier = Modifier.semantics { heading() })
        Text(stringResource(R.string.welcome_privacy_text), style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        TextActionButton(stringResource(R.string.welcome_privacy_read), onReadPrivacy)
        Column(verticalArrangement = Arrangement.spacedBy(Spacing.s1)) {
            CheckRow(stringResource(R.string.welcome_privacy_check), null, acknowledged, onToggle = { acknowledged = !acknowledged; tried = false }, enabled = !form.running)
            if (tried && !acknowledged) FieldMessage(stringResource(R.string.welcome_privacy_missing))
        }
        if (lockAvailable) {
            SwitchRow(
                R.drawable.ic_lock, stringResource(R.string.lock_switch), stringResource(R.string.welcome_lock_hint),
                lockEnabled, enabled = !form.running, onChange = onLockChange,
            )
        }
        form.error?.let { formErrorText(form)?.let { text -> NoticeBanner(NoticeKind.ERROR, text) } }
    }
}

/** Der Satz zur App für die eigene Rolle; die Eltern sehen die Vornamen ihrer Kinder. */
@Composable
private fun welcomeSentence(profile: Profile, and: String): String = when (welcomeKind(profile)) {
    WelcomeKind.PARENT -> {
        val names = joinNames(profile.children.map { it.firstName }, and)
        if (names.isEmpty()) stringResource(R.string.welcome_parent_plain) else stringResource(R.string.welcome_parent, names)
    }
    WelcomeKind.CHILD -> stringResource(R.string.welcome_child)
    WelcomeKind.ADMIN -> stringResource(R.string.welcome_admin)
    WelcomeKind.LEADER -> stringResource(R.string.welcome_leader)
    WelcomeKind.OTHER -> stringResource(R.string.welcome_other)
}

/** Erstes Wort des Anzeigenamens; leer, wenn der Name fehlt. */
internal fun firstName(name: String) = name.trim().substringBefore(' ')

/** Text des Fehlers eines Formulars; bei 429 mit der Wartezeit des Servers («Bitte warte 30 Sekunden»). */
@Composable
internal fun formErrorText(form: FormState): String? {
    val error = form.error ?: return null
    val seconds = form.waitSeconds ?: return stringResource(error)
    val time = waitTime(seconds)
    val words = pluralStringResource(if (time.minutes) R.plurals.wait_minutes else R.plurals.wait_seconds, time.amount, time.amount)
    return stringResource(error, words)
}
