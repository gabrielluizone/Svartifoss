package com.svartifoss.snfell.common

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Recognises a double pinch while the arm hangs or rests with the screen off, where the watch's
 * own detector reports nothing: two to four short knocks close together, on an arm that was quiet
 * before them, is quiet after them and is not carried about.
 *
 * It reads the accelerometer alone. That sensor can collect its samples while the processor of
 * the watch sleeps, which the gyroscope of the test watch cannot promise. All times therefore come
 * from the samples, which arrive in batches.
 *
 * The numbers come from a recording of one wrist (`docs/ticwatch-double-pinch.md`).
 */
class RestingPinchDetector {
    private val filter = PinchMotionFilter(CUTOFF_HZ, WARMUP_NANOS)

    // About a second at the 52 Hz of the test watch.
    private val times = LongArray(HISTORY)
    private val levels = DoubleArray(HISTORY)
    private val sways = DoubleArray(HISTORY)
    private val sorted = DoubleArray(HISTORY)
    private var count = 0

    /** The squares of the two samples before this one, for a level over three. */
    private var square1 = 0.0
    private var square2 = 0.0

    /** When the first knock of the group being looked at began; 0 with none. */
    private var startedAt = 0L
    private var lastStart = 0L
    private var line = 0.0
    private var mostSway = 0.0

    private var knocks = 0
    private var knockAt = 0L
    private var knockLevel = 0.0
    private var valley = 0.0
    private var levelAfter = 0.0
    private var beforePrevious = 0.0
    private var previous = 0.0
    private var previousAt = 0L

    /** True once for each double pinch, 0.4 s after its last knock. */
    fun add(timestampNanos: Long, x: Double, y: Double, z: Double): Boolean {
        val motion = filter.add(PinchMotionSample(timestampNanos, x, y, z, 0.0, 0.0, 0.0))
        if (motion == null) {
            forget()
            return false
        }
        val square = motion.acceleration().let { it * it }
        val level = sqrt((square + square1 + square2) / 3)
        square2 = square1
        square1 = square

        val slot = count++ % HISTORY
        times[slot] = timestampNanos
        levels[slot] = level
        sways[slot] = motion.sway
        if (startedAt != 0L) return follow(timestampNanos, level, motion.sway)
        if (startsKnocking(timestampNanos, level)) begin(timestampNanos, level)
        return false
    }

    private fun startsKnocking(now: Long, level: Double): Boolean {
        if (count < MIN_HISTORY || level < MIN_LEVEL) return false
        if (lastStart != 0L && now - lastStart <= APART_NANOS) return false
        line = max(MIN_LEVEL, OVER_USUAL * usualLevel())
        if (level < line) return false
        mostSway = 0.0
        // Newest first. The sample just before belongs to the rise of this same knock.
        for (back in 0 until minOf(count, HISTORY)) {
            val i = (count - 1 - back) % HISTORY
            if (now - times[i] > QUIET_NANOS) break
            if (back >= 2 && levels[i] >= line * QUIET_SHARE) return false
            mostSway = max(mostSway, sways[i])
        }
        return true
    }

    private fun begin(now: Long, level: Double) {
        startedAt = now
        lastStart = now
        knocks = 0
        levelAfter = 0.0
        // A sharp knock can be at its highest in its very first sample.
        beforePrevious = 0.0
        valley = level
        previous = level
        previousAt = now
    }

    private fun follow(now: Long, level: Double, sway: Double): Boolean {
        mostSway = max(mostSway, sway)
        if (previousAt - startedAt <= GROUP_NANOS &&
                previous >= beforePrevious && previous > level && previous >= line * KNOCK_SHARE) {
            addKnock(previousAt, previous)
        }
        valley = minOf(valley, level)
        if (knocks > 0 && now - knockAt > RING_NANOS) levelAfter = max(levelAfter, level)
        beforePrevious = previous
        previous = level
        previousAt = now

        if (mostSway >= MAX_SWAY || knocks > MAX_KNOCKS) {
            startedAt = 0L
            return false
        }
        if (knocks >= 2 && now - knockAt >= SETTLE_NANOS && levelAfter < line) {
            startedAt = 0L
            return true
        }
        if (now - startedAt > GROUP_NANOS + SETTLE_NANOS) startedAt = 0L
        return false
    }

    /** A knock that rings has several peaks with no real dip between them, and is one knock. */
    private fun addKnock(at: Long, level: Double) {
        val separate = knocks == 0 || (at - knockAt >= MIN_GAP_NANOS &&
                valley <= VALLEY_SHARE * minOf(knockLevel, level))
        if (separate) knocks++ else if (level <= knockLevel) return
        knockAt = at
        knockLevel = level
        valley = level
        levelAfter = 0.0
    }

    private fun usualLevel(): Double {
        val held = minOf(count, HISTORY)
        levels.copyInto(sorted, 0, 0, held)
        java.util.Arrays.sort(sorted, 0, held)
        return sorted[held / 2]
    }

    private fun forget() {
        count = 0
        square1 = 0.0
        square2 = 0.0
        startedAt = 0L
        lastStart = 0L
    }

    companion object {
        /** How long the watch may keep samples to itself before it wakes to hand them over. */
        const val BATCH_MS = 500L

        /** How long after the music stops a pinch can still start it again. */
        const val AFTER_PAUSE_MS = 5 * 60_000L

        private const val CUTOFF_HZ = 14.0
        private const val WARMUP_NANOS = 150_000_000L
        private const val HISTORY = 52
        private const val MIN_HISTORY = 26

        /** m/s². */
        private const val MIN_LEVEL = 0.15
        private const val MAX_SWAY = 0.4
        private const val OVER_USUAL = 5.0

        private const val QUIET_SHARE = 0.7
        private const val KNOCK_SHARE = 0.8
        private const val VALLEY_SHARE = 0.65
        private const val MAX_KNOCKS = 4

        private const val QUIET_NANOS = 400_000_000L
        private const val GROUP_NANOS = 900_000_000L
        private const val MIN_GAP_NANOS = 120_000_000L
        private const val RING_NANOS = 200_000_000L
        private const val SETTLE_NANOS = 400_000_000L
        private const val APART_NANOS = 1_000_000_000L
    }
}
