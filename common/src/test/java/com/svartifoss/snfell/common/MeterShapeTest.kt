package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MeterShapeTest {

    @Test
    fun `horizontal volume controls clear the meter and the round bezel`() {
        for (diameter in listOf(160f, 192f, 233f)) {
            val buttonRadius = MeterShape.VOLUME_STEP_DP / 2f
            val x = diameter * MeterShape.METER_STEP_X
            val y = diameter * MeterShape.METER_STEP_Y
            val trackBottom = diameter * MeterShape.METER_TRACK_Y + 11f * MeterShape.thicknessScale(180) / 2f
            assertTrue(trackBottom < y - buttonRadius)
            assertTrue(kotlin.math.hypot(x, y) + buttonRadius < diameter / 2f)
        }
    }

    @Test
    fun `the wave is flat when silent and bends more as the level rises`() {
        assertEquals(0f, MeterShape.waveAmplitude(0f), 0f)
        var previous = 0f
        listOf(0.05f, 0.25f, 0.5f, 0.75f, 1f).forEach { level ->
            val amplitude = MeterShape.waveAmplitude(level)
            assertTrue("amplitude at $level must rise", amplitude > previous)
            previous = amplitude
        }
        assertEquals(1f, MeterShape.waveAmplitude(1f), 1e-6f)
    }

    @Test
    fun `an audible level never draws a perfectly straight wave`() {
        // A straight line at 5 percent would read as a plain bar and the style would look broken.
        assertTrue(MeterShape.waveAmplitude(0.05f) >= MeterShape.WAVE_FLOOR)
    }

    @Test
    fun `the ruler has major marks at the quarters and minor ones between`() {
        assertEquals(21, MeterShape.RULER_MARKS)
        val majors = (0 until MeterShape.RULER_MARKS)
                .filter { MeterShape.rulerMark(it) == MeterShape.RulerMark.MAJOR }
        assertEquals(listOf(0, 5, 10, 15, 20), majors)
        assertEquals(0.25f, MeterShape.rulerPosition(5), 1e-6f)
        assertEquals(1f, MeterShape.rulerPosition(20), 0f)
        assertTrue(MeterShape.rulerMarkLength(MeterShape.RulerMark.MAJOR) >
                MeterShape.rulerMarkLength(MeterShape.RulerMark.MINOR))
    }

    @Test
    fun `a mark is lit when the level reaches it`() {
        assertTrue(MeterShape.rulerMarkLit(10, 0.5f))    // exactly 50 percent lights the 50 mark
        assertFalse(MeterShape.rulerMarkLit(11, 0.5f))
        assertTrue(MeterShape.rulerMarkLit(0, 0f))       // the zero mark is always lit
        assertTrue(MeterShape.rulerMarkLit(20, 1f))
    }

    @Test
    fun `basalt fills exactly one column partially at a time`() {
        val count = MeterShape.BASALT_COLUMNS
        listOf(0f, 0.1f, 0.3f, 0.5f, 0.77f, 1f).forEach { level ->
            val fills = (0 until count).map { MeterShape.basaltFill(it, level) }
            assertTrue("$level: at most one partial column",
                    fills.count { it > 0f && it < 1f } <= 1)
            // Together the columns hold exactly the level, scaled to the number of columns.
            assertEquals(level * count, fills.sum(), 1e-4f)
            // Lit from the quiet end: the fills never rise again once they have fallen.
            assertEquals(fills.sortedDescending(), fills)
        }
    }

    @Test
    fun `basalt columns and their gaps exactly fill the width`() {
        val total = 150f
        val width = MeterShape.basaltColumnWidth(total)
        val lastRight = MeterShape.basaltColumnLeft(
                10f, total, MeterShape.BASALT_COLUMNS - 1) + width
        assertEquals(10f + total, lastRight, 1e-3f)
        assertEquals(10f, MeterShape.basaltColumnLeft(10f, total, 0), 0f)
    }

    @Test
    fun `basalt is ragged but the loud end is the tallest`() {
        val profile = MeterShape.BASALT_PROFILE
        assertEquals(MeterShape.BASALT_COLUMNS, profile.size)
        assertEquals(1f, profile.maxOrNull()!!, 0f)
        assertEquals(1f, profile.last(), 0f)
        // Ragged on purpose: a monotonic ramp would just be a signal-strength icon.
        assertTrue((1 until profile.size).any { profile[it] < profile[it - 1] })
    }

    @Test
    fun `thickness is bounded and never reserves less room than the default`() {
        assertEquals(0.5f, MeterShape.thicknessScale(10), 0f)
        assertEquals(1.8f, MeterShape.thicknessScale(500), 0f)
        assertEquals(1f, MeterShape.thicknessScale(100), 0f)
        // Thinning the stroke must not move the arc inwards.
        assertEquals(1f, MeterShape.reservedScale(60), 0f)
        assertEquals(1.5f, MeterShape.reservedScale(150), 0f)
    }

    @Test
    fun `an arc track starts and ends where its angles say`() {
        val track = MeterTrack.Arc(100f, 100f, 50f, 0f, 90f)
        val point = FloatArray(2)
        val normal = FloatArray(2)
        track.pointAt(0f, point)
        assertEquals(150f, point[0], 1e-3f)
        assertEquals(100f, point[1], 1e-3f)
        track.pointAt(1f, point)
        assertEquals(100f, point[0], 1e-3f)
        assertEquals(150f, point[1], 1e-3f)
        track.normalAt(1f, normal)
        assertEquals(0f, normal[0], 1e-3f)
        assertEquals(1f, normal[1], 1e-3f)
        assertEquals(Math.PI.toFloat() * 25f, track.length, 1e-2f)
    }

    @Test
    fun `a negative sweep runs the other way and has the same length`() {
        val forward = MeterTrack.Arc(0f, 0f, 40f, 0f, 90f)
        val backward = MeterTrack.Arc(0f, 0f, 40f, 0f, -90f)
        assertEquals(forward.length, backward.length, 1e-3f)
        val point = FloatArray(2)
        backward.pointAt(1f, point)
        assertEquals(0f, point[0], 1e-3f)
        assertEquals(-40f, point[1], 1e-3f)
    }

    @Test
    fun `a line track has a normal at a quarter turn from its direction`() {
        val track = MeterTrack.Line(0f, 100f, 0f, 0f)   // bottom to top
        val normal = FloatArray(2)
        track.normalAt(0.5f, normal)
        assertEquals(-1f, normal[0], 1e-6f)
        assertEquals(0f, normal[1], 1e-6f)
        assertEquals(100f, track.length, 1e-6f)
    }

    @Test
    fun `a degenerate line does not divide by zero`() {
        val normal = FloatArray(2)
        MeterTrack.Line(5f, 5f, 5f, 5f).normalAt(0f, normal)
        assertNull(normal.firstOrNull { it.isNaN() })
    }
}
