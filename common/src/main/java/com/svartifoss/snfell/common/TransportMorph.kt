package com.svartifoss.snfell.common

import kotlin.math.abs
import kotlin.math.hypot

/**
 * The play mark turning into the pause mark as one shape.
 *
 * Android's own media controls do not swap the two pictures. The triangle parts: its left piece
 * becomes the left bar and its point becomes the right one, in a third of a second. This is that
 * movement between any two [TransportGlyph] styles. An outline keeps its hole the whole way, and
 * each half closes the side it was cut on while the gap opens.
 *
 * Numbers only, so it can be tested without Android. The caller fills all the outlines as **one**
 * even-odd path: the halves share the cut when they start to part, and two paths would leave a seam
 * there.
 */
class TransportMorph(play: TransportGlyph, pause: TransportGlyph) {

    private val playWhole = MarkOutline.of(TransportMark.PLAY, play)
    private val pauseWhole = MarkOutline.of(TransportMark.PAUSE, pause)

    /** Matching outlines, point by point: a half of the play mark, and the bar it becomes. */
    private val halves: List<Pair<FloatArray, FloatArray>>
    private val between: List<FloatArray>

    init {
        val (triangle, triangleHole) = playWhole.sortedByDescending { abs(area(it)) }
                .let { it.first() to it.getOrNull(1) }
        val bars = pauseWhole.sortedByDescending { abs(area(it)) }.take(2).sortedBy { left(it) }
        val barHoles = pauseWhole.filter { it !in bars }.sortedBy { left(it) }

        halves = buildList {
            bars.forEachIndexed { index, bar ->
                val half = cut(triangle, keepLeft = index == 0)
                add(corners(half) to corners(bar))

                val halfHole = triangleHole?.let { cut(it, keepLeft = index == 0) }
                val barHole = barHoles.getOrNull(index)
                // A filled mark becoming an outlined one, or the other way round: the hole opens
                // from the middle of its half.
                if (halfHole != null || barHole != null) {
                    add((if (halfHole != null) corners(halfHole) else point(half)) to
                            (if (barHole != null) corners(barHole) else point(bar)))
                }
            }
        }
        between = halves.map { FloatArray(it.first.size) }
    }

    /**
     * The closed outlines at [fraction] of the way from play (0) to pause (1), as x and y pairs in
     * a box of 1 by 1. The arrays belong to this object and the next call writes over them.
     */
    fun outlinesAt(fraction: Float): List<FloatArray> {
        if (fraction <= 0f) return playWhole
        if (fraction >= 1f) return pauseWhole
        halves.forEachIndexed { index, (from, to) ->
            val out = between[index]
            for (i in out.indices) out[i] = from[i] + (to[i] - from[i]) * fraction
        }
        return between
    }

    companion object {
        /** How long Android's own controls take for this change. */
        const val DURATION_MS = 333

        /** And its easing, as the two control points of a cubic curve: off at once, slow to settle. */
        const val EASE_X1 = .2f
        const val EASE_Y1 = 0f
        const val EASE_X2 = 0f
        const val EASE_Y2 = 1f

        /** Where the play mark parts. The middle leaves some of an outline's hole on both sides. */
        private const val CUT = .5f

        /** Points along each of an outline's four sides. */
        private const val POINTS_PER_SIDE = 24

        private fun left(outline: FloatArray): Float {
            var least = outline[0]
            for (i in outline.indices step 2) least = minOf(least, outline[i])
            return least
        }

        /** The part of a convex [outline] on one side of the [CUT]. */
        private fun cut(outline: FloatArray, keepLeft: Boolean): FloatArray {
            val kept = ArrayList<Float>(outline.size + 4)
            fun inside(x: Float) = if (keepLeft) x <= CUT else x >= CUT
            for (i in outline.indices step 2) {
                val j = (i + 2) % outline.size
                val x = outline[i]
                val y = outline[i + 1]
                if (inside(x)) {
                    kept += x
                    kept += y
                }
                if (inside(x) != inside(outline[j])) {
                    kept += CUT
                    kept += y + (outline[j + 1] - y) * (CUT - x) / (outline[j] - x)
                }
            }
            return kept.toFloatArray()
        }

        /** [outline]'s middle, as an outline with no size that a hole can grow from. */
        private fun point(outline: FloatArray): FloatArray {
            var x = 0f
            var y = 0f
            for (i in outline.indices step 2) {
                x += outline[i]
                y += outline[i + 1]
            }
            val count = outline.size / 2
            return FloatArray(POINTS_PER_SIDE * 8) { if (it % 2 == 0) x / count else y / count }
        }

        /**
         * [outline] as the same number of points as any other one, in the same order: along the
         * top from its top left corner, then the right side, the bottom and the left side. That is
         * what lets a point of a triangle know which point of a bar it is going to. A side with no
         * length, such as the right of the play mark's tip, is all one point.
         */
        private fun corners(outline: FloatArray): FloatArray {
            val clockwise = if (area(outline) >= 0f) outline else reversed(outline)
            val count = clockwise.size / 2
            fun x(i: Int) = clockwise[i % count * 2]
            fun y(i: Int) = clockwise[i % count * 2 + 1]
            fun corner(score: (Int) -> Float) = (0 until count).maxByOrNull(score)!!
            val corners = intArrayOf(
                    corner { -x(it) - y(it) }, corner { x(it) - y(it) },
                    corner { x(it) + y(it) }, corner { y(it) - x(it) })

            val out = FloatArray(POINTS_PER_SIDE * 8)
            var at = 0
            for (side in 0 until 4) {
                val start = corners[side]
                val steps = (corners[(side + 1) % 4] - start + count) % count
                val lengths = FloatArray(steps + 1)
                for (s in 1..steps) {
                    val i = start + s
                    lengths[s] = lengths[s - 1] + hypot(x(i) - x(i - 1), y(i) - y(i - 1))
                }
                var segment = 0
                for (p in 0 until POINTS_PER_SIDE) {
                    val target = lengths[steps] * p / POINTS_PER_SIDE
                    while (segment < steps - 1 && lengths[segment + 1] < target) segment++
                    val from = start + segment
                    val to = if (steps == 0) from else from + 1
                    val length = if (steps == 0) 0f else lengths[segment + 1] - lengths[segment]
                    val along = if (length > 0f) (target - lengths[segment]) / length else 0f
                    out[at++] = x(from) + (x(to) - x(from)) * along
                    out[at++] = y(from) + (y(to) - y(from)) * along
                }
            }
            return out
        }

        private fun reversed(outline: FloatArray) = FloatArray(outline.size) {
            outline[outline.size - 2 - (it - it % 2) + it % 2]
        }

        /** Signed: positive when the points run clockwise on a screen, where y grows downwards. */
        internal fun area(outline: FloatArray): Float {
            var sum = 0f
            for (i in outline.indices step 2) {
                val j = (i + 2) % outline.size
                sum += outline[i] * outline[j + 1] - outline[j] * outline[i + 1]
            }
            return sum / 2f
        }
    }
}

/**
 * The outlines of the ten marks as points, read from the same path data as the drawables in
 * `res/drawable/glyph_*.xml`. A vector drawable cannot hand its path to anybody, so the data is
 * written here as well, and `TransportMorphTest` keeps the two equal.
 */
internal object MarkOutline {

    /** [size] is the side of the square the path was drawn in, and [top] how far it was moved down. */
    class Source(val size: Float, val top: Float, val path: String)

    fun source(mark: TransportMark, glyph: TransportGlyph): Source = when (mark) {
        TransportMark.PLAY -> when (glyph) {
            TransportGlyph.A -> Source(24f, 0f, "M8 6.82v10.36c0 .79.87 1.27 1.54.84l8.14-5.18c.62-.39.62-1.29 0-1.69L9.54 5.98C8.87 5.55 8 6.03 8 6.82z")
            TransportGlyph.B -> Source(960f, 960f, "M320-273v-414q0-17 12-28.5t28-11.5q5 0 10.5 1.5T381-721l326 207q9 6 13.5 15t4.5 19q0 10-4.5 19T707-446L381-239q-5 3-10.5 4.5T360-233q-16 0-28-11.5T320-273Zm80-207Zm0 134 210-134-210-134v268Z")
            TransportGlyph.C -> Source(960f, 960f, "M320-200v-560l440 280-440 280Zm80-280Zm0 134 210-134-210-134v268Z")
            TransportGlyph.D -> Source(24f, 0f, "M8 5v14l11-7z")
            TransportGlyph.E -> Source(960f, 960f, "M309-269.71v-420.58Q309-717 326.18-732t39.75-15q7.55 0 15.56 1.75 8.01 1.75 15.53 6.54L721.5-526.5q12.5 7.95 19.75 20.87 7.25 12.92 7.25 25.79t-7.25 25.79Q734-441.13 721.5-433.5L397-221.16q-7.51 4.79-15.67 6.47-8.15 1.69-15.59 1.69-22.64 0-39.69-15Q309-243 309-269.71ZM423-481Zm-1 108 166-107-166-107v214Z")
        }
        TransportMark.PAUSE -> when (glyph) {
            TransportGlyph.A -> Source(24f, 0f, "M8 19c1.1 0 2-.9 2-2V7c0-1.1-.9-2-2-2s-2 .9-2 2v10c0 1.1.9 2 2 2zm6-12v10c0 1.1.9 2 2 2s2-.9 2-2V7c0-1.1-.9-2-2-2s-2 .9-2 2z")
            TransportGlyph.B -> Source(960f, 960f, "M600-200q-33 0-56.5-23.5T520-280v-400q0-33 23.5-56.5T600-760h80q33 0 56.5 23.5T760-680v400q0 33-23.5 56.5T680-200h-80Zm-320 0q-33 0-56.5-23.5T200-280v-400q0-33 23.5-56.5T280-760h80q33 0 56.5 23.5T440-680v400q0 33-23.5 56.5T360-200h-80Zm320-80h80v-400h-80v400Zm-320 0h80v-400h-80v400Zm0-400v400-400Zm320 0v400-400Z")
            TransportGlyph.C -> Source(960f, 960f, "M520-200v-560h240v560H520Zm-320 0v-560h240v560H200Zm400-80h80v-400h-80v400Zm-320 0h80v-400h-80v400Zm0-400v400-400Zm320 0v400-400Z")
            TransportGlyph.D -> Source(24f, 0f, "M6 19h4V5H6v14zm8-14v14h4V5h-4z")
            TransportGlyph.E -> Source(960f, 960f, "M642-147q-49.91 0-85.46-35.54Q521-218.09 521-268v-424q0-49.91 35.54-85.46Q592.09-813 642-813h50q49.91 0 85.46 35.54Q813-741.91 813-692v424q0 49.91-35.54 85.46Q741.91-147 692-147h-50Zm-374 0q-49.91 0-85.46-35.54Q147-218.09 147-268v-424q0-49.91 35.54-85.46Q218.09-813 268-813h50q49.91 0 85.46 35.54Q439-741.91 439-692v424q0 49.91-35.54 85.46Q367.91-147 318-147h-50Zm374-121h50v-424h-50v424Zm-374 0h50v-424h-50v424Zm0-424v424-424Zm374 0v424-424Z")
        }
    }

    /** The closed outlines of one mark in a box of 1 by 1, without the empty ones some icons carry. */
    fun of(mark: TransportMark, glyph: TransportGlyph): List<FloatArray> {
        val source = source(mark, glyph)
        return flatten(source.path)
                .map { outline ->
                    FloatArray(outline.size) { i ->
                        (outline[i] + if (i % 2 == 0) 0f else source.top) / source.size
                    }
                }
                .filter { abs(TransportMorph.area(it)) > SMALLEST_AREA }
    }

    private const val SMALLEST_AREA = 1e-4f
    private const val STEPS_PER_CURVE = 8
    private val TOKENS = Regex("""[A-Za-z]|[-+]?(?:\d+\.?\d*|\.\d+)""")

    /** Path data as straight pieces. It knows the commands these ten marks use and refuses others. */
    private fun flatten(path: String): List<FloatArray> {
        val tokens = TOKENS.findAll(path).map { it.value }.toList()
        val outlines = ArrayList<FloatArray>()
        val points = ArrayList<Float>()
        var next = 0
        var command = ' '
        var x = 0f
        var y = 0f
        var startX = 0f
        var startY = 0f
        // The last control point, which a smooth curve mirrors, and the kind of curve it was in.
        var controlX = 0f
        var controlY = 0f
        var curve = ' '

        fun number() = tokens[next++].toFloat()
        fun to(newX: Float, newY: Float) {
            x = newX
            y = newY
            points += x
            points += y
        }
        fun close() {
            if (points.size >= 6) outlines += points.toFloatArray()
            points.clear()
        }

        while (next < tokens.size) {
            if (tokens[next][0].isLetter()) command = tokens[next++][0]
            val fromX = if (command.isLowerCase()) x else 0f
            val fromY = if (command.isLowerCase()) y else 0f
            val kind = command.uppercaseChar()
            if (points.isEmpty() && kind != 'M' && kind != 'Z') to(x, y)
            when (kind) {
                'M' -> {
                    close()
                    to(fromX + number(), fromY + number())
                    startX = x
                    startY = y
                    // Further pairs after a move are lines.
                    command = if (command == 'm') 'l' else 'L'
                }
                'L' -> to(fromX + number(), fromY + number())
                'H' -> to(fromX + number(), y)
                'V' -> to(x, fromY + number())
                'C', 'S', 'Q', 'T' -> {
                    val cubic = kind == 'C' || kind == 'S'
                    val family = if (cubic) 'C' else 'Q'
                    val x0 = x
                    val y0 = y
                    val x1: Float
                    val y1: Float
                    if (kind == 'S' || kind == 'T') {
                        x1 = if (curve == family) 2f * x0 - controlX else x0
                        y1 = if (curve == family) 2f * y0 - controlY else y0
                    } else {
                        x1 = fromX + number()
                        y1 = fromY + number()
                    }
                    val x2 = if (cubic) fromX + number() else x1
                    val y2 = if (cubic) fromY + number() else y1
                    val x3 = fromX + number()
                    val y3 = fromY + number()
                    for (step in 1..STEPS_PER_CURVE) {
                        val t = step / STEPS_PER_CURVE.toFloat()
                        val u = 1f - t
                        if (cubic) {
                            to(u * u * u * x0 + 3f * u * u * t * x1 + 3f * u * t * t * x2 + t * t * t * x3,
                                    u * u * u * y0 + 3f * u * u * t * y1 + 3f * u * t * t * y2 + t * t * t * y3)
                        } else {
                            to(u * u * x0 + 2f * u * t * x1 + t * t * x3,
                                    u * u * y0 + 2f * u * t * y1 + t * t * y3)
                        }
                    }
                    controlX = x2
                    controlY = y2
                    curve = family
                }
                'Z' -> {
                    close()
                    x = startX
                    y = startY
                }
                else -> error("Path command $command is not one these marks use")
            }
            if (kind !in "CSQT") curve = ' '
        }
        close()
        return outlines
    }
}
