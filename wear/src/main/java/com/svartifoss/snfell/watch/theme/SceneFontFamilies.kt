package com.svartifoss.snfell.watch.theme

import android.content.Context
import android.graphics.Typeface
import androidx.compose.ui.text.font.AndroidFont
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontLoadingStrategy
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.scene.AppSceneFonts
import com.svartifoss.snfell.common.scene.SceneFont
import com.svartifoss.snfell.common.scene.SceneFonts

private var shared: SceneFonts? = null

/**
 * The fonts the layouts of `common/scene` are drawn in. One set of them for the whole app, since
 * each family takes memory.
 */
@Synchronized
fun watchSceneFonts(context: Context): SceneFonts {
    val app = context.applicationContext
    return shared ?: AppSceneFonts(app, ::bundledFontFile, { watchFontTypeface(app, it) },
            R.font.google_sans_regular, R.font.google_sans_bold).also { shared = it }
}

/**
 * The family [key] at its real weights, for the menus and panels around one of those layouts.
 *
 * [watchFontFamily] draws a variable family at the weight its file starts at, which is right for
 * Inter and a thin line for most of the families these layouts use.
 */
fun sceneFontFamily(key: String?): FontFamily =
        sceneFontFamily(key ?: AppSceneFonts.GOOGLE_SANS, watchFontFamily(key))

/**
 * [shown] is what the app draws [key] with at this moment. That is Google Sans while the family is
 * on its way from the phone, and another one after it, or after the user replaces their own font.
 */
internal fun sceneFontFamily(key: String, shown: FontFamily): FontFamily =
        FontFamily(WEIGHTS.map { SceneFontEntry(key, it, shown) })

/** Each is made only when a text asks for it. */
private val WEIGHTS = listOf(FontWeight.Light, FontWeight.Normal, FontWeight.Medium,
        FontWeight.SemiBold, FontWeight.Bold)

private class SceneFontEntry(
        val key: String, override val weight: FontWeight, private val shown: FontFamily
) : AndroidFont(FontLoadingStrategy.Blocking, SceneFontLoader, FontVariation.Settings()) {
    override val style = FontStyle.Normal

    // Compose keeps loaded fonts by equality for as long as the app runs, and a new one of these is
    // made on every read. Without [shown], the stand-in would be kept after the font has arrived.
    override fun equals(other: Any?): Boolean =
            other is SceneFontEntry && other.key == key && other.weight == weight && other.shown === shown

    override fun hashCode(): Int = key.hashCode() * 31 + weight.hashCode()
}

private object SceneFontLoader : AndroidFont.TypefaceLoader {
    override fun loadBlocking(context: Context, font: AndroidFont): Typeface? =
            (font as? SceneFontEntry)?.let {
                watchSceneFonts(context).typefaceFor(SceneFont(it.key, it.weight.weight), text = "")
            }

    override suspend fun awaitLoad(context: Context, font: AndroidFont): Typeface? =
            loadBlocking(context, font)
}
