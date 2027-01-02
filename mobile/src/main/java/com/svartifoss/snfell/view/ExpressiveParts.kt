package com.svartifoss.snfell.view

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.drawable.Drawable
import android.graphics.drawable.GradientDrawable
import androidx.core.content.ContextCompat
import com.google.android.material.button.MaterialButton
import com.google.android.material.chip.Chip
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * The colours of the parts that a screen paints itself, in the Material Expressive design. A screen
 * that gives a chip or a button its colours calls these after it: what is chosen has the same colour
 * here as in a strip of tabs or a list, and nothing has an outline. In the first design they do
 * nothing, and the screen's own colours stay.
 */
internal object ExpressiveParts {

    /** One of several joined buttons, of which one is [chosen]. [onCard] when they lie on a card. */
    fun choice(button: MaterialButton, chosen: Boolean, onCard: Boolean = false) {
        val context = button.context
        if (!PhoneTheme.isExpressive(context)) return
        button.strokeWidth = 0
        button.backgroundTintList = list(context, if (chosen) R.color.svtfs_strong else rest(onCard))
        button.setTextColor(ContextCompat.getColor(context, if (chosen) R.color.svtfs_on_strong else R.color.svtfs_text_secondary))
    }

    /** The same for a button that says by itself whether it is chosen. */
    fun choice(button: MaterialButton) = choiceByState(button, onCard = false)

    fun choiceByState(button: MaterialButton, onCard: Boolean) {
        val context = button.context
        if (!PhoneTheme.isExpressive(context)) return
        button.strokeWidth = 0
        button.backgroundTintList = chosenOr(context, R.color.svtfs_strong, rest(onCard))
        button.setTextColor(chosenOr(context, R.color.svtfs_on_strong, R.color.svtfs_text_secondary))
    }

    /** A filter or an option. */
    fun chip(chip: Chip, chosen: Boolean, onCard: Boolean = false) {
        val context = chip.context
        if (!PhoneTheme.isExpressive(context)) return
        val ink = list(context, if (chosen) R.color.svtfs_on_tonal else R.color.svtfs_text_secondary)
        chip.chipStrokeWidth = 0f
        chip.chipBackgroundColor = list(context, if (chosen) R.color.svtfs_tonal else rest(onCard))
        chip.setTextColor(ink)
        chip.chipIconTint = ink
        // The two colours are close to each other in some palettes, so a mark says it too.
        if (chip.isCheckable) {
            chip.setCheckedIconResource(R.drawable.ic_check)
            // Shown first: a chip gives no colour to a mark that it does not show.
            chip.isCheckedIconVisible = true
            chip.checkedIconTint = ink
        } else if (chosen && chip.chipIcon == null) {
            // One that is made anew for each choice, and takes the mark as its own.
            chip.setChipIconResource(R.drawable.ic_check)
            chip.chipIconTint = ink
            chip.isChipIconVisible = true
        }
    }

    /** A button that is not the main one of its screen. */
    fun tonal(button: MaterialButton) {
        val context = button.context
        if (!PhoneTheme.isExpressive(context)) return
        button.strokeWidth = 0
        button.backgroundTintList = enabledOr(context, R.color.svtfs_tonal, R.color.svtfs_tab_rest)
        val ink = enabledOr(context, R.color.svtfs_on_tonal, R.color.svtfs_text_secondary)
        button.setTextColor(ink)
        button.iconTint = ink
    }

    /** A filled button that has an outline in the first design. */
    fun noOutline(button: MaterialButton) {
        if (PhoneTheme.isExpressive(button.context)) button.strokeWidth = 0
    }

    /** What lies behind the chosen one of a window's rows, or null in the first design. */
    fun chosenRow(context: Context): Drawable? = if (!PhoneTheme.isExpressive(context)) null else
        GradientDrawable().apply {
            cornerRadius = context.resources.getDimension(R.dimen.chosen_row_corner)
            setColor(ContextCompat.getColor(context, R.color.svtfs_tonal))
        }

    private fun rest(onCard: Boolean) = if (onCard) R.color.svtfs_card_rest else R.color.svtfs_tab_rest

    private fun list(context: Context, color: Int) = ColorStateList.valueOf(ContextCompat.getColor(context, color))

    private fun chosenOr(context: Context, chosen: Int, other: Int) = ColorStateList(
            arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
            intArrayOf(ContextCompat.getColor(context, chosen), ContextCompat.getColor(context, other)))

    private fun enabledOr(context: Context, enabled: Int, other: Int) = ColorStateList(
            arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
            intArrayOf(ContextCompat.getColor(context, other), ContextCompat.getColor(context, enabled)))
}
