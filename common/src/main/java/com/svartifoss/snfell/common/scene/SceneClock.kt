package com.svartifoss.snfell.common.scene

/**
 * The time inside a scene. It runs while the song plays and stands still with it, and what moves
 * comes to rest and starts again within [EASE_MS] instead of at once.
 */
class SceneClock {
    /** Seconds the scene has been moving. */
    var seconds = 0f
        private set

    /** 1 while the song plays and 0 while it is paused. */
    val flow: Float get() = SceneMath.smooth(0f, 1f, moving)

    private var moving = -1f
    private var last = 0L

    /**
     * Moves on to the frame drawn at [nowMs]. [animated] is false where nothing may move to look
     * good, and for a picture, which has no next frame.
     */
    fun advance(nowMs: Long, playing: Boolean, animated: Boolean) {
        val target = if (playing) 1f else 0f
        // While the screen was away nothing moved.
        val passed = (nowMs - last).coerceIn(0L, LONGEST_FRAME_MS).toFloat()
        last = nowMs
        if (moving < 0f || !animated) {
            moving = target
            return
        }
        val step = passed / EASE_MS
        moving = if (playing) minOf(1f, moving + step) else maxOf(0f, moving - step)
        seconds += passed / 1000f * flow
    }

    /** Whether it is on its way from one state to the other. */
    fun isEasing(playing: Boolean): Boolean = moving != if (playing) 1f else 0f

    private companion object {
        const val EASE_MS = 350f
        const val LONGEST_FRAME_MS = 1000L
    }
}
