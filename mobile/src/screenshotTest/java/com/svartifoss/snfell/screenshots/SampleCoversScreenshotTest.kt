package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Looper
import android.view.ContextThemeWrapper
import android.view.View
import android.view.ViewGroup
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import java.util.concurrent.TimeUnit

/** The sample covers, and the same layouts on each of them. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class SampleCoversScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startEmpty() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
        SampleSongChoice.choose(context, SampleSong.FIRST)
    }

    @Test
    fun theCovers() {
        val sheet = Bitmap.createBitmap(COVER * 4, COVER * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        SampleSong.entries.forEachIndexed { index, song ->
            val cover = SampleCovers.draw(song, COVER)
            assertEquals(COVER, cover.width)
            canvas.drawBitmap(cover, (index % 4 * COVER).toFloat(), (index / 4 * COVER).toFloat(), null)
            val again = SampleCovers.draw(song, COVER)
            assertTrue("$song is drawn another way each time", cover.sameAs(again))
        }
        save(sheet, "sample_covers")
    }

    @Test
    fun oneThemeOnEveryCover() {
        for (face in FACES) {
            val sheet = Bitmap.createBitmap(WATCH * 4, WATCH * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheet)
            val preview = preview(WATCH)
            wear(face, preview)
            val seen = ArrayList<Bitmap>()
            SampleSong.entries.forEachIndexed { index, song ->
                SampleSongChoice.choose(context, song)
                preview.showChosenSample()
                val picture = picture(preview, WATCH)
                assertFalse("$face looks the same on $song", seen.any { it.sameAs(picture) })
                seen += picture
                canvas.drawBitmap(picture, (index % 4 * WATCH).toFloat(), (index / 4 * WATCH).toFloat(), null)
            }
            save(sheet, "sample_face_$face")
        }
    }

    /** Every theme on one cover, and all of them on the next one. */
    @Test
    fun everyThemeOnOneCover() {
        for (song in listOf(SampleSong.FIRST, SampleSong.PAPER)) {
            SampleSongChoice.choose(context, song)
            val sheet = Bitmap.createBitmap(SMALL * 6, SMALL * 2, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sheet)
            MANY_FACES.forEachIndexed { index, face ->
                val preview = preview(SMALL)
                wear(face, preview)
                canvas.drawBitmap(picture(preview, SMALL),
                        (index % 6 * SMALL).toFloat(), (index / 6 * SMALL).toFloat(), null)
            }
            save(sheet, "sample_themes_${song.name.lowercase()}")
        }
    }

    @Test
    fun theQueueAndTheQuickPanel() {
        val surfaces = listOf(WatchPreviewView.PreviewSurface.QUEUE, WatchPreviewView.PreviewSurface.QUICK_PANEL,
                WatchPreviewView.PreviewSurface.VOLUME, WatchPreviewView.PreviewSurface.AOD)
        val songs = listOf(SampleSong.CITRUS, SampleSong.SMOKE)
        val sheet = Bitmap.createBitmap(WATCH * surfaces.size, WATCH * songs.size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        val preview = preview(WATCH)
        songs.forEachIndexed { row, song ->
            SampleSongChoice.choose(context, song)
            surfaces.forEachIndexed { column, surface ->
                preview.showPreviewSurface(surface)
                canvas.drawBitmap(picture(preview, WATCH),
                        (column * WATCH).toFloat(), (row * WATCH).toFloat(), null)
            }
        }
        save(sheet, "sample_surfaces")
    }

    /** The preview of Instant as the sample cover is turned: one photo leaves and the next is on top. */
    @Test
    fun theNextPhotoIsDealt() {
        wear("instant", preview(WATCH))
        val activity = Robolectric.buildActivity(Activity::class.java).setup().get()
        val preview = WatchPreviewView(ContextThemeWrapper(activity, R.style.AppTheme))
        activity.setContentView(preview, ViewGroup.LayoutParams(WATCH, WATCH))
        val looper = shadowOf(Looper.getMainLooper())
        fun frames(count: Int, each: (Bitmap) -> Unit = {}) = repeat(count) {
            looper.idleFor(16, TimeUnit.MILLISECONDS)
            each(picture(preview, WATCH))
            // The pictures of a song are made on a thread of their own.
            Thread.sleep(8)
        }
        frames(60)
        assertTrue(preview.isShown)
        SampleSongChoice.choose(context, SampleSong.entries[1])
        preview.showChosenSample()
        val film = ArrayList<Bitmap>()
        frames(90) { film += it }
        val shown = film.indices.step(8).map { film[it] }.take(12)
        val sheet = Bitmap.createBitmap(WATCH * 6, WATCH * 2, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet)
        shown.forEachIndexed { index, picture ->
            canvas.drawBitmap(picture, (index % 6 * WATCH).toFloat(), (index / 6 * WATCH).toFloat(), null)
        }
        save(sheet, "deal_preview")
    }

    private fun wear(face: String, preview: WatchPreviewView) {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString("wear_screen_face", face).commit()
        preview.refresh()
    }

    private fun preview(size: Int) = WatchPreviewView(ContextThemeWrapper(context, R.style.AppTheme)).apply {
        setModerationPreviewMode(true)
        val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
        measure(exactly, exactly)
        layout(0, 0, size, size)
    }

    private fun picture(preview: WatchPreviewView, size: Int): Bitmap =
            Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888).also { preview.draw(Canvas(it)) }

    private fun save(picture: Bitmap, name: String) {
        OUTPUT.mkdirs()
        File(OUTPUT, "$name.png").outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        const val COVER = 480
        const val WATCH = 420
        const val SMALL = 300
        val FACES = listOf("classic", "expressive", "satellite", "instant", "lamplight")
        val MANY_FACES = listOf("classic", "expressive", "material", "vinyl", "halo", "satellite",
                "instant", "contour", "hoarfrost", "saddle", "carousel", "split")
    }
}
