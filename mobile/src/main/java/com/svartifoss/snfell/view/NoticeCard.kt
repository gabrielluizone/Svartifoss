package com.svartifoss.snfell.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Outline
import android.graphics.Paint
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import android.view.ViewOutlineProvider
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R

/** The card of a [Notice], with a line along its lower edge that runs out as the time to undo does. */
class NoticeCard @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val line = Paint()
    private var startedAt = 0L
    private var lasts = 0L

    init {
        val radius = 22 * density
        background = GradientDrawable().apply {
            setColor(ContextCompat.getColor(context, R.color.notice_surface))
            setStroke(density.toInt().coerceAtLeast(1), ContextCompat.getColor(context, R.color.notice_outline))
            cornerRadius = radius
        }
        outlineProvider = object : ViewOutlineProvider() {
            override fun getOutline(view: View, outline: Outline) =
                    outline.setRoundRect(0, 0, view.width, view.height, radius)
        }
        clipToOutline = true
        setWillNotDraw(false)
    }

    /** The line is read off the clock and not animated, so it tells the truth also with the system's
     *  animations off or slowed down. */
    fun countDown(durationMs: Long, color: Int) {
        startedAt = SystemClock.uptimeMillis()
        lasts = durationMs
        line.color = color
        invalidate()
    }

    override fun dispatchDraw(canvas: Canvas) {
        super.dispatchDraw(canvas)
        if (lasts == 0L) return
        val left = 1f - (SystemClock.uptimeMillis() - startedAt) / lasts.toFloat()
        if (left <= 0f) return
        val end = width * left
        val top = height - 3 * density
        if (layoutDirection == LAYOUT_DIRECTION_RTL) canvas.drawRect(width - end, top, width.toFloat(), height.toFloat(), line)
        else canvas.drawRect(0f, top, end, height.toFloat(), line)
        postInvalidateOnAnimation()
    }
}
