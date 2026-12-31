package com.svartifoss.snfell.view.watchface.theme

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.FavoriteThemes
import com.svartifoss.snfell.common.FavoriteThemesOrder
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.ThemeKey
import com.svartifoss.snfell.view.Notice
import timber.log.Timber

/**
 * The favorite themes as this phone stores them.
 *
 * They live in the default preferences, whose synced keys `WatchPreferenceSyncCoordinator` sends to
 * the watch on every change, so nothing here has to tell the watch anything.
 */
internal class ThemeFavorites(private val prefs: SharedPreferences) {

    val keys: List<String>
        get() = FavoriteThemes.parse(prefs.getString(MiscPreferences.WEAR_FAVORITE_THEMES.key, null))

    var order: FavoriteThemesOrder
        get() = FavoriteThemesOrder.fromPreference(
                prefs.getString(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key, null))
        set(value) = prefs.edit()
                .putString(MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key, value.preferenceValue)
                .apply()

    /** [keys] as a list shows them. [lastUsed] is [ThemeRecency.timestamps]. */
    fun ordered(lastUsed: Map<String, Long>): List<String> =
            FavoriteThemes.ordered(keys, order, lastUsed)

    fun set(key: String, favorite: Boolean) = save(FavoriteThemes.with(keys, key, favorite))

    /**
     * Makes the theme [key] a favorite or no longer one, and says so with the way back: Undo brings
     * the whole list back, so a theme taken out by mistake returns to the place it had.
     */
    fun toggle(
            context: Context,
            key: String,
            favorite: Boolean,
            name: String,
            picture: Bitmap?,
            onUndone: () -> Unit = {}
    ) {
        val before = keys
        set(key, favorite)
        Notice.done(
                context,
                context.getString(
                        if (favorite) R.string.watch_theme_favorite_added
                        else R.string.watch_theme_favorite_removed),
                detail = name,
                picture = picture?.let { BitmapDrawable(context.resources, it) },
                action = Notice.Action(R.string.quick_panel_editor_undo) {
                    save(before)
                    onUndone()
                })
    }

    /** Stores the order of the favorites on screen. */
    fun reorder(shown: List<String>) = save(FavoriteThemes.reordered(keys, shown))

    fun save(keys: List<String>) {
        if (keys == this.keys) return
        // Written empty rather than removed: only one of the two ways a setting travels to the
        // watch can take a key away there.
        prefs.edit().putString(MiscPreferences.WEAR_FAVORITE_THEMES.key, FavoriteThemes.encode(keys)).apply()
    }

    companion object {
        /** A theme left the library, so it leaves the favorites and their record with it. */
        fun forget(context: Context, prefs: SharedPreferences, key: String) {
            ThemeFavorites(prefs).set(key, favorite = false)
            ThemeRecency.forget(context, key)
        }

        /** A theme held in the on-watch picker ([CommPaths.MESSAGE_SET_FAVORITE_THEME]). */
        fun receive(context: Context, payload: ByteArray?) {
            val (key, favorite) = FavoriteThemes.decodeChange(payload) ?: return
            val known = if (ThemeKey.isCustom(key)) {
                WatchThemeRepository(context).load().any { ThemeKey.custom(it.id) == key }
            } else {
                key in ThemeAppearance.ALLOWED_BASE_FACES
            }
            // Taking out a theme that is gone is still right; adding one would store a name that
            // no list could show.
            if (favorite && !known) {
                Timber.w("The watch asked to favorite an unknown theme '%s'; ignoring", key)
                return
            }
            ThemeFavorites(PreferenceManager.getDefaultSharedPreferences(context)).set(key, favorite)
        }
    }
}
