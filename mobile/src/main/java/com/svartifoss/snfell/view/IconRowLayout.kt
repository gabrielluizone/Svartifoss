package com.svartifoss.snfell.view

import android.content.Context
import android.util.AttributeSet
import android.widget.RelativeLayout

/**
 * A preference row (pref_item, pref_switch_item, pref_item_avatar). [RowIcon] places its icon
 * beside the title after layout, with or without a summary and at any font size. Only the icon
 * moves; the row and its text keep their places. [IconRow] does the same for the other lists.
 */
class IconRowLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : RelativeLayout(context, attrs) {

    init {
        // The icon may be moved up into the row's top padding (a glyph has a margin of its own
        // above it), so neither the padding nor the row clips it.
        clipToPadding = false
        clipChildren = false
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        RowIcon.place(this, findViewById(android.R.id.icon), findViewById(android.R.id.title))
    }
}
