package com.svartifoss.snfell.view.watchface

import android.content.Context
import android.content.res.Configuration
import android.graphics.Canvas
import android.graphics.ColorFilter
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.drawable.Drawable
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import androidx.annotation.ColorInt
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.Lobes
import com.svartifoss.snfell.view.settings.PhoneTheme
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What the watch stands on in the Watch tab of the Material Expressive design: the shape of the play
 * button of the watch's own Expressive theme, in a quiet colour of the wallpaper. The other design
 * has the watch on the page.
 */
internal object WatchStage {
    /** How much wider than the preview it is. The watch ends a little inside the preview. */
    private const val REACH = 1.24f

    /** The same on a phone on its side, where the height is short and the watch needs it more. */
    private const val REACH_ON_SIDE = 1.16f

    /** How far it may go, in dp, into the empty room above the words under it. */
    private const val INTO_CAPTION_DP = 8

    /** How much more room than the watch the two need together. */
    fun spread(context: Context): Float = when {
        !PhoneTheme.isExpressive(context) -> 1f
        isOnSide(context) -> REACH_ON_SIDE
        else -> REACH
    }

    /** What is left of [height] for the two on a phone on its side, above [caption] and [note]. The
     *  room of the note is kept while it does not show, or the watch would change size with it. */
    fun roomOnSide(height: Int, padding: Int, caption: TextView, note: TextView): Int =
            height - padding - max(caption.minHeight, caption.lineHeight) -
                    (note.layoutParams as ViewGroup.MarginLayoutParams).topMargin - note.lineHeight +
                    intoCaption(caption.context)

    /** Draws it behind the middle of [stage], around a watch [size] pixels wide. It goes past the
     *  edges of [stage], which has the room around it: in its layout (watch_stage_top and
     *  watch_stage_gap), or given here on a phone on its side. */
    fun fit(stage: View, size: Int) {
        val context = stage.context
        if (!PhoneTheme.isExpressive(context)) return
        val shape = stage.background as? Shape
                ?: Shape(ContextCompat.getColor(context, R.color.svtfs_stage)).also { stage.background = it }
        shape.width = size * spread(context)
        if (!isOnSide(context)) return
        val past = ((shape.width - size) / 2).roundToInt()
        val params = stage.layoutParams as ViewGroup.MarginLayoutParams
        val below = max(0, past - intoCaption(context))
        if (params.topMargin == past && params.bottomMargin == below) return
        params.topMargin = past
        params.bottomMargin = below
        stage.layoutParams = params
    }

    private fun intoCaption(context: Context) =
            (INTO_CAPTION_DP * context.resources.displayMetrics.density).roundToInt()

    private fun isOnSide(context: Context) =
            context.resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE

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
