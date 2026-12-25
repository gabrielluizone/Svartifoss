package com.svartifoss.snfell.watch.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.LinearLayout
import android.widget.ScrollView

/**
 * The quick panel's rows on [ListCurve], so that this View list scrolls like the Compose ones.
 *
 * Every visible child is a row. A container of this same kind only groups rows: the outermost one
 * places them all, because each row moves in by what the rows before it lost. The curve is set as
 * view properties and not while drawing, so that a touch lands on the row the eye sees.
 */
class CurvedListLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    private val rows = ArrayList<View>()
    private val tops = ArrayList<Float>()

    init {
        // A row may move a little past the group it belongs to.
        clipChildren = false
        clipToPadding = false
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        placeRows()
    }

    /** Puts every row where the curve wants it. The scroll host calls this as it scrolls. */
    fun placeRows() {
        val host = parent as? ScrollView ?: return
        rows.clear()
        tops.clear()
        collect(this, (top - host.scrollY).toFloat())
        val heights = FloatArray(rows.size) { rows[it].height.toFloat() }
        ListCurve.layOut(tops.toFloatArray(), heights, host.height.toFloat())
                .forEachIndexed { index, place ->
                    val row = rows[index]
                    row.pivotX = row.width / 2f
                    row.pivotY = 0f
                    row.scaleX = place.scale
                    row.scaleY = place.scale
                    row.translationY = place.top - tops[index]
                    row.alpha = place.alpha
                }
    }

    private fun collect(group: CurvedListLayout, groupTop: Float) {
        for (index in 0 until group.childCount) {
            val child = group.getChildAt(index)
            if (child.visibility != VISIBLE || child.height <= 0) continue
            val top = groupTop + child.top
            if (child is CurvedListLayout) {
                collect(child, top)
            } else {
                rows += child
                tops += top
            }
        }
    }
}
