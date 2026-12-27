package com.svartifoss.snfell.common.glass

import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The three playback buttons in glass.
 *
 * While the music plays they lie apart and the middle one is wide. When it pauses they run together
 * into one piece, with previous, play and next still in their places. So the two states differ in
 * their shape and not only in their icon, and with [GlassTone.BOTH] in their colour too. A press
 * makes the button under the finger grow into the room of the one beside it.
 */
object GlassRow {
    /** The parts of the row's width that a side button and the room beside it take. */
    const val SIDE = .235f
    const val GAP = .034f

    /** The corners of the middle button, as a part of the row's height. */
    const val CORNER = .30f

    /** How much of its width the row keeps when the buttons have run together. */
    const val CLOSED = .94f

    private const val SIDE_GROWS = .18f
    private const val SIDE_RISES = .06f
    private const val MIDDLE_GROWS = .03f
    private const val MIDDLE_RISES = .05f

    /**
     * The row, [width] and [height] dp large around a middle at [x] and [y].
     *
     * [open] is 1 while the music plays and 0 while it is paused, and may go a little past both, as
     * a spring does. The others say how far each button is pressed.
     */
    fun cut(
            x: Float, y: Float, width: Float, height: Float, open: Float,
            previous: Float = 0f, middle: Float = 0f, next: Float = 0f
    ): GlassCut {
        val total = width * (CLOSED + (1f - CLOSED) * open)
        val gap = width * GAP * max(0f, open)
        fun sideWidth(press: Float) = width * (SIDE * (1f + SIDE_GROWS * press) - MIDDLE_GROWS * middle)
        val left = x - total / 2f
        val right = x + total / 2f
        val previousRight = left + sideWidth(previous)
        val nextLeft = right - sideWidth(next)

        fun rise(by: Float, press: Float) = height * (1f + by * press) / 2f
        fun side(from: Float, to: Float, press: Float): GlassShape {
            val half = rise(SIDE_RISES, press)
            // A pressed one is wider than its corners can follow, and turns into a rectangle.
            val corner = min(min(to - from, 2f * half) / 2f, width * SIDE / 2f)
            return GlassShape(from, y - half, to, y + half, corner)
        }
        val half = rise(MIDDLE_RISES, middle)
        val pieces = listOf(
                side(left, previousRight, previous),
                GlassShape(previousRight + gap, y - half, nextLeft - gap, y + half, height * CORNER),
                side(nextLeft, right, next))

        // Joined, it swells on the side that is pressed.
        val swollen = rise(MIDDLE_RISES, max(middle, max(previous, next)))
        val whole = GlassShape(left - width * .02f * previous, y - swollen,
                right + width * .02f * next, y + swollen, swollen)
        return GlassCut(pieces, whole, open)
    }
}

/** The colours of the three buttons, worked out once for an accent and not at every frame. */
class GlassRowTints(tone: GlassTone, accent: Int) {
    private val sides = if (tone == GlassTone.DARK) GlassTint.dark(accent) else GlassTint.light(accent)
    private val whilePlaying = if (tone == GlassTone.BOTH) GlassTint.dark(accent) else sides

    /** With both tones the middle one turns dark as [playing] goes from 0 to 1. */
    fun at(playing: Float): List<GlassTint> =
            listOf(sides, if (whilePlaying == sides) sides else sides.towards(whilePlaying, playing), sides)
}

/**
 * A spring from one state to the other, for a drawing that has no animation of its own to use. It
 * gives where the movement is [seconds] after it started: 0 at first, 1 in the end and a little more
 * in between. The watch runs the same spring in Compose.
 */
object GlassSpring {
    const val DAMPING = .72f
    const val STIFFNESS = 210f

    /** After this many seconds nothing of the movement can be seen any more. */
    const val SETTLED = .65f

    fun at(seconds: Float): Float {
        if (seconds <= 0f) return 0f
        if (seconds >= SETTLED) return 1f
        val pace = sqrt(STIFFNESS)
        val swing = pace * sqrt(1f - DAMPING * DAMPING)
        val fading = exp(-DAMPING * pace * seconds)
        return 1f - fading * (cos(swing * seconds) + DAMPING * pace / swing * sin(swing * seconds))
    }
}
