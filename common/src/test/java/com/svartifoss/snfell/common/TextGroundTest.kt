package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The title, the artist and the time of Expressive and Material over every kind of cover. */
class TextGroundTest {

    private val black = BackdropBand.uniform(0f)
    private val white = BackdropBand.uniform(.9f)

    private fun ratio(ink: Int, ground: Float): Double {
        val seen = GroundVeil.under(ink, BackdropBand.uniform(ground)).mean
        return Contrast.ratioOfYs(seen * 100.0, ground * 100.0)
    }

    private fun withAlpha(color: Int, alpha: Float) =
            (color and 0x00FFFFFF) or ((alpha * 255f).toInt() shl 24)

    @Test
    fun `on a dark ground everything stays as it was drawn`() {
        listOf(TextGround(), TextGround(black, black, black)).forEach {
            assertEquals(Legibility.WHITE, it.titleInk)
            assertEquals(.70f, it.artistAlpha(0xFFF2A65A.toInt(), .70f), 0f)
            assertEquals(0xB3FFFFFF.toInt(), it.timeInk(.70f))
        }
    }

    @Test
    fun `a faint artist gives up transparency until it reads`() {
        // The pink of a dark purple cover, over the glow of its own colour: 3.5 to 1 as drawn.
        val pink = 0xFFC37997.toInt()
        val ground = .0156f
        assertTrue(ratio(withAlpha(pink, .70f), ground) < Legibility.TEXT)
        val alpha = TextGround(artist = BackdropBand.uniform(ground)).artistAlpha(pink, .70f)
        assertTrue("$alpha", alpha > .70f && alpha < 1f)
        assertTrue(ratio(withAlpha(pink, alpha), ground) >= Legibility.TEXT - .1)
    }

    @Test
    fun `on a cover that is pale all over the white turns black`() {
        val ground = TextGround(white, white, white)
        assertEquals(Legibility.BLACK, ground.titleInk)
        assertEquals(0, ground.timeInk(.70f) and 0x00FFFFFF)
        assertTrue(ratio(ground.timeInk(.70f), .9f) >= Legibility.TEXT)
    }

    @Test
    fun `the white clock of every layout turns black with the title`() {
        val busy = BackdropBand(.5f, .05f, .95f)
        for (face in listOf("classic", "expressive", "material", "poster", "split")) {
            assertEquals(face, Legibility.BLACK, TextAreas.clockWhite(face) { white })
            for (cover in listOf(black, busy, null)) {
                assertEquals(face, Legibility.WHITE, TextAreas.clockWhite(face) { cover })
            }
        }
        // Depth darkens the top of its cover itself, so there white holds out longer.
        val light = BackdropBand.uniform(.34f)
        assertEquals(Legibility.BLACK, TextAreas.clockWhite("expressive") { light })
        assertEquals(Legibility.WHITE, TextAreas.clockWhite("depth") { light })
        assertEquals(Legibility.BLACK, TextAreas.clockWhite("depth") { white })
        // At the opacity the clock starts with.
        assertTrue(ratio(withAlpha(Legibility.BLACK, .60f), .9f) >= Legibility.TEXT)
    }

    @Test
    fun `Poster and Studio are measured where the user put the text`() {
        for (face in listOf("poster", "studio")) {
            assertTrue(TextAreas.artist(face).top in .5f..TextAreas.artist("halo").top)
            assertTrue(TextAreas.title(face).bottom <= TextAreas.artist(face).top)
            assertEquals(TextAreas.artist("halo"), TextAreas.artist(face, TextBlockPosition.BOTTOM))
            assertEquals(TextAreas.artist("expressive"), TextAreas.artist(face, TextBlockPosition.TOP))
        }
        // Another layout keeps its place whatever that setting says.
        assertEquals(TextAreas.artist("halo"), TextAreas.artist("halo", TextBlockPosition.TOP))
    }

    @Test
    fun `every zone and every line is measured on the glass`() {
        val areas = (0 until ScreenQuadrant.COUNT).map(TextAreas::zone) +
                listOf(TextAreas.line(-.1f, .1f), TextAreas.line(.3f, .7f), TextAreas.line(.95f, 1.2f))
        for (area in areas) {
            assertTrue("$area", area.left in 0f..area.right && area.right <= 1f)
            assertTrue("$area", area.top in 0f..area.bottom && area.bottom <= 1f && area.top < area.bottom)
        }
        assertTrue(TextAreas.zone(ScreenQuadrant.TOP).bottom < TextAreas.zone(ScreenQuadrant.BOTTOM).top)
        assertTrue(TextAreas.zone(ScreenQuadrant.LEFT).right < TextAreas.zone(ScreenQuadrant.RIGHT).left)
    }

    @Test
    fun `a scene keeps the clock it writes itself`() {
        for (scene in SceneFaces.KEYS) {
            assertEquals(scene, Legibility.WHITE, TextAreas.clockWhite(scene) { error("not its ground") })
        }
    }

    @Test
    fun `the buttons stay white until nothing holds them`() {
        val own = TransportColors(0x1AFFFFFF, Legibility.WHITE, 0, Legibility.WHITE, sideLine = Legibility.WHITE)
        listOf(TextGround(), TextGround(controls = black), TextGround(controls = BackdropBand(.5f, .05f, .9f))).forEach {
            assertEquals(own, it.row(own))
            assertEquals(0xFFDDE6EE.toInt(), it.ring(0xFFDDE6EE.toInt()))
            assertEquals(0x2EFFFFFF, it.ringRest(.18f))
        }
        val pale = TextGround(controls = white)
        val turned = pale.row(own)
        assertEquals(Legibility.BLACK, turned.ink)
        assertEquals(Legibility.BLACK, turned.sideInk)
        assertEquals(Legibility.BLACK, turned.sideLine)
        assertEquals("no line stays no line", 0, turned.line)
        assertTrue(Legibility.ratioToLuminance(pale.ring(0xFFDDE6EE.toInt()), .9) >= Legibility.GLYPH - .05)
        // A button with a fill of its own holds its icon whatever the cover is like.
        val dark = TransportColors(0xFF202024.toInt(), Legibility.WHITE, 0xFF202024.toInt(), Legibility.WHITE)
        assertEquals(dark, pale.row(dark))
    }

    @Test
    fun `the colours are measured where the layout writes`() {
        // As far down as the phone and the watch draw them: see ExpressivePreviewText.
        listOf("expressive", "material", "now_playing", "kitkat").forEach { face ->
            val title = TextAreas.title(face)
            val artist = TextAreas.artist(face)
            assertTrue(face, title.top < .2f && title.bottom > .25f)
            assertTrue(face, artist.top < .3f && artist.bottom < .4f)
            assertTrue(face, title.left > TextAreas.title("immersive").left)
        }
        assertTrue(TextAreas.artist("immersive").top > .6f)
    }
}
