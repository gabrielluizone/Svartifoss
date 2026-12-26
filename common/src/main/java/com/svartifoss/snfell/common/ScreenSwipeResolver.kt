package com.svartifoss.snfell.common

import android.view.MotionEvent
import kotlin.math.abs
import kotlin.math.sign

enum class ScreenSwipeDirection { UP, DOWN, LEFT }

/**
 * What counts as a swipe on the player, for everything that listens for one: the quadrants, the
 * centre and the bridge over a Compose face.
 *
 * A swipe runs an action without anybody looking, so it has to be meant. Speed alone let a tap that
 * slipped a few pixels change the track, and a speed in pixels asked for a longer movement on one
 * watch than on another. It now takes both a speed and a distance, in dp, along the same axis and in
 * the same direction. To the right there is none: that is the system's way back.
 */
object ScreenSwipeResolver {
    const val MIN_VELOCITY_DP = 200f

    /** An eighth of the smallest watch: more than a tap slips, less than any swipe that was meant. */
    const val MIN_DISTANCE_DP = 24f

    /** The swipe a fling makes, or null. [start] can be missing, and then the speed decides. */
    fun of(
            start: MotionEvent?, end: MotionEvent,
            velocityX: Float, velocityY: Float, density: Float
    ): ScreenSwipeDirection? = resolve(
            movedX = start?.let { (end.x - it.x) / density },
            movedY = start?.let { (end.y - it.y) / density },
            velocityX = velocityX / density,
            velocityY = velocityY / density)

    /** The same in dp. A null distance is one nobody measured. */
    fun resolve(
            movedX: Float?, movedY: Float?, velocityX: Float, velocityY: Float
    ): ScreenSwipeDirection? {
        val sideways = abs(velocityX) > abs(velocityY)
        val velocity = if (sideways) velocityX else velocityY
        val moved = if (sideways) movedX else movedY
        if (abs(velocity) < MIN_VELOCITY_DP) return null
        if (moved != null && moved * sign(velocity) < MIN_DISTANCE_DP) return null
        return when {
            sideways -> ScreenSwipeDirection.LEFT.takeIf { velocity < 0f }
            velocity < 0f -> ScreenSwipeDirection.UP
            else -> ScreenSwipeDirection.DOWN
        }
    }
}
