package com.svartifoss.snfell.common

import kotlin.math.max
import kotlin.math.sqrt

/**
 * Recognises "again" right after a double pinch, so several songs can be skipped in a row.
 *
 * The watch's own detector misses about half of the pinches made one after another. Once it has
 * reported one, the context is known, and any short burst from the fingers on an arm that is
 * otherwise still is enough: one pinch or two. It is never used without that first report.
 *
 * The numbers come from a recording of one wrist (`docs/ticwatch-double-pinch.md`). There, bursts
 * reached 0.4 to 1.1 m/s² over a resting level of 0.01 to 0.05, and an arm being raised or lowered
 * turned at more than 2 rad/s, against at most 0.9 while pinching.
 */
class PinchRepeatDetector {
    private val filter = PinchMotionFilter(CUTOFF_HZ, WARMUP_NANOS)
    private val levels = DoubleArray(LEVELS)
    private val sorted = DoubleArray(LEVELS)
    private var count = 0
    private val turning = DoubleArray(TURNING)
    private var turningCount = 0
    private var quietSamples = 0

    /** When the burst being looked at began; 0 with none. */
    private var burstAt = 0L
    private var lastBurstAt = 0L

    /** True once for each burst, [SETTLE_NANOS] after it began. */
    fun add(sample: PinchMotionSample): Boolean {
        val motion = filter.add(sample)
        if (motion == null) {
            // A hole in the stream, or the first moments. Half a burst must not count.
            burstAt = 0L
            quietSamples = 0
            count = 0
            turningCount = 0
            return false
        }
        val level = motion.acceleration()
        turning[turningCount++ % TURNING] =
                sqrt(sample.gx * sample.gx + sample.gy * sample.gy + sample.gz * sample.gz)
        levels[count++ % LEVELS] = level
        val now = sample.timestampNanos

        if (burstAt != 0L) {
            if (armTurns()) burstAt = 0L
            else if (now - burstAt >= SETTLE_NANOS) {
                burstAt = 0L
                return true
            }
            return false
        }
        val line = max(MIN_LEVEL, OVER_USUAL * usualLevel())
        if (level < line / 2) {
            quietSamples++
        } else if (level >= line) {
            val separate = quietSamples >= QUIET_SAMPLES &&
                    (lastBurstAt == 0L || now - lastBurstAt >= GAP_NANOS)
            quietSamples = 0
            if (separate) {
                lastBurstAt = now
                if (!armTurns()) burstAt = now
            }
        }
        return false
    }

    fun reset() {
        filter.reset()
        burstAt = 0L
        lastBurstAt = 0L
        quietSamples = 0
        count = 0
        turningCount = 0
    }

    private fun armTurns(): Boolean {
        for (i in 0 until minOf(turningCount, TURNING)) if (turning[i] > MAX_TURNING) return true
        return false
    }

    private fun usualLevel(): Double {
        val held = minOf(count, LEVELS)
        levels.copyInto(sorted, 0, 0, held)
        java.util.Arrays.sort(sorted, 0, held)
        return sorted[held / 2]
    }

    companion object {
        /** How long after a pinch the next one still belongs to it. Each one starts it again. */
        const val WINDOW_MS = 2_500L

        /** The watch's own report of a pinch that already ran here comes within this time. */
        const val SAME_PINCH_MS = 900L

        private const val CUTOFF_HZ = 8.0
        private const val WARMUP_NANOS = 150_000_000L

        /** m/s². */
        private const val MIN_LEVEL = 0.15
        private const val OVER_USUAL = 5.0

        /** rad/s. */
        private const val MAX_TURNING = 0.6

        /** The two taps of a double pinch are one burst. */
        private const val GAP_NANOS = 650_000_000L
        private const val SETTLE_NANOS = 250_000_000L
        private const val QUIET_SAMPLES = 4

        /** About a second, and about 0.55 s, at the 52 Hz of the test watch. */
        private const val LEVELS = 52
        private const val TURNING = 28
    }
}
