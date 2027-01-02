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
import com.svartifoss.snfell.common.pieces.LayoutKits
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
                    val strip = Bitmap.createBitmap(SIZE * LayoutKits.ALL.size, SIZE, Bitmap.Config.ARGB_8888)
                    LayoutKits.ALL.forEachIndexed { at, (name, kit) ->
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
