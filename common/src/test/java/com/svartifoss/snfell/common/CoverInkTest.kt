package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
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
                CoverInk.Size.entries.forEach {
                    assertEquals(ink, CoverInk.of(ink, band, it))
                    assertEquals(CoverInk.Letters(ink), CoverInk.letters(ink, band, it))
                }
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
                for (size in listOf(CoverInk.Size.LARGE, small)) for (designed in artists + Legibility.WHITE) {
                    val drawn = CoverInk.letters(withAlpha(designed, alpha), band, size)
                    // The soft shadow is what the letters lie on where they have one.
                    val under = if (drawn.shadowed) minOf(ground, .10f) else ground
                    assertTrue("$designed at $alpha on $ground", seen(drawn.ink, under) >= Legibility.GLYPH - .15)
                }
            }
        }
    }

    @Test
    fun `the artist is light or dark with the title beside it`() {
        for (ground in grounds) {
            val band = BackdropBand.uniform(ground)
            val title = CoverInk.letters(Legibility.WHITE, band)
            for (artist in artists) {
                val name = CoverInk.letters(artist, band, small)
                assertEquals("$artist on $ground", title.shadowed, name.shadowed)
                assertEquals("$artist on $ground", title.ink == Legibility.WHITE,
                        Legibility.luminance(name.ink) > if (name.shadowed) .10f else ground)
            }
        }
    }

    @Test
    fun `letters keep their light ink and get a shadow where a cover is pale and dark at once`() {
        // A sun over dark hills, black dots on yellow, and a tone in the middle.
        for (band in listOf(BackdropBand(.35f, .05f, .9f, .3f, .06f, .8f), BackdropBand(.6f, .01f, .8f, .75f, .2f, .8f),
                BackdropBand.uniform(.35f))) {
            assertEquals(CoverInk.Letters(Legibility.WHITE, shadowed = true), CoverInk.letters(Legibility.WHITE, band))
            for (artist in artists) {
                val name = CoverInk.letters(artist, band, small)
                assertTrue("$artist", name.shadowed && Legibility.luminance(name.ink) >= .3)
            }
        }
        // A bright corner over a night sky, and a few dark letters on a pale cover, ask for none.
        assertEquals(CoverInk.Letters(Legibility.WHITE),
                CoverInk.letters(Legibility.WHITE, BackdropBand(.1f, .01f, .9f, .03f, .01f, .08f)))
        assertEquals(CoverInk.Letters(Legibility.BLACK),
                CoverInk.letters(Legibility.WHITE, BackdropBand(.7f, .1f, .9f, .8f, .6f, .85f)))
        // Letters that are dark by design read there as they are.
        val dark = withAlpha(Legibility.BLACK, .87f)
        assertEquals(CoverInk.Letters(dark), CoverInk.letters(dark, BackdropBand.uniform(.35f)))
        // On a dark one they are turned over, though black would still pass there as a large shape.
        assertEquals(Legibility.WHITE, CoverInk.letters(Legibility.BLACK, BackdropBand.uniform(.12f)).ink)
    }

    @Test
    fun `one end of a line on another ground is enough for the shadow`() {
        // Three quarters of both are alike, and a letter or two lie on a hill or on the sun.
        val hill = BackdropBand(.5f, .05f, .6f, .6f, .5f, .6f, darkPart = .06f, lightPart = .6f)
        assertEquals(CoverInk.Letters(Legibility.WHITE, shadowed = true), CoverInk.letters(Legibility.WHITE, hill, small))
        val arch = BackdropBand(.2f, .06f, .9f, .08f, .07f, .1f, darkPart = .07f, lightPart = .9f)
        assertTrue(CoverInk.letters(artists[3], arch, small).shadowed)
        // Read off a picture, the parts are the columns of the line.
        val cover = GroundPicture(7, 1, IntArray(7) { if (it == 3) Legibility.WHITE else Legibility.BLACK })
        val line = cover.band(0f, 1f, 0f, 1f)
        assertEquals(0f, line.high, .01f)
        assertEquals(1f, line.lightPart, .01f)
        assertEquals(0f, line.darkPart, .01f)
    }

    @Test
    fun `a line that gets the shadow is nearly solid, but for one that is meant to be faint`() {
        val middle = BackdropBand.uniform(.35f)
        val quiet = withAlpha(Legibility.WHITE, .6f)
        assertTrue(CoverInk.letters(quiet, middle, small).ink ushr 24 >= 0xE0)
        assertEquals(quiet ushr 24, CoverInk.letters(quiet, middle, CoverInk.Size.FAINT).ink ushr 24)
        // The clock's opacity is the user's, so a faint one stays faint.
        val clock = CoverInk.letters(Legibility.WHITE, middle, small)
        assertEquals(.6f, (clock.at(.6f) ushr 24) / 255f, .01f)
        assertEquals(.2f, (clock.at(.2f) ushr 24) / 255f, .01f)
        // Small letters are drawn three times over their shadow, and large ones stand on the first.
        assertEquals(3, CoverInk.shadowPasses(15f))
        assertEquals(1, CoverInk.shadowPasses(39f))
        assertEquals(.6f, (CoverInk.Letters(Legibility.WHITE).at(.6f) ushr 24) / 255f, .01f)
    }

    @Test
    fun `two colours in one sentence go the same way`() {
        val pink = BackdropBand.uniform(.38f)
        assertTrue(CoverInk.letters(artists[0], pink).shadowed)
        val beside = CoverInk.letters(artists[0], pink, lead = Legibility.BLACK)
        assertTrue(!beside.shadowed && Legibility.luminance(beside.ink) < .1)
    }

    @Test
    fun `the name in a bubble reads on the bubble and not on the cover`() {
        for (bubble in listOf(0xFF356E5E, 0xFF55346B, 0xFF7B7030, 0xFF2F3A78, 0xFF6B3530).map { it.toInt() }) {
            val ground = Legibility.luminance(bubble).toFloat()
            for (artist in artists + 0xFF2F7A62.toInt() + 0xFF101418.toInt()) {
                val name = CoverInk.onPanel(withAlpha(artist, .7f), bubble, small)
                assertTrue("$artist on $bubble", seen(name, ground) >= Legibility.GLYPH)
            }
        }
    }

    @Test
    fun `a title of two lines stays black down into the shade of a pale cover`() {
        // White from the top, and the floor a theme lays over the lower half.
        val shaded = BackdropBand(.63f, .27f, 1f, .65f, .27f, .8f, .62f, .64f)
        assertEquals(CoverInk.Letters(Legibility.BLACK), CoverInk.letters(Legibility.WHITE, shaded))
        // A small line has too little of itself on the paler part.
        assertTrue(CoverInk.letters(Legibility.WHITE, shaded, small).shadowed)
        // And where black is gone at the foot of it, white keeps its shadow.
        val night = shaded.copy(low = .12f)
        assertEquals(CoverInk.Letters(Legibility.WHITE, shadowed = true), CoverInk.letters(Legibility.WHITE, night))
    }

    @Test
    fun `a colour starts from the tone that read before, and from a darker one only on a pale cover`() {
        val blue = 0xFF4A5BD0.toInt()
        assertTrue(Legibility.luminance(CoverInk.startOf(blue, BackdropBand.uniform(.05f), small)) >
                Legibility.luminance(blue))
        assertEquals(blue, CoverInk.startOf(blue, null, small))
        val pale = BackdropBand(.6f, .38f, .9f, .6f, .45f, .8f)
        for (artist in artists) {
            val start = CoverInk.startOf(artist, pale, small)
            assertEquals("$artist", Legibility.over(artist, pale, small.ratio), start)
            // And it stays as it is where the line lies on the paler part of that.
            assertEquals("$artist", CoverInk.Letters(start), CoverInk.letters(start, BackdropBand.uniform(.9f), small))
        }
        // Hills under a sun ask for black, which is nothing for the sky above them.
        assertEquals(artists[1], CoverInk.startOf(artists[1], BackdropBand(.4f, .05f, .8f, .5f, .2f, .7f, .06f, .8f), small))
    }

    @Test
    fun `an icon goes by most of what is behind it`() {
        assertEquals(Legibility.BLACK, CoverInk.of(Legibility.WHITE, BackdropBand(.6f, .01f, .8f, .75f)))
        assertEquals(Legibility.WHITE, CoverInk.of(Legibility.WHITE, BackdropBand(.3f, .01f, .9f, .06f)))
        // White holds out on a middle tone, where a large shape in it reads better than in black.
        assertEquals(Legibility.WHITE, CoverInk.of(Legibility.WHITE, BackdropBand.uniform(.38f)))
        assertEquals(Legibility.BLACK, CoverInk.of(Legibility.WHITE, BackdropBand.uniform(.42f)))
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
        for (face in listOf("chat", "frame")) {
            assertTrue(face, face !in CoverInk.LAYOUTS)
        }
        assertTrue(SceneFaces.KEYS.none { it in CoverInk.LAYOUTS })
        assertTrue(CoverInk.LAYOUTS.containsAll(CoverInk.WITH_ROW))
    }

    @Test
    fun `Split is measured on its panel with the cover in it`() {
        val green = 0xFF2F7A62.toInt()
        assertEquals(green, CoverInk.splitWash(green, showsCover = false))
        fun title(cover: Int) = CoverInk.letters(Legibility.WHITE, BackdropBand.uniform(
                Legibility.luminance(Legibility.composite(CoverInk.splitWash(green, true), cover)).toFloat()))
        assertEquals("a dark cover", CoverInk.Letters(Legibility.WHITE), title(0xFF101010.toInt()))
        assertTrue("a white one shines through", title(Legibility.WHITE).shadowed)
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
    fun `a colour the user picked stays, and a shadow holds it where it is lost`() {
        val yellow = 0xFFFFE14D.toInt()
        listOf(yellow, Legibility.WHITE, 0xCC9EF0CC.toInt(), 0xFF202050.toInt()).forEach { picked ->
            for (ground in listOf(.0f, .2f, .5f, 1f)) {
                assertEquals(picked, CoverInk.picked(picked, BackdropBand.uniform(ground)).ink)
            }
        }
        assertTrue("yellow on white", CoverInk.picked(yellow, BackdropBand.uniform(1f)).shadowed)
        assertFalse("yellow on black", CoverInk.picked(yellow, BackdropBand.uniform(0f)).shadowed)
        assertFalse("nothing measured", CoverInk.picked(yellow, null).shadowed)
        // Every other way to colour something starts from the cover, and is held over it.
        assertEquals(listOf(SurfaceColorTreatment.NORMAL), SurfaceColorTreatment.entries.filter { it.isPicked })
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
