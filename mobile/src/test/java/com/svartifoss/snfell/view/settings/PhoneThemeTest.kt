package com.svartifoss.snfell.view.settings

import androidx.appcompat.app.AppCompatDelegate
import org.junit.Assert.assertEquals
import org.junit.Test

class PhoneThemeTest {
    @Test
    fun lightAndDarkAreFixedChoices() {
        assertEquals(AppCompatDelegate.MODE_NIGHT_YES, PhoneTheme.nightMode("dark"))
        assertEquals(AppCompatDelegate.MODE_NIGHT_NO, PhoneTheme.nightMode("light"))
    }

    @Test
    fun defaultsAndUnknownBackupsFollowTheSystem() {
        for (value in listOf("system", null, "unknown")) {
            assertEquals(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM, PhoneTheme.nightMode(value))
        }
    }
}
