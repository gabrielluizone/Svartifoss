package com.svartifoss.snfell.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.Rect
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.RippleDrawable
import android.util.SparseBooleanArray
import android.view.View
import android.widget.LinearLayout
import androidx.annotation.ColorRes
import androidx.annotation.DimenRes
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * The Material Expressive design's lists: rows that follow one another make one block, each a shape
 * of its own with a hair of the page between them, and the outer corners of the block are the round
 * ones. The other design leaves its rows on the page, so there [group] does nothing.
 *
 * What a row is stays with its list: a header between two rows ends one block and starts another.
 */
object RowBlocks {

    /** Groups the rows of [list], the children for which [isRow] is true. Returns whether it did. */
    fun group(
            list: RecyclerView,
            @ColorRes color: Int = R.color.svtfs_row_block,
            @DimenRes side: Int = R.dimen.row_block_side,
            isRow: (View) -> Boolean = { true }
    ): Boolean {
        if (!PhoneTheme.isExpressive(list.context)) return false
        if (list.getTag(R.id.tag_rows_in_blocks) == null) {
            list.setTag(R.id.tag_rows_in_blocks, true)
            list.addItemDecoration(Blocks(list.context, color, side, isRow))
        }
        return true
    }

    /** The same for [rows] that are all there at once. Their container keeps the gap. */
    fun group(rows: LinearLayout) {
        if (!PhoneTheme.isExpressive(rows.context)) return
        val look = Look(rows.context, R.color.svtfs_row_block)
        rows.children.forEachIndexed { at, row ->
            look.give(row, goesOnAbove = at > 0, goesOnBelow = at < rows.childCount - 1)
        }
    }

    private class Blocks(
            context: Context,
            @ColorRes color: Int,
            @DimenRes side: Int,
            private val isRow: (View) -> Boolean
    ) : RecyclerView.ItemDecoration() {
        private val look = Look(context, color)
        private val side = context.resources.getDimensionPixelSize(side)
        private val gap = context.resources.getDimensionPixelSize(R.dimen.row_block_gap)

        /** Whether a kind of item is a row, as learned from the ones seen, so that a row knows its
         *  neighbour before it is on screen. */
        private val kinds = SparseBooleanArray()

        override fun getItemOffsets(out: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            if (isRow(view)) out.set(side, 0, side, gap) else out.setEmpty()
        }

        /** Done each time the list is drawn, because a row that is bound again gets back the
         *  background it was inflated with, and its neighbours may be others by then. */
        override fun onDraw(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            val adapter = parent.adapter ?: return
            parent.children.forEach { kinds.put(parent.getChildViewHolder(it).itemViewType, isRow(it)) }
            fun goesOn(position: Int) = position in 0 until adapter.itemCount &&
                    kinds.get(adapter.getItemViewType(position), true)
            for (child in parent.children) {
                val at = parent.getChildAdapterPosition(child)
                if (at == RecyclerView.NO_POSITION || !isRow(child)) continue
                look.give(child, goesOn(at - 1), goesOn(at + 1))
            }
        }
    }

    private class Given(val corners: Int, val chosen: Boolean, val background: Drawable)

    private class Look(context: Context, @ColorRes color: Int) {
        private val fill = ContextCompat.getColor(context, color)
        private val chosenFill = ContextCompat.getColor(context, R.color.svtfs_tonal)
        private val ripple = ColorStateList.valueOf(ContextCompat.getColor(context, R.color.svtfs_ripple))
        private val round = context.resources.getDimension(R.dimen.row_block_corner)
        private val tight = context.resources.getDimension(R.dimen.row_block_inner_corner)

        fun give(row: View, goesOnAbove: Boolean, goesOnBelow: Boolean) {
            val corners = (if (goesOnAbove) 1 else 0) + (if (goesOnBelow) 2 else 0)
            val given = row.getTag(R.id.tag_row_block) as? Given
            if (given != null && given.corners == corners && given.chosen == row.isSelected &&
                    row.background === given.background) return

            val top = if (goesOnAbove) tight else round
            val bottom = if (goesOnBelow) tight else round
            val shape = GradientDrawable().apply {
                setColor(if (row.isSelected) chosenFill else fill)
                cornerRadii = floatArrayOf(top, top, top, top, bottom, bottom, bottom, bottom)
            }
            // Without a mask the ripple stays inside the shape.
            row.background = RippleDrawable(ripple, shape, null)
            row.setTag(R.id.tag_row_block, Given(corners, row.isSelected, row.background))
        }
    }
}
