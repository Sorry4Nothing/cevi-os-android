package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.net.VersionConflict
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.Instant
import java.util.concurrent.TimeUnit

/** Paket 6b: Konflikt mit «Später entscheiden» bei direkten Änderungen (Board U7) und das Alter einer Erwähnung (Board L15). */
class LagerAbschlussTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun conflict(version: Long, differing: List<String>) = VersionConflict(buildJsonObject { put("version", version); put("titel", "Anders") }, differing)

    // ---- U7: Später entscheiden ----

    @Test
    fun laterParksTheConflictAndResumeShowsItAgain() {
        // Unconfined: Die Aufrufe unterbrechen nie, alles läuft sofort im Test.
        val writer = DirectWriter(CoroutineScope(Dispatchers.Unconfined)) { mapOf("titel" to "Titel") }
        writer.submit<String>(
            "Traktandum geändert", mapOf("titel" to JsonPrimitive("Meine Fassung")), 4,
            call = { ApiResult.Failure(ApiError.VERSION_CONFLICT, "VERSION_KONFLIKT", conflict = conflict(5, listOf("titel"))) },
            onCurrent = {},
        ) { }
        val shown = writer.conflict.value
        assertNotNull(shown)
        shown!!.later()
        // Der Konflikt ist beiseite, aber nicht weg: Die Seite zeigt ihn als Hinweis.
        assertNull(writer.conflict.value)
        assertEquals(listOf(shown), writer.parked.value)
        writer.resume(shown)
        assertEquals(shown, writer.conflict.value)
        assertTrue(writer.parked.value.isEmpty())
    }

    @Test
    fun aParkedConflictIsDecidedLikeAnyOther() {
        val writer = DirectWriter(CoroutineScope(Dispatchers.Unconfined)) { emptyMap() }
        val versions = mutableListOf<Long>()
        var done: String? = null
        writer.submit<String>(
            "Beitrag geändert", mapOf("titel" to JsonPrimitive("Meine Fassung")), 2,
            call = { v ->
                versions += v
                if (v == 2L) ApiResult.Failure(ApiError.VERSION_CONFLICT, "VERSION_KONFLIKT", conflict = conflict(3, listOf("titel"))) else ApiResult.Ok("fertig")
            },
            onCurrent = {},
        ) { done = it }
        writer.conflict.value!!.later()
        writer.resume(writer.parked.value.single())
        writer.conflict.value!!.keepMine()
        assertEquals(listOf(2L, 3L), versions)
        assertEquals("fertig", done)
        assertNull(writer.conflict.value)
        assertTrue(writer.parked.value.isEmpty())
    }

    @Test
    fun clearDropsParkedConflicts() {
        val writer = DirectWriter(CoroutineScope(Dispatchers.Unconfined)) { emptyMap() }
        writer.submit<String>(
            "Beitrag geändert", mapOf("titel" to JsonPrimitive("Meine Fassung")), 2,
            call = { ApiResult.Failure(ApiError.VERSION_CONFLICT, "VERSION_KONFLIKT", conflict = conflict(3, listOf("titel"))) },
            onCurrent = {},
        ) { }
        writer.conflict.value!!.later()
        writer.clear()
        assertTrue(writer.parked.value.isEmpty())
    }

    // ---- L15: Alter einer Erwähnung ----

    private val now = Instant.parse("2026-12-05T13:00:00Z") // 14:00 in Zürich

    @Test
    fun mentionAgeCountsMinutesAndHoursToday() {
        assertEquals(MentionAge.JustNow, mentionAge("2026-12-05T12:59:40Z", now))
        assertEquals(MentionAge.Minutes(5), mentionAge("2026-12-05T12:55:00Z", now))
        assertEquals(MentionAge.Hours(1), mentionAge("2026-12-05T11:50:00Z", now))
    }

    @Test
    fun mentionAgeIsYesterdayThenADay() {
        assertEquals(MentionAge.Yesterday, mentionAge("2026-12-04T08:00:00Z", now))
        assertEquals(MentionAge.Day("2026-12-01"), mentionAge("2026-12-01T08:00:00Z", now))
    }

    @Test
    fun mentionAgeNeverShowsTheFutureOrBrokenInput() {
        assertEquals(MentionAge.JustNow, mentionAge("2026-12-05T13:30:00Z", now))
        assertEquals(MentionAge.Day("kaputt"), mentionAge("kaputt", now))
    }
}
