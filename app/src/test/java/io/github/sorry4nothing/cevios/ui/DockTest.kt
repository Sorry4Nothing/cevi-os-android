package io.github.sorry4nothing.cevios.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class DockTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun theProgramDockHasFourTargetsAndNoProfile() {
        assertEquals(listOf(Destination.PROGRAMS, Destination.EVENTS, Destination.CHAT, Destination.SHOP), Destination.PROGRAM)
        assertEquals(Destination.PROGRAM, Docks.programs(hasShop = true))
    }

    @Test
    fun theShopTargetIsMissingWithoutArticles() {
        assertEquals(listOf(Destination.PROGRAMS, Destination.EVENTS, Destination.CHAT), Docks.programs(hasShop = false))
    }

    @Test
    fun theCampDockIsStartTasksPlanAndMore() {
        assertEquals(listOf(Destination.START, Destination.TASKS, Destination.PLAN, Destination.MORE), Destination.CAMP)
        assertEquals(Destination.CAMP, Docks.camp(hasPlan = true))
    }

    @Test
    fun theCampDockHasNeitherPinboardNorChatNorShop() {
        val names = Destination.CAMP.map { it.name }
        assertFalse("PINBOARD" in names || "PROFILE" in names)
        assertFalse(Destination.CHAT in Destination.CAMP || Destination.SHOP in Destination.CAMP || Destination.EVENTS in Destination.CAMP)
    }

    @Test
    fun thePlanTargetIsMissingWithoutRights() {
        assertEquals(listOf(Destination.START, Destination.TASKS, Destination.MORE), Docks.camp(hasPlan = false))
    }

    @Test
    fun everyDockStaysWithinFiveTargets() {
        // Bei grosser Schrift passen vier Ziele in eine Zeile; keines der Docks wächst über vier.
        assertTrue(Destination.PROGRAM.size <= 4 && Destination.CAMP.size <= 4)
    }

    @Test
    fun aTargetBelongsToExactlyOneArea() {
        Destination.entries.forEach { d -> assertTrue(d.area == Area.CAMP == (d in Destination.CAMP)) }
        assertEquals(Area.PROGRAMS, Destination.CHAT.area)
        assertEquals(Area.CAMP, Destination.MORE.area)
    }

    @Test
    fun anUnavailableTargetFallsBackToTheFirst() {
        assertEquals(Destination.PROGRAMS, Docks.keep(Destination.SHOP, Docks.programs(hasShop = false)))
        assertEquals(Destination.CHAT, Docks.keep(Destination.CHAT, Docks.programs(hasShop = false)))
        assertEquals(Destination.START, Docks.keep(Destination.PLAN, Docks.camp(hasPlan = false)))
        assertEquals(Destination.START, Docks.keep(Destination.MORE, Docks.camp(hasPlan = true)))
    }

    @Test
    fun backOnATabGoesToTheFirstTabThenLeaves() {
        val dock = Docks.programs(hasShop = true)
        assertEquals(Destination.PROGRAMS, backOnTab(Destination.SHOP, dock))
        assertEquals(Destination.PROGRAMS, backOnTab(Destination.CHAT, dock))
        assertNull(backOnTab(Destination.PROGRAMS, dock))
        assertEquals(Destination.START, backOnTab(Destination.PLAN, Docks.camp(hasPlan = true)))
        assertNull(backOnTab(Destination.START, Docks.camp(hasPlan = true)))
    }
}
