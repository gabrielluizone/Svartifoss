package com.svartifoss.snfell.watch.view.panel

import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import androidx.palette.graphics.Palette
import com.svartifoss.snfell.common.AlbumAccentSource
import com.svartifoss.snfell.common.SwatchInfo
import com.svartifoss.snfell.common.color.AlbumSeedExtraction
import com.svartifoss.snfell.common.companionCandidates
import com.svartifoss.snfell.common.selectBackdropColour
import com.svartifoss.snfell.common.selectHighlightColour
import com.svartifoss.snfell.common.selectPrimaryAccent
import com.svartifoss.snfell.watch.theme.selectAlbumCompanionColors
import java.util.concurrent.Executors

/**
 * The one place the watch turns a cover into its raw album triad.
 *
 * The player, the queue, the lyrics screen and the panel screens each carried a copy of this -
 * Palette, the shared accent selection, the companion ordering, a same-hue fallback - and the
 * copies agreed only because each said it matched the others. A Material You treatment adds a
 * second extraction (the cover's Material seed, [AlbumSeedExtraction]) that every one of them
 * would have had to learn; it lives here instead, once.
 *
 * The seed is only computed when [withMaterialSeed] asks for it: it is a quantization pass of its
 * own, and nothing reads it unless a Material You treatment is selected somewhere.
 */
object AlbumPaletteExtraction {

    private val executor = Executors.newSingleThreadExecutor { runnable ->
        Thread(runnable, "album-palette").apply {
            isDaemon = true
            priority = Thread.NORM_PRIORITY - 1
        }
    }

    private val mainHandler = Handler(Looper.getMainLooper())

    /**
     * The raw triad for [art], or null when the cover yields no colour and there is no
     * [fallbackPrimary]. Synchronous and slow enough to matter: call it off the main thread.
     */
    fun extract(
            art: Bitmap,
            source: AlbumAccentSource,
            withMaterialSeed: Boolean,
            fallbackPrimary: Int? = null
    ): PanelTriad? {
        val palette = Palette.from(art).generate()
        // Named tonal swatches first (Palette picks them to be distinct from each other),
        // population-ranked raw swatches only as a fallback: two of the most populous swatches are
        // often near-duplicate shades of the same dominant hue, which used to make Expressive
        // collapse into Original's single-hue look far more often than a genuinely monochromatic
        // cover would justify.
        val preferredColors = listOfNotNull(
                palette.vibrantSwatch,
                palette.mutedSwatch,
                palette.lightVibrantSwatch,
                palette.darkVibrantSwatch,
                palette.lightMutedSwatch,
                palette.darkMutedSwatch,
                palette.dominantSwatch
        ).map { it.rgb }.distinct()
        val swatches = palette.swatches.map { SwatchInfo(it.rgb, it.population) }
        // Only trust the vibrant swatch when it covers a meaningful share of the artwork (or when
        // the user asked for vibrant regardless) - see AlbumAccentSelection.
        val primary = selectPrimaryAccent(
                palette.vibrantSwatch?.let { SwatchInfo(it.rgb, it.population) },
                swatches,
                source
        ) ?: preferredColors.firstOrNull() ?: fallbackPrimary ?: return null
        val ranked = swatches.sortedByDescending { it.population }.map { it.rgb }
        val companions = selectAlbumCompanionColors(
                primary, companionCandidates(primary, preferredColors + ranked, swatches))
        return PanelTriad(
                primary,
                companions.secondary ?: PanelAppearanceResolver.albumToneFallback(primary, .42f),
                companions.tertiary ?: PanelAppearanceResolver.albumToneFallback(primary, .68f),
                materialSeed = if (withMaterialSeed) AlbumSeedExtraction.seedOf(art) else null,
                backdrop = selectBackdropColour(swatches),
                highlight = selectHighlightColour(swatches))
    }

    /**
     * [extract] on a background thread, answered on the main thread. A cover that cannot be read
     * (recycled under us) answers with the [fallbackPrimary] triad rather than not at all, so a
     * caller waiting to paint is never left waiting.
     */
    fun extractAsync(
            art: Bitmap,
            source: AlbumAccentSource,
            withMaterialSeed: Boolean,
            fallbackPrimary: Int,
            onResolved: (PanelTriad) -> Unit
    ) {
        executor.execute {
            val triad = try {
                if (art.isRecycled) null else extract(art, source, withMaterialSeed, fallbackPrimary)
            } catch (e: RuntimeException) {
                null
            } ?: fallbackTriad(fallbackPrimary)
            mainHandler.post { onResolved(triad) }
        }
    }

    /** The triad for a static accent: the accent and two same-hue tones, no invented hue. */
    fun fallbackTriad(accent: Int): PanelTriad = PanelTriad(
            accent,
            PanelAppearanceResolver.albumToneFallback(accent, .42f),
            PanelAppearanceResolver.albumToneFallback(accent, .68f))
}
