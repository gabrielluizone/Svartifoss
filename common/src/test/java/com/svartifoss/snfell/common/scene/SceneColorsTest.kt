package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneColorsTest {

    /** Written down from `tools/new-layouts/base.js`. */
    @Test
    fun `the tones of a colour are those of the approved drawings`() {
        val steps = listOf(90, 80, 70, 60, 50, 40, 30, 20, 12, 6)
        val expected = mapOf(
                0xC2185B to "ffd9df ffb1c2 ff85a4 fe4d86 dc306d b90c55 753043 50212e 35161e 200e12",
                0x2C4FD6 to "dde1ff b9c3ff 94a6ff 6e88ff 4b6bf1 2d50d7 354280 252e56 181e38 101321",
                0xE0A030 to "ffddb0 feba49 df9f2f c28400 a06d00 805600 614000 442c00 2e1c00 1c1102",
                0x7D7D80 to "e3e2e5 c7c6c9 ababae 919093 77777a 5e5e61 464749 2f3033 1f2022 121316",
                0x1A5C3A to "b2f1c6 93d5aa 5cbe86 17a566 008952 066d41 0b5131 02381f 052514 07170d")

        expected.forEach { (color, tones) ->
            val made = SceneTones(color)
            assertEquals("%06x".format(color), tones,
                    steps.joinToString(" ") { "%06x".format(made[it] and 0xFFFFFF) })
        }
    }

    @Test
    fun `a cover without colour gets none`() {
        listOf(30, 50, 70, 90).forEach { tone ->
            assertEquals(3.0, SceneTones.chromaAt(tone, 3.0), 0.0)
        }
    }

    @Test
    fun `mixing goes from one colour to the other and is always opaque`() {
        val black = ScenePen.BLACK
        assertEquals(black, mix(black, ScenePen.WHITE, 0f))
        assertEquals(ScenePen.WHITE, mix(black, ScenePen.WHITE, 1f))
        assertEquals(0xFF808080.toInt(), mix(black, ScenePen.WHITE, .5f))
        assertEquals(0xFF102030.toInt(), mix(0x00102030, ScenePen.WHITE, 0f))
    }

    @Test
    fun `fading keeps the colour and stays between nothing and all of it`() {
        assertEquals(0x80123456.toInt(), faded(0xFF123456.toInt(), .5f))
        assertEquals(0x00123456, faded(0xFF123456.toInt(), -1f))
        assertEquals(0xFF123456.toInt(), faded(0x00123456, 2f))
    }

    /** The pictures are made again only when this says that something changed. */
    @Test
    fun `two sets of the same colours are equal`() {
        assertEquals(SceneColors(1, 2, 3), SceneColors(1, 2, 3))
        assertEquals(SceneColors(1, 2, 3).hashCode(), SceneColors(1, 2, 3).hashCode())
        assertNotEquals(SceneColors(1, 2, 3), SceneColors(1, 2, 4))
    }

    @Test
    fun `a light cover is darkened until small text can be read on it`() {
        val light = 0xFFEFE6E0.toInt()
        for (ink in listOf(Legibility.WHITE, faded(Legibility.WHITE, .7f), 0xFFC9BFFF.toInt())) {
            val under = mix(light, Legibility.BLACK, SceneColors.veil(light, .27f, ink))
            assertTrue(Legibility.meets(Legibility.composite(ink, under), under, Legibility.TEXT))
        }
        assertTrue("no more than it takes", SceneColors.veil(light, .27f) < .58f)
        assertEquals("a dark one stays as it was drawn", .27f, SceneColors.veil(0xFF202030.toInt(), .27f), 0f)
    }
}
