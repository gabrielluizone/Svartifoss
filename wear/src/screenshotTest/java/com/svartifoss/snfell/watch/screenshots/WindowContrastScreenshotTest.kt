package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.view.View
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
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.GroundVeil
import com.svartifoss.snfell.common.LyricLine
import com.svartifoss.snfell.common.QueuePosition
import com.svartifoss.snfell.common.QueueRowSkins
import com.svartifoss.snfell.common.QueueStyles
import com.svartifoss.snfell.common.ThemeSections
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.common.color.BackdropBand
import com.svartifoss.snfell.common.color.Contrast
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.config.ButtonAction
import com.svartifoss.snfell.watch.view.CircularProgressSeekBar
import com.svartifoss.snfell.watch.view.CircularVolumeBar
import com.svartifoss.snfell.watch.view.OverlayProgressMeter
import com.svartifoss.snfell.watch.view.ProgressRingLayout
import com.svartifoss.snfell.watch.view.RingStyle
import com.svartifoss.snfell.watch.view.VolumeLayout
import com.svartifoss.snfell.watch.view.VolumeStyle
import com.svartifoss.snfell.watch.view.facepicker.FacePickerScreen
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceCatalog
import com.svartifoss.snfell.watch.view.facepicker.WatchFaceOption
import com.svartifoss.snfell.watch.view.guide.GestureHelpScreen
import com.svartifoss.snfell.watch.view.guide.GuidePage
import com.svartifoss.snfell.watch.view.lyrics.LyricsScreen
import com.svartifoss.snfell.watch.view.lyrics.LyricsUiState
import com.svartifoss.snfell.watch.view.menu.MenuContent
import com.svartifoss.snfell.watch.view.menu.MenuScreen
import com.svartifoss.snfell.watch.view.panel.AlbumPaletteCache
import com.svartifoss.snfell.watch.view.panel.PanelAppearanceResolver
import com.svartifoss.snfell.watch.view.panel.PanelSurface
import com.svartifoss.snfell.watch.view.panel.PanelTriad
import com.svartifoss.snfell.watch.view.panel.WindowGround
import com.svartifoss.snfell.watch.view.panel.WindowTheme
import com.svartifoss.snfell.watch.view.panel.rememberPanelPalette
import com.svartifoss.snfell.watch.view.panel.rememberWindowTheme
import com.svartifoss.snfell.watch.view.progress.ProgressScreen
import com.svartifoss.snfell.watch.view.progress.ProgressUiState
import com.svartifoss.snfell.watch.view.queue.QueueItemUi
import com.svartifoss.snfell.watch.view.queue.QueueScreen
import com.svartifoss.snfell.watch.view.queue.QueueStyle
import com.svartifoss.snfell.watch.view.volume.VolumeScreen
import java.io.File
import kotlin.math.abs
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Every window of the watch app can be read, whatever the cover and the theme.
 *
 * The windows were designed on black, and each time one of them met a light theme something white
 * was lost on it: a volume bar, a heading, a border. So this draws them over a dark cover, a pale
 * one, a grey one and one that is both, and measures the pictures: text against what is behind it,
 * and the part of a meter that says the level against its ground and against the part that does not.
 *
 * It runs with the pictures (`-Pscreenshots`) and, on its own, in the `Tests` workflow.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class WindowContrastScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs: SharedPreferences by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    private class Look(
            val name: String,
            val art: Bitmap?,
            val triad: PanelTriad?,
            val strings: Map<String, String> = emptyMap(),
            /** How much the player darkens the cover; none leaves it as bright as it is. */
            val dim: Int? = null
    )

    private val clear = mapOf("wear_overlay_backdrop_style" to "transparent")
    private val looks by lazy {
        listOf(
                Look("no_cover", null, null),
                Look("dark", blend(0xFF2B1B4A, 0xFF8A3B4E), triad(0xFFF2A65A, 0xFFC4566B, 0xFF6D5BA8)),
                Look("pale", blend(0xFFF6F1E7, 0xFFDCE7EE), triad(0xFFE7D8B8, 0xFFBCD3E0, 0xFFE9B9A8), clear, 0),
                Look("grey", blend(0xFFB4B2B0, 0xFF3A3938), triad(0xFF8E8C8A, 0xFF6B6968, 0xFFB9B7B5), clear, 0),
                Look("both", halves(), triad(0xFF2F6DB5, 0xFF9CC3E6, 0xFF14263F), clear, 0),
                Look("sand", blend(0xFF2B1B4A, 0xFFF2A65A), triad(0xFFF2A65A, 0xFFC4566B, 0xFF6D5BA8),
                        mapOf("wear_overlay_backdrop_style" to "sand")),
                Look("paper", blend(0xFFF6F1E7, 0xFFDCE7EE), triad(0xFFE7D8B8, 0xFFBCD3E0, 0xFFE9B9A8),
                        mapOf("wear_overlay_backdrop_style" to "paper"), 0))
    }

    private val problems = mutableListOf<String>()

    @Before
    fun clearPreferences() {
        prefs.edit().clear().commit()
    }

    private fun report() = assertEquals("Not to be read:\n" + problems.joinToString("\n") + "\n",
            0, problems.size)

    // --- Text ---

    @Test
    fun `the text of every window reads on its ground`() {
        looks.forEach { look ->
            wear(look)
            windows(look).forEach { textOf("${look.name}_${it.name}", it.content) }
        }
        report()
    }

    private class Window(val name: String, val content: @Composable () -> Unit)

    private fun windows(look: Look): List<Window> = listOf(
            Window("faces") { Themed(look) { theme ->
                FacePickerScreen(ThemeSections.of(listOf("poster"), OWN_THEMES,
                        WatchFaceCatalog.builtInOptions("classic", listOf("poster")), WatchFaceOption::key),
                        listOf("poster"), "gone", theme, true, {}, {}, {})
            } },
            Window("shortcuts") { Themed(look) { Menu(MenuContent.Custom(shortcuts(look.art)), it) } },
            Window("players") { Themed(look) { Menu(MenuContent.Custom(players()), it) } },
            Window("outputs") { Themed(look) { Menu(
                    MenuContent.Custom(outputs(), offersPairing = true), it) } },
            Window("menu") { Themed(look) { Menu(MenuContent.Actions(actions()), it) } },
            Window("help") { Themed(look) {
                GestureHelpScreen(listOf(GuidePage("The player", emptyList(),
                        "Hold the middle to pick another face.")), it, {})
            } },
            Window("queue") { Themed(look) { theme ->
                QueueScreen(queue(), theme.accent, theme.accent, theme.accent, "Harbour Lights",
                        "The Long Weekend", queuePosition = QueuePosition.of(3, 47), onItemClick = {},
                        onDismiss = {}, canLoadMore = true, screenBackdrop = theme.screen)
            } },
            Window("queue_outline") { Themed(look) { theme ->
                QueueScreen(queue(), theme.accent, theme.accent, theme.accent, "Harbour Lights",
                        "The Long Weekend", onItemClick = {}, onDismiss = {},
                        style = QueueStyle.fromPref("outline"), screenBackdrop = theme.screen)
            } },
            Window("lyrics") { Themed(look) { theme ->
                LyricsScreen(LyricsUiState.Synced(listOf(LyricLine(0, "The tide is coming in"),
                        LyricLine(4_000, "The harbour lights are low"), LyricLine(9_000, "And I am going home"))),
                        { 5_000L }, 20_000L, theme.accent, ambient = false, onDismiss = {},
                        screenBackdrop = theme.screen)
            } },
            Window("volume") { Volume(look.art, .65f) },
            Window("progress") { Progress(look.art) })

    /** Measures every line of text in the middle of the window, where nothing is cut or faded. */
    private fun textOf(name: String, content: @Composable () -> Unit) {
        val picture = shoot(name, content)
        val texts = compose.onAllNodes(SemanticsMatcher("shows text") {
            !it.config.getOrNull(SemanticsProperties.Text).isNullOrEmpty()
        }, useUnmergedTree = true).fetchSemanticsNodes()
        texts.forEach { node ->
            val bounds = node.boundsInRoot
            val centre = bounds.center.y / picture.height
            if (centre !in .2f..(.8f) || bounds.width < 4f) return@forEach
            val left = bounds.left.coerceAtLeast(picture.width * .1f).toInt()
            val right = bounds.right.coerceAtMost(picture.width * .9f).toInt()
            val top = bounds.top.toInt().coerceAtLeast(0)
            val bottom = bounds.bottom.toInt().coerceAtMost(picture.height)
            if (right - left < 4 || bottom - top < 4) return@forEach
            val pixels = IntArray((right - left) * (bottom - top))
            picture.getPixels(pixels, 0, right - left, left, top, right - left, bottom - top)
            val tones = pixels.map(::tone).sorted()
            val behind = tones[tones.size / 2]
            // A few pixels in: one alone is a grain of the ground.
            val few = (tones.size / 200).coerceAtLeast(2)
            val ink = listOf(tones[few], tones[tones.size - 1 - few]).maxBy { abs(it - behind) }
            val ratio = Contrast.ratioOfYs(ink, behind)
            val text = node.config[SemanticsProperties.Text].joinToString()
            if (ratio < MIN_TEXT) problems += "%s: \"%s\" at %.1f to one".format(name, text, ratio)
        }
    }

    // --- Meters ---

    @Test
    fun `the volume window says the level on every ground`() {
        looks.forEach { look ->
            wear(look)
            level("${look.name}_volume_bar", ground = shoot("${look.name}_ground") { Themed(look) { theme ->
                WindowGround(theme)
            } }) { value -> shoot("${look.name}_volume_$value") { Volume(look.art, value) } }
        }
        report()
    }

    @Test
    fun `every volume style and layout says the level on every ground`() {
        grounds().forEach { (ground, picture) ->
            val styles: List<Pair<VolumeStyle, PanelSkin?>> =
                    VolumeStyle.entries.map { Pair(it, null) } +
                            PanelSkins.ALL.map { Pair(VolumeStyle.GLASS, it) }
            val looks = styles.map { it to VolumeLayout.EDGE } +
                    styles.filterIndexed { index, _ -> index % 9 == 0 }.map { it to VolumeLayout.METER } +
                    VolumeLayout.entries.map { styles[0] to it }
            looks.forEach { (style, layout) ->
                val (drawing, skin) = style
                drawn("volume ${skin?.key ?: drawing.name} ${layout.name} on $ground", picture) { value ->
                    CircularVolumeBar(context).apply {
                        barStyle = drawing
                        this.skin = skin
                        barLayout = layout
                        progressColor = ACCENT
                        secondaryColor = SECOND
                        tertiaryColor = THIRD
                        this.ground = picture
                        volume = value
                    }
                }
            }
        }
        report()
    }

    @Test
    fun `every progress meter says the time on every ground`() {
        grounds().forEach { (ground, picture) ->
            val meters: List<Pair<OverlayProgressMeter.Mode, PanelSkin?>> =
                    OverlayProgressMeter.Mode.entries.map { Pair(it, null) } +
                            PanelSkins.ALL.map { Pair(OverlayProgressMeter.Mode.TIMELINE, it) }
            meters.forEach { (mode, skin) ->
                drawn("seek ${mode.name} ${skin?.key.orEmpty()} on $ground", picture) { value ->
                    OverlayProgressMeter(context).apply {
                        setSong("Track", "Artist", 228_000L)
                        this.mode = mode
                        this.skin = skin
                        accentColor = ACCENT
                        secondaryColor = SECOND
                        tertiaryColor = THIRD
                        this.ground = picture
                        progress = value
                    }
                }
            }
            (RingStyle.entries.map { it to ProgressRingLayout.EDGE } +
                    ProgressRingLayout.entries.map { RingStyle.SOLID to it }).forEach { (style, layout) ->
                drawn("ring ${style.name} ${layout.name} on $ground", picture) { value ->
                    CircularProgressSeekBar(context).apply {
                        ringStyle = style
                        ringLayout = layout
                        setPaletteColors(ACCENT, SECOND, THIRD)
                        trackDurationMs = 200_000L
                        seekable = true
                        this.ground = picture
                        progress = value
                    }
                }
            }
        }
        report()
    }

    /** Grounds as a window has them: read, and with their veil. */
    private fun grounds(): Map<String, GroundPicture> = mapOf(
            "black" to flat(0xFF000000), "leather" to flat(0xFF3A2416), "grey" to flat(0xFF8E8C8A),
            "sand" to flat(0xFFE3D3B0), "white" to flat(0xFFFFFFFF),
            "both" to GroundPicture(48, 48, IntArray(48 * 48) {
                if (it % 48 < 24) 0xFF101418.toInt() else 0xFFF4F4F0.toInt()
            })).mapValues { (_, picture) -> picture.under(GroundVeil.of(picture.reading)) }

    private fun flat(color: Long) = GroundPicture(48, 48, IntArray(48 * 48) { color.toInt() })

    private var spread: Pair<GroundPicture, Bitmap>? = null

    /** [ground] as large as the screen. */
    private fun spread(ground: GroundPicture): Bitmap {
        spread?.takeIf { it.first === ground }?.let { return it.second }
        val pixels = IntArray(SIDE * SIDE) {
            ground.colorAt((it % SIDE + .5f) / SIDE, (it / SIDE + .5f) / SIDE)
        }
        return Bitmap.createBitmap(pixels, SIDE, SIDE, Bitmap.Config.ARGB_8888)
                .also { spread = ground to it }
    }

    private fun drawn(name: String, ground: GroundPicture, view: (Float) -> View) {
        val bare = spread(ground)
        level(name, bare) { value ->
            val meter = view(value)
            val exact = View.MeasureSpec.makeMeasureSpec(SIDE, View.MeasureSpec.EXACTLY)
            meter.measure(exact, exact)
            meter.layout(0, 0, SIDE, SIDE)
            bare.copy(Bitmap.Config.ARGB_8888, true).also { meter.draw(Canvas(it)) }
        }
    }

    /**
     * Compares [draw] at a low and at a high level. What changed between the two is the part that
     * says the level, wherever the style puts it: it has to stand out from the ground behind it and
     * from how the same place looks when the level has not reached it.
     */
    private fun level(name: String, ground: Bitmap, draw: (Float) -> Bitmap) {
        val low = pixelsOf(draw(.3f))
        val high = pixelsOf(draw(.85f))
        val bare = pixelsOf(ground)
        val onGround = ArrayList<Double>()
        val besideTrack = ArrayList<Double>()
        for (index in high.indices step 3) {
            val on = high[index]
            val off = low[index]
            if (distance(on, off) < CHANGED) continue
            besideTrack += Contrast.ratioOfYs(tone(on), tone(off))
            onGround += Contrast.ratioOfYs(tone(on), tone(bare[index]))
        }
        if (onGround.size < 12) {
            problems += "$name: nothing changes with the level (${onGround.size} points)"
            return
        }
        // Edges are softened, a blend has a weaker end and a glow is meant to be faint: the best
        // fifth of it has to be seen. One on a paper of its own may be dark on a dark ground.
        onGround.sort()
        besideTrack.sort()
        val seen = onGround[onGround.size * 8 / 10]
        val apart = besideTrack[besideTrack.size * 8 / 10]
        if (maxOf(seen, apart) < MIN_METER || apart < MIN_APART) {
            problems += "%s: %.1f to one on the ground, %.1f beside its track".format(name, seen, apart)
        }
    }

    private fun pixelsOf(bitmap: Bitmap) = IntArray(bitmap.width * bitmap.height).also {
        bitmap.getPixels(it, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
    }

    // --- Pills ---

    @Test
    fun `every row style is written on in an ink that reads`() {
        val accents = listOf(0xFFF2A65A, 0xFF7FB08B, 0xFFC4566B, 0xFF16243F, 0xFFE7D8B8, 0xFF8E8C8A,
                0xFF000000, 0xFFFFFFFF)
        val grounds = listOf(0xFF000000, 0xFF3A2416, 0xFF4A4A4E, 0xFFB9B7B5, 0xFFF6F1E7, 0xFFFFFFFF)
        QueueStyles.ALL.filterNot { it.fillsWithCover }.forEach { style ->
            for (playing in listOf(false, true)) for (accent in accents) for (below in grounds) {
                val ground = BackdropBand.uniform(Legibility.luminance(below.toInt()).toFloat())
                val skin = QueueRowSkins.resolve(style.token, playing, accent.toInt(), SECOND, THIRD, ground)
                val ratio = GroundVeil.worstRatio(skin.onColor, WindowColors.groundUnder(skin.fill, ground))
                if (ratio < Legibility.TEXT - .1) {
                    problems += "row ${style.token}, playing $playing, %08x on %08x: %.1f to one"
                            .format(accent, below, ratio)
                }
            }
        }
        report()
    }

    // --- The windows ---

    @Composable
    private fun Themed(look: Look, content: @Composable (WindowTheme) -> Unit) =
            content(rememberWindowTheme(prefs, look.art))

    @Composable
    private fun Menu(content: MenuContent, theme: WindowTheme) = MenuScreen(
            content = content, alwaysPickCenter = false, theme = theme,
            onActionClick = {}, onHelpClick = {}, onEntryClick = { _, _ -> },
            onEntryLongClick = { _, _ -> }, onCenterItemChanged = {}, onCenterConfirm = {}, onDismiss = {})

    @Composable
    private fun Volume(art: Bitmap?, level: Float) {
        val appearance = PanelAppearanceResolver.appearanceContext(prefs)
        val accent = PanelAppearanceResolver.staticAccent(LocalContext.current, prefs)
        val palette = rememberPanelPalette(prefs, appearance, PanelSurface.VOLUME, art,
                PanelAppearanceResolver.accentSource(prefs, appearance), accent)
        VolumeScreen(volume = level, appearance = palette.appearance, backdrop = palette.backdrop,
                albumArt = art, screenFace = appearance.baseFace, themeAccentColor = accent,
                uiTypeface = null, onVolumeChange = {}, onStep = {}, onTogglePlayPause = {}, onDismiss = {})
    }

    @Composable
    private fun Progress(art: Bitmap?) {
        val appearance = PanelAppearanceResolver.appearanceContext(prefs)
        val accent = PanelAppearanceResolver.staticAccent(LocalContext.current, prefs)
        val palette = rememberPanelPalette(prefs, appearance, PanelSurface.SEEK, art,
                PanelAppearanceResolver.accentSource(prefs, appearance), accent)
        ProgressScreen(state = ProgressUiState(96_000L, 228_000L, true, 1.25f),
                livePositionMs = 96_000L, ringPositionMs = 96_000L, appearance = palette.appearance,
                backdrop = palette.backdrop, albumArt = art, screenFace = appearance.baseFace,
                themeAccentColor = accent, uiTypeface = null, onSeekPreview = {}, onSeekFinished = {},
                onSeekCancelled = {}, cancelArmed = false, onCancelArmedChanged = {},
                onTogglePlayPause = {}, onSkipBy = {}, onCycleSpeed = {}, onDismiss = {})
    }

    private fun entry(id: String, title: String, subtitle: String?, icon: Bitmap? = null) =
            CustomListItemWithIcon(CustomList.ListEntry.newBuilder().setEntryId(id).setEntryTitle(title)
                    .apply { subtitle?.let { setEntrySubtitle(it) } }.build(), icon)

    private fun shortcuts(art: Bitmap?) = CustomListWithBitmaps(1L, CustomLists.PLAYLIST_SHORTCUTS, listOf(
            entry("1", "Morning mix", "YT Music", art), entry("2", "Liked songs", "Spotify"),
            entry("3", "Radio Harbour", "Deezer"), entry("4", "Low Tide", "TIDAL", art)))

    private fun players() = CustomListWithBitmaps(1L, CustomLists.OPEN_PLAYERS, listOf(
            entry("1", "Symfonium", "Playing"), entry("2", "YouTube Music", "Paused"),
            entry("3", "Poweramp", null)), activeEntryId = "1")

    private fun outputs() = CustomListWithBitmaps(1L, CustomLists.AUDIO_OUTPUTS, listOf(
            entry("1", "Galaxy Buds2", "Current"), entry("2", "Phone", null)), activeEntryId = "1")

    private fun actions() = listOf("Volume up", "Back 10 seconds", "Close").map {
        ButtonAction(it, androidx.core.content.ContextCompat.getDrawable(
                context, com.svartifoss.snfell.common.R.drawable.action_replay_10), it)
    }

    private fun queue() = listOf("Low Tide", "Harbour Lights", "Paper Boats", "Morning Ferry").mapIndexed {
        index, title -> QueueItemUi("$index", title, "The Long Weekend", isPlaying = index == 1)
    }

    private fun wear(look: Look) {
        prefs.edit().clear().apply {
            look.strings.forEach { (key, value) -> putString(key, value) }
            look.dim?.let { putInt("album_art_dim_strength", it) }
        }.commit()
        val art = look.art ?: return
        val triad = look.triad ?: return
        AlbumPaletteCache.put(art, PanelAppearanceResolver.accentSource(
                prefs, PanelAppearanceResolver.appearanceContext(prefs)), triad.copy(materialSeed = triad.primary))
    }

    private var showing by mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
    private var started = false

    private fun shoot(name: String, content: @Composable () -> Unit): Bitmap {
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
        // Twice: the ground is measured after it is laid out, and dresses what lies on it.
        repeat(2) {
            compose.mainClock.advanceTimeBy(1_500)
            compose.waitForIdle()
        }
        OUTPUT.mkdirs()
        val file = File(OUTPUT, "window_$name.png")
        compose.onRoot().captureRoboImage(file.path)
        return BitmapFactory.decodeFile(file.path)
    }

    private fun tone(color: Int): Double = 100.0 * Legibility.luminance(color)

    private fun distance(one: Int, other: Int): Int = maxOf(
            abs((one shr 16 and 0xFF) - (other shr 16 and 0xFF)),
            abs((one shr 8 and 0xFF) - (other shr 8 and 0xFF)), abs((one and 0xFF) - (other and 0xFF)))

    private fun triad(primary: Long, secondary: Long, tertiary: Long) =
            PanelTriad(primary.toInt(), secondary.toInt(), tertiary.toInt())

    private fun blend(top: Long, bottom: Long): Bitmap = painted {
        shader = LinearGradient(0f, 0f, 0f, 300f, top.toInt(), bottom.toInt(), Shader.TileMode.CLAMP)
    }

    /** A cover with no ink of its own: near black on one side and near white on the other. */
    private fun halves(): Bitmap = painted {
        shader = LinearGradient(0f, 0f, 300f, 40f, intArrayOf(0xFF101418.toInt(), 0xFF101418.toInt(),
                0xFFF4F4F0.toInt(), 0xFFF4F4F0.toInt()), floatArrayOf(0f, .48f, .52f, 1f), Shader.TileMode.CLAMP)
    }

    private fun painted(brush: Paint.() -> Unit): Bitmap {
        val bitmap = Bitmap.createBitmap(300, 300, Bitmap.Config.ARGB_8888)
        Canvas(bitmap).drawRect(0f, 0f, 300f, 300f, Paint().apply(brush))
        return bitmap
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/wear")

        /** The screen in pixels. */
        const val SIDE = 384

        /** Softened second lines are meant to be quieter, and a thin letter never reaches its colour. */
        const val MIN_TEXT = 2.5
        const val MIN_METER = 2.6
        const val MIN_APART = 1.6

        /** How far a colour has to move, of 255, to count as another. */
        const val CHANGED = 24

        val ACCENT = 0xFFF2A65A.toInt()
        val SECOND = 0xFFC4566B.toInt()
        val THIRD = 0xFF6D5BA8.toInt()

        val OWN_THEMES = listOf("Night drive", "Rain on glass").mapIndexed { index, name ->
            WatchFaceOption("custom:$index", labelRes = 0, customName = name, baseFace = "poster")
        }
    }
}
