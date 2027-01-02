package com.svartifoss.snfell.view.watchface

import android.content.res.Resources
import androidx.annotation.ArrayRes
import androidx.preference.ListPreference
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AodLayouts
import com.svartifoss.snfell.common.MiniButtonSurfaces
import com.svartifoss.snfell.common.scene.SceneFaces

/** Additive non-panel appearance choices; avoids replacing localized legacy arrays as a whole. */
internal object AppearanceOptionCatalog {
    private data class Extension(
            val key: String,
            @ArrayRes val entries: Int,
            @ArrayRes val values: Int,
            /** The value they follow, for choices that belong near the top of a long list. */
            val after: String? = null)

    private val extensions = listOf(
            Extension("album_art_style", R.array.album_art_style_extra_entries,
                    R.array.album_art_style_extra_values),
            Extension("album_art_filter", R.array.album_art_filter_extra_entries,
                    R.array.album_art_filter_extra_values),
            Extension("wear_player_shading_style", R.array.player_shading_style_extra_entries,
                    R.array.player_shading_style_extra_values),
            Extension("screen_buttons_shape", R.array.screen_buttons_shape_extra_entries,
                    R.array.screen_buttons_shape_extra_values),
            Extension("screen_buttons_shape", R.array.screen_buttons_form_entries,
                    R.array.screen_buttons_form_values, after = "pill"),
            Extension("screen_buttons_bg_style", R.array.screen_buttons_bg_glass_entries,
                    R.array.screen_buttons_bg_glass_values, after = MiniButtonSurfaces.FOLLOW_FACE),
            Extension("wear_accent_floor", R.array.wear_accent_floor_extra_entries,
                    R.array.wear_accent_floor_extra_values),
            Extension("wear_up_next_pill_style", R.array.wear_up_next_pill_extra_entries,
                    R.array.wear_up_next_pill_extra_values)) +
            // Every cover picker, not only the two that asked: they share one vocabulary, so a
            // theme carrying a new shape on any of them has to read as a named choice there rather
            // than as its raw stored value. The queue's is the fifth, and every other layout's the
            // sixth.
            listOf("wear_carousel_card_shape", "wear_note_cover_shape", "wear_chat_cover_shape",
                    "wear_metadata_cover_shape", "wear_queue_cover_shape", "wear_cover_shape").map { key ->
                Extension(key, R.array.wear_cover_shape_extra_entries,
                        R.array.wear_cover_shape_extra_values)
            }

    fun apply(resources: Resources, preferenceFor: (String) -> ListPreference?) {
        extensions.forEach { extension ->
            val preference = preferenceFor(extension.key) ?: return@forEach
            val entries = resources.getStringArray(extension.entries)
            val values = resources.getStringArray(extension.values)
            check(entries.size == values.size) { "Appearance entries/values differ for ${extension.key}" }
            append(preference, values.zip(entries), extension.after)
        }
        // These name themselves, for both apps, so no array and no translation of one lists them.
        preferenceFor("wear_screen_face")?.let { layouts ->
            append(layouts, SceneFaces.ALL.map { it.key to resources.getString(it.label) }, first = true)
        }
        // The always-on screen of every layout, whichever one the theme is made on.
        preferenceFor("wear_aod_style")?.let { styles ->
            append(styles, AodLayouts.KEYS.map { key ->
                key to resources.getString(SceneFaces.of(key)?.label ?: R.string.watch_theme_face_metadata)
            })
        }
    }

    private fun append(
            preference: ListPreference, more: List<Pair<String, String>>, after: String? = null,
            first: Boolean = false
    ) {
        val choices = linkedMapOf<String, CharSequence>()
        if (first) choices.putAll(more)
        preference.entryValues.orEmpty().forEachIndexed { index, value ->
            preference.entries?.getOrNull(index)?.let { choices.putIfAbsent(value.toString(), it) }
            if (value.toString() == after) more.forEach { choices.putIfAbsent(it.first, it.second) }
        }
        more.forEach { (value, entry) -> choices.putIfAbsent(value, entry) }
        preference.entries = choices.values.toTypedArray()
        preference.entryValues = choices.keys.toTypedArray()
    }
}
