package com.svartifoss.snfell.common

import org.junit.Assert.*
import org.junit.Test

class AlbumColorMotionTest {
    @Test fun globalTransitionIsOnByDefaultAndBackedUp() {
        val setting = MiscPreferences.WEAR_ALBUM_COLOR_FADE
        assertTrue(setting.defaultValue)
        assertTrue(setting in MiscPreferences.EXPORTABLE)
        assertNotEquals(MiscPreferences.WEAR_ALBUM_ART_FADE.key, setting.key)
    }

    @Test fun interpolatesEveryChannelAndHonorsEndpoints() {
        val from = 0x4000ff00
        val to = 0xc0ff00ff.toInt()
        assertEquals(from, AlbumColorMotion.blend(from, to, 0f))
        assertEquals(0x80808080.toInt(), AlbumColorMotion.blend(from, to, 0.5f))
        assertEquals(to, AlbumColorMotion.blend(from, to, 1f))
    }

    @Test fun interruptedTransitionStartsAtTheVisibleColors() {
        val red = 0xffff0000.toInt()
        val blue = 0xff0000ff.toInt()
        val first = ColorHarmony.Triad(red, blue, red)
        val second = ColorHarmony.Triad(blue, red, blue)
        val visible = AlbumColorMotion.blend(first, second, 0.25f)
        assertNotEquals(first, visible)
        assertEquals(visible, AlbumColorMotion.blend(visible, first, 0f))
        assertEquals(first, AlbumColorMotion.blend(visible, first, 1f))
    }
}
