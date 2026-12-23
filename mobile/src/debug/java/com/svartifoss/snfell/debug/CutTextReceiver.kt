package com.svartifoss.snfell.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import android.text.TextUtils
import android.util.Log
import android.view.View
import android.view.ViewGroup
import android.view.inspector.WindowInspector
import android.widget.EditText
import android.widget.TextView
import androidx.core.view.children

/**
 * Debug builds only. Writes to the log which texts on the screen do not fit, dialogs included: the
 * ones that end in an ellipsis and the ones larger than their room. Meant for a page at a time, in
 * each language:
 *
 *     adb shell am broadcast -n com.svartifoss.snfell/.debug.CutTextReceiver
 *     adb logcat -d -s CutText
 *
 * Needs Android 10, the first version that lets an app ask for its own windows.
 */
class CutTextReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) return
        val texts = WindowInspector.getGlobalWindowViews().flatMap(::textsIn)
        val cut = texts.filter(::isCut)
        cut.forEach { Log.i(TAG, "${nameOf(it)}: ${it.text}") }
        Log.i(TAG, "${cut.size} of ${texts.size} cut")
    }

    private fun textsIn(view: View): List<TextView> = when {
        !view.isShown -> emptyList()
        view is TextView -> listOf(view)
        view is ViewGroup -> view.children.toList().flatMap(::textsIn)
        else -> emptyList()
    }

    private fun isCut(text: TextView): Boolean {
        val layout = text.layout ?: return false
        // A field scrolls, and a marquee brings the rest into view by itself.
        if (text is EditText || text.ellipsize == TextUtils.TruncateAt.MARQUEE) return false
        val width = text.width - text.compoundPaddingLeft - text.compoundPaddingRight
        val height = text.height - text.compoundPaddingTop - text.compoundPaddingBottom
        return layout.height > height + ROUNDING_PX || (0 until layout.lineCount).any {
            layout.getEllipsisCount(it) > 0 || layout.getLineMax(it) > width + ROUNDING_PX
        }
    }

    private fun nameOf(view: View): String =
            if (view.id == View.NO_ID) view.javaClass.simpleName
            else runCatching { view.resources.getResourceEntryName(view.id) }.getOrDefault("?")

    private companion object {
        const val TAG = "CutText"
        const val ROUNDING_PX = 1
    }
}
