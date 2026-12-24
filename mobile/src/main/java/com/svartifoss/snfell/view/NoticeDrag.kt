package com.svartifoss.snfell.view

import kotlin.math.abs
import kotlin.math.sign

/** Whether a notice that was pulled and let go leaves. Pure, pinned by `NoticeDragTest`. */
internal object NoticeDrag {
    private const val FAR_DP = 56f
    private const val FAST_DP_PER_SECOND = 500f

    /**
     * -1 or 1 for the way it leaves along the axis it was pulled on, or 0 when it goes back to its
     * place. It leaves when it was pulled far, or thrown; a throw back the other way brings it home.
     */
    fun leaves(distance: Float, velocity: Float, density: Float): Int {
        val fast = abs(velocity) >= FAST_DP_PER_SECOND * density
        if (fast) return if (sign(velocity) == sign(distance)) sign(distance).toInt() else 0
        return if (abs(distance) >= FAR_DP * density) sign(distance).toInt() else 0
    }

    /** How solid it still looks when it was pulled [distance] of the [reach] it takes to be gone. */
    fun alpha(distance: Float, reach: Float): Float =
            if (reach <= 0f) 1f else (1f - abs(distance) / reach).coerceIn(0f, 1f)
}
