package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.min

class IconInkTest {
    private val white = 0xFFFFFFFF.toInt()
    private val black = 0xFF000000.toInt()
    private val picks = listOf(0xFFF44336, 0xFFFF9800, 0xFFFFEB3B, 0xFF4CAF50, 0xFF00BCD4, 0xFF2196F3,
            0xFF3F51B5, 0xFF9C27B0, 0xFF1A237E, 0xFFFFF9C4, 0xFF808080, 0xFF000000, 0xFFFFFFFF).map { it.toInt() }

    @Test
    fun theTwoVariantsReadOnTheirGrounds() {
        for (color in picks) {
            val ink = IconInk(color)
            assertTrue(Legibility.ratio(ink.onDark, IconInk.DARK_GROUND) >= 4.45)
            assertTrue(Legibility.ratio(ink.onLight, IconInk.LIGHT_GROUND) >= 4.45)
            assertNotEquals("%08X".format(color), ink.onDark, ink.onLight)
        }
    }

    @Test
    fun aVariantIsTheSameHueAndAColorThatReadsStaysAsPicked() {
        val blue = 0xFF2196F3.toInt()
        assertEquals(blue, IconInk(blue).onDark)
        for (color in picks.filter { Hct.fromInt(it).chroma > 20 }) {
            val hue = Hct.fromInt(color).hue
            for (variant in listOf(IconInk(color).onDark, IconInk(color).onLight)) {
                val away = abs(Hct.fromInt(variant).hue - hue)
                assertTrue("%08X %08X".format(color, variant), min(away, 360 - away) < 6)
            }
        }
    }

    @Test
    fun theInkOfTheSurfaceSaysWhichVariantToDraw() {
        val ink = IconInk(0xFF3F51B5.toInt())
        assertEquals(ink.onDark, ink.over(white))
        assertEquals(ink.onLight, ink.over(black))
        assertEquals(0x80, ink.over(0x80FFFFFF.toInt()) ushr 24)
    }

    @Test
    fun aKnownGroundDecidesAndIsAlwaysReadable() {
        val grounds = listOf(0xFF000000, 0xFF3A3A3A, 0xFF7A4A4A, 0xFF8BC34A, 0xFFFFC1E3, 0xFFFFFFFF).map { it.toInt() }
        for (color in picks) for (ground in grounds) {
            val drawn = IconInk(color).over(white, ground)
            assertTrue("%08X on %08X".format(color, ground), Legibility.ratio(drawn, ground) >= 2.95)
        }
    }

    @Test
    fun aFixedColorIsNeverMoved() {
        val ink = IconInk(0xFF1A237E.toInt(), adapts = false)
        for (designed in listOf(white, black)) {
            assertEquals(0xFF1A237E.toInt(), ink.over(designed))
            assertEquals(0xFF1A237E.toInt(), ink.over(designed, black))
        }
    }

    @Test
    fun withoutAColorTheSurfaceDecides() {
        val none: IconInk? = null
        assertEquals(white, none.over(white))
    }
}
