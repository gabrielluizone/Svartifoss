package com.svartifoss.snfell.watch.input

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CrownVolumeStepsTest {
    private val steps = CrownVolumeSteps()
    private var now = 0L

    /** One event of a smooth crown, 10 ms after the one before. */
    private fun turn(delta: Float, sensitivity: Float = 0.4f, deadzone: Float = 6f): Int {
        now += 10
        return steps.turned(delta, sensitivity, deadzone, now, clicks = false)
    }

    @Test
    fun everyClickOfABezelIsAStep() {
        assertEquals(1, steps.turned(128f, 0.4f, 6f, 0, clicks = true))
        assertEquals(1, steps.turned(128f, 0.4f, 6f, 1, clicks = true))
        assertEquals(-1, steps.turned(-128f, 0.4f, 6f, 2, clicks = true))
    }

    /** The smallest event of the TicWatch Pro 5 is 2.56 px, and turning it slowly sends nothing
     *  larger. Looked at one by one, they were all inside the deadzone. */
    @Test
    fun aSlowTurnIsHeard() {
        val taken = (1..20).sumOf { turn(2.56f) }
        assertEquals(1, taken)
        assertEquals(1, (1..18).sumOf { turn(2.56f) })
    }

    @Test
    fun theFirstStepComesEarlyAndTheOthersAtEqualDistances() {
        assertEquals(0, turn(11f))
        assertEquals(1, turn(1f))
        assertEquals(0, turn(47f))
        assertEquals(1, turn(1f))
        assertEquals(3, turn(144f))
    }

    @Test
    fun aNudgeMovesNothing() {
        assertEquals(0, turn(5f))
        now += 1_000
        assertEquals(0, turn(-8f))
        now += 1_000
        assertEquals(0, turn(11f))
        now += 1_000
        // The user asked for a wider one.
        assertEquals(0, turn(25f, deadzone = 30f))
        assertEquals(1, turn(5f, deadzone = 30f))
    }

    @Test
    fun turningBackIsAnsweredAsFast() {
        turn(50f)
        assertEquals(0, turn(-6f))
        assertEquals(-1, turn(-6f))
        assertEquals(-1, turn(-48f))
    }

    @Test
    fun aNewTurnAfterARestStartsWithItsOwnFirstStep() {
        assertEquals(1, turn(40f))
        now += 400
        assertEquals(1, turn(12f))
    }

    @Test
    fun theSensitivityChangesTheWayAStepTakes() {
        fun across(sensitivity: Float): Int {
            now += 1_000
            return (1..40).sumOf { turn(10f, sensitivity) }
        }
        val slow = across(0.2f)
        val usual = across(0.4f)
        val fast = across(1f)
        assertTrue("$slow, $usual, $fast", slow < usual && usual < fast)
        assertEquals(9, usual)
    }

    @Test
    fun whatIsNoMovementIsNoStep() {
        assertEquals(0, turn(0f))
        assertEquals(0, turn(Float.NaN))
        assertEquals(0, turn(Float.POSITIVE_INFINITY))
        assertEquals(0, turn(50f, sensitivity = 0f))
        assertEquals(1, turn(12f))
    }
}
