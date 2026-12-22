package com.svartifoss.snfell.common

import java.util.Random
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The wrists here are invented: damped knocks over noise, at the 52 Hz of the test watch. These
 * tests pin the rules of the detector. They say nothing about how well it works on a person.
 */
class ExperimentalPinchTest {
    // The filter

    @Test
    fun `gravity disappears whichever way the watch faces`() {
        for (gravity in listOf(Triple(0.0, 0.0, 9.81), Triple(9.81, 0.0, 0.0), Triple(5.66, -5.66, 5.66))) {
            val filter = PinchMotionFilter(6.0)
            val (x, y, z) = gravity
            val last = (0..60).mapNotNull { filter.add(PinchMotionSample(at(it), x, y, z, 0.0, 0.0, 0.0)) }
            assertTrue(last.isNotEmpty())
            assertEquals(0.0, last.last().acceleration(), 1e-9)
            assertEquals(0.0, last.last().sway, 1e-9)
        }
    }

    @Test
    fun `invalid samples and breaks in the stream start the warm-up again`() {
        val broken = listOf(
                still(41).copy(ax = Double.NaN),
                still(41).copy(gy = Double.POSITIVE_INFINITY),
                still(41).copy(timestampNanos = at(40)),
                still(41).copy(timestampNanos = at(40) + 251_000_000L))
        for (sample in broken) {
            val filter = PinchMotionFilter(6.0)
            (0..39).forEach { filter.add(still(it)) }
            assertNotNull(filter.add(still(40)))
            assertNull(filter.add(sample))
            assertNull(filter.add(PinchMotionSample(at(60), 0.0, 0.0, 9.81, 0.0, 0.0, 0.0)))
        }
    }

    // The pair rules, on the score itself

    @Test
    fun `two pulses close together are one double pinch, reported after the quiet`() {
        val fired = pairs(1.0, 1.5)
        assertEquals(1, fired.size)
        assertTrue(fired.single() in 1.7..2.0)
    }

    @Test
    fun `one pulse, three pulses and a long pulse are not`() {
        assertEquals(0, pairs(1.0).size)
        assertEquals(0, pairs(1.0, 1.3, 1.6).size)
        assertEquals(0, pairs(1.0, 1.4, width = 0.4).size)
    }

    @Test
    fun `pulses further apart than the setting do not pair`() {
        assertEquals(1, pairs(1.0, 1.7).size)
        assertEquals(0, pairs(1.0, 2.0).size)
        assertEquals(1, pairs(1.0, 2.0, settings = PinchDetectorSettings(maxPinchGapMs = 1500)).size)
    }

    @Test
    fun `activity just before or just after refuses the pair`() {
        assertEquals(0, pairs(1.0, 1.5, extra = mapOf(0.8 to 0.82)).size)
        assertEquals(0, pairs(1.0, 1.5, extra = mapOf(1.8 to 0.82)).size)
        assertEquals("weak movement is not activity", 1, pairs(1.0, 1.5, extra = mapOf(0.8 to 0.3)).size)
    }

    @Test
    fun `a moving arm cancels the pair`() {
        assertEquals(0, pairs(1.0, 1.5, movingFrom = 1.45).size)
        assertEquals(1, pairs(1.0, 1.5, movingFrom = 3.0).size)
    }

    @Test
    fun `one tap may fall short when the other makes up for it, but not by far`() {
        assertEquals(1, pairs(1.0, 1.5, heights = listOf(1.4, 0.8)).size)
        assertEquals(0, pairs(1.0, 1.5, heights = listOf(1.0, 0.8)).size)
        assertEquals(0, pairs(1.0, 1.5, heights = listOf(5.0, 0.9)).size)
    }

    @Test
    fun `the pause between commands holds back the next pair only`() {
        assertEquals(2, pairs(1.0, 1.3, 2.9, 3.2).size)
        assertEquals(1, pairs(1.0, 1.3, 2.9, 3.2, settings = PinchDetectorSettings(cooldownMs = 3000)).size)
    }

    @Test
    fun `sensitivity moves the line but never below the noise`() {
        val weak = listOf(0.7, 0.7)
        assertEquals(0, pairs(1.0, 1.5, heights = weak).size)
        assertEquals(1, pairs(1.0, 1.5, heights = weak, settings = PinchDetectorSettings(sensitivityPercent = 200)).size)
        assertEquals(0, pairs(1.0, 1.5, heights = weak, noise = 0.4,
                settings = PinchDetectorSettings(sensitivityPercent = 200)).size)
    }

    @Test
    fun `a busy background raises the line`() {
        assertEquals(0, pairs(1.0, 1.5, floor = 0.6).size)
    }

    // The whole path, on an invented wrist

    @Test
    fun `a clear recording calibrates and the profile recognises that wrist`() {
        val result = calibrate()
        val profile = result.calibration
        assertNotNull(result.diagnostics, profile)
        assertNull(result.failure)
        assertTrue(result.attemptsRecognized >= 4)
        assertEquals(6, result.attemptPulses.size)

        assertEquals(1, detections(profile!!, wrist(5.0, taps = listOf(2.0, 2.3), seed = 50)))
        assertEquals(0, detections(profile, wrist(5.0, taps = listOf(2.0), seed = 51)))
        assertEquals(0, detections(profile, wrist(20.0, seed = 52)))
        assertEquals(0, detections(profile, wrist(5.0, taps = listOf(2.0, 2.3), seed = 53, swing = 3.0)))
    }

    @Test
    fun `forgetting a partial gesture needs both taps again`() {
        val detector = ExperimentalPinchDetector(calibrate().calibration!!, PinchDetectorSettings())
        var found = 0
        for (sample in wrist(5.0, taps = listOf(2.0, 2.3), seed = 50)) {
            if (sample.timestampNanos in at(2.15)..at(2.17)) detector.reset()
            if (detector.add(sample)) found++
        }
        assertEquals(0, found)
    }

    @Test
    fun `each refusal names its part of the recording`() {
        assertEquals(PinchCalibrationFailure.RECORDING_INCOMPLETE,
                PinchCalibrationFitter.evaluate(emptyList(), emptyList(), emptyList()).failure)
        assertEquals(PinchCalibrationFailure.RECORDING_INCOMPLETE,
                calibrate(attempts = List(3) { listOf(1.5, 1.8) }).failure)
        assertEquals(PinchCalibrationFailure.PINCHES_TOO_WEAK,
                calibrate(attempts = List(6) { emptyList() }).failure)
        assertEquals(PinchCalibrationFailure.PINCHES_NOT_RECOGNIZED,
                calibrate(attempts = List(6) { listOf(1.2, 2.3) }).failure)
        assertEquals(PinchCalibrationFailure.MOVEMENT_TRIGGERS,
                calibrate(movementTaps = listOf(1.5, 1.8, 4.0, 4.3)).failure)
    }

    @Test
    fun `an attempt with a hole in it is dropped, not the recording`() {
        val attempts = (0 until 6).map { attempt(it, listOf(1.5, 1.8)) }.toMutableList()
        attempts[0] = attempts[0].filterNot { it.timestampNanos in at(1.0)..at(1.4) }
        val result = PinchCalibrationFitter.evaluate(wrist(4.6, seed = 1), attempts, movement(emptyList()))
        assertNotNull(result.diagnostics, result.calibration)
        assertEquals(5, result.attemptPulses.size)
    }

    @Test
    fun `taps along one line give that line, taps in every direction give none`() {
        val line = PinchCalibrationFitter.mainDirection(
                listOf(3.0, -2.0, 1.0).map { doubleArrayOf(0.6 * it, 0.8 * it, 0.01) })!!
        assertEquals(1.0, kotlin.math.abs(line.x * 0.6 + line.y * 0.8), 0.001)
        assertNull(PinchCalibrationFitter.mainDirection(listOf(
                doubleArrayOf(1.0, 0.0, 0.0), doubleArrayOf(0.0, 1.0, 0.0), doubleArrayOf(0.0, 0.0, 1.0))))
        assertNull(PinchCalibrationFitter.mainDirection(listOf(doubleArrayOf(0.0, 0.0, 0.0))))
    }

    // The saved form

    @Test
    fun `a fitted profile survives being saved unchanged and within its size`() {
        val profile = calibrate().calibration!!
        assertEquals(profile, PinchCalibration.decode(profile.encode()))
        val longest = PinchCalibration(9.0, 1.23457e-5, 1.23457e-5, 1.23457e-5, 1.23457e-5, 1.23457e-5,
                1.23457e-5, PinchDirection(-0.577350, -0.577350, -0.577350),
                PinchDirection(-1.23457e-5, -1.23457e-5, -1.0))
        assertTrue(longest.encode().length <= 200)
        assertEquals(longest, PinchCalibration.decode(longest.encode()))
    }

    @Test
    fun `an older or damaged profile is no profile`() {
        assertNull(PinchCalibration.decode("1;0.03;0.9;0.3"))
        assertTrue(PinchCalibration.isOutdated("1;0.03;0.9;0.3"))
        val good = calibrate().calibration!!.encode()
        assertFalse(PinchCalibration.isOutdated(good))
        assertFalse(PinchCalibration.isOutdated(""))
        for (bad in listOf(null, "", "2;1;2;3", good.replaceFirst("2;", "3;"), "$good;1",
                "2;6;NaN;1;0.5;1;1;0.1;;", "2;6;1;1;0.5;0;1;0.1;;", "2;6;1;1;1.5;1;1;0.1;;",
                "2;6;1;1;0.5;1;1;0.1;1,1,1;", "2;6;1;1;0.5;1;1;0.1;1,0;", good.padEnd(201, '0'))) {
            assertNull(bad, PinchCalibration.decode(bad))
        }
        assertNotNull(PinchCalibration.decode("2;6;1;1;0.5;1;1;0.1;;"))
    }

    @Test
    fun `a touch holds the calibrated detector back for a moment`() {
        assertTrue(PinchInteractionGuard.allows(1_000L, null))
        assertFalse(PinchInteractionGuard.allows(1_000L, 900L))
        assertTrue(PinchInteractionGuard.allows(1_000L + PinchInteractionGuard.QUIET_AFTER_INTERACTION_MS, 1_000L))
    }

    // Helpers

    /** Seconds at which the pair finder fired, for pulses of a line of 1. */
    private fun pairs(
            vararg pulses: Double,
            heights: List<Double> = pulses.map { 1.2 },
            width: Double = 0.06,
            extra: Map<Double, Double> = emptyMap(),
            movingFrom: Double = 100.0,
            floor: Double = 0.05,
            noise: Double = 0.05,
            settings: PinchDetectorSettings = PinchDetectorSettings()
    ): List<Double> {
        val finder = PinchPairFinder(1.0, noise, settings)
        val fired = mutableListOf<Double>()
        for (i in 0 until (5.0 * RATE).toInt()) {
            val time = i / RATE
            val level = (pulses.indices.filter { time >= pulses[it] && time < pulses[it] + width }
                    .map { heights[it] } +
                    extra.filterKeys { time >= it && time < it + width }.values).maxOrNull() ?: floor
            if (finder.add(at(time), level, floor, time in movingFrom..movingFrom + 0.2)) fired += time
        }
        return fired
    }

    private fun calibrate(
            attempts: List<List<Double>> = List(6) { listOf(1.5, 1.8) },
            movementTaps: List<Double> = emptyList()
    ) = PinchCalibrationFitter.evaluate(wrist(4.6, seed = 1),
            attempts.mapIndexed { index, taps -> attempt(index, taps) }, movement(movementTaps))

    private fun attempt(index: Int, taps: List<Double>) = wrist(3.6, taps = taps, seed = 10L + index)

    private fun movement(taps: List<Double>) = wrist(6.6, taps = taps, seed = 2,
            swing = if (taps.isEmpty()) 2.0 else 0.0)

    private fun detections(profile: PinchCalibration, samples: List<PinchMotionSample>) =
            ExperimentalPinchDetector(profile, PinchDetectorSettings()).let { samples.count(it::add) }

    /** A held wrist with taps at [taps] seconds; [swing] carries the arm about, in m/s². */
    private fun wrist(seconds: Double, taps: List<Double> = emptyList(), seed: Long,
                      swing: Double = 0.0): List<PinchMotionSample> {
        val random = Random(seed)
        return (0 until (seconds * RATE).toInt()).map { i ->
            val time = i / RATE
            var tap = 0.0
            for (start in taps) if (time >= start) {
                val since = time - start
                tap += exp(-since / 0.03) * sin(2 * PI * 14 * since + 1.0)
            }
            val arm = swing * sin(2 * PI * 0.9 * time)
            fun noise(size: Double) = random.nextGaussian() * size
            PinchMotionSample(at(time),
                    1.0 * tap + arm + noise(0.02), 0.5 * tap + noise(0.02), 9.81 + 0.2 * tap + noise(0.02),
                    0.2 * tap + 0.3 * arm + noise(0.005), 0.1 * tap + noise(0.005), noise(0.005))
        }
    }

    private fun still(index: Int) = PinchMotionSample(at(index), 0.0, 0.0, 9.81, 0.0, 0.0, 0.0)
    private fun at(index: Int) = at(index / RATE)
    private fun at(seconds: Double) = 1_000_000_000L + (seconds * 1e9).toLong()

    private companion object {
        const val RATE = 52.0
    }
}
