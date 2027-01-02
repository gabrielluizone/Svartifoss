package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** What a layout writes in on the cover itself, from a black one to a white one. */
class CoverInkTest {

    private val small = CoverInk.Size.SMALL
    private val white = BackdropBand.uniform(1f)
    private val artists = listOf(0xFFD9CCFF, 0xFFF2A65A, 0xFFC37997, 0xFFA9C4E4, 0xFF8BC34A).map { it.toInt() }
    private val grounds = (0..50).map { it / 50f }

    private fun withAlpha(color: Int, alpha: Float) =
            (color and 0x00FFFFFF) or ((alpha * 255f).toInt() shl 24)

    /** How far [ink] stands out with the cover showing through it. */
    private fun seen(ink: Int, ground: Float): Double = Contrast.ratioOfYs(
            GroundVeil.under(ink, BackdropBand.uniform(ground)).mean * 100.0, ground * 100.0)

    @Test
    fun `what reads stays as it was designed`() {
        for (ground in listOf(0f, .005f, .01f)) {
            val band = BackdropBand.uniform(ground)
            for (ink in artists + Legibility.WHITE + withAlpha(Legibility.WHITE, .9f)) {
                CoverInk.Size.entries.forEach { assertEquals(ink, CoverInk.of(ink, band, it)) }
            }
        }
        assertEquals("nothing measured", artists[0], CoverInk.of(artists[0], null, small))
        assertEquals("nothing drawn", 0x00FFFFFF, CoverInk.of(0x00FFFFFF, white))
    }

    @Test
    fun `no cover leaves a title, an artist or a time unread`() {
        for (ground in grounds) {
            val band = BackdropBand.uniform(ground)
            for (alpha in listOf(1f, .87f, .76f, .62f)) {
                val title = CoverInk.of(withAlpha(Legibility.WHITE, alpha), band)
                assertTrue("title at $alpha on $ground", seen(title, ground) >= Legibility.GLYPH - .1)
                for (artist in artists) {
                    val ink = CoverInk.of(withAlpha(artist, alpha), band, small)
                    assertTrue("$artist at $alpha on $ground", seen(ink, ground) >= Legibility.GLYPH - .15)
                }
            }
        }
    }

    @Test
    fun `the artist turns dark where the title beside it does`() {
        for (ground in grounds) {
            val band = BackdropBand.uniform(ground)
            val title = CoverInk.of(Legibility.WHITE, band)
            for (artist in artists) {
                val ink = CoverInk.of(artist, band, small)
                assertEquals("$artist on $ground", title == Legibility.WHITE,
                        Legibility.luminance(ink) > ground)
            }
        }
    }

    @Test
    fun `an ink goes by most of what is behind it`() {
        // Black dots on yellow, and a bright corner over a night sky.
        assertEquals(Legibility.BLACK, CoverInk.of(Legibility.WHITE, BackdropBand(.6f, .01f, .8f, .75f)))
        assertEquals(Legibility.WHITE, CoverInk.of(Legibility.WHITE, BackdropBand(.3f, .01f, .9f, .06f)))
    }

    @Test
    fun `a colour clears the brightest part of a dark band where a light tone can`() {
        val band = BackdropBand(.08f, .01f, .15f, .06f)
        for (artist in artists) {
            val ink = CoverInk.of(artist, band, small)
            assertTrue("$artist", Legibility.ratioToLuminance(ink, .15) >= Legibility.TEXT - .1)
        }
        // A dark colour of the user's that reads on a middle tone stays dark.
        val ink = 0xFF101830.toInt()
        assertEquals(ink, CoverInk.of(ink, BackdropBand.uniform(.28f), small))
    }

    @Test
    fun `what is meant to be faint turns over and gets no stronger`() {
        val faint = withAlpha(Legibility.WHITE, .22f)
        val turned = CoverInk.of(faint, white, CoverInk.Size.FAINT)
        assertEquals(faint ushr 24, turned ushr 24)
        assertEquals(0, turned and 0x00FFFFFF)
        assertEquals(faint, CoverInk.of(faint, BackdropBand.uniform(.05f), CoverInk.Size.FAINT))
    }

    @Test
    fun `a layout with a ground of its own is left alone`() {
        for (face in listOf("chat", "frame", "vinyl", "halo", "aurora", "eclipse", "spectrum", "depth")) {
            assertTrue(face, face !in CoverInk.LAYOUTS)
        }
        assertTrue(SceneFaces.KEYS.none { it in CoverInk.LAYOUTS })
        assertTrue(CoverInk.LAYOUTS.containsAll(CoverInk.WITH_ROW))
    }

    @Test
    fun `Split is measured on its panel with the cover in it`() {
        val green = 0xFF2F7A62.toInt()
        assertEquals(green, CoverInk.splitWash(green, showsCover = false))
        fun title(cover: Int): Int = CoverInk.of(Legibility.WHITE, BackdropBand.uniform(
                Legibility.luminance(Legibility.composite(CoverInk.splitWash(green, true), cover)).toFloat()))
        assertEquals("a dark cover", Legibility.WHITE, title(0xFF101010.toInt()))
        assertEquals("a white one shines through", Legibility.BLACK, title(Legibility.WHITE))
    }

    @Test
    fun `a pale cover behind a scene is darkened as far as it takes and a dark one is not`() {
        fun plain(level: Int) = GroundPicture(8, 8, IntArray(64) { 0xFF000000.toInt() or level * 0x010101 })
        for (level in listOf(0, 20, 60, 88)) assertEquals("$level", 0, CoverInk.sceneVeil("swell", plain(level)))
        var last = 0
        for (level in listOf(120, 180, 255)) {
            val veil = CoverInk.sceneVeil("swell", plain(level))
            assertEquals("only black", 0, veil and 0x00FFFFFF)
            assertTrue("$level", veil ushr 24 > last)
            last = veil ushr 24
            val under = plain(level).under(veil).reading
            assertTrue("$level", Legibility.ratioToLuminance(Legibility.WHITE, under.typical.toDouble()) >= 6.5)
        }
        assertTrue("some of a white cover is left", last < 200)
        for (face in listOf("poster", "split", "eight_bit")) assertEquals(face, 0, CoverInk.sceneVeil(face, plain(255)))
    }

    @Test
    fun `Immersive is measured on the floor it lays under its text`() {
        val pale = GroundPicture(8, 8, IntArray(64) { Legibility.WHITE })
        val floor = CoverInk.groundOf("immersive", pale)
        val title = floor.band(TextAreas.row(.2f, .8f, .80f, .88f))
        assertEquals(Legibility.WHITE, CoverInk.of(Legibility.WHITE, title))
        assertEquals("the clock is above it", Legibility.BLACK,
                CoverInk.of(Legibility.WHITE, floor.band(TextAreas.CLOCK)))
        assertEquals(pale, CoverInk.groundOf("poster", pale))
    }
}
