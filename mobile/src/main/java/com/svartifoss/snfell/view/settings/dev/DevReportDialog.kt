package com.svartifoss.snfell.view.settings.dev

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.widget.NestedScrollView
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.lifecycleScope
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** A fresh reading on demand. Closing the report cancels any outstanding work. */
internal fun showDevReportDialog(
        context: Context,
        owner: LifecycleOwner,
        title: CharSequence,
        read: suspend () -> CharSequence
) {
    val textView = TextView(context).apply {
        textSize = 12f
        setTextIsSelectable(true)
        typeface = Typeface.MONOSPACE
        setTextColor(ContextCompat.getColor(context, R.color.svtfs_on_surface))
    }
    val view = NestedScrollView(context).apply {
        val padding = (16 * resources.displayMetrics.density).toInt()
        setPadding(padding, padding, padding, padding)
        addView(textView)
    }
    val dialog = AlertDialog.Builder(context)
            .setTitle(title)
            .setView(view)
            .setPositiveButton(R.string.easter_egg_ok, null)
            .setNegativeButton(R.string.dev_report_refresh, null)
            .setNeutralButton(R.string.dev_report_copy) { _, _ ->
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(ClipData.newPlainText(title, textView.text.toString()))
                Notice.done(context, R.string.dev_report_copied)
            }
            .show()
    dialog.applySvtfsDialogStyling()
    val refresh = dialog.getButton(AlertDialog.BUTTON_NEGATIVE)
    val copy = dialog.getButton(AlertDialog.BUTTON_NEUTRAL)
    var job: Job? = null
    fun reload() {
        refresh.isEnabled = false
        copy.isEnabled = false
        val position = view.scrollY
        textView.setText(R.string.dev_report_loading)
        job = owner.lifecycleScope.launch {
            try {
                textView.text = read()
                view.post { view.scrollTo(0, position) }
                copy.isEnabled = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                textView.setText(R.string.dev_report_error)
            } finally {
                refresh.isEnabled = true
            }
        }
    }
    val close = object : DefaultLifecycleObserver {
        override fun onDestroy(owner: LifecycleOwner) = dialog.dismiss()
    }
    owner.lifecycle.addObserver(close)
    dialog.setOnDismissListener {
        job?.cancel()
        owner.lifecycle.removeObserver(close)
    }
    refresh.setOnClickListener { reload() }
    reload()
}
