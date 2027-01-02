package com.svartifoss.snfell.view.watchface

import android.content.Context
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.Lobes
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * What the watch stands on in the Watch tab of the Material Expressive design: the shape of the play
 * button of the watch's own Expressive theme, in a quiet colour of the wallpaper. The other design
 * has the watch on the page.
 */
internal object WatchStage {
    /** How much wider than the preview it is. The watch ends a little inside the preview. */
    private const val REACH = 1.24f

    /** How much more room than the watch the two need together. */
    fun spread(context: Context): Float = if (PhoneTheme.isExpressive(context)) REACH else 1f

    /** Draws it behind the middle of [stage], around a watch [size] pixels wide. It goes past the
     *  edges of [stage], whose layout leaves the room (watch_stage_top and watch_stage_gap). */
    fun fit(stage: View, size: Int) {
        if (!PhoneTheme.isExpressive(stage.context)) return
        val shape = stage.background as? Shape
                ?: Shape(ContextCompat.getColor(stage.context, R.color.svtfs_stage)).also { stage.background = it }
        shape.width = size * REACH
    }

    private class Shape(@ColorInt color: Int) : Drawable() {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { this.color = color }
        private val outline = Path()

        var width = 0f
            set(value) {
                if (field == value) return
                field = value
                trace()
                invalidateSelf()
            }

        private fun trace() {
            val half = width / 2f
            val points = Lobes.outline(-half, -half, half, half)
            outline.rewind()
            outline.moveTo(points[0], points[1])
            for (at in 2 until points.size step 2) outline.lineTo(points[at], points[at + 1])
            outline.close()
        }

        override fun draw(canvas: Canvas) {
            val saved = canvas.save()
            canvas.translate(bounds.exactCenterX(), bounds.exactCenterY())
            canvas.drawPath(outline, paint)
            canvas.restoreToCount(saved)
        }

        override fun setAlpha(alpha: Int) {
            paint.alpha = alpha
        }

        override fun setColorFilter(filter: ColorFilter?) {
            paint.colorFilter = filter
        }

        @Deprecated("Deprecated in Java")
        override fun getOpacity(): Int = PixelFormat.TRANSLUCENT
    }
}
