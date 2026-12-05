package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.net.ApiResult
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramEvent
import io.github.sorry4nothing.cevios.programs.ProgramList
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class EventsLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val now = ZonedDateTime.of(2027, 5, 1, 10, 0, 0, 0, ZoneId.of("Europe/Zurich"))

    private fun event(id: String, open: Boolean = false, registered: Boolean = false) =
        ProgramEvent(id, deadline = "2027-05-20T16:00:00Z", open = open, registered = registered)

    private fun program(id: String, event: ProgramEvent? = null, status: String = "aktiv", day: String = "2027-05-08") =
        Program(id = id, title = "T$id", status = status, allDay = true, dayFrom = day, dayTo = day, event = event)

    private fun ids(entries: List<EventEntry>) = entries.map { it.program.id }

    @Test
    fun theThreeSectionsSplitByRegistrationState() {
        val sections = eventSections(
            listOf(
                program("a", event("ea", open = true)),
                program("b", event("eb", open = true, registered = true)),
                program("c", event("ec", open = false, registered = true)),
                program("d", event("ed", open = false)),
            ),
            now,
        )
        assertEquals(listOf("a"), ids(sections.open))
        assertEquals(listOf("b", "c"), ids(sections.registered))
        assertEquals(listOf("d"), ids(sections.closed))
    }

    @Test
    fun aProgramWithoutAnEventIsNeverListed() {
        assertTrue(eventSections(listOf(program("a"), program("b")), now).isEmpty)
    }

    @Test
    fun theServerOrderStaysInsideASection() {
        val sections = eventSections(listOf(program("z", event("e1", open = true)), program("a", event("e2", open = true))), now)
        assertEquals(listOf("z", "a"), ids(sections.open))
    }

    @Test
    fun aCancelledProgramShowsOnlyIfThePersonIsRegistered() {
        val sections = eventSections(
            listOf(
                program("a", event("ea", open = true), status = "abgesagt"),
                program("b", event("eb", open = false), status = "abgesagt"),
                program("c", event("ec", registered = true), status = "abgesagt"),
            ),
            now,
        )
        assertTrue(sections.open.isEmpty())
        assertTrue(sections.closed.isEmpty())
        assertEquals(listOf("c"), ids(sections.registered))
    }

    @Test
    fun anOverProgramIsLeftOutAndAnUnreadableTimeStays() {
        val timedOver = Program(
            id = "t", title = "T", status = "aktiv", allDay = false,
            start = "2027-05-01T05:00:00Z", end = "2027-05-01T07:00:00Z", event = event("et", open = true),
        )
        val unreadable = Program(id = "u", title = "T", status = "aktiv", allDay = false, event = event("eu", open = true))
        val sections = eventSections(
            listOf(program("old", event("eo", open = true), day = "2027-04-30"), program("today", event("ey", open = true), day = "2027-05-01"), timedOver, unreadable),
            now,
        )
        assertEquals(listOf("today", "u"), ids(sections.open))
    }

    @Test
    fun theCountIsTheOpenSectionAndZeroWhileLoadingOrOnError() {
        val list = ApiResult.Ok(ProgramList(listOf(program("a", event("ea", open = true)), program("b", event("eb", open = true, registered = true)), program("c"))))
        assertEquals(1, openEventCount(list, now))
        assertEquals(0, openEventCount(null, now))
        assertEquals(0, openEventCount(ApiResult.Failure(ApiError.NETWORK), now))
    }
}
