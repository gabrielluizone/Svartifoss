package com.svartifoss.snfell.watch.view

import android.os.SystemClock
import android.view.View
import com.svartifoss.snfell.common.WaveClock
import com.svartifoss.snfell.watch.util.WatchMotion

/**
 * The frames of the wave on [view]: the progress ring, the seek panel's bar and the volume meter
 * each have one. It asks for the next frame only while the wave moves and can be seen, so a view
 * that is paused, hidden or drawn in another style asks for none.
 */
internal class WaveFrames(private val view: View) {

    private val clock = WaveClock()

    /** How far the wave has travelled, in waves. */
    val phase: Float get() = clock.phase

    /** From a straight line (0) to the whole wave (1). */
    val height: Float get() = clock.height

    /** Moves the wave on. For `onDraw`, before the wave is drawn. */
    fun next(playing: Boolean) {
        // A view faded out under a panel is still drawn.
        if (!view.isShown || view.alpha <= .01f) return
        if (clock.advance(playing, WatchMotion.decoration, SystemClock.uptimeMillis())) {
            view.postInvalidateOnAnimation()
        }
    }
}
