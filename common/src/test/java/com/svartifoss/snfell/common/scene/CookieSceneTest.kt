package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.glass.GlassShape
import kotlin.math.pow
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CookieSceneTest {
    private val buttons = CookieScene.buttons

    private fun now(buttonsShown: Boolean = true) = SceneMoment().apply {
        title = "A song"
        artist = "Somebody"
        clock = "10:09"
        showButtons = buttonsShown
        colors = SceneColors(0xC2185B, 0x2C4FD6, 0xE0A030)
    }

    /** What a line may cover, from one side of its room to the other. */
    private fun area(line: SceneLine): GlassShape {
        val left = if (line.side == SceneLine.Side.CENTER) line.x - line.width / 2f else line.x
        val top = line.y - line.size * .7f - (line.lines - 1) * line.size * 1.15f
        return GlassShape(left, top, left + line.width, line.y, 0f)
    }

    private fun apart(a: GlassShape, b: GlassShape) =
            a.right <= b.left || b.right <= a.left || a.bottom <= b.top || b.bottom <= a.top

    @Test
    fun `the buttons and the text leave each other alone`() {
        CookieScene.lines(now()).forEach { line ->
            assertTrue("${line.part} and play", apart(area(line), buttons.play))
            assertTrue("${line.part} and the pill", apart(area(line), buttons.steps))
        }
        assertTrue(apart(buttons.play, buttons.steps))
    }

    /** By the quality guideline for watches, on the smallest one there is. */
    @Test
    fun `every button is large enough for a finger`() {
        listOf(192f, 206f, 225f, 233f, 240f).forEach { screen ->
            val scale = screen / SceneMath.SIZE
            assertTrue(buttons.play.width * scale >= 48f)
            val touch = listOf(false, true).map { buttons.touch(it, scale) }
            touch.forEach {
                assertTrue("$screen: ${it.width * scale} by ${it.height * scale}",
                        it.width * scale >= 47.99f && it.height * scale >= 47.99f)
                assertTrue(apart(it, buttons.play))
            }
            // No touch falls between the two, and what is seen answers.
            assertEquals(touch[0].right, touch[1].left, 0f)
            assertTrue(touch[0].left <= buttons.steps.left && touch[1].right >= buttons.steps.right)
            listOf(false, true).forEach { next ->
                assertTrue(touch[if (next) 1 else 0].distance(buttons.stepX(next), buttons.steps.centerY) < -14f)
            }
        }
    }

    @Test
    fun `what has been heard can be told from the play button`() {
        for (progress in listOf(0xFF1A237E, 0xFFFFF59D, 0xFF9E9E9E).map { it.toInt() }) {
            fun painted(style: String) = TransportColors.of("cookie", style, 0xFFC2185B.toInt(),
                    listOf(0xFF2C4FD6.toInt()), progress)
            for (style in listOf(TransportColors.OWN, TransportColors.WHITE, TransportColors.DARK)) {
                val colors = painted(style)
                assertTrue(style, Legibility.ratio(colors.fill, SceneButtons.heard(colors, progress)) >=
                        Legibility.GLYPH - .01)
            }
            // Nobody knows what is behind one that lets the cover through.
            val clear = painted(TransportColors.TRANSLUCENT)
            assertEquals(clear.ink, SceneButtons.heard(clear, progress))
        }
    }

    /** What is seen of a grey through light letters that are not quite opaque, and the shade. */
    private fun contrast(cover: Float, dark: Float, letters: Float): Float {
        val ground = cover * (1f - dark) + .04f * dark
        val text = letters + ground * (1f - letters)
        return (text.pow(2.2f) + .05f) / (ground.pow(2.2f) + .05f)
    }

    @Test
    fun `the text can be read on any cover`() {
        for (step in 0..20) {
            val cover = step / 20f
            val strength = CookieScene.strength(cover)
            CookieScene.lines(now()).forEach { line ->
                val area = area(line)
                // The clock is dimmed by a setting that starts at 72 percent.
                val letters = if (line.part == SceneLine.Part.CLOCK) .72f else (line.color ushr 24) / 255f
                val least = if (line.part == SceneLine.Part.TITLE) 3f else 4.5f
                // The digits of the clock take the middle half of its room.
                val aside = if (line.part == SceneLine.Part.CLOCK) area.width / 4f else 0f
                for (x in listOf(area.left + aside, area.right - aside)) for (y in listOf(area.top, area.bottom)) {
                    val seen = contrast(cover, CookieScene.darkness(x, y) * strength, letters)
                    assertTrue("${line.part} at $x, $y on a grey of $cover: $seen", seen >= least - .05f)
                }
            }
        }
    }

    /** The more light there is in a cover, the more it is darkened, and never past what was drawn. */
    @Test
    fun `a dark cover is hardly darkened`() {
        val strengths = (0..20).map { CookieScene.strength(it / 20f) }
        assertEquals(strengths.sorted(), strengths)
        assertTrue(strengths.first() < .35f)
        assertEquals(1f, strengths.last(), .001f)
    }

    @Test
    fun `only the light behind the text counts`() {
        val black = 0xFF shl 24
        val cover = IntArray(15 * 15) { black }
        assertEquals(0f, CookieScene.lightest(cover, buttons.play), .001f)
        // White in the row at the bottom right, and nowhere near the clock.
        cover[11 * 15 + 9] = -1
        assertEquals(1f, CookieScene.lightest(cover, GlassShape(99f, 122f, 203f, 190f, 0f)), .001f)
        assertEquals(0f, CookieScene.lightest(cover, GlassShape(32f, 41f, 94f, 57f, 0f)), .001f)
    }

    @Test
    fun `without buttons a line says that it is paused`() {
        assertEquals(0, CookieScene.lines(now()).count { it.marksPause })
        assertEquals(1, CookieScene.lines(now(buttonsShown = false)).count { it.marksPause })
    }
}
