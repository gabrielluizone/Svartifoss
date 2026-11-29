package com.svartifoss.snfell.view.settings

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.drawable.Drawable
import kotlin.math.min

/**
 * A colour treatment's three colours as one disc, the way Android's own wallpaper-colour options
 * show a palette: the top half is the main colour, the bottom quarters the two companions -
 * secondary on the left, tertiary on the right.
 *
 * The main colour gets half the disc because it is the one most of the watch paints; three equal
 * dots, the shape this replaced, gave a companion that appears on a couple of surfaces the same
 * weight as the colour that appears on all of them. A treatment whose slots are one colour (Normal
 * with its palette off, every treatment with the palette off) reads as a plain disc, which is what
 * it is.
 *
 * [outline] is drawn around the disc so a pale colour on the light dialog, or a dark one on the
 * dark one, still has an edge.
 */
internal class TreatmentSwatchDrawable(
        private val primary: Int,
        private val secondary: Int,
        private val tertiary: Int,
        private val outline: Int,
        private val outlineWidthPx: Float
) : Drawable() {

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val oval = RectF()

    override fun draw(canvas: Canvas) {
        val bounds = bounds
        val size = min(bounds.width(), bounds.height()).toFloat()
        if (size <= 0f) return
        val radius = size / 2f - outlineWidthPx / 2f
        val cx = bounds.exactCenterX()
        val cy = bounds.exactCenterY()
        oval.set(cx - radius, cy - radius, cx + radius, cy + radius)

        paint.style = Paint.Style.FILL
        // Angles run clockwise from three o'clock: 180..360 is the top half.
        paint.color = primary
        canvas.drawArc(oval, 180f, 180f, true, paint)
        paint.color = secondary
        canvas.drawArc(oval, 90f, 90f, true, paint)
        paint.color = tertiary
        canvas.drawArc(oval, 0f, 90f, true, paint)

        if (outlineWidthPx > 0f) {
            paint.style = Paint.Style.STROKE
            paint.strokeWidth = outlineWidthPx
            paint.color = outline
            canvas.drawOval(oval, paint)
        }
    }

    override fun setAlpha(alpha: Int) {
        paint.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        paint.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java")
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
