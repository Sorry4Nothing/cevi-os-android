package io.github.sorry4nothing.cevios.ui

import io.github.sorry4nothing.cevios.net.ApiError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ErrorPageTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun everyErrorGetsAPage() {
        ApiError.entries.forEach { ErrorPage.from(it) }
    }

    @Test
    fun mappingFollowsDesign() {
        assertEquals(ErrorPage.LOCKED, ErrorPage.from(ApiError.LOCKED))
        assertEquals(ErrorPage.OFFLINE, ErrorPage.from(ApiError.NETWORK))
        assertEquals(ErrorPage.NOT_FOUND, ErrorPage.from(ApiError.NOT_FOUND))
        assertEquals(ErrorPage.NO_ACCESS, ErrorPage.from(ApiError.FORBIDDEN))
        assertEquals(ErrorPage.SESSION, ErrorPage.from(ApiError.NOT_SIGNED_IN))
        assertEquals(ErrorPage.OUTDATED, ErrorPage.from(ApiError.APP_OUTDATED))
        assertEquals(ErrorPage.ERROR, ErrorPage.from(ApiError.UNKNOWN))
        assertEquals(ErrorPage.RATE_LIMITED, ErrorPage.from(ApiError.TOO_MANY_REQUESTS))
        assertEquals(ErrorPage.MAINTENANCE, ErrorPage.from(ApiError.MAINTENANCE))
        assertEquals(ErrorPage.SECOND_FACTOR, ErrorPage.from(ApiError.SECOND_FACTOR_MISSING))
        assertEquals(ErrorPage.ERROR, ErrorPage.from(ApiError.LAGER_CLOSED))
    }

    @Test
    fun retryOnlyWhereItCanHelp() {
        // «Nochmals versuchen» nur bei vorübergehenden Fehlern: Netz, Wartung, Zeitlimit, allgemeiner Fehler.
        assertTrue(ErrorPage.OFFLINE.hasRetry)
        assertTrue(ErrorPage.MAINTENANCE.hasRetry)
        assertTrue(ErrorPage.ERROR.hasRetry)
        assertTrue(ErrorPage.RATE_LIMITED.hasRetry)
        assertFalse(ErrorPage.NOT_FOUND.hasRetry)
        assertFalse(ErrorPage.NO_ACCESS.hasRetry)
        assertFalse(ErrorPage.SESSION.hasRetry)
        assertFalse(ErrorPage.OUTDATED.hasRetry)
        assertFalse(ErrorPage.SECOND_FACTOR.hasRetry)
        assertFalse(ErrorPage.LOCKED.hasRetry)
    }

    @Test
    fun toneMatchesTheKindOfProblem() {
        assertEquals(StateTone.WARN, ErrorPage.OFFLINE.tone)
        assertEquals(StateTone.WARN, ErrorPage.MAINTENANCE.tone)
        assertEquals(StateTone.WARN, ErrorPage.OUTDATED.tone)
        assertEquals(StateTone.WARN, ErrorPage.LOCKED.tone)
        assertEquals(StateTone.ERROR, ErrorPage.ERROR.tone)
        assertEquals(StateTone.NEUTRAL, ErrorPage.NOT_FOUND.tone)
        assertEquals(StateTone.NEUTRAL, ErrorPage.SESSION.tone)
    }
}
