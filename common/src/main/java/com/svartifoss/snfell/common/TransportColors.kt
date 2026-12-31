package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.AlbumColorScheme
import com.svartifoss.snfell.common.color.Hct
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.common.glass.GlassTone
import com.svartifoss.snfell.common.scene.SceneFaces
import kotlin.math.abs

/**
 * What previous, play and next are painted with, for the watch and the phone's picture of it. The
 * layouts with such buttons share the styles, and each has a look of its own that it was drawn with.
 * Buttons of glass are not painted, see [GlassLook], but those that lie on a sheet of it are.
 *
 * A colour of 0 paints nothing.
 */
data class TransportColors(
        val fill: Int, val ink: Int, val sideFill: Int, val sideInk: Int,
        /** A line around play, and one around previous and next. */
        val line: Int = 0, val sideLine: Int = 0,
        /** The part of the ring around play that is played, and the rest of it. 0 is the layout's own
         *  colour, which is made for the cover and not for glass. */
        val ring: Int = 0, val ringRest: Int = 0
) {
    companion object {
        /** The look of the layout itself. Any value that is not known counts as this one. */
        const val OWN = "filled"
        const val LIGHT = "light"
        const val DARK = "dark"
        const val DARK_SIDES = "dark_sides"
        const val DARK_CENTER = "dark_center"
        const val TWO_COLORS = "two_colors"
        const val FULL_COLOR = "full_color"
        const val WHITE = "white"
        const val TRANSLUCENT = "translucent"
        const val OUTLINE = "outline"
        const val ACCENT_OUTLINE = "accent_outline"
        const val ICONS_ONLY = "icons_only"

        /** Every style but the layout's own. */
        val styles = setOf(LIGHT, DARK, DARK_SIDES, DARK_CENTER, TWO_COLORS, FULL_COLOR, WHITE,
                TRANSLUCENT, OUTLINE, ACCENT_OUTLINE, ICONS_ONLY)

        /** Expressive is made of light buttons already, so another light style would be the same. The
         *  scenes have theirs on the bare cover, where an icon alone could not always be read. */
        fun offers(face: String, style: String): Boolean = when (style) {
            LIGHT -> face != TransportRow.EXPRESSIVE
            ICONS_ONLY -> face !in SceneFaces.WITH_BUTTONS
            else -> true
        }

        /** The width of a line, in dp. */
        const val LINE_DP = 1.5f

        private const val LIGHT_INK = 0xFFF0F0F0.toInt()
        private const val DARK_INK = 0xFF101012.toInt()
        private const val PURE_WHITE = 0xFFFFFFFF.toInt()
        private const val SMOKE = 0xA61E1E20.toInt()

        /** What is under a line on the bare cover, and how light it can be there: over white. */
        private const val SHADE = 0xB8101012.toInt()
        private const val SHADE_OVER_WHITE = .086

        /** How dark a light sheet of glass gets and how light a dark one, as a luminance. */
        private const val LIGHT_SHEET = .36
        private const val DARK_SHEET = .13

        /** How strong the part of the ring is that is not played yet. */
        private const val RING_REST = 0x38

        /** How much [FULL_COLOR] strengthens the colour of a dull cover, and how far it goes. */
        private const val STRONGER = 3.0
        private const val STRONG_CHROMA = 64.0

        /**
         * @param accent the main colour of the cover
         * @param others its other colours, the nearer one first
         * @param progress the colour of the progress
         */
        fun of(face: String, style: String?, accent: Int, others: List<Int>, progress: Int): TransportColors {
            // The hue of the accent is kept, also when the cover is almost black.
            fun tone(tone: Double, of: Int = accent) = Legibility.withTone(of, tone)
            return when (style) {
                LIGHT -> all(tone(80.0), DARK_INK)
                DARK -> all(tone(28.0), LIGHT_INK)
                DARK_SIDES -> TransportColors(tone(90.0), DARK_INK, tone(28.0), LIGHT_INK)
                DARK_CENTER -> TransportColors(tone(28.0), LIGHT_INK, tone(80.0), DARK_INK)
                TWO_COLORS -> TransportColors(tone(88.0), DARK_INK,
                        tone(72.0, companion(accent, others)), DARK_INK)
                FULL_COLOR -> strongest(accent).let { all(it, Legibility.ink(it)) }
                WHITE -> TransportColors(0xFFF6F6F8.toInt(), DARK_INK, 0xFFD6D6DB.toInt(), DARK_INK)
                TRANSLUCENT -> all(SMOKE, LIGHT_INK)
                OUTLINE -> lines(face, PURE_WHITE)
                ACCENT_OUTLINE -> lines(face, progress)
                ICONS_ONLY -> all(0, PURE_WHITE)
                else -> TransportRow.sheet(face, style)?.let { onSheet(it, accent, progress) }
                        ?: own(face, accent, others)
            }
        }

        /** Play in the colour of the cover, on glass that is lighter or darker than it. */
        private fun onSheet(look: GlassLook, accent: Int, progress: Int): TransportColors {
            val light = look.tone == GlassTone.LIGHT
            val ink = GlassTint.sheet(look.tone, accent).ink
            return TransportColors(
                    Legibility.withTone(accent, if (light) 58.0 else 80.0), Legibility.withTone(accent, 8.0),
                    0, ink,
                    ring = Legibility.onLuminance(progress,
                            if (light) LIGHT_SHEET else DARK_SHEET, Legibility.GLYPH),
                    ringRest = ink and 0xFFFFFF or (RING_REST shl 24))
        }

        private fun all(fill: Int, ink: Int) = TransportColors(fill, ink, fill, ink)

        private fun lines(face: String, color: Int): TransportColors = when (face) {
            in SceneFaces.WITH_BUTTONS -> {
                val seen = Legibility.onLuminance(color, SHADE_OVER_WHITE, Legibility.GLYPH)
                all(SHADE, seen).copy(line = seen, sideLine = seen)
            }
            // On Material the ring of the progress goes around play already.
            TransportRow.MATERIAL -> all(0, color).copy(sideLine = color)
            else -> all(0, color).copy(line = color, sideLine = if (face in TransportRow.faces) 0 else color)
        }

        private fun own(face: String, accent: Int, others: List<Int>): TransportColors = when (face) {
            TransportRow.EXPRESSIVE -> {
                fun tonal(lightness: Float, least: Float, most: Float) =
                        PaletteTransforms.tonalSurface(accent, lightness, least, most)
                val ink = tonal(.16f, .25f, .70f)
                TransportColors(tonal(.87f, .30f, .90f), ink, tonal(.74f, .40f, .92f), ink)
            }
            TransportRow.MATERIAL -> TransportColors(0x1AFFFFFF, PURE_WHITE, 0, PURE_WHITE)
            in SceneFaces.WITH_BUTTONS -> companion(accent, others).let { other ->
                TransportColors(Legibility.withTone(other, 70.0), Legibility.withTone(other, 20.0),
                        Legibility.withTone(accent, 70.0), Legibility.withTone(accent, 20.0))
            }
            else -> TransportColors(Legibility.withTone(accent, 80.0), DARK_INK, SMOKE, LIGHT_INK)
        }

        /** The one of [others] that looks least like [accent]. Without a second colour it is the
         *  nearest one, and the two still differ in how light they are painted. */
        private fun companion(accent: Int, others: List<Int>): Int {
            val main = Hct.fromInt(accent)
            fun away(color: Hct): Double {
                val turn = abs(color.hue - main.hue)
                return minOf(turn, 360.0 - turn)
            }
            return others.map(Hct::fromInt)
                    .filter { it.chroma >= AlbumColorScheme.NEUTRAL_CHROMA }
                    .maxByOrNull(::away)?.toInt() ?: others.firstOrNull() ?: accent
        }

        /** [color] where its hue is strongest: a yellow is a light one there, and a blue a dark one.
         *  A dull colour gets stronger but not loud, and gray stays gray. */
        private fun strongest(color: Int): Int {
            val seen = Hct.fromInt(color)
            if (seen.chroma < AlbumColorScheme.NEUTRAL_CHROMA) return Legibility.withTone(color, 70.0)
            val chroma = maxOf(seen.chroma, minOf(seen.chroma * STRONGER, STRONG_CHROMA))
            val tones = (50..85 step 5).map { Hct.from(seen.hue, chroma, it.toDouble()) }
            val most = tones.maxOf { it.chroma }
            return tones.filter { it.chroma > most - 2.0 }.minBy { abs(it.tone - 65.0) }.toInt()
        }
    }
}
