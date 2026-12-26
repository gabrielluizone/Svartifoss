package com.svartifoss.snfell.common

import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The always-on screen keeps its furniture on the glass, and apart, on every round watch. */
class AmbientGeometryTest {

    /** From the smallest round watch Google tests with to the largest ones sold. */
    private val screens = (180..260 step 4).map(Int::toFloat)

    @Test
    fun `the whole pill stays clear of the edge of a round screen`() {
        screens.forEach { screen ->
            val height = AmbientGeometry.pillHeightDp(screen)
            val width = AmbientGeometry.pillWidthDp(screen)
            val corner = height / 2f
            val cornerX = width / 2f - corner
            val cornerY = screen * (.5f - AmbientGeometry.PILL_BOTTOM_FRACTION) - corner
            val outermost = hypot(cornerX, cornerY) + corner
            assertTrue("$screen dp: the pill reaches $outermost of ${screen / 2f}",
                    outermost <= screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f)
        }
    }

    @Test
    fun `the pill stays wide enough for a title`() {
        screens.forEach { screen ->
            // The glyph and its gaps take about 56dp of it.
            assertTrue("$screen dp: ${AmbientGeometry.pillWidthDp(screen)}",
                    AmbientGeometry.pillWidthDp(screen) >= 120f)
        }
    }

    @Test
    fun `a square screen keeps the designed width`() {
        assertEquals(200f * .88f, AmbientGeometry.pillWidthDp(200f, round = false), .01f)
    }

    @Test
    fun `the ring keeps its designed opening while nothing is under it`() {
        screens.forEach { screen ->
            assertEquals(130f, AmbientGeometry.ringStartDegrees(screen, pillShown = false), .001f)
            assertEquals(280f, AmbientGeometry.ringSweepDegrees(screen, pillShown = false), .001f)
        }
    }

    @Test
    fun `the ring ends above the pill`() {
        screens.forEach { screen ->
            val radius = screen * (.5f - AmbientGeometry.RING_INSET_FRACTION)
            val pillTop = screen * (.5f - AmbientGeometry.PILL_BOTTOM_FRACTION) -
                    AmbientGeometry.pillHeightDp(screen)
            val start = Math.toRadians(
                    AmbientGeometry.ringStartDegrees(screen, pillShown = true).toDouble())
            val end = start + Math.toRadians(
                    AmbientGeometry.ringSweepDegrees(screen, pillShown = true).toDouble())
            listOf(start, end).forEach { angle ->
                val y = radius * sin(angle).toFloat()
                assertTrue("$screen dp: an end at $y, the pill from $pillTop", y < pillTop - 2f)
            }
            // Symmetric, or the ring would look like it had slipped.
            assertEquals(cos(start), -cos(end), 1e-4)
        }
    }

    @Test
    fun `text inside the ring stops short of it`() {
        val width = AmbientGeometry.widthInsideRing(.42f, .58f)
        val chord = 2f * kotlin.math.sqrt(.34f * .34f - .08f * .08f)
        assertTrue("$width of $chord", width < chord && width > .5f)
        // A band outside the ring has no room at all, rather than a negative one.
        assertEquals(0f, AmbientGeometry.widthInsideRing(0f, .1f), 0f)
    }
}
