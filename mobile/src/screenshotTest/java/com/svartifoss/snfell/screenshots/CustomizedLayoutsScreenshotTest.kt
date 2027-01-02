package com.svartifoss.snfell.screenshots

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.view.ContextThemeWrapper
import android.view.View
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.pieces.LayoutPieces
import com.svartifoss.snfell.view.watchface.PreviewActionIcon
import com.svartifoss.snfell.view.watchface.PreviewButtonIcons
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import java.io.File
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Every layout as it comes and as four people with strong opinions would have it. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class CustomizedLayoutsScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)

    private fun line(name: String, font: String, color: String?, vararg more: Pair<String, Any>): Map<String, Any> =
            mapOf<String, Any>("wear_${name}_font" to font) +
                    (if (color == null) emptyMap() else mapOf(
                            "wear_${name}_color_mode" to "custom", "wear_${name}_custom_color" to color)) +
                    more.associate { (key, value) -> "wear_${name}_$key" to value }

    private val kits: List<Pair<String, Map<String, Any>>> = listOf(
            "default" to emptyMap(),
            // A page of cream paper, in an old serif and two inks.
            "paper" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "hidden",
                    "wear_background_layers" to "1|f.flood.188.custom.#F4E8D0|f.flood.188.custom.#F4E8D0",
                    "dim_album_art" to false, "album_art_filter" to "sepia",
                    "wear_edge_progress_visible" to false, "wear_internal_progress_visible" to true,
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#B3261E") +
                    line("title", "playfair", "#2A1B12", "font_italic" to true, "font_weight" to 900) +
                    line("artist", "playfair", "#B3261E", "text_case" to "uppercase", "font_tracking" to 8) +
                    line("clock", "playfair", "#2A1B12") + line("track_time", "playfair", null),
            // The cover in blue ink behind it, and a wide heavy title that glows.
            "neon" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "blur",
                    "wear_background_layers" to "1|s.full_filter.120.custom.#0A0A3C",
                    "album_art_filter" to "cyanotype",
                    "wear_edge_progress_visible" to true, "wear_progress_style" to "dots",
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#39FFB6") +
                    line("title", "google_sans_flex", "#FFFFFF", "font_weight" to 900, "font_flex_width" to 140,
                            "shadow_style" to "neon", "shadow_color_mode" to "custom", "shadow_custom_color" to "#FF2BD6") +
                    line("artist", "space_mono", "#39FFB6", "text_case" to "lowercase") +
                    line("clock", "orbitron", "#FF2BD6") + line("track_time", "space_mono", null),
            // The cover as it is, in big squares, and letters in boxes.
            "poster" to mapOf<String, Any>("wear_scene_ground" to false, "album_art_style" to "cover",
                    "wear_background_layers" to "1", "dim_album_art" to false, "album_art_filter" to "pixel",
                    "wear_edge_progress_visible" to true, "wear_progress_style" to "dashed",
                    "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#FFE600") +
                    line("title", "archivo_black", "#FFE600", "text_bg_style" to "block",
                            "text_bg_color_mode" to "custom", "text_bg_custom_color" to "#101010") +
                    line("artist", "archivo_black", "#101010", "text_bg_style" to "block",
                            "text_bg_color_mode" to "custom", "text_bg_custom_color" to "#FFE600") +
                    line("clock", "archivo_black", "#FFFFFF") + line("track_time", "archivo_black", null),
            // As large, heavy and spaced as the settings go, which must still stay on the screen.
            "largest" to mapOf<String, Any>("always_show_time" to true, "wear_track_time_mode" to "always",
                    "wear_mini_buttons_mode" to "always", "wear_edge_progress_visible" to true) +
                    line("title", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160, "font_tracking" to 14, "text_mode" to "wrap5", "outline_style" to "bold") +
                    line("artist", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160, "font_tracking" to 14, "text_mode" to "shrink") +
                    line("clock", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160) +
                    line("track_time", "google_sans_flex", null, "font_weight" to 900, "font_flex_width" to 150,
                            "font_scale" to 160))

    @Test fun part0() = draw(0)
    @Test fun part1() = draw(1)

    private fun draw(part: Int) {
        ship()
        OUTPUT.mkdirs()
        val cover = SampleCovers.draw(SampleSong.SUNSET, 480)
        val preview = WatchPreviewView(ContextThemeWrapper(context, R.style.AppTheme)).apply {
            setModerationPreviewMode(true)
            val exactly = View.MeasureSpec.makeMeasureSpec(SIZE, View.MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, SIZE, SIZE)
            setNowPlaying(cover, SampleSong.SUNSET.title, SampleSong.SUNSET.artist)
            setPlayback(true, 83_000L, 236_000L)
            val dot = PreviewActionIcon(Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
                Canvas(this).drawCircle(24f, 24f, 18f, Paint(1).apply { color = Color.WHITE })
            }, tintable = true)
            setSourceGlyph(dot.bitmap, true)
            setButtonIcons(PreviewButtonIcons(listOf(dot, dot, dot), (0..3).associateWith { dot }, emptyMap()))
        }
        LayoutPieces.facesOf(ThemeAppearance.ALLOWED_BASE_FACES)
                .filterIndexed { index, _ -> index % 2 == part }
                .forEach { face ->
                    val strip = Bitmap.createBitmap(SIZE * kits.size, SIZE, Bitmap.Config.ARGB_8888)
                    kits.forEachIndexed { at, (name, kit) ->
                        wear(face, kit)
                        val long = name == "largest"
                        preview.setNowPlaying(cover,
                                if (long) LayoutPieces.LONG_TITLE else SampleSong.SUNSET.title,
                                if (long) LayoutPieces.LONG_ARTIST else SampleSong.SUNSET.artist)
                        preview.showPreviewSurface(PreviewSurface.PLAYER)
                        val picture = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
                        preview.draw(Canvas(picture))
                        Canvas(strip).drawBitmap(picture, (at * SIZE).toFloat(), 0f, null)
                    }
                    File(OUTPUT, "custom_$face.png").outputStream()
                            .use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
                }
    }

    /** What a new install has. */
    private fun ship() {
        val settings = JSONObject(File("src/main/res/raw/default_config.json").readText()).getJSONObject("preferences")
        prefs.edit().clear().apply {
            for (key in settings.keys()) when (val value = settings.getJSONObject(key).get("value")) {
                is Boolean -> putBoolean(key, value)
                else -> putString(key, value.toString())
            }
        }.commit()
        shipped = HashMap(prefs.all)
    }

    private lateinit var shipped: Map<String, Any?>
    private var worn: Set<String> = emptySet()

    private fun wear(face: String, settings: Map<String, Any>) {
        prefs.edit().apply {
            fun put(key: String, value: Any?) {
                when (value) {
                    null -> remove(key)
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            worn.forEach { put(it, shipped[it]) }
            putString("wear_screen_face", face)
            // The one setting here that no layout has for itself.
            val named = settings.mapKeys { (key, _) -> if (FaceScopedPreferences.isScoped(key)) "$key@$face" else key }
            named.forEach { (key, value) -> put(key, value) }
            worn = named.keys
        }.commit()
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        const val SIZE = 320
    }
}
