package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Where a layout is measured, and the clock and the row of buttons over every kind of cover. */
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
    fun `the white clock of every layout turns black with the title`() {
        fun clock(face: String, cover: BackdropBand?) = TextAreas.clock(face, Legibility.WHITE) { cover }
        // A bright corner over a dark cover.
        val corner = BackdropBand(.3f, .05f, .95f, .1f, .05f, .2f)
        // Black dots on yellow.
        val dots = BackdropBand(.5f, .01f, .8f, .7f, .05f, .8f)
        for (face in listOf("classic", "expressive", "material", "poster", "split")) {
            assertEquals(face, CoverInk.Letters(Legibility.BLACK), clock(face, white))
            for (cover in listOf(black, corner, null)) {
                assertEquals(face, CoverInk.Letters(Legibility.WHITE), clock(face, cover))
            }
            assertEquals(face, CoverInk.Letters(Legibility.WHITE, shadowed = true), clock(face, dots))
        }
        assertEquals(Legibility.BLACK, clock("expressive", BackdropBand.uniform(.42f)).ink)
        // At the opacity the clock starts with.
        assertTrue(ratio(withAlpha(Legibility.BLACK, .60f), .9f) >= Legibility.TEXT)
    }

    @Test
    fun `a line is measured with the room beside it and a nudge does not move it`() {
        val line = TextAreas.row(.30f, .60f, .52f, .57f)
        assertEquals(TextArea(.30f, .70f, .52f, .57f), line)
        assertEquals(line, TextAreas.row(.302f, .598f, .521f, .569f))
        // A single letter and a line from edge to edge stay on the glass.
        assertEquals(TextArea(.45f, .55f, .5f, .6f), TextAreas.row(.49f, .51f, .5f, .6f))
        assertEquals(TextArea(.08f, .92f, 0f, 1f), TextAreas.row(-.2f, 1.2f, -.1f, 1.1f))
    }

    @Test
    fun `two lines over the steps of a stair see every step`() {
        val stairs = GroundPicture(48, 48, IntArray(48 * 48) {
            if (it / 48 % 4 < 2) Legibility.WHITE else 0xFF1B3FD0.toInt() })
        for (top in listOf(.50f, .52f, .54f, .56f, .58f)) for (height in listOf(.05f, .09f, .125f, .1875f, .25f)) {
            val band = stairs.band(TextArea(.2f, .8f, top, top + height))
            assertTrue("$top $height", CoverInk.letters(Legibility.WHITE, band).shadowed)
        }
    }

    @Test
    fun `every zone and every line is measured on the glass`() {
        val areas = (0 until ScreenQuadrant.COUNT).map(TextAreas::zone) +
                listOf(TextAreas.line(-.1f, .1f), TextAreas.line(.3f, .7f), TextAreas.line(.95f, 1.2f)) +
                MiniButtonPlacement.entries.map(TextAreas::miniButtons)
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
            assertEquals(scene, CoverInk.Letters(Legibility.WHITE),
                    TextAreas.clock(scene, Legibility.WHITE) { error("not its ground") })
        }
    }

    @Test
    fun `the buttons stay white until nothing holds them`() {
        val own = TransportColors(0x1AFFFFFF, Legibility.WHITE, 0, Legibility.WHITE, sideLine = Legibility.WHITE)
        val corner = BackdropBand(.3f, .05f, .9f, .1f)
        listOf(RowGround(), RowGround(black, black, black), RowGround(corner, corner, black)).forEach {
            assertEquals(own, it.row(own))
            assertEquals(0xFFDDE6EE.toInt(), it.ring(0xFFDDE6EE.toInt()))
            assertEquals(0x2EFFFFFF, it.ringRest(.18f))
        }
        val pale = RowGround(white, white, white)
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
    fun `a play button on the sun turns without the two on the hills beside it`() {
        val own = TransportColors(0, Legibility.WHITE, 0, Legibility.WHITE)
        val hill = BackdropBand.uniform(.05f)
        val middle = RowGround(play = white, previous = hill, next = hill)
        assertEquals(Legibility.BLACK, middle.row(own).ink)
        assertEquals(Legibility.WHITE, middle.row(own).sideInk)
        assertEquals("the other way about", own.copy(sideInk = Legibility.BLACK),
                RowGround(play = hill, previous = white, next = white).row(own))
        // The two are a pair: one alone is not turned, and both are where black can be read on both.
        assertEquals(own, RowGround(hill, white, hill).row(own))
        assertEquals(own.copy(sideInk = Legibility.BLACK),
                RowGround(hill, white, BackdropBand.uniform(.25f)).row(own))
    }
}
