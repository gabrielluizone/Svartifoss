package com.svartifoss.snfell.view.buttonconfig

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.util.AttributeSet
import android.view.View
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP

/** A way of pressing, drawn: one dot for a press, two for a double one, a bar for one that is held. */
class GestureMarkView @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : View(context, attrs) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)

    var gesture = 0
        set(value) {
            field = value
            invalidate()
        }

    fun setColor(color: Int) {
        paint.color = color
        invalidate()
    }

    override fun onDraw(canvas: Canvas) {
        val x = width / 2f
        val y = height / 2f
        val radius = width * RADIUS
        when (gesture) {
            GESTURE_DOUBLE_TAP -> {
                canvas.drawCircle(x - radius * 1.35f, y, radius, paint)
                canvas.drawCircle(x + radius * 1.35f, y, radius, paint)
            }
            GESTURE_LONG_TAP ->
                canvas.drawRoundRect(x - radius * 2.7f, y - radius, x + radius * 2.7f, y + radius,
                        radius, radius, paint)
            else -> canvas.drawCircle(x, y, radius, paint)
        }
    }

    private companion object {
        const val RADIUS = .17f
    }
}
