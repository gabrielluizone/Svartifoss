package com.svartifoss.snfell.common.color

import android.graphics.Bitmap
import android.os.Build

/**
 * A cover's Material seed, extracted the way `WallpaperColors.fromBitmap` extracts it for
 * Android's media controls: scaled down to at most 112 x 112 pixels' worth of area with a
 * nearest-neighbour scale (no filtering, so no colour is blended into existence), then quantized
 * by [QuantizerCelebi] and scored by [MaterialSeed].
 *
 * Synchronous and a few tens of milliseconds on a watch: call it off the main thread, once per
 * cover, and only when a Material You treatment is in use - nothing else reads the result.
 */
object AlbumSeedExtraction {

    /** The seed for [bitmap], or null when it cannot be read (recycled, or no pixel access). */
    fun seedOf(bitmap: Bitmap?): Int? {
        if (bitmap == null || bitmap.isRecycled) return null
        return try {
            val readable = softwareCopy(bitmap) ?: return null
            val (width, height) = MaterialSeed.optimalSize(readable.width, readable.height)
            val scaled = if (width == readable.width && height == readable.height) {
                readable
            } else {
                Bitmap.createScaledBitmap(readable, width, height, false)
            }
            val pixels = IntArray(width * height)
            scaled.getPixels(pixels, 0, width, 0, 0, width, height)
            if (scaled !== readable && scaled !== bitmap) scaled.recycle()
            if (readable !== bitmap) readable.recycle()
            MaterialSeed.fromPixels(pixels)
        } catch (e: RuntimeException) {
            // A bitmap recycled on another thread mid-read, or an allocation the system refused:
            // no seed, and the treatment falls back to the Palette accent.
            null
        }
    }

    /** Hardware bitmaps refuse pixel reads; everything else is read as it is. */
    private fun softwareCopy(bitmap: Bitmap): Bitmap? =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    bitmap.config == Bitmap.Config.HARDWARE) {
                bitmap.copy(Bitmap.Config.ARGB_8888, false)
            } else {
                bitmap
            }
}
