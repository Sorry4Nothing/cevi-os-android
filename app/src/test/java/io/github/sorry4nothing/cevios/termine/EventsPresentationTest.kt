package io.github.sorry4nothing.cevios.termine

import io.github.sorry4nothing.cevios.net.ApiError
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramEvent
import io.github.sorry4nothing.cevios.ui.ChipKind
import io.github.sorry4nothing.cevios.ui.isSelectableDay
import kotlinx.serialization.json.JsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.util.concurrent.TimeUnit

class EventsPresentationTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val now = ZonedDateTime.of(2026, 12, 5, 10, 0, 0, 0, ZoneId.of("Europe/Zurich"))

    private fun event(
        open: Boolean = true,
        registered: Boolean = false,
        status: String? = null,
        opensAt: String? = null,
        registrations: Int? = null,
        participants: Int? = null,
    ) = ProgramEvent("e", "2026-12-11T19:00:00Z", open, registered, status, opensAt, registrations, participants)

    private fun program(id: String, event: ProgramEvent) =
        Program(id = id, title = "T", status = "aktiv", allDay = true, dayFrom = "2027-03-01", dayTo = "2027-03-01", event = event)

    @Test
    fun anEventThatOpensLaterHasItsOwnSection() {
        val sections = eventSections(listOf(program("a", event(open = false, status = "noch_nicht_offen")), program("b", event(open = false))), now)
        assertEquals(listOf("a"), sections.notYet.map { it.program.id })
        assertEquals(listOf("b"), sections.closed.map { it.program.id })
    }

    @Test
    fun withTheNumbersOfTheBackendAHalfRegisteredEventStaysOpen() {
        val half = program("a", event(registered = true, registrations = 1, participants = 2))
        val all = program("b", event(registered = true, registrations = 2, participants = 2))
        val sections = eventSections(listOf(half, all), now)
        assertEquals(listOf("a"), sections.open.map { it.program.id })
        assertEquals(listOf("b"), sections.registered.map { it.program.id })
    }

    @Test
    fun theChipSaysWhatTheBackendKnowsAndFallsBackToTheOldWords() {
        assertEquals(EventChip(ChipKind.PENDING, EventChipText.NOT_REGISTERED), eventChip(event()))
        assertEquals(EventChip(ChipKind.YES, EventChipText.REGISTERED), eventChip(event(registered = true)))
        assertEquals(EventChip(ChipKind.NO, EventChipText.CLOSED), eventChip(event(open = false)))
        assertEquals(EventChip(ChipKind.PENDING, EventChipText.PARTLY, 1, 2), eventChip(event(registered = true, registrations = 1, participants = 2)))
        assertEquals(EventChip(ChipKind.YES, EventChipText.ALL_REGISTERED, 2), eventChip(event(registered = true, registrations = 2, participants = 2)))
        assertEquals(EventChip(ChipKind.INFO, EventChipText.NOT_YET), eventChip(event(open = false, status = "noch_nicht_offen")))
        assertEquals(
            EventChip(ChipKind.INFO, EventChipText.NOT_YET_FROM, date = "Fr 1.1.2027"),
            eventChip(event(open = false, status = "noch_nicht_offen", opensAt = "2027-01-01T08:00:00Z")),
        )
    }

    @Test
    fun theDateLinesAreShortAndKeepTheYearOnlyWhenItIsNotThisOne() {
        val timed = Program("a", "T", "aktiv", false, "2026-12-16T13:00:00Z", "2026-12-16T15:30:00Z")
        assertEquals("Mi 16.12., 14:00 bis 16:30", eventWhen(timed, "bis", LocalDate.of(2026, 12, 5)))
        val camp = Program("b", "T", "aktiv", true, dayFrom = "2027-04-09", dayTo = "2027-04-11")
        assertEquals("Fr 9.4. bis So 11.4.2027", eventWhen(camp, "bis", LocalDate.of(2026, 12, 5)))
        assertEquals("Sa 1.5.2027", eventWhen(Program("c", "T", "aktiv", true, dayFrom = "2027-05-01", dayTo = "2027-05-01"), "bis", LocalDate.of(2026, 12, 5)))
        assertEquals("", eventWhen(Program("d", "T", "aktiv", false), "bis", LocalDate.of(2026, 12, 5)))
        assertEquals("Fr 11.12., 20:00", eventDeadlineShort("2026-12-11T19:00:00Z"))
        assertEquals("kein Datum", eventDeadlineShort("kein Datum"))
    }

    @Test
    fun everyFailureHasItsOwnSentenceAndRetryOnlyWhereItCanHelp() {
        assertEquals(EventFailure.CLOSED, eventFailure(ApiError.REGISTRATION_CLOSED, false))
        assertEquals(EventFailure.NOT_TARGET, eventFailure(ApiError.FORBIDDEN, false))
        assertEquals(EventFailure.GONE, eventFailure(ApiError.NOT_FOUND, false))
        assertEquals(EventFailure.TOO_MANY, eventFailure(ApiError.TOO_MANY_REQUESTS, false))
        assertEquals(EventFailure.OFFLINE, eventFailure(ApiError.NETWORK, false))
        assertEquals(EventFailure.REJECTED, eventFailure(ApiError.UNKNOWN, true))
        assertEquals(EventFailure.OTHER, eventFailure(ApiError.UNKNOWN, false))
        val retry = EventFailure.entries.filter { it.retryable() }.toSet()
        assertEquals(setOf(EventFailure.OFFLINE, EventFailure.TOO_MANY, EventFailure.OTHER), retry)
    }

    @Test
    fun givenAnswersStayReadableAsText() {
        val yesNo = EventField("a", "Allein nach Hause?", "ja_nein", required = true)
        val text = EventField("b", "Farbe", "text")
        assertEquals("Ja", answerShown(yesNo, JsonPrimitive(true), "Ja", "Nein"))
        assertEquals("Nein", answerShown(yesNo, JsonPrimitive(false), "Ja", "Nein"))
        assertEquals("blau", answerShown(text, JsonPrimitive("blau"), "Ja", "Nein"))
        assertNull(answerShown(text, JsonPrimitive("  "), "Ja", "Nein"))
        assertNull(answerShown(text, null, "Ja", "Nein"))
    }

    @Test
    fun theDayOfRegistrationIsShortAndEmptyWithoutTime() {
        assertEquals("Do 3.12.", registrationDay("2026-12-03T10:00:00Z"))
        assertNull(registrationDay(null))
        assertNull(registrationDay("gestern"))
    }

    @Test
    fun thePickedDayReadsShortWithTheYearOnlyWhenItIsAnotherOne() {
        val today = LocalDate.of(2026, 12, 5)
        assertEquals("Sa 12.12.", pickedDay(LocalDate.of(2026, 12, 12), today))
        assertEquals("Sa 20.3.2027", pickedDay(LocalDate.of(2027, 3, 20), today))
    }

    @Test
    fun pastDaysCannotBePickedInTheDateDialog() {
        val today = LocalDate.of(2026, 12, 5)
        fun millis(day: LocalDate) = day.atStartOfDay(ZoneId.of("UTC")).toInstant().toEpochMilli()
        assertTrue(isSelectableDay(millis(today), today))
        assertTrue(isSelectableDay(millis(today.plusDays(30)), today))
        assertFalse(isSelectableDay(millis(today.minusDays(1)), today))
    }
}
