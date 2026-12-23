package com.svartifoss.snfell.watch.input

import com.svartifoss.snfell.watch.input.StillArm.Verdict
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos
import kotlin.math.sin

class StillArmTest {
    private val arm = StillArm(10 * MINUTE)
    private var now = 1_000L

    /** Holds the arm at an angle for a while and returns every verdict with its time. */
    private fun hold(degrees: Double, forMs: Long, tremble: Double = 0.02): List<Pair<Long, Verdict>> {
        val verdicts = mutableListOf<Pair<Long, Verdict>>()
        val end = now + forMs
        var sign = 1
        while (now < end) {
            val angle = Math.toRadians(degrees)
            val g = 9.81 + sign * tremble
            arm.onSample(now, g * cos(angle), 0.0, g * sin(angle))?.let { verdicts += now to it }
            sign = -sign
            now += 200
        }
        return verdicts
    }

    @Test
    fun `an arm that lies still for the chosen time is asleep`() {
        assertTrue(hold(20.0, 10 * MINUTE).isEmpty())
        assertEquals(listOf(Verdict.ASLEEP), hold(20.0, 20_000).map { it.second })
        assertTrue(arm.doubting)
    }

    @Test
    fun `turning the arm starts the time again`() {
        hold(20.0, 9 * MINUTE)
        assertTrue(hold(40.0, 9 * MINUTE).isEmpty())
        assertEquals(1, hold(40.0, 2 * MINUTE).size)
    }

    @Test
    fun `an arm that turns slowly is moving too`() {
        repeat(40) { assertTrue(hold(it * 3.0, MINUTE).isEmpty()) }
    }

    @Test
    fun `a trembling arm is awake and one that rises with the breath is not`() {
        assertTrue(hold(10.0, 30 * MINUTE, tremble = 0.6).isEmpty())
        val asleep = (0 until 200).any { hold(10.0 + it % 2, 4_000).isNotEmpty() }
        assertTrue(asleep)
    }

    @Test
    fun `a movement while the music fades is noticed within two seconds`() {
        hold(20.0, 10 * MINUTE + 10_000)
        assertTrue(hold(20.0, 20_000).isEmpty())
        val moved = now
        val (at, verdict) = hold(35.0, 5_000).single()
        assertEquals(Verdict.AWAKE, verdict)
        assertTrue(at - moved <= 2_000)
        assertFalse(arm.doubting)
    }

    @Test
    fun `music that plays on is faded again only after the whole time`() {
        hold(20.0, 10 * MINUTE + 10_000)
        assertTrue(hold(20.0, 10 * MINUTE).isEmpty())
        assertEquals(listOf(Verdict.ASLEEP), hold(20.0, 2 * MINUTE).map { it.second })
    }

    @Test
    fun `time without samples does not count`() {
        hold(20.0, 9 * MINUTE)
        now += 5 * MINUTE
        assertTrue(hold(20.0, 9 * MINUTE).isEmpty())
    }

    @Test
    fun `anything but a number of minutes is off`() {
        assertEquals(20, StillArm.minutesFrom("20"))
        for (setting in listOf("off", "", null, "-5", "0", "100000")) {
            assertEquals(0, StillArm.minutesFrom(setting))
        }
    }

    private companion object {
        const val MINUTE = 60_000L
    }
}
