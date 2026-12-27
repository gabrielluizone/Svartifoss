package com.svartifoss.snfell.common.glass

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** A rectangle in dp with a radius of its own at each corner. */
data class GlassShape(
        val left: Float,
        val top: Float,
        val right: Float,
        val bottom: Float,
        val topLeft: Float,
        val topRight: Float = topLeft,
        val bottomRight: Float = topLeft,
        val bottomLeft: Float = topLeft
) {
    val width = right - left
    val height = bottom - top
    val centerX = (left + right) / 2f
    val centerY = (top + bottom) / 2f

    /** Half its shorter side, which no corner can be larger than. */
    val half = min(width, height) / 2f

    // Every pixel asks for these.
    private val halfWidth = width / 2f
    private val halfHeight = height / 2f

    /** How far a point is from the edge, below zero inside the shape. */
    fun distance(x: Float, y: Float): Float {
        val fromX = x - centerX
        val fromY = y - centerY
        val corner = cornerAt(fromX, fromY)
        val overX = abs(fromX) - halfWidth + corner
        val overY = abs(fromY) - halfHeight + corner
        if (overX > 0f && overY > 0f) return sqrt(overX * overX + overY * overY) - corner
        return max(overX, overY) - corner
    }

    /** The direction straight out of the shape at a point, as `(x, y)` in [into]. */
    internal fun slope(x: Float, y: Float, into: FloatArray) {
        val fromX = x - centerX
        val fromY = y - centerY
        val corner = cornerAt(fromX, fromY)
        val overX = abs(fromX) - halfWidth + corner
        val overY = abs(fromY) - halfHeight + corner
        var outX = 0f
        var outY = 0f
        if (overX > 0f && overY > 0f) {
            val length = max(.001f, sqrt(overX * overX + overY * overY))
            outX = overX / length
            outY = overY / length
        } else if (overX > overY) outX = 1f else outY = 1f
        into[0] = if (fromX < 0f) -outX else outX
        into[1] = if (fromY < 0f) -outY else outY
    }

    private fun cornerAt(fromX: Float, fromY: Float): Float = min(half,
            if (fromX < 0f) (if (fromY < 0f) topLeft else bottomLeft)
            else if (fromY < 0f) topRight else bottomRight)

    companion object {
        fun circle(centerX: Float, centerY: Float, radius: Float) = GlassShape(centerX - radius,
                centerY - radius, centerX + radius, centerY + radius, radius)
    }
}

/**
 * What a sheet of glass is cut to: pieces beside one another, from left to right. They lie apart or,
 * while [parted] is below 1, still hang together on their way out of the [whole] they come from.
 *
 * In between, the distance to the edge is a mean of both. It is what makes the parting look like a
 * liquid: a dent grows from the top and from the bottom of the place where it will part, and what is
 * left between them gets thinner until it breaks.
 */
data class GlassCut(
        val pieces: List<GlassShape>, val whole: GlassShape? = null, val parted: Float = 1f
) {
    constructor(piece: GlassShape) : this(listOf(piece))

    /** The shapes whose edges are the edge of the glass, or null while it is parting. */
    val shapes: List<GlassShape>? = when {
        whole == null || parted >= 1f -> pieces
        parted <= 0f -> listOf(whole)
        else -> null
    }

    private val all = if (whole == null) pieces else pieces + whole
    val left = all.minOf { it.left }
    val top = all.minOf { it.top }
    val right = all.maxOf { it.right }
    val bottom = all.maxOf { it.bottom }

    /** Where the piece at [index] ends and the one after it begins: the middle between the two. */
    internal fun border(index: Int): Float = (pieces[index].right + pieces[index + 1].left) / 2f
}
