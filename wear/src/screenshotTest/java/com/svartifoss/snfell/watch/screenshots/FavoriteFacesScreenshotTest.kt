package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.common.FavoriteThemes
import com.svartifoss.snfell.common.ThemeSections
import com.svartifoss.snfell.watch.view.facepicker.FacePickerScreen
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceCatalog
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceOption
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * The watch's face picker with favorites, drawn on a small round watch, and what holding a row and
 * pressing Load more do. Pictures go to `build/screenshots/wear/`, see [WatchFacesScreenshotTest].
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class FavoriteFacesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val prefs: SharedPreferences by lazy {
        PreferenceManager.getDefaultSharedPreferences(ApplicationProvider.getApplicationContext())
    }
    private val names = listOf("Night drive", "Gym", "Rain on glass", "Sunday vinyl", "Low light",
            "Harbour", "Neon room", "Paper", "Quiet hours", "Copper", "Snowfield", "Long way home")
    private val custom = names.mapIndexed { i, name ->
        WatchFaceOption("custom:$i", labelRes = 0, customName = name,
                baseFace = listOf("poster", "expressive", "studio")[i % 3])
    }
    private var favorites by mutableStateOf(emptyList<String>())
    private var picked: String? = null

    private fun open(favoriteKeys: List<String>, mine: List<WatchFaceOption>, selected: String, connected: Boolean = true) {
        favorites = favoriteKeys
        prefs.edit().clear().commit()
        val art = cover()
        AlbumPaletteCache.put(art, PanelAppearanceResolver.accentSource(prefs,
                PanelAppearanceResolver.appearanceContext(prefs)),
                PanelTriad(0xFFF2A65A.toInt(), 0xFFC4566B.toInt(), 0xFF6D5BA8.toInt())
                        .copy(materialSeed = 0xFFF2A65A.toInt()))
        val sections = ThemeSections.of(favoriteKeys, mine,
                WatchFaceCatalog.builtInOptions("classic", favoriteKeys), WatchFaceOption::key)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black)) {
                val theme = rememberWindowTheme(prefs, art)
                FacePickerScreen(sections, favorites, selected, theme, connected,
                        onSelect = { picked = it.key },
                        onFavorite = {
                            favorites = FavoriteThemes.with(favorites, it.key, it.key !in favorites)
                        },
                        onDismiss = {})
            }
        }
        settle()
    }

    private fun settle() = repeat(2) {
        compose.mainClock.advanceTimeBy(1_500)
        compose.waitForIdle()
    }

    private fun shoot(name: String) =
            compose.onRoot().captureRoboImage(File(OUTPUT, "$name.png").path)

    private fun scroll(times: Int = 1) = repeat(times) {
        compose.onRoot().performTouchInput { swipeUp(startY = height * .75f, endY = height * .35f, durationMillis = 600) }
        settle()
    }

    @Test
    fun noFavorites() {
        open(emptyList(), custom.take(3), "classic")
        shoot("face_picker_no_favorites")
    }

    @Test
    fun hintAtTheTop() {
        open(emptyList(), emptyList(), "gone")
        shoot("face_picker_hint")
    }

    @Test
    fun offline() {
        open(listOf("poster"), custom.take(3), "gone", connected = false)
        shoot("face_picker_offline")
    }

    @Test
    fun longLists() {
        val keys = listOf("poster", "custom:0", "verse", "custom:3", "studio", "note", "chat", "frame", "split")
        open(keys, custom, "classic")
        shoot("face_picker_favorites")
        repeat(14) {
            val button = compose.onAllNodes(hasText("Load more")).fetchSemanticsNodes().firstOrNull()
            if (button == null || button.boundsInRoot.center.y > 300f) scroll()
        }
        shoot("face_picker_load_more")
        val above = "Note"
        val before = compose.onNodeWithText(above).fetchSemanticsNode().boundsInRoot
        compose.onNodeWithText("Load more").performClick()
        settle()
        shoot("face_picker_more_loaded")
        val after = compose.onNodeWithText(above).fetchSemanticsNode().boundsInRoot
        assertEquals("the list moved when the button brought more", before.top, after.top, 2f)
        compose.onNodeWithText("Chat").assertIsDisplayed()
        scroll(3)
        shoot("face_picker_my_themes")
    }

    @Test
    fun holdARow() {
        open(listOf("poster"), custom.take(4), "poster")
        scroll(1)
        compose.onNodeWithText("Night drive").performTouchInput { longClick() }
        settle()
        assertEquals(listOf("poster", "custom:0"), favorites)
        assertEquals("holding a row also picked it", null, picked)
        compose.onNodeWithText("Night drive").performTouchInput { longClick() }
        settle()
        assertEquals(listOf("poster"), favorites)
        compose.onNodeWithText("Night drive").performClick()
        settle()
        assertEquals("custom:0", picked)
    }

    private fun cover(): Bitmap {
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 300f,
                    intArrayOf(0xFF2B1B4A.toInt(), 0xFFC4566B.toInt(), 0xFFF2A65A.toInt()),
                    null, Shader.TileMode.CLAMP)
        }
        Canvas(bitmap).drawRect(0f, 0f, 300f, 300f, paint)
        return bitmap
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")
    }
}
