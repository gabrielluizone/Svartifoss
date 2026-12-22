package com.svartifoss.snfell.common

import java.util.Locale
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/** One reading of both motion sensors, in m/s² and rad/s. */
data class PinchMotionSample(
        val timestampNanos: Long,
        val ax: Double, val ay: Double, val az: Double,
        val gx: Double, val gy: Double, val gz: Double
) {
    internal fun isValid(): Boolean = timestampNanos > 0L && ax.isFinite() && ay.isFinite() &&
            az.isFinite() && gx.isFinite() && gy.isFinite() && gz.isFinite()
}

/** A unit vector on the watch: the line along which one wrist's taps push it. */
data class PinchDirection(val x: Double, val y: Double, val z: Double) {
    internal fun isValid(): Boolean = length(x, y, z).let { it.isFinite() && it in 0.99..1.01 }
}

/**
 * What a guided calibration learned about one wrist, for [ExperimentalPinchDetector].
 *
 * Version 1 held a peak and a rotation limit for a detector that no longer exists. Nothing in it
 * can be converted, so it reads back as no calibration, and [isOutdated] lets the phone say that
 * a new one is needed instead of that there never was one.
 */
data class PinchCalibration(
        /** Everything slower than this is treated as the arm, not the fingers. */
        val cutoffHz: Double,
        /** Size of this wrist's own tap on each sensor: a tap scores about 1. */
        val accelScale: Double,
        val gyroScale: Double,
        /** 0..1, how much of the score comes from the accelerometer. */
        val accelWeight: Double,
        /** The score a tap has to reach at 100% sensitivity. */
        val threshold: Double,
        /** Sustained turning, in rad/s, above which a pulse is the arm. */
        val rotationLimit: Double,
        /** The score of the resting wrist. */
        val noise: Double,
        /** Null when the taps had no clear direction; the plain magnitude is used then. */
        val accelDirection: PinchDirection?,
        val gyroDirection: PinchDirection?
) {
    fun encode(): String {
        require(isValid()) { "Invalid pinch calibration" }
        fun number(value: Double) = "%.6g".format(Locale.ROOT, value)
        fun direction(value: PinchDirection?) = if (value == null) "" else
                "${number(value.x)},${number(value.y)},${number(value.z)}"
        return (listOf(cutoffHz, accelScale, gyroScale, accelWeight, threshold, rotationLimit, noise)
                .map(::number) + direction(accelDirection) + direction(gyroDirection))
                .joinToString(";", prefix = "$VERSION;")
    }

    internal fun isValid(): Boolean {
        fun positive(value: Double) = value.isFinite() && value > 0.0
        return positive(cutoffHz) && positive(accelScale) && positive(gyroScale) &&
                accelWeight.isFinite() && accelWeight in 0.0..1.0 && positive(threshold) &&
                positive(rotationLimit) && noise.isFinite() && noise >= 0.0 &&
                accelDirection?.isValid() != false && gyroDirection?.isValid() != false
    }

    /** Squared score of one filtered sample, 1 being this wrist's own tap. */
    internal fun squaredScore(motion: PinchMotion): Double {
        val u = motion.acceleration(accelDirection) / accelScale
        val v = motion.turning(gyroDirection) / gyroScale
        return accelWeight * u * u + (1 - accelWeight) * v * v
    }

    companion object {
        private const val VERSION = "2"
        private const val MAX_LENGTH = 200

        fun decode(value: String?): PinchCalibration? {
            if (value == null || value.length > MAX_LENGTH) return null
            val fields = value.split(';')
            if (fields.size != 10 || fields[0] != VERSION) return null
            val numbers = fields.subList(1, 8).map { it.toDoubleOrNull() ?: return null }
            val directions = fields.subList(8, 10).map { text ->
                if (text.isEmpty()) return@map null
                val axes = text.split(',').map { it.toDoubleOrNull() ?: return null }
                if (axes.size != 3) return null
                PinchDirection(axes[0], axes[1], axes[2])
            }
            return PinchCalibration(numbers[0], numbers[1], numbers[2], numbers[3], numbers[4],
                    numbers[5], numbers[6], directions[0], directions[1]).takeIf { it.isValid() }
        }

        /** A calibration saved for the first version of the detector. */
        fun isOutdated(value: String?): Boolean = value != null && value.startsWith("1;")
    }
}

data class PinchDetectorSettings(
        val sensitivityPercent: Int = 100,
        val maxPinchGapMs: Int = 800,
        val cooldownMs: Int = 1000
) {
    fun normalized(): PinchDetectorSettings = copy(
            sensitivityPercent = sensitivityPercent.coerceIn(50, 200),
            maxPinchGapMs = maxPinchGapMs.coerceIn(250, 1500),
            cooldownMs = cooldownMs.coerceIn(250, 3000)
    )
}

/** One sample with the slow movement taken out, and how much of that there was. */
class PinchMotion internal constructor(
        val timestampNanos: Long,
        internal val ax: Double, internal val ay: Double, internal val az: Double,
        internal val gx: Double, internal val gy: Double, internal val gz: Double,
        /** Turning that has lasted a while, in rad/s. */
        val rotation: Double,
        /** How much the arm is being carried about, in m/s². */
        val sway: Double
) {
    fun acceleration(along: PinchDirection? = null): Double =
            if (along == null) length(ax, ay, az) else abs(ax * along.x + ay * along.y + az * along.z)

    fun turning(along: PinchDirection? = null): Double =
            if (along == null) length(gx, gy, gz) else abs(gx * along.x + gy * along.y + gz * along.z)
}

/**
 * Takes the arm out of the motion signal and leaves the short knocks.
 *
 * Two high-pass stages per axis, on both sensors. The first version had a single stage at
 * 1.3 Hz, which let ordinary arm movement through almost whole. Coefficients come from the real
 * time between samples; asking a sensor for a rate is not the same as getting it.
 */
class PinchMotionFilter(cutoffHz: Double, private val warmupNanos: Long = WARMUP_NANOS) {
    private val tau = 1.0 / (2 * PI * cutoffHz)
    private val previous = DoubleArray(6)
    private val stage1 = DoubleArray(6)
    private val stage2 = DoubleArray(6)
    private val fast = DoubleArray(3)
    private val slow = DoubleArray(3)
    private val raw = DoubleArray(6)
    private var rotation = 0.0
    private var sway = 0.0
    private var firstTimestamp = 0L
    private var lastTimestamp = 0L

    /** Null for a sample that cannot be judged yet: the first moments, or after a break. */
    fun add(sample: PinchMotionSample): PinchMotion? {
        if (!sample.isValid() || (lastTimestamp != 0L && sample.timestampNanos <= lastTimestamp)) {
            reset()
            return null
        }
        raw[0] = sample.ax; raw[1] = sample.ay; raw[2] = sample.az
        raw[3] = sample.gx; raw[4] = sample.gy; raw[5] = sample.gz
        if (lastTimestamp == 0L || sample.timestampNanos - lastTimestamp > MAX_SAMPLE_GAP_NANOS) {
            reset()
            firstTimestamp = sample.timestampNanos
            lastTimestamp = sample.timestampNanos
            raw.copyInto(previous)
            for (axis in 0..2) {
                fast[axis] = raw[axis]
                slow[axis] = raw[axis]
            }
            return null
        }

        val dt = (sample.timestampNanos - lastTimestamp) / 1e9
        lastTimestamp = sample.timestampNanos
        val keep = tau / (tau + dt)
        for (axis in raw.indices) {
            val before = stage1[axis]
            stage1[axis] = keep * (before + raw[axis] - previous[axis])
            stage2[axis] = keep * (stage2[axis] + stage1[axis] - before)
            previous[axis] = raw[axis]
        }
        rotation += dt / (ROTATION_SECONDS + dt) * (length(raw[3], raw[4], raw[5]) - rotation)
        for (axis in 0..2) {
            fast[axis] += dt / (SWAY_FAST_SECONDS + dt) * (raw[axis] - fast[axis])
            slow[axis] += dt / (SWAY_SLOW_SECONDS + dt) * (raw[axis] - slow[axis])
        }
        val band = length(fast[0] - slow[0], fast[1] - slow[1], fast[2] - slow[2])
        sway += dt / (SWAY_HOLD_SECONDS + dt) * (band - sway)

        if (sample.timestampNanos - firstTimestamp < warmupNanos) return null
        return PinchMotion(sample.timestampNanos, stage2[0], stage2[1], stage2[2],
                stage2[3], stage2[4], stage2[5], rotation, sway)
    }

    fun reset() {
        firstTimestamp = 0L
        lastTimestamp = 0L
        listOf(previous, stage1, stage2, fast, slow).forEach { it.fill(0.0) }
        rotation = 0.0
        sway = 0.0
    }

    companion object {
        /** For showing the signal before a calibration has chosen a cut-off. */
        const val PREVIEW_CUTOFF_HZ = 6.0

        /** How long the filter needs before its output means anything. */
        const val WARMUP_NANOS = 400_000_000L

        private const val ROTATION_SECONDS = 0.15
        private const val SWAY_FAST_SECONDS = 0.08
        private const val SWAY_SLOW_SECONDS = 0.8
        private const val SWAY_HOLD_SECONDS = 0.4
    }
}

/**
 * Whether an experimental detection may run an action, given when the wearer last touched the
 * screen, pressed a button or turned the crown.
 *
 * The detector reads the wrist's motion, and a finger tapping the watch face shakes the wrist the
 * same way a pinch does - a double tap on the player, which opens the quick actions, is two sharp
 * pulses a fifth of a second apart, which is exactly a double pinch. Without this, opening the
 * quick panel could also play or pause. The firmware detectors are not gated: they classify the
 * gesture themselves, and a touch is not what they report.
 */
object PinchInteractionGuard {
    /** Long enough to cover a double tap and the button press that follows it. */
    const val QUIET_AFTER_INTERACTION_MS = 800L

    fun allows(nowMs: Long, lastInteractionMs: Long?): Boolean =
            lastInteractionMs == null || nowMs - lastInteractionMs >= QUIET_AFTER_INTERACTION_MS
}

/** The score smoothed over about 60 ms, so one tap that rings stays one pulse. */
internal class PinchEnvelope {
    private val recent = DoubleArray(SAMPLES)
    private var count = 0

    fun add(squaredScore: Double): Double {
        recent[count++ % SAMPLES] = squaredScore
        val filled = min(count, SAMPLES)
        var sum = 0.0
        for (i in 0 until filled) sum += recent[i]
        return sqrt(sum / filled)
    }

    fun reset() {
        count = 0
    }

    private companion object {
        const val SAMPLES = 3
    }
}

/** The usual level of the last second, leaving out the newest moments: a pulse must stand out. */
internal class PinchBackground {
    private val previous = DoubleArray(WINDOW + LAG)
    private val sorted = DoubleArray(WINDOW)
    private var count = 0

    /** The background for the sample [envelope], which then joins the history. */
    fun before(envelope: Double): Double {
        val held = min(count, previous.size)
        val used = held - LAG
        var result = 0.0
        if (used >= MINIMUM) {
            for (i in 0 until used) sorted[i] = previous[(count - held + i) % previous.size]
            java.util.Arrays.sort(sorted, 0, used)
            result = if (used % 2 == 1) sorted[used / 2]
                    else (sorted[used / 2 - 1] + sorted[used / 2]) / 2
        }
        previous[count++ % previous.size] = envelope
        return result
    }

    fun reset() {
        count = 0
    }

    private companion object {
        const val WINDOW = 44
        const val LAG = 8
        const val MINIMUM = 8
    }
}

/**
 * Finds an isolated pair of similar pulses in the score.
 *
 * "Isolated" is what tells a double pinch from a hand that is doing something: nothing comparable
 * may happen shortly before the first pulse or shortly after the second. The wait after the second
 * is why a detection arrives 150 to 350 ms late.
 */
internal class PinchPairFinder(threshold: Double, noise: Double, settings: PinchDetectorSettings) {
    /** The level a pulse has to reach over a quiet background. */
    val trigger = max(NOISE_GUARD * noise, threshold / (settings.sensitivityPercent / 100.0))
    private val maxGap = settings.maxPinchGapMs * 1_000_000L
    private val cooldown = settings.cooldownMs * 1_000_000L

    private class Pulse(val index: Long, val start: Long, var peak: Double, val line: Double)

    private val times = LongArray(HISTORY)
    private val levels = DoubleArray(HISTORY)
    private var count = 0L

    private var current: Pulse? = null
    private var currentValid = false
    private var first: Pulse? = null
    private var pendingAt = 0L
    private var pendingFloor = 0.0
    private var lastDetection = 0L

    fun add(time: Long, level: Double, background: Double, armMoving: Boolean): Boolean {
        val index = count
        times[(index % HISTORY).toInt()] = time
        levels[(index % HISTORY).toInt()] = level
        count++

        val line = max(trigger, BACKGROUND_FACTOR * background)
        val pulse = current
        if (pendingAt != 0L && pulse == null && level >= pendingFloor) {
            pendingAt = 0L
            first = null
        }
        if (pulse != null) {
            pulse.peak = max(pulse.peak, level)
            if (armMoving || time - pulse.start > MAX_PULSE_NANOS) currentValid = false
            if (level <= max(pulse.line * START_FRACTION * RELEASE_FRACTION,
                            RELEASE_OF_PEAK * pulse.peak)) {
                current = null
                finish(pulse, time)
            }
        } else if (level >= line * START_FRACTION) {
            current = Pulse(index, time, level, line)
            currentValid = !armMoving
        } else if (first?.let { time - it.start > maxGap } == true) {
            first = null
        }
        if (pendingAt != 0L && current == null && time >= pendingAt) {
            pendingAt = 0L
            first = null
            lastDetection = time
            return true
        }
        return false
    }

    private fun finish(pulse: Pulse, end: Long) {
        val earlier = first
        if (!currentValid) {
            first = null
            pendingAt = 0L
            return
        }
        if (earlier == null) {
            first = pulse
            return
        }
        val gap = pulse.start - earlier.start
        if (gap < MIN_PINCH_GAP_NANOS) {
            // Ringing: a tap makes the sensor swing back over the line. Same tap.
            earlier.peak = max(earlier.peak, pulse.peak)
            return
        }
        if (gap <= maxGap) {
            val weaker = min(pulse.peak, earlier.peak)
            val line = max(earlier.line, pulse.line)
            val floor = max(ACTIVITY_FRACTION * weaker, ACTIVITY_OF_LINE * line)
            val quiet = max(MIN_QUIET_NANOS, (ISOLATION * gap).toLong())
            // The pair as a whole has to reach the line: one tap may fall a little short of it
            // when the other makes up for it.
            if (max(pulse.peak, earlier.peak) <= MAX_PEAK_RATIO * weaker &&
                    sqrt(pulse.peak * earlier.peak) >= line &&
                    quietBefore(earlier, quiet, floor) &&
                    (lastDetection == 0L || earlier.start - lastDetection >= cooldown)) {
                pendingAt = end + min(MAX_CONFIRMATION_NANOS, quiet)
                pendingFloor = floor
                first = null
                return
            }
        }
        first = pulse
    }

    private fun quietBefore(pulse: Pulse, need: Long, floor: Double): Boolean {
        var index = pulse.index - 1
        val oldest = max(0L, count - HISTORY)
        while (index >= oldest) {
            val slot = (index % HISTORY).toInt()
            val before = pulse.start - times[slot]
            if (before > need) return true
            // The last 30 ms are the pulse's own rise.
            if (before >= RISE_NANOS && levels[slot] >= floor) return false
            index--
        }
        return true
    }

    fun reset() {
        count = 0L
        current = null
        first = null
        pendingAt = 0L
        lastDetection = 0L
    }

    companion object {
        /** A pulse counts from three quarters of the line; the pair is judged as a whole. */
        const val START_FRACTION = 0.75
        const val RELEASE_FRACTION = 0.5
        const val NOISE_GUARD = 2.0
        const val MIN_PINCH_GAP_NANOS = 120_000_000L

        private const val RELEASE_OF_PEAK = 0.4
        private const val BACKGROUND_FACTOR = 2.2
        private const val MAX_PULSE_NANOS = 260_000_000L
        private const val MAX_PEAK_RATIO = 4.0
        private const val ACTIVITY_FRACTION = 0.5
        private const val ACTIVITY_OF_LINE = 0.8
        private const val ISOLATION = 1.25
        private const val MIN_QUIET_NANOS = 150_000_000L
        private const val MAX_CONFIRMATION_NANOS = 350_000_000L
        private const val RISE_NANOS = 30_000_000L

        /** Several seconds at any rate these sensors deliver. */
        private const val HISTORY = 1024
    }
}

/** Walking, or an arm carried about: nothing that happens then is taken for a pinch. */
internal const val PINCH_SWAY_LIMIT = 0.5

/**
 * The calibrated detector: a double pinch as two short knocks of the size this wrist's own taps
 * have, close together and with quiet around them.
 *
 * It gives up on purpose while the arm is carried about. In simulation, recognising some pinches
 * there cost several false ones a minute while walking. Everything known about its accuracy comes
 * from simulated wrists (`docs/ticwatch-double-pinch.md`); it cannot tell a pinch from another
 * movement with the same shape.
 */
class ExperimentalPinchDetector(
        private val calibration: PinchCalibration,
        settings: PinchDetectorSettings
) {
    private val valid = calibration.isValid()
    private val filter = PinchMotionFilter(if (valid) calibration.cutoffHz
            else PinchMotionFilter.PREVIEW_CUTOFF_HZ)
    private val envelope = PinchEnvelope()
    private val background = PinchBackground()
    private val pairs = PinchPairFinder(calibration.threshold, calibration.noise, settings.normalized())

    /** The score a tap has to reach, for drawing it against [level]. */
    val triggerThreshold: Double get() = pairs.trigger

    /** The latest score, and the latest sustained rotation. */
    var level = 0.0
        private set
    var rotation = 0.0
        private set

    fun add(sample: PinchMotionSample): Boolean {
        if (!valid) return false
        val motion = filter.add(sample)
        if (motion == null) {
            // Warming up or restarted after a break: half a pair from before it means nothing.
            reset()
            return false
        }
        level = envelope.add(calibration.squaredScore(motion))
        rotation = motion.rotation
        return pairs.add(motion.timestampNanos, level, background.before(level),
                motion.rotation > calibration.rotationLimit || motion.sway > PINCH_SWAY_LIMIT)
    }

    /** Forgets a partial gesture. The filter keeps running, so detection resumes at once. */
    fun reset() {
        envelope.reset()
        background.reset()
        pairs.reset()
        level = 0.0
    }
}

internal const val MAX_SAMPLE_GAP_NANOS = 250_000_000L

internal fun length(x: Double, y: Double, z: Double) = sqrt(x * x + y * y + z * z)
