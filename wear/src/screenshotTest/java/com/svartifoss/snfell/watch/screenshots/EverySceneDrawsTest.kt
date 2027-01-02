package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.scene.SceneColors
import com.svartifoss.snfell.common.scene.SceneCover
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.common.scene.ScenePen
import com.svartifoss.snfell.watch.theme.watchSceneFonts
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Draws every drawn layout on the screens watches have, with the covers, songs and moments that are
 * out of the ordinary, and only asks that nothing throws: a layout that does closes the app, and on
 * the 384 and 432 pixel screens Choir did. No pictures come of it.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class)
class EverySceneDrawsTest {

    private val pen = ScenePen(watchSceneFonts(ApplicationProvider.getApplicationContext()))
    private val colors = SceneColors(0xFFF2A65A.toInt(), 0xFFC4566B.toInt(), 0xFF6D5BA8.toInt())

    private fun cover(width: Int, height: Int = width) = SceneCover(
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).apply { eraseColor(0xFFC4566B.toInt()) })

    @Test
    fun onEveryScreen() = eachScene(SCREENS.map { Case(it, cover(300)) })

    @Test
    fun withEveryCover() = eachScene(
            listOf(null, cover(1), cover(64), cover(454), cover(640, 360)).map { Case(450, it) })

    @Test
    fun inEveryShape() = eachScene(CoverShape.values().map { Case(450, cover(300), it) })

    private class Case(val screen: Int, val cover: SceneCover?, val shape: CoverShape? = null) {
        override fun toString() = "$screen px, cover ${cover?.bitmap?.width}, $shape"
    }

    private fun eachScene(cases: List<Case>) {
        val failures = mutableListOf<String>()
        for (key in SceneFaces.KEYS) for (case in cases) {
            try {
                draw(key, case)
            } catch (e: Exception) {
                failures += "$key on $case: $e at ${e.stackTrace.firstOrNull { "snfell" in it.className }}"
            }
        }
        check(failures.isEmpty()) { failures.joinToString("\n") }
    }

    private fun draw(key: String, case: Case) {
        val face = SceneFaces.of(key)!!
        val canvas = Canvas(Bitmap.createBitmap(case.screen, case.screen, Bitmap.Config.ARGB_8888))
        for ((title, artist) in listOf("Harbour Lights" to "The Quiet Tides", "" to "", LONG to LONG)) {
            val song = face.song(title, artist, case.cover, colors, case.screen / WIDTH_DP,
                    titleInk = null, artistInk = null, showTitle = true, showArtist = true,
                    coverShape = case.shape)
            val pictures = face.scene.prepare(song, pen)
            for (heard in listOf(0f, .42f, 1f, null)) {
                val now = SceneMoment().also {
                    it.title = title
                    it.artist = artist
                    it.isMessage = title.isEmpty()
                    it.progress = heard
                    it.durationMs = if (heard == null) 0L else 228_000L
                    it.positionMs = ((heard ?: 0f) * 228_000L).toLong()
                    it.playing = heard != 1f
                    it.flow = if (it.playing) 1f else .5f
                    it.seconds = 12.3f
                    it.clock = "10:09".takeIf { heard != 0f }
                    it.colors = colors
                    it.next = case.cover.takeIf { heard == 1f }
                }
                pen.on(canvas, case.screen.toFloat()) {
                    pictures.draw(pen, now)
                    pictures.drawCard(pen, now)
                    pictures.drawOver(pen, now)
                    face.scene.drawAlwaysOn(pen, now)
                }
                pictures.lines(now) ?: face.scene.lines(now)
            }
        }
    }

    private companion object {
        val SCREENS = listOf(320, 360, 384, 390, 396, 400, 408, 416, 432, 438, 450, 454, 456, 466, 480)
        const val WIDTH_DP = 225f
        const val LONG = "An Unusually Long Song Title That Never Seems To Come To An End, Live"
    }
}
