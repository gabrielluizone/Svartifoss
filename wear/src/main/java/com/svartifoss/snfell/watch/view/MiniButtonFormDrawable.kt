package com.svartifoss.snfell.watch.view

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import com.svartifoss.snfell.common.MiniButtonForm
import com.svartifoss.snfell.common.glass.addOutline

/** The painted background of a mini button that is no rectangle: a [fill], and a [line] just inside its
 *  edge that is [lineWidth] dp wide. A colour of 0 paints nothing. */
internal class MiniButtonFormDrawable(
        private val form: MiniButtonForm, private val density: Float,
        private val fill: Int, private val line: Int = 0, lineWidth: Float = 0f
) : Drawable() {
    private val edge = Path().apply { addOutline(form.shape) }
    private val lineEdge = Path().apply { addOutline(form.shape, lineWidth / 2f) }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { strokeWidth = lineWidth }

    override fun draw(canvas: Canvas) {
        canvas.save()
        canvas.translate(bounds.left.toFloat(), bounds.top.toFloat())
        canvas.scale(density, density)
        canvas.rotate(form.degrees, form.shape.centerX, form.shape.centerY)
        if (fill != 0) {
            paint.style = Paint.Style.FILL
            paint.color = fill
            canvas.drawPath(edge, paint)
        }
        if (line != 0 && paint.strokeWidth > 0f) {
            paint.style = Paint.Style.STROKE
            paint.color = line
            canvas.drawPath(lineEdge, paint)
        }
        canvas.restore()
    }

    // The row fades as a whole, and its colours are given.
    override fun setAlpha(alpha: Int) = Unit
    override fun setColorFilter(colorFilter: ColorFilter?) = Unit

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
