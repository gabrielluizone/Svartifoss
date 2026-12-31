package com.svartifoss.snfell.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.util.AttributeSet
import android.view.MotionEvent
import android.view.VelocityTracker
import android.view.View
import android.view.ViewConfiguration
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R
import kotlin.math.abs

/**
 * The wide pill of a [Notice]. When there is something to undo, a ring around the picture runs out
 * as the time to do it does.
 */
class NoticeCard @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val density = resources.displayMetrics.density
    private val outline = ContextCompat.getColor(context, R.color.svtfs_outline)
    private val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
        strokeWidth = RING_WIDTH_DP * density
    }
    private val circle = RectF()

    /** Told how far a finger has pulled the notice, and then how it was let go. */
    interface DragListener {
        fun onDragStart()
        fun onDrag(dx: Float, dy: Float)
        fun onDragEnd(dx: Float, dy: Float, velocityX: Float, velocityY: Float)
    }

    var dragListener: DragListener? = null

    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var velocity: VelocityTracker? = null
    private var downX = 0f
    private var downY = 0f
    private var dragging = false
    private var sideways = false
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

    // Read on the screen and not in the card, because the card moves under the finger.
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean = follow(event)

    override fun onTouchEvent(event: MotionEvent): Boolean {
        val was = dragging
        // A finger that dragged is not a tap, so the click never hears about it.
        if (follow(event) || was) return true
        return super.onTouchEvent(event)
    }

    /** True while the finger is pulling the notice. */
    private fun follow(event: MotionEvent): Boolean {
        if (event.actionMasked == MotionEvent.ACTION_DOWN) {
            downX = event.rawX
            downY = event.rawY
            dragging = false
            velocity?.recycle()
            velocity = VelocityTracker.obtain()
        }
        val dx = event.rawX - downX
        val dy = event.rawY - downY
        // The tracker reads the event's own coordinates, which move with the card.
        velocity?.let {
            val still = MotionEvent.obtain(event)
            still.setLocation(event.rawX, event.rawY)
            it.addMovement(still)
            still.recycle()
        }
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE -> {
                if (!dragging && maxOf(abs(dx), abs(dy)) > slop) {
                    dragging = true
                    sideways = abs(dx) >= abs(dy)
                    // The button under the finger lets go, or it would still be pressed.
                    cancelPendingInputEvents()
                    isPressed = false
                    dragListener?.onDragStart()
                }
                if (dragging) dragListener?.onDrag(if (sideways) dx else 0f, if (sideways) 0f else dy)
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val tracker = velocity
                velocity = null
                if (dragging) {
                    dragging = false
                    tracker?.computeCurrentVelocity(1000)
                    val cancelled = event.actionMasked == MotionEvent.ACTION_CANCEL
                    dragListener?.onDragEnd(
                            if (sideways && !cancelled) dx else 0f, if (sideways || cancelled) 0f else dy,
                            if (sideways && !cancelled) tracker?.xVelocity ?: 0f else 0f,
                            if (sideways || cancelled) 0f else tracker?.yVelocity ?: 0f)
                }
                tracker?.recycle()
            }
        }
        return dragging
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
