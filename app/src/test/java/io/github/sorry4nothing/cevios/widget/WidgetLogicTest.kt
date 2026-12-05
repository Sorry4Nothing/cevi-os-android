package io.github.sorry4nothing.cevios.widget

import io.github.sorry4nothing.cevios.lager.Camp
import io.github.sorry4nothing.cevios.lager.CampWidgetDuty
import io.github.sorry4nothing.cevios.lager.CampWidgetState
import io.github.sorry4nothing.cevios.lager.CampWidgetTasks
import io.github.sorry4nothing.cevios.lager.EmergencyContact
import io.github.sorry4nothing.cevios.programs.Program
import io.github.sorry4nothing.cevios.programs.ProgramChild
import io.github.sorry4nothing.cevios.programs.ProgramTag
import io.github.sorry4nothing.cevios.programs.SWISS_ZONE
import io.github.sorry4nothing.cevios.push.PushTarget
import io.github.sorry4nothing.cevios.push.WidgetArea
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.time.Instant
import java.time.LocalDate
import java.util.concurrent.TimeUnit

/** Welcher Zustand bei welchen Daten, wie die Zeilen in die Grösse passen und wohin ein Tippen führt. */
class WidgetLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val now = Instant.parse("2026-12-05T13:05:00Z")
    private val programs = WidgetContent.Programs(listOf(ProgramRow("a", "Waldweihnacht", LocalDate.of(2026, 12, 12), "14:00", "Schulhaus", null)))
    private val snapshot = Snapshot(programs, now.minusSeconds(60 * 60))

    private fun resolve(kind: WidgetKind, outcome: LoadOutcome, previous: Snapshot? = null, locked: Boolean = false, keyguard: Boolean = false) =
        resolveScreen(kind, outcome, previous, now, locked, keyguard)

    // ---- Zustände ----

    @Test
    fun loadedDataShowsFreshAndIsKept() {
        val (screen, kept) = resolve(WidgetKind.PROGRAM, LoadOutcome.Loaded(programs))
        assertEquals(Freshness.FRESH, (screen as WidgetScreen.Showing).stand.freshness)
        assertEquals(programs, kept?.content)
        assertEquals(now, kept?.loadedAt)
    }

    @Test
    fun emptyContentStillShowsWithStand() {
        val (screen, _) = resolve(WidgetKind.PROGRAM, LoadOutcome.Loaded(WidgetContent.Programs(emptyList())))
        assertTrue((screen as WidgetScreen.Showing).content.isEmpty)
        assertTrue(WidgetContent.Chat(0, 0).isEmpty)
        assertTrue(WidgetContent.Tasks("c", 0, 0, 0, null).isEmpty)
        assertFalse(WidgetContent.Tasks("c", 1, 0, 0, null).isEmpty)
        assertTrue(WidgetContent.CampToday("c", null, 8, 3, null, null, null).isEmpty)
        assertFalse(WidgetContent.Emergency(null).isEmpty)
    }

    @Test
    fun noNetworkShowsTheTimeOfTheLastStandAndAWarningAfterTwoHours() {
        val (screen, kept) = resolve(WidgetKind.PROGRAM, LoadOutcome.Offline, snapshot)
        screen as WidgetScreen.Showing
        assertEquals(Freshness.OFFLINE, screen.stand.freshness)
        assertEquals(snapshot.loadedAt.atZone(SWISS_ZONE), screen.stand.at)
        assertEquals(snapshot, kept)
        // Genau zwei Stunden gelten schon als veraltet, knapp darunter nicht.
        assertEquals(Freshness.STALE, ((resolve(WidgetKind.PROGRAM, LoadOutcome.Offline, Snapshot(programs, now.minusSeconds(2 * 3600)))).first as WidgetScreen.Showing).stand.freshness)
        assertEquals(Freshness.OFFLINE, ((resolve(WidgetKind.PROGRAM, LoadOutcome.Offline, Snapshot(programs, now.minusSeconds(2 * 3600 - 1)))).first as WidgetScreen.Showing).stand.freshness)
    }

    @Test
    fun anErrorWithAStandIsAlwaysReloadFailedNotNoNetwork() {
        val recent = (resolve(WidgetKind.PROGRAM, LoadOutcome.Failed, snapshot).first as WidgetScreen.Showing).stand
        assertEquals(Freshness.STALE, recent.freshness)
        val old = (resolve(WidgetKind.PROGRAM, LoadOutcome.Failed, Snapshot(programs, now.minusSeconds(3 * 3600 + 120))).first as WidgetScreen.Showing).stand
        assertEquals(Freshness.STALE, old.freshness)
        assertEquals(3, old.hours)
    }

    @Test
    fun withoutMemoryNoNetworkShowsNoDataAndAnErrorShowsFailed() {
        assertEquals(WidgetScreen.NeverOpened(offline = true), resolve(WidgetKind.CALENDAR, LoadOutcome.Offline).first)
        assertEquals(WidgetScreen.Failed, resolve(WidgetKind.CALENDAR, LoadOutcome.Failed).first)
        assertNull(resolve(WidgetKind.CALENDAR, LoadOutcome.Offline).second)
    }

    @Test
    fun signedOutDropsEverything() {
        val (screen, kept) = resolve(WidgetKind.PROGRAM, LoadOutcome.NotSignedIn, snapshot)
        assertEquals(WidgetScreen.SignedOut, screen)
        assertNull(kept)
        // Auch bei App-Sperre: Das Widget sagt «Melde dich an», nie etwas über Daten.
        assertEquals(WidgetScreen.SignedOut, resolve(WidgetKind.CHAT, LoadOutcome.NotSignedIn, snapshot, locked = true).first)
    }

    @Test
    fun noCampShowsNoCampForCampWidgetsAndNoAccessForAChildAccount() {
        for (kind in WidgetKind.entries.filter { it.needsCamp }) {
            assertEquals(WidgetScreen.NoCamp, resolve(kind, LoadOutcome.NoCamp).first)
        }
        assertEquals(setOf(WidgetKind.CAMP_TODAY, WidgetKind.TASKS), WidgetKind.entries.filter { it.needsCamp }.toSet())
        assertEquals(WidgetScreen.NoAccess, resolve(WidgetKind.CHAT, LoadOutcome.NoAccess).first)
    }

    @Test
    fun aLockedAppShowsOnlyTheSentenceAndKeepsNothing() {
        for (kind in WidgetKind.entries.filter { it != WidgetKind.EMERGENCY }) {
            for (outcome in listOf(LoadOutcome.Loaded(programs), LoadOutcome.Offline, LoadOutcome.Failed, LoadOutcome.NoCamp)) {
                val (screen, kept) = resolve(kind, outcome, snapshot, locked = true)
                assertEquals("$kind $outcome", WidgetScreen.Locked, screen)
                assertNull(kept)
            }
        }
    }

    @Test
    fun theLockScreenShowsOnlyNumbersAndTimes() {
        val (screen, kept) = resolve(WidgetKind.PROGRAM, LoadOutcome.Loaded(programs), keyguard = true)
        screen as WidgetScreen.LockScreen
        assertEquals(listOf(LocalDate.of(2026, 12, 12) to "14:00"), screen.redacted.whens)
        assertFalse(screen.toString().contains("Waldweihnacht"))
        assertFalse(screen.toString().contains("Schulhaus"))
        assertEquals(programs, kept?.content)
        // Ein Widget, das erst später auf den Sperrbildschirm kommt, wird aus dem Stand im Speicher geschwärzt.
        val shown = WidgetScreen.Showing(programs, Stand(Freshness.FRESH, now.atZone(SWISS_ZONE)))
        assertTrue(forHost(shown, keyguard = true) is WidgetScreen.LockScreen)
        assertEquals(shown, forHost(shown, keyguard = false))
        // Ohne Netz oder veraltet zeigt das Widget ohnehin keinen Inhalt.
        val stale = WidgetScreen.Showing(programs, Stand(Freshness.STALE, now.atZone(SWISS_ZONE), 3))
        assertEquals(stale, forHost(stale, keyguard = true))
    }

    @Test
    fun theEmergencyRowsStayUsableLockedOfflineSignedOutAndWithoutCamp() {
        val loaded = WidgetContent.Emergency("camp", listOf(DialLine("Lagerleitung", "000")))
        val fresh = Stand(Freshness.FRESH, now.atZone(SWISS_ZONE))
        assertEquals(WidgetScreen.Showing(loaded, fresh), resolve(WidgetKind.EMERGENCY, LoadOutcome.Loaded(loaded), locked = true, keyguard = true).first)
        val offline = resolve(WidgetKind.EMERGENCY, LoadOutcome.Offline, Snapshot(loaded, now.minusSeconds(60))).first as WidgetScreen.Showing
        assertEquals(WidgetContent.Emergency("camp", loaded.extra, EmergencyNote.OFFLINE), offline.content)
        assertEquals(WidgetContent.Emergency(null, note = EmergencyNote.OFFLINE), (resolve(WidgetKind.EMERGENCY, LoadOutcome.Offline).first as WidgetScreen.Showing).content)
        assertEquals(WidgetContent.Emergency(null, note = EmergencyNote.NO_CAMP), (resolve(WidgetKind.EMERGENCY, LoadOutcome.NoCamp).first as WidgetScreen.Showing).content)
        assertEquals(WidgetContent.Emergency(null), (resolve(WidgetKind.EMERGENCY, LoadOutcome.NotSignedIn).first as WidgetScreen.Showing).content)
        // Ein Serverfehler lässt die Zeilen stehen, mit den Nummern von vorher.
        assertEquals(WidgetContent.Emergency("camp", loaded.extra), (resolve(WidgetKind.EMERGENCY, LoadOutcome.Failed, Snapshot(loaded, now)).first as WidgetScreen.Showing).content)
    }

    // ---- Redaktion ----

    @Test
    fun redactionKeepsKindTimeAndCounterOnly() {
        assertEquals(Redacted(WidgetKind.CHAT, counter = 3), redact(WidgetContent.Chat(3, 2)))
        assertEquals(Redacted(WidgetKind.TASKS, counter = 3, secondary = 1), redact(WidgetContent.Tasks("c", 3, 1, 0, LocalDate.of(2026, 12, 20))))
        assertEquals(
            Redacted(WidgetKind.CAMP_TODAY, counter = 2, day = 2, days = 14),
            redact(WidgetContent.CampToday("c", 2, 14, -1, DutyLine("Küche", "07:00"), 2, WeatherWarning.THUNDER)),
        )
        val calendar = redact(WidgetContent.Calendar(9, 4, listOf(CalendarRow("x", "Titel", LocalDate.of(2026, 12, 12), "14:00"))))
        assertEquals(4, calendar.counter)
        assertTrue(calendar.whens.isEmpty())
        assertEquals(Redacted(WidgetKind.PROGRAM, whens = listOf(LocalDate.of(2026, 12, 12) to "14:00")), redact(programs))
    }

    // ---- Zusagen ohne Namen ----

    private fun program(children: List<ProgramChild> = emptyList(), own: String? = null) =
        Program(id = "p", title = "T", status = "aktiv", allDay = false, children = children, ownRegistration = own)

    @Test
    fun statusCountsChildrenAndNeverNamesThem() {
        assertEquals(ProgramStatus(ProgramState.CHILDREN_OPEN, 1), programStatus(program(listOf(ProgramChild("1", "Vorname", null), ProgramChild("2", "Anderer", "ja")))))
        assertEquals(ProgramStatus(ProgramState.CHILDREN_NO, 1), programStatus(program(listOf(ProgramChild("1", "Vorname", "nein"), ProgramChild("2", "Anderer", "ja")))))
        assertEquals(ProgramStatus(ProgramState.ALL_YES, 2), programStatus(program(listOf(ProgramChild("1", "Vorname", "ja"), ProgramChild("2", "Anderer", "ja")))))
        assertEquals(ProgramStatus(ProgramState.CHILDREN_OPEN, 2), programStatus(program(listOf(ProgramChild("1", "A", null), ProgramChild("2", "B", "offen")))))
    }

    @Test
    fun leadersGetTheirOwnStatusAndOpenComesFirst() {
        assertEquals(ProgramStatus(ProgramState.YOU_YES), programStatus(program(own = "ja")))
        assertEquals(ProgramStatus(ProgramState.YOU_NO), programStatus(program(own = "nein")))
        assertEquals(ProgramStatus(ProgramState.YOU_OPEN), programStatus(program(own = "offen")))
        assertEquals(ProgramStatus(ProgramState.YOU_OPEN), programStatus(program(listOf(ProgramChild("1", "A", "ja")), own = "offen")))
        assertEquals(ProgramStatus(ProgramState.CHILDREN_OPEN, 1), programStatus(program(listOf(ProgramChild("1", "A", null)), own = "ja")))
        assertNull(programStatus(program()))
    }

    @Test
    fun aChildAccountGetsNoStatus() {
        val withChildren = program(listOf(ProgramChild("1", "A", null)), own = "offen")
        assertEquals(ProgramState.CHILDREN_OPEN, programRow(withChildren).status?.state)
        assertNull(programRow(withChildren, withStatus = false).status)
    }

    // ---- Daten zu Inhalt ----

    @Test
    fun calendarListsEachTermOnceAndCountsTheNextThirtyDays() {
        val today = LocalDate.of(2026, 12, 5)
        fun day(id: String, date: String) = Program(id = id, title = id, status = "aktiv", allDay = true, dayFrom = date, dayTo = date, tags = listOf(ProgramTag("1", "Wölfe", "stufe")))
        val a = day("a", "2026-12-12")
        val content = calendarContent(listOf(a, a, day("b", "2027-01-04"), day("c", "2027-01-05"), day("d", "2027-03-01")), limit = 1, today = today)
        assertEquals(4, content.total)
        // Bis und mit 4. Januar sind es 30 Tage.
        assertEquals(2, content.inThirtyDays)
        assertEquals(1, content.rows.size)
        assertNull(content.rows.single().time)
    }

    private fun widgetState(daysToStart: Int, daysToEnd: Int, duties: List<CampWidgetDuty>? = null, important: Int? = null, tasks: CampWidgetTasks? = null) =
        CampWidgetState("2026-12-05", daysToStart, daysToEnd, duties, important, tasks)

    @Test
    fun campDayCountsFromOneAndIsNullOutsideTheCamp() {
        // Tag 2 von 14: gestern war der erste Tag, in 12 Tagen ist der letzte.
        assertEquals(2 to 14, campDay(-1, 12))
        assertEquals(1 to 8, campDay(0, 7))
        assertEquals(8 to 8, campDay(-7, 0))
        assertEquals(null to 8, campDay(1, 8))
        assertEquals(null to 8, campDay(-8, -1))
    }

    @Test
    fun theCampWidgetShowsNumbersAndTheDutyNeverTheTexts() {
        val state = widgetState(-1, 12, listOf(CampWidgetDuty("Küche", "07:00"), CampWidgetDuty("Abwasch", "12:00")), important = 2)
        val content = campTodayContent("c", state, WeatherWarning.THUNDER)
        assertEquals(WidgetContent.CampToday("c", 2, 14, -1, DutyLine("Küche", "07:00"), 2, WeatherWarning.THUNDER), content)
        // Vor dem Lager und danach gibt es keine Wetterwarnung und kein «Tag».
        val before = campTodayContent("c", widgetState(3, 10), WeatherWarning.RAIN)
        assertNull(before.day)
        assertNull(before.weather)
        assertTrue(before.isEmpty)
        assertEquals(3, before.daysToStart)
        assertNull(campTodayContent("c", widgetState(-1, 12), null).duty)
    }

    @Test
    fun weatherUsesTheMostImportantWarning() {
        assertEquals(WeatherWarning.THUNDER, WeatherWarning.first(listOf("boeen", "gewitter")))
        assertEquals(WeatherWarning.GUSTS, WeatherWarning.first(listOf("hitze", "boeen")))
        assertNull(WeatherWarning.first(listOf("unbekannt")))
        assertNull(WeatherWarning.first(emptyList()))
    }

    @Test
    fun tasksAreOnlyNumbersAndANextDate() {
        val tasks = tasksContent("c", widgetState(-1, 12, tasks = CampWidgetTasks(3, 1, 2, "2026-12-20")))
        assertEquals(WidgetContent.Tasks("c", 3, 1, 2, LocalDate.of(2026, 12, 20)), tasks)
        // Ohne Leserecht für Aufgaben gibt es das Widget nicht.
        assertNull(tasksContent("c", widgetState(-1, 12)))
        assertNull(tasksContent("c", widgetState(-1, 12, tasks = CampWidgetTasks(0, 0, 0, "kaputt")))?.nextDue)
    }

    private fun contact(role: String, name: String, phone: String?) = EmergencyContact(source = "lager", role = role, name = name, phone = phone)

    @Test
    fun emergencyLinesCarryTheFunctionNeverTheName() {
        val lines = emergencyLines(
            listOf(
                contact("Lagerleitung", "NAME-A", "+41 00 000 00 00"),
                contact("Küche", "NAME-B", null),
                contact("Lagerarzt", "NAME-C", "044 000 00 00"),
                contact("Kasse", "NAME-D", "044 000 00 01"),
            ),
        )
        assertEquals(listOf("Lagerleitung", "Lagerarzt"), lines.map { it.role })
        assertFalse(lines.toString().contains("NAME-"))
    }

    private fun camp(id: String, status: String = "aktiv") =
        Camp(id = id, title = "Lager $id", from = "2027-07-17", until = "2027-07-24", status = status, roleName = "leitung")

    @Test
    fun pickCampTakesTheChosenActiveCampElseTheFirstActive() {
        val camps = listOf(camp("alt", status = "abgeschlossen"), camp("a"), camp("b"))
        assertEquals("b", pickCamp(camps, "b")?.id)
        assertEquals("a", pickCamp(camps, "alt")?.id)
        assertEquals("a", pickCamp(camps, null)?.id)
        assertNull(pickCamp(listOf(camp("alt", status = "archiviert")), null))
    }

    @Test
    fun meetingPlaceIsTheFirstLineWithoutNumbers() {
        assertEquals("Pfadiheim, Eingang Nord", meetingPlace("Pfadiheim, Eingang Nord\nKontakt +41 00 000 00 00"))
        assertEquals("Bahnhof", meetingPlace("079 000 00 00\nBahnhof"))
        assertNull(meetingPlace("Anruf 044 000 00 00"))
        assertNull(meetingPlace(null))
        assertEquals("a".repeat(79) + "…", meetingPlace("a".repeat(100)))
    }

    @Test
    fun datesReadLikeTheBoards() {
        assertEquals("Sa 12.12., 14:00", whenBig(LocalDate.of(2026, 12, 12), "14:00"))
        assertEquals("Sa 12.12.", whenBig(LocalDate.of(2026, 12, 12), null))
        assertEquals("Sa 9.1.", dayShort(LocalDate.of(2027, 1, 9)))
        assertEquals("17. bis 24. Juli 2027", campDates("2027-07-17", "2027-07-24"))
        assertEquals("30. Juni bis 3. Juli 2027", campDates("2027-06-30", "2027-07-03"))
        assertEquals("", campDates("kaputt", "2027-07-03"))
    }

    @Test
    fun theStandIsRelatedToToday() {
        val today = java.time.ZonedDateTime.of(2026, 12, 5, 14, 5, 0, 0, SWISS_ZONE)
        assertEquals(StandDay.TODAY, standDay(today.withHour(9).withMinute(12), today))
        assertEquals(StandDay.YESTERDAY, standDay(today.minusDays(1).withHour(18).withMinute(40), today))
        assertEquals(StandDay.EARLIER, standDay(today.minusDays(3), today))
    }

    // ---- Zeilen und Grösse (die Grössen des Entwurfs: 172 × 172, 360 × 172, 360 × 360) ----

    @Test
    fun sizeClassesFollowTheDesignSizes() {
        assertEquals(SizeClass.SMALL, sizeClassOf(172, 172))
        assertEquals(SizeClass.MEDIUM, sizeClassOf(360, 172))
        assertEquals(SizeClass.LARGE, sizeClassOf(360, 360))
    }

    @Test
    fun rowsFitTheDesignAtTheDesignSizes() {
        assertEquals(1, layoutPlan(WidgetKind.CALENDAR, 172, 172).rows)
        assertEquals(2, layoutPlan(WidgetKind.CALENDAR, 360, 172).rows)
        assertEquals(4, layoutPlan(WidgetKind.CALENDAR, 360, 360).rows)
        assertEquals(1, layoutPlan(WidgetKind.EMERGENCY, 172, 172).rows)
        assertEquals(2, layoutPlan(WidgetKind.EMERGENCY, 360, 172).rows)
        assertEquals(4, layoutPlan(WidgetKind.EMERGENCY, 360, 360).rows)
        // Das Hauptwort steht in jeder Grösse einmal.
        for (kind in listOf(WidgetKind.PROGRAM, WidgetKind.CAMP_TODAY, WidgetKind.TASKS, WidgetKind.CHAT)) assertEquals(1, layoutPlan(kind, 360, 360).rows)
    }

    @Test
    fun optionsAndExtrasFollowTheSize() {
        val small = layoutPlan(WidgetKind.CAMP_TODAY, 172, 172)
        val medium = layoutPlan(WidgetKind.CAMP_TODAY, 360, 172)
        val large = layoutPlan(WidgetKind.CAMP_TODAY, 360, 360)
        assertFalse(small.showOptions)
        assertTrue(medium.showOptions)
        assertFalse(medium.showExtras)
        assertTrue(large.showExtras)
        // Der Ort des Programms steht nur gross, nie auf dem Sperrbildschirm.
        assertTrue(layoutPlan(WidgetKind.PROGRAM, 360, 360).showPlace)
        assertFalse(layoutPlan(WidgetKind.PROGRAM, 360, 172).showPlace)
        assertFalse(layoutPlan(WidgetKind.PROGRAM, 360, 360, keyguard = true).showPlace)
        assertTrue(layoutPlan(WidgetKind.PROGRAM, 360, 360, keyguard = true).keyguard)
    }

    @Test
    fun atTwoHundredPercentOnlyTheMainLineAndTheStandRemain() {
        for (kind in WidgetKind.entries) {
            val plan = layoutPlan(kind, 360, 172, fontScale = 2f)
            assertTrue("$kind", plan.compact)
            assertFalse("$kind", plan.showOptions)
            assertFalse("$kind", plan.showExtras)
            assertFalse("$kind", plan.showPlace)
        }
        assertFalse(layoutPlan(WidgetKind.PROGRAM, 360, 172, fontScale = 1.3f).compact)
        assertTrue(layoutPlan(WidgetKind.PROGRAM, 360, 172, fontScale = COMPACT_FONT_SCALE).compact)
        // Auch gross bleiben bei 200 % nur zwei Zeilen zum Anrufen.
        assertEquals(2, layoutPlan(WidgetKind.EMERGENCY, 360, 360, fontScale = 2f).rows)
        // Grössere Schrift macht die Zeilen höher: Es gibt nie mehr Zeilen, aber immer mindestens eine.
        assertTrue(layoutPlan(WidgetKind.CALENDAR, 360, 360, fontScale = 2f).rows <= layoutPlan(WidgetKind.CALENDAR, 360, 360).rows)
        assertEquals(1, layoutPlan(WidgetKind.CALENDAR, 360, 100, fontScale = 2f).rows)
    }

    // ---- Ziele ----

    @Test
    fun targetsBecomeTheSameExtrasAsPushes() {
        assertEquals("programm" to "id", intentExtras(WidgetTarget.Program("id")))
        assertEquals("widget_chat" to null, intentExtras(WidgetTarget.Chat))
        assertEquals("widget_programme" to null, intentExtras(WidgetTarget.Programs))
        assertEquals("widget_lager_heute" to "c", intentExtras(WidgetTarget.CampToday("c")))
        assertEquals("widget_lager_aufgaben" to null, intentExtras(WidgetTarget.CampTasks(null)))
        assertEquals("widget_lager_notfall" to "c", intentExtras(WidgetTarget.CampEmergency("c")))
    }

    private val uuid = "123e4567-e89b-12d3-a456-426614174000"

    @Test
    fun theAppBuildsTheTargetFromTypeAndIdAlsoOnColdStart() {
        for (target in listOf(WidgetTarget.Program(uuid), WidgetTarget.CampToday(uuid), WidgetTarget.CampTasks(uuid), WidgetTarget.CampEmergency(uuid), WidgetTarget.Chat, WidgetTarget.Programs)) {
            val (type, id) = intentExtras(target)
            assertTrue("$target", PushTarget.from(type, id) != null)
        }
        assertEquals(PushTarget.Program(uuid), PushTarget.from("programm", uuid))
        assertEquals(PushTarget.Area(WidgetArea.CAMP_TASKS, uuid), PushTarget.from("widget_lager_aufgaben", uuid))
        assertEquals(PushTarget.Area(WidgetArea.CHAT, null), PushTarget.from("widget_chat", null))
        // Eine Kennung, die keine ist, führt zu keinem Lager, die Seite öffnet trotzdem.
        assertEquals(PushTarget.Area(WidgetArea.CAMP_TODAY, null), PushTarget.from("widget_lager_heute", "../x"))
        assertNull(PushTarget.from("programm", null))
    }

    @Test
    fun surfacesLeadToTheirOwnPages() {
        assertEquals(WidgetTarget.Program("a"), surfaceTarget(programs, WidgetKind.PROGRAM))
        assertEquals(WidgetTarget.Programs, surfaceTarget(WidgetContent.Programs(emptyList()), WidgetKind.PROGRAM))
        assertEquals(WidgetTarget.Programs, surfaceTarget(null, WidgetKind.CALENDAR))
        assertEquals(WidgetTarget.CampToday("c"), surfaceTarget(WidgetContent.CampToday("c", 1, 2, 0, null, null, null), WidgetKind.CAMP_TODAY))
        assertEquals(WidgetTarget.CampTasks("c"), surfaceTarget(WidgetContent.Tasks("c", 1, 0, 0, null), WidgetKind.TASKS))
        assertEquals(WidgetTarget.CampEmergency(null), surfaceTarget(null, WidgetKind.EMERGENCY))
        assertEquals(WidgetTarget.Chat, surfaceTarget(null, WidgetKind.CHAT))
        // Im Kalender öffnet jede Zeile ihr Programm; sonst gibt es keine Zeilenziele.
        assertEquals(listOf(WidgetTarget.Program("x")), rowTargets(WidgetContent.Calendar(1, 1, listOf(CalendarRow("x", "t", null, null)))))
        assertEquals(emptyList<WidgetTarget>(), rowTargets(WidgetContent.Chat(1, 1)))
        assertEquals(emptyList<WidgetTarget>(), rowTargets(programs))
    }

    @Test
    fun everyStateHasItsTapTarget() {
        val stand = Stand(Freshness.FRESH, now.atZone(SWISS_ZONE))
        // Fehler lädt neu, ohne die App zu öffnen («Tippe, um es nochmals zu versuchen»).
        assertEquals(WidgetTarget.Retry, screenTarget(WidgetKind.CHAT, WidgetScreen.Failed))
        assertEquals(WidgetTarget.Program("a"), screenTarget(WidgetKind.PROGRAM, WidgetScreen.Showing(programs, stand)))
        assertEquals(WidgetTarget.Programs, screenTarget(WidgetKind.PROGRAM, WidgetScreen.NeverOpened(true)))
        // Gesperrt, abgemeldet, kein Lager und der Sperrbildschirm öffnen die App, dort wo die Person zuletzt war.
        for (screen in listOf(WidgetScreen.Locked, WidgetScreen.SignedOut, WidgetScreen.NoCamp, WidgetScreen.NoAccess, WidgetScreen.Placeholder)) {
            assertNull("$screen", screenTarget(WidgetKind.TASKS, screen))
        }
        assertNull(screenTarget(WidgetKind.PROGRAM, WidgetScreen.LockScreen(redact(programs), stand)))
    }

    // ---- Einrichtung (W4) ----

    @Test
    fun theSetupAsksOnlyWhenThereIsMoreThanOneChoice() {
        assertFalse(needsChoice(emptyList<String>()))
        assertFalse(needsChoice(listOf("a")))
        assertTrue(needsChoice(listOf("a", "b")))
        assertEquals("Wölfe und Adler", listNames(listOf("Wölfe", "Adler")))
        assertEquals("Wölfe, Adler und Biber", listNames(listOf("Wölfe", "Adler", "Biber")))
        assertEquals("Wölfe", listNames(listOf("Wölfe")))
        assertEquals("", listNames(emptyList()))
    }
}
