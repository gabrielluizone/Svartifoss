package com.svartifoss.snfell.quickstart

import kotlin.math.abs

/**
 * How far along each part of the welcome screen's introduction is, from 0 to 1 unless said otherwise.
 * [WelcomeIntroMotion.at] gives one for every moment, and the last one is the screen at rest.
 */
internal data class WelcomeIntroFrame(
        /** The moving strokes of the opening, which the closed outline takes over from. */
        val loop: Float,
        /** The outline of the logo, closed. */
        val outline: Float,
        /** The inside of the logo. */
        val fill: Float,
        /** The logo's way to its place and down to its size there. */
        val rise: Float,
        /** What is left of the opening's background over the photo. */
        val curtain: Float,
        /** The photo settling down to its size. */
        val settle: Float,
        /** The name beside the logo. */
        val name: Float,
        val headline: Float,
        val lede: Float,
        val actions: Float
)

/**
 * The timing of the first open: the opening's logo closes and fills in the middle of the screen and
 * goes up to its place at the top of the welcome screen while the photo appears behind it, and the
 * name, the words and the buttons follow. One clock for all of it, so nothing can drift apart.
 *
 * The way up is one gesture, and that is what keeps it from looking like a machine's: the logo is
 * already leaving when the last of it fills, its place, its size and its way aside all follow one
 * [glide], and what comes after it starts while it is still landing.
 *
 * The strokes that move before this, while the app loads, are the opening's own (`traco.xml`, or the
 * system's splash). No Android here, so a JVM test pins it.
 */
internal object WelcomeIntroMotion {

    /** How long the strokes move at least: they need 720 ms to be drawn once. */
    const val TRACE_MS = 860L

    /** How long the strokes move at most when the first photo is slow to decode. */
    const val LONGEST_TRACE_MS = 2_600L

    /** The outline closes over the moving strokes and then the logo fills, as
     *  `animator/traco_fill.xml` does on every other open. */
    const val CLOSE_MS = 100L
    const val FILL_MS = 300L

    /** The logo starts to leave while the last of it fills, too slowly at first to be seen leaving. */
    const val LEAVE_MS = 200L

    /** The way to the top. The eye sees about two thirds of it: the rest is leaving and landing. */
    private const val RISE_MS = 1_240L

    /** All of it, from the first moment of the outline. */
    const val TOTAL_MS = 1_640L

    /** How long what is left takes once the user touches the screen. */
    const val SKIP_MS = 220L

    /** How much larger the photo is when the background starts to clear. */
    const val PHOTO_SCALE = 1.08f

    fun at(ms: Float): WelcomeIntroFrame = WelcomeIntroFrame(
            // Under the outline until that is whole: both halfway would be a flicker.
            loop = 1f - part(ms, CLOSE_MS, 80),
            outline = part(ms, 0, CLOSE_MS),
            fill = ease(part(ms, CLOSE_MS, FILL_MS - CLOSE_MS), 0.4f, 0f, 0.2f, 1f),
            rise = glide(part(ms, LEAVE_MS, RISE_MS), 2, 4),
            curtain = 1f - glide(part(ms, LEAVE_MS + 60, 660), 1, 1),
            settle = glide(part(ms, LEAVE_MS, TOTAL_MS - LEAVE_MS), 1, 3),
            // Once the logo is past the place of the name, or the two would cross.
            name = glide(part(ms, LEAVE_MS + 640, 460), 1, 1),
            headline = arrive(ms, 0),
            lede = arrive(ms, 1),
            actions = arrive(ms, 2))

    /**
     * How white the logo is, from the accent (0) to the white it has on the photo (1), for what is
     * left of the background and at a height in the logo, from its top (0) [down] to its foot (1).
     *
     * Over a dark background it turns as the photo appears. Over a [light] one it has to go from
     * darker than what is behind it to lighter, and all at once it would be lost halfway. So there
     * the white comes down the logo, like light falling on it, and some of it always stands out.
     */
    fun white(curtain: Float, light: Boolean, down: Float): Float {
        if (!light) return 1f - curtain
        val come = ((0.68f - curtain) / 0.36f).coerceIn(0f, 1f)
        return ((come * (1f + WHITE_EDGE) - down) / WHITE_EDGE).coerceIn(0f, 1f)
    }

    /** From where the logo is white to where it still has the accent, in heights of the logo. */
    private const val WHITE_EDGE = 0.9f

    /** The words and the buttons, one after the other, while the logo is landing. */
    private fun arrive(ms: Float, at: Int): Float = glide(part(ms, LEAVE_MS + 560 + 90L * at, 700), 1, 4)

    private fun part(ms: Float, from: Long, length: Long): Float =
            ((ms - from) / length).coerceIn(0f, 1f)

    /**
     * The way something goes that is moved by hand: its speed is t^[leave] × (1 - t)^[land], so it
     * grows from nothing and is spent little by little, without a corner anywhere. The larger number
     * of the two is the longer, softer end.
     */
    fun glide(at: Float, leave: Int, land: Int): Float {
        if (at <= 0f) return 0f
        if (at >= 1f) return 1f
        // The area under that speed, as the terms of (t + (1 - t))^n that lie past the first ones.
        val n = leave + land + 1
        var term = 1f
        repeat(n) { term *= 1f - at }
        var left = term
        for (k in 1..leave) {
            term *= (n - k + 1f) / k * at / (1f - at)
            left += term
        }
        return (1f - left).coerceIn(0f, 1f)
    }

    /** CSS's cubic-bezier, which is what Android's path interpolators draw too. */
    fun ease(at: Float, x1: Float, y1: Float, x2: Float, y2: Float): Float {
        if (at <= 0f) return 0f
        if (at >= 1f) return 1f
        fun along(t: Float, a: Float, b: Float): Float {
            val rest = 1f - t
            return 3f * rest * rest * t * a + 3f * rest * t * t * b + t * t * t
        }
        var low = 0f
        var high = 1f
        var t = at
        repeat(24) {
            val x = along(t, x1, x2)
            if (abs(x - at) < 0.0005f) return along(t, y1, y2)
            if (x < at) low = t else high = t
            t = (low + high) / 2f
        }
        return along(t, y1, y2)
    }
}

/**
 * One of the two drawings of the logo: a square of [viewport] units with the same three outlines
 * (`values/traco.xml`) moved by [left] and [top]. The opening and the welcome screen differ in this
 * and in size, and in nothing else.
 */
internal enum class MarkDrawing(val viewport: Float, val left: Float, val top: Float) {
    /** `drawable/traco_mark.xml`. */
    OPENING(410f, 128.5f, 129f),

    /** `drawable/welcome_mark.xml`. */
    WELCOME(156f, 1.5f, 2.5f)
}

/**
 * Where the logo is: the middle of its outlines, and how many pixels one of their units takes.
 */
internal data class MarkPlace(val x: Float, val y: Float, val unit: Float) {

    /** The place on the way to [home], along a shallow arc: it goes aside a little sooner than it
     *  goes up, and so comes to the top from straight below, clear of the name beside it. */
    fun towards(home: MarkPlace, rise: Float) = MarkPlace(
            x + (home.x - x) * (rise + BOW * rise * (1f - rise)),
            y + (home.y - y) * rise,
            unit + (home.unit - unit) * rise)

    companion object {
        /** The middle of the three outlines, in their own units. */
        const val MIDDLE_X = 76.58f
        const val MIDDLE_Y = 75.58f

        /** How far the way to the top bends from a straight line. */
        private const val BOW = 0.7f

        /** The width of the opening's line, in the same units. */
        const val LINE = 3.4f

        /** From the middle to beyond the farthest point of the logo, its line included. */
        const val REACH = 80f

        /** The logo as [drawing] shows it in a square with its middle at [x] and [y] and this [side]. */
        fun of(drawing: MarkDrawing, x: Float, y: Float, side: Float): MarkPlace {
            val unit = side / drawing.viewport
            return MarkPlace(
                    x + (drawing.left + MIDDLE_X - drawing.viewport / 2f) * unit,
                    y + (drawing.top + MIDDLE_Y - drawing.viewport / 2f) * unit,
                    unit)
        }
    }
}
