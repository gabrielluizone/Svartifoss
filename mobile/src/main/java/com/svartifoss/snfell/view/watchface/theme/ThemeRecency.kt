package com.svartifoss.snfell.view.watchface.theme

import android.content.Context
import android.content.SharedPreferences
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.ThemeKey

/**
 * When each theme was last put on, for favorites ordered by last used.
 *
 * It listens to the applied theme itself rather than to the screens that change it, so a theme
 * counts wherever it was picked: this app, the watch's Faces screen, the community gallery or a
 * restored backup. The watch keeps the same record of its own (`FaceRecency`), fed by the same
 * changes as they arrive there, so neither side has to send it.
 *
 * In a file of its own, because the default preferences are what a backup and the app's shipped
 * defaults are made from, and what somebody wore last Tuesday belongs in neither.
 */
internal object ThemeRecency {
    private const val PREFS = "watch_theme_recency"

    /** Held here because SharedPreferences keeps its listeners weakly. */
    private var listener: SharedPreferences.OnSharedPreferenceChangeListener? = null

    /** Called once, for the life of the process. */
    fun start(context: Context) {
        if (listener != null) return
        val appContext = context.applicationContext
        val prefs = PreferenceManager.getDefaultSharedPreferences(appContext)
        var worn = ThemeKey.of(ThemeAppearance.resolve(prefs))
        // The theme already on is the last one used, even on the first start with this record.
        if (worn !in timestamps(appContext)) record(appContext, worn)
        listener = SharedPreferences.OnSharedPreferenceChangeListener { changed, key ->
            if (key != null && key !in ThemeAppearance.SELECTION_KEYS) {
                return@OnSharedPreferenceChangeListener
            }
            val now = ThemeKey.of(ThemeAppearance.resolve(changed))
            if (now != worn) {
                worn = now
                record(appContext, now)
            }
        }.also(prefs::registerOnSharedPreferenceChangeListener)
    }

    fun timestamps(context: Context): Map<String, Long> =
            store(context).all.mapNotNull { (key, value) -> (value as? Long)?.let { key to it } }.toMap()

    fun forget(context: Context, key: String) {
        store(context).edit().remove(key).apply()
    }

    private fun record(context: Context, key: String) {
        store(context).edit().putLong(key, System.currentTimeMillis()).apply()
    }

    private fun store(context: Context): SharedPreferences =
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
