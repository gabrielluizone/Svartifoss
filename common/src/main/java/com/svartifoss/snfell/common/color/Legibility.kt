package com.svartifoss.snfell.common.color

import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max

/**
 * What is behind a line of text or an icon, measured: a band of the screen's mean luminance and
 * its darkest and lightest parts, all as WCAG relative luminance (0..1).
 *
 * A single average is the wrong question for text over artwork. A cover whose band is half white
 * sky and half black hill averages to a mid grey that both black and white ink "clear" - and each
 * of them then disappears over half the line. Light ink has to clear the *lightest* part of what is
 * behind it and dark ink the *darkest*, so the band carries both ends.
 *
 * The ends are trimmed percentiles rather than the extremes, so one highlight or one shadow - a
 * glint on a lens, a logo's dot - does not decide the ink for the whole line ([TRIM_FRACTION]).
 *
 * [typical] is the middle sample: half of the band is lighter and half darker. It answers which ink
 * most of a line can be read in, where a white door in a dark wall would pull the average. A quarter
 * of the band is darker than [low], and a quarter lighter than [high]. A line of text runs along the
 * band, so [darkPart] and [lightPart] tell of a seventh of its length, a letter or two: the darkest
 * and the lightest of them. They follow [low] and [high] where nobody read the band in parts.
 */
data class BackdropBand(
        val mean: Float, val darkest: Float, val lightest: Float, val typical: Float = mean,
        val low: Float = typical, val high: Float = typical,
        val darkPart: Float = low, val lightPart: Float = high
) {

    /** Whether the band is one flat colour, so its middle and its ends are the same answer. */
    val isUniform: Boolean get() = lightest - darkest < UNIFORM_SPREAD

    companion object {
        /** Sample grid over a band: [COLUMNS] across, [ROWS] down. */
        const val COLUMNS = 7
        const val ROWS = 4

        /** The share of samples ignored at each end when the band's ends are read. */
        const val TRIM_FRACTION = 0.1f

        // Below this spread the band counts as flat - the difference is invisible.
        private const val UNIFORM_SPREAD = 0.005f

        /** A flat ground of one [luminance] - a solid fill, or black where no artwork reaches. */
        fun uniform(luminance: Float): BackdropBand {
            val clamped = luminance.coerceIn(0f, 1f)
            return BackdropBand(clamped, clamped, clamped)
        }

        /**
         * The band described by luminance [samples] (any order), or null when there are none.
         * The samples are not modified. Where they come in columns of [perPart], as
         * [forEachSamplePoint] gives them, the darkest and the lightest column are read
         * as well.
         */
        fun of(samples: FloatArray, count: Int = samples.size, perPart: Int = 0): BackdropBand? {
            val n = count.coerceAtMost(samples.size)
            if (n <= 0) return null
            val sorted = samples.copyOf(n)
            for (i in 0 until n) sorted[i] = sorted[i].coerceIn(0f, 1f)
            sorted.sort()
            var sum = 0.0
            for (i in 0 until n) sum += sorted[i]
            val low = floor(TRIM_FRACTION * (n - 1)).toInt().coerceIn(0, n - 1)
            val high = ceil((1f - TRIM_FRACTION) * (n - 1)).toInt().coerceIn(low, n - 1)
            val band = BackdropBand((sum / n).toFloat(), sorted[low], sorted[high],
                    (sorted[(n - 1) / 2] + sorted[n / 2]) / 2f, sorted[(n - 1) / 4], sorted[(3 * n - 1) / 4])
            if (perPart <= 0 || n % perPart != 0) return band
            val parts = (0 until n step perPart).map { start ->
                (start until start + perPart).sumOf { samples[it].coerceIn(0f, 1f).toDouble() }.toFloat() / perPart
            }
            return band.copy(darkPart = parts.min(), lightPart = parts.max())
        }

        /**
         * Calls [action] with every sample point of the band spanning [left]..[right] and
         * [top]..[bottom] (fractions of the canvas), as fractions of the canvas, [rows] to a column.
         *
         * Shared so the watch and the phone's preview measure the same points of the same band:
         * two samplers that each chose their own grid would answer differently over a busy cover,
         * and the preview would promise a colour the wrist never shows.
         */
        inline fun forEachSamplePoint(
                left: Float,
                right: Float,
                top: Float,
                bottom: Float,
                rows: Int = ROWS,
                action: (x: Float, y: Float) -> Unit
        ) {
            for (column in 0 until COLUMNS) {
                val x = left + (right - left) * column / (COLUMNS - 1)
                for (row in 0 until rows) {
                    action(x, top + (bottom - top) * row / (rows - 1))
                }
            }
        }
    }
}

/**
 * The one answer to "will this read on that": text and icons against the ground they sit on.
 *
 * Before this the app answered the question in a dozen places with half a dozen thresholds - black
 * ink above a luminance of 0.35 here, 0.45 there, 0.5, 0.55, 0.6 - and one of them right. Every
 * threshold above the true crossover hands a light ground white ink: a pale cover's accent with
 * white text, a pastel Tile button with a white glyph. And the album-colour corrections moved HSL
 * lightness against a measured luminance, two different scales: an HSL lightness of 0.42 is a
 * luminance of 0.06 for a blue and 0.55 for a yellow, so the same rule left blues dark on dark
 * covers and yellows light on light ones.
 *
 * Everything here is WCAG 2 contrast on relative luminance, and every correction moves a colour's
 * *tone* (CIE L*) at its own hue and chroma ([Contrast], [Hct]), so a corrected colour is still the
 * album's colour, only lighter or darker. Pure and free of `android.*`, so the watch, the phone's
 * preview and the JVM tests make exactly the same call.
 */
object Legibility {

    /** The ratio body text needs (WCAG 2 SC 1.4.3). The artist line, the clock, list rows. */
    const val TEXT: Double = Contrast.RATIO_45

    /**
     * The ratio icons and large text need (WCAG 2 SC 1.4.11 and 1.4.3's large-text clause): a
     * glyph on a button, a title set large, a hairline drawn as a control's edge.
     */
    const val GLYPH: Double = Contrast.RATIO_30

    /**
     * The luminance at which black and white ink are exactly equally legible, solved rather than
     * estimated: contrast with white is `1.05 / (L + 0.05)` and with black `(L + 0.05) / 0.05`, and
     * the two are equal at `L = sqrt(0.0525) - 0.05`.
     */
    const val INK_PIVOT_LUMINANCE: Double = 0.17912878474779197

    const val BLACK: Int = 0xFF000000.toInt()
    const val WHITE: Int = 0xFFFFFFFF.toInt()

    private const val OPAQUE = 0xFF000000.toInt()

    // A solved colour is re-measured, because turning a tone into 8-bit sRGB rounds; it may land a
    // hair short of the ratio, and then it steps on by whole tones until it does not.
    private const val RATIO_SLACK = 0.005
    private const val MAX_SETTLE_STEPS = 4

    /** WCAG relative luminance of [color], 0..1. Alpha is ignored. */
    fun luminance(color: Int): Double = y(color) / 100.0

    /** The WCAG contrast ratio of [a] and [b], 1..21, in either order. Alpha is ignored. */
    fun ratio(a: Int, b: Int): Double = Contrast.ratioOfYs(y(a), y(b))

    /** The contrast ratio of [color] against a ground of [backgroundLuminance] (0..1). */
    fun ratioToLuminance(color: Int, backgroundLuminance: Double): Double =
            Contrast.ratioOfYs(y(color), backgroundLuminance.coerceIn(0.0, 1.0) * 100.0)

    /** Whether [foreground] already reaches [minRatio] against [background]. */
    fun meets(foreground: Int, background: Int, minRatio: Double): Boolean =
            ratio(foreground, background) >= minRatio - RATIO_SLACK

    /** Whether dark ink reads better than light ink on a ground of [backgroundLuminance]. */
    fun prefersDarkInk(backgroundLuminance: Double): Boolean =
            backgroundLuminance > INK_PIVOT_LUMINANCE

    /** Whether dark ink reads better than light ink on a solid [background]. */
    fun prefersDarkInk(background: Int): Boolean = prefersDarkInk(luminance(background))

    /** Black or white, whichever reads better on a solid [background]. */
    fun ink(background: Int): Int = if (prefersDarkInk(background)) BLACK else WHITE

    /** Black or white, whichever reads better on a ground of [backgroundLuminance]. */
    fun inkForLuminance(backgroundLuminance: Double): Int =
            if (prefersDarkInk(backgroundLuminance)) BLACK else WHITE

    /**
     * Black or white over a band that is not one colour: white has to clear the band's lightest
     * part and black its darkest, so the ink with the better worst case wins. On a flat band this
     * is [inkForLuminance].
     */
    fun inkOver(band: BackdropBand): Int {
        val white = Contrast.ratioOfYs(100.0, band.lightest.coerceIn(0f, 1f) * 100.0)
        val black = Contrast.ratioOfYs(0.0, band.darkest.coerceIn(0f, 1f) * 100.0)
        return if (black > white) BLACK else WHITE
    }

    /**
     * Of a style's own [light] and [dark] ink, the one with the higher contrast on [background] -
     * for surfaces whose inks are designed tones rather than pure black and white (a near-black
     * #111111 on light panels, say), which a black-or-white test would replace.
     */
    fun bestOf(background: Int, light: Int, dark: Int): Int =
            if (ratio(dark, background) >= ratio(light, background)) dark else light

    /**
     * [top] drawn over an opaque [bottom], as the canvas composites it (source-over, in sRGB):
     * the ground a translucent fill actually puts behind its text.
     */
    fun composite(top: Int, bottom: Int): Int {
        val alpha = (top ushr 24) / 255.0
        if (alpha >= 1.0) return top
        fun channel(shift: Int): Int {
            val over = (top shr shift) and 0xFF
            val under = (bottom shr shift) and 0xFF
            return (over * alpha + under * (1.0 - alpha) + 0.5).toInt().coerceIn(0, 255)
        }
        return OPAQUE or (channel(16) shl 16) or (channel(8) shl 8) or channel(0)
    }

    /**
     * [foreground] at the nearest tone that reaches [minRatio] against a solid [background],
     * keeping its hue, chroma and alpha; returned unchanged when it already does.
     */
    fun on(foreground: Int, background: Int, minRatio: Double = TEXT): Int =
            onLuminance(foreground, luminance(background), minRatio)

    /** [on] against a flat ground of [backgroundLuminance] (0..1). */
    fun onLuminance(foreground: Int, backgroundLuminance: Double, minRatio: Double = TEXT): Int =
            over(foreground, BackdropBand.uniform(backgroundLuminance.toFloat()), minRatio)

    /**
     * [on] against a gradient whose colour [stops] all sit behind the foreground (a row fill that
     * runs from one tone to another under its text): the ink has to clear the lightest stop if it
     * is light and the darkest if it is dark, like a band of artwork.
     */
    fun onGradient(foreground: Int, stops: List<Int>, minRatio: Double = TEXT): Int {
        if (stops.isEmpty()) return foreground
        val samples = FloatArray(stops.size) { luminance(stops[it]).toFloat() }
        val band = BackdropBand(
                samples.average().toFloat(),
                samples.minOrNull() ?: 0f,
                samples.maxOrNull() ?: 0f)
        return over(foreground, band, minRatio)
    }

    /**
     * [foreground] made legible over [band], keeping its hue, chroma and alpha; returned unchanged
     * when it already reads there.
     *
     * Light ink must reach [minRatio] against the band's lightest part and dark ink against its
     * darkest. When the colour reaches neither, it moves to whichever side is the smaller change -
     * a light accent stays light over a dark band and turns dark only when no light tone can do it.
     * A band too varied for any tone to clear end to end is answered for its mean instead; a flat
     * ground for which [minRatio] is out of reach gets the extreme that comes nearest.
     */
    fun over(foreground: Int, band: BackdropBand, minRatio: Double = TEXT): Int {
        val opaque = foreground or OPAQUE
        val darkY = band.darkest.coerceIn(0f, 1f) * 100.0
        val lightY = max(band.lightest.coerceIn(0f, 1f) * 100.0, darkY)
        val fgY = y(opaque)
        if (clears(fgY, darkY, lightY, minRatio)) return foreground

        val tone = ColorMath.lstarFromY(fgY)
        val lightTone = Contrast.lighter(ColorMath.lstarFromY(lightY), minRatio)
        val darkTone = Contrast.darker(ColorMath.lstarFromY(darkY), minRatio)
        val goLighter: Boolean
        val target: Double
        when {
            lightTone >= 0.0 && darkTone >= 0.0 -> {
                goLighter = abs(lightTone - tone) <= abs(tone - darkTone)
                target = if (goLighter) lightTone else darkTone
            }
            lightTone >= 0.0 -> {
                goLighter = true
                target = lightTone
            }
            darkTone >= 0.0 -> {
                goLighter = false
                target = darkTone
            }
            !band.isUniform -> return over(foreground, BackdropBand.uniform(band.mean), minRatio)
            else -> {
                val groundTone = ColorMath.lstarFromY(darkY)
                val lightest = Contrast.lighterUnsafe(groundTone, minRatio)
                val darkest = Contrast.darkerUnsafe(groundTone, minRatio)
                goLighter = Contrast.ratioOfTones(lightest, groundTone) >=
                        Contrast.ratioOfTones(darkest, groundTone)
                target = if (goLighter) lightest else darkest
            }
        }
        val settled = settle(opaque, target, goLighter, if (goLighter) lightY else darkY, minRatio)
        return (settled and 0x00FFFFFF) or (foreground and OPAQUE)
    }

    /**
     * [foreground] on the [light] or the dark side of a flat ground, whichever of the two is nearer:
     * at the nearest tone there that reaches [minRatio], or the extreme where none does. Returned
     * unchanged when it already reads on that side.
     */
    fun onSide(foreground: Int, backgroundLuminance: Float, light: Boolean, minRatio: Double = TEXT): Int {
        val opaque = foreground or OPAQUE
        val groundY = backgroundLuminance.coerceIn(0f, 1f) * 100.0
        val fgY = y(opaque)
        if ((if (light) fgY >= groundY else fgY <= groundY) &&
                Contrast.ratioOfYs(fgY, groundY) >= minRatio - RATIO_SLACK) return foreground
        val groundTone = ColorMath.lstarFromY(groundY)
        val target = if (light) Contrast.lighterUnsafe(groundTone, minRatio)
                else Contrast.darkerUnsafe(groundTone, minRatio)
        return (settle(opaque, target, light, groundY, minRatio) and 0x00FFFFFF) or (foreground and OPAQUE)
    }

    /**
     * [over], for ink on a translucent capsule of [fill] laid over [band]: each end of the band is
     * mixed with the fill by its alpha before the ink is judged - an opaque fill is a flat ground,
     * a clear one is the band itself. The mix is in luminance rather than in sRGB as the canvas
     * blends, which is close enough for a legibility decision and keeps this free of a colour.
     */
    fun overFill(foreground: Int, fill: Int, band: BackdropBand, minRatio: Double = TEXT): Int {
        val alpha = ((fill ushr 24) and 0xFF) / 255f
        val fillLuminance = luminance(fill).toFloat()
        fun mixed(underneath: Float) = fillLuminance * alpha + underneath * (1f - alpha)
        return over(
                foreground,
                BackdropBand(mixed(band.mean), mixed(band.darkest), mixed(band.lightest)),
                minRatio)
    }

    /** Whether [foreground] reads over [band] at [minRatio], by the rule [over] applies. */
    fun isLegibleOver(foreground: Int, band: BackdropBand, minRatio: Double = TEXT): Boolean {
        val darkY = band.darkest.coerceIn(0f, 1f) * 100.0
        val lightY = max(band.lightest.coerceIn(0f, 1f) * 100.0, darkY)
        return clears(y(foreground or OPAQUE), darkY, lightY, minRatio)
    }

    /**
     * [color] at [tone], keeping its hue and chroma - or, for a colour a Material scheme produced,
     * its own palette at that tone, so the provenance that lets later transforms recognise it is
     * kept ([SchemeProvenance]). Alpha is dropped.
     */
    fun withTone(color: Int, tone: Double): Int {
        val opaque = color or OPAQUE
        SchemeProvenance.sourceOf(opaque)?.let { return it.atTone(tone) }
        val hct = Hct.fromInt(opaque)
        return HctSolver.solveToInt(hct.hue, hct.chroma, tone.coerceIn(0.0, 100.0))
    }

    private fun clears(fgY: Double, darkY: Double, lightY: Double, ratio: Double): Boolean =
            (fgY >= lightY && Contrast.ratioOfYs(fgY, lightY) >= ratio - RATIO_SLACK) ||
                    (fgY <= darkY && Contrast.ratioOfYs(fgY, darkY) >= ratio - RATIO_SLACK)

    /** The colour at [target], stepped on by whole tones while rounding leaves it short. */
    private fun settle(
            color: Int,
            target: Double,
            lighter: Boolean,
            againstY: Double,
            ratio: Double
    ): Int {
        var tone = target
        var result = withTone(color, tone)
        repeat(MAX_SETTLE_STEPS) {
            val resultY = y(result)
            val onItsSide = if (lighter) resultY >= againstY else resultY <= againstY
            if (onItsSide && Contrast.ratioOfYs(resultY, againstY) >= ratio - RATIO_SLACK) {
                return result
            }
            val next = if (lighter) tone + 1.0 else tone - 1.0
            if (next < 0.0 || next > 100.0) return result
            tone = next
            result = withTone(color, tone)
        }
        return result
    }

    private fun y(color: Int): Double = ColorMath.xyzFromArgb(color or OPAQUE)[1]
}
