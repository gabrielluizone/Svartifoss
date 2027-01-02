package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.ViewGroup
import androidx.preference.PreferenceManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import java.io.File
import java.time.Duration
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowSystemClock

/** Eight seconds of each of the six, frame by frame. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class RemadeThemesFilmScreenshotTest {
    @Test
    fun films() {
        listOf("vinyl" to SampleSong.FERN, "halo" to SampleSong.BLOOM, "aurora" to SampleSong.FERN,
                "eclipse" to SampleSong.SUNSET, "spectrum" to SampleSong.CITRUS, "depth" to SampleSong.CLAY).forEach { (face, song) ->
            film(face, song)
        }
    }

    private fun film(face: String, song: SampleSong) {
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        PreferenceManager.getDefaultSharedPreferences(activity).edit().clear().putString("wear_screen_face", face).commit()
        val preview = WatchPreviewView(ContextThemeWrapper(activity, R.style.AppTheme))
        activity.setContentView(preview, ViewGroup.LayoutParams(SIDE, SIDE))
        Shadows.shadowOf(Looper.getMainLooper()).idle()
        preview.setNowPlaying(SampleCovers.draw(song, 480), song.title, song.artist)
        val picture = Bitmap.createBitmap(SIDE, SIDE, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        fun draw(heard: Float, playing: Boolean) {
            preview.setPlayback(playing, (heard * LENGTH_MS).toLong(), LENGTH_MS)
            canvas.drawColor(0xFF17171A.toInt())
            preview.draw(canvas)
        }
        // Its pictures are made on another thread.
        repeat(60) {
            draw(.2f, true)
            Thread.sleep(50)
            Shadows.shadowOf(Looper.getMainLooper()).idle()
        }
        val folder = File(OUTPUT, "film/$face").apply { mkdirs() }
        for (frame in 0 until FRAMES) {
            ShadowSystemClock.advanceBy(Duration.ofMillis(1000L / RATE))
            Shadows.shadowOf(Looper.getMainLooper()).idle()
            // The last stretch is paused, and then it goes on.
            val paused = frame in FRAMES * 6 / 10 until FRAMES * 8 / 10
            val played = if (frame < FRAMES * 6 / 10) frame else if (paused) FRAMES * 6 / 10 else frame - FRAMES * 2 / 10
            draw(.2f + .6f * played / (FRAMES * .8f), !paused)
            File(folder, "%03d.jpg".format(frame)).outputStream().use { picture.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        const val SIDE = 400
        const val RATE = 20
        const val FRAMES = 180
        const val LENGTH_MS = 236_000L
    }
}
