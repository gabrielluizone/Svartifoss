package com.svartifoss.snfell.common

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The rules, on invented movements. What they do on a wrist is in docs/ticwatch-double-pinch.md. */
class ArmGestureTest {
    private fun times(gesture: ArmGesture, seconds: Double, x: (Double) -> Double): List<Double> =
            times(gesture, seconds, ArmSensitivity.NORMAL, x)

    private fun times(gesture: ArmGesture, seconds: Double, sensitivity: ArmSensitivity, x: (Double) -> Double): List<Double> {
        val detector = gesture.detector(sensitivity)
        return (0 until (seconds * 52).toInt()).map { it / 52.0 }.filter { t ->
            detector.add((t * 1e9).toLong() + 1_000_000_000L, x(t), 0.0, 0.0)
        }
    }

    /** [turns] times to and fro, three a second, from second 1 on. */
    private fun twist(turns: Double, peak: Double = 18.0): (Double) -> Double =
            { t -> if (t < 1 || t > 1 + turns / 3) 0.0 else peak * sin(2 * PI * 3 * (t - 1)) }

    private fun blows(vararg at: Double, force: Double = 50.0): (Double) -> Double =
            { t -> 9.81 + at.sumOf { if (t < it) 0.0 else force * exp(-(t - it) / .05) } }

    @Test
    fun `turning the wrist to and fro counts once, however long it goes on`() {
        assertEquals(1, times(ArmGesture.TWIST_TWICE, 4.0, twist(2.0)).size)
        assertEquals(1, times(ArmGesture.TWIST_TWICE, 6.0, twist(6.0)).size)
        assertEquals(1, times(ArmGesture.TWIST_THREE_TIMES, 4.0, twist(3.0)).size)
        assertTrue(times(ArmGesture.TWIST_THREE_TIMES, 4.0, twist(2.0)).isEmpty())
        assertEquals("the other arm", 1, times(ArmGesture.TWIST_TWICE, 4.0) { -twist(2.0)(it) }.size)
    }

    @Test
    fun `one turn, a slow one, or turns with pauses are ordinary movements`() {
        assertTrue(times(ArmGesture.TWIST_TWICE, 4.0, twist(1.0)).isEmpty())
        assertTrue(times(ArmGesture.TWIST_TWICE, 4.0, twist(4.0, peak = 7.0)).isEmpty())
        assertTrue(times(ArmGesture.TWIST_TWICE, 9.0) { 18 * sin(2 * PI * .5 * it) }.isEmpty())
    }

    @Test
    fun `two blows count, one or a round of applause do not`() {
        val found = times(ArmGesture.HAMMER_TWICE, 4.0, blows(1.0, 1.4))
        assertEquals(1, found.size)
        assertTrue("only once no third one came", found.first() > 1.85)
        assertTrue(times(ArmGesture.HAMMER_TWICE, 4.0, blows(1.0)).isEmpty())
        assertTrue(times(ArmGesture.HAMMER_TWICE, 5.0, blows(1.0, 2.5)).isEmpty())
        assertTrue(times(ArmGesture.HAMMER_TWICE, 5.0, blows(1.0, 1.35, 1.7, 2.05, 2.4)).isEmpty())
        assertEquals("a stop that shows as a second peak", 1,
                times(ArmGesture.HAMMER_TWICE, 4.0, blows(1.0, 1.15, 1.45)).size)
    }

    @Test
    fun `the sensitivity sets how strong the movement has to be`() {
        fun recognised(gesture: ArmGesture, x: (Double) -> Double) =
                ArmSensitivity.entries.filter { times(gesture, 4.0, it, x).size == 1 }
        val (low, normal, high) = ArmSensitivity.entries
        assertEquals(listOf(low, normal, high), recognised(ArmGesture.TWIST_TWICE, twist(2.0)))
        assertEquals(listOf(normal, high), recognised(ArmGesture.TWIST_TWICE, twist(2.0, peak = 11.0)))
        assertEquals(listOf(high), recognised(ArmGesture.TWIST_THREE_TIMES, twist(3.0, peak = 7.5)))
        assertEquals(listOf(low, normal, high), recognised(ArmGesture.HAMMER_TWICE, blows(1.0, 1.4)))
        assertEquals(listOf(normal, high), recognised(ArmGesture.HAMMER_TWICE, blows(1.0, 1.4, force = 28.0)))
        assertEquals(listOf(high), recognised(ArmGesture.HAMMER_TWICE, blows(1.0, 1.4, force = 21.0)))
        ArmSensitivity.entries.forEach { assertEquals(it, ArmSensitivity.parse(it.value)) }
        assertEquals(normal, ArmSensitivity.parse("future"))
    }

    @Test
    fun `it is an input of its own`() {
        assertNotEquals(DoublePinchGesture.buttonInfo(), ArmGesture.buttonInfo())
        assertEquals(ArmGesture.buttonInfo(), PinchDetector.ARM.button)
        PinchDetector.entries.filter { it != PinchDetector.ARM }.forEach {
            assertEquals(DoublePinchGesture.buttonInfo(), it.button)
        }
        ArmGesture.entries.forEach { assertEquals(it, ArmGesture.parse(it.value)) }
        assertEquals(ArmGesture.TWIST_TWICE, ArmGesture.parse("future"))
        assertFalse(ArmGesture.HAMMER_TWICE.usesGyroscope)
    }
}
