package com.svartifoss.snfell.common

import android.animation.ValueAnimator
import kotlin.math.roundToInt

/** Interpolate resolved colors, including translucent text, without changing the palette source. */
object AlbumColorMotion {
    fun blend(from: Int, to: Int, fraction: Float): Int {
        if (fraction <= 0f || from == to) return from
        if (fraction >= 1f) return to
        fun channel(shift: Int): Int {
            val a = (from ushr shift) and 255
            val b = (to ushr shift) and 255
            return (a + (b - a) * fraction).roundToInt() shl shift
        }
        return channel(24) or channel(16) or channel(8) or channel(0)
    }

    fun blend(from: ColorHarmony.Triad, to: ColorHarmony.Triad, fraction: Float) = ColorHarmony.Triad(
            blend(from.primary, to.primary, fraction),
            blend(from.secondary, to.secondary, fraction),
            blend(from.tertiary, to.tertiary, fraction))
}

/** One short, system-scaled transition per visible player. Owners hold only the displayed colors. */
class AlbumColorTransition {
    private var animator: ValueAnimator? = null

    fun start(draw: (Float) -> Unit) {
        cancel()
        val next = ValueAnimator.ofFloat(0f, 1f)
        next.duration = AlbumArtMotion.DURATION_MS.toLong()
        next.addUpdateListener {
            if (it.animatedFraction >= 1f) animator = null
            draw(it.animatedFraction)
        }
        animator = next
        next.start()
    }

    fun cancel() {
        animator?.cancel()
        animator = null
    }
}
