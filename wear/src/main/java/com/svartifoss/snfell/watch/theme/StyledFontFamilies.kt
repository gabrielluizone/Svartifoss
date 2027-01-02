package com.svartifoss.snfell.watch.theme

import android.content.Context
import android.graphics.Typeface
import android.os.Build
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.svartifoss.snfell.common.WatchTypography

/** The families that Compose has a light and a heavy file of, or that the system makes one of. */
private val WITH_WEIGHTS = setOf(
        "roboto", "google_sans", "google_sans_flex", "poppins", "montserrat", "serif", "monospace", "cursive")

/**
 * Off until Snafell has seen it: "OutThere", a theme in the gallery, chose the heaviest title and the
 * watch has always drawn it light, so its look changes with this.
 */
private const val FOLLOWS_WEIGHT = false

/**
 * The family [key] with the weight and the slant that [spec] has for one text.
 *
 * Most families of the app are one file each, and [watchFontFamily] tells Compose that it is the
 * regular and the bold one, so that a heading never falls back to another family. That left Compose
 * with nothing to answer a chosen weight with, and the ones of the system come as a finished
 * typeface, which takes no slant either. So both settings did nothing on the layouts written in
 * Compose, while Classic and the phone's preview followed them. This asks the system for the heavier
 * or the slanted letters, as those two do.
 *
 * A text whose weight and slant nobody chose is drawn as it always was.
 */
fun watchFontFamily(key: String?, spec: WatchTypography.TextSpec): FontFamily {
    val shown = watchFontFamily(key)
    if (key == null || key in WITH_WEIGHTS) return shown
    val weight = if (FOLLOWS_WEIGHT) spec.weight.coerceIn(1, 1000) else 400
    // Compose slants the letters of a file by itself.
    if (weight == 400 && (!spec.italic || bundledFontFile(key) != null)) return shown
    // The plain one is for what borrows the family of a text but not its weight, as the table of
    // Metadata does.
    return FontFamily(StyledFont(key, weight, spec.italic, shown),
            StyledFont(key, 400, italic = false, shown))
}

private class StyledFont(
        val key: String, val weightOfText: Int, val italic: Boolean, private val shown: FontFamily
) : AndroidFont(FontLoadingStrategy.Blocking, StyledFontLoader, FontVariation.Settings()) {
    // What the text asks for, so that Compose adds nothing to it.
    override val weight = FontWeight(weightOfText)
    override val style = if (italic) FontStyle.Italic else FontStyle.Normal

    // Compose keeps loaded fonts by equality. Without [shown], the stand-in for a family that is on
    // its way from the phone would be kept after it has arrived.
    override fun equals(other: Any?): Boolean = other is StyledFont && other.key == key &&
            other.weightOfText == weightOfText && other.italic == italic && other.shown === shown

    override fun hashCode(): Int = (key.hashCode() * 31 + weightOfText) * 2 + if (italic) 1 else 0
}

private object StyledFontLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? {
        val asked = font as? StyledFont ?: return null
        val base = watchFontTypeface(context, asked.key)
        return when {
            asked.weightOfText == 400 -> if (asked.italic) Typeface.create(base, Typeface.ITALIC) else base
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.P ->
                Typeface.create(base, asked.weightOfText, asked.italic)
            else -> Typeface.create(base, when {
                asked.weightOfText >= 600 && asked.italic -> Typeface.BOLD_ITALIC
                asked.weightOfText >= 600 -> Typeface.BOLD
                asked.italic -> Typeface.ITALIC
                else -> Typeface.NORMAL
            })
        }
    }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface? = loadBlocking(context, font)
}
