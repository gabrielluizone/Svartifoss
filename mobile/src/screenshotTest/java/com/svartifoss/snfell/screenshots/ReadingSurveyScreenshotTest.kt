package com.svartifoss.snfell.screenshots

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.view.ContextThemeWrapper
import android.view.View
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Every layout on every cover, to read each of them. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class ReadingSurveyScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    private class Cover(val name: String, val art: Bitmap, val title: String, val artist: String)

    private val covers by lazy {
        listOf(Cover("white", Bitmap.createBitmap(480, 480, Bitmap.Config.ARGB_8888).apply { eraseColor(-1) },
                "Blank Page", "Nobody Yet")) +
                listOf(SampleSong.PAPER, SampleSong.CITRUS, SampleSong.SUNSET, SampleSong.STAIRS, SampleSong.CLAY,
                        SampleSong.BLOOM, SampleSong.FERN, SampleSong.SMOKE)
                        .map { Cover(it.name.lowercase(), SampleCovers.draw(it, 480), it.title, it.artist) }
    }

    @Test fun asShipped() = sheet("faces", FACES, covers) { shipped() }

    @Test fun onBareCover() = sheet("bare", FACES, covers) { face -> shipped(); bare(face) }

    private val six = listOf("vinyl", "halo", "aurora", "eclipse", "spectrum", "depth")

    @Test fun remade() {
        sheet("remade", six, covers.take(5)) { shipped() }
        sheet("remade_cover", six, covers) { face ->
            shipped(); bare(face)
            PreferenceManager.getDefaultSharedPreferences(context).edit().putBoolean("wear_scene_ground@$face", false).commit()
        }
    }

    @Test fun paused() = sheet("paused", FACES, covers.take(4), playing = false) { face -> shipped(); bare(face) }

    @Test fun pickedProgress() = sheet("picked", FACES, covers.take(4)) { face ->
        shipped(); bare(face); edit("wear_progress_color_mode@$face" to "custom", "wear_progress_custom_color@$face" to "#FFC928",
                "wear_progress_color_mode" to "custom", "wear_progress_custom_color" to "#FFC928",
                "wear_transport_style@$face" to if (face in listOf("kitkat", "material")) "accent_outline" else "filled")
    }

    @Test fun pickedAll() = sheet("picked_all", FACES, covers.take(4)) { face ->
        shipped(); bare(face); edit("wear_color_treatment" to "normal", "wear_color_treatment@$face" to "normal",
                "wear_normal_color" to "#FFC928", "wear_normal_color@$face" to "#FFC928")
    }

    private fun edit(vararg values: Pair<String, String>) = PreferenceManager.getDefaultSharedPreferences(context).edit()
            .apply { values.forEach { putString(it.first, it.second) } }.commit().let { }

    @Test fun scenes() {
        SceneFaces.KEYS.toList().chunked(18).forEachIndexed { index, faces ->
            sheet("scenes$index", faces, covers.take(5)) { shipped() }
            sheet("scenes_bare$index", faces, covers.take(4)) { face -> shipped(); bare(face) }
        }
    }

    @Test fun washes() = sheet("washes", listOf("poster", "studio", "bloom", "vignette", "velvet", "noir", "mesh", "expressive"), covers.take(4)) { style ->
        PreferenceManager.getDefaultSharedPreferences(context).edit().putString("wear_screen_face", "poster").commit()
        shipped()
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString("wear_background_layers@poster", "1|w.$style|f.bold.100.album").commit()
    }

    @Test fun community() {
        val profiles = File("../docs/themes").listFiles { file -> file.name.endsWith(".json") && file.name != "index.json" }!!
                .sortedBy { it.name }.map { JSONObject(it.readText()) }
        sheet("community", profiles.indices.map { "$it" }, covers) { index ->
            shipped()
            val profile = profiles[index.toInt()]
            val face = profile.getString("baseFace")
            val settings = profile.getJSONObject("settings")
            PreferenceManager.getDefaultSharedPreferences(context).edit().apply {
                putString("wear_screen_face", face)
                for (key in settings.keys()) {
                    when (val value = settings.getJSONObject(key).get("value")) {
                        is Boolean -> putBoolean("$key@$face", value)
                        is Int -> putInt("$key@$face", value)
                        else -> putString("$key@$face", value.toString())
                    }
                }
            }.commit()
        }
    }

    private fun sheet(name: String, faces: List<String>, covers: List<Cover>, playing: Boolean = true,
                      dress: (String) -> Unit) {
        val sheet = Bitmap.createBitmap(CELL * faces.size, CELL * covers.size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        faces.forEachIndexed { column, face ->
            PreferenceManager.getDefaultSharedPreferences(context).edit().clear()
                    .putString("wear_screen_face", face).commit()
            dress(face)
            val preview = WatchPreviewView(ContextThemeWrapper(context, R.style.AppTheme))
            val exactly = View.MeasureSpec.makeMeasureSpec(CELL, View.MeasureSpec.EXACTLY)
            preview.measure(exactly, exactly)
            preview.layout(0, 0, CELL, CELL)
            covers.forEachIndexed { row, cover ->
                preview.setNowPlaying(cover.art, cover.title, cover.artist)
                preview.setPlayback(playing, 83_000L, 236_000L)
                val picture = Bitmap.createBitmap(CELL, CELL, Bitmap.Config.ARGB_8888)
                preview.draw(Canvas(picture))
                canvas.drawBitmap(picture, (column * CELL).toFloat(), (row * CELL).toFloat(), null)
            }
        }
        val output = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile").apply { mkdirs() }
        File(output, "survey_$name.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** What the phone has on a new install, with the clock on everywhere. */
    private fun shipped() {
        val face = PreferenceManager.getDefaultSharedPreferences(context).getString("wear_screen_face", "")
        val settings = JSONObject(context.resources.openRawResource(R.raw.default_config).bufferedReader()
                .use { it.readText() }).getJSONObject("preferences")
        PreferenceManager.getDefaultSharedPreferences(context).edit().apply {
            for (key in settings.keys()) {
                when (val value = settings.getJSONObject(key).get("value")) {
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            putString("wear_screen_face", face)
            putBoolean("always_show_time@$face", true)
        }.commit()
    }

    /** A theme of someone who wants the cover as it is. */
    private fun bare(face: String) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString("album_art_style@$face", "cover")
                .putBoolean("dim_album_art@$face", false)
                .remove("album_art_dim_strength@$face")
                .putInt("album_art_dim_strength", 0).putInt("album_art_dim_strength@$face", 0)
                .putString("wear_accent_floor@$face", "off")
                .putString("wear_background_layers@$face", "1").commit()
    }

    private companion object {
        const val CELL = 260
        val FACES = listOf("classic", "matejdro", "expressive", "material", "poster", "studio", "immersive", "carousel",
                "chat", "split", "note", "verse", "metadata", "artist", "ribbon", "frame", "now_playing", "kitkat")
    }
}
