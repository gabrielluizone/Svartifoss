package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.ColorMath
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pins the colours of a watch window that is not the player: a marked row in the theme's own colour,
 * whatever that colour is, and ink that reads on whatever ground the theme puts under it.
 */
class WindowColorsTest {

    private val idle = QueueRowSkin(QueueRowFill.Solid(IDLE), WHITE)

    /** The queue's playing row in a style that only fills it. */
    private fun playing(lit: Int) = QueueRowSkin(QueueRowFill.Solid(lit), BLACK)

    private fun fillOf(skin: QueueRowSkin) = (skin.fill as QueueRowFill.Solid).color

    @Test
    fun `a quiet line keeps its transparency on black and gives some up on a mid tone`() {
        assertEquals(.6f, WindowColors.quietAlpha(WHITE, .6f, WindowColors.BLACK_GROUND), 0f)
        val middle = WindowColors.quietAlpha(WHITE, .6f, BackdropBand.uniform(.14f))
        assertTrue(middle > .8f && middle <= 1f)
        // Dark ink on a light ground works the same way.
        assertEquals(.65f, WindowColors.quietAlpha(BLACK, .65f, BackdropBand.uniform(.9f)), 0f)
    }

    @Test
    fun `the marked row is the theme's colour and not a lighter one`() {
        val marked = WindowColors.marked(playing(MINT), idle, accent = SAGE, lit = MINT)
        assertEquals(SAGE, fillOf(marked))
        assertEquals(BLACK, marked.onColor)
    }

    @Test
    fun `a marked row stands apart from the others and can be read, whatever the cover`() {
        ACCENTS.forEach { accent ->
            listOf(IDLE, PALE).forEach { rest ->
                val marked = WindowColors.marked(
                        playing(MINT), QueueRowSkin(QueueRowFill.Solid(rest), WHITE), accent, MINT)
                val fill = fillOf(marked)
                val name = "%08x on %08x".format(accent, rest)
                assertTrue("$name is lost among the rows", Legibility.meets(fill, rest, Legibility.GLYPH))
                assertTrue("$name cannot be read", Legibility.meets(marked.onColor, fill, Legibility.TEXT))
            }
        }
    }

    @Test
    fun `a style that draws its playing row keeps its drawing`() {
        val drawn = QueueRowSkin(
                QueueRowFill.Solid(0), SAGE, keyline = QueueRowKeyline(SAGE))
        assertSame(drawn, WindowColors.marked(drawn, idle, accent = SAGE, lit = MINT))
        val blend = QueueRowSkin(
                QueueRowFill.Gradient(QueueRowFill.Direction.VERTICAL, listOf(MINT, SAGE)), BLACK)
        assertSame(blend, WindowColors.marked(blend, idle, accent = SAGE, lit = MINT))
    }

    @Test
    fun `what is chosen is a dark pill, set apart from the rows at rest and read, on any ground`() {
        listOf(0f, .02f, .05f, .1f, .18f, .4f, .7f, 1f).map(BackdropBand::uniform).forEach { ground ->
            ACCENTS.forEach { accent ->
                val rest = QueueRowSkin(
                        QueueRowFill.Solid(RowSurface.resting(accent, ground)), WHITE)
                val chosen = WindowColors.chosen(playing(MINT), rest, accent, MINT, ground)
                val fill = fillOf(chosen)
                val under = WindowColors.groundUnder(rest.fill, ground)
                val name = "%08x on a ground of %s".format(accent, ground.mean)
                assertTrue("$name cannot be read", Legibility.meets(chosen.onColor, fill, Legibility.TEXT))
                val step = ColorMath.lstarFromArgb(fill) - ColorMath.lstarFromY(under.mean * 100.0)
                assertTrue("$name is one more of the rows: $step", abs(step) >= 9.0)
            }
        }
        // On the app's own black it is the theme's dark container and not the row that shines.
        val dark = WindowColors.chosen(playing(MINT), idle, SAGE, MINT)
        assertEquals(RowSurface.chosen(SAGE, WindowColors.BLACK_GROUND), fillOf(dark))
    }

    @Test
    fun `among dark rows what is chosen is a step lighter, and past that the theme's colour`() {
        fun rest(tone: Double) = QueueRowSkin(
                QueueRowFill.Solid(RowSurface.tinted(SAGE, tone, light = false)), WHITE)
        val lighter = WindowColors.chosen(playing(MINT), rest(30.0), SAGE, MINT)
        assertEquals(44.0, ColorMath.lstarFromArgb(fillOf(lighter)), .6)
        assertEquals(WHITE, lighter.onColor)
        assertEquals(WindowColors.marked(playing(MINT), rest(42.0), SAGE, MINT),
                WindowColors.chosen(playing(MINT), rest(42.0), SAGE, MINT))
    }

    @Test
    fun `a style that draws its playing row keeps its drawing for what is chosen`() {
        val drawn = QueueRowSkin(QueueRowFill.Solid(0), SAGE, border = QueueRowStroke(3f, SAGE))
        assertSame(drawn, WindowColors.chosen(drawn, idle, accent = SAGE, lit = MINT))
    }

    @Test
    fun `an offer is an outline that can be seen on any ground, and nothing behind its words`() {
        listOf(0f, .05f, .18f, .4f, .7f, 1f).map(BackdropBand::uniform).forEach { ground ->
            ACCENTS.forEach { accent ->
                val skin = WindowColors.outlined(accent, ground)
                val name = "%08x on a ground of %s".format(accent, ground.mean)
                assertEquals(QueueRowFill.Solid(0), skin.fill)
                assertTrue("$name is lost",
                        Legibility.isLegibleOver(skin.border!!.color, ground, Legibility.GLYPH))
                assertTrue("$name cannot be read",
                        Legibility.isLegibleOver(skin.onColor, ground, Legibility.TEXT))
            }
        }
    }

    @Test
    fun `a row that lets the ground through is read on that ground`() {
        val bare = QueueRowSkin(QueueRowFill.Solid(0), WHITE)
        assertEquals(WHITE, WindowColors.rowInk(bare, WindowColors.BLACK_GROUND))
        val paper = BackdropBand.uniform(Legibility.luminance(PALE).toFloat())
        val ink = WindowColors.rowInk(bare, paper)
        assertNotEquals(WHITE, ink)
        assertTrue(Legibility.isLegibleOver(ink, paper, Legibility.TEXT))
    }

    @Test
    fun `an opaque row keeps the ink it was designed with`() {
        val paper = BackdropBand.uniform(.9f)
        assertEquals(WHITE, WindowColors.rowInk(idle, paper))
    }

    @Test
    fun `white on a light ground is black, and a colour stays that colour`() {
        val paper = BackdropBand.uniform(Legibility.luminance(PALE).toFloat())
        assertEquals(WHITE, WindowColors.onGround(WHITE, WindowColors.BLACK_GROUND))
        assertEquals(BLACK, WindowColors.onGround(WHITE, paper))
        assertEquals("a softened white is white", BLACK, WindowColors.onGround(0xB3FFFFFF.toInt(), paper))
        assertEquals(SAGE, WindowColors.onGround(SAGE, WindowColors.BLACK_GROUND))
        val sage = WindowColors.onGround(SAGE, paper)
        assertTrue(Legibility.isLegibleOver(sage, paper, Legibility.TEXT))
        assertNotEquals(BLACK, sage)
    }

    @Test
    fun `a clear fill leaves the ground it is mixed with, as the canvas mixes it`() {
        val ground = BackdropBand(
                Legibility.luminance(0xFF808080.toInt()).toFloat(),
                Legibility.luminance(BLACK).toFloat(),
                Legibility.luminance(WHITE).toFloat())
        val clear = 0x80000000.toInt()
        val under = WindowColors.groundUnder(QueueRowFill.Solid(clear), ground)
        fun mixed(color: Int) = Legibility.luminance(Legibility.composite(clear, color)).toFloat()
        assertEquals(mixed(0xFF808080.toInt()), under.mean, .004f)
        assertEquals(mixed(BLACK), under.darkest, .004f)
        assertEquals(mixed(WHITE), under.lightest, .004f)
    }

    @Test
    fun `a control by itself is seen on every ground, and what it says can be read`() {
        listOf(0f, .05f, .18f, .4f, .7f, 1f).map(BackdropBand::uniform).forEach { ground ->
            ACCENTS.forEach { accent ->
                val fill = WindowColors.control(accent, MINT, ground)
                val name = "%08x on a ground of %s".format(accent, ground.mean)
                assertTrue("$name is lost", Legibility.isLegibleOver(fill, ground, Legibility.GLYPH))
                assertTrue("$name cannot be read",
                        Legibility.meets(WindowColors.onControl(fill), fill, Legibility.TEXT))
            }
        }
    }

    private companion object {
        const val WHITE = 0xFFFFFFFF.toInt()
        const val BLACK = 0xFF000000.toInt()
        const val IDLE = 0xFF1E1E20.toInt()
        /** The idle row of a light theme. */
        const val PALE = 0xFFECECEC.toInt()
        const val SAGE = 0xFF87A89F.toInt()
        /** What the sage becomes when it is lifted for a row that shines. */
        const val MINT = 0xFF74CBB4.toInt()

        /** A dark cover, a light one, greys of every depth and a few plain colours. */
        val ACCENTS = listOf(
                SAGE, 0xFF0A1450.toInt(), 0xFFFAE8B0.toInt(), 0xFF101010.toInt(),
                0xFF808080.toInt(), 0xFF8A8784.toInt(), 0xFFF5F5F5.toInt(),
                0xFFE53935.toInt(), 0xFF1ED760.toInt(), 0xFF8C70F6.toInt())
    }
}
