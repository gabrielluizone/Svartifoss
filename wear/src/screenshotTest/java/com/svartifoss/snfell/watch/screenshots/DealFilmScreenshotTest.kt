package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.graphics.BitmapFactory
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
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.watch.view.face.FaceSong
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceListener
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceState
import com.svartifoss.snfell.watch.view.face.ScenePlayerFace
import com.svartifoss.snfell.watch.view.face.SceneStudio
import java.io.File
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** The pictures and the film of this change, on the sample covers of the app. Not for master. */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w233dp-h233dp-round-xhdpi")
class DealFilmScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private var face by mutableStateOf("instant")
    private var state by mutableStateOf(NowPlayingFaceState())
    private var started = false
    private var frame = 0
    private var films = false
    private var position = 0L

    @Test
    fun stills() {
        for (index in 0..5) {
            open("instant", song(index))
            shoot("still_instant_$index")
        }
        open("instant", song(0).copy(playing = false))
        shoot("still_instant_paused")
        for (index in listOf(0, 4, 6)) {
            open("lamplight", song(index))
            shoot("still_lamplight_$index")
        }
        open("ticket", song(0))
        shoot("still_ticket")
        for (key in listOf("instant", "lamplight", "ticket")) {
            open(key, NowPlayingFaceState(idle = true, idleMessage = "Nothing playing"))
            shoot("still_${key}_message")
            open(key, song(6).copy(ambient = true, clockText = "10:09"))
            shoot("still_${key}_aod")
        }
    }

    @Test
    fun film() {
        open("instant", song(0, 2))
        films = true
        position = 96_000L
        run(1_000)
        change(2, 3)
        run(5_200)
        change(3, 6)
        run(2_200)
        // Two in a hurry.
        change(6, 7)
        run(240)
        change(7, 5)
        run(3_200)
        // And back.
        change(6, 7)
        run(2_600)
    }

    private fun change(to: Int, then: Int) {
        position = 0L
        give(song(to, then).copy(positionMs = 0L, progress = 0f))
        for (i in 0 until 10) tick()
        made(song(to).title)
    }

    private fun run(ms: Long) {
        var left = ms
        while (left > 0) {
            tick()
            left -= 16
        }
    }

    private fun tick() {
        if (films) {
            position += 16
            give(state.copy(positionMs = position, progress = position / 228_000f))
        }
        compose.mainClock.advanceTimeBy(16L)
        shadowOf(Looper.getMainLooper()).idle()
        if (films) shoot("film/%05d".format(frame++))
    }

    private fun open(key: String, with: NowPlayingFaceState) {
        if (!started) {
            started = true
            compose.mainClock.autoAdvance = false
            compose.setContent {
                Box(Modifier.fillMaxSize().background(Color(0xFF16161A)).clip(CircleShape).background(Color.Black)) {
                    ScenePlayerFace(face, state.dressed(), NoOpListener)
                }
            }
        }
        compose.runOnIdle { face = key }
        give(with)
        run(192)
        if (!with.ambient) made(with.song?.title.orEmpty())
        run(3_000)
    }

    /** The fonts and the case each layout comes with. */
    private fun NowPlayingFaceState.dressed(): NowPlayingFaceState = when (face) {
        "instant" -> copy(fontKey = "shadows_into_light", clockFontKey = "dm_sans")
        "lamplight" -> copy(fontKey = "indie_flower", clockFontKey = "nunito", trackTimeFontKey = "nunito")
        else -> copy(fontKey = "bebas_neue",
                titleTypography = WatchTypography.IDENTITY_TEXT.copy(case = TextCase.UPPERCASE),
                artistTypography = WatchTypography.IDENTITY_TEXT.copy(case = TextCase.UPPERCASE))
    }

    private fun give(with: NowPlayingFaceState) = compose.runOnIdle {
        state = with
        Snapshot.sendApplyNotifications()
    }

    private fun made(title: String) {
        val limit = System.currentTimeMillis() + 30_000
        while (System.currentTimeMillis() < limit) {
            val shown = SceneStudio.shown
            if (shown != null && shown.scene === SceneFaces.of(face)!!.scene && shown.song.title == title) return
            Thread.sleep(10)
            shadowOf(Looper.getMainLooper()).idle()
        }
        error("The pictures of $face were not made")
    }

    private fun shoot(name: String) = compose.onRoot().captureRoboImage(File(OUTPUT, "$name.png").path)

    private fun song(index: Int, next: Int = (index + 1) % SONGS.size): NowPlayingFaceState {
        val at = SONGS[index]
        val after = SONGS[next]
        return NowPlayingFaceState(
                title = at.title, artist = at.artist, song = FaceSong(at.title, at.artist, at.accent, true),
                idle = false, playing = true, progress = .42f, positionMs = 96_000L, durationMs = 228_000L,
                showTrackTime = true, accentColor = at.accent, secondaryAccentColor = at.accent,
                tertiaryAccentColor = at.accent, progressColor = at.accent, artistColor = at.accent,
                albumArt = at.image, upNextTitle = after.title, upNextCover = after.cover)
    }

    private class Sample(val index: Int, val title: String, val artist: String, val accent: Int) {
        val cover by lazy { BitmapFactory.decodeFile(File("src/screenshotTest/film/$index.png").path)!! }
        val image by lazy { cover.asImageBitmap() }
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
                Sample(0, "Harbour Lights", "The Long Weekend", 0xFFFFB067.toInt()),
                Sample(1, "Nine", "Ada Fenn", 0xFFD6D6D6.toInt()),
                Sample(2, "Citrus", "Tropical Static", 0xFFFFD21F.toInt()),
                Sample(3, "Midnight Blueprint", "Cobalt Room", 0xFF8FA8FF.toInt()),
                Sample(4, "Paper Garden", "Sol & Vera", 0xFFCDBBE3.toInt()),
                Sample(5, "Saudade Elétrica", "Irmãos Vidal", 0xFF4FD29B.toInt()),
                Sample(6, "Left on the Table", "Northbound Choir", 0xFFF0A56B.toInt()),
                Sample(7, "Ultraviolet", "Kite & Comet", 0xFFD59BFF.toInt()))
    }
}
