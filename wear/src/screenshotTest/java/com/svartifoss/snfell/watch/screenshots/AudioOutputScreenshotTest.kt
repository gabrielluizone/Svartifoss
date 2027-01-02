package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.Context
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
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.graphics.vector.toPath
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.view.menu.MenuContent
import com.svartifoss.snfell.watch.view.menu.MenuScreen
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * "Select audio output" on the smallest watch and on a large one, over dark and light covers and in
 * the row styles that say what is chosen in their own way.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class AudioOutputScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs: SharedPreferences by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    private var showing by mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
    private var fontScale by mutableStateOf(1f)
    private val picked = mutableListOf<String>()

    private class Cover(val name: String, val art: Bitmap?, val triad: PanelTriad?, val dim: Int? = null)

    private val covers by lazy {
        listOf(
                Cover("no_cover", null, null),
                Cover("dark", blend(0xFF2B1B4A, 0xFF8A3B4E), triad(0xFFF2A65A, 0xFFC4566B, 0xFF6D5BA8)),
                Cover("blue", blend(0xFF0E2A47, 0xFF2F6DB5), triad(0xFF6FB1F2, 0xFF2F6DB5, 0xFF9CC3E6)),
                Cover("pale", blend(0xFFF6F1E7, 0xFFDCE7EE), triad(0xFFE7D8B8, 0xFFBCD3E0, 0xFFE9B9A8), 0))
    }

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

    @Test
    fun `the outputs over every cover`() {
        covers.forEach { cover ->
            wear(cover)
            shoot(cover.name, cover.art)
            scrollToTheEnd("${cover.name}_end")
        }
        val cover = covers[1]
        listOf("leather", "sand", "paper").forEach { ground ->
            wear(cover, "wear_overlay_backdrop_style" to ground)
            shoot("ground_$ground", cover.art)
            scrollToTheEnd("ground_${ground}_end")
        }
    }

    @Test
    fun `the outputs in the styles with a drawing of their own`() {
        val cover = covers[2]
        listOf("material", "tonal", "outline", "neon", "light", "basalt", "terminal", "bubble", "contrast").forEach {
            wear(cover, "wear_queue_style" to it)
            shoot("style_$it", cover.art)
        }
    }

    @Test
    @Config(qualifiers = "w227dp-h227dp-round-xhdpi")
    fun `the outputs on a large watch`() {
        wear(covers[1])
        shoot("large_watch", covers[1].art)
        scrollToTheEnd("large_watch_end")
    }

    @Test
    fun `large text keeps every word`() {
        wear(covers[2])
        fontScale = 1.3f
        shoot("large_text", covers[2].art)
        scrollToTheEnd("large_text_end")
    }

    @Test
    fun `the one in use says so, and the last row looks for another`() {
        wear(covers[0])
        shoot("no_cover_again", null)
        compose.onNode(isSelected()).assertIsSelected()
        compose.onNode(hasText("Galaxy Buds2") and isSelected()).assertExists()
        scrollToTheEnd("no_cover_again_end")
        compose.onNode(hasText("Pair new device")).performClick()
        assertEquals(listOf("pair"), picked)
    }

    private fun shoot(name: String, art: Bitmap?) {
        showing = name to { Outputs(art) }
        repeat(2) {
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
        }
        capture(name)
    }

    private fun scrollToTheEnd(name: String) {
        repeat(3) {
            compose.onRoot().performTouchInput { swipeUp(durationMillis = 120) }
            compose.mainClock.advanceTimeBy(900)
        }
        compose.waitForIdle()
        capture(name)
    }

    private fun capture(name: String) {
        OUTPUT.mkdirs()
        compose.onRoot().captureRoboImage(File(OUTPUT, "output_$name.png").path)
    }

    @Composable
    private fun Outputs(art: Bitmap?) = MenuScreen(
            content = MenuContent.Custom(OUTPUTS, offersPairing = true),
            alwaysPickCenter = false,
            theme = rememberWindowTheme(prefs, art),
            onActionClick = {}, onHelpClick = {},
            onEntryClick = { _, id -> picked += id },
            onEntryLongClick = { _, _ -> },
            onPairClick = { picked += "pair" },
            onCenterItemChanged = {}, onCenterConfirm = {}, onDismiss = {})

    private fun wear(cover: Cover, vararg strings: Pair<String, String>) {
        prefs.edit().clear().apply {
            strings.forEach { (key, value) -> putString(key, value) }
            cover.dim?.let {
                putInt("album_art_dim_strength", it)
                putString("wear_overlay_backdrop_style", "transparent")
            }
        }.commit()
        val art = cover.art ?: return
        val triad = cover.triad ?: return
        AlbumPaletteCache.put(art, PanelAppearanceResolver.accentSource(
                prefs, PanelAppearanceResolver.appearanceContext(prefs)), triad.copy(materialSeed = triad.primary))
    }

    private fun triad(primary: Long, secondary: Long, tertiary: Long) =
            PanelTriad(primary.toInt(), secondary.toInt(), tertiary.toInt())

    private fun blend(top: Long, bottom: Long): Bitmap {
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawRect(0f, 0f, 300f, 300f, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 300f, top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP)
        })
        return bitmap
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")

        private fun output(name: String, icon: String, current: Boolean = false) = CustomListItemWithIcon(
                CustomList.ListEntry.newBuilder().setEntryId(name).setEntryTitle(name)
                        .setEntryIconTintable(true)
                        .apply { if (current) setEntrySubtitle("Current") }.build(),
                glyph(icon))

        /** The phone's own icon, rasterized as the phone does before sending it. */
        private fun glyph(name: String): Bitmap {
            val drawable = listOf("../mobile", "mobile").map { File("$it/src/main/res/drawable/$name.xml") }
                    .first { it.isFile }.readText()
            val viewport = Regex("""viewportWidth="(\d+)"""").find(drawable)!!.groupValues[1].toFloat()
            val path = PathParser().parsePathString(
                    Regex("""pathData="([^"]+)"""").find(drawable)!!.groupValues[1])
                    .toPath().asAndroidPath()
            val side = 96
            val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
            Canvas(bitmap).apply {
                scale(side / viewport, side / viewport)
                if (drawable.contains("translateY=\"960\"")) translate(0f, 960f)
                drawPath(path, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = android.graphics.Color.WHITE })
            }
            return bitmap
        }

        val OUTPUTS by lazy {
            CustomListWithBitmaps(1L, CustomLists.AUDIO_OUTPUTS, listOf(
                    output("Galaxy Buds2", "ic_earbuds", current = true),
                    output("Phone", "ic_phone"),
                    output("Living room TV", "ic_tv"),
                    output("Kitchen speaker", "ic_speaker"),
                    output("My car", "ic_directions_car")), activeEntryId = "Galaxy Buds2")
        }
    }
}
