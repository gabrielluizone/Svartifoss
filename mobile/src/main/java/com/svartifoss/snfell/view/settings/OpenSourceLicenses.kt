package com.svartifoss.snfell.view.settings

import android.content.Context
import com.svartifoss.snfell.R
import de.psdev.licensesdialog.LicensesDialog

/** The open-source licenses dialog, opened from Settings and from the Credits screen. */
object OpenSourceLicenses {
    fun show(context: Context) {
        LicensesDialog.Builder(context)
                .setNotices(R.raw.notices)
                .setIncludeOwnLicense(true)
                .build()
                .show()
    }
}
