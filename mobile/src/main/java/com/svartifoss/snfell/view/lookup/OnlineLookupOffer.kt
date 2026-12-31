package com.svartifoss.snfell.view.lookup

import android.content.Context
import android.content.res.ColorStateList
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.applySvtfsDialogStyling

/**
 * The two shapes an [OnlineLookup] is offered in: a card that waits beside the thing it would fill
 * in (`view_online_lookup_offer`), and a dialog for a moment where there is no such place.
 */
internal object OnlineLookupOffer {

    /**
     * Shows [card] while [lookup] is still open to be offered and [useful] says there is something
     * here it would fill in; hides it otherwise. Returns whether it is showing.
     *
     * [onAnswered] runs after either button, once the answer is stored and the card is gone.
     */
    fun bindCard(
            card: View,
            lookup: OnlineLookup,
            useful: Boolean,
            onAnswered: (turnedOn: Boolean) -> Unit
    ): Boolean {
        val context = card.context
        card.isVisible = useful && lookup.isOffered(context)
        if (!card.isVisible) return false

        val accent = SvtfsAccent.contrastSafe(
                SvtfsAccent.resolve(context),
                ContextCompat.getColor(context, R.color.svtfs_surface))
        card.findViewById<ImageView>(R.id.online_lookup_icon).imageTintList =
                ColorStateList.valueOf(accent)
        card.findViewById<TextView>(R.id.online_lookup_title).setText(lookup.titleRes)
        card.findViewById<TextView>(R.id.online_lookup_message).setText(lookup.messageRes)
        card.findViewById<MaterialButton>(R.id.online_lookup_turn_on).apply {
            setTextColor(accent)
            setOnClickListener {
                lookup.set(context, on = true)
                card.isVisible = false
                onAnswered(true)
            }
        }
        card.findViewById<MaterialButton>(R.id.online_lookup_not_now).setOnClickListener {
            lookup.decline(context)
            card.isVisible = false
            onAnswered(false)
        }
        return true
    }

    /**
     * Asks in a dialog, whether or not the offer was answered before: the caller decides when it is
     * worth asking. Closing it with Back is an answer like "Not now", so it cannot return on every
     * visit; a dialog taken down by its owner (a rotation) is not, and may be shown again.
     */
    fun ask(context: Context, lookup: OnlineLookup, onTurnedOn: () -> Unit = {}): AlertDialog {
        val dialog = AlertDialog.Builder(context)
                .setTitle(lookup.titleRes)
                .setMessage(lookup.messageRes)
                .setPositiveButton(R.string.online_lookup_turn_on) { _, _ ->
                    lookup.set(context, on = true)
                    onTurnedOn()
                }
                .setNegativeButton(R.string.online_lookup_not_now) { _, _ -> lookup.decline(context) }
                .setOnCancelListener { lookup.decline(context) }
                .show()
        dialog.applySvtfsDialogStyling()
        return dialog
    }
}
