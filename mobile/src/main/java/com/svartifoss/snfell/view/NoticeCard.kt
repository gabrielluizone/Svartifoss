package com.svartifoss.snfell.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R

/**
 * The wide pill of a [Notice]. When there is something to undo, a ring around the picture runs out
 * as the time to do it does.
 */
class NoticeCard @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val outline = ContextCompat.getColor(context, R.color.notice_outline)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = RING_WIDTH_DP * density
    }
    private val circle = RectF()
    private var color = 0
    private var startedAt = 0L
    private var lasts = 0L

    init {
        background = GradientDrawable().apply {
            setColor(ContextCompat.getColor(context, R.color.notice_surface))
            setStroke(density.toInt().coerceAtLeast(1), outline)
            // Larger than any notice is tall, so its ends are half circles whatever it says.
            cornerRadius = 500 * density
        }
    }

    /** The ring is read off the clock and not animated, so it tells the truth also with the system's
     *  animations off or slowed down. */
    fun countDown(durationMs: Long, color: Int) {
        startedAt = SystemClock.uptimeMillis()
        lasts = durationMs
        this.color = color
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (lasts == 0L) return
        val picture = findViewById<View>(R.id.notice_icon)
        circle.set(picture.left.toFloat(), picture.top.toFloat(), picture.right.toFloat(), picture.bottom.toFloat())
        val outside = -(RING_GAP_DP + RING_WIDTH_DP / 2) * density
        circle.inset(outside, outside)
        ring.color = outline
        canvas.drawOval(circle, ring)
        val left = 1f - (SystemClock.uptimeMillis() - startedAt) / lasts.toFloat()
        if (left <= 0f) return
        // The gap opens at the top and grows the way a clock turns.
        ring.color = color
        canvas.drawArc(circle, 270f - 360f * left, 360f * left, false, ring)
        postInvalidateOnAnimation()
    }

    private companion object {
        const val RING_WIDTH_DP = 2.5f
        const val RING_GAP_DP = 3f
    }
}
