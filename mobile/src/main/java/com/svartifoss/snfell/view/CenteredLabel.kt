package com.svartifoss.snfell.view

import android.content.Context
import android.graphics.Rect
import android.util.AttributeSet
import android.widget.TextView
import androidx.appcompat.widget.AppCompatTextView

/**
 * A text beside an icon, centered on the icon by its capitals.
 *
 * A box is centred on the capitals only in fonts whose metrics put it there: the bundled Google
 * Sans does since its correction (licenses/google-sans/MODIFICATIONS.txt), but a text may carry
 * line spacing, or a font the user picked, that leaves its letters off the middle of the box.
 * Use this instead of a TextView for a text that shares a row with an icon, and
 * [CenteredTextBlock] when there is a description under it.
 */
class CenteredLabel @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = android.R.attr.textViewStyle
) : AppCompatTextView(context, attrs, defStyleAttr) {

    override fun onLayout(changed: Boolean, left: Int, top: Int, right: Int, bottom: Int) {
        super.onLayout(changed, left, top, right, bottom)
        val first = visibleTop()
        val last = visibleBottom(alone = true)
        translationY = if (first != null && last != null) (height - first - last) / 2f else 0f
    }
}

/** Where the letters of the first line begin, from the top of this view. */
internal fun TextView.visibleTop(): Int? = edge(line = 0) { it.top }

/**
 * Where the letters of the last line end. [alone] says that nothing else stands above that text:
 * the eye then takes the baseline for its edge, and counting the tail of a "y" or a "p" would lift
 * one row above its neighbours for the letters it happens to contain.
 */
internal fun TextView.visibleBottom(alone: Boolean): Int? {
    val layout = layout ?: return null
    return edge(layout.lineCount - 1) { ink ->
        if (alone && layout.lineCount == 1 && layout.text.any { it.isUpperCase() || it.isLowerCase() }) 0
        else ink.bottom
    }
}

private inline fun TextView.edge(line: Int, side: (Rect) -> Int): Int? {
    val layout = layout ?: return null
    if (line !in 0 until layout.lineCount) return null
    val start = layout.getLineStart(line)
    val end = layout.getLineVisibleEnd(line)
    if (start >= end) return null
    val ink = Rect()
    paint.getTextBounds(layout.text.toString(), start, end, ink)
    if (ink.isEmpty) return null
    return baseline + layout.getLineBaseline(line) - layout.getLineBaseline(0) + side(ink)
}
