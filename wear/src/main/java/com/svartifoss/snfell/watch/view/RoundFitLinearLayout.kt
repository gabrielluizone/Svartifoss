package com.svartifoss.snfell.watch.view

import android.content.Context
import android.graphics.Canvas
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.view.ViewTreeObserver
import android.widget.LinearLayout

/**
 * The quick panel's rows, shrunk as they near the top or bottom of a round screen so that their
 * content never runs off the glass - [RoundListFit], applied while drawing. Rows, pills and blocks
 * are fitted; plain text is left alone, and a nested container of this kind fits its own rows.
 */
class RoundFitLinearLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val round = resources.configuration.isScreenRound
    private val location = IntArray(2)
    private val redraw = ViewTreeObserver.OnScrollChangedListener { invalidate() }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        // A scroll moves this view without recording it again.
        viewTreeObserver.addOnScrollChangedListener(redraw)
    }

    override fun onDetachedFromWindow() {
        viewTreeObserver.removeOnScrollChangedListener(redraw)
        super.onDetachedFromWindow()
    }

    override fun drawChild(canvas: Canvas, child: View, drawingTime: Long): Boolean {
        if (!round || child !is ViewGroup || child is RoundFitLinearLayout || child.height <= 0) {
            return super.drawChild(canvas, child, drawingTime)
        }
        val density = resources.displayMetrics.density
        var width = child.width.toFloat()
        var corner = CORNER_DP * density
        if (child is QuickActionsRowLayout) {
            // A row of round buttons is only as wide as they are.
            var start = child.width
            var end = 0
            for (index in 0 until child.childCount) {
                val button = child.getChildAt(index)
                if (button.visibility != VISIBLE) continue
                start = minOf(start, button.left)
                end = maxOf(end, button.right)
            }
            if (end > start) width = (end - start).toFloat()
            corner = child.height / 2f
        }
        child.getLocationInWindow(location)
        val fit = RoundListFit.of(
                location[1].toFloat(), child.height.toFloat(), width, corner,
                rootView.width.toFloat(), RoundListFit.CONTENT_INSET_DP * density)
        if (fit.scale >= 1f && fit.alpha >= 1f) return super.drawChild(canvas, child, drawingTime)

        val checkpoint = if (fit.alpha < 1f) {
            canvas.saveLayerAlpha(
                    child.left.toFloat(), child.top.toFloat(),
                    child.right.toFloat(), child.bottom.toFloat(),
                    (fit.alpha * 255).toInt())
        } else {
            canvas.save()
        }
        canvas.scale(fit.scale, fit.scale,
                child.left + child.width / 2f, child.top + child.height * fit.pivotY)
        val result = super.drawChild(canvas, child, drawingTime)
        canvas.restoreToCount(checkpoint)
        return result
    }

    private companion object {
        const val CORNER_DP = 26f
    }
}
