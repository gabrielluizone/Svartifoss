package com.svartifoss.snfell.common

import android.content.Context
import android.content.res.Resources
import android.graphics.Typeface
import android.graphics.fonts.Font
import android.graphics.fonts.FontFamily
import android.graphics.fonts.FontStyle
import android.os.Build
import androidx.annotation.FontRes
import androidx.annotation.RequiresApi
import java.io.File

/**
 * Builds Google Sans Flex at one set of axis values, for the watch and for the phone's preview.
 *
 * Flex has Latin letters only. The plain Google Sans, which both apps also carry, has Cyrillic,
 * Greek and many other scripts, so from Android 10 it draws the letters Flex lacks. Before, the
 * system's font did, and in Compose always in its regular weight: a Russian title was thinner than
 * the Latin ones around it.
 *
 * One of these is slow to make, and a new one has every text it draws measured and rasterized again.
 * Keep them in a [FlexTypefaceCache].
 */
object FlexTypefaces {
    /** The three fonts, which each app has under its own resource ids. */
    class Files(@FontRes val flex: Int, @FontRes val regular: Int, @FontRes val bold: Int)

    /** Null where the platform has no variable fonts. Throws when it refuses [settings]. */
    fun build(
            context: Context,
            files: Files,
            spec: WatchTypography.TextSpec,
            axes: WatchTypography.FlexAxes,
            settings: String
    ): Typeface? {
        // Said outright, or the fonts that stand in are asked for in the file's own weight, 400.
        val weight = spec.weight.coerceIn(1, 1000)
        return when {
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> WithStandIn.build(
                    context.resources, files.flex,
                    if (WatchTypography.flexLooksBold(spec, axes)) files.bold else files.regular,
                    weight, spec.italic, settings)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                Typeface.Builder(file(context, files.flex))
                        .setFontVariationSettings(settings)
                        .setWeight(weight)
                        .setItalic(spec.italic)
                        .build()
            else -> null
        }
    }

    @RequiresApi(Build.VERSION_CODES.Q)
    private object WithStandIn {
        fun build(
                resources: Resources,
                @FontRes flex: Int,
                @FontRes standIn: Int,
                weight: Int,
                italic: Boolean,
                settings: String
        ): Typeface {
            val slant = if (italic) FontStyle.FONT_SLANT_ITALIC else FontStyle.FONT_SLANT_UPRIGHT
            val drawn = Font.Builder(resources, flex)
                    .setFontVariationSettings(settings)
                    .setWeight(weight)
                    .setSlant(slant)
                    .build()
            // Declared at the line's weight, so that the platform does not embolden it. It has no
            // slanted version and says so, which makes the platform slant it with the line.
            val other = Font.Builder(resources, standIn)
                    .setWeight(weight)
                    .setSlant(FontStyle.FONT_SLANT_UPRIGHT)
                    .build()
            return Typeface.CustomFallbackBuilder(FontFamily.Builder(drawn).build())
                    .addCustomFallback(FontFamily.Builder(other).build())
                    .setStyle(FontStyle(weight, slant))
                    .build()
        }
    }

    private var extracted: File? = null

    /**
     * The Flex font as a file, copied out of the app once. Before Android 10 a variable font could
     * only be opened from one.
     */
    @Synchronized
    fun file(context: Context, @FontRes flex: Int): File {
        extracted?.takeIf { it.length() > 0L }?.let { return it }
        val target = File(context.applicationContext.cacheDir, "google_sans_flex_variable.ttf")
        if (!target.exists() || target.length() == 0L) {
            context.resources.openRawResource(flex).use { input ->
                target.outputStream().use { output -> input.copyTo(output) }
            }
        }
        extracted = target
        return target
    }
}
