package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import kotlin.math.min

/**
 * A line drawn all along the glass, a little inside its edge: Leather's seam, Paper's margin.
 *
 * Every ground is painted into a square, whatever the watch is, and its corners are off the glass of
 * a round one. A frame that follows the square is then four loose strokes with nothing between them,
 * so on a round watch the line is a circle. This is the one place that is decided, for the watch
 * and the phone's miniature.
 */
object GlassEdge {

    /** Strokes the line [inset] from the edge of [bounds], turning its corners by [corner] where the
     *  watch has any. */
    fun draw(canvas: Canvas, bounds: RectF, inset: Float, corner: Float, round: Boolean, paint: Paint) {
        if (round) {
            val radius = min(bounds.width(), bounds.height()) / 2f - inset
            canvas.drawCircle(bounds.centerX(), bounds.centerY(), radius, paint)
        } else {
            canvas.drawRoundRect(bounds.left + inset, bounds.top + inset,
                    bounds.right - inset, bounds.bottom - inset, corner, corner, paint)
        }
    }
}
