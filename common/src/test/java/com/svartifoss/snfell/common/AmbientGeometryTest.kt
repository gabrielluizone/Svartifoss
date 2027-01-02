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

    private val plays = AmbientGeometry.Play.values().toList()

    /** Half of the height of what plays and pauses there. */
    private fun playRadius(screen: Float, play: AmbientGeometry.Play): Float = when (play) {
        AmbientGeometry.Play.NONE -> 0f
        AmbientGeometry.Play.COOKIE -> if (screen >= 225f) 36f else 28f
        AmbientGeometry.Play.RING -> screen * .15f
        AmbientGeometry.Play.CIRCLE -> screen * .12f
    }

    /** The size it had before it was made to fit the round glass, which he asked to have back. */
    @Test
    fun `a large watch has the pill as wide and as low as it always was`() {
        val alone = AmbientGeometry.pill(233f, AmbientGeometry.Play.NONE)
        assertEquals(233f * .88f, alone.width, .01f)
        assertEquals(52f, alone.height, .01f)
        assertEquals(233f * .94f - 52f, alone.top, .01f)
        val square = AmbientGeometry.pill(192f, AmbientGeometry.Play.NONE, round = false)
        assertEquals(192f * .88f, square.width, .01f)
        assertEquals("nothing is cut off a square one", 12f, square.wordsEnd, 0f)
    }

    /** Google turned 4.4.4 down for what the small round watch they look at cut off. */
    @Test
    fun `a small round watch has all of the pill on its glass`() {
        for (screen in screens.filter { it < AmbientGeometry.LARGE_ROUND_DP }) for (play in plays) {
            val pill = AmbientGeometry.pill(screen, play)
            val corner = pill.height / 2f
            // The far end of its half circle is straight away from the middle of the screen.
            val reached = hypot(pill.width / 2f - corner, pill.top + corner - screen / 2f) + corner
            assertTrue("$play on $screen dp reaches $reached", reached <= screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f)
        }
    }

    @Test
    fun `its icon and its words are on the glass of every watch`() {
        for (screen in screens) for (play in plays) {
            val pill = AmbientGeometry.pill(screen, play)
            val middle = pill.top + pill.height / 2f - screen / 2f
            val glass = screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f
            assertTrue("$play on $screen dp, the icon",
                    hypot(pill.width / 2f - pill.iconStart - pill.icon * .125f, middle + 5f) <= glass)
            assertTrue("$play on $screen dp, the words", hypot(pill.width / 2f - pill.wordsEnd, middle + 13f) <= glass)
        }
    }

    @Test
    fun `the pill keeps its distance from play`() {
        for (screen in screens) for (play in plays - AmbientGeometry.Play.NONE) {
            val gap = AmbientGeometry.pill(screen, play).top - screen / 2f - playRadius(screen, play)
            // On the smallest watches there is, a little less, or it would leave the glass.
            assertTrue("$play on $screen dp: $gap", gap >= if (screen < 192f) 6f else 7.5f)
            assertTrue("$play on $screen dp: $gap", gap <= 17f)
        }
    }

    /** Where there is room for the artist over play, the pill is as far below it. */
    @Test
    fun `play has the artist as far above it as the pill below`() {
        val screen = 240f
        val above = screen / 2f - 36f - (screen * FaceGeometry.Expressive.TEXT_TOP_FRACTION + 33.5f)
        val below = AmbientGeometry.pill(screen, AmbientGeometry.Play.COOKIE).top - screen / 2f - 36f
        assertEquals(above, below, .01f)
    }

    @Test
    fun `the words of the pill have room`() {
        for (screen in screens) for (play in plays) {
            val pill = AmbientGeometry.pill(screen, play)
            val words = pill.width - pill.iconStart - pill.icon - pill.gap - pill.wordsEnd
            assertTrue("$play on $screen dp: $words", words >= if (screen < 192f) 60f else 75f)
        }
    }

    @Test
    fun `the ring keeps its designed opening while nothing is under it`() {
        screens.forEach { screen ->
            assertEquals(130f, AmbientGeometry.ringStartDegrees(screen, pillTopDp = null), .001f)
            assertEquals(280f, AmbientGeometry.ringSweepDegrees(screen, pillTopDp = null), .001f)
        }
    }

    @Test
    fun `the ring ends above the pill`() {
        screens.forEach { screen ->
            val radius = screen * (.5f - AmbientGeometry.RING_INSET_FRACTION)
            val pill = AmbientGeometry.pill(screen, AmbientGeometry.Play.CIRCLE).top
            val pillTop = pill - screen / 2f
            val start = Math.toRadians(
                    AmbientGeometry.ringStartDegrees(screen, pill).toDouble())
            val end = start + Math.toRadians(
                    AmbientGeometry.ringSweepDegrees(screen, pill).toDouble())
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
            val start = Math.toRadians(AmbientGeometry.ringStartDegrees(screen, pillTopDp = null,
                    rowTop = .7f).toDouble())
            assertTrue("$screen dp", radius * sin(start) < screen * .2f - 2f)
        }
        // A row below the ring changes nothing about it.
        assertEquals(AmbientGeometry.ringStartDegrees(200f, pillTopDp = null),
                AmbientGeometry.ringStartDegrees(200f, pillTopDp = null, rowTop = .95f), .001f)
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
            val pill = AmbientGeometry.pill(screen, AmbientGeometry.Play.NONE).top
            val end = (screen + height) / 2f - AmbientGeometry.centredLiftDp(screen, height, pill)
            assertTrue("$screen dp, $height tall", end <= pill - 4.9f)
        }
        assertEquals("with nothing below it stays in the middle",
                0f, AmbientGeometry.centredLiftDp(192f, 60f, pillTopDp = null), 0f)
        assertEquals("one line never reached it",
                0f, AmbientGeometry.centredLiftDp(192f, 36f, pillTopDp = 132f), 0f)
        assertTrue(AmbientGeometry.centredLiftDp(192f, 60f, pillTopDp = null, rowTop = .64f) > 0f)
    }
}
