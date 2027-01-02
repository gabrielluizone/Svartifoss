package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.ColorMath
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Pins that the pills of a list take the theme's colour, on any ground. They were one fixed grey. */
class RowSurfaceTest {

    private fun ground(color: Int) = BackdropBand.uniform(Legibility.luminance(color).toFloat())

    private fun under(pill: Int, ground: Int) = Legibility.composite(pill, ground)

    private fun hueApart(one: Double, other: Double) = abs(((one - other) + 540.0) % 360.0 - 180.0)

    @Test
    fun `a pill is of the theme's colour`() {
        ACCENTS.forEach { accent ->
            GROUNDS.forEach { below ->
                val pill = Hct.fromInt(RowSurface.resting(accent, ground(below)) or OPAQUE)
                val name = "%08x on %08x".format(accent, below)
                assertTrue("$name is a grey", pill.chroma >= 5.0)
                assertTrue("$name is of another colour",
                        hueApart(pill.hue, Hct.fromInt(accent).hue) < 14.0)
            }
        }
    }

    @Test
    fun `two themes have two pills`() {
        GROUNDS.forEach { below ->
            assertNotEquals(RowSurface.resting(ACCENTS[0], ground(below)),
                    RowSurface.resting(ACCENTS[1], ground(below)))
        }
    }

    @Test
    fun `a theme without a colour has a grey one`() {
        listOf(0xFF8E8C8A.toInt(), 0xFFFFFFFF.toInt(), 0xFF000000.toInt()).forEach { grey ->
            val pill = Hct.fromInt(RowSurface.resting(grey) or OPAQUE)
            assertTrue("%08x gave %.1f".format(grey, pill.chroma), pill.chroma < 3.0)
        }
    }

    @Test
    fun `a pill can be told from its ground and written on`() {
        (ACCENTS + 0xFF8E8C8A.toInt()).forEach { accent ->
            GROUNDS.forEach { below ->
                listOf(0.0, RowSurface.RAISED).forEach { lift ->
                    val pill = under(RowSurface.resting(accent, ground(below), lift), below)
                    val name = "%08x on %08x is %08x".format(accent, below, pill)
                    assertTrue("$name is lost", abs(ColorMath.lstarFromArgb(pill) -
                            ColorMath.lstarFromArgb(below)) >= 6.0)
                    assertTrue("$name cannot be read",
                            Legibility.meets(Legibility.ink(pill), pill, Legibility.TEXT))
                }
            }
        }
    }

    /** Text on the ground and text on its pills are read in one glance, so they do not swap. */
    @Test
    fun `light grounds have light pills and dark ones dark`() {
        GROUNDS.forEach { below ->
            val pill = under(RowSurface.resting(ACCENTS[0], ground(below)), below)
            assertEquals("%08x".format(below),
                    Legibility.inkOver(ground(below)), Legibility.ink(pill))
        }
    }

    @Test
    fun `the quick panel's own surfaces are the same ones`() {
        val black = WindowColors.BLACK_GROUND
        assertEquals(RowSurface.resting(ACCENTS[0], black), RowSurface.ofPanel("slab", ACCENTS[0], black))
        assertEquals(RowSurface.resting(ACCENTS[0], black, RowSurface.RAISED),
                RowSurface.ofPanel("material", ACCENTS[0], black))
        val glass = RowSurface.ofPanel("glass", ACCENTS[0], black)
        assertEquals(RowSurface.resting(ACCENTS[0], black) and 0xFFFFFF, glass and 0xFFFFFF)
        assertTrue("the glass is not clear", (glass ushr 24) < 0xC0)
    }

    @Test
    fun `an outline or a film on a light ground turns dark and stays as clear`() {
        val pale = BackdropBand.uniform(.85f)
        val black = WindowColors.BLACK_GROUND
        listOf(0xFFFFFFFF.toInt(), 0x66FFFFFF, 0x14FFFFFF, 0xFFE7D8B8.toInt(), 0xB3F2A65A.toInt()).forEach { color ->
            assertEquals("untouched on a dark one", color, RowSurface.mark(color, black))
            val marked = RowSurface.mark(color, pale)
            assertEquals("as clear as it was", color ushr 24, marked ushr 24)
            assertTrue("%08x is lost on a light ground".format(color),
                    Legibility.ratioToLuminance(marked, .85) >= Legibility.GLYPH - .05)
        }
    }

    @Test
    fun `a button that is on stands apart from the light ones round it`() {
        val pale = BackdropBand.uniform(.85f)
        val accent = 0xFFE7D8B8.toInt()
        val resting = RowSurface.resting(accent, pale)
        val on = RowSurface.active(accent, resting, pale)
        assertTrue(Legibility.ratio(on, resting or 0xFF000000.toInt()) >= Legibility.TEXT)
        assertEquals("dark ones leave it as it is", accent,
                RowSurface.active(accent, RowSurface.resting(accent), WindowColors.BLACK_GROUND))
        assertEquals("and so do dark ones on a light ground", accent,
                RowSurface.active(accent, 0xFF262626.toInt(), pale))
    }

    /** Expressive's buttons are light on any ground, and the one that is on was light as well. */
    @Test
    fun `a button that is on is dark among light ones`() {
        ACCENTS.forEach { accent ->
            val light = RowSurface.light(accent)
            GROUNDS.forEach { below ->
                val name = "%08x on %08x".format(accent, below)
                val on = RowSurface.active(accent, light, ground(below))
                assertEquals("$name has dark text", Legibility.WHITE, Legibility.ink(on))
                assertTrue("$name cannot be read", Legibility.meets(Legibility.WHITE, on, Legibility.TEXT))
                assertTrue("$name looks like the others", Legibility.ratio(on, light) >= Legibility.TEXT)
                assertTrue("$name is lost on its ground", abs(tone(on) - tone(below)) >= 13.0)
            }
        }
    }

    private companion object {
        const val OPAQUE = 0xFF000000.toInt()

        fun tone(argb: Int): Double = ColorMath.lstarFromArgb(argb)

        val ACCENTS = listOf(
                0xFFF2A65A.toInt(), 0xFF7FB08B.toInt(), 0xFFC4566B.toInt(), 0xFF6D5BA8.toInt(),
                0xFF5BC0EB.toInt(), 0xFF16243F.toInt(), 0xFFE7D8B8.toInt())

        /** Grounds a window can end up on: [GroundVeil] keeps them out of the middle greys. */
        val GROUNDS = listOf(
                0xFF000000.toInt(), 0xFF101014.toInt(), 0xFF26150D.toInt(), 0xFF3A2416.toInt(),
                0xFF4A4A4E.toInt(), 0xFFB9B7B5.toInt(), 0xFFDCE7EE.toInt(), 0xFFF6F1E7.toInt(),
                0xFFFFFFFF.toInt())
    }
}
