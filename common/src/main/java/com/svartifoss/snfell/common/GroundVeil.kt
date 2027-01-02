package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.ColorMath
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.ceil

/**
 * The thinnest veil that lets one ink be read all over a ground.
 *
 * Black reads on a pale theme and white on a dark one, but a cover that runs from pale to dark has
 * no ink of its own: white is lost over its light half and black over the other. A window scrolls
 * its text through both, so picking an ink per line would not do. Such a ground is darkened, or
 * lightened if that takes less, and only as far as it has to be. A ground that can already be read
 * is left exactly as the theme painted it.
 */
object GroundVeil {

    /** What the ink of a window reaches end to end: enough for its softened second lines too. */
    const val INK_RATIO = 5.5

    /** The lightest a ground may be under white ink, and the darkest under black. */
    private const val LIGHTEST_UNDER_WHITE = 1.05 / INK_RATIO - .05
    private const val DARKEST_UNDER_BLACK = INK_RATIO * .05 - .05

    /** A dark veil is what the shadings of the app look like, so a light one has to be thinner by this. */
    private const val LIGHT_VEIL_HANDICAP = .08

    /** Whether one ink already reads all over [band]. */
    fun reads(band: BackdropBand): Boolean =
            band.lightest <= LIGHTEST_UNDER_WHITE || band.darkest >= DARKEST_UNDER_BLACK

    /** The translucent black or white [band] needs over it, or 0 where it needs none. */
    fun of(band: BackdropBand): Int {
        if (reads(band)) return 0
        val darker = blackTo(band, LIGHTEST_UNDER_WHITE)
        val lighter = whiteTo(band, DARKEST_UNDER_BLACK)
        return if (darker <= lighter + LIGHT_VEIL_HANDICAP) withAlpha(Legibility.BLACK, darker)
                else withAlpha(Legibility.WHITE, lighter)
    }

    /** The black under which nothing of [band] is lighter than [luminance], 0 where nothing is. */
    fun darken(band: BackdropBand, luminance: Double): Int =
            if (band.lightest <= luminance) 0 else withAlpha(Legibility.BLACK, blackTo(band, luminance))

    /** The white under which nothing of [band] is darker than [luminance], 0 where nothing is. */
    fun lighten(band: BackdropBand, luminance: Double): Int =
            if (band.darkest >= luminance) 0 else withAlpha(Legibility.WHITE, whiteTo(band, luminance))

    private fun blackTo(band: BackdropBand, luminance: Double): Double =
            1.0 - channel(luminance.toFloat()) / channel(band.lightest)

    private fun whiteTo(band: BackdropBand, luminance: Double): Double {
        val darkest = channel(band.darkest)
        return (channel(luminance.toFloat()) - darkest) / (1.0 - darkest)
    }

    /** [band] as it is under [veil]. */
    fun under(veil: Int, band: BackdropBand): BackdropBand {
        val alpha = (veil ushr 24) / 255.0
        if (alpha == 0.0) return band
        val tone = channel(Legibility.luminance(veil).toFloat())
        fun through(luminance: Float) =
                luminance(channel(luminance) * (1.0 - alpha) + tone * alpha)
        return BackdropBand(through(band.mean), through(band.darkest), through(band.lightest),
                through(band.typical), through(band.low), through(band.high),
                through(band.darkPart), through(band.lightPart))
    }

    /** The grey, from 0 to 1 as the canvas mixes it, of a relative luminance, and the way back. */
    private fun channel(luminance: Float): Double =
            ColorMath.delinearized(luminance.coerceIn(0f, 1f) * 100.0) / 255.0

    private fun luminance(channel: Double): Float =
            (ColorMath.linearized(Math.round(channel.coerceIn(0.0, 1.0) * 255.0).toInt()) / 100.0).toFloat()

    private fun withAlpha(color: Int, alpha: Double): Int =
            (color and 0x00FFFFFF) or (ceil(alpha.coerceIn(0.0, 1.0) * 255.0).toInt() shl 24)

    /** What [ink] reaches on [band]'s worst part. */
    fun worstRatio(ink: Int, band: BackdropBand): Double = minOf(
            Contrast.ratioOfYs(Legibility.luminance(ink) * 100.0, band.lightest * 100.0),
            Contrast.ratioOfYs(Legibility.luminance(ink) * 100.0, band.darkest * 100.0))
}
