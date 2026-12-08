package io.github.sorry4nothing.cevios.auth

import io.github.sorry4nothing.cevios.R
import io.github.sorry4nothing.cevios.contacts.Contact
import io.github.sorry4nothing.cevios.ui.theme.Appearance
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout
import java.util.concurrent.TimeUnit

class ProfileLogicTest {
    @get:Rule val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun namesAreJoinedForASentence() {
        assertEquals("", joinNames(emptyList(), "und"))
        assertEquals("Lia", joinNames(listOf("Lia"), "und"))
        assertEquals("Lia und Noe", joinNames(listOf("Lia", "Noe"), "und"))
        assertEquals("Lia, Noe und Mia", joinNames(listOf("Lia", "Noe", "Mia"), "und"))
        assertEquals("leere Namen fallen weg", "Lia und Noe", joinNames(listOf(" ", "Lia", "", "Noe"), "und"))
    }

    @Test
    fun everyAppearanceHasItsWordAndItsSentence() {
        assertEquals(R.string.appearance_system, appearanceText(Appearance.System))
        assertEquals(R.string.appearance_dark, appearanceText(Appearance.Dark))
        assertEquals(R.string.appearance_light, appearanceText(Appearance.Light))
        val hints = Appearance.entries.map(::appearanceHint)
        assertEquals("jede Wahl hat einen eigenen Satz", hints.size, hints.toSet().size)
    }

    @Test
    fun theSummaryOfTheNotificationsRowNamesTheCampOnlyWithOne() {
        assertNotEquals(notificationsSummary(true), notificationsSummary(false))
        assertEquals(R.string.profile_notifications_sub_camp, notificationsSummary(true))
    }

    @Test
    fun aContactShowsTheFullNameWithTheCeviNameInBrackets() {
        assertEquals("Mara Lehner (Funke)", Contact("1", "Mara Lehner", ceviName = "Funke").label)
        assertEquals("Mara Lehner", Contact("1", "Mara Lehner", ceviName = "  ").label)
        assertEquals("Mara Lehner", Contact("1", "Mara Lehner").label)
        assertEquals("Funke", Contact("1", "Mara Lehner", ceviName = "Funke").title)
    }
}
