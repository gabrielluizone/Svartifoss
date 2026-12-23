package com.svartifoss.snfell.view

import android.content.Context
import android.util.AttributeSet
import android.widget.LinearLayout
import android.widget.TextView

/**
 * A title and optional summary, centered beside a row's icon or control.
 *
 * Even without font padding, the first line reserves ascent above its capitals and the last
 * line reserves descent below its letters. Center the visible text within the measured block. A
 * title standing alone is centered by its capitals, as [CenteredLabel] does.
 * Only the two outside lines matter, regardless of wrapping or the system font scale.
 */
class CenteredTextBlock @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val labels = (0 until childCount).mapNotNull { getChildAt(it) as? TextView }
                .filter { it.visibility == VISIBLE && !it.text.isNullOrBlank() }
        val first = labels.firstOrNull()?.let { label -> label.visibleTop()?.plus(label.top) }
        val last = labels.lastOrNull()?.let { label ->
            label.visibleBottom(alone = labels.size == 1)?.plus(label.top)
        }
        // Move only the text. The row, its ripple and the trailing control keep their bounds.
        translationY = if (first != null && last != null) (height - first - last) / 2f else 0f
    }
}
