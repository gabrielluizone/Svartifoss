package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.AlbumColorMotion
import com.svartifoss.snfell.common.ResolvedBackgroundLayer

/** Only colors survive a track change here. The outgoing cover belongs to the artwork renderer. */
internal data class AlbumFaceColors(
        val accent: Int,
        val surface: Int,
        val secondary: Int,
        val tertiary: Int,
        val progress: Int,
        val progressSecondary: Int,
        val progressTertiary: Int,
        val artist: Int,
        val title: Int?,
        val clock: Int,
        val shade: Int,
        val layers: List<ResolvedBackgroundLayer>,
        val pill: Int,
        val pillText: Int
) {
    constructor(s: NowPlayingFaceState, progressSecondary: Int, progressTertiary: Int) : this(
            s.accentColor, s.materialSurfaceColor, s.secondaryAccentColor, s.tertiaryAccentColor,
            s.progressColor, progressSecondary, progressTertiary, s.artistColor, s.titleColor,
            s.clockColor, s.backdropShadingColor,
            s.backgroundLayers, s.upNextPillFill, s.upNextPillTextColor)

    fun applyTo(s: NowPlayingFaceState) = s.copy(
            accentColor = accent, materialSurfaceColor = surface, secondaryAccentColor = secondary,
            tertiaryAccentColor = tertiary, progressColor = progress, artistColor = artist,
            song = s.song?.copy(artistColor = artist), titleColor = title, clockColor = clock,
            backdropShadingColor = shade, backgroundLayers = layers, upNextPillFill = pill,
            upNextPillTextColor = pillText)

    fun towards(target: AlbumFaceColors, fraction: Float): AlbumFaceColors {
        fun mix(a: Int, b: Int) = AlbumColorMotion.blend(a, b, fraction)
        val background = if (layers == target.layers) layers else target.layers.mapIndexed { i, layer ->
            val previous = layers.getOrNull(i)
            when {
                layer is ResolvedBackgroundLayer.Shade && previous is ResolvedBackgroundLayer.Shade ->
                    layer.copy(color = mix(previous.color, layer.color))
                layer is ResolvedBackgroundLayer.Floor && previous is ResolvedBackgroundLayer.Floor ->
                    layer.copy(color = mix(previous.color, layer.color))
                else -> layer
            }
        }
        return AlbumFaceColors(
                mix(accent, target.accent), mix(surface, target.surface),
                mix(secondary, target.secondary), mix(tertiary, target.tertiary),
                mix(progress, target.progress), mix(progressSecondary, target.progressSecondary),
                mix(progressTertiary, target.progressTertiary), mix(artist, target.artist),
                if (title != null && target.title != null) mix(title, target.title) else target.title,
                mix(clock, target.clock), mix(shade, target.shade), background,
                mix(pill, target.pill), mix(pillText, target.pillText))
    }
}
