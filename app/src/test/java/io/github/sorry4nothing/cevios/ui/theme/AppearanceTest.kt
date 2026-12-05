package io.github.sorry4nothing.cevios.ui.theme

import android.content.res.Configuration
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.Timeout

class AppearanceTest {
    @get:Rule
    val timeout: Timeout = Timeout(30, TimeUnit.SECONDS)

    @Test
    fun unknownOrMissingValueMeansLikeThePhone() {
        assertEquals(Appearance.System, Appearance.fromKey(null))
        assertEquals(Appearance.System, Appearance.fromKey(""))
        assertEquals(Appearance.System, Appearance.fromKey("violett"))
    }

    @Test
    fun everyChoiceSurvivesSavingAndReading() {
        Appearance.entries.forEach { assertEquals(it, Appearance.fromKey(it.key)) }
        assertEquals(3, Appearance.entries.size)
        assertEquals(Appearance.entries.size, Appearance.entries.map { it.key }.toSet().size)
    }

    @Test
    fun darkAndLightOverrideThePhoneAndSystemFollowsIt() {
        assertTrue(Appearance.Dark.isDark(systemDark = false))
        assertTrue(Appearance.Dark.isDark(systemDark = true))
        assertFalse(Appearance.Light.isDark(systemDark = true))
        assertFalse(Appearance.Light.isDark(systemDark = false))
        assertTrue(Appearance.System.isDark(systemDark = true))
        assertFalse(Appearance.System.isDark(systemDark = false))
    }

    @Test
    fun onlyDarkAndLightChangeTheNightMode() {
        assertNull(Appearance.System.nightMode)
        assertEquals(Configuration.UI_MODE_NIGHT_YES, Appearance.Dark.nightMode)
        assertEquals(Configuration.UI_MODE_NIGHT_NO, Appearance.Light.nightMode)
    }
}
