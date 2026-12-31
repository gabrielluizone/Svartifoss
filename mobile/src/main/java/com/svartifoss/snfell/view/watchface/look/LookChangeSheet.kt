package com.svartifoss.snfell.view.watchface.look

import android.content.Context
import android.content.res.ColorStateList
import android.graphics.Color
import android.view.LayoutInflater
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.databinding.ItemLookChangeAreaBinding
import com.svartifoss.snfell.databinding.SheetLookChangeBinding
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsSheet
import com.svartifoss.snfell.view.watchface.home.WatchLookThumbnailer

/**
 * Shows what an edit does to the watch before it is made: the layout now and after it, and the
 * settings that change, by area.
 */
internal object LookChangeSheet {

    /** How large each picture is, in dp. */
    const val PICTURE_DP = 128f

    class Texts(
            @StringRes val title: Int,
            val message: String,
            @StringRes val note: Int?,
            @StringRes val confirm: Int,
            @StringRes val keep: Int)

    /**
     * [pictures] is released with the sheet. [onAnswer] gets true for the first button, and false
     * for the second one or a sheet that was pushed away.
     */
    fun show(
            context: Context,
            change: LookChange,
            areas: List<LookChange.Area>,
            pictures: WatchLookThumbnailer,
            texts: Texts,
            onAnswer: (Boolean) -> Unit
    ): BottomSheetDialog {
        val dialog = BottomSheetDialog(context)
        val sheet = SheetLookChangeBinding.inflate(LayoutInflater.from(context))
        val accent = SvtfsAccent.resolve(context)
        val textAccent = SvtfsAccent.contrastSafe(accent, ContextCompat.getColor(context, R.color.svtfs_surface))

        sheet.lookTitle.setText(texts.title)
        sheet.lookMessage.text = texts.message
        sheet.lookNote.isVisible = texts.note != null
        texts.note?.let(sheet.lookNote::setText)

        pictures.listener = WatchLookThumbnailer.Listener { key, picture ->
            (if (key == NOW) sheet.lookNow else sheet.lookAfter).setImageBitmap(picture)
        }
        pictures.request(NOW) { change.now }
        pictures.request(AFTER) { change.after }

        sheet.lookAreasTitle.isVisible = areas.isNotEmpty()
        sheet.lookAreasTitle.setTextColor(textAccent)
        areas.forEach { area ->
            ItemLookChangeAreaBinding.inflate(LayoutInflater.from(context), sheet.lookAreas, true).apply {
                areaIcon.setImageResource(area.item.icon)
                areaIcon.imageTintList = ColorStateList.valueOf(textAccent)
                areaTitle.setText(area.item.title)
                areaNames.text = LookChange.shortList(area.names)
            }
        }

        var answer = false
        sheet.lookConfirm.apply {
            setText(texts.confirm)
            backgroundTintList = ColorStateList.valueOf(accent)
            setTextColor(if (AdaptiveTextContrast.prefersDarkText(accent)) Color.BLACK else Color.WHITE)
            setOnClickListener {
                answer = true
                dialog.dismiss()
            }
        }
        sheet.lookKeep.apply {
            setText(texts.keep)
            setTextColor(textAccent)
            setOnClickListener { dialog.dismiss() }
        }
        dialog.setOnDismissListener {
            pictures.release()
            onAnswer(answer)
        }
        dialog.setContentView(sheet.root)
        SvtfsSheet.show(dialog)
        return dialog
    }

    private const val NOW = "now"
    private const val AFTER = "after"
}
