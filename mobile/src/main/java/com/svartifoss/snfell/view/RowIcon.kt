package com.svartifoss.snfell.view

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.graphics.drawable.VectorDrawable
import android.util.LruCache
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.core.view.children
import androidx.core.view.isVisible
import kotlin.math.ceil

/**
 * Where the icon of a row stands beside its title, in every list of the phone ([IconRowLayout]
 * and [IconRow]): what is drawn never rises above the title.
 *
 * Where the text goes on below the title's first line, a drawing taller than the letters starts
 * where they start and goes down beside the rest, as the portraits of the Credits do. Centred on
 * that line instead, it stuck out above the title. Where that line is all there is, the drawing is
 * centred on it: hung from the top of the letters it would pass below them with nothing beside it,
 * which is how "Open source licenses" once looked crooked. A drawing shorter than the letters, like
 * the link's, is centred on the line in both cases.
 */
internal object RowIcon {

    /** The top of a drawing [height] tall beside a line whose letters go from [lettersTop] to
     *  [baseline], when more text stands below that line ([goesOn]) and when none does. */
    fun top(lettersTop: Float, baseline: Float, height: Float, goesOn: Boolean): Float =
            if (goesOn && height > baseline - lettersTop) lettersTop
            else (lettersTop + baseline - height) / 2f

    /** Moves [icon] beside [title], both somewhere inside [row], once the row has been laid out. */
    fun place(row: ViewGroup, icon: View?, title: TextView?) {
        icon?.translationY = if (icon == null || title == null) 0f else shift(row, icon, title)
    }

    private fun shift(row: ViewGroup, icon: View, title: TextView): Float {
        if (!icon.isVisible || !title.isVisible || icon.height == 0) return 0f
        val lettersTop = title.visibleTop() ?: return 0f
        val titleTop = title.topIn(row) ?: return 0f
        val iconTop = (icon.topIn(row) ?: return 0f) - icon.translationY
        val drawing = drawingOf(icon)
        val wanted = top(titleTop + lettersTop, titleTop + title.baseline, drawing.height.toFloat(), goesOn(title))
        // A whole pixel, or the edges of the glyph are smeared over two; and the lower one of the
        // two it falls between, or a hair of it would stand above the title.
        return ceil(wanted - iconTop - drawing.top)
    }

    /** Whether anything stands below the first line of [title], in the block that holds it. */
    private fun goesOn(title: TextView): Boolean {
        if (title.lineCount > 1) return true
        val block = title.parent as? ViewGroup ?: return false
        return block.children.dropWhile { it !== title }.drop(1)
                .any { it.isVisible && !(it is TextView && it.text.isNullOrBlank()) }
    }

    /** The top of this view in [row], with what moved it and its parents after layout. */
    private fun View.topIn(row: ViewGroup): Float? {
        var top = y
        var above = parent as? View
        while (above != null && above !== row) {
            top += above.y
            above = above.parent as? View
        }
        return if (above === row) top else null
    }

    /** The part of a view's height that is drawn on. */
    private class Drawing(val top: Int, val height: Int)

    private data class Key(val drawable: Drawable.ConstantState, val width: Int, val height: Int, val padding: Int)

    private val measured = LruCache<Key, Drawing>(64)

    /**
     * What is seen of [icon]. Each glyph leaves a margin of its own inside its square, so the square
     * says little about where the glyph starts. A view with a background is seen to its edges.
     */
    private fun drawingOf(icon: View): Drawing {
        val whole = Drawing(0, icon.height)
        val drawable = (icon as? ImageView)?.drawable
        if (drawable == null || icon.background != null) return whole
        // Only glyphs are remembered: the state of an app's icon or of a cover would keep its bitmap.
        val key = (drawable as? VectorDrawable)?.constantState
                ?.let { Key(it, icon.width, icon.height, icon.paddingTop) }
        if (key != null) measured.get(key)?.let { return it }
        val drawing = measure(icon) ?: whole
        if (key != null) measured.put(key, drawing)
        return drawing
    }

    private fun measure(icon: View): Drawing? {
        val width = icon.width
        val height = icon.height
        if (width <= 0) return null
        val picture = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        // A bitmap kept in graphics memory cannot be drawn here. It is a photo, which fills its box.
        if (runCatching { icon.draw(Canvas(picture)) }.isFailure) return null
        val pixels = IntArray(width * height)
        picture.getPixels(pixels, 0, width, 0, 0, width, height)
        picture.recycle()
        val strongest = IntArray(height) { y -> (0 until width).maxOf { x -> Color.alpha(pixels[y * width + x]) } }
        // A quarter of the strongest row: the faintest edge of a curve is not seen as its start.
        val seen = (strongest.maxOrNull() ?: 0) / 4
        if (seen == 0) return null
        val first = strongest.indexOfFirst { it > seen }
        return Drawing(first, strongest.indexOfLast { it > seen } + 1 - first)
    }
}
