package io.github.sorry4nothing.cevios.ui

import androidx.compose.ui.semantics.LiveRegionMode
import java.time.LocalDate
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Die Logik der Bausteine: Zustandswahl, Beschriftungen und Grössen, ohne Oberfläche. */
class ComponentLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    // --- Grössen -------------------------------------------------------------------------------------------------------

    @Test
    fun metricsGrowLinearlyUpToTwoHundredPercent() {
        assertEquals(48f, Metrics.roundButton.at(1f), 0f)
        assertEquals(56f, Metrics.roundButton.at(2f), 0f)
        assertEquals(52f, Metrics.roundButton.at(1.5f), 0.001f)
        // Darüber und darunter bleibt es bei den Grenzwerten.
        assertEquals(56f, Metrics.roundButton.at(3f), 0f)
        assertEquals(48f, Metrics.roundButton.at(0.85f), 0f)
    }

    @Test
    fun designMetricsMatchTheDesignSystem() {
        assertEquals(68f to 84f, Metrics.dock.normal to Metrics.dock.atLarge)
        assertEquals(56f to 72f, Metrics.primaryButton.normal to Metrics.primaryButton.atLarge)
        assertEquals(48f to 64f, Metrics.pill.normal to Metrics.pill.atLarge)
        assertEquals(52f to 72f, Metrics.textField.normal to Metrics.textField.atLarge)
        assertEquals(20f to 28f, Metrics.count.normal to Metrics.count.atLarge)
    }

    @Test
    fun avatarsFollowTheDesignAtTwoHundredPercent() {
        assertEquals(32f, avatarSize(32f, 1f), 0f)
        assertEquals(48f, avatarSize(32f, 2f), 0f)
        assertEquals(52f, avatarSize(40f, 2f), 0f)
        assertEquals(96f, avatarSize(72f, 2f), 0f)
        assertEquals(32f, avatarSize(24f, 2f), 0.001f)
    }

    @Test
    fun columnsStackWithLargeText() {
        assertFalse(stacksAt(1.0f))
        assertFalse(stacksAt(1.3f))
        assertTrue(stacksAt(1.5f))
        assertFalse(timelineStacks(1.5f))
        assertTrue(timelineStacks(2f))
    }

    @Test
    fun bubblesGetWiderWithLargeText() {
        assertEquals(0.82f, bubbleMaxWidthFraction(1f), 0f)
        assertEquals(0.94f, bubbleMaxWidthFraction(2f), 0.0001f)
    }

    // --- Knöpfe, Chips, Felder -----------------------------------------------------------------------------------------

    @Test
    fun theButtonWordChangesOnlyWhileLoadingWithALoadingWord() {
        assertEquals("Zusage senden", buttonLabel("Zusage senden", false, "Wird gesendet …"))
        assertEquals("Wird gesendet …", buttonLabel("Zusage senden", true, "Wird gesendet …"))
        assertEquals("Zusage senden", buttonLabel("Zusage senden", true, null))
    }

    @Test
    fun everyChipHasAToneAndTheSendingWordsAreFixed() {
        ChipKind.entries.forEach { it.tone() }
        assertEquals(ChipTone.SUCCESS, ChipKind.SENT.tone())
        assertEquals(ChipTone.SUCCESS, ChipKind.YES.tone())
        assertEquals(ChipTone.ERROR, ChipKind.CONFLICT.tone())
        assertEquals(ChipTone.ERROR, ChipKind.REJECTED.tone())
        assertEquals(ChipTone.WARNING, ChipKind.WAITING.tone())
        assertEquals(ChipTone.WARNING, ChipKind.STAND.tone())
        assertEquals(ChipTone.GROUP, ChipKind.AGE_GROUP.tone())
        // Ein Zustand ist nie nur Farbe: Alle ausser der Gruppe haben ein Icon.
        ChipKind.entries.filter { it != ChipKind.AGE_GROUP }.forEach { assertTrue("$it braucht ein Icon", it.icon != null) }
        // Das feste Wortset «Senden und Stand».
        assertTrue(ChipKind.WAITING.defaultText != null && ChipKind.SENT.defaultText != null)
        assertTrue(ChipKind.CONFLICT.defaultText != null && ChipKind.REJECTED.defaultText != null)
        assertNull(ChipKind.STAND.defaultText)
        assertEquals(2, MAX_CHIPS_PER_CARD)
    }

    @Test
    fun fieldStateFollowsThePriorityErrorBeforeFocus() {
        assertEquals(FieldState.REST, fieldState(enabled = true, focused = false, error = null))
        assertEquals(FieldState.FOCUS, fieldState(enabled = true, focused = true, error = null))
        assertEquals(FieldState.ERROR, fieldState(enabled = true, focused = true, error = "Der Titel fehlt."))
        assertEquals(FieldState.LOCKED, fieldState(enabled = false, focused = false, error = null))
        assertEquals("44 / 300", fieldCounter(44, 300))
    }

    @Test
    fun fewValuesAreShownAsPillsAndManyInASheetWithSearch() {
        assertTrue(fitsAsPills(2))
        assertTrue(fitsAsPills(5))
        assertFalse(fitsAsPills(6))
        assertFalse(needsSearch(5))
        assertTrue(needsSearch(6))
        assertFalse(needsSearch(9, SEARCH_FROM_MORE_SHEET))
        assertTrue(needsSearch(10, SEARCH_FROM_MORE_SHEET))
    }

    // --- Rückmeldung ---------------------------------------------------------------------------------------------------

    @Test
    fun errorsAreAssertiveEverythingElsePolite() {
        assertEquals(LiveRegionMode.Assertive, NoticeKind.ERROR.liveRegionMode())
        assertEquals(LiveRegionMode.Polite, NoticeKind.INFO.liveRegionMode())
        assertEquals(LiveRegionMode.Polite, NoticeKind.WARNING.liveRegionMode())
        assertEquals(LiveRegionMode.Polite, NoticeKind.SUCCESS.liveRegionMode())
    }

    @Test
    fun theStandBarShowsOneStateInAFixedOrder() {
        assertEquals(StandKind.NONE, standKind(0, 0, false))
        assertEquals(StandKind.OFFLINE, standKind(0, 0, true))
        assertEquals(StandKind.WAITING_OFFLINE, standKind(0, 2, true))
        assertEquals(StandKind.SENDING, standKind(0, 2, false))
        // Entscheidungen gehen vor allem anderen.
        assertEquals(StandKind.NEEDS_YOU, standKind(1, 2, true))
    }

    @Test
    fun theStandTimeIsHoursAndMinutes() {
        assertEquals("00:00", standTime(0L, ZoneOffset.UTC))
        assertEquals("14:05", standTime((14 * 60 + 5) * 60_000L, ZoneOffset.UTC))
        assertEquals("15:05", standTime((14 * 60 + 5) * 60_000L, ZoneOffset.ofHours(1)))
    }

    @Test
    fun theSkeletonStaysQuietThenAnnouncesThenAdmitsItIsSlow() {
        assertEquals(SkeletonPhase.QUIET, skeletonPhase(0))
        assertEquals(SkeletonPhase.QUIET, skeletonPhase(999))
        assertEquals(SkeletonPhase.ANNOUNCED, skeletonPhase(1_000))
        assertEquals(SkeletonPhase.ANNOUNCED, skeletonPhase(3_999))
        assertEquals(SkeletonPhase.SLOW, skeletonPhase(4_000))
    }

    @Test
    fun theLockLayerShowsAfter250MillisecondsAndSaysSlowAfterFourSeconds() {
        assertFalse(busyVisible(249))
        assertTrue(busyVisible(250))
        assertFalse(busySlow(3_999))
        assertTrue(busySlow(4_000))
    }

    // --- Fenster -------------------------------------------------------------------------------------------------------

    @Test
    fun theRuleTableChoosesTheWindow() {
        assertEquals(WindowKind.DIALOG, windowFor(WindowNeed.CONFIRM))
        assertEquals(WindowKind.DIALOG, windowFor(WindowNeed.SHORT_INPUT))
        assertEquals(WindowKind.SHEET, windowFor(WindowNeed.CHOOSE))
        assertEquals(WindowKind.SHEET, windowFor(WindowNeed.ACTIONS_FOR_OBJECT))
        assertEquals(WindowKind.SHEET, windowFor(WindowNeed.SHORT_FORM, fieldCount = 3))
        assertEquals(WindowKind.PAGE, windowFor(WindowNeed.SHORT_FORM, fieldCount = 4))
        assertEquals(WindowKind.MENU, windowFor(WindowNeed.SWITCH_AREA))
        assertEquals(WindowKind.PAGE, windowFor(WindowNeed.LONG_FORM))
    }

    @Test
    fun frequentReversibleActionsOfferUndoAndRareOnesAsk() {
        assertEquals(Confirmation.UNDO, confirmationFor(frequent = true, reversible = true))
        assertEquals(Confirmation.QUESTION, confirmationFor(frequent = false, reversible = true))
        assertEquals(Confirmation.QUESTION, confirmationFor(frequent = true, reversible = false))
        assertEquals(Confirmation.NONE, confirmationFor(frequent = false, reversible = false, losesNothing = true))
    }

    @Test
    fun dangerousSheetActionsComeLast() {
        val order = listOf(SheetAction("Entfernen", {}, danger = true), SheetAction("Öffnen", {}), SheetAction("Senden", {})).dangerLast().map { it.label }
        assertEquals(listOf("Öffnen", "Senden", "Entfernen"), order)
    }

    // --- Navigation und Kopf -------------------------------------------------------------------------------------------

    @Test
    fun spokenSentencesAreSpecific() {
        assertEquals("Profil", profileButtonDescription("Profil", "Neues", hasNews = false))
        assertEquals("Profil, Neues", profileButtonDescription("Profil", "Neues", hasNews = true))
        assertEquals("Bereich: Lager. Wechseln", modePillDescription("Bereich: Lager. Wechseln", ", Neues im Bereich Programme", hasNews = false))
        assertEquals("Bereich: Lager. Wechseln, Neues im Bereich Programme", modePillDescription("Bereich: Lager. Wechseln", ", Neues im Bereich Programme", hasNews = true))
        // Die Zahl am Chat ist stumm: Ihr Satz steht am Ziel.
        assertEquals("3 ungelesene Nachrichten", dockStateText("3 ungelesene Nachrichten", "Neues"))
        assertEquals("Neues", dockStateText(null, "Neues"))
        assertNull(dockStateText(null, null))
    }

    // --- Muster --------------------------------------------------------------------------------------------------------

    @Test
    fun theYearShowsOnlyOutsideTheCurrentYear() {
        val today = LocalDate.of(2026, 12, 5)
        assertEquals("Dezember", monthHeading(LocalDate.of(2026, 12, 12), today))
        assertEquals("Januar 2027", monthHeading(LocalDate.of(2027, 1, 9), today))
        assertEquals("Januar 2025", monthHeading(LocalDate.of(2025, 1, 9), today))
    }

    @Test
    fun aNewMonthHeadingStartsAtTheFirstDayAndEveryChange() {
        val dec = LocalDate.of(2026, 12, 12)
        assertTrue(startsNewMonth(null, dec))
        assertFalse(startsNewMonth(LocalDate.of(2026, 12, 5), dec))
        assertTrue(startsNewMonth(dec, LocalDate.of(2027, 1, 9)))
        // Gleicher Monat in einem anderen Jahr ist ein neuer Abschnitt.
        assertTrue(startsNewMonth(LocalDate.of(2026, 12, 5), LocalDate.of(2027, 12, 5)))
        assertFalse(startsNewMonth(dec, null))
    }

    @Test
    fun theChatCounterAppearsFrom1800Characters() {
        assertNull(chatCounter(0, 2000))
        assertNull(chatCounter(1_799, 2000))
        assertEquals("1800 / 2000", chatCounter(1_800, 2000))
        assertEquals("1820 / 2000", chatCounter(1_820, 2000))
    }

    @Test
    fun aBubbleIsReadAsOneSentence() {
        assertEquals("Lea: Wer bringt Laternen? 14:02", bubbleSpokenText("Lea", "Wer bringt Laternen?", "14:02", null))
        assertEquals("Ich bringe sie. 14:03, gesendet", bubbleSpokenText(null, "Ich bringe sie.", "14:03", "Gesendet"))
        assertEquals("Ich bringe sie. 14:03", bubbleSpokenText("  ", "Ich bringe sie.", "14:03", null))
        // Ohne Zeit (noch nicht beim Server) steht nur der Zustand.
        assertEquals("Ich bringe sie. Nicht gesendet", bubbleSpokenText(null, "Ich bringe sie.", "", "Nicht gesendet"))
    }

    @Test
    fun theLineUnderABubbleHasTimeAndStateInSmallLetters() {
        assertEquals("13:10, gesendet", bubbleMeta("13:10", "Gesendet"))
        assertEquals("13:10", bubbleMeta("13:10", null))
        assertEquals("Wird gesendet …", bubbleMeta("", "Wird gesendet …"))
        assertEquals("", bubbleMeta("", null))
    }

    @Test
    fun aConflictFieldSaysDifferentInWordsNotJustColor() {
        assertEquals("Titel: Küche putzen, anders", conflictFieldSpoken("Titel", "Küche putzen", true, "anders"))
        assertEquals("Frist: Fr 11.12.", conflictFieldSpoken("Frist", "Fr 11.12.", false, "anders"))
    }

    @Test
    fun theProgressIsAPercentOnlyWithAKnownSize() {
        assertEquals(0, progressPercent(0, 200))
        assertEquals(45, progressPercent(90, 200))
        assertEquals(100, progressPercent(500, 200))
        assertNull(progressPercent(10, null))
        assertNull(progressPercent(10, 0))
    }

    @Test
    fun theRsvpFollowsTapThenLoadThenSent() {
        assertEquals(RsvpPhase.OPEN, rsvpPhase(isOpen = true, pendingAnswer = null, sentAt = null))
        assertEquals(RsvpPhase.SAVING, rsvpPhase(isOpen = true, pendingAnswer = true, sentAt = null))
        assertEquals(RsvpPhase.SENT, rsvpPhase(isOpen = true, pendingAnswer = null, sentAt = "14:32"))
        // Geschlossen: keine Pillen, egal was sonst gilt.
        assertEquals(RsvpPhase.CLOSED, rsvpPhase(isOpen = false, pendingAnswer = null, sentAt = "14:32"))
        assertEquals("Ja, Lia", rsvpPillDescription("Ja", "Lia"))
        assertEquals("Nein, Lia", rsvpPillDescription("Nein", "Lia"))
    }
}
