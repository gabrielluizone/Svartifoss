package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AodMiniButtonsTest {
    private val palette = MiniButtonSurfaces.Palette(
            albumAccent = 0xFF336699.toInt(), themeAccent = 0xFF888888.toInt(),
            expressiveAlbum = 0xFF99BBDD.toInt(), glowAlbum = 0xFF6699CC.toInt(),
            glowExpressive = 0xFFAACCEE.toInt())

    @Test
    fun `no theme made before shows them by itself`() {
        assertEquals(false, MiscPreferences.WEAR_AOD_SHOW_MINI_BUTTONS.defaultValue)
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { face ->
            val own = FaceScopedPreferences.perFaceDefault(face, MiscPreferences.WEAR_AOD_SHOW_MINI_BUTTONS.key)
            assertTrue("$face: $own", own == null || own == "false")
        }
    }

    @Test
    fun `they need the switch, a row to show and a theme that shows it`() {
        assertTrue(AodMiniButtons.isShown(chosen = true, active = true, opacity = 1f))
        assertTrue(AodMiniButtons.isShown(chosen = true, active = true, opacity = .1f))
        assertFalse(AodMiniButtons.isShown(chosen = false, active = true, opacity = 1f))
        assertFalse(AodMiniButtons.isShown(chosen = true, active = false, opacity = 1f))
        assertFalse(AodMiniButtons.isShown(chosen = true, active = true, opacity = 0f))
    }

    /** An icon that stands alone on the player stands alone here too. */
    @Test
    fun `only a button with a ground has an outline`() {
        val bare = setOf("transparent", "icon_exp")
        listOf("glass", "uniform_glass", "translucent_album", "glow_album", "solid_album", "outline",
                "clear_glass_light", "frosted_glass_dark").plus(bare).forEach { style ->
            assertEquals(style, style !in bare,
                    AodMiniButtons.hasOutline(MiniButtonSurfaces.resolve(style, palette)))
        }
    }

    @Test
    fun `a picture keeps its shades in the one colour of the screen`() {
        val amber = AodMiniButtons.iconMatrix(0xFFFF8000.toInt())
        fun shade(red: Float, green: Float, blue: Float) = List(3) { row ->
            amber[row * 5] * red + amber[row * 5 + 1] * green + amber[row * 5 + 2] * blue
        }
        val white = shade(1f, 1f, 1f)
        assertEquals(1f, white[0], .001f)
        assertEquals(.502f, white[1], .001f)
        assertEquals(0f, white[2], .001f)
        // Green is the lighter of the two, and neither turns into the other's colour.
        assertTrue(shade(0f, 1f, 0f)[0] > shade(1f, 0f, 0f)[0])
        assertEquals(0f, shade(0f, 0f, 1f)[2], .001f)
        // What is clear stays clear.
        assertEquals(listOf(0f, 0f, 0f, 1f, 0f), amber.toList().takeLast(5))
    }
}
