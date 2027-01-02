package com.svartifoss.snfell.view.watchface

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.ColorModifier
import com.svartifoss.snfell.common.MiscPreferences

/**
 * What is written along with a colour that is picked by hand for the title or the artist, so that it
 * is the one that is seen.
 *
 * They follow the tone of the whole theme until they have one of their own, and a tone moves the
 * lightness: on a pastel theme a black title came out light grey. Picking a colour gives the line no
 * tone. It can still be given one afterwards, in the row below the colour.
 */
internal object ColorPick {

    fun companions(key: String, string: (PreferenceDefinition<String>) -> String): Map<String, String> {
        val tone = when (key) {
            MiscPreferences.WEAR_TITLE_CUSTOM_COLOR.key -> MiscPreferences.WEAR_TITLE_COLOR_MODIFIER
            MiscPreferences.WEAR_ARTIST_CUSTOM_COLOR.key -> MiscPreferences.WEAR_ARTIST_COLOR_MODIFIER
            else -> return emptyMap()
        }
        val follows = string(tone).let { it.isBlank() || it == ColorModifier.FOLLOW }
        val moved = ColorModifier.fromPreference(string(MiscPreferences.WEAR_COLOR_MODIFIER)) != ColorModifier.NONE
        return if (follows && moved) mapOf(tone.key to ColorModifier.NONE.preferenceValue) else emptyMap()
    }
}
