package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.Looper
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.watch.view.face.FaceSong
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceListener
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceState
import com.svartifoss.snfell.watch.view.face.ScenePlayerFace
import com.svartifoss.snfell.watch.view.face.SceneStudio
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * What is written on a photo, a note and a ticket that lie askew, on a watch as large as the
 * TicWatch Pro 5, and the change of a song in Instant frame by frame: the photo on top leaves with
 * its names and the one under it is on top.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w233dp-h233dp-round-xhdpi")
class AskewTextScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private var face by mutableStateOf("instant")
    private var state by mutableStateOf(NowPlayingFaceState())
    private var started = false

    @Test
    fun textOnThingsThatLieAskew() {
        for (key in listOf("instant", "lamplight", "ticket")) {
            open(key, song(0))
            shoot("askew_$key")
            open(key, song(3))
            shoot("askew_${key}_long")
            open(key, NowPlayingFaceState(idle = true, idleMessage = "Nothing playing"))
            shoot("askew_${key}_message")
            open(key, song(0).copy(ambient = true, clockText = "10:09"))
            shoot("askew_${key}_aod")
        }
    }

    @Test
    fun aSongGivesWayToTheNext() {
        open("instant", song(0))
        shoot("deal_0")
        next(song(1))
        assertEquals("the one that leaves is over the next one", 2, SceneStudio.cards.size)
        for ((name, ms) in listOf("deal_1" to 180L, "deal_2" to 130L, "deal_3" to 120L)) {
            advance(ms)
            shoot(name)
        }
        advance(1_000)
        assertEquals(1, SceneStudio.cards.size)
        shoot("deal_4")

        // Two in a hurry, and back to the first of them.
        next(song(2))
        advance(150)
        next(song(0))
        assertEquals(3, SceneStudio.cards.size)
        advance(120)
        shoot("deal_hurry")
        advance(1_500)
        next(song(2))
        advance(200)
        assertEquals(song(2).title, SceneStudio.deal.top?.shown?.song?.title)
        shoot("deal_back")
        advance(1_500)
        assertTrue(SceneStudio.deal.top!!.returned)
        assertEquals(1, SceneStudio.cards.size)
        shoot("deal_back_end")
    }

    /** With the change of covers switched off nothing flies. */
    @Test
    fun withoutTheChangeTheNextSongIsThere() {
        open("instant", song(0).copy(albumArtFade = false))
        next(song(1).copy(albumArtFade = false))
        assertEquals(1, SceneStudio.cards.size)
        assertEquals(song(1).title, SceneStudio.cards.single().shown.song.title)
    }

    private fun open(key: String, with: NowPlayingFaceState) {
        if (!started) {
            started = true
            compose.mainClock.autoAdvance = false
            compose.setContent {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black)) {
                    ScenePlayerFace(face, state, NoOpListener)
                }
            }
        }
        compose.runOnIdle { face = key }
        next(with)
        advance(3_000)
    }

    /** Hands the face its next state and waits for the pictures, which a thread of their own makes. */
    private fun next(with: NowPlayingFaceState) {
        compose.runOnIdle {
            state = with
            Snapshot.sendApplyNotifications()
        }
        if (with.ambient) return advance(200)
        // What a change is given to settle in.
        advance(160)
        val title = with.song?.title.orEmpty()
        val limit = System.currentTimeMillis() + 30_000
        fun made() = SceneStudio.shown?.let { it.scene === SceneFaces.of(face)!!.scene && it.song.title == title } == true
        while (!made() && System.currentTimeMillis() < limit) {
            Thread.sleep(10)
            shadowOf(Looper.getMainLooper()).idle()
        }
        assertTrue("The pictures of $face were not made", made())
        advance(16)
    }

    private fun advance(ms: Long) {
        var left = ms
        while (left > 0) {
            compose.mainClock.advanceTimeBy(minOf(left, 16L))
            left -= 16L
        }
        compose.waitForIdle()
    }

    private fun shoot(name: String) = compose.onRoot().captureRoboImage(File(OUTPUT, "$name.png").path)

    private fun song(index: Int): NowPlayingFaceState {
        val at = SONGS[index]
        val after = SONGS[(index + 1) % SONGS.size]
        return NowPlayingFaceState(
                title = at.title, artist = at.artist, song = FaceSong(at.title, at.artist, at.accent, true),
                idle = false, playing = true, progress = .42f, positionMs = 96_000L, durationMs = 228_000L,
                showTrackTime = true, accentColor = at.accent, secondaryAccentColor = at.second,
                tertiaryAccentColor = at.third, progressColor = at.accent, artistColor = at.accent,
                albumArt = at.cover.asImageBitmap(), upNextTitle = after.title, upNextCover = after.cover)
    }

    private class Sample(val title: String, val artist: String, val accent: Int, val second: Int, val third: Int) {
        val cover: Bitmap by lazy {
            Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                val paint = Paint(Paint.ANTI_ALIAS_FLAG)
                paint.shader = LinearGradient(0f, 0f, 0f, 400f, third, second, Shader.TileMode.CLAMP)
                canvas.drawRect(0f, 0f, 400f, 400f, paint)
                paint.shader = null
                paint.color = accent
                canvas.drawCircle(200f, 210f, 96f, paint)
                paint.color = third
                canvas.drawRect(0f, 280f, 400f, 400f, paint)
            }
        }
    }

    private object NoOpListener : NowPlayingFaceListener {
        override fun onCenterTouchDown() = Unit
        override fun onPlayPauseTap() = Unit
        override fun onPlayButtonTap() = Unit
        override fun onCenterDoubleTap() = Unit
        override fun onCenterLongPress() = Unit
        override fun onSkipPreviousTap() = Unit
        override fun onSkipNextTap() = Unit
        override fun onSkipPreviousHold() = Unit
        override fun onSkipNextHold() = Unit
        override fun onMiniButtonTap(slotCode: Int) = Unit
        override fun onMiniButtonLongPress(slotCode: Int) = Unit
        override fun onQueueTap() = Unit
        override fun onVolumeTap() = Unit
        override fun onOverflowTap() = Unit
        override fun onSwipeUp() = Unit
        override fun onSwipeDown() = Unit
        override fun onSwipeLeft() = Unit
        override fun onSeek(fraction: Float) = Unit
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")
        val SONGS = listOf(
                Sample("Harbour Lights", "The Long Weekend", 0xFFFFC46B.toInt(), 0xFFE0558A.toInt(), 0xFF4A2670.toInt()),
                Sample("Left on the Table", "Northbound Choir", 0xFFF4D9B0.toInt(), 0xFFD9733E.toInt(), 0xFF5A2415.toInt()),
                Sample("Ultraviolet", "Kite & Comet", 0xFFE6D5FF.toInt(), 0xFF8257E6.toInt(), 0xFF22104F.toInt()),
                Sample("An Unusually Long Song Title That Has To Fit", "A Band With A Long Name Too",
                        0xFFBFF2DC.toInt(), 0xFF2E9C7B.toInt(), 0xFF0B3A33.toInt()))
    }
}
