package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules, on invented knocks. What it does on a wrist is in docs/ticwatch-double-pinch.md. */
class PinchRepeatDetectorTest {
    private fun knock(t: Double, at: Double, size: Double) =
            if (t < at) 0.0 else size * exp(-(t - at) / .05) * sin(2 * PI * 14 * (t - at))

    private fun repeats(seconds: Double, turning: (Double) -> Double = { 0.0 },
                        accel: (Double) -> Double): List<Double> {
        val detector = PinchRepeatDetector()
        return (0 until (seconds * 52).toInt()).map { it / 52.0 }.filter { t ->
            detector.add(PinchMotionSample((t * 1e9).toLong() + 1_000_000_000L,
                    accel(t), 0.0, 9.81, turning(t), 0.0, 0.0))
        }
    }

    @Test
    fun `each burst counts once, whether it holds one tap or two`() {
        val single = repeats(5.0) { t -> knock(t, 1.0, 1.0) + knock(t, 2.0, 1.0) + knock(t, 3.0, 1.0) }
        assertEquals(3, single.size)
        val double = repeats(5.0) { t -> listOf(1.0, 1.25, 2.2, 2.45).sumOf { knock(t, it, 1.0) } }
        assertEquals(2, double.size)
        assertTrue("it answers quickly", double.first() < 1.4)
    }

    @Test
    fun `an arm that turns is not pinching`() {
        assertTrue(repeats(4.0, turning = { if (it > 1.1) 2.0 else 0.0 }) { knock(it, 1.0, 1.0) }.isEmpty())
        assertTrue(repeats(4.0, turning = { if (it < .9) 2.0 else 0.0 }) { knock(it, 1.0, 1.0) }.isEmpty())
    }

    @Test
    fun `a still wrist and constant shaking stay silent`() {
        assertTrue(repeats(4.0) { .02 * sin(2 * PI * 12 * it) }.isEmpty())
        assertTrue(repeats(6.0) { 1.0 * sin(2 * PI * 12 * it) }.size <= 1)
    }

    @Test
    fun `the screen turning on needs a moment before a pinch counts`() {
        assertFalse(PinchScreenOnGuard.allows(10_650, 10_000))
        assertTrue(PinchScreenOnGuard.allows(11_200, 10_000))
        assertTrue(PinchScreenOnGuard.allows(10, null))
    }
}
