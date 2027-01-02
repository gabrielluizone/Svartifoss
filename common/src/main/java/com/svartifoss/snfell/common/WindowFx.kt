package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Paint
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

/**
 * What [ExpressiveWindows] draws on a plain canvas, for the lists and for Views alike. What it
 * looks like is decided in [ScrollBarShape]. It takes the paint it should use and leaves it clean.
 */
object WindowFx {

    /**
     * [shape], once laid out, on a round screen whose middle is at [cx], [cy]. [ink] is what can be
     * read on the ground there; the track is a shade of it. [mirrored] puts the bar on the left,
     * for a language written from the right.
     */
    fun scrollBar(
            canvas: Canvas,
            shape: ScrollBarShape,
            cx: Float,
            cy: Float,
            dp: Float,
            ink: Int,
            alpha: Float,
            mirrored: Boolean,
            paint: Paint
    ) {
        if (alpha <= 0f) return
        val radius = shape.radius * dp
        val weight = shape.weight * dp
        paint.shader = null
        paint.pathEffect = null
        for (piece in 0 until ScrollBarShape.PIECES) {
            val share = shape.share[piece]
            if (share <= 0f) continue
            val strength = alpha * share * if (piece == ScrollBarShape.THUMB) {
                ScrollBarShape.THUMB_ALPHA
            } else {
                ScrollBarShape.TRACK_ALPHA
            }
            paint.color = ink and 0xFFFFFF or ((strength * 255f).roundToInt().coerceIn(0, 255) shl 24)
            val sweep = shape.sweep[piece]
            val from = if (mirrored) 180f - shape.start[piece] - sweep else shape.start[piece]
            if (sweep <= 0f) {
                paint.style = Paint.Style.FILL
                val angle = Math.toRadians(from.toDouble())
                canvas.drawCircle(cx + radius * cos(angle).toFloat(), cy + radius * sin(angle).toFloat(),
                        weight / 2f * share, paint)
            } else {
                paint.style = Paint.Style.STROKE
                paint.strokeCap = Paint.Cap.ROUND
                paint.strokeWidth = weight
                canvas.drawArc(cx - radius, cy - radius, cx + radius, cy + radius, from, sweep,
                        false, paint)
            }
        }
        paint.style = Paint.Style.FILL
        paint.strokeCap = Paint.Cap.BUTT
    }
}
