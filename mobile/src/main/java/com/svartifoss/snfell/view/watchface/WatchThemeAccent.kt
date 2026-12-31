package com.svartifoss.snfell.view.watchface

import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Color
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.ColorModifier
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PaletteTransforms
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.SurfaceColorTreatment
import com.svartifoss.snfell.common.SurfacePaletteResolver
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.color.AlbumSeedExtraction
import com.svartifoss.snfell.music.WatchCoverPicture
import com.svartifoss.snfell.view.NEUTRAL_WATCH_ACCENT

/**
 * The main colour the watch's current theme paints a cover with, for the app's own accent when it
 * follows the watch (the `accent_follows_watch` setting).
 *
 * It is the watch's whole pipeline, in the order the watch runs it: the picture the watch is sent
 * ([WatchCoverPicture]), its colours ([WatchAlbumColors]), then the theme's colour treatment, tone,
 * hue shift and Normal colour through [SurfacePaletteResolver.derive] - the same steps the Watch
 * tab's preview takes for its global palette. Every setting is read for the theme the watch is
 * showing ([ThemeAppearance.resolve]), so changing the face changes the answer.
 *
 * Slow enough to keep off the main thread: it encodes and decodes the cover, and a Material
 * treatment adds a quantization pass.
 */
internal object WatchThemeAccent {

    /** The settings whose change can change [of]'s answer, by their unscoped keys. */
    val AFFECTING_KEYS: Set<String> = setOf(
            MiscPreferences.WEAR_COLOR_TREATMENT.key,
            MiscPreferences.WEAR_DYNAMIC_ACCENT.key,
            MiscPreferences.WEAR_COLOR_MODIFIER.key,
            MiscPreferences.WEAR_COLOR_HUE_SHIFT.key,
            MiscPreferences.WEAR_NORMAL_COLOR.key,
            MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE.key,
            MiscPreferences.ALBUM_ART_STYLE.key,
            MiscPreferences.WEAR_SCREEN_FACE.key,
            MiscPreferences.WEAR_ACTIVE_CUSTOM_THEME_ID.key,
            MiscPreferences.WEAR_CUSTOM_THEME_COMPLETE.key,
            MiscPreferences.WEAR_CUSTOM_THEME_REVISION.key)

    /** Whether a change to the preference [key] (face-scoped or not) can change [of]'s answer. */
    fun affectedBy(key: String?): Boolean = key?.substringBefore('@') in AFFECTING_KEYS

    /**
     * The watch theme's main colour for [art], for a watch whose screen is [watchSide] pixels
     * across (0 when no watch has said). Null when the cover has no colour at all.
     */
    fun of(prefs: SharedPreferences, art: Bitmap, watchSide: Int): Int? {
        val theme = ThemeAppearance.resolve(prefs)
        val square = PlayerBackgroundStyle.fromPreference(
                FaceScopedPreferences.getString(prefs, MiscPreferences.ALBUM_ART_STYLE, theme)
        ).squareCornerRadiusFraction != null
        val picture = WatchCoverPicture.of(art, watchSide, square)
        try {
            val source = AlbumAccentSource.fromPreference(
                    FaceScopedPreferences.getString(prefs, MiscPreferences.WEAR_ALBUM_ACCENT_SOURCE, theme))
            val colors = WatchAlbumColors.read(picture, source) ?: return null
            val treatmentValue = if (FaceScopedPreferences.usesColorTreatment(prefs, theme)) {
                FaceScopedPreferences.getString(prefs, MiscPreferences.WEAR_COLOR_TREATMENT, theme)
            } else if (FaceScopedPreferences.getBoolean(prefs, MiscPreferences.WEAR_DYNAMIC_ACCENT, theme)) {
                "expressive"
            } else {
                "normal"
            }
            val treatment = SurfaceColorTreatment.fromPreference(
                    treatmentValue, default = SurfaceColorTreatment.EXPRESSIVE)
            // The watch seeds the Material engine only under Balanced; "Most vibrant" and the
            // others build from the raw accent there too.
            val seed = if (treatment.materialVariant != null && source == AlbumAccentSource.BALANCED) {
                AlbumSeedExtraction.seedOf(picture)
            } else {
                null
            }
            val normal = FaceScopedPreferences.getString(prefs, MiscPreferences.WEAR_NORMAL_COLOR, theme)
                    .takeUnless { it.isBlank() }
                    ?.let { runCatching { Color.parseColor(it) }.getOrNull() }
                    ?: NEUTRAL_WATCH_ACCENT
            return SurfacePaletteResolver.derive(
                    treatment,
                    ColorModifier.fromPreference(
                            FaceScopedPreferences.getString(prefs, MiscPreferences.WEAR_COLOR_MODIFIER, theme)),
                    colors.primary,
                    colors.secondary ?: PaletteTransforms.sameHueTone(colors.primary, .42f),
                    colors.tertiary ?: PaletteTransforms.sameHueTone(colors.primary, .68f),
                    normal,
                    FaceScopedPreferences.getInt(prefs, MiscPreferences.WEAR_COLOR_HUE_SHIFT, theme).toFloat(),
                    true,
                    seed,
                    colors.backdrop,
                    colors.highlight
            ).primary
        } finally {
            if (picture !== art) picture.recycle()
        }
    }
}
