package com.svartifoss.snfell.view.settings

import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class PhoneThemeTest {
    @Test
    fun bothDarkThemesUseNightResources() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, PhoneTheme.nightMode("dark"))
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, PhoneTheme.nightMode("oled"))
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, PhoneTheme.nightMode("light"))
    }

    @Test
    fun defaultsAndUnknownBackupsFollowTheSystem() {
        for (value in listOf("system", null, "unknown")) {
            assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, PhoneTheme.nightMode(value))
        }
    }

    @Test
    fun changingOnlyTheBlackLevelRefreshesTheWindowInEitherDirection() {
        for (systemDark in listOf(false, true)) {
            assertTrue(PhoneTheme.needsOverlayRefresh("dark", "oled", systemDark))
            assertTrue(PhoneTheme.needsOverlayRefresh("oled", "dark", systemDark))
            assertFalse(PhoneTheme.needsOverlayRefresh("oled", "oled", systemDark))
            assertFalse(PhoneTheme.needsOverlayRefresh("light", "oled", systemDark))
            assertFalse(PhoneTheme.needsOverlayRefresh("oled", "light", systemDark))
        }
    }

    @Test
    fun switchingBetweenSystemAndOledOnlyNeedsAnExtraRefreshOnDarkSystems() {
        for ((from, to) in listOf("system" to "oled", "oled" to "system")) {
            assertTrue(PhoneTheme.needsOverlayRefresh(from, to, systemDark = true))
            assertFalse(PhoneTheme.needsOverlayRefresh(from, to, systemDark = false))
        }
        assertFalse(PhoneTheme.needsOverlayRefresh("dark", "system", systemDark = true))
    }
}
