package io.github.sorry4nothing.cevios.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class NavigationTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    private val camp = "11111111-2222-3333-4444-555555555555"

    @Test
    fun theFirstTapOnTheActiveTargetScrollsUp() {
        var rooted = false
        val result = reselect(atRoot = false, scrollToTop = { true }, toRoot = { rooted = true })
        assertEquals(ReselectResult.SCROLLED, result)
        assertFalse(rooted)
    }

    @Test
    fun theSecondTapGoesToTheRootOfTheTab() {
        var rooted = false
        // Die Seite ist schon oben: kein Sprung mehr, jetzt die Wurzel.
        val result = reselect(atRoot = false, scrollToTop = { false }, toRoot = { rooted = true })
        assertEquals(ReselectResult.ROOT, result)
        assertTrue(rooted)
    }

    @Test
    fun onTheRootAtTheTopNothingHappens() {
        var rooted = false
        assertEquals(ReselectResult.NOTHING, reselect(atRoot = true, scrollToTop = { false }, toRoot = { rooted = true }))
        assertFalse(rooted)
    }

    @Test
    fun theHostAsksTheLastRegisteredPageOnly() {
        val host = ReselectHost()
        assertFalse(host.scrollUp())
        var first = 0
        var second = 0
        val a: () -> Boolean = { first++; true }
        val b: () -> Boolean = { second++; false }
        host.register(a)
        host.register(b)
        assertFalse(host.scrollUp())
        assertEquals(0, first)
        assertEquals(1, second)
        host.unregister(b)
        assertTrue(host.scrollUp())
        assertEquals(1, first)
        host.unregister(a)
        assertFalse(host.scrollUp())
    }

    @Test
    fun theLastUsedCampIsRestoredWhileItIsActive() {
        val memory = NavMemory(Area.CAMP, Destination.TASKS, camp)
        assertEquals(memory, memory.resolve(setOf(camp)))
        // Noch nicht bekannt, welche Lager aktiv sind: Das Gemerkte gilt, bis die Liste da ist.
        assertEquals(memory, memory.resolve(null))
    }

    @Test
    fun aCampThatIsGoneOrClosedLeadsToPrograms() {
        val memory = NavMemory(Area.CAMP, Destination.PLAN, camp)
        assertEquals(NavMemory(), memory.resolve(emptySet()))
        assertEquals(NavMemory(), memory.resolve(setOf("anderes")))
    }

    @Test
    fun theCampAreaNeedsACampId() {
        assertEquals(NavMemory(), NavMemory(Area.CAMP, Destination.START, null).resolve(null))
    }

    @Test
    fun aTabOfTheOtherAreaFallsBackToTheFirstOfTheArea() {
        assertEquals(Destination.START, NavMemory(Area.CAMP, Destination.CHAT, camp).resolve(null).tab)
        assertEquals(Destination.START, NavMemory(Area.CAMP, Destination.MORE, camp).resolve(null).tab)
        assertEquals(Destination.PROGRAMS, NavMemory(Area.PROGRAMS, Destination.PLAN, null).resolve(null).tab)
        assertEquals(Destination.SHOP, NavMemory(Area.PROGRAMS, Destination.SHOP, null).resolve(null).tab)
    }

    @Test
    fun parsingNeverTrustsTheStoredText() {
        assertEquals(NavMemory(), NavMemory.parse(null, null, null))
        assertEquals(NavMemory(), NavMemory.parse("unbekannt", "START", camp))
        assertEquals(NavMemory(), NavMemory.parse("CAMP", "unbekannt", camp))
        // Eine Kennung, die keine ist, führt nirgends hin (sie landete sonst im Pfad einer Anfrage).
        assertEquals(NavMemory(), NavMemory.parse("CAMP", "TASKS", "../etwas"))
        assertEquals(NavMemory(Area.CAMP, Destination.TASKS, camp), NavMemory.parse("CAMP", "TASKS", camp))
        assertEquals(NavMemory(Area.PROGRAMS, Destination.EVENTS, null), NavMemory.parse("PROGRAMS", "EVENTS", camp))
    }

    @Test
    fun theTransitionsFollowTheBoard() {
        assertEquals(200, TAB_TRANSITION_MS)
        assertEquals(260, TRANSITION_MS)
    }

    @Test
    fun withoutSystemAnimationsThereIsNoTransition() {
        assertTrue(tabTransition(false).targetContentEnter == androidx.compose.animation.EnterTransition.None)
        assertTrue(areaTransition(false).targetContentEnter == androidx.compose.animation.EnterTransition.None)
        assertTrue(screenTransition(0, 1, false).targetContentEnter == androidx.compose.animation.EnterTransition.None)
        assertTrue(screenTransition(0, 1, false).initialContentExit == androidx.compose.animation.ExitTransition.None)
    }
}
