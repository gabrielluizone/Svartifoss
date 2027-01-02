package com.svartifoss.snfell.common

import android.content.SharedPreferences

/**
 * Keeps the ring of Expressive and Material and the voice message of Chat as they were.
 *
 * `wear_internal_progress_visible` did nothing on these three, so the phone did not offer it there,
 * and one that is off was brought along from another layout: by the time when all layouts shared
 * their settings, or by a saved theme that was given another layout. Now that it is obeyed, such a
 * leftover would change how the watch looks after an update. Done once on each device, and again when
 * a backup from before it is restored.
 */
object OwnProgressMigration {

    const val MARKER_KEY = "own_progress_kept_v1"

    val KEYS: Set<String> = setOf(TransportRow.EXPRESSIVE, TransportRow.MATERIAL, "chat")

    private val SETTING = MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key

    /** The stored keys that have to be on. [custom] is the layout of the saved theme in use. */
    fun leftovers(all: Map<String, *>, custom: String?): List<String> =
            KEYS.map { FaceScopedPreferences.scopedKey(SETTING, it) }
                    .filter { (all[it] ?: all[SETTING]) == false } +
                    listOf(FaceScopedPreferences.scopedKey(SETTING, ThemeAppearance.CUSTOM_SCOPE))
                            .filter { custom in KEYS && all[it] == false }

    /** Whether it had to be done. The writes are in memory when this returns. */
    fun run(preferences: SharedPreferences, again: Boolean = false): Boolean {
        val all = try {
            preferences.all
        } catch (_: RuntimeException) {
            return false
        }
        if (!again && all[MARKER_KEY] == true) return false
        val custom = (ThemeAppearance.resolve(preferences) as? AppearanceContext.Custom)?.baseFace
        preferences.edit().apply {
            leftovers(all, custom).forEach { putBoolean(it, true) }
            putBoolean(MARKER_KEY, true)
        }.apply()
        return true
    }
}
