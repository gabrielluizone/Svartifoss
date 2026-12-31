package com.svartifoss.snfell.view.notifications

import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.PixelFormat
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.drawable.Drawable

/** What the bell says before it is opened. */
enum class BellMark {
    NONE,

    /** An announcement nobody has looked at yet. */
    NEW,

    /** The app cannot work until something is granted, so this one outranks news. */
    NEEDS_YOU;

    companion object {
        fun of(accessGranted: Boolean, hasUnread: Boolean): BellMark = when {
            !accessGranted -> NEEDS_YOU
            hasUnread -> NEW
            else -> NONE
        }
    }
}

/**
 * The toolbar's bell with its mark: a dot for news, a larger one with an exclamation point for
 * something the app needs. Told apart by shape and not by colour, since both wear the accent, which
 * is whatever the user or the cover made it.
 *
 * The mark is cut out of the bell and not laid over it, so a gap separates them on any page colour.
 */
class BellDrawable(
        private val bell: Drawable,
        private val mark: BellMark,
        markColor: Int,
        inkColor: Int
) : Drawable() {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = markColor }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = inkColor
        strokeCap = Paint.Cap.ROUND
    }
    private val clear = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
    }

    override fun draw(canvas: Canvas) {
        if (mark == BellMark.NONE) {
            bell.draw(canvas)
            return
        }
        // The glyph is drawn on a grid of 24.
        val unit = bounds.width() / 24f
        val x = bounds.left + 17.5f * unit
        val y = bounds.top + 6.5f * unit
        val radius = (if (mark == BellMark.NEEDS_YOU) 5.5f else 3.75f) * unit

        val layer = canvas.saveLayer(bounds.left.toFloat(), bounds.top.toFloat(),
                bounds.right.toFloat(), bounds.bottom.toFloat(), null)
        bell.draw(canvas)
        canvas.drawCircle(x, y, radius + 1.5f * unit, clear)
        canvas.restoreToCount(layer)

        canvas.drawCircle(x, y, radius, fill)
        if (mark == BellMark.NEEDS_YOU) {
            ink.strokeWidth = 1.5f * unit
            canvas.drawLine(x, y - 2.75f * unit, x, y + 0.25f * unit, ink)
            canvas.drawCircle(x, y + 2.75f * unit, 0.9f * unit, ink)
        }
    }

    override fun onBoundsChange(bounds: Rect) {
        bell.bounds = bounds
    }

    override fun getIntrinsicWidth(): Int = bell.intrinsicWidth
    override fun getIntrinsicHeight(): Int = bell.intrinsicHeight

    override fun setAlpha(alpha: Int) {
        bell.alpha = alpha
        fill.alpha = alpha
        ink.alpha = alpha
        invalidateSelf()
    }

    override fun setColorFilter(colorFilter: ColorFilter?) {
        bell.colorFilter = colorFilter
        invalidateSelf()
    }

    @Deprecated("Deprecated in Java", ReplaceWith("PixelFormat.TRANSLUCENT", "android.graphics.PixelFormat"))
    override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
}
