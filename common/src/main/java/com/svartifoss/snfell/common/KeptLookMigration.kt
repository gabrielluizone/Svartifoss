package com.svartifoss.snfell.common

import android.content.SharedPreferences
import java.util.Locale
import kotlin.math.abs

/**
 * Keeps the looks that were saved while three settings were not obeyed.
 *
 *  - `wear_internal_progress_visible` did nothing on Expressive, Material and Chat, so the phone did
 *    not offer it there, and one that is off was brought along from another layout: by the time when
 *    all layouts shared their settings, or by a saved theme that was given another layout.
 *  - A dark colour picked for the title or the artist was made lighter, even with the switch that
 *    adapts it turned off. The lighter one that was seen becomes the one that is stored.
 *  - A colour picked for a shading, alone or in the background stack, was drawn as a dark tone of it,
 *    so no layout could have a pale background. Here too the one that was seen is the one stored.
 *
 * Without this they would change how the watch looks after an update. Done once on each device, and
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

    private val SHADE = MiscPreferences.WEAR_SHADING_CUSTOM_COLOR.key
    private val SHADE_MODE = MiscPreferences.WEAR_SHADING_COLOR_MODE.key
    private val LAYERS = MiscPreferences.WEAR_BACKGROUND_LAYERS.key

    /** How the two were drawn: what [words] were made of a colour, and what a [shade] was. */
    internal class Seen(
            val words: (Int) -> Int = PaletteTransforms::textAccent,
            val shade: (Int) -> Int = PaletteTransforms::shadingTone
    )

    /** What has to be written over [all] the settings. [custom] is the layout of the saved theme in use. */
    fun rewrites(all: Map<String, *>, custom: String?): Map<String, Any> = rewrites(all, custom, Seen())

    internal fun rewrites(all: Map<String, *>, custom: String?, seen: Seen): Map<String, Any> {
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
                        lighter(value(words.mode), value(words.color), value(words.adapts), seen)
                                ?.let { kept[key(words.color)] = it }
                    }
        }
        all.keys.filter { it.substringBefore('@') == SHADE || it.substringBefore('@') == SHADE_MODE }
                .map { it.removePrefix(SHADE_MODE).removePrefix(SHADE) }.distinct()
                .forEach { scope ->
                    darker(all[SHADE_MODE + scope] ?: all[SHADE_MODE], all[SHADE + scope] ?: all[SHADE], seen)
                            ?.let { kept[SHADE + scope] = it }
                }
        all.filterKeys { it.substringBefore('@') == LAYERS }.forEach { (key, stack) ->
            darkened(stack, seen)?.let { kept[key] = it }
        }
        return kept
    }

    /** The same for the [settings] of one saved theme on [face], which have no layout in their names. */
    fun rewritesOfTheme(settings: Map<String, *>, face: String): Map<String, Any> = rewritesOfTheme(settings, face, Seen())

    internal fun rewritesOfTheme(settings: Map<String, *>, face: String, seen: Seen): Map<String, Any> {
        val kept = LinkedHashMap<String, Any>()
        if (face in RINGS && settings[PROGRESS] == false) kept[PROGRESS] = true
        for (words in WORDS) {
            lighter(settings[words.mode], settings[words.color], settings[words.adapts], seen)
                    ?.let { kept[words.color] = it }
        }
        darker(settings[SHADE_MODE], settings[SHADE], seen)?.let { kept[SHADE] = it }
        darkened(settings[LAYERS], seen)?.let { kept[LAYERS] = it }
        return kept
    }

    /** The tone that a shading in the [picked] colour was drawn in, or null where that was the same. */
    private fun darker(mode: Any?, picked: Any?, seen: Seen): String? =
            if (mode != "custom") null else colorOf(picked)?.let { hexUnlessSame(it, seen.shade(it)) }

    /** The same for the shadings in a [stack], which comes back whole, or null where nothing changes. */
    private fun darkened(stack: Any?, seen: Seen): String? {
        val layers = BackgroundLayerStack.parse(stack as? String) ?: return null
        val kept = layers.map { layer ->
            val tone = if (layer.kind != BackgroundLayerKind.SHADE) null
                    else darker(layer.color.preferenceValue, layer.customColor, seen)
            if (tone == null) layer else layer.copy(customColor = tone)
        }
        return if (kept == layers) null else BackgroundLayerStack.encode(kept)
    }

    /** The colour that was shown for the [picked] one, or null where that was the same. */
    private fun lighter(mode: Any?, picked: Any?, adapts: Any?, seen: Seen): String? {
        if (adapts != false || !SurfaceColorTreatment.fromPreference(mode as? String).isPicked) return null
        val color = colorOf(picked) ?: return null
        return hexUnlessSame(color, seen.words(color))
    }

    private fun colorOf(picked: Any?): Int? = (picked as? String)?.removePrefix("#")?.takeIf { it.length == 6 }
            ?.toIntOrNull(16)?.let { it or 0xFF000000.toInt() }

    /** [seen] as it is stored, or null where it is the [picked] one, or that one rounded by one. */
    private fun hexUnlessSame(picked: Int, seen: Int): String? {
        val same = listOf(16, 8, 0).all { abs((seen shr it and 0xFF) - (picked shr it and 0xFF)) <= 1 }
        return if (same) null else String.format(Locale.ROOT, "#%06X", seen and 0xFFFFFF)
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
