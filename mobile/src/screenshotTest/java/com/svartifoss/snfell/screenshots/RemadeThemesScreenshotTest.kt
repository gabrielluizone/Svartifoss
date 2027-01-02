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
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import java.io.File
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The six layouts that came back from the archive, one sheet for each: on every sample cover, paused,
 * without a song or a cover, with long and short names, without their ground and their extras, in
 * another cover shape, always on, and their panels.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class RemadeThemesScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startEmpty() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
        SampleSongChoice.choose(context, SampleSong.FIRST)
    }

    @Test
    fun vinyl() = sheet("vinyl")

    @Test
    fun halo() = sheet("halo")

    @Test
    fun aurora() = sheet("aurora")

    @Test
    fun eclipse() = sheet("eclipse")

    @Test
    fun spectrum() = sheet("spectrum")

    @Test
    fun depth() = sheet("depth")

    private class Shot(
            val song: SampleSong = SampleSong.SUNSET, val title: String = song.title, val artist: String = song.artist,
            val heard: Float = .42f, val playing: Boolean = true, val cover: Boolean = true,
            val surface: PreviewSurface = PreviewSurface.PLAYER, val white: Boolean = false,
            val set: Map<String, Any> = emptyMap())

    private fun sheet(face: String) {
        val covers = SampleSong.entries.associateWith { SampleCovers.draw(it, COVER) }
        val white = Bitmap.createBitmap(COVER, COVER, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFFFFFFF.toInt()) }
        val sheet = Bitmap.createBitmap(WATCH * COLUMNS, WATCH * ((SHOTS.size + COLUMNS - 1) / COLUMNS), Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF2A2A2E.toInt()) }
        SHOTS.forEachIndexed { index, shot ->
            wear(face, shot.set)
            val preview = preview()
            val cover = if (shot.white) white else covers.getValue(shot.song)
            preview.setNowPlaying(cover.takeIf { shot.cover }, shot.title, shot.artist)
            preview.setPlayback(shot.playing, (shot.heard * LENGTH_MS).toLong(), LENGTH_MS)
            preview.showPreviewSurface(shot.surface)
            preview.refresh()
            canvas.save()
            canvas.translate((index % COLUMNS * WATCH).toFloat(), (index / COLUMNS * WATCH).toFloat())
            preview.draw(canvas)
            canvas.restore()
        }
        OUTPUT.mkdirs()
        File(OUTPUT, "remade_$face.png").outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
        check(face in SceneFaces.KEYS)
    }

    private fun wear(face: String, settings: Map<String, Any>) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().putString("wear_screen_face", face).apply {
            settings.forEach { (key, value) ->
                if (value is Boolean) putBoolean("$key@$face", value) else putString("$key@$face", "$value")
            }
        }.commit()
    }

    private fun preview() = WatchPreviewView(ContextThemeWrapper(context, R.style.AppTheme)).apply {
        setModerationPreviewMode(true)
        val exactly = View.MeasureSpec.makeMeasureSpec(WATCH, View.MeasureSpec.EXACTLY)
        measure(exactly, exactly)
        layout(0, 0, WATCH, WATCH)
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        const val COVER = 480
        const val WATCH = 450
        const val COLUMNS = 5
        const val LENGTH_MS = 236_000L

        val SHOTS = SampleSong.entries.map { Shot(it) } + listOf(
                Shot(heard = .02f),
                Shot(heard = .97f),
                Shot(SampleSong.FERN, playing = false),
                Shot(SampleSong.STAIRS, cover = false),
                Shot(SampleSong.BLOOM, title = "The Day We Drove to the End of the Coast and Back Again, Pt. 2",
                        artist = "Somebody & The Long Weekend Orchestra"),
                Shot(SampleSong.CITRUS, title = "7", artist = "X"),
                Shot(SampleSong.PAPER, title = "夜の音楽と雨の降る街", artist = "東京事変", playing = false),
                Shot(SampleSong.FERN, set = mapOf("wear_scene_ground" to false)),
                Shot(SampleSong.FERN, set = mapOf("wear_scene_details" to false)),
                Shot(SampleSong.CLAY, set = mapOf("wear_scene_ground" to false, "album_art_style" to "blur")),
                Shot(SampleSong.CLAY, set = mapOf("wear_cover_shape" to "cookie")),
                Shot(SampleSong.CLAY, set = mapOf("wear_cover_shape" to "square")),
                Shot(surface = PreviewSurface.AOD),
                Shot(SampleSong.PAPER, surface = PreviewSurface.AOD, heard = .8f,
                        title = "The Day We Drove to the End of the Coast and Back Again, Pt. 2"),
                Shot(SampleSong.CITRUS, surface = PreviewSurface.VOLUME),
                Shot(SampleSong.FERN, surface = PreviewSurface.QUICK_PANEL),
                Shot(SampleSong.BLOOM, surface = PreviewSurface.QUEUE),
                Shot(SampleSong.PAPER, surface = PreviewSurface.SEEK),
                Shot(SampleSong.SMOKE, surface = PreviewSurface.VOLUME),
                Shot(SampleSong.PAPER, surface = PreviewSurface.QUICK_PANEL),
                Shot(SampleSong.SMOKE, surface = PreviewSurface.QUEUE),
                Shot(SampleSong.CLAY, set = mapOf("wear_show_up_next_pill" to true)),
                Shot(title = "White Album", artist = "Nobody", white = true),
                Shot(title = "White Album", artist = "Nobody", white = true, playing = false),
                Shot(title = "White Album", artist = "Nobody", white = true,
                        set = mapOf("wear_scene_ground" to false, "album_art_style" to "cover")),
                Shot(SampleSong.PAPER, set = mapOf("wear_scene_ground" to false, "album_art_style" to "cover")),
                Shot(title = "White Album", artist = "Nobody", white = true, surface = PreviewSurface.QUEUE))
    }
}
