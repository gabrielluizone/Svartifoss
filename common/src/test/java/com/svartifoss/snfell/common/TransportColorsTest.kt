package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.common.scene.SceneFaces
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class TransportColorsTest {
    private val progress = 0xFF33B5E5.toInt()
    private val red = 0xFFB3261E.toInt()
    private val blue = 0xFF1000C4.toInt()
    private val gray = 0xFF7F7F7F.toInt()
    private val covers = listOf(-1, 0xFF000000.toInt(), 0xFFFF44FF.toInt(), 0xFFFFEE58.toInt(),
            0xFF6B705C.toInt(), red, blue, gray)

    /** The look of Expressive needs Android to be worked out, so it is not asked for here. */
    private val faces = TransportRow.allFaces - TransportRow.EXPRESSIVE

    private fun of(style: String, accent: Int = red, others: List<Int> = listOf(blue), face: String = "kitkat") =
            TransportColors.of(face, style, accent, others, progress)

    private fun opaque(color: Int) = color ushr 24 == 0xFF

    @Test
    fun everyIconReadsOnItsButtonWhateverTheCover() {
        for (cover in covers) for (style in TransportColors.styles) for (face in TransportRow.allFaces) {
            val colors = of(style, cover, listOf(blue, gray), face)
            for ((fill, ink) in listOf(colors.fill to colors.ink, colors.sideFill to colors.sideInk)) {
                if (opaque(fill)) assertTrue("$style on ${cover.toUInt().toString(16)}",
                        Legibility.ratio(fill, ink) >= Legibility.TEXT - .01)
                assertTrue(style, opaque(ink))
            }
        }
        for (cover in covers) for (face in faces - TransportRow.MATERIAL) {
            val own = of(TransportColors.OWN, cover, listOf(blue, gray), face)
            assertTrue("$face ${cover.toUInt().toString(16)}",
                    Legibility.ratio(own.fill, own.ink) >= Legibility.TEXT - .01)
        }
    }

    @Test
    fun lightAndDarkKeepTheirInkWhateverTheCover() {
        for (cover in covers) {
            assertTrue(Legibility.prefersDarkInk(of(TransportColors.LIGHT, cover).fill))
            assertTrue(!Legibility.prefersDarkInk(of(TransportColors.DARK, cover).fill))
            of(TransportColors.DARK_SIDES, cover).run {
                assertTrue(Legibility.prefersDarkInk(fill) && !Legibility.prefersDarkInk(sideFill))
            }
            of(TransportColors.DARK_CENTER, cover).run {
                assertTrue(!Legibility.prefersDarkInk(fill) && Legibility.prefersDarkInk(sideFill))
            }
        }
    }

    /** Eleven names for fewer looks would be worse than a short list. */
    @Test
    fun noTwoStylesOfALayoutLookTheSame() {
        for (cover in covers) for (face in faces) {
            val styles = (TransportColors.styles + TransportColors.OWN).filter { TransportColors.offers(face, it) }
            val looks = styles.map { of(it, cover, listOf(blue, gray), face) }
            assertEquals("$face ${cover.toUInt().toString(16)}", styles.size, looks.distinct().size)
        }
        assertTrue(!TransportColors.offers(TransportRow.EXPRESSIVE, TransportColors.LIGHT))
        for (face in SceneFaces.WITH_BUTTONS) {
            assertTrue(!TransportColors.offers(face, TransportColors.ICONS_ONLY))
        }
    }

    /** Its buttons lie on the bare cover, so whatever does not cover it has to be read on white. */
    @Test
    fun aSceneNeverLeavesAnIconOnTheBareCover() {
        for (face in SceneFaces.WITH_BUTTONS) for (cover in covers) {
            for (style in TransportColors.styles.filter { TransportColors.offers(face, it) }) {
                for (color in listOf(progress, blue, 0xFF101010.toInt())) {
                    val colors = TransportColors.of(face, style, cover, listOf(blue), color)
                    for ((fill, ink) in listOf(colors.fill to colors.ink, colors.sideFill to colors.sideInk)) {
                        assertTrue("$face $style", fill != 0)
                        assertTrue("$face $style on ${cover.toUInt().toString(16)}",
                                Legibility.ratio(overWhite(fill), ink) >= Legibility.GLYPH - .01)
                    }
                }
            }
        }
    }

    /** On a sheet of glass play is the one button that is solid, and the ring has to be seen too. */
    @Test
    fun aSheetOfGlassCarriesASolidPlayAndTwoIcons() {
        val sheets = GlassLook.entries.filter { it.sheet }
        for (cover in covers) for (face in TransportRow.allFaces) for (look in sheets) {
            val colors = of(look.value, cover, listOf(blue, gray), face)
            val glass = GlassTint.sheet(look.tone, cover)
            val said = "$face ${look.value} on ${cover.toUInt().toString(16)}"
            assertEquals(said, 0, colors.sideFill)
            assertEquals(said, glass.ink, colors.sideInk)
            assertTrue(said, Legibility.ratio(colors.fill, colors.ink) >= Legibility.TEXT)
            assertTrue(said, Legibility.ratio(glass.color, colors.fill) >= 2.0)
            assertTrue(said, Legibility.ratio(glass.color, colors.ring) >= Legibility.GLYPH - .01)
            assertTrue(said, colors.ringRest ushr 24 in 1..0x60)
        }
        for (style in TransportColors.styles + TransportColors.OWN) for (face in faces) {
            assertEquals(0, of(style, face = face).ring)
        }
    }

    private fun overWhite(color: Int): Int {
        val alpha = (color ushr 24) / 255f
        fun part(shift: Int) = (255 + ((color ushr shift and 0xFF) - 255) * alpha).toInt() shl shift
        return 0xFF shl 24 or part(16) or part(8) or part(0)
    }

    /** The two buttons of the widget that Cookie is made after have a colour each. */
    @Test
    fun cookieHasPlayInAnotherColorThanTheOtherTwo() {
        val colors = of(TransportColors.OWN, red, listOf(gray, blue), "cookie")
        assertEquals(Hct.fromInt(blue).hue, Hct.fromInt(colors.fill).hue, 8.0)
        assertEquals(Hct.fromInt(red).hue, Hct.fromInt(colors.sideFill).hue, 8.0)
        val without = of(TransportColors.OWN, gray, listOf(gray), "cookie")
        assertTrue(Hct.fromInt(without.fill).chroma < 5.0 && Hct.fromInt(without.sideFill).chroma < 5.0)
    }

    @Test
    fun twoColorsTakesTheOneThatLooksLeastLikeTheFirst() {
        fun hue(color: Int) = Hct.fromInt(color).hue
        val pink = 0xFFC2185B.toInt()
        for (others in listOf(listOf(pink, blue), listOf(blue, pink), listOf(gray, blue))) {
            val colors = of(TransportColors.TWO_COLORS, red, others)
            assertEquals(hue(red), hue(colors.fill), 6.0)
            assertEquals(hue(blue), hue(colors.sideFill), 6.0)
        }
        // A cover of one colour, or of none, still has two tones to show.
        for ((accent, others) in listOf(red to listOf(red), gray to listOf(gray), red to emptyList())) {
            val colors = of(TransportColors.TWO_COLORS, accent, others)
            assertTrue(abs(Hct.fromInt(colors.fill).tone - Hct.fromInt(colors.sideFill).tone) > 12.0)
        }
    }

    @Test
    fun fullColorIsStrongerThanTheCoverButNeverGivesAGrayOneAColor() {
        for (cover in listOf(red, blue, 0xFFFFEE58.toInt(), 0xFF6B705C.toInt(), 0xFF8D6E63.toInt())) {
            val seen = Hct.fromInt(cover)
            val shown = Hct.fromInt(of(TransportColors.FULL_COLOR, cover).fill)
            // A dull olive gets clearer, and does not turn into a loud lime.
            assertTrue("${cover.toUInt().toString(16)} ${shown.chroma}",
                    shown.chroma in seen.chroma - 2..maxOf(seen.chroma, seen.chroma * 3) + 2)
            val turn = abs(seen.hue - shown.hue)
            assertTrue(minOf(turn, 360.0 - turn) < 8.0)
        }
        for (cover in listOf(-1, gray, 0xFFD7CCC8.toInt(), 0xFF000000.toInt())) {
            assertTrue(Hct.fromInt(of(TransportColors.FULL_COLOR, cover).fill).chroma < 5.0)
        }
    }

    /** Glance and KitKat have a line around play alone, and the ring of Material is one already. */
    @Test
    fun anOutlineGoesWhereTheLayoutHasNoneYet() {
        for (style in listOf(TransportColors.OUTLINE, TransportColors.ACCENT_OUTLINE)) {
            for (face in TransportRow.allFaces - SceneFaces.WITH_BUTTONS) {
                val colors = of(style, face = face)
                assertEquals(0, colors.fill or colors.sideFill)
                assertEquals(face, if (face == TransportRow.MATERIAL) 0 else colors.ink, colors.line)
                assertEquals(face, if (face in TransportRow.faces) 0 else colors.ink, colors.sideLine)
            }
        }
        assertEquals(progress, of(TransportColors.ACCENT_OUTLINE).ink)
        assertNotEquals(progress, of(TransportColors.OUTLINE).ink)
    }

    @Test
    fun aValueThatIsNotKnownIsTheLookOfTheLayout() {
        for (face in faces) for (style in listOf("", "later", GlassLook.CLEAR.value)) {
            assertEquals(of(TransportColors.OWN, face = face), of(style, face = face))
            assertTrue(style !in TransportColors.styles)
        }
    }
}
