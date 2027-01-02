package com.svartifoss.snfell.view

import android.content.res.ColorStateList
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.CompoundButton
import android.widget.HorizontalScrollView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.children
import androidx.core.view.isVisible
import androidx.core.view.marginTop
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePaddingRelative
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.google.android.material.card.MaterialCardView
import com.google.android.material.chip.ChipGroup
import com.google.android.material.shape.ShapeAppearanceModel
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * The editors of the Watch tab (Player, Colors, Text, ...) in the Material Expressive design.
 *
 * In the first design each subject is a card that holds its heading and its controls. Here the
 * heading stands on the page and every control is a row of a block, as on a page of Settings. The
 * layouts are the same for both: this takes the cards apart after the editor has given its controls
 * their values and colours, and again each time it does. In the first design it does nothing.
 */
internal object EditorBlocks {

    fun dress(page: View) {
        if (page !is ViewGroup || !PhoneTheme.isExpressive(page.context)) return
        val side = page.resources.getDimensionPixelSize(R.dimen.row_block_side)
        page.updatePaddingRelative(start = side, end = side)
        dressChildren(page)
    }

    private fun dressChildren(group: ViewGroup) {
        for (child in group.children) when (child) {
            is MaterialCardView -> openCard(child)
            is HorizontalScrollView -> (child.getChildAt(0) as? MaterialButtonToggleGroup)
                    ?.children?.filterIsInstance<MaterialButton>()?.forEach(ExpressiveParts::choice)
            is LinearLayout -> dressChildren(child)
        }
    }

    private fun openCard(card: MaterialCardView) {
        val body = card.getChildAt(0) as? LinearLayout ?: return
        val dp = card.resources.displayMetrics.density
        card.setCardBackgroundColor(0)
        card.strokeWidth = 0
        card.radius = 0f
        body.setPadding(0, 0, 0, 0)
        val heading = body.getChildAt(0).takeIf { it.isHeading() }
        // One with a button beside it has the button's own room above and below.
        val words = heading is TextView || (heading as? ViewGroup)?.children.orEmpty().all { it is TextView }
        heading?.updatePaddingRelative(
                start = (16 * dp).toInt(),
                top = (if (words) 12 * dp else 0f).toInt(),
                end = (if (words) 16 * dp else 4 * dp).toInt(),
                bottom = (if (words) 10 * dp else 2 * dp).toInt())
        val look = RowBlocks.look(card.context)
        val rows = body.children.filter { it !== heading }.flatMap { it.rows() }.toList()
        rows.forEach { dressRow(it, look.fill) }
        arrange(rows, look)
        // A control comes and goes with the value of another, and then its neighbours are others.
        if (body.getTag(R.id.tag_rows_in_blocks) == null) {
            body.setTag(R.id.tag_rows_in_blocks, true)
            val now = { body.children.filter { it !== heading }.flatMap { it.rows() }.toList() }
            val showing = { now().map { it.isVisible } }
            var arranged = showing()
            body.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
                if (showing() != arranged) body.post {
                    arranged = showing()
                    arrange(now(), look)
                }
            }
        }
    }

    /** A heading is a text that is no button, alone or with something at its end. */
    private fun View.isHeading(): Boolean = when (this) {
        is Button -> false
        is TextView -> true
        is LinearLayout -> orientation == LinearLayout.HORIZONTAL && getChildAt(0).let { it is TextView && it !is Button }
        else -> false
    }

    /** What is a row by itself, or the rows of a list inside the card. */
    private fun View.rows(): Sequence<View> =
            if (this is LinearLayout && orientation == LinearLayout.VERTICAL && background == null) {
                // The lines between the rows are not needed: a hair of the page does it.
                showDividers = LinearLayout.SHOW_DIVIDER_NONE
                if (marginTop != 0) updateLayoutParams<ViewGroup.MarginLayoutParams> { topMargin = 0 }
                children
            } else sequenceOf(this)

    /** A note under the rows, or buttons that do something to all of them, are on the page. */
    private fun View.isLoose(): Boolean =
            (this is TextView && this !is Button) || findViewById<View>(R.id.background_editor_add_button) != null

    private fun dressRow(row: View, fill: Int) {
        val dp = row.resources.displayMetrics.density
        fun px(value: Int) = (value * dp).toInt()
        row.updateLayoutParams<ViewGroup.MarginLayoutParams> {
            marginStart = 0
            marginEnd = 0
            bottomMargin = 0
        }
        when {
            row.isLoose() -> {
                if (row is TextView) row.updatePaddingRelative(start = px(16), end = px(16))
                else (row as ViewGroup).children.filterIsInstance<MaterialButton>().forEach(ExpressiveParts::tonal)
            }
            row is MaterialButton -> {
                row.strokeWidth = 0
                row.backgroundTintList = ColorStateList.valueOf(fill)
            }
            row is MaterialCardView -> {
                row.strokeWidth = 0
                row.setCardBackgroundColor(fill)
            }
            row is CompoundButton -> row.updatePaddingRelative(start = px(16), end = px(16))
            row is ChipGroup -> row.updatePaddingRelative(start = px(12), top = px(4), end = px(12), bottom = px(4))
            row is HorizontalScrollView -> {
                row.updatePaddingRelative(start = px(12), end = px(12))
                (row.getChildAt(0) as? ViewGroup)?.children?.filterIsInstance<MaterialButton>()?.forEach { button ->
                    if (button.isCheckable) ExpressiveParts.choiceByState(button, onCard = true)
                    else ExpressiveParts.tonal(button)
                    // A square one has room for its mark only.
                    if (button.layoutParams.width > 0) button.setPaddingRelative(0, 0, 0, 0)
                }
            }
            // Two halves of one control, or a layer with its arrows: one row.
            row is LinearLayout -> row.children.filterIsInstance<MaterialButton>().forEach { button ->
                button.strokeWidth = 0
                button.backgroundTintList = ColorStateList.valueOf(0)
            }
        }
    }

    private fun arrange(rows: List<View>, look: RowBlocks.Look) {
        val shown = rows.filter { it.isVisible }
        shown.forEachIndexed { at, row ->
            val above = shown.getOrNull(at - 1)
            val loose = row.isLoose()
            val goesOn = above != null && !loose && !above.isLoose()
            val top = when {
                above == null -> 0
                goesOn -> look.gap
                else -> look.gap * 5
            }
            val params = row.layoutParams as ViewGroup.MarginLayoutParams
            if (params.topMargin != top) {
                params.topMargin = top
                row.layoutParams = params
            }
            if (!loose) look.give(row, goesOnAbove = goesOn,
                    goesOnBelow = shown.getOrNull(at + 1)?.isLoose() == false)
        }
    }

    /** The corners of a row that draws its own shape. */
    fun corners(top: Float, bottom: Float): ShapeAppearanceModel = ShapeAppearanceModel.builder()
            .setTopLeftCornerSize(top).setTopRightCornerSize(top)
            .setBottomLeftCornerSize(bottom).setBottomRightCornerSize(bottom)
            .build()
}
