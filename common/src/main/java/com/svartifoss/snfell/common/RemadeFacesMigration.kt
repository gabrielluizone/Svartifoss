package com.svartifoss.snfell.common

import android.content.SharedPreferences

/**
 * Takes the old look of the six layouts that were drawn again out of an installation.
 *
 * Every install was seeded with about 155 values for each of them (`default_config.json`), the font,
 * the weights and the buttons of a drawing that is gone. A stored value wins over the default of a
 * layout forever, so on any phone that had the app before, the new drawings would be written in the
 * old type and have a second progress ring around them.
 *
 * Only what the person never chose goes: a value that is the setting's general default, or the one
 * the seed gave. Everything else they set on these layouts stays. Done once on each device, and again
 * when a backup from before it is restored.
 */
object RemadeFacesMigration {

    const val MARKER_KEY = "remade_faces_seed_removed_v1"

    val KEYS: Set<String> = setOf("vinyl", "halo", "aurora", "eclipse", "spectrum", "depth")

    /** What the seed gave all six that was not the general default, in one version of it or another. */
    private val SEEDED: Map<String, Set<String>> = mapOf(
            MiscPreferences.WEAR_AOD_SHOW_ART.key to setOf("false"),
            MiscPreferences.WEAR_AOD_SHOW_PILLS.key to setOf("false"),
            MiscPreferences.WEAR_TITLE_ADAPTIVE_CONTRAST.key to setOf("false"),
            MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST.key to setOf("false"),
            MiscPreferences.WEAR_CLOCK_ADAPTIVE_CONTRAST.key to setOf("false"),
            MiscPreferences.WEAR_QUADRANT_TAP_FLASH.key to setOf("false"))

    /** The settings the new drawings answer in a way of their own and the seed never touched. */
    private val NEVER_SEEDED: Set<String> = setOf(
            MiscPreferences.WEAR_VOLUME_STYLE.key, MiscPreferences.WEAR_QUICK_PANEL_STYLE.key,
            MiscPreferences.WEAR_QUEUE_STYLE.key, MiscPreferences.WEAR_SEEK_STYLE.key,
            MiscPreferences.WEAR_FONT_ALL_SCREENS.key)

    private val FLAT_AND_BARE = mapOf(
            MiscPreferences.WEAR_SCREEN_BUTTONS_CURVE_STYLE.key to setOf("flat"),
            MiscPreferences.WEAR_MINI_BUTTONS_MODE.key to setOf(ActivityVisibility.NEVER))

    /** The same, for one layout. */
    private val SEEDED_ON: Map<String, Map<String, Set<String>>> = mapOf(
            "vinyl" to mapOf(MiscPreferences.WEAR_SCREEN_BUTTONS_BG.key to setOf("outline")),
            "halo" to mapOf(MiscPreferences.WEAR_SCREEN_BUTTONS_BG.key to setOf("transparent")),
            "aurora" to FLAT_AND_BARE,
            "eclipse" to mapOf(
                    MiscPreferences.WEAR_SCREEN_BUTTONS_BG.key to setOf("icon_exp"),
                    MiscPreferences.WEAR_SCREEN_BUTTONS_SHAPE.key to setOf("circle"),
                    MiscPreferences.WEAR_EDGE_PROGRESS_VISIBLE.key to setOf("false")),
            "spectrum" to FLAT_AND_BARE,
            "depth" to FLAT_AND_BARE + mapOf(
                    MiscPreferences.WEAR_QUEUE_STYLE.key to setOf("glass"),
                    MiscPreferences.WEAR_QUICK_PANEL_STYLE.key to setOf("glass"),
                    MiscPreferences.WEAR_VOLUME_STYLE.key to setOf("glass"),
                    MiscPreferences.WEAR_SEEK_STYLE.key to setOf("plain")))

    /** Whether the [value] stored for [setting] of [face] is only what the old drawing came with. */
    fun isOldLook(face: String, setting: String, value: Any?): Boolean {
        if (face !in KEYS) return false
        val definition = FaceScopedPreferences.SCOPED_DEFINITIONS_BY_KEY[setting] ?: return false
        val text = value.toString()
        return text == definition.defaultValue.toString() && setting !in NEVER_SEEDED ||
                text in SEEDED[setting].orEmpty() || text in SEEDED_ON[face]?.get(setting).orEmpty()
    }

    /** The stored keys of [all] that go. */
    fun oldKeys(all: Map<String, *>): List<String> = all.entries.mapNotNull { (key, value) ->
        val at = key.indexOf(FaceScopedPreferences.SCOPE_SEPARATOR)
        key.takeIf { at > 0 && isOldLook(key.substring(at + 1), key.substring(0, at), value) }
    }

    /**
     * Does it unless it was done. [again] is for a restored backup, which brings the old values back.
     * The writes are in memory when this returns, so a layout may be resolved right after it.
     */
    fun run(preferences: SharedPreferences, again: Boolean = false) {
        val all = try {
            preferences.all
        } catch (_: RuntimeException) {
            return
        }
        if (!again && all[MARKER_KEY] == true) return
        preferences.edit().apply {
            oldKeys(all).forEach(::remove)
            putBoolean(MARKER_KEY, true)
        }.apply()
    }
}
