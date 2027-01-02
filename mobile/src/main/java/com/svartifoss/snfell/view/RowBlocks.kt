package com.svartifoss.snfell.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Shader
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
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.shape.Shapeable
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
            place: Place = Place.PAGE,
            isRow: (View) -> Boolean = { true }
    ): Boolean {
        if (!PhoneTheme.isExpressive(list.context)) return false
        if (list.getTag(R.id.tag_rows_in_blocks) == null) {
            list.setTag(R.id.tag_rows_in_blocks, true)
            list.addItemDecoration(Blocks(list.context, place, isRow))
        }
        return true
    }

    /** What the rows lie on, which says their colour and the room beside them. */
    enum class Place(@ColorRes val rows: Int, @ColorRes val ground: Int?, @DimenRes val start: Int, @DimenRes val end: Int) {
        PAGE(R.color.svtfs_row_block, null, R.dimen.row_block_side, R.dimen.row_block_side),
        /** A list with room beside it already. */
        INSET(R.color.svtfs_row_block, null, R.dimen.nothing, R.dimen.nothing),
        WINDOW(R.color.svtfs_window_row_block, R.color.svtfs_window,
                R.dimen.row_block_window_start, R.dimen.row_block_window_end)
    }

    /** The same for [rows] that are all there at once. Their container keeps the gap. */
    fun group(rows: LinearLayout, isRow: (View) -> Boolean = { true }) {
        if (!PhoneTheme.isExpressive(rows.context)) return
        val look = Look(rows.context, R.color.svtfs_row_block)
        val all = rows.children.toList()
        all.forEachIndexed { at, row ->
            if (isRow(row)) look.give(row, goesOnAbove = all.getOrNull(at - 1)?.let(isRow) == true,
                    goesOnBelow = all.getOrNull(at + 1)?.let(isRow) == true)
        }
    }

    /** For rows that somebody else puts together (EditorBlocks). */
    internal fun look(context: Context) = Look(context, R.color.svtfs_row_block)

    private class Blocks(
            context: Context,
            place: Place,
            private val isRow: (View) -> Boolean
    ) : RecyclerView.ItemDecoration() {
        private val look = Look(context, place.rows)
        private val start = context.resources.getDimensionPixelSize(place.start)
        private val end = context.resources.getDimensionPixelSize(place.end)
        private val gap = context.resources.getDimensionPixelSize(R.dimen.row_block_gap)
        private val fade = context.resources.getDimension(R.dimen.row_block_corner)
        private val ground = place.ground?.let { ContextCompat.getColor(context, it) } ?: PhoneTheme.background(context)
        private val veil = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, fade, ground, ground and 0xFFFFFF, Shader.TileMode.CLAMP)
        }

        /** Whether a kind of item is a row, as learned from the ones seen, so that a row knows its
         *  neighbour before it is on screen. */
        private val kinds = SparseBooleanArray()

        override fun getItemOffsets(out: Rect, view: View, parent: RecyclerView, state: RecyclerView.State) {
            when {
                !isRow(view) -> out.setEmpty()
                parent.layoutDirection == View.LAYOUT_DIRECTION_RTL -> out.set(end, 0, start, gap)
                else -> out.set(start, 0, end, gap)
            }
        }

        /** Nothing but this tells the rows that go out at the top from what is above the list. */
        override fun onDrawOver(canvas: Canvas, parent: RecyclerView, state: RecyclerView.State) {
            // A page of its own making, like the Watch tab's Home, says its own end.
            if (!parent.canScrollVertically(-1) || parent.children.none(isRow)) return
            veil.alpha = (parent.computeVerticalScrollOffset() / fade * 255).toInt().coerceIn(0, 255)
            canvas.drawRect(0f, 0f, parent.width.toFloat(), fade, veil)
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

    private class Given(val corners: Int, val chosen: Boolean, val background: Drawable?)

    internal class Look(context: Context, @ColorRes color: Int) {
        val fill = ContextCompat.getColor(context, color)
        val gap = context.resources.getDimensionPixelSize(R.dimen.row_block_gap)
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
            // These two draw a shape of their own, with their colour and their ripple.
            if (row is MaterialButton || row is MaterialCardView) {
                (row as Shapeable).shapeAppearanceModel = EditorBlocks.corners(top, bottom)
                row.setTag(R.id.tag_row_block, Given(corners, row.isSelected, row.background))
                return
            }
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
