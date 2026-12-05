package io.github.sorry4nothing.cevios.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class DockTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun theDepartmentDockHasFiveTabsInTheAgreedOrder() {
        assertEquals(
            listOf(Destination.PROGRAMS, Destination.EVENTS, Destination.CHAT, Destination.SHOP, Destination.PROFILE),
            Destination.PROGRAM,
        )
    }

    @Test
    fun theCampDockStaysAsItWas() {
        assertEquals(listOf(Destination.START, Destination.TASKS, Destination.PINBOARD, Destination.CHAT, Destination.MORE), Destination.CAMP)
        assertFalse(Destination.EVENTS in Destination.CAMP || Destination.SHOP in Destination.CAMP)
    }

    @Test
    fun theTransitionFollowsTheDockOrder() {
        // Wer weiter rechts liegt, schiebt von rechts herein: die Reihenfolge der Konstanten ist die Richtung.
        val order = Destination.PROGRAM.map { it.ordinal }
        assertEquals(order.sorted(), order)
    }
}
