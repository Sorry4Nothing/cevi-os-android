package io.github.sorry4nothing.cevios.lager

import io.github.sorry4nothing.cevios.push.PushTarget
import io.github.sorry4nothing.cevios.push.WidgetArea
import io.github.sorry4nothing.cevios.ui.Area
import io.github.sorry4nothing.cevios.ui.Destination
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

/** Wo die Ziele von aussen in der neuen Struktur liegen (Board N0) und was jede Rolle im Reiter «Einteilung» sieht. */
class PlacementTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private fun permissions(vararg rights: String, role: CampRole = CampRole.LEADER) = CampPermissions(role, readOnly = false, granted = rights.toSet())

    @Test
    fun campPushesLandOnTheTabOfTheirTarget() {
        assertEquals(Placement(Area.CAMP, Destination.TASKS), placementOf(CampTarget.Task("a")))
        assertEquals(Placement(Area.CAMP, Destination.START), placementOf(CampTarget.Pinboard))
        assertEquals(Placement(Area.CAMP, Destination.PLAN), placementOf(CampTarget.Swaps))
    }

    @Test
    fun campPushesFromMoreMakeMoreActive() {
        listOf(CampTarget.Mentions, CampTarget.Inbox, CampTarget.Notifications, CampTarget.Attendance).forEach {
            assertTrue("$it", placementOf(it).fromMore)
        }
        listOf(CampTarget.Task("a"), CampTarget.Pinboard, CampTarget.Swaps, CampTarget.Start).forEach {
            assertFalse("$it", placementOf(it).fromMore)
        }
    }

    @Test
    fun everyCampTargetIsInTheCampAreaOnATabOfTheCampDock() {
        listOf(CampTarget.Task("a"), CampTarget.Mentions, CampTarget.Pinboard, CampTarget.Inbox, CampTarget.Notifications, CampTarget.Swaps, CampTarget.Attendance, CampTarget.Start)
            .forEach {
                val place = placementOf(it)
                assertEquals(Area.CAMP, place.area)
                assertTrue(place.tab in Destination.CAMP && place.tab != Destination.MORE)
            }
    }

    @Test
    fun widgetsOpenProgramsChatOrTheCampTab() {
        assertEquals(Placement(Area.PROGRAMS, Destination.PROGRAMS), placementOf(WidgetArea.PROGRAMS))
        assertEquals(Placement(Area.PROGRAMS, Destination.CHAT), placementOf(WidgetArea.CHAT))
        assertEquals(Placement(Area.CAMP, Destination.START), placementOf(WidgetArea.CAMP_TODAY))
        assertEquals(Placement(Area.CAMP, Destination.START), placementOf(WidgetArea.CAMP_EMERGENCY))
        assertEquals(Placement(Area.CAMP, Destination.TASKS), placementOf(WidgetArea.CAMP_TASKS))
    }

    @Test
    fun everyWidgetAndPushTypeHasAPlacement() {
        // Ein neuer Typ ohne Platz fällt hier auf, nicht erst im Betrieb.
        WidgetArea.entries.forEach { placementOf(it) }
        PushTarget.CAMP_TYPES.forEach { assertTrue(PushTarget.from(it, "11111111-2222-3333-4444-555555555555") is PushTarget.Camp) }
    }

    @Test
    fun theLeadershipSeesAllPlanPagesInTheOrderOfTheBoard() {
        val all = permissions("teilnehmer.lesen", "einteilung.lesen", "diensttausch.anfragen", "diensttausch.entscheiden", role = CampRole.LEADERSHIP)
        assertEquals(
            listOf(PlanArea.PARTICIPANTS, PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS, PlanArea.SHIFTS, PlanArea.SWAPS, PlanArea.COUNT),
            PlanOverviewRules.areas(all),
        )
    }

    @Test
    fun aRoleWithoutRightsSeesNoRowAndNoTab() {
        val none = permissions()
        assertEquals(emptyList<PlanArea>(), PlanOverviewRules.areas(none))
        // Solange das Lagerdetail fehlt, steht der Reiter; danach nur mit mindestens einer Seite.
        assertTrue(PlanOverviewRules.showTab(known = false, p = none))
        assertFalse(PlanOverviewRules.showTab(known = true, p = none))
    }

    @Test
    fun thePlanRowsFollowTheGrantedRights() {
        val some = permissions("einteilung.lesen", "diensttausch.anfragen")
        assertEquals(listOf(PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS, PlanArea.SHIFTS, PlanArea.SWAPS), PlanOverviewRules.areas(some))
        assertTrue(PlanOverviewRules.showTab(known = true, p = some))
    }

    @Test
    fun theRowsComeFromTheRightsNotFromTheRole() {
        // Dieselbe Rolle mit anderen Rechten (die Lagerleitung stellt sie ein) ergibt andere Zeilen.
        val a = permissions("teilnehmer.lesen", role = CampRole.LEADER)
        val b = permissions("einteilung.lesen", role = CampRole.LEADER)
        assertEquals(listOf(PlanArea.PARTICIPANTS, PlanArea.COUNT), PlanOverviewRules.areas(a))
        assertEquals(listOf(PlanArea.ROOMS, PlanArea.TRIPS, PlanArea.GROUPS, PlanArea.SHIFTS), PlanOverviewRules.areas(b))
    }
}
