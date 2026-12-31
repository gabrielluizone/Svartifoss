package com.svartifoss.snfell.view

import android.content.Context
import android.util.AttributeSet
import android.view.View
import android.widget.RelativeLayout
import android.widget.TextView

/**
 * A settings row (pref_item, pref_switch_item) whose icon stands level with the title's letters.
 *
 * The icon used to be pinned to the top of the text block. With a summary under the title that
 * put it about level with the title, but a title alone has a block only one line tall, shorter
 * than the 22dp icon, so the icon hung below the letters: "Open source licenses" looked crooked.
 * Now, after layout, the icon is moved so its middle meets the middle of the title's first line,
 * from the top of its letters to their baseline, with or without a summary, at any font size.
 * Only the icon moves; the row and its text keep their places.
 */
class IconRowLayout @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null
) : RelativeLayout(context, attrs) {

    init {
        // The icon may be moved up into the row's top padding (a title with a description is
        // taller than the icon only by a little), so neither the padding nor the row clips it.
        clipToPadding = false
        clipChildren = false
    }

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val icon = findViewById<View>(android.R.id.icon) ?: return
        val title = findViewById<TextView>(android.R.id.title) ?: return
        icon.translationY = 0f
        if (icon.visibility != View.VISIBLE || title.visibility != View.VISIBLE || icon.height == 0) return
        val lettersTop = title.visibleTop() ?: return
        // Where the middle of the title's first line is, in this row, after the text block has
        // centred itself (CenteredTextBlock moves its text with translationY).
        var middle = (lettersTop + title.baseline) / 2f + title.top + title.translationY
        var parent = title.parent as? View
        while (parent != null && parent !== this) {
            middle += parent.top + parent.translationY
            parent = parent.parent as? View
        }
        if (parent !== this) return
        icon.translationY = middle - (icon.top + icon.height / 2f)
    }
}
