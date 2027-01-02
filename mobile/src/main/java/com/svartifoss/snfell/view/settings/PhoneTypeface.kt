package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.Typeface
import android.widget.TextView
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R

/** Phone UI only. Watch themes and their previews keep their own typography. */
internal object PhoneTypeface {
    const val KEY = "app_font"
    const val SYSTEM = "system"
    const val DEFAULT = "google_sans"

    fun configure(pref: DescribedListPreference) {
        val context = pref.context
        val included = pref.entries.zip(pref.entryValues).filter { it.second != DEFAULT }
                .sortedBy { it.first.toString().lowercase() }
        val defaults = listOf(
                context.getString(R.string.quick_panel_slot_default,
                        context.getString(R.string.wear_font_google_sans)) to DEFAULT,
                context.getString(R.string.app_font_system) to SYSTEM)
        val imported = UserFontStore.entries(context).map { it.name to it.key }
        val choices = defaults + imported + included
        pref.entries = choices.map { it.first }.toTypedArray()
        pref.entryValues = choices.map { it.second }.toTypedArray()
    }

    /** Null keeps the original Google Sans family, including its bundled bold face. */
    fun current(context: Context): Typeface? {
        val key = PreferenceManager.getDefaultSharedPreferences(context).getString(KEY, DEFAULT)
        if (key == null || key == DEFAULT) return null
        return WatchFontCatalog.previewTypefaceFor(context, key)
    }

    fun applyTo(view: TextView, family: Typeface? = current(view.context)) {
        if (family == null) return
        val style = view.typeface?.style ?: Typeface.NORMAL
        view.setTypeface(family, style)
    }
}
