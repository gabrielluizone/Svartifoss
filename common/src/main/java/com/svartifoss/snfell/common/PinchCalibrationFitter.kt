package com.svartifoss.snfell.common

import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow

/** Why a guided recording produced no profile - each has a different thing to try next. */
enum class PinchCalibrationFailure {
    /** Too few usable samples: the sensors stopped, or the screen left the test early. */
    RECORDING_INCOMPLETE,

    /** The pinches did not stand out from the resting wrist. */
    PINCHES_TOO_WEAK,

    /** The pulses were strong enough, but most attempts did not read as one double pinch. */
    PINCHES_NOT_RECOGNIZED,

    /** Ordinary arm movement would have triggered the detector, even at the strictest limit. */
    MOVEMENT_TRIGGERS
}

/** The outcome of [PinchCalibrationFitter.evaluate]: exactly one of the first two is non-null. */
data class PinchCalibrationResult(
        val calibration: PinchCalibration?,
        val failure: PinchCalibrationFailure?,
        /** Numbers worth a log line; never shown as a verdict. */
        val diagnostics: String,
        /**
         * Separate pulses seen in each usable attempt - what a person would call taps. Empty when
         * the recording never got that far. Shown with a refusal: "0 0 0" means the pinches never
         * reached the line, "1 1 1" that the two taps ran together, "5 4 6" that the wrist was
         * moving.
         */
        val attemptPulses: List<Int> = emptyList(),
        /** How many of those attempts were recognised as a double pinch. */
        val attemptsRecognized: Int = 0
)

/**
 * Turns a guided recording into a [PinchCalibration], or says which part of it was not usable.
 *
 * It learns what this wrist's taps look like (their size on each sensor, their direction, which
 * of the two sensors shows them better) and then runs the detector itself over the recording with
 * every candidate threshold. A usable threshold recognises at least two thirds of the attempts
 * and never fires during the rest or the arm movement. From the widest run of usable ones it takes
 * a value nearer the sensitive end, because people pinch harder in a test than in daily use.
 *
 * This is a fit on its own training data. A profile coming out of here is not proof of accuracy.
 */
object PinchCalibrationFitter {
    /** The minimum number of guided attempts that must be usable. */
    const val MINIMUM_TRIALS = 4

    fun evaluate(
            rest: List<PinchMotionSample>,
            trials: List<List<PinchMotionSample>>,
            movement: List<PinchMotionSample>
    ): PinchCalibrationResult {
        val fitted = mutableListOf<Candidate>()
        var refused: Refusal? = null
        for (cutoff in CUTOFFS_HZ) {
            val restMotion = filtered(rest, cutoff)
            val moveMotion = filtered(movement, cutoff)
            // An attempt interrupted by a sensor gap is dropped rather than failing everything:
            // the gap can split the very pair it contains, and five good attempts are still five.
            val attempts = trials.filter(::isContinuous).map { filtered(it, cutoff) }
                    .filter { it.size >= 10 }
            if (restMotion.size < 20 || moveMotion.size < 20 || attempts.size < MINIMUM_TRIALS) {
                return PinchCalibrationResult(null, PinchCalibrationFailure.RECORDING_INCOMPLETE,
                        "rest=${rest.size} movement=${movement.size} " +
                                "trials=${attempts.size}/${trials.size}")
            }
            for (directions in directionChoices(attempts)) {
                when (val outcome = fit(cutoff, directions, restMotion, attempts, moveMotion)) {
                    is Candidate -> fitted += outcome
                    is Refusal -> if (outcome.beats(refused)) refused = outcome
                }
            }
        }

        // Most attempts recognised first, then the clearest separation from the resting wrist.
        var best: Candidate? = null
        for (candidate in fitted) {
            val current = best
            if (current == null || candidate.recognized > current.recognized ||
                    (candidate.recognized == current.recognized &&
                            candidate.quality > current.quality * 1.1)) {
                best = candidate
            }
        }
        if (best != null) {
            return PinchCalibrationResult(best.calibration, null,
                    "cutoff=%.0f threshold=%.3f noise=%.3f limit=%.2f weight=%.2f quality=%.1f".format(
                            Locale.ROOT, best.calibration.cutoffHz, best.calibration.threshold,
                            best.calibration.noise, best.calibration.rotationLimit,
                            best.calibration.accelWeight, best.quality) +
                            " recognized=${best.recognizedAtThreshold}/${best.pulses.size} pulses=${best.pulses}",
                    best.pulses, best.recognizedAtThreshold)
        }
        val reason = checkNotNull(refused)
        return PinchCalibrationResult(null, reason.failure, reason.detail, reason.pulses, reason.recognized)
    }

    /**
     * The level a tap has to clear on the preview signal, from a resting recording - the line the
     * calibration screen draws across its live graph. Null until the rest is long enough to say.
     */
    fun minimumPeakFor(restAccelerations: List<Double>): Double? =
            if (restAccelerations.size < 20) null
            else quantile(restAccelerations, 0.95) * MINIMUM_SEPARATION

    /** Two thirds of the attempts, never fewer than three: one missed pinch in six is ordinary. */
    fun requiredTrials(usable: Int): Int = max(3, ceil(usable * 2.0 / 3.0).toInt())

    private sealed interface Outcome

    private class Candidate(
            val calibration: PinchCalibration,
            val recognized: Int,
            val quality: Double,
            val pulses: List<Int>,
            val recognizedAtThreshold: Int
    ) : Outcome

    private class Refusal(
            val failure: PinchCalibrationFailure,
            val detail: String,
            val pulses: List<Int>,
            val recognized: Int
    ) : Outcome {
        /** The refusal that got furthest is the one worth telling. */
        fun beats(other: Refusal?) = other == null || failure > other.failure ||
                (failure == other.failure && recognized > other.recognized)
    }

    private class Directions(val accel: PinchDirection?, val gyro: PinchDirection?)

    /** One recording reduced to what the pair finder reads. */
    private class Track(calibration: PinchCalibration, private val motion: List<PinchMotion>) {
        val levels = DoubleArray(motion.size)
        private val backgrounds = DoubleArray(motion.size)

        init {
            val envelope = PinchEnvelope()
            val background = PinchBackground()
            for (i in motion.indices) {
                levels[i] = envelope.add(calibration.squaredScore(motion[i]))
                backgrounds[i] = background.before(levels[i])
            }
        }

        fun rotationAt(index: Int) = motion[index].rotation
        fun timeAt(index: Int) = motion[index].timestampNanos

        /** Counting stops at [enough]. */
        fun detections(threshold: Double, noise: Double, limit: Double, enough: Int): Int {
            val pairs = PinchPairFinder(threshold, noise, PinchDetectorSettings())
            var found = 0
            for (i in levels.indices) {
                val moving = motion[i].rotation > limit || motion[i].sway > PINCH_SWAY_LIMIT
                if (pairs.add(motion[i].timestampNanos, levels[i], backgrounds[i], moving) &&
                        ++found >= enough) break
            }
            return found
        }
    }

    private fun fit(
            cutoff: Double,
            directions: Directions,
            rest: List<PinchMotion>,
            attempts: List<List<PinchMotion>>,
            movement: List<PinchMotion>
    ): Outcome {
        val restAccel = quantile(rest.map { it.acceleration(directions.accel) }, 0.95)
        val restGyro = quantile(rest.map { it.turning(directions.gyro) }, 0.95)
        // The weaker tap of each attempt sets the size: both have to clear the line.
        fun tapSize(of: (PinchMotion) -> Double) = quantile(attempts.map { attempt ->
            val values = DoubleArray(attempt.size) { of(attempt[it]) }
            values[strongestTwo(values) { attempt[it].timestampNanos }.second]
        }, 0.5)
        val accelTap = tapSize { it.acceleration(directions.accel) }
        val gyroTap = tapSize { it.turning(directions.gyro) }
        val accelSeparation = accelTap / max(restAccel, TINY)
        val gyroSeparation = gyroTap / max(restGyro, TINY)
        val numbers = "cutoff=%.0f tap=%.3f/%.3f separation=%.1f/%.1f".format(Locale.ROOT, cutoff,
                accelTap, gyroTap, accelSeparation, gyroSeparation)
        if (accelSeparation < MINIMUM_SEPARATION && gyroSeparation < MINIMUM_SEPARATION) {
            return Refusal(PinchCalibrationFailure.PINCHES_TOO_WEAK, numbers,
                    attempts.map { attempt ->
                        pulseCount(DoubleArray(attempt.size) { attempt[it].acceleration(directions.accel) },
                                restAccel * MINIMUM_SEPARATION) { attempt[it].timestampNanos }
                    }, 0)
        }

        val shape = PinchCalibration(
                cutoffHz = cutoff,
                accelScale = max(max(accelTap, MINIMUM_SEPARATION * restAccel), TINY),
                gyroScale = max(max(gyroTap, MINIMUM_SEPARATION * restGyro), TINY),
                accelWeight = accelSeparation.pow(2) / (accelSeparation.pow(2) + gyroSeparation.pow(2)),
                threshold = 1.0,
                rotationLimit = 1.0,
                noise = 0.0,
                accelDirection = directions.accel,
                gyroDirection = directions.gyro)
        val restTrack = Track(shape, rest)
        val moveTrack = Track(shape, movement)
        val tracks = attempts.map { Track(shape, it) }
        val noise = quantile(restTrack.levels.toList(), 0.95)
        val turning = quantile(tracks.map { track ->
            val (one, two) = strongestTwo(track.levels, track::timeAt)
            max(track.rotationAt(one), track.rotationAt(two))
        }, 0.75)
        val required = requiredTrials(tracks.size)

        var best: Candidate? = null
        var refused: Refusal? = null
        for (factor in ROTATION_FACTORS) {
            val limit = max(MINIMUM_ROTATION_LIMIT, turning * 1.5 + 0.1) * factor
            var run = mutableListOf<Pair<Double, Int>>()
            var longest: List<Pair<Double, Int>> = emptyList()
            var most = 0
            var mostAt = THRESHOLDS.first()
            for (threshold in THRESHOLDS) {
                val recognized = if (threshold < PinchPairFinder.NOISE_GUARD * noise) -1
                        else tracks.count { it.detections(threshold, noise, limit, 1) > 0 }
                if (recognized > most) {
                    most = recognized
                    mostAt = threshold
                }
                if (recognized >= required &&
                        moveTrack.detections(threshold, noise, limit, 1) == 0 &&
                        restTrack.detections(threshold, noise, limit, 1) == 0) {
                    run.add(threshold to recognized)
                    if (run.size > longest.size) longest = run.toList()
                } else {
                    run = mutableListOf()
                }
            }
            if (longest.isEmpty()) {
                val refusal = Refusal(
                        if (most >= required) PinchCalibrationFailure.MOVEMENT_TRIGGERS
                        else PinchCalibrationFailure.PINCHES_NOT_RECOGNIZED,
                        "$numbers noise=%.3f limit=%.2f".format(Locale.ROOT, noise, limit) +
                                " recognized=$most/$required",
                        tracks.map { pulseCount(it.levels, mostAt, it::timeAt) }, most)
                if (refusal.beats(refused)) refused = refusal
                continue
            }
            val low = longest.first().first
            val high = longest.last().first
            val quality = high / max(noise, TINY)
            val recognized = longest.maxOf { it.second }
            val current = best
            if (current != null && (recognized < current.recognized ||
                            (recognized == current.recognized && quality <= current.quality * 1.1))) {
                continue
            }
            // Through the saved form, so the profile tested here is the very one that is stored.
            val calibration = PinchCalibration.decode(shape.copy(
                    threshold = low.pow(1 - HIGH_SHARE) * high.pow(HIGH_SHARE),
                    rotationLimit = limit,
                    noise = noise).takeIf { it.isValid() }?.encode()) ?: continue
            best = Candidate(calibration, recognized, quality,
                    tracks.map { pulseCount(it.levels, calibration.threshold, it::timeAt) },
                    tracks.count { it.detections(calibration.threshold, noise, limit, 1) > 0 })
        }
        return best ?: refused ?: Refusal(PinchCalibrationFailure.PINCHES_TOO_WEAK, numbers, emptyList(), 0)
    }

    /**
     * Plain magnitudes, and the direction the taps share where they share one. A wrist pushes the
     * watch along much the same line each time, and looking along it leaves most noise out.
     */
    private fun directionChoices(attempts: List<List<PinchMotion>>): List<Directions> {
        val taps = attempts.flatMap { attempt ->
            val values = DoubleArray(attempt.size) { attempt[it].acceleration() }
            val (one, two) = strongestTwo(values) { attempt[it].timestampNanos }
            listOf(one, two).flatMap { attempt.subList(max(0, it - 2), min(attempt.size, it + 3)) }
        }
        val accel = mainDirection(taps.map { doubleArrayOf(it.ax, it.ay, it.az) })
        val gyro = mainDirection(taps.map { doubleArrayOf(it.gx, it.gy, it.gz) })
        return if (accel == null && gyro == null) listOf(Directions(null, null))
                else listOf(Directions(null, null), Directions(accel, gyro))
    }

    /** The line holding at least [MINIMUM_SHARE] of the energy of [vectors], or null. */
    internal fun mainDirection(vectors: List<DoubleArray>): PinchDirection? {
        val moment = Array(3) { row -> DoubleArray(3) { column -> vectors.sumOf { it[row] * it[column] } } }
        val total = moment[0][0] + moment[1][1] + moment[2][2]
        if (!(total > TINY * TINY)) return null
        // Squaring the matrix converges on its strongest axis far faster than iterating a vector,
        // and does not depend on a starting guess.
        var power = moment
        repeat(24) {
            val trace = power[0][0] + power[1][1] + power[2][2]
            power = Array(3) { row ->
                DoubleArray(3) { column ->
                    (0..2).sumOf { power[row][it] * power[it][column] } / (trace * trace)
                }
            }
        }
        val axis = power.maxByOrNull { length(it[0], it[1], it[2]) }!!
        val size = length(axis[0], axis[1], axis[2])
        if (!(size > 0.0)) return null
        for (i in axis.indices) axis[i] /= size
        val along = vectors.sumOf { (it[0] * axis[0] + it[1] * axis[1] + it[2] * axis[2]).pow(2) }
        return if (along / total >= MINIMUM_SHARE) PinchDirection(axis[0], axis[1], axis[2]) else null
    }

    private fun filtered(samples: List<PinchMotionSample>, cutoff: Double): List<PinchMotion> {
        val filter = PinchMotionFilter(cutoff)
        return samples.mapNotNull(filter::add)
    }

    private fun isContinuous(samples: List<PinchMotionSample>): Boolean =
            samples.zipWithNext().all { (previous, next) ->
                next.timestampNanos - previous.timestampNanos in 1..MAX_SAMPLE_GAP_NANOS
            }

    /** Where the strongest sample is, and the strongest one far enough from it to be another tap. */
    private fun strongestTwo(values: DoubleArray, timeAt: (Int) -> Long): Pair<Int, Int> {
        val first = values.indices.maxByOrNull { values[it] }!!
        val second = values.indices.filter {
            abs(timeAt(it) - timeAt(first)) >= PinchPairFinder.MIN_PINCH_GAP_NANOS
        }.maxByOrNull { values[it] } ?: first
        return first to second
    }

    /** How many separate pulses reach [threshold], with the pair finder's own start and end. */
    internal fun pulseCount(levels: DoubleArray, threshold: Double, timeAt: (Int) -> Long): Int {
        val start = threshold * PinchPairFinder.START_FRACTION
        var above = false
        var lastRise: Long? = null
        var pulses = 0
        for (i in levels.indices) {
            if (levels[i] <= start * PinchPairFinder.RELEASE_FRACTION) {
                above = false
            } else if (!above && levels[i] >= start) {
                above = true
                val rise = timeAt(i)
                if (lastRise == null || rise - lastRise >= PinchPairFinder.MIN_PINCH_GAP_NANOS) pulses++
                lastRise = rise
            }
        }
        return pulses
    }

    private fun quantile(values: List<Double>, fraction: Double): Double {
        val sorted = values.sorted()
        val index = (sorted.size - 1) * fraction
        val lower = index.toInt()
        val upper = (lower + 1).coerceAtMost(sorted.lastIndex)
        return sorted[lower] + (sorted[upper] - sorted[lower]) * (index - lower)
    }

    private val CUTOFFS_HZ = listOf(4.0, 6.0, 9.0)
    private val THRESHOLDS = List(24) { 0.10 * 1.15.pow(it) }

    /** Rotation limits around what the taps themselves showed, loosest first. */
    private val ROTATION_FACTORS = listOf(3.0, 2.0, 1.4, 1.0)
    private const val MINIMUM_ROTATION_LIMIT = 0.35

    /** How far a tap must stand above the resting wrist on at least one sensor. */
    private const val MINIMUM_SEPARATION = 3.0

    private const val MINIMUM_SHARE = 0.55

    /** Where in the usable range the threshold goes: 0 is the most sensitive end. */
    private const val HIGH_SHARE = 0.3
    private const val TINY = 1e-9
}
