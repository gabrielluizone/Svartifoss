package com.svartifoss.snfell.watch.input

import com.svartifoss.snfell.common.PinchMotionSample
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PinchRecorderTest {
    @Test
    fun `each part starts a little before its step, so the filter has settled by then`() {
        val recorder = PinchRecorder()
        for (ms in 0L until PinchCalibrationTimeline.TOTAL_MS step 20) {
            recorder.add(PinchCalibrationTimeline.stepAt(ms),
                    PinchMotionSample(1 + ms * 1_000_000, 0.0, 0.0, 9.81, 0.0, 0.0, 0.0))
        }
        fun check(part: List<PinchMotionSample>, startMs: Long, lengthMs: Long) {
            val first = (part.first().timestampNanos - 1) / 1_000_000
            val last = (part.last().timestampNanos - 1) / 1_000_000
            assertTrue("$first", first in startMs - 460..startMs - 400)
            assertEquals(startMs + lengthMs - 20, last)
            assertTrue(part.zipWithNext().all { (a, b) -> b.timestampNanos > a.timestampNanos })
        }
        var start = PinchCalibrationTimeline.COUNTDOWN_MS
        check(recorder.rest, start, PinchCalibrationTimeline.REST_MS)
        start += PinchCalibrationTimeline.REST_MS
        recorder.attempts.forEach {
            check(it, start, PinchCalibrationTimeline.PINCH_MS)
            start += PinchCalibrationTimeline.PINCH_MS + PinchCalibrationTimeline.WAIT_MS
        }
        start += PinchCalibrationTimeline.PREPARE_MOVE_MS
        check(recorder.movement, start, PinchCalibrationTimeline.MOVE_MS)
    }
}
