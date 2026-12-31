package com.svartifoss.snfell.view.watchface

import android.graphics.Bitmap
import androidx.palette.graphics.Palette
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.SwatchInfo
import com.svartifoss.snfell.common.companionCandidates
import com.svartifoss.snfell.common.selectBackdropColour
import com.svartifoss.snfell.common.selectHighlightColour
import com.svartifoss.snfell.common.selectPrimaryAccent

/**
 * A cover's raw album colours, read the way the watch reads them (`AlbumPaletteExtraction` on the
 * watch): Palette, the shared accent selection, the companion ordering, and the two colours the
 * Backdrop and Highlight treatments lead with. Run it on [com.svartifoss.snfell.music.WatchCoverPicture]'s
 * picture, which is the one the watch reads, or the answer can differ from the wrist's.
 *
 * The Watch tab's preview and the app's own accent, when it follows the watch, both read here, so
 * the two cannot drift apart from each other.
 */
internal data class WatchAlbumColors(
        val primary: Int,
        val secondary: Int?,
        val tertiary: Int?,
        val backdrop: Int?,
        val highlight: Int?
) {
    companion object {
        /** The colours of [picture] under [source], or null when it has no colour at all. */
        fun read(picture: Bitmap, source: AlbumAccentSource): WatchAlbumColors? {
            val p = Palette.from(picture).generate()
            val preferredColors = listOfNotNull(
                    p.vibrantSwatch,
                    p.mutedSwatch,
                    p.lightVibrantSwatch,
                    p.darkVibrantSwatch,
                    p.lightMutedSwatch,
                    p.darkMutedSwatch,
                    p.dominantSwatch
            ).map { it.rgb }.distinct()
            val swatches = p.swatches.map { SwatchInfo(it.rgb, it.population) }
            val primary = selectPrimaryAccent(
                    p.vibrantSwatch?.let { SwatchInfo(it.rgb, it.population) },
                    swatches,
                    source
            ) ?: preferredColors.firstOrNull() ?: return null
            val albumColors = p.swatches.sortedByDescending { it.population }
                    .map { it.rgb }
                    .distinct()
            // Named tonal swatches first (Palette specifically chooses them to be distinct from
            // each other), population-ranked raw swatches only as a fallback - the watch's
            // selectAlbumCompanionColors ordering: two of the most populous swatches are often
            // near-duplicate shades of the same dominant hue.
            val companions = companionCandidates(primary, preferredColors + albumColors, swatches)
                    .distinct().filter { it != primary }
            return WatchAlbumColors(
                    primary,
                    companions.getOrNull(0),
                    companions.getOrNull(1),
                    selectBackdropColour(swatches),
                    selectHighlightColour(swatches))
        }
    }
}
