package com.svartifoss.snfell.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.view.ViewGroup
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible

/**
 * A list row made of an icon, a title with or without a description, and whatever ends the row.
 * The icon is the first child; the title is the first visible text after it. [RowIcon] places the
 * icon beside the title, and everything else keeps its place.
 */
class IconRow @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : LinearLayout(context, attrs) {

    init {
        clipToPadding = false
        clipChildren = false
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        RowIcon.place(this, getChildAt(0), children.drop(1).firstNotNullOfOrNull { it.firstText() })
    }

    private fun View.firstText(): TextView? = when {
        !isVisible -> null
        this is TextView -> this
        this is ViewGroup -> children.firstNotNullOfOrNull { it.firstText() }
        else -> null
    }
}
