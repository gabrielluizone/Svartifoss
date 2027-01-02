package com.svartifoss.snfell.view.watchface

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.MiscPreferences
import org.junit.Assert.assertEquals
import org.junit.Test

class ColorPickTest {

    private val title = MiscPreferences.WEAR_TITLE_CUSTOM_COLOR.key
    private val titleTone = MiscPreferences.WEAR_TITLE_COLOR_MODIFIER
    private val theme = MiscPreferences.WEAR_COLOR_MODIFIER

    private fun picked(key: String, vararg stored: Pair<PreferenceDefinition<String>, String>) =
            stored.toMap().let { settings -> ColorPick.companions(key) { settings[it] ?: it.defaultValue } }

    @Test
    fun `a picked colour does not take the tone of the theme`() {
        assertEquals(mapOf(titleTone.key to "none"), picked(title, theme to "pastel"))
        assertEquals(mapOf(MiscPreferences.WEAR_ARTIST_COLOR_MODIFIER.key to "none"),
                picked(MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key, theme to "vibrant"))
    }

    @Test
    fun `a tone the line was given stays`() {
        assertEquals(emptyMap<String, String>(), picked(title, theme to "pastel", titleTone to "warm"))
    }

    @Test
    fun `nothing is written where the theme has no tone, or for another colour`() {
        assertEquals(emptyMap<String, String>(), picked(title))
        assertEquals(emptyMap<String, String>(),
                picked(MiscPreferences.WEAR_CLOCK_CUSTOM_COLOR.key, theme to "pastel"))
    }
}
