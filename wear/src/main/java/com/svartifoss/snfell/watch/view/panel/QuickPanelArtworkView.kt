package com.svartifoss.snfell.watch.view.panel

import android.content.Context
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.widget.ImageView
import com.svartifoss.snfell.common.CoverCorners
import com.svartifoss.snfell.common.CoverShapePaths
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.MoonShadow

/** Clips both a thumbnail and its optional backing to the queue's cover shape. */
class QuickPanelArtworkView @JvmOverloads constructor(
        context: Context, attrs: AttributeSet? = null
) : ImageView(context, attrs) {
    private val box = RectF()
    private var cut: Path? = null
    private val moon by lazy(LazyThreadSafetyMode.NONE) { MoonShadow() }

    var corners: CoverCorners? = null
        set(value) {
            if (field == value) return
            field = value
            cut = null
            invalidate()
        }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        super.onSizeChanged(w, h, oldw, oldh)
        box.set(0f, 0f, w.toFloat(), h.toFloat())
        cut = null
    }

    override fun draw(canvas: Canvas) {
        val shape = corners ?: return super.draw(canvas)
        val path = cut ?: CoverShapePaths.path(shape, box).also { cut = it }
        val saved = canvas.save()
        canvas.clipPath(path)
        super.draw(canvas)
        if (shape.moon && background == null) moon.draw(canvas, box, MoonPhase.RESTING)
        canvas.restoreToCount(saved)
    }
}
