package io.github.sorry4nothing.cevios.auth

import androidx.annotation.StringRes
import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import kotlinx.serialization.Serializable

@Serializable
data class SignInRequest(val username: String, val password: String)

@Serializable
data class AuthUser(val name: String = "", val mussPasswortAendern: Boolean = false)

/** `GET /api/auth/get-session`: Sitzung und Person; ohne Sitzung antwortet der Server `null`. */
@Serializable
data class AuthSession(val user: AuthUser)

@Serializable
data class ChangePasswordRequest(val currentPassword: String, val newPassword: String)

/** Die Regeln des Servers für ein neues Passwort, damit die App schon vor dem Senden zeigt, was fehlt. */
object PasswordRules {
    const val MIN_LENGTH = 12
    const val MAX_LENGTH = 128

    fun longEnough(password: String) = password.length >= MIN_LENGTH

    fun different(current: String, new: String) = current.isNotEmpty() && new != current

    fun valid(current: String, new: String) = longEnough(new) && different(current, new)

    /** `current` ist `null`, wenn die App das Startpasswort vom Login kennt: Dann prüft der Server, ob es sich unterscheidet. */
    fun canSave(current: String?, new: String) = if (current == null) longEnough(new) else valid(current, new)

    /** Text zu einem Fehlschlag von `change-password`. Der Server-Text ist englisch und wird nie angezeigt. */
    @StringRes
    fun errorText(failure: ApiResult.Failure): Int = when (failure.code) {
        "INVALID_PASSWORD" -> R.string.password_err_current
        "PASSWORT_UNVERAENDERT" -> R.string.password_err_same
        "PASSWORD_COMPROMISED" -> R.string.password_err_leaked
        "PASSWORD_TOO_SHORT" -> R.string.password_err_short
        "PASSWORD_TOO_LONG" -> R.string.password_err_long
        else -> failure.error.text
    }
}

/** An welchem Feld ein Fehler der Passwortseite steht; `null`: Er gehört ins Banner (Netz, Wartezeit, unbekannt). */
enum class PasswordField { CURRENT, NEW }

fun passwordErrorField(@StringRes error: Int): PasswordField? = when (error) {
    R.string.password_err_current -> PasswordField.CURRENT
    R.string.password_err_same, R.string.password_err_leaked, R.string.password_err_short, R.string.password_err_long -> PasswordField.NEW
    else -> null
}

/** Text zu einem Fehlschlag der Anmeldung. Das Backend unterscheidet die Gründe nicht (immer 401), die App auch nicht. */
@StringRes
fun signInErrorText(failure: ApiResult.Failure): Int = when (failure.error) {
    ApiError.NOT_SIGNED_IN -> R.string.login_failed
    ApiError.NETWORK -> R.string.login_error_network
    else -> failure.error.text
}

/** Ob der Fehler der Anmeldung am Passwortfeld steht («Benutzername oder Passwort stimmt nicht»); alles andere ist ein Banner. */
fun signInErrorAtField(@StringRes error: Int?): Boolean = error == R.string.login_failed

/** Für wen der Satz im Willkommen geschrieben ist (Board AU6: ein Satz zur App für die eigene Rolle). */
enum class WelcomeKind { PARENT, CHILD, ADMIN, LEADER, OTHER }

fun welcomeKind(profile: Profile): WelcomeKind = when {
    profile.isChild -> WelcomeKind.CHILD
    profile.seesAll -> WelcomeKind.ADMIN
    profile.children.isNotEmpty() -> WelcomeKind.PARENT
    profile.roles.isNotEmpty() -> WelcomeKind.LEADER
    else -> WelcomeKind.OTHER
}

/** Wartezeit für die Anzeige: bis 90 Sekunden in Sekunden, darüber in Minuten (aufgerundet). */
data class WaitTime(val amount: Int, val minutes: Boolean)

fun waitTime(seconds: Int): WaitTime =
    if (seconds <= 90) WaitTime(seconds.coerceAtLeast(1), minutes = false) else WaitTime((seconds + 59) / 60, minutes = true)
