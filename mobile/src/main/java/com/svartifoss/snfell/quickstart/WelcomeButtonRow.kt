package com.svartifoss.snfell.quickstart

import android.content.Context
import android.util.AttributeSet
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import kotlin.math.ceil

/**
 * The welcome screen's buttons, side by side when every label fits in its half of the width and
 * stacked when one does not ([WelcomeSlideshow.sideBySide]): a narrow phone, a long translation or
 * large text. Each child is a frame holding its button; the gap is the second frame's start margin
 * side by side and its top margin stacked.
 */
class WelcomeButtonRow @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val gap = (10 * resources.displayMetrics.density).toInt()

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val available = MeasureSpec.getSize(widthMeasureSpec) - paddingLeft - paddingRight
        val needed = (0 until childCount).mapNotNull { index ->
            val label = (getChildAt(index) as? ViewGroup)?.getChildAt(0) as? TextView ?: return@mapNotNull null
            ceil(label.paint.measureText(label.text.toString())) + label.totalPaddingLeft + label.totalPaddingRight
        }
        arrange(WelcomeSlideshow.sideBySide(needed, available, gap))
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private fun arrange(sideBySide: Boolean) {
        orientation = if (sideBySide) HORIZONTAL else VERTICAL
        for (index in 0 until childCount) {
            val params = getChildAt(index).layoutParams as LayoutParams
            params.width = if (sideBySide) 0 else LayoutParams.MATCH_PARENT
            params.weight = if (sideBySide) 1f else 0f
            // LinearLayout reads the physical margins during measurement. A start margin
            // resolved before this pass can otherwise survive a change to stacked buttons.
            val space = if (index == 0) 0 else gap
            val rtl = layoutDirection == LAYOUT_DIRECTION_RTL
            params.setMargins(
                    if (sideBySide && !rtl) space else 0,
                    if (sideBySide) 0 else space,
                    if (sideBySide && rtl) space else 0,
                    0)
        }
    }
}
