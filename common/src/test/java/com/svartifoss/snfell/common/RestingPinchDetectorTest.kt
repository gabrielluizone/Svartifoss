package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules, on invented knocks. What it does on a wrist is in docs/ticwatch-double-pinch.md. */
class RestingPinchDetectorTest {
    private fun knock(t: Double, at: Double, size: Double = 5.0) =
            if (t < at) 0.0 else size * exp(-(t - at) / .03) * sin(2 * PI * 18 * (t - at))

    private fun knocks(vararg at: Double): (Double) -> Double = { t -> at.sumOf { knock(t, it) } }

    private fun pinches(seconds: Double, skip: ClosedFloatingPointRange<Double>? = null,
                        accel: (Double) -> Double): List<Double> {
        val detector = RestingPinchDetector()
        return (0 until (seconds * 52).toInt()).map { it / 52.0 }.filter { skip == null || it !in skip }
                .filter { t -> detector.add((t * 1e9).toLong() + 1_000_000_000L, accel(t), 0.0, 9.81) }
    }

    @Test
    fun `two knocks close together count once, soon after the second`() {
        val found = pinches(5.0, accel = knocks(2.0, 2.3))
        assertEquals(1, found.size)
        assertTrue("at ${found.first()}", found.first() in 2.65..2.85)
        assertEquals(2, pinches(7.0, accel = knocks(2.0, 2.3, 4.5, 4.8)).size)
    }

    @Test
    fun `one knock, or two far apart, are not a double pinch`() {
        assertTrue(pinches(5.0, accel = knocks(2.0)).isEmpty())
        assertTrue(pinches(6.0, accel = knocks(2.0, 3.3)).isEmpty())
    }

    @Test
    fun `tapping on and shaking are not a double pinch`() {
        assertTrue(pinches(6.0, accel = knocks(2.0, 2.2, 2.4, 2.6, 2.8, 3.0, 3.2)).isEmpty())
        assertTrue(pinches(6.0) { 1.0 * sin(2 * PI * 12 * it) }.isEmpty())
        assertTrue(pinches(6.0) { .02 * sin(2 * PI * 12 * it) }.isEmpty())
    }

    @Test
    fun `an arm that swings is not pinching`() {
        assertTrue(pinches(8.0) { knocks(4.0, 4.3)(it) + 3.0 * sin(2 * PI * 1.0 * it) }.isEmpty())
    }

    @Test
    fun `half a pinch before a hole in the samples completes nothing`() {
        assertTrue(pinches(6.0, skip = 2.15..2.6, accel = knocks(2.0, 2.65)).isEmpty())
    }
}
