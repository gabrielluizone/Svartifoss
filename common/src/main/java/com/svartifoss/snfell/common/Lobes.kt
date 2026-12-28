package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * The round shape with twelve soft points of the Cookie layout: a circle whose edge goes in a little
 * between two points. It is the layout's own frame and, as [CoverShape.COOKIE], a cover's cut.
 *
 * Pure arithmetic and no `android.*`, as [Superellipse] is, so every renderer builds the same
 * outline from the same points.
 */
object Lobes {
    const val POINTS = 12

    /** How far the edge goes in between two points, as a part of its radius. */
    const val DEPTH = .064f

    /** Points around an [outline]. */
    const val STEPS = 360

    private const val AROUND = 2f * PI.toFloat()

    /**
     * How far the edge is from the middle at [angle] (radians, clockwise from the top), as a part of
     * the radius, when the shape is turned by [turned].
     */
    fun reach(angle: Float, turned: Float = 0f): Float =
            1f - DEPTH * ((1f - cos(POINTS * (angle - turned))) / 2f).pow(1.1f)

    /**
     * The outline that fits in the box, as `x0, y0, x1, y1, ...` clockwise from the top. Its points
     * touch the box's sides, so a box that is not square is left empty at the ends of its long side.
     */
    fun outline(left: Float, top: Float, right: Float, bottom: Float): FloatArray {
        val radius = min(right - left, bottom - top) / 2f
        val centerX = (left + right) / 2f
        val centerY = (top + bottom) / 2f
        val points = FloatArray(STEPS * 2)
        for (step in 0 until STEPS) {
            val angle = step * AROUND / STEPS
            val away = radius * reach(angle)
            points[step * 2] = centerX + away * sin(angle)
            points[step * 2 + 1] = centerY - away * cos(angle)
        }
        return points
    }
}
