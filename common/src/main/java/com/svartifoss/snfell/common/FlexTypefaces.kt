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
 * Builds Google Sans Flex at one set of axis values, for the watch and for the phone's preview, and
 * for the scenes any other variable family at a real weight.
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
                    weight, spec.italic, ownSlant = true, settings)
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.O ->
                fromFile(file(context, files.flex), weight, spec.italic, settings)
            else -> null
        }
    }

    /**
     * Any other family of ours at a weight and a width of its own, which only the scenes ask for.
     * Everywhere else a family is drawn as its file starts. [standIn] draws the letters it lacks.
     * [name] tells the families apart. Null where the platform has no variable fonts and for a font
     * without [settings].
     */
    fun buildFamily(
            context: Context,
            name: String,
            @FontRes family: Int,
            @FontRes standIn: Int,
            weight: Int,
            italic: Boolean,
            settings: String?
    ): Typeface? = when {
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q -> WithStandIn.build(
                context.resources, family, standIn, weight, italic, ownSlant = false, settings)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && settings != null ->
            fromFile(file(context, family, name), weight, italic, settings)
        else -> null
    }

    @RequiresApi(Build.VERSION_CODES.O)
    private fun fromFile(
            font: File, weight: Int, italic: Boolean, settings: String
    ): Typeface? = Typeface.Builder(font)
            .setFontVariationSettings(settings)
            .setWeight(weight)
            .setItalic(italic)
            .build()

    @RequiresApi(Build.VERSION_CODES.Q)
    private object WithStandIn {
        /** [ownSlant] false is a font with no slanted version, which the platform then slants. */
        fun build(
                resources: Resources,
                @FontRes font: Int,
                @FontRes standIn: Int,
                weight: Int,
                italic: Boolean,
                ownSlant: Boolean,
                settings: String?
        ): Typeface {
            val slant = if (italic) FontStyle.FONT_SLANT_ITALIC else FontStyle.FONT_SLANT_UPRIGHT
            val drawn = Font.Builder(resources, font)
                    .setFontVariationSettings(settings)
                    .setWeight(weight)
                    .setSlant(if (ownSlant) slant else FontStyle.FONT_SLANT_UPRIGHT)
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

    private val extracted = HashMap<String, File>()

    /**
     * A font as a file, copied out of the app once. Before Android 10 a variable font could only be
     * opened from one.
     */
    @Synchronized
    fun file(context: Context, @FontRes font: Int, name: String = WatchTypography.FLEX_FONT_KEY): File {
        extracted[name]?.takeIf { it.length() > 0L }?.let { return it }
        val target = File(context.applicationContext.cacheDir, "${name}_variable.ttf")
        if (!target.exists() || target.length() == 0L) {
            // Written beside it and renamed only once whole: a process killed mid-copy left a
            // truncated font that the size check took as good from then on.
            val partial = File(target.parentFile, target.name + ".tmp")
            context.resources.openRawResource(font).use { input ->
                partial.outputStream().use { output -> input.copyTo(output) }
            }
            if (!partial.renameTo(target)) {
                partial.copyTo(target, overwrite = true)
                partial.delete()
            }
        }
        extracted[name] = target
        return target
    }
}
