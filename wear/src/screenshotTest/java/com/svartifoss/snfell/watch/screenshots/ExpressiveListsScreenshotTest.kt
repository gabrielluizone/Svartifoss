package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.common.QueuePosition
import com.svartifoss.snfell.common.ThemeSections
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.facepicker.FacePickerScreen
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceCatalog
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceOption
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import com.svartifoss.snfell.watch.view.queue.QueueItemUi
import com.svartifoss.snfell.watch.view.queue.QueueScreen
import java.io.File
import org.junit.After
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The long lists of the watch in the app's own look and in the one of Material 3 Expressive, on the
 * smallest watch: at the top, in the middle and at the end, where the button and the arrow are.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class ExpressiveListsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs: SharedPreferences by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    private val looks = mapOf(
            "usual" to ExpressiveWindows.OFF,
            "expressive" to ExpressiveWindows(
                    scrollBar = true, clock = true, edgeButton = true, backToTop = true))

    private var showing by mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
    private var fontScale by mutableStateOf(1f)

    @Before
    fun startEmpty() {
        prefs.edit().clear().commit()
        compose.mainClock.autoAdvance = false
        compose.setContent {
            CompositionLocalProvider(
                    LocalDensity provides Density(LocalDensity.current.density, fontScale)) {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black)) {
                    showing?.let { (id, draw) -> key(id) { draw() } }
                }
            }
        }
    }

    @After
    fun takeTheLookOff() {
        WindowPieces.current = ExpressiveWindows.OFF
    }

    @Test
    fun `the queue from its top to its end`() {
        looks.forEach { (look, pieces) ->
            WindowPieces.current = pieces
            shoot("${look}_queue_opened") { Queue(playing = 0) }
            val top = shootAgain("${look}_queue_top") {
                compose.onRoot().performTouchInput { swipeDown(durationMillis = 120) }
                compose.mainClock.advanceTimeBy(3_000)
            }
            assertTrue("No clock over the queue, $look", contrastAtTheClock(top) > 4.5)
            shoot("${look}_queue_middle") { Queue(playing = 12) }
            shoot("${look}_queue_end") { Queue(playing = ROWS - 1) }
            shootAgain("${look}_queue_end_scrolled") { swipe() }
            shoot("${look}_queue_loading") { Queue(playing = ROWS - 1, loading = true) }
            shootAgain("${look}_queue_loading_scrolled") { swipe() }
            shoot("${look}_queue_no_more") { Queue(playing = ROWS - 1, more = false) }
            shootAgain("${look}_queue_no_more_scrolled") { swipe() }
            fontScale = 1.3f
            shoot("${look}_queue_end_large") { Queue(playing = ROWS - 1) }
            shootAgain("${look}_queue_end_large_scrolled") { swipe() }
            fontScale = 1f
        }
    }

    @Test
    fun `the watch faces from their top to their end`() {
        looks.forEach { (look, pieces) ->
            WindowPieces.current = pieces
            shoot("${look}_faces_top") { Faces() }
            repeat(8) { swipe() }
            shootAgain("${look}_faces_end") {}
        }
    }

    private fun swipe() {
        compose.onRoot().performTouchInput { swipeUp(durationMillis = 120) }
        compose.mainClock.advanceTimeBy(900)
    }

    @Composable
    private fun Queue(playing: Int, loading: Boolean = false, more: Boolean = true) = Themed { theme ->
        QueueScreen(
                items = List(ROWS) {
                    QueueItemUi("$it", TITLES[it % TITLES.size], "The Long Weekend", isPlaying = it == playing)
                },
                accentColor = theme.accent, secondaryAccentColor = theme.accent,
                tertiaryAccentColor = theme.accent, nowPlayingTitle = TITLES[playing % TITLES.size],
                nowPlayingArtist = "The Long Weekend",
                queuePosition = QueuePosition.of(playing + 1, ROWS), onItemClick = {}, onDismiss = {},
                canLoadMore = more, loadingMore = loading, screenBackdrop = theme.screen)
    }

    @Composable
    private fun Faces() = Themed { theme ->
        FacePickerScreen(
                ThemeSections.of(emptyList(), emptyList(),
                        WatchFaceCatalog.builtInOptions("classic", emptyList()), WatchFaceOption::key),
                emptyList(), "classic", theme, true, {}, {}, {})
    }

    @Composable
    private fun Themed(content: @Composable (WindowTheme) -> Unit) =
            content(rememberWindowTheme(prefs, null))

    private fun shoot(name: String, content: @Composable () -> Unit): Bitmap {
        showing = name to content
        repeat(2) {
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
        }
        return capture(name)
    }

    private fun shootAgain(name: String, act: () -> Unit): Bitmap {
        act()
        compose.waitForIdle()
        return capture(name)
    }

    private fun capture(name: String): Bitmap {
        OUTPUT.mkdirs()
        val file = File(OUTPUT, "list_$name.png")
        compose.onRoot().captureRoboImage(file.path)
        return BitmapFactory.decodeFile(file.path)
    }

    /** The strongest ink against the ground in the strip at the top where the time is curved. */
    private fun contrastAtTheClock(picture: Bitmap): Double {
        val tones = ArrayList<Double>()
        for (x in picture.width * 42 / 100 until picture.width * 58 / 100) {
            for (y in picture.height * 2 / 100 until picture.height * 10 / 100) {
                tones += 100.0 * Legibility.luminance(picture.getPixel(x, y))
            }
        }
        return Contrast.ratioOfYs(tones.max(), tones.min())
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")
        const val ROWS = 24
        val TITLES = listOf("Low Tide", "Harbour Lights", "Paper Boats", "Morning Ferry", "Salt on the Glass")
    }
}
