package com.svartifoss.snfell.watch.view

import android.content.Context
import android.view.MotionEvent
import android.view.ViewConfiguration
import kotlin.math.abs

/**
 * What becomes of a touch that lands on the always-on screen.
 *
 * From Wear OS 5 on, the system wakes the watch and hands the same touch to the app, which at that
 * moment is still drawing its always-on screen (see `WearPlatform.deliversWakingTouch`). Nothing
 * told the player so, and it read the touch as an ordinary one: a tap to see the time paused the
 * music, and a sleeve brushing the dark screen could skip a track.
 *
 * The whole touch is kept back here, from the finger landing to the finger leaving, because the
 * always-on screen ends somewhere in the middle of it and the rest would reach a control the finger
 * never aimed at. A short, still touch is reported as [Verdict.TAP], and the screen decides whether
 * that tap counts (`MiscPreferences.WEAR_AOD_TOUCH`). Everything else only wakes the watch.
 *
 * The rules are pure apart from the event codes, so they can be tested without a watch.
 */
internal class AmbientTouch(private val slopPx: Float, private val tapMs: Long) {

    enum class Verdict {
        /** An ordinary touch: the screen handles it as always. */
        PASS,

        /** Part of a touch that belongs to the always-on screen. Nothing else may see it. */
        SWALLOW,

        /** The end of a tap on the always-on screen, which nothing else may see either. */
        TAP
    }

    private var claimed = false
    private var stillATap = false
    private var downX = 0f
    private var downY = 0f

    /**
     * [ambient] is the screen's own flag and [leftAmbientAt] when it last turned false, on the
     * clock of [downTime]. Waking takes a moment and the two messages race: a finger that was
     * already down when the screen came back is the finger that brought it back.
     */
    fun onEvent(
            action: Int,
            x: Float,
            y: Float,
            downTime: Long,
            eventTime: Long,
            ambient: Boolean,
            leftAmbientAt: Long
    ): Verdict {
        if (action == MotionEvent.ACTION_DOWN) {
            claimed = ambient || downTime <= leftAmbientAt
            stillATap = claimed
            downX = x
            downY = y
        }
        if (!claimed) return Verdict.PASS

        when (action) {
            MotionEvent.ACTION_MOVE ->
                if (abs(x - downX) > slopPx || abs(y - downY) > slopPx) stillATap = false
            MotionEvent.ACTION_POINTER_DOWN -> stillATap = false
            MotionEvent.ACTION_CANCEL -> claimed = false
            MotionEvent.ACTION_UP -> {
                claimed = false
                if (stillATap && eventTime - downTime <= tapMs) return Verdict.TAP
            }
        }
        return Verdict.SWALLOW
    }

    companion object {
        fun forScreen(context: Context) = AmbientTouch(
                ViewConfiguration.get(context).scaledTouchSlop.toFloat(),
                ViewConfiguration.getLongPressTimeout().toLong())
    }
}
