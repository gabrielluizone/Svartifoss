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
    fun `the ring ends above a row of mini buttons`() {
        screens.forEach { screen ->
            val radius = screen * (.5f - AmbientGeometry.RING_INSET_FRACTION)
            val start = Math.toRadians(AmbientGeometry.ringStartDegrees(screen, pillShown = false,
                    rowTop = .7f).toDouble())
            assertTrue("$screen dp", radius * sin(start) < screen * .2f - 2f)
        }
        // A row below the ring changes nothing about it.
        assertEquals(AmbientGeometry.ringStartDegrees(200f, pillShown = false),
                AmbientGeometry.ringStartDegrees(200f, pillShown = false, rowTop = .95f), .001f)
    }

    @Test
    fun `a row of circles is raised until the outer ones are on the glass`() {
        screens.forEach { screen ->
            for (count in 1..3) {
                val diameter = screen * .2f
                val gap = screen * .05f
                val centre = AmbientGeometry.circleRowCentreDp(screen, diameter, gap, count, screen * .86f)
                val outermost = hypot((count - 1) / 2f * (diameter + gap), centre - screen / 2f) + diameter / 2f
                assertTrue("$count on $screen dp reach $outermost",
                        outermost <= screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f)
            }
            assertEquals(screen * .7f, AmbientGeometry.circleRowCentreDp(
                    screen, screen * .2f, screen * .05f, 1, screen * .7f), .01f)
        }
        assertEquals(190f, AmbientGeometry.circleRowCentreDp(200f, 40f, 10f, 3, 190f, round = false), 0f)
    }

    @Test
    fun `text inside the ring stops short of it`() {
        val width = AmbientGeometry.widthInsideRing(.42f, .58f)
        val chord = 2f * kotlin.math.sqrt(.34f * .34f - .08f * .08f)
        assertTrue("$width of $chord", width < chord && width > .5f)
        // A band outside the ring has no room at all, rather than a negative one.
        assertEquals(0f, AmbientGeometry.widthInsideRing(0f, .1f), 0f)
    }

    /** Two lines of 37 dp under the clock and over Material's ring, on the smallest watch there is. */
    @Test
    fun materialWritesBetweenTheClockAndItsRing() {
        for (screen in listOf(192f, 213f, 227f, 240f)) {
            val top = AmbientGeometry.topTextDp(screen, aboveRing = true)
            val ring = screen * (1f - AmbientGeometry.MATERIAL_RING_FRACTION) / 2f
            assertTrue("$screen dp: $top", top + 37f <= ring)
            assertTrue("$screen dp: $top", top >= 23f)
            assertEquals(screen * .2f, AmbientGeometry.topTextDp(screen, aboveRing = false), .01f)
        }
    }

    @Test
    fun aTitleOfTwoLinesEndsAboveThePill() {
        for (screen in listOf(192f, 213f, 227f, 240f)) for (height in listOf(36f, 60f)) {
            val end = (screen + height) / 2f - AmbientGeometry.centredLiftDp(screen, height, pillShown = true)
            val pill = screen * (1f - AmbientGeometry.PILL_BOTTOM_FRACTION) - AmbientGeometry.pillHeightDp(screen)
            assertTrue("$screen dp, $height tall", end <= pill - 4.9f)
        }
        assertEquals("with nothing below it stays in the middle",
                0f, AmbientGeometry.centredLiftDp(192f, 60f, pillShown = false), 0f)
        assertEquals("one line never reached it",
                0f, AmbientGeometry.centredLiftDp(192f, 36f, pillShown = true), 0f)
        assertTrue(AmbientGeometry.centredLiftDp(192f, 60f, pillShown = false, rowTop = .64f) > 0f)
    }
}
