package io.github.sorry4nothing.cevios.auth

import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.chat.Profile
import io.github.sorry4nothing.cevios.chat.ProfileChild
import io.github.sorry4nothing.cevios.chat.ProfileRole
import io.github.sorry4nothing.cevios.child.ChildAccount
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** AU4 bis AU7, AU9: Fehler am Feld oder im Banner, Willkommen nach Rolle, Speicher der Sitzung nach dem Sperren (F-62). */
class SystemAuthTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun failure(error: ApiError, code: String? = null) = ApiResult.Failure(error, code)

    @Test
    fun wrongCredentialsStandAtThePasswordField() {
        val text = signInErrorText(failure(ApiError.NOT_SIGNED_IN))
        assertEquals(R.string.login_failed, text)
        assertTrue(signInErrorAtField(text))
    }

    @Test
    fun networkAndOtherLoginErrorsStandInTheBannerAndNeverAtTheField() {
        val network = signInErrorText(failure(ApiError.NETWORK))
        assertEquals(R.string.login_error_network, network)
        assertFalse(signInErrorAtField(network))
        assertFalse(signInErrorAtField(signInErrorText(failure(ApiError.TOO_MANY_REQUESTS))))
        assertFalse(signInErrorAtField(signInErrorText(failure(ApiError.APP_PROOF_INVALID))))
        assertFalse(signInErrorAtField(signInErrorText(failure(ApiError.APP_OUTDATED))))
        assertFalse(signInErrorAtField(null))
    }

    @Test
    fun passwordErrorsFindTheirField() {
        assertEquals(PasswordField.CURRENT, passwordErrorField(PasswordRules.errorText(failure(ApiError.UNKNOWN, "INVALID_PASSWORD"))))
        assertEquals(PasswordField.NEW, passwordErrorField(PasswordRules.errorText(failure(ApiError.UNKNOWN, "PASSWORD_COMPROMISED"))))
        assertEquals(PasswordField.NEW, passwordErrorField(PasswordRules.errorText(failure(ApiError.UNKNOWN, "PASSWORT_UNVERAENDERT"))))
        assertEquals(PasswordField.NEW, passwordErrorField(PasswordRules.errorText(failure(ApiError.UNKNOWN, "PASSWORD_TOO_SHORT"))))
        assertEquals(PasswordField.NEW, passwordErrorField(PasswordRules.errorText(failure(ApiError.UNKNOWN, "PASSWORD_TOO_LONG"))))
        // Netz und Wartezeit gehören ins Banner.
        assertNull(passwordErrorField(PasswordRules.errorText(failure(ApiError.NETWORK))))
        assertNull(passwordErrorField(R.string.error_too_many_wait))
    }

    @Test
    fun theServerRuleIsTwelveCharacters() {
        // Das Board nennt 10, der Server verlangt 12 (`POST /api/auth/change-password`): Der Server gilt.
        assertEquals(12, PasswordRules.MIN_LENGTH)
        assertFalse(PasswordRules.canSave(null, "elf zeichen"))
        assertTrue(PasswordRules.canSave(null, "zwoelf zeich"))
        assertFalse(PasswordRules.canSave("zwoelf zeich", "zwoelf zeich"))
    }

    @Test
    fun welcomeSpeaksToTheOwnRole() {
        val parent = Profile(id = "p", children = listOf(ProfileChild("k1", "s", "Lia"), ProfileChild("k2", "s", "Noe")))
        val leader = Profile(id = "p", roles = listOf(ProfileRole("s", "stufenleitung")))
        val admin = Profile(id = "p", departmentLead = true)
        val child = Profile(id = "p", child = ChildAccount(childId = "k1", ageGroupId = "s"))
        assertEquals(WelcomeKind.PARENT, welcomeKind(parent))
        assertEquals(WelcomeKind.LEADER, welcomeKind(leader))
        assertEquals(WelcomeKind.ADMIN, welcomeKind(admin))
        assertEquals(WelcomeKind.CHILD, welcomeKind(child))
        assertEquals(WelcomeKind.OTHER, welcomeKind(Profile(id = "p")))
        // Wer beides ist, liest den Satz der Leitung (er sieht mehr).
        assertEquals(WelcomeKind.ADMIN, welcomeKind(parent.copy(departmentLead = true)))
    }

    @Test
    fun theFirstNameGreetsAndAnEmptyNameFallsBack() {
        assertEquals("Mara", firstName("Mara Muster"))
        assertEquals("", firstName("  "))
    }

    @Test
    fun theSessionMemorySurvivesALockAndNothingElse() {
        val scopes = SessionScopes()
        val first = scopes.enter()
        // Sperren: Die nächste Anmeldung nimmt denselben Speicher wieder auf (Chat-Entwurf, Formulare).
        assertFalse(scopes.resumed)
        scopes.keepForRelock()
        assertSame(first, scopes.enter())
        assertTrue(scopes.resumed) // die Listen laden vom Server neu
        // Ein weiteres Betreten ohne Sperre beginnt frisch.
        assertNotSame(first, scopes.enter())
        assertFalse(scopes.resumed)
    }

    @Test
    fun endingTheSessionDropsTheMemoryEvenAfterALock() {
        val scopes = SessionScopes()
        val first = scopes.enter()
        scopes.keepForRelock()
        scopes.drop() // Abmelden aus der Sperre («Mit Passwort anmelden»)
        assertNull(scopes.current)
        assertNotSame(first, scopes.enter())
    }

    @Test
    fun lockingWithoutAMemoryChangesNothing() {
        val scopes = SessionScopes()
        scopes.keepForRelock()
        assertNull(scopes.current)
        assertSame(scopes.enter(), scopes.current)
    }
}
