package com.svartifoss.snfell.screenshots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.ContextThemeWrapper
import android.view.View
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The miniature's own panels, over a dark cover and over pale grounds. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class PanelPreviewScreenshotTest {

    private fun cover(vararg colors: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawRect(0f, 0f, 300f, 300f, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 300f, colors.map { it.toInt() }.toIntArray(), null, Shader.TileMode.CLAMP)
        })
        return bitmap
    }

    @Test
    fun panels() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val dark = cover(0xFF2B1B4A, 0xFFC4566B, 0xFFF2A65A)
        val pale = cover(0xFFF6F1E7, 0xFFDCE7EE)
        val looks = listOf(
                Triple("dark", dark, mapOf<String, Any?>()),
                Triple("leather", dark, mapOf<String, Any?>("wear_overlay_backdrop_style" to "leather")),
                Triple("sand", dark, mapOf<String, Any?>("wear_overlay_backdrop_style" to "sand")),
                Triple("paper", pale, mapOf<String, Any?>("wear_overlay_backdrop_style" to "paper")),
                Triple("clear", pale, mapOf<String, Any?>("wear_overlay_backdrop_style" to "transparent",
                        "album_art_dim_strength" to 0, "wear_color_treatment" to "album")))
        val shots = listOf(
                Triple("wear_volume_layout", "edge", mapOf<String, Any?>()),
                Triple("wear_volume_layout", "ring", mapOf<String, Any?>("wear_volume_style" to "spectrum")),
                Triple("wear_volume_layout", "meter", mapOf<String, Any?>("wear_volume_style" to "tonal")),
                Triple("wear_volume_layout", "basalt", mapOf<String, Any?>()),
                Triple("wear_seek_layout", "edge", mapOf<String, Any?>()),
                Triple("wear_seek_layout", "timeline", mapOf<String, Any?>("wear_seek_style" to "pill")),
                Triple("wear_seek_layout", "dial", mapOf<String, Any?>("wear_seek_style" to "shadow")),
                Triple("wear_quick_panel_style", "glass", mapOf<String, Any?>()),
                Triple("wear_quick_panel_style", "material", mapOf<String, Any?>()),
                Triple("wear_quick_panel_style", "slab", mapOf<String, Any?>()),
                Triple("wear_queue_style", "glass", mapOf<String, Any?>()),
                Triple("wear_queue_style", "material", mapOf<String, Any?>()),
                Triple("wear_queue_style", "outline", mapOf<String, Any?>()),
                Triple("wear_queue_style", "route", mapOf<String, Any?>()))
        val size = 300
        val sheet = Bitmap.createBitmap(size * shots.size, size * looks.size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF2A2A2E.toInt()) }
        val preview = WatchPreviewView(ContextThemeWrapper(app, R.style.AppTheme)).apply {
            setModerationPreviewMode(true)
            val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, size, size)
        }
        looks.forEachIndexed { row, (_, art, theme) ->
            preview.setNowPlaying(art, "Harbour Lights", "The Long Weekend")
            shots.forEachIndexed { column, (key, value, more) ->
                preview.showPreference(key, value, theme + more)
                canvas.save()
                canvas.translate(column * size.toFloat(), row * size.toFloat())
                preview.draw(canvas)
                canvas.restore()
            }
        }
        File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile", "preview_sheet.png")
                .apply { parentFile?.mkdirs() }.outputStream().use {
                    sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
    }

    /** Every scene as the miniature draws it, to look for frames made for a square screen. */
    @Test
    fun scenes() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val art = cover(0xFF2B1B4A, 0xFFC4566B, 0xFFF2A65A)
        val size = 260
        val across = 8
        val keys = com.svartifoss.snfell.common.scene.SceneFaces.KEYS.sorted()
        val sheet = Bitmap.createBitmap(size * across, (size + 20) * ((keys.size + across - 1) / across),
                Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF7A7A7E.toInt()) }
        val name = Paint().apply { color = -1; textSize = 15f }
        keys.forEachIndexed { index, key ->
            val preview = WatchPreviewView(ContextThemeWrapper(app, R.style.AppTheme)).apply {
                setModerationPreviewMode(true)
                val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
                measure(exactly, exactly)
                layout(0, 0, size, size)
                setNowPlaying(art, "Harbour Lights", "The Long Weekend")
                showPreference("wear_screen_face", key)
            }
            canvas.save()
            canvas.translate(index % across * size.toFloat(), index / across * (size + 20f))
            preview.draw(canvas)
            canvas.drawText(key, 6f, size + 14f, name)
            canvas.restore()
        }
        File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile", "scenes_sheet.png")
                .apply { parentFile?.mkdirs() }.outputStream().use {
                    sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
    }

    /** The quick panel in every style, on black and on a pale cover. */
    @Test
    fun quickPanels() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val styles = listOf("glass", "material", "slab", "light", "minimal", "outline", "neon", "outline_album",
                "ink", "dot", "ghost", "mist", "frost", "terminal", "tonal", "mono")
        val size = 260
        val sheet = Bitmap.createBitmap(size * 8, (size + 20) * 4, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF7A7A7E.toInt()) }
        val name = Paint().apply { color = -1; textSize = 15f }
        listOf(cover(0xFF2B1B4A, 0xFFC4566B, 0xFFF2A65A) to mapOf<String, Any?>(),
                cover(0xFFF6F1E7, 0xFFDCE7EE) to mapOf<String, Any?>(
                        "wear_overlay_backdrop_style" to "transparent", "album_art_dim_strength" to 0,
                        "wear_color_treatment" to "album")).forEachIndexed { half, (art, theme) ->
            val preview = WatchPreviewView(ContextThemeWrapper(app, R.style.AppTheme)).apply {
                setModerationPreviewMode(true)
                val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
                measure(exactly, exactly)
                layout(0, 0, size, size)
                setNowPlaying(art, "Harbour Lights", "The Long Weekend")
            }
            styles.forEachIndexed { index, style ->
                preview.showPreference("wear_quick_panel_style", style, theme)
                canvas.save()
                canvas.translate(index % 8 * size.toFloat(), (half * 2 + index / 8) * (size + 20f))
                preview.draw(canvas)
                canvas.drawText(style, 6f, size + 14f, name)
                canvas.restore()
            }
        }
        File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile", "quick_sheet.png")
                .apply { parentFile?.mkdirs() }.outputStream().use {
                    sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
    }
}
