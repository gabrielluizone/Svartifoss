package com.svartifoss.snfell.common

import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.abs

/**
 * Keeps the looks that were saved while two settings were not obeyed.
 *
 *  - `wear_internal_progress_visible` did nothing on Expressive, Material and Chat, so the phone did
 *    not offer it there, and one that is off was brought along from another layout: by the time when
 *    all layouts shared their settings, or by a saved theme that was given another layout.
 *  - A dark colour picked for the title or the artist was made lighter, even with the switch that
 *    adapts it turned off. The lighter one that was seen becomes the one that is stored.
 *
 * Without this both would change how the watch looks after an update. Done once on each device, and
 * again when a backup from before it is restored.
 */
object KeptLookMigration {

    const val MARKER_KEY = "looks_kept_v1"

    private val RINGS: Set<String> = setOf(TransportRow.EXPRESSIVE, TransportRow.MATERIAL, "chat")
    private val PROGRESS = MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key

    private class Words(val mode: String, val color: String, val adapts: String)

    private val WORDS = listOf(
            Words(MiscPreferences.WEAR_TITLE_COLOR_MODE.key, MiscPreferences.WEAR_TITLE_CUSTOM_COLOR.key,
                    MiscPreferences.WEAR_TITLE_ADAPTIVE_CONTRAST.key),
            Words(MiscPreferences.WEAR_ARTIST_COLOR_MODE.key, MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key,
                    MiscPreferences.WEAR_ARTIST_ADAPTIVE_CONTRAST.key))

    /** What has to be written over [all] the settings. [custom] is the layout of the saved theme in use. */
    fun rewrites(all: Map<String, *>, custom: String?): Map<String, Any> {
        val kept = LinkedHashMap<String, Any>()
        RINGS.map { FaceScopedPreferences.scopedKey(PROGRESS, it) }
                .filter { (all[it] ?: all[PROGRESS]) == false }
                .forEach { kept[it] = true }
        val worn = FaceScopedPreferences.scopedKey(PROGRESS, ThemeAppearance.CUSTOM_SCOPE)
        if (custom in RINGS && all[worn] == false) kept[worn] = true

        for (words in WORDS) {
            val names = listOf(words.mode, words.color, words.adapts)
            // A layout that has one of the three for itself takes the others from what all share.
            all.keys.filter { key -> names.any { key == it || key.startsWith("$it@") } }
                    .map { it.substringAfter('@', "") }.distinct()
                    .forEach { scope ->
                        fun key(name: String) = if (scope.isEmpty()) name else "$name@$scope"
                        fun value(name: String) = all[key(name)] ?: all[name]
                        lighter(value(words.mode), value(words.color), value(words.adapts))
                                ?.let { kept[key(words.color)] = it }
                    }
        }
        return kept
    }

    /** The same for the [settings] of one saved theme on [face], which have no layout in their names. */
    fun rewritesOfTheme(settings: Map<String, *>, face: String): Map<String, Any> {
        val kept = LinkedHashMap<String, Any>()
        if (face in RINGS && settings[PROGRESS] == false) kept[PROGRESS] = true
        for (words in WORDS) {
            lighter(settings[words.mode], settings[words.color], settings[words.adapts])
                    ?.let { kept[words.color] = it }
        }
        return kept
    }

    /** The colour that was shown for the [picked] one, or null where that was the same. */
    private fun lighter(mode: Any?, picked: Any?, adapts: Any?): String? {
        if (adapts != false || !SurfaceColorTreatment.fromPreference(mode as? String).isPicked) return null
        val color = (picked as? String)?.removePrefix("#")?.takeIf { it.length == 6 }?.toIntOrNull(16) ?: return null
        val seen = PaletteTransforms.textAccent(color or 0xFF000000.toInt()) and 0xFFFFFF
        // A light one comes back as it was, or rounded by one.
        val same = listOf(16, 8, 0).all { abs((seen shr it and 0xFF) - (color shr it and 0xFF)) <= 1 }
        return if (same) null else String.format(Locale.ROOT, "#%06X", seen)
    }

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
            rewrites(all, custom).forEach { (key, value) ->
                if (value is Boolean) putBoolean(key, value) else putString(key, value as String)
            }
            putBoolean(MARKER_KEY, true)
        }.apply()
        return true
    }
}
