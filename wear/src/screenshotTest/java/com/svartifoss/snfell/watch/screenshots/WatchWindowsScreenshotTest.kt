package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.view.LayoutInflater
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.viewinterop.AndroidView
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.view.facepicker.FacePickerScreen
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceCatalog
import com.svartifoss.snfell.watch.view.menu.MenuContent
import com.svartifoss.snfell.watch.view.menu.MenuScreen
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelSurface
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import com.svartifoss.snfell.watch.view.panel.PanelBackdropView
import com.svartifoss.snfell.watch.view.panel.WindowGround
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.rememberPanelPalette
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import com.svartifoss.snfell.watch.view.progress.ProgressScreen
import com.svartifoss.snfell.watch.view.progress.ProgressUiState
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailContent
import com.svartifoss.snfell.watch.view.shortcut.ShortcutDetailUi
import com.svartifoss.snfell.watch.view.volume.VolumeScreen
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class WatchWindowsScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val prefs: SharedPreferences by lazy {
        PreferenceManager.getDefaultSharedPreferences(ApplicationProvider.getApplicationContext())
    }

    private class Cover(val art: Bitmap, val triad: PanelTriad)

    private val sunset by lazy {
        Cover(sunsetCover(), PanelTriad(0xFFF2A65A.toInt(), 0xFFC4566B.toInt(), 0xFF6D5BA8.toInt()))
    }
    private val grey by lazy {
        Cover(flat(0xFF8E8C8A.toInt(), 0xFF3A3938.toInt()),
                PanelTriad(0xFF8E8C8A.toInt(), 0xFF6B6968.toInt(), 0xFFB9B7B5.toInt()))
    }
    private val pale by lazy {
        Cover(flat(0xFFF6F1E7.toInt(), 0xFFDCE7EE.toInt()),
                PanelTriad(0xFFE7D8B8.toInt(), 0xFFBCD3E0.toInt(), 0xFFE9B9A8.toInt()))
    }

    private class Look(val name: String, val cover: Cover?, val strings: Map<String, String> = emptyMap(),
            val dim: Int? = null)

    private val looks by lazy {
        listOf(
                Look("a_no_cover", null),
                Look("b_cover", sunset),
                Look("c_grey", grey),
                Look("d_light", pale, mapOf("wear_overlay_backdrop_style" to "transparent"), dim = 0),
                Look("e_sand", sunset, mapOf("wear_overlay_backdrop_style" to "sand")),
                Look("f_leather_solid", sunset, mapOf("wear_overlay_backdrop_style" to "leather",
                        "wear_queue_style" to "tonal")),
                Look("g_material", sunset, mapOf("wear_color_treatment" to "material_you",
                        "wear_overlay_backdrop_style" to "album", "wear_queue_style" to "expressive")))
    }

    @Before
    fun clear() {
        prefs.edit().clear().commit()
    }

    @Test
    fun windows() = everyOne {
        for (look in looks) {
            wear(look)
            val art = look.cover?.art
            attempt("${look.name}_faces") { Windowed(art) { theme ->
                FacePickerScreen(WatchFaceCatalog.builtInOptions("expressive"), emptyList(), "classic",
                        theme, true, {}, {})
            } }
            attempt("${look.name}_shortcuts") { Windowed(art) { Menu(MenuContent.Custom(shortcuts()), it) } }
            attempt("${look.name}_players") { Windowed(art) { Menu(MenuContent.Custom(players()), it) } }
            attempt("${look.name}_menu") { Windowed(art) { Menu(MenuContent.Actions(actions()), it) } }
            attempt("${look.name}_detail") { Windowed(art) {
                ShortcutDetailContent(ShortcutDetailUi("1", "Morning mix", "YouTube Music • Playlist", true),
                        it, {}, {})
            } }
        }
    }

    @Test
    fun notice() = everyOne {
        for (look in looks.filter { it.name[0] in "aefg" }) {
            wear(look)
            attempt("${look.name}_notice") {
                AndroidView(modifier = Modifier.fillMaxSize(), factory = {
                    LayoutInflater.from(it).inflate(R.layout.activity_phone_app_notice, null)
                })
            }
        }
    }

    @Test
    fun volume() = everyOne {
        val styles = listOf("glass", "light", "terminal")
        for (layout in VOLUME) {
            wear(looks[1], "wear_volume_layout" to layout)
            attempt("volume_$layout") { Volume(sunset.art, .65f) }
        }
        for (style in styles) for (layout in listOf("edge", "meter", "meter_top", "vertical_left", "basalt")) {
            wear(looks[1], "wear_volume_layout" to layout, "wear_volume_style" to style)
            attempt("volume_z_${style}_$layout") { Volume(sunset.art, 1f) }
        }
        for (look in looks) {
            wear(look)
            attempt("${look.name}_volume") { Volume(look.cover?.art, .4f) }
        }
        for (skin in SKINS) for (layout in listOf("edge", "meter", "meter_top", "vertical_left", "basalt", "halo")) {
            wear(looks[1], "wear_volume_layout" to layout, "wear_volume_style" to skin)
            attempt("volume_skin_${skin}_$layout") { Volume(sunset.art, 1f) }
        }
    }

    @Test
    fun progress() = everyOne {
        for (layout in SEEK) {
            wear(looks[1], "wear_seek_layout" to layout)
            attempt("progress_$layout") { Progress(sunset.art) }
        }
        for (look in looks) {
            wear(look)
            attempt("${look.name}_progress") { Progress(look.cover?.art) }
        }
        for (skin in SKINS) for (layout in listOf("edge", "timeline", "twin", "vertical_right", "dial")) {
            wear(looks[1], "wear_seek_layout" to layout, "wear_seek_style" to skin)
            attempt("progress_skin_${skin}_$layout") { Progress(sunset.art) }
        }
        wear(looks[1])
        attempt("progress_fine_speed") { Progress(sunset.art, fine = true) }
    }

    @Composable
    private fun Windowed(art: Bitmap?, content: @Composable (WindowTheme) -> Unit) {
        val theme = rememberWindowTheme(prefs, art)
        lastTheme = theme
        content(theme)
    }

    private var lastTheme: WindowTheme? = null

    @Test
    fun grounds() = everyOne {
        val report = StringBuilder()
        for (look in looks) {
            wear(look)
            attempt("${look.name}_ground") { Windowed(look.cover?.art) { WindowGround(it) } }
            report.append("${look.name}: ${lastTheme?.ground}\n")
            val screen = lastTheme?.screen ?: continue
            val view = PanelBackdropView(ApplicationProvider.getApplicationContext())
            view.render(screen.overlay, screen.triad, screen.backdrop, screen.albumArt)
            val exact = android.view.View.MeasureSpec.makeMeasureSpec(384, android.view.View.MeasureSpec.EXACTLY)
            view.measure(exact, exact)
            view.layout(0, 0, 384, 384)
            val big = Bitmap.createBitmap(384, 384, Bitmap.Config.ARGB_8888)
            view.draw(Canvas(big))
            File(OUTPUT, "${look.name}_ground_soft.png").outputStream().use {
                big.compress(Bitmap.CompressFormat.PNG, 100, it)
            }
            report.append("   soft: ${view.groundBand()}\n")
        }
        File(OUTPUT, "grounds.txt").writeText(report.toString())
    }

    @Test
    fun lists() = everyOne {
        for (look in looks) {
            wear(look)
            attempt("${look.name}_help") { Windowed(look.cover?.art) {
                com.svartifoss.snfell.watch.view.guide.GestureHelpScreen(listOf(
                        com.svartifoss.snfell.watch.view.guide.GuidePage("The player", emptyList(),
                                "Hold the middle to pick another face.")), it, {})
            } }
        }
    }

    @Composable
    private fun Menu(content: MenuContent, theme: WindowTheme) = MenuScreen(
            content = content, alwaysPickCenter = false, theme = theme,
            onActionClick = {}, onHelpClick = {}, onEntryClick = { _, _ -> },
            onEntryLongClick = { _, _ -> }, onCenterItemChanged = {}, onCenterConfirm = {},
            onDismiss = {})

    @Composable
    private fun Volume(art: Bitmap?, level: Float) {
        val context = LocalContext.current
        val appearance = PanelAppearanceResolver.appearanceContext(prefs)
        val accent = PanelAppearanceResolver.staticAccent(context, prefs)
        val palette = rememberPanelPalette(prefs, appearance, PanelSurface.VOLUME, art,
                PanelAppearanceResolver.accentSource(prefs, appearance), accent)
        VolumeScreen(volume = level, appearance = palette.appearance, backdrop = palette.backdrop,
                albumArt = art, screenFace = appearance.baseFace, themeAccentColor = accent,
                uiTypeface = null, onVolumeChange = {}, onStep = {}, onTogglePlayPause = {},
                onDismiss = {})
    }

    @Composable
    private fun Progress(art: Bitmap?, fine: Boolean = false) {
        val context = LocalContext.current
        val appearance = PanelAppearanceResolver.appearanceContext(prefs)
        val accent = PanelAppearanceResolver.staticAccent(context, prefs)
        val palette = rememberPanelPalette(prefs, appearance, PanelSurface.SEEK, art,
                PanelAppearanceResolver.accentSource(prefs, appearance), accent)
        ProgressScreen(state = ProgressUiState(96_000L, 228_000L, true, 1.25f),
                livePositionMs = 96_000L, ringPositionMs = 96_000L, appearance = palette.appearance,
                backdrop = palette.backdrop, albumArt = art, screenFace = appearance.baseFace,
                themeAccentColor = accent, uiTypeface = null, onSeekPreview = {},
                onSeekFinished = {}, onSeekCancelled = {}, cancelArmed = false,
                onCancelArmedChanged = {}, onTogglePlayPause = {}, onSkipBy = {}, onCycleSpeed = {},
                onDismiss = {}, fineSpeedOpen = fine)
    }

    private fun entry(id: String, title: String, subtitle: String?, icon: Bitmap?) =
            CustomListItemWithIcon(CustomList.ListEntry.newBuilder().setEntryId(id).setEntryTitle(title)
                    .apply { subtitle?.let { setEntrySubtitle(it) } }.build(), icon)

    private fun shortcuts() = CustomListWithBitmaps(1L, CustomLists.PLAYLIST_SHORTCUTS, listOf(
            entry("1", "Morning mix", "YouTube Music • Playlist", sunset.art),
            entry("2", "Liked songs", "Spotify • Playlist", grey.art),
            entry("3", "Radio Harbour", "Deezer • Radio", null),
            entry("4", "Low Tide", "Tidal • Album", pale.art)))

    private fun players() = CustomListWithBitmaps(1L, CustomLists.OPEN_PLAYERS, listOf(
            entry("1", "Symfonium", "Playing", null),
            entry("2", "YouTube Music", "Paused", null),
            entry("3", "Poweramp", null, null)), activeEntryId = "1")

    private fun actions(): List<ButtonAction> {
        val context = ApplicationProvider.getApplicationContext<Application>()
        fun icon(id: Int) = androidx.core.content.ContextCompat.getDrawable(context, id)
        return listOf(
                ButtonAction("a", icon(com.svartifoss.snfell.common.R.drawable.action_volume_up), "Volume up"),
                ButtonAction("b", icon(com.svartifoss.snfell.common.R.drawable.action_replay_10), "Back 10 seconds"),
                ButtonAction("c", icon(com.svartifoss.snfell.common.R.drawable.action_close), "Close"))
    }

    private fun wear(look: Look, vararg more: Pair<String, String>) {
        prefs.edit().clear().apply {
            (look.strings + more).forEach { (key, value) -> putString(key, value) }
            look.dim?.let { putInt("album_art_dim_strength", it) }
        }.commit()
        look.cover?.let { cover ->
            val source = PanelAppearanceResolver.accentSource(
                    prefs, PanelAppearanceResolver.appearanceContext(prefs))
            AlbumPaletteCache.put(cover.art, source, cover.triad.copy(materialSeed = cover.triad.primary))
        }
    }

    private val failures = mutableListOf<String>()

    private fun everyOne(block: () -> Unit) {
        block()
        check(failures.isEmpty()) { "Not drawn:\n" + failures.joinToString("\n") }
    }

    private fun attempt(name: String, content: @Composable () -> Unit) {
        try {
            shoot(name, content)
        } catch (e: Throwable) {
            failures += "$name: ${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()}"
        }
    }

    private var showing by mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
    private var started = false

    private fun shoot(name: String, content: @Composable () -> Unit) {
        if (!started) {
            started = true
            compose.mainClock.autoAdvance = false
            compose.setContent {
                Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black)) {
                    showing?.let { (id, draw) -> key(id) { draw() } }
                }
            }
        }
        showing = name to content
        // Twice: the ground is measured after it is laid out, and dresses the text on it.
        repeat(2) {
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
        }
        compose.onRoot().captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    private fun sunsetCover(): Bitmap {
        val size = 300
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.shader = LinearGradient(0f, 0f, 0f, size.toFloat(),
                intArrayOf(0xFF2B1B4A.toInt(), 0xFFC4566B.toInt(), 0xFFF2A65A.toInt()),
                null, Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, size.toFloat(), size.toFloat(), paint)
        paint.shader = RadialGradient(size * .62f, size * .55f, size * .16f,
                0xFFFFF1C9.toInt(), 0x00FFF1C9, Shader.TileMode.CLAMP)
        canvas.drawCircle(size * .62f, size * .55f, size * .16f, paint)
        paint.shader = null
        paint.color = 0xFF14101F.toInt()
        canvas.drawRect(0f, size * .7f, size.toFloat(), size.toFloat(), paint)
        return bitmap
    }

    private fun flat(top: Int, bottom: Int): Bitmap {
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        val paint = Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 300f, top, bottom, Shader.TileMode.CLAMP)
        }
        Canvas(bitmap).drawRect(0f, 0f, 300f, 300f, paint)
        return bitmap
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")
        val VOLUME = listOf("edge", "edge_tall", "edge_right", "edge_top", "edge_bottom", "ring", "halo",
                "meter", "double_edge", "vertical_left", "vertical_right", "meter_top", "meter_bottom",
                "dial", "halo_top", "halo_bottom", "pillar", "basalt")
        val SEEK = listOf("edge", "edge_thin", "edge_thick", "edge_wave", "timeline", "timeline_top",
                "timeline_bottom", "segments", "segments_top", "segments_bottom", "center_stack",
                "vertical_left", "vertical_right", "dial", "twin", "wave_timeline")
        val SKINS = PanelSkins.EXTRA.take(3).map { it.key } + PanelSkins.ALL.take(3).map { it.key }
    }
}
