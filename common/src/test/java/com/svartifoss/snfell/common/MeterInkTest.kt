package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins that a volume or progress meter can be seen on the ground it lies on, whatever the cover and
 * the theme: its fill was the album's light tone on a light theme, light on light.
 */
class MeterInkTest {

    private fun flat(color: Int) = BackdropBand.uniform(Legibility.luminance(color).toFloat())

    private fun worst(color: Int, ground: BackdropBand) = GroundVeil.worstRatio(color, ground)

    /** What the ground is once the strip that a mixed one gets is under the meter. */
    private fun seen(ink: MeterInk, ground: BackdropBand) = GroundVeil.under(ink.bed, ground)

    @Test
    fun `the fill stands out from every ground`() {
        GROUNDS.forEach { (name, ground) ->
            val ink = MeterInk.on(ground)
            ACCENTS.forEach { accent ->
                val shown = ink.shown(accent)
                val ratio = worst(shown, seen(ink, ground))
                val needed = if (ink.mirrored) MeterInk.ON_LIGHT else MeterInk.ON_DARK
                assertTrue("%08x on %s is %08x, %.2f to one".format(accent, name, shown, ratio),
                        ratio >= needed - .25)
            }
        }
    }

    @Test
    fun `the fill stands out from its own track`() {
        GROUNDS.forEach { (name, ground) ->
            val ink = MeterInk.on(ground)
            val under = seen(ink, ground)
            val track = GroundVeil.under(if (ink.mirrored) 0x35000000 else 0x35FFFFFF, under)
            ACCENTS.forEach { accent ->
                val ratio = worst(ink.shown(accent), track)
                assertTrue("%08x beside the track on %s, %.2f to one".format(accent, name, ratio),
                        ratio >= MeterInk.BESIDE_TRACK - .15)
            }
        }
    }

    @Test
    fun `on a dark ground a colour that can be seen is the album's own`() {
        val ink = MeterInk.on(WindowColors.BLACK_GROUND)
        assertFalse(ink.mirrored)
        assertEquals(0, ink.bed)
        listOf(0xFFF2A65A.toInt(), 0xFF7FB08B.toInt(), 0xFFFFFFFF.toInt(), 0x80F2A65A.toInt()).forEach {
            assertEquals("%08x".format(it), it, ink.lit(it))
        }
    }

    @Test
    fun `turned over a colour keeps its hue`() {
        ACCENTS.filter { Hct.fromInt(it).chroma > 24.0 }.forEach { accent ->
            val hue = Hct.fromInt(accent).hue
            val turned = Hct.fromInt(MeterInk.on(flat(PALE)).shown(accent)).hue
            val apart = abs(((hue - turned) + 540.0) % 360.0 - 180.0)
            assertTrue("%08x moved by %.0f degrees".format(accent, apart), apart < 32.0)
        }
    }

    @Test
    fun `white becomes black and black white, and a clear colour stays as clear`() {
        assertEquals(Legibility.BLACK, MeterInk.mirror(Legibility.WHITE))
        assertEquals(Legibility.WHITE, MeterInk.mirror(Legibility.BLACK))
        assertEquals(0x35000000, MeterInk.mirror(0x35FFFFFF))
        // What the canvas does with the matrix is what the tests above did with the function.
        ACCENTS.forEach { color ->
            val rgb = floatArrayOf(
                    ((color shr 16) and 0xFF).toFloat(), ((color shr 8) and 0xFF).toFloat(),
                    (color and 0xFF).toFloat())
            val channels = (0..2).map { row ->
                (0..2).sumOf { (MeterInk.MIRROR[row * 5 + it] * rgb[it]).toDouble() } +
                        MeterInk.MIRROR[row * 5 + 4]
            }
            val mirrored = MeterInk.mirror(color)
            listOf(16, 8, 0).forEachIndexed { index, shift ->
                assertEquals(channels[index].coerceIn(0.0, 255.0),
                        ((mirrored shr shift) and 0xFF).toDouble(), 1.0)
            }
        }
    }

    /** A ring in a colour the user picked, on a cover that is pale all round. */
    @Test
    fun `where a picked colour is kept only the clear part turns dark`() {
        fun drawn(color: Int): List<Double> {
            val argb = listOf(16, 8, 0, 24).map { (color ushr it) and 0xFF }
            return (0..2).map { row ->
                (0..3).sumOf { MeterInk.MIRROR_REST[row * 5 + it].toDouble() * argb[it] } +
                        MeterInk.MIRROR_REST[row * 5 + 4]
            }.map { it.coerceIn(0.0, 255.0) }
        }
        (ACCENTS + Legibility.WHITE + Legibility.BLACK).forEach { color ->
            val solid = color or 0xFF000000.toInt()
            listOf(16, 8, 0).forEachIndexed { index, shift ->
                assertEquals("%08x".format(solid), ((solid shr shift) and 0xFF).toDouble(), drawn(solid)[index], .01)
            }
        }
        listOf(0x33FFFFFF, 0x24FFFFFF, 0x35FFFFFF).forEach { track ->
            assertTrue("%08x".format(track), drawn(track).all { it <= 3.0 })
        }
        // How much of it is let through is left alone.
        assertEquals(listOf(0f, 0f, 0f, 1f, 0f), MeterInk.MIRROR_REST.drop(15))
    }

    @Test
    fun `a meter over dark and light alike gets a strip to lie on`() {
        val both = BackdropBand(.5f, .02f, .9f)
        val ink = MeterInk.on(both)
        assertTrue(ink.bed != 0)
        assertTrue(Contrast.ratioOfYs(100.0 * Legibility.luminance(ink.shown(0xFFF2A65A.toInt())),
                100.0 * seen(ink, both).mean) >= MeterInk.ON_DARK)
    }

    /** Brass, neon and parchment are fixed, so it is their ground that moves. */
    @Test
    fun `a layout's own meter lies on a ground close to the one it was drawn for`() {
        GROUNDS.forEach { (name, ground) ->
            val ink = MeterInk.on(ground, ownColours = true)
            val under = seen(ink, ground)
            if (ink.mirrored) assertTrue("$name is too dark for it", under.darkest > .75f)
            else assertTrue("$name is too light for it", under.lightest < .04f)
        }
        assertEquals("a black ground needs no strip", 0,
                MeterInk.on(WindowColors.BLACK_GROUND, ownColours = true).bed)
    }

    @Test
    fun `beside a strong track the fill goes further`() {
        GROUNDS.forEach { (name, ground) ->
            val ink = MeterInk.on(ground)
            val strong = 0x88CCCCCC.toInt()
            val track = GroundVeil.under(
                    if (ink.mirrored) MeterInk.mirror(strong) else strong, seen(ink, ground))
            ACCENTS.forEach { accent ->
                val fill = ink.lit(accent, strong)
                val shown = if (ink.mirrored) MeterInk.mirror(fill) else fill
                assertTrue("%08x on %s".format(accent, name),
                        worst(shown, track) >= MeterInk.BESIDE_TRACK - .2)
            }
        }
    }

    @Test
    fun `the player's ring is only turned over where all of it lies on light`() {
        fun ground(color: (Int) -> Long) = GroundPicture(48, 48, IntArray(48 * 48) { color(it).toInt() })
        assertNotNull(ground { 0xFFF3EEE4 }.ringInk)
        assertNull("a dark cover", ground { 0xFF2B1B4A }.ringInk)
        assertNull("a cover that is dark at the bottom", ground { if (it < 48 * 24) 0xFFF3EEE4 else 0xFF15101A }.ringInk)
    }

    private companion object {
        val PALE = 0xFFF6F1E7.toInt()

        val GROUNDS: Map<String, BackdropBand> = buildMap {
            put("black", WindowColors.BLACK_GROUND)
            (0..100 step 5).forEach { tone ->
                val grey = Legibility.withTone(0xFF808080.toInt(), tone.toDouble())
                put("grey $tone", BackdropBand.uniform(Legibility.luminance(grey).toFloat()))
            }
            put("a pale cover", BackdropBand.uniform(Legibility.luminance(PALE).toFloat()))
            put("a cover from dark to pale", BackdropBand(.4f, .01f, .85f))
            put("a busy grey cover", BackdropBand(.25f, .06f, .45f))
            put("a light theme with a shadow", BackdropBand(.7f, .4f, .9f))
        }

        val ACCENTS = listOf(
                0xFFF2A65A.toInt(), 0xFFFFD54F.toInt(), 0xFFF6F1E7.toInt(), 0xFFFFFFFF.toInt(),
                0xFF8E8C8A.toInt(), 0xFF3A3938.toInt(), 0xFF000000.toInt(), 0xFF16243F.toInt(),
                0xFF0000FF.toInt(), 0xFF33FF66.toInt(), 0xFF7FB08B.toInt(), 0xFFC4566B.toInt(),
                0xFF6D5BA8.toInt(), 0xFF5BC0EB.toInt(), 0xFFFF0000.toInt())
    }
}
