package com.svartifoss.snfell.view

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A title and optional summary, centered beside a row's icon or control.
 *
 * Even without font padding, the first line reserves ascent above its capitals and the last
 * line reserves descent below its letters. Center the visible text within the measured block.
 * Only the two outside lines matter, regardless of wrapping or the system font scale.
 */
class CenteredTextBlock @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {
    private val bounds = Rect()

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val first = textEdge(first = true)
        val last = textEdge(first = false)
        // Move only the text. The row, its ripple and the trailing control keep their bounds.
        translationY = if (first != null && last != null) (height - first - last) / 2f else 0f
    }

    private fun textEdge(first: Boolean): Int? {
        val indices = if (first) 0 until childCount else childCount - 1 downTo 0
        for (index in indices) {
            val label = getChildAt(index) as? TextView ?: continue
            if (label.visibility != VISIBLE) continue
            val layout = label.layout ?: continue
            if (layout.lineCount == 0) continue
            val line = if (first) 0 else layout.lineCount - 1
            val start = layout.getLineStart(line)
            val end = layout.getLineVisibleEnd(line)
            if (start >= end) continue
            label.paint.getTextBounds(layout.text.toString(), start, end, bounds)
            if (bounds.isEmpty) continue
            val baseline = label.top + label.baseline +
                    layout.getLineBaseline(line) - layout.getLineBaseline(0)
            return baseline + if (first) bounds.top else bounds.bottom
        }
        return null
    }
}
