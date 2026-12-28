package com.svartifoss.snfell.common

import android.graphics.Bitmap

/**
 * Image operations that travel with a cover, including the neighbouring queue cards.
 * A veil belongs to the backdrop. Square also blurs only the space behind its sharp inset.
 * Zero means the operation is off, so a radius edit invalidates only pictures that use it.
 */
data class CoverTreatment(
        val filter: AlbumArtFilter = AlbumArtFilter.NONE,
        val frostRadius: Float = 0f,
        val blurRadius: Float = 0f
) {
    companion object {
        fun resolve(style: PlayerBackgroundStyle, filter: String?, radius: Float) = CoverTreatment(
                resolveAlbumArtFilter(filter, style),
                if (style.frostedEdges) radius else 0f,
                if (style == PlayerBackgroundStyle.BLUR ||
                        style == PlayerBackgroundStyle.BLURRED_BLACK_AND_WHITE) radius else 0f)
    }

    /** These two operations cannot be expressed as an ImageView colour filter. */
    fun prepare(source: Bitmap): Bitmap {
        val base = if (frostRadius > 0f) FrostedEdges.compose(source, frostRadius) else source
        return if (filter == AlbumArtFilter.PIXEL) CoverPixels.compose(base) else base
    }

    /** [prepared] already includes any frost and 8-bit treatment. */
    fun finish(prepared: Bitmap): Bitmap {
        val tinted = if (filter == AlbumArtFilter.PIXEL) prepared else filter.applyTo(prepared)
        return if (blurRadius > 0f) BitmapBlur.blur(tinted, blurRadius) else tinted
    }

    fun applyTo(source: Bitmap): Bitmap = finish(prepare(source))
}
