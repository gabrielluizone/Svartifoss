package com.svartifoss.snfell.common.scene

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.annotation.FontRes
import androidx.core.content.res.ResourcesCompat
import com.svartifoss.snfell.common.FlexTypefaceCache
import com.svartifoss.snfell.common.FlexTypefaces
import com.svartifoss.snfell.common.WatchTypography

/**
 * One family as a scene wants it. [family] is a key of the font picker. [width] is in percent, and
 * [opticalSize] is the size of the text the letters should be shaped for, for the families that
 * have those.
 */
data class SceneFont(
        val family: String,
        val weight: Int = 400,
        val width: Float = 100f,
        val opticalSize: Float? = null,
        val italic: Boolean = false,
        /**
         * What was moved of Google Sans Flex. Its width is a part of the drawn one, so that a text
         * that is drawn wide or narrow still is.
         */
        val axes: WatchTypography.FlexAxes? = null
) {
    /** How wide the letters are, in percent. */
    val drawnWidth: Float get() = axes?.let { width * it.width / WatchTypography.FLEX_WIDTH_DEFAULT } ?: width

    /** The size they are shaped for. */
    val shapedFor: Float?
        get() = axes?.opticalSize?.takeIf { it != WatchTypography.FLEX_OPTICAL_SIZE_DEFAULT } ?: opticalSize
}

interface SceneFonts {
    /**
     * What [text] is drawn with: [font], or Google Sans at the same weight when [font] lacks one of
     * the letters. A line is never half in each.
     */
    fun typefaceFor(font: SceneFont, text: String): Typeface
}

/**
 * The fonts of the app a scene is drawn in. Both apps carry the families of the scenes, each under
 * resource ids of its own.
 */
class AppSceneFonts(
        context: Context,
        /** The file of a family, or null for one that is not in the app. */
        private val file: (String) -> Int?,
        /** How the app loads any family of the picker, or null for Google Sans. */
        private val plain: (String) -> Typeface?,
        @FontRes private val regular: Int,
        @FontRes private val bold: Int
) : SceneFonts {
    private val context = context.applicationContext
    private val facts = HashMap<Int, FontFacts>()
    private val made = FlexTypefaceCache<Typeface>(maxEntries = 32)

    private val googleSans by lazy { loaded(regular) }
    private val googleSansBold by lazy { loaded(bold) }

    override fun typefaceFor(font: SceneFont, text: String): Typeface {
        val resource = fileOf(font)
        return when {
            // A family of the system, or a font the user brought and may replace by another one.
            resource == null -> styled(plain(font.family) ?: googleSans, font)
            factsOf(resource).draws(text) -> made.getOrLoad(font.toString()) { make(font, resource) }
            else -> styled(googleSans, font.copy(family = GOOGLE_SANS))
        }
    }

    private fun make(font: SceneFont, @FontRes resource: Int): Typeface {
        val settings = factsOf(resource).settings(font.weight, font.drawnWidth, font.shapedFor, font.axes)
                // One look is all there is of it.
                ?: return styled(plain(font.family) ?: googleSans, font)
        // Before Android 8 no font can be drawn at another weight than its file's, and most of these
        // files start at a hairline.
        return runCatching {
            FlexTypefaces.buildFamily(context, font.family, resource,
                    if (font.weight >= BOLD_FROM) bold else regular,
                    font.weight.coerceIn(1, 1000), font.italic, settings)
        }.getOrNull() ?: styled(googleSans, font.copy(family = GOOGLE_SANS))
    }

    private fun styled(base: Typeface?, font: SceneFont): Typeface = when {
        // Google Sans comes in two weights, and the lines in between read better in the real one.
        font.family == GOOGLE_SANS && font.weight >= BOLD_FROM && !font.italic ->
            googleSansBold ?: bolded(base)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
            Typeface.create(base, font.weight.coerceIn(1, 1000), font.italic)
        font.weight >= BOLD_FROM -> bolded(base)
        else -> base ?: Typeface.DEFAULT
    }

    private fun bolded(base: Typeface?): Typeface = Typeface.create(base, Typeface.BOLD)

    private fun loaded(@FontRes font: Int): Typeface? =
            runCatching { ResourcesCompat.getFont(context, font) }.getOrNull()

    private fun fileOf(font: SceneFont): Int? =
            if (font.family == GOOGLE_SANS) null else file(font.family)

    private fun factsOf(@FontRes font: Int): FontFacts = synchronized(facts) {
        facts.getOrPut(font) {
            runCatching {
                FontFacts.read { context.resources.openRawResource(font) }
            }.getOrDefault(FontFacts.NONE)
        }
    }

    companion object {
        const val GOOGLE_SANS = "google_sans"
        private const val BOLD_FROM = 550
    }
}
