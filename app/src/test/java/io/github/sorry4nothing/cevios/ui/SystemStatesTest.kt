package io.github.sorry4nothing.cevios.ui

import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.MaintenanceArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.Instant
import java.time.ZoneId
import java.util.concurrent.TimeUnit

/** SYS3, SYS4, SYS5, SYS10, AU10: Seite und Satz je Fehlerart, Wartung mit Ende, Wartezeit, Store. */
class SystemStatesTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val zone = ZoneId.of("Europe/Zurich")
    private val now = Instant.parse("2026-12-05T18:00:00Z") // 19:00 in Zürich

    @Test
    fun maintenanceEndsTodayTomorrowOrLater() {
        assertEquals(MaintenanceUntil.Today("22:00"), maintenanceUntil(Instant.parse("2026-12-05T21:00:00Z"), now, zone))
        assertEquals(MaintenanceUntil.Tomorrow("08:30"), maintenanceUntil(Instant.parse("2026-12-06T07:30:00Z"), now, zone))
        assertEquals(MaintenanceUntil.Day("Mo 7.12.", "06:00"), maintenanceUntil(Instant.parse("2026-12-07T05:00:00Z"), now, zone))
    }

    @Test
    fun maintenanceWithoutEndOrWithPastEndSaysSo() {
        assertEquals(MaintenanceUntil.Unknown, maintenanceUntil(null, now, zone))
        assertEquals(MaintenanceUntil.Overdue, maintenanceUntil(Instant.parse("2026-12-05T17:00:00Z"), now, zone))
        assertEquals(MaintenanceUntil.Overdue, maintenanceUntil(now, now, zone))
    }

    @Test
    fun theMaintenanceTitleNamesTheArea() {
        assertEquals(R.string.state_maint_title_chat, maintenanceTitle(MaintenanceArea.CHAT))
        assertEquals(R.string.state_maint_title_camp, maintenanceTitle(MaintenanceArea.CAMP))
        assertEquals(R.string.state_maint_title_programs, maintenanceTitle(MaintenanceArea.PROGRAMS))
        assertEquals(R.string.state_maint_title_other, maintenanceTitle(MaintenanceArea.OTHER))
        assertEquals(R.string.state_maint_title_other, maintenanceTitle(null))
    }

    @Test
    fun theMaintenanceSentenceCarriesTimeAndDay() {
        assertEquals(R.string.state_maint_today to listOf("22:00"), maintenanceSentence(MaintenanceUntil.Today("22:00")))
        assertEquals(R.string.state_maint_tomorrow to listOf("08:30"), maintenanceSentence(MaintenanceUntil.Tomorrow("08:30")))
        assertEquals(R.string.state_maint_day to listOf("Mo 7.12.", "06:00"), maintenanceSentence(MaintenanceUntil.Day("Mo 7.12.", "06:00")))
        assertEquals(R.string.state_maint_unknown to emptyList<String>(), maintenanceSentence(MaintenanceUntil.Unknown))
        assertEquals(R.string.state_maint_overdue to emptyList<String>(), maintenanceSentence(MaintenanceUntil.Overdue))
    }

    @Test
    fun waitCountsInMinutesFromAMinuteOn() {
        assertEquals(4 to 32, countdownMinutes(272))
        assertEquals(1 to 0, countdownMinutes(60))
        assertNull(countdownMinutes(59))
        assertNull(countdownMinutes(0))
    }

    @Test
    fun theStoreOpensWithTheOwnPackage() {
        assertEquals(
            listOf("market://details?id=ch.cevi.test", "https://play.google.com/store/apps/details?id=ch.cevi.test"),
            playStoreUris("ch.cevi.test"),
        )
    }

    @Test
    fun everyErrorHasASentenceAndAPage() {
        ApiError.entries.forEach { error ->
            assertNotEquals("Satz fehlt für $error", 0, error.text)
            ErrorPage.from(error)
        }
    }

    @Test
    fun unknownConflictsAreNeutralAndTheOtherErrorsKeepTheirPage() {
        assertEquals(ErrorPage.ERROR, ErrorPage.from(ApiError.CONFLICT))
        assertEquals(R.string.error_conflict, ApiError.CONFLICT.text)
        assertNotEquals(ApiError.REGISTRATION_CLOSED.text, ApiError.CONFLICT.text)
        assertEquals(ErrorPage.LOCKED, ErrorPage.from(ApiError.LOCKED))
        assertEquals(ErrorPage.OUTDATED, ErrorPage.from(ApiError.APP_OUTDATED))
        assertEquals(ErrorPage.SESSION, ErrorPage.from(ApiError.NOT_SIGNED_IN))
        assertEquals(ErrorPage.SECOND_FACTOR, ErrorPage.from(ApiError.SECOND_FACTOR_MISSING))
    }

    @Test
    fun theLockPageHasNoRetryAndTheMaintenancePageHasOne() {
        assertTrue(ErrorPage.MAINTENANCE.hasRetry)
        assertTrue(!ErrorPage.LOCKED.hasRetry)
        assertTrue(ErrorPage.RATE_LIMITED.hasRetry)
    }
}
