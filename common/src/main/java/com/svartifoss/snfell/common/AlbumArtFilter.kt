package com.svartifoss.snfell.common

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Paint

private fun photoMatrix(
        saturation: Float = 1f,
        contrast: Float = 1f,
        brightness: Float = 0f,
        redScale: Float = 1f,
        greenScale: Float = 1f,
        blueScale: Float = 1f,
        redOffset: Float = 0f,
        greenOffset: Float = 0f,
        blueOffset: Float = 0f
): FloatArray {
    val inverse = 1f - saturation
    val r = 0.213f * inverse
    val g = 0.715f * inverse
    val b = 0.072f * inverse
    val contrastOffset = 127.5f * (1f - contrast) + brightness
    return floatArrayOf(
            (r + saturation) * contrast * redScale, g * contrast * redScale,
            b * contrast * redScale, 0f, contrastOffset + redOffset,
            r * contrast * greenScale, (g + saturation) * contrast * greenScale,
            b * contrast * greenScale, 0f, contrastOffset + greenOffset,
            r * contrast * blueScale, g * contrast * blueScale,
            (b + saturation) * contrast * blueScale, 0f, contrastOffset + blueOffset,
            0f, 0f, 0f, 1f, 0f)
}

/**
 * Maps the picture's luminance onto a straight line from [shadow] to [highlight] (both `0xRRGGBB`):
 * a two-ink print. Still one 4x5 matrix, so it costs the watch exactly what any other filter does.
 */
private fun duotoneMatrix(shadow: Int, highlight: Int): FloatArray {
    fun channel(color: Int, shift: Int) = ((color shr shift) and 0xFF).toFloat()
    fun row(shift: Int): List<Float> {
        val low = channel(shadow, shift)
        val span = (channel(highlight, shift) - low) / 255f
        return listOf(.299f * span, .587f * span, .114f * span, 0f, low)
    }
    return (row(16) + row(8) + row(0) + listOf(0f, 0f, 0f, 1f, 0f)).toFloatArray()
}

/**
 * Lightweight photo-editor treatments for album artwork. The same 4x5 matrices feed Android
 * Views on the watch and Canvas in the phone preview, so a filter never becomes a second bitmap
 * pipeline that can drift between the two devices.
 */
enum class AlbumArtFilter(
        val preferenceValue: String,
        val matrixValues: FloatArray?
) {
    NONE("none", null),
    MONOCHROME("monochrome", photoMatrix(saturation = 0f)),
    WARM("warm", photoMatrix(saturation = 1.08f, contrast = 1.04f,
            redScale = 1.09f, blueScale = .91f, redOffset = 5f)),
    COOL("cool", photoMatrix(saturation = 1.04f, contrast = 1.03f,
            redScale = .92f, greenScale = 1.02f, blueScale = 1.10f, blueOffset = 5f)),
    GOLDEN("golden", photoMatrix(saturation = 1.12f, contrast = 1.04f, brightness = 3f,
            redScale = 1.12f, greenScale = 1.04f, blueScale = .82f, redOffset = 7f)),
    ROSE("rose", photoMatrix(saturation = 1.02f, contrast = .98f, brightness = 4f,
            redScale = 1.10f, greenScale = .96f, blueScale = 1.02f, redOffset = 7f)),
    VINTAGE("vintage", photoMatrix(saturation = .72f, contrast = .92f, brightness = 5f,
            redScale = 1.08f, greenScale = 1.01f, blueScale = .84f,
            redOffset = 8f, greenOffset = 3f)),
    FADED("faded", photoMatrix(saturation = .70f, contrast = .78f, brightness = 13f,
            redScale = 1.04f, blueScale = .96f)),
    MATTE("matte", photoMatrix(saturation = .86f, contrast = .82f, brightness = 17f,
            redScale = 1.02f, blueScale = .98f)),
    VIVID("vivid", photoMatrix(saturation = 1.38f, contrast = 1.08f, brightness = 2f)),
    PUNCH("punch", photoMatrix(saturation = 1.20f, contrast = 1.24f, brightness = -4f)),
    PASTEL("pastel", photoMatrix(saturation = .76f, contrast = .78f, brightness = 20f,
            redScale = 1.04f, greenScale = 1.02f, blueScale = 1.06f)),
    SEPIA("sepia", floatArrayOf(
            .393f, .769f, .189f, 0f, 0f,
            .349f, .686f, .168f, 0f, 0f,
            .272f, .534f, .131f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f)),
    CYANOTYPE("cyanotype", floatArrayOf(
            .10f, .18f, .07f, 0f, -8f,
            .16f, .36f, .14f, 0f, 5f,
            .22f, .50f, .28f, 0f, 18f,
            0f, 0f, 0f, 1f, 0f)),
    TEAL_ORANGE("teal_orange", floatArrayOf(
            1.08f, .08f, -.10f, 0f, 5f,
            -.04f, 1.02f, .04f, 0f, 0f,
            -.08f, .14f, 1.02f, 0f, 4f,
            0f, 0f, 0f, 1f, 0f)),
    HIGH_CONTRAST("high_contrast", photoMatrix(saturation = 1.05f, contrast = 1.38f, brightness = -6f)),
    SOFT_LIGHT("soft_light", photoMatrix(saturation = .92f, contrast = .86f, brightness = 12f,
            redScale = 1.03f, blueScale = 1.02f)),
    NIGHT("night", photoMatrix(saturation = .82f, contrast = 1.12f, brightness = -13f,
            redScale = .82f, greenScale = .94f, blueScale = 1.16f, blueOffset = 7f)),
    MOSS("moss", photoMatrix(saturation = .86f, contrast = 1.02f,
            redScale = .84f, greenScale = 1.10f, blueScale = .82f,
            greenOffset = 7f)),
    LAVENDER("lavender", photoMatrix(saturation = .78f, contrast = .98f, brightness = 5f,
            redScale = 1.05f, greenScale = .90f, blueScale = 1.12f,
            redOffset = 5f, blueOffset = 8f)),
    CHERRY("cherry", photoMatrix(saturation = 1.16f, contrast = 1.06f,
            redScale = 1.14f, greenScale = .86f, blueScale = .92f,
            redOffset = 8f)),
    DEEP_SEA("deep_sea", photoMatrix(saturation = .92f, contrast = 1.10f, brightness = -4f,
            redScale = .76f, greenScale = 1.02f, blueScale = 1.16f,
            blueOffset = 9f)),
    DUST("dust", photoMatrix(saturation = .56f, contrast = .88f, brightness = 9f,
            redScale = 1.06f, greenScale = .98f, blueScale = .90f,
            redOffset = 7f, blueOffset = -2f)),
    BLEACH("bleach", photoMatrix(saturation = .18f, contrast = 1.28f, brightness = 8f)),
    MOONLIGHT("moonlight", photoMatrix(saturation = .62f, contrast = 1.08f, brightness = -12f,
            redScale = .78f, greenScale = .90f, blueScale = 1.20f, blueOffset = 10f)),
    DREAM("dream", photoMatrix(saturation = .68f, contrast = .72f, brightness = 24f,
            redScale = 1.06f, greenScale = 1.02f, blueScale = 1.10f)),
    INFRARED("infrared", floatArrayOf(
            .92f, -.18f, -.08f, 0f, 18f,
            .10f, .48f, -.04f, 0f, -4f,
            -.10f, -.06f, .58f, 0f, 28f,
            0f, 0f, 0f, 1f, 0f)),
    FOREST("forest", photoMatrix(saturation = 1.12f, contrast = 1.06f,
            redScale = .82f, greenScale = 1.12f, blueScale = .88f,
            greenOffset = 5f)),
    SILVER("silver", photoMatrix(saturation = .08f, contrast = 1.08f, brightness = 5f,
            redScale = 1.04f, greenScale = 1.02f, blueScale = 1.08f,
            blueOffset = 4f)),
    CANDY("candy", photoMatrix(saturation = 1.08f, contrast = .88f, brightness = 16f,
            redScale = 1.08f, greenScale = .94f, blueScale = 1.08f,
            redOffset = 8f, blueOffset = 8f)),
    PIXEL("pixel", null),
    NOIR("noir", photoMatrix(saturation = 0f, contrast = 1.42f, brightness = -10f)),
    SELENIUM("selenium", duotoneMatrix(0x1D1424, 0xF1E8EE)),
    INSTANT("instant", floatArrayOf(
            1.44f, -.06f, -.06f, 0f, -8f,
            -.12f, 1.38f, -.12f, 0f, -8f,
            -.02f, -.02f, 1.48f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f)),
    SLIDE_FILM("slide_film", floatArrayOf(
            1.13f, -.40f, -.04f, 0f, 63.7f,
            -.16f, 1.08f, -.05f, 0f, 24.7f,
            -.17f, -.56f, 1.60f, 0f, 35.6f,
            0f, 0f, 0f, 1f, 0f)),
    RETRO_COLOR("retro_color", floatArrayOf(
            1.91f, -.85f, -.09f, 0f, 11.8f,
            -.31f, 1.77f, -.11f, 0f, -70.4f,
            -.23f, -.75f, 1.85f, 0f, 31f,
            0f, 0f, 0f, 1f, 0f)),
    COCOA("cocoa", floatArrayOf(
            .60f, .35f, -.27f, 0f, 47.4f,
            -.04f, .86f, .15f, 0f, -37f,
            .24f, -.07f, .45f, 0f, -7.6f,
            0f, 0f, 0f, 1f, 0f)),
    TOY_CAMERA("toy_camera", photoMatrix(saturation = 1.34f, contrast = 1.28f, brightness = -6f,
            redScale = 1.04f, greenScale = 1.06f, blueScale = .90f, greenOffset = 4f)),
    NEGATIVE("negative", floatArrayOf(
            -1f, 0f, 0f, 0f, 255f,
            0f, -1f, 0f, 0f, 255f,
            0f, 0f, -1f, 0f, 255f,
            0f, 0f, 0f, 1f, 0f)),
    PEACH("peach", photoMatrix(saturation = .94f, contrast = .92f, brightness = 12f,
            redScale = 1.10f, greenScale = 1.0f, blueScale = .92f,
            redOffset = 10f, greenOffset = 4f)),
    MINT("mint", photoMatrix(saturation = .84f, contrast = .94f, brightness = 10f,
            redScale = .90f, greenScale = 1.08f, blueScale = 1.02f,
            greenOffset = 8f, blueOffset = 4f)),
    GLACIER("glacier", photoMatrix(saturation = .48f, contrast = 1.04f, brightness = 8f,
            redScale = .88f, greenScale = 1.0f, blueScale = 1.14f, blueOffset = 12f)),
    NEON("neon", photoMatrix(saturation = 1.70f, contrast = 1.18f, brightness = -8f,
            redScale = 1.06f, greenScale = .92f, blueScale = 1.10f)),
    AUTUMN("autumn", photoMatrix(saturation = 1.12f, contrast = 1.06f, brightness = -2f,
            redScale = 1.16f, greenScale = .98f, blueScale = .74f,
            redOffset = 6f, greenOffset = 2f)),
    BLOSSOM("blossom", photoMatrix(saturation = .82f, contrast = .90f, brightness = 14f,
            redScale = 1.12f, greenScale = .94f, blueScale = 1.04f,
            redOffset = 12f, blueOffset = 6f)),
    LAGOON("lagoon", duotoneMatrix(0x00303A, 0x8FFFE0)),
    DESERT("desert", photoMatrix(saturation = .58f, contrast = .94f, brightness = 8f,
            redScale = 1.12f, greenScale = 1.02f, blueScale = .80f,
            redOffset = 8f, greenOffset = 4f)),
    EMERALD("emerald", duotoneMatrix(0x02210F, 0x9CF5C2)),
    RUBY("ruby", duotoneMatrix(0x1C0007, 0xFF7E98)),
    GILDED("gilded", duotoneMatrix(0x2B1A05, 0xFFDB80)),
    AMBER("amber", duotoneMatrix(0x1A0C00, 0xFFB54D)),
    TERMINAL("terminal", duotoneMatrix(0x001400, 0x62FF86)),
    HAZE("haze", photoMatrix(saturation = .80f, contrast = .62f, brightness = 32f)),
    MIDNIGHT("midnight", photoMatrix(saturation = .70f, contrast = 1.20f, brightness = -26f,
            redScale = .70f, greenScale = .82f, blueScale = 1.18f, blueOffset = 6f)),
    VELVET("velvet", photoMatrix(saturation = 1.18f, contrast = 1.10f, brightness = -8f,
            redScale = 1.10f, greenScale = .80f, blueScale = 1.04f,
            redOffset = 4f, blueOffset = 6f)),
    HUE_SWAP("hue_swap", floatArrayOf(
            0f, 0f, 1f, 0f, 0f,
            1f, 0f, 0f, 0f, 0f,
            0f, 1f, 0f, 0f, 0f,
            0f, 0f, 0f, 1f, 0f)),
    CHROME("chrome", photoMatrix(saturation = .36f, contrast = 1.30f, brightness = -2f,
            redScale = .98f, greenScale = 1.0f, blueScale = 1.06f, blueOffset = 3f)),
    INDIGO("indigo", duotoneMatrix(0x0B0733, 0xAFBFFF)),
    POP_DUOTONE("pop_duotone", duotoneMatrix(0x2C0B40, 0xFF80C8));

    /** Lazily built because JVM policy tests inspect the matrices without Android graphics. */
    val androidColorFilter: ColorMatrixColorFilter? by lazy {
        matrixValues?.let { ColorMatrixColorFilter(ColorMatrix(it)) }
    }

    /** Bakes this filter into a bitmap for Compose-owned cover windows. */
    fun applyTo(source: Bitmap): Bitmap {
        // Not a colour change: the picture itself is drawn again.
        if (this == PIXEL) return CoverPixels.compose(source)
        val filter = androidColorFilter ?: return source
        val output = Bitmap.createBitmap(source.width, source.height, Bitmap.Config.ARGB_8888)
        Canvas(output).drawBitmap(source, 0f, 0f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            colorFilter = filter
        })
        return output
    }

    companion object {
        fun fromPreference(value: String?): AlbumArtFilter =
                entries.firstOrNull { it.preferenceValue == value } ?: NONE
    }
}

/**
 * Resolves the independent Filter layer while preserving old `album_art_style=filter_*` themes.
 * A deliberately chosen Filter wins over the legacy alias; `none` leaves structural monochrome
 * styles intact and otherwise means the old style's filter when reading an old configuration.
 */
fun resolveAlbumArtFilter(filterPreference: String?, style: PlayerBackgroundStyle): AlbumArtFilter =
        AlbumArtFilter.fromPreference(filterPreference).let { selected ->
            if (selected != AlbumArtFilter.NONE) selected else style.artworkFilter
        }
