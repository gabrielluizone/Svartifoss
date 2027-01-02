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
        /** The logo's way up to its place and down to its size there. */
        val rise: Float,
        /** The logo's way aside, which makes room for the name. */
        val aside: Float,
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
 * The timing of the first open: the opening's logo closes and fills in the middle of the screen,
 * then goes up to its place at the top of the welcome screen while the photo appears behind it, and
 * the name, the words and the buttons follow. One clock for all of it, so nothing can drift apart.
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

    /** The filled logo rests for a moment, so it is seen whole before it leaves. */
    private const val LEAVE_MS = 370L

    /** All of it, from the first moment of the fill. */
    const val TOTAL_MS = 1_460L

    /** How long what is left takes once the user touches the screen. */
    const val SKIP_MS = 220L

    /** How much larger the photo is when the background starts to clear. */
    const val PHOTO_SCALE = 1.08f

    fun at(ms: Float): WelcomeIntroFrame = WelcomeIntroFrame(
            loop = 1f - part(ms, 0, CLOSE_MS),
            outline = part(ms, 0, CLOSE_MS),
            fill = ease(part(ms, CLOSE_MS, FILL_MS - CLOSE_MS), 0.4f, 0f, 0.2f, 1f),
            // Slow to leave and slow to land, so the eye can hold on to the logo the whole way.
            rise = ease(part(ms, LEAVE_MS, 760), 0.45f, 0f, 0.12f, 1f),
            aside = ease(part(ms, LEAVE_MS + 270, 460), 0.4f, 0f, 0.1f, 1f),
            curtain = 1f - ease(part(ms, LEAVE_MS + 40, 500), 0.3f, 0f, 0.6f, 1f),
            settle = ease(part(ms, LEAVE_MS + 40, 1_050), 0.2f, 0.2f, 0.2f, 1f),
            // Once the logo has left the middle, or the two would cross.
            name = ease(part(ms, LEAVE_MS + 470, 360), 0.2f, 0f, 0.2f, 1f),
            headline = arrive(ms, LEAVE_MS + 500),
            lede = arrive(ms, LEAVE_MS + 570),
            actions = arrive(ms, LEAVE_MS + 640))

    /**
     * How white the logo is, from the accent (0) to the white it has on the photo (1), for what is
     * left of the background. Over a dark one it turns as the photo appears. Over a [light] one it
     * has to go from darker than what is behind it to lighter, and would be lost halfway, so it goes
     * quickly, while the background is still light enough for the accent and already dark enough for
     * white.
     */
    fun white(curtain: Float, light: Boolean): Float =
<<<<<<< HEAD
            if (light) ((0.76f - curtain) / 0.18f).coerceIn(0f, 1f) else 1f - curtain
=======
            if (light) ((0.66f - curtain) / 0.16f).coerceIn(0f, 1f) else 1f - curtain
>>>>>>> claude/welcome-intro

    private fun arrive(ms: Float, from: Long): Float = ease(part(ms, from, 440), 0.2f, 0.3f, 0.1f, 1f)

    private fun part(ms: Float, from: Long, length: Long): Float =
            ((ms - from) / length).coerceIn(0f, 1f)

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

    /** The place on the way to [home]. It goes aside later than it goes up, so the way is a curve. */
    fun towards(home: MarkPlace, rise: Float, aside: Float) = MarkPlace(
            x + (home.x - x) * aside,
            y + (home.y - y) * rise,
            unit + (home.unit - unit) * rise)

    companion object {
        /** The middle of the three outlines, in their own units. */
        const val MIDDLE_X = 76.58f
        const val MIDDLE_Y = 75.58f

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
