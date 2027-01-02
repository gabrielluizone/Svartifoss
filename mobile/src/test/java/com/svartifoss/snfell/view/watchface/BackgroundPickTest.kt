package com.svartifoss.snfell.view.watchface

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BackgroundPickTest {

    private val ground = MiscPreferences.WEAR_SCENE_GROUND.key
    private val layers = MiscPreferences.WEAR_BACKGROUND_LAYERS.key
    private val style = MiscPreferences.ALBUM_ART_STYLE.key

    private fun pick(face: String, vararg stored: Pair<PreferenceDefinition<*>, Any>): BackgroundPick {
        val settings = stored.toMap()
        return BackgroundPick(face,
                string = { settings[it] as String? ?: it.defaultValue },
                boolean = { settings[it] as Boolean? ?: it.defaultValue },
                int = { settings[it] as Int? ?: it.defaultValue })
    }

    @Test
    fun `a background picked for a layout with a ground of its own switches that off`() {
        SceneFaces.GROUNDED.forEach { face ->
            assertTrue(face, pick(face).isCovered)
            assertEquals(face, false, pick(face).companions(style, "blur")[ground])
            assertEquals(face, mapOf(ground to false), pick(face).companions(layers, "1"))
        }
    }

    @Test
    fun `nothing is written where the background is already seen`() {
        val off = pick(SceneFaces.GROUNDED.first(), MiscPreferences.WEAR_SCENE_GROUND to false)
        assertFalse(off.isCovered)
        assertFalse(ground in off.companions(style, "blur"))
        assertEquals(emptyMap<String, Any>(), pick("classic").companions(layers, "1"))
        assertEquals(emptyMap<String, Any>(), pick("console").companions("wear_title_font", "sora"))
    }

    @Test
    fun `an authored style brings its wash over a stack that would hide it`() {
        val composed = pick("classic", MiscPreferences.WEAR_BACKGROUND_LAYERS to "1|s.full_filter.80.album")
        assertTrue(composed.companions(style, "sunset").getValue(layers).toString().contains("w.sunset"))
    }
}
