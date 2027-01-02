package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The bar in three pieces: whole at every place of the list, and always on the glass. */
class ScrollBarShapeTest {

    private val screens = listOf(192f, 213f, 225f, 233f, 240f)
    private val places = (0..20).map { it / 20f }
    private val sizes = listOf(ScrollBarShape.MIN_SIZE, .5f, ScrollBarShape.MAX_SIZE)

    private fun everywhere(check: (ScrollBarShape, String, Float) -> Unit) {
        val shape = ScrollBarShape()
        for (screen in screens) for (place in places) for (size in sizes) {
            shape.lay(place, size, screen)
            check(shape, "$place of a list, thumb $size, $screen dp", screen)
        }
    }

    /** Where a piece is painted, in degrees, with its round ends. */
    private fun ends(shape: ScrollBarShape, piece: Int): ClosedFloatingPointRange<Float> {
        val cap = Math.toDegrees((shape.weight / 2f / shape.radius).toDouble()).toFloat() *
                shape.share[piece]
        return shape.start[piece] - cap..shape.start[piece] + shape.sweep[piece] + cap
    }

    @Test
    fun `the pieces keep their gap`() = everywhere { shape, name, _ ->
        val drawn = (0 until ScrollBarShape.PIECES).filter { shape.share[it] > 0f }
        drawn.zipWithNext { above, below ->
            val gap = Math.toRadians(
                    (ends(shape, below).start - ends(shape, above).endInclusive).toDouble()) * shape.radius
            assertTrue("$name: $gap dp between the pieces $above and $below",
                    gap >= ScrollBarShape.GAP_DP - .4f)
        }
    }

    @Test
    fun `the bar stays on the glass`() = everywhere { shape, name, screen ->
        assertEquals(name, screen / 2f - ScrollBarShape.EDGE_DP, shape.radius + shape.weight / 2f, .01f)
    }

    @Test
    fun `the thumb is there at both ends, with the track on its other side only`() {
        val shape = ScrollBarShape()
        shape.lay(0f, .4f, 233f)
        assertEquals(0f, shape.share[0], 0f)
        assertEquals(1f, shape.share[ScrollBarShape.THUMB], 0f)
        assertEquals(1f, shape.share[2], 0f)
        val top = ends(shape, ScrollBarShape.THUMB).start
        shape.lay(1f, .4f, 233f)
        assertEquals(1f, shape.share[0], 0f)
        assertEquals(0f, shape.share[2], 1e-3f)
        assertEquals("the thumb ends as far down as it started up",
                -top, ends(shape, ScrollBarShape.THUMB).endInclusive, .01f)
    }

    @Test
    fun `the thumb only moves down as the list does`() {
        val shape = ScrollBarShape()
        var last = -360f
        for (place in places) {
            shape.lay(place, .4f, 233f)
            assertTrue("$place", shape.start[ScrollBarShape.THUMB] > last)
            last = shape.start[ScrollBarShape.THUMB]
        }
    }

    @Test
    fun `a list is at its start, at its end, or in between`() {
        assertEquals(0f, ScrollBarShape.position(0f, 4f, 20), 0f)
        assertEquals(1f, ScrollBarShape.position(16f, 20f, 20), 0f)
        assertEquals(.5f, ScrollBarShape.position(8f, 12f, 20), 0f)
        assertEquals("a list that fits has nowhere to go", 0f, ScrollBarShape.position(0f, 3f, 3), 0f)
    }

    @Test
    fun `the thumb is never a dot nor the whole bar`() {
        assertEquals(ScrollBarShape.MIN_SIZE, ScrollBarShape.size(4f, 200f), 0f)
        assertEquals(ScrollBarShape.MAX_SIZE, ScrollBarShape.size(9f, 10f), 0f)
        assertEquals(.5f, ScrollBarShape.size(5f, 10f), 0f)
        assertEquals(ScrollBarShape.MAX_SIZE, ScrollBarShape.size(0f, 0f), 0f)
    }
}
