package com.svartifoss.snfell.view

import android.graphics.Color
import android.graphics.drawable.ColorDrawable
import android.view.View
import androidx.core.view.doOnLayout
import com.google.android.material.bottomsheet.BottomSheetBehavior
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.svartifoss.snfell.R

/** How every bottom sheet of the phone app opens: whole, round at the top, and down to the end of
 *  the screen behind the navigation bar. */
internal object SvtfsSheet {

    /**
     * Shows [dialog]. The library keeps what is in the sheet above the navigation bar with a padding
     * of the sheet itself, so the sheet is what has the colour. A content that painted its own left
     * a hole below it, with the page showing through.
     */
    fun show(dialog: BottomSheetDialog, draggable: Boolean = true) {
        dialog.window?.let { window ->
            window.setBackgroundDrawable(ColorDrawable(Color.TRANSPARENT))
            SystemBars.clear(window)
        }
        dialog.show()
        val sheet = dialog.findViewById<View>(com.google.android.material.R.id.design_bottom_sheet)
                ?: return
        // The first layout is where the library sets a background of its own.
        sheet.doOnLayout { it.setBackgroundResource(R.drawable.sheet_rounded_bg) }
        BottomSheetBehavior.from(sheet).apply {
            skipCollapsed = true
            isDraggable = draggable
            state = BottomSheetBehavior.STATE_EXPANDED
        }
    }
}
