package com.svartifoss.snfell.watch.input

import kotlin.math.abs
import kotlin.math.sign

/**
 * Turns the crown's movement into steps of the volume.
 *
 * A bezel reports one event for each click. A smooth crown reports its movement in many small
 * pieces, so those are added up: a short way is enough for the first step, which makes the crown
 * answer at once, and each further one takes the same way again, which makes a longer turn worth
 * more than a short one.
 */
internal class CrownVolumeSteps {
    private var travel = 0f
    private var direction = 0
    private var lastTurnMs = Long.MIN_VALUE

    /**
     * How many steps an event of [delta] adds, down when negative. [sensitivity] is the setting as
     * a fraction and [deadzone] the movement that is too small to be meant, in the unit of [delta].
     */
    fun turned(delta: Float, sensitivity: Float, deadzone: Float, timeMs: Long, clicks: Boolean): Int {
        if (!delta.isFinite() || delta == 0f || sensitivity <= 0f) return 0
        if (clicks) return delta.sign.toInt()

        if (lastTurnMs == Long.MIN_VALUE || timeMs - lastTurnMs > REST_MS) {
            travel = 0f
            direction = 0
        }
        lastTurnMs = timeMs
        // What was left over from turning the other way says nothing about this one.
        if (travel * delta < 0f) travel = 0f
        travel += delta

        val step = STEP_TRAVEL / sensitivity
        var steps = 0
        if (travel.sign.toInt() != direction) {
            val first = maxOf(step * FIRST_STEP, deadzone)
            if (abs(travel) < first) return 0
            direction = travel.sign.toInt()
            travel -= direction * first
            steps = direction
        }
        val further = (travel / step).toInt()
        travel -= further * step
        return steps + further
    }

    private companion object {
        /** At the default sensitivity of 0.4 a step takes 48 px, the distance that Google's own
         *  media controls ask of a smooth crown: about 19 degrees on the TicWatch Pro 5. */
        const val STEP_TRAVEL = 48f * 0.4f

        /** The part of that way after which the first step is taken. */
        const val FIRST_STEP = 0.25f

        /** A crown that has not moved for this long starts again with a first step. */
        const val REST_MS = 200L
    }
}
