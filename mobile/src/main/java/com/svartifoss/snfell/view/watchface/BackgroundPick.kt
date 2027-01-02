package com.svartifoss.snfell.view.watchface

import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.AccentFloorStyle
import com.svartifoss.snfell.common.BackgroundLayerColor
import com.svartifoss.snfell.common.BackgroundLayerStack
import com.svartifoss.snfell.common.FaceElements
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PlayerShadingStyle

/**
 * What is written along with a background that is picked for [face], so that it can be seen: the
 * stack with the style's own wash ([AlbumArtStylePick]), and the layout's own ground out of its way.
 *
 * The pictures of the pickers show it with each choice, and the test of every layout's pieces picks
 * through it, so all of them have what choosing it does.
 */
internal class BackgroundPick(
        private val face: String,
        private val string: (PreferenceDefinition<String>) -> String,
        private val boolean: (PreferenceDefinition<Boolean>) -> Boolean,
        private val int: (PreferenceDefinition<Int>) -> Int
) {
    /** The legacy settings the stack falls back to. */
    val legacy: AlbumArtStylePick.LegacyBackground
        get() = AlbumArtStylePick.LegacyBackground(
                dimEnabled = boolean(MiscPreferences.DIM_ALBUM_ART),
                dimPercent = int(MiscPreferences.ALBUM_ART_DIM_STRENGTH),
                shading = PlayerShadingStyle.fromPreference(string(MiscPreferences.WEAR_PLAYER_SHADING_STYLE)),
                shadingColor = BackgroundLayerColor.fromPreference(string(MiscPreferences.WEAR_SHADING_COLOR_MODE)),
                floor = AccentFloorStyle.fromPreference(string(MiscPreferences.WEAR_ACCENT_FLOOR)),
                floorColor = BackgroundLayerColor.fromPreference(string(MiscPreferences.WEAR_ACCENT_FLOOR_COLOR_MODE)),
                baseWashDrawn = face !in BackgroundLayerStack.SELF_BACKDROP_FACES)

    /** What the stack becomes when [style] is the album art style, or null when it stays as it is. */
    fun stackFor(style: String): String? = AlbumArtStylePick.stackAfter(
            storedRaw = string(MiscPreferences.WEAR_BACKGROUND_LAYERS),
            oldStyle = string(MiscPreferences.ALBUM_ART_STYLE),
            newStyle = style,
            legacy = legacy)

    /** Whether the layout's own ground is drawn, with the chosen background behind it. */
    val isCovered: Boolean
        get() = FaceElements.groundCovers(face, boolean(MiscPreferences.WEAR_SCENE_GROUND))

    /** What else is written when [value] is picked for the setting [key]. */
    fun companions(key: String, value: String): Map<String, Any> = when (key) {
        MiscPreferences.ALBUM_ART_STYLE.key ->
            stackFor(value)?.let { mapOf(MiscPreferences.WEAR_BACKGROUND_LAYERS.key to it) }.orEmpty() + uncovered()
        MiscPreferences.WEAR_BACKGROUND_LAYERS.key -> uncovered()
        else -> emptyMap()
    }

    private fun uncovered(): Map<String, Any> =
            if (isCovered) mapOf(MiscPreferences.WEAR_SCENE_GROUND.key to false) else emptyMap()
}
