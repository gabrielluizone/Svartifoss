package com.svartifoss.snfell.watch.input

import com.svartifoss.snfell.common.PinchMotionFilter
import com.svartifoss.snfell.common.PinchMotionSample
import com.svartifoss.snfell.watch.input.PinchCalibrationTimeline.Kind

/**
 * Files the raw samples of a guided calibration under the part they belong to.
 *
 * Raw, because the fit tries several filters and each has to start from what the sensors said.
 * A filter spends its first moments settling, so every part also gets the samples from just before
 * it began; without them the first 400 ms of each attempt would be lost.
 */
internal class PinchRecorder {
    val rest = mutableListOf<PinchMotionSample>()
    val attempts = List(PinchCalibrationTimeline.ATTEMPTS) { mutableListOf<PinchMotionSample>() }
    val movement = mutableListOf<PinchMotionSample>()

    private val recent = ArrayDeque<PinchMotionSample>()

    fun add(step: PinchCalibrationTimeline.Step, sample: PinchMotionSample) {
        val part = when (step.kind) {
            Kind.REST -> rest
            Kind.PINCH -> attempts[step.attempt - 1]
            Kind.MOVE -> movement
            else -> null
        }
        if (part != null) {
            if (part.isEmpty()) part += recent
            part += sample
        }
        recent.addLast(sample)
        while (sample.timestampNanos - recent.first().timestampNanos > LEAD_IN_NANOS) recent.removeFirst()
    }

    companion object {
        const val LEAD_IN_NANOS = PinchMotionFilter.WARMUP_NANOS + 50_000_000L
    }
}
