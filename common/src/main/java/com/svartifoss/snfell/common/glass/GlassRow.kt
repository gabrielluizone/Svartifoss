package com.svartifoss.snfell.common.glass

import com.svartifoss.snfell.common.TransportRow
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The three playback buttons in glass.
 *
 * On Glance they lie apart while the music plays, with a wide one in the middle. When it pauses they
 * run together into one piece, with previous, play and next still in their places. So the two states
 * differ in their shape and not only in their icon, and with [GlassTone.BOTH] in their colour too. A
 * press makes the button under the finger grow into the room of the one beside it. KitKat has round
 * drops instead, see [buttons].
 */
object GlassRow {
    /** The parts of the row's width that a side button and the room beside it take. */
    const val SIDE = .235f
    const val GAP = .034f

    /** The corners of the middle button while the music plays, as a part of its height. */
    const val CORNER = .30f

    /** How much of its width the row keeps when the buttons have run together. */
    const val CLOSED = .94f

    /** Where the area that answers for the middle button ends, as a part of the row's width. */
    private const val MIDDLE_TOUCH = .245f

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

    /** The corners of a play button that is a circle while the music is paused and a square while it
     *  plays, as a part of its size. */
    fun cornerAt(open: Float): Float = .5f + (CORNER - .5f) * open

    /**
     * The buttons of a layout with a row of its own ([TransportRow.faces]), on a screen [screen] dp
     * large, in the room of the opaque ones.
     *
     * Glance's are one sheet from the outer edge of previous to the outer edge of next, as high as
     * play. KitKat's are three round drops that never touch, with play the largest, and play turns
     * from a circle into a square while the music plays.
     */
    fun buttons(
            layout: TransportRow.Layout, screen: Float, open: Float,
            previous: Float = 0f, middle: Float = 0f, next: Float = 0f
    ): GlassButtons {
        val y = layout.controls * screen
        val height = layout.centerSize * screen
        if (layout.tile) {
            val cut = cut(centerOf(layout, screen), y, widthOf(layout, screen), height, open,
                    previous, middle, next)
            return GlassButtons(cut.pieces[0], cut.pieces[1], cut.pieces[2], listOf(cut))
        }
        fun step(next: Boolean, press: Float) = GlassShape.circle((.5f + layout.stepX(next)) * screen,
                layout.stepY * screen, layout.stepSize * screen * (1f + SIDE_RISES * press) / 2f)
        val before = step(false, previous)
        val after = step(true, next)
        val half = height * (1f + MIDDLE_RISES * middle) / 2f
        val play = GlassShape(screen / 2f - half, y - half, screen / 2f + half, y + half,
                height * cornerAt(open))
        return GlassButtons(before, play, after, listOf(GlassCut(listOf(before, after)), GlassCut(play)))
    }

    /**
     * What answers to a finger for previous, play and next, as three rectangles. They stay where they
     * are while the glass moves. In a row they lie side by side, so no touch falls between two. With
     * mini buttons down the side KitKat has previous and next below play, and each answers for itself.
     */
    fun touch(layout: TransportRow.Layout, screen: Float): List<GlassShape> {
        if (layout.stepY != layout.controls) {
            return buttons(layout, screen, 1f).run { listOf(previous, middle, next) }
                    .map { GlassShape(it.left, it.top, it.right, it.bottom, 0f) }
        }
        val x = centerOf(layout, screen)
        val y = layout.controls * screen
        val width = widthOf(layout, screen)
        // Between two drops the border is in the middle of the air.
        val inner = if (layout.tile) width * MIDDLE_TOUCH else
            (layout.stepX(true) + (layout.centerSize - layout.stepSize) / 2f) * screen / 2f
        val outer = max(width / 2f, inner + LEAST_TOUCH)
        val half = max(layout.centerSize * screen, LEAST_TOUCH) / 2f
        return listOf(-outer to -inner, -inner to inner, inner to outer).map { (from, to) ->
            GlassShape(x + from, y - half, x + to, y + half, 0f)
        }
    }

    /** The least a control has to measure, by the quality guideline for watches. */
    private const val LEAST_TOUCH = 48f

    private fun centerOf(layout: TransportRow.Layout, screen: Float) =
            (.5f + (layout.stepX(true) + layout.stepX(false)) / 2f) * screen

    private fun widthOf(layout: TransportRow.Layout, screen: Float) =
            (layout.stepX(true) - layout.stepX(false) + layout.stepSize) * screen
}

/**
 * Where the three playback buttons are at one moment, in dp of the square the screen lies in, and
 * the sheets of glass they are cut from.
 */
class GlassButtons internal constructor(
        val previous: GlassShape, val middle: GlassShape, val next: GlassShape,
        private val cuts: List<GlassCut>
) {
    /** One order for each sheet, with the colours of [GlassRowTints]. */
    fun orders(style: GlassStyle, tints: List<GlassTint>, place: GlassPlace = GlassPlace.SCREEN):
            List<GlassOrder> = cuts.map { cut ->
        GlassOrder(style, cut, when (cut.pieces.size) {
            1 -> tints.subList(1, 2)
            2 -> listOf(tints[0], tints[2])
            else -> tints
        }, place)
    }

    companion object {
        /** The most sheets that a row is cut from. */
        const val SHEETS = 2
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
