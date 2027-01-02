package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The colours a volume or progress meter keeps on the ground it is really drawn over.
 *
 * Every meter of the app was drawn for a dark ground: a clear white track, a fill in the album's
 * light tone, a white thumb. There are some fifty of them, counting the layouts' own, each with its
 * colours in the middle of its drawing, and over a pale cover all of them were pale on pale. So a
 * meter is not recoloured one by one. On a light ground its whole drawing is turned over, light for
 * dark at the same hue ([MIRROR]): the white track becomes a dark one and the pale fill a deep one,
 * and a meter added tomorrow follows without knowing about it.
 *
 * What says the level goes through [lit] first, which answers for the contrast with the ground and
 * with the track beside it, on a dark ground as well: a cover with a deep blue used to give a bar
 * nobody could see on black.
 *
 * Pure, so that the watch, the phone's miniature and the tests use the same one.
 */
class MeterInk private constructor(
        private val ground: BackdropBand,
        /** What to lay under the meter where no colour could be seen along all of it, else 0. */
        val bed: Int,
        /** Whether the meter's drawing has to be turned over with [MIRROR]. */
        val mirrored: Boolean
) {

    /**
     * [color] for the part of a meter that carries its value, to be drawn as if on a dark ground:
     * where the drawing is [mirrored], it comes out legible after that. [track] is what the meter
     * draws beside it, where that is more than the usual hint of white.
     */
    fun lit(color: Int, track: Int = TRACK): Int {
        val opaque = color or OPAQUE
        val shown = if (mirrored) dark(opaque, track) else light(opaque, track)
        return (shown and 0x00FFFFFF) or (color and OPAQUE)
    }

    /** [color] as it is seen in the end, for whatever is not part of the turned drawing. */
    fun shown(color: Int): Int = if (mirrored) mirror(lit(color)) else lit(color)

    private fun light(color: Int, track: Int): Int {
        val beside = GroundVeil.under(track, BackdropBand.uniform(ground.lightest)).mean
        // Three to one on the ground, and two to one beside its own track.
        val needed = max((ground.lightest + .05) * ON_DARK, (beside + .05) * BESIDE_TRACK) / ON_DARK - .05
        return Legibility.over(
                color, BackdropBand(needed.toFloat(), 0f, needed.toFloat()), ON_DARK)
    }

    private fun dark(color: Int, track: Int): Int {
        val beside = GroundVeil.under(mirror(track), BackdropBand.uniform(ground.darkest)).mean
        val allowed = (min((ground.darkest + .05) / ON_LIGHT, (beside + .05) / BESIDE_TRACK) * ON_LIGHT - .05)
                .coerceAtLeast(0.0)
        var target = Legibility.over(
                color, BackdropBand(allowed.toFloat(), allowed.toFloat(), 1f), ON_LIGHT)
        // A strong colour can leave the range of the screen while it is turned, and come back a
        // little lighter than it went.
        repeat(MAX_STEPS) {
            val turned = mirror(target)
            if (Contrast.ratioOfYs(Legibility.luminance(mirror(turned)) * 100.0, allowed * 100.0) >=
                    ON_LIGHT - SLACK) return turned
            target = Legibility.withTone(target, tone(target) - 2.0)
        }
        return mirror(target)
    }

    private fun tone(color: Int): Double =
            com.svartifoss.snfell.common.color.ColorMath.lstarFromArgb(color)

    companion object {
        /** WCAG's ratio for a control's parts, which the meters were drawn to on black. */
        const val ON_DARK = 3.0

        /** On a light ground a thin line needs more: at three to one it was still easy to miss. */
        const val ON_LIGHT = 4.5

        const val BESIDE_TRACK = 2.0

        private const val OPAQUE = 0xFF000000.toInt()

        /** The clearest track most meters have. */
        private const val TRACK = 0x35FFFFFF

        /** How dark, or turned over how light, the ground of a meter with colours of its own is. */
        private const val DARK_ENOUGH = .035
        private const val LIGHT_ENOUGH = .8

        /** And the strip it gets on any other, black or white but for a little of the ground. */
        private const val STRIP_DARK = .01
        private const val STRIP_LIGHT = .9

        /** How much more black than white goes under it, of 255, to keep it in the colours it has. */
        private const val TRUER_ON_DARK = 50

        /** Enough to take the white out of a track of [TRACK] or clearer. */
        private const val REST = 1.27f

        private const val MAX_STEPS = 12
        private const val SLACK = .05

        /**
         * Light for dark and dark for light, with every colour keeping its hue: each channel moves
         * by the same amount, as much as turns the brightness over. As a `ColorMatrix` of Android's.
         */
        val MIRROR: FloatArray = floatArrayOf(
                1f - 2f * .299f, -2f * .587f, -2f * .114f, 0f, 255f,
                -2f * .299f, 1f - 2f * .587f, -2f * .114f, 0f, 255f,
                -2f * .299f, -2f * .587f, 1f - 2f * .114f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f)

        /**
         * [MIRROR] for a meter in a colour that the user picked: what is solid keeps its colour, and
         * the clear white of the track, the clearer the more, turns as dark as it was light. Taken
         * by how much of it is let through, so a picked white is not mistaken for the track.
         */
        val MIRROR_REST: FloatArray = floatArrayOf(
                1f, 0f, 0f, REST, -255f * REST,
                0f, 1f, 0f, REST, -255f * REST,
                0f, 0f, 1f, REST, -255f * REST,
                0f, 0f, 0f, 1f, 0f)

        /** One colour through [MIRROR], as the screen would. */
        fun mirror(color: Int): Int {
            val red = (color shr 16) and 0xFF
            val green = (color shr 8) and 0xFF
            val blue = color and 0xFF
            val shift = 255f - 2f * (.299f * red + .587f * green + .114f * blue)
            fun channel(value: Int) = (value + shift).roundToInt().coerceIn(0, 255)
            return (color and OPAQUE) or
                    (channel(red) shl 16) or (channel(green) shl 8) or channel(blue)
        }

        /**
         * The inks for a meter lying on [ground], the part of the screen under it.
         *
         * One with [ownColours] is a layout's own drawing: brass, neon or parchment, which [lit]
         * has no say in. It was made for black, so on a ground in between it is given one close to
         * black, or to white where it is turned over.
         */
        fun on(ground: BackdropBand, ownColours: Boolean = false): MeterInk {
            val bed = when {
                ownColours -> plain(ground)
                canBeSeen(ground) -> 0
                else -> GroundVeil.of(ground)
            }
            val seen = GroundVeil.under(bed, ground)
            return MeterInk(seen, bed, Legibility.inkOver(seen) == Legibility.BLACK)
        }

        private fun plain(ground: BackdropBand): Int {
            if (ground.lightest <= DARK_ENOUGH || ground.darkest >= LIGHT_ENOUGH) return 0
            val darker = GroundVeil.darken(ground, STRIP_DARK)
            val lighter = GroundVeil.lighten(ground, STRIP_LIGHT)
            return if (darker ushr 24 <= (lighter ushr 24) + TRUER_ON_DARK) darker else lighter
        }

        /** Whether some colour stands out along all of a meter on [ground]. */
        private fun canBeSeen(ground: BackdropBand): Boolean =
                1.05 / (ground.lightest + .05) >= ON_LIGHT ||
                        (ground.darkest + .05) / .05 >= ON_LIGHT
    }
}
