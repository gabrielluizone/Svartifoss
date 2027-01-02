package com.svartifoss.snfell.watch.screenshots

import android.app.Application
import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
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
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.Density
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.graphics.drawable.toBitmap
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.matejdro.wearutils.preferences.definition.PreferenceDefinition
import com.svartifoss.snfell.common.ActivityVisibility
import com.svartifoss.snfell.common.AodLayouts
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.TextBlockPosition
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.watch.view.face.ArtistFace
import com.svartifoss.snfell.watch.view.face.AuroraFace
import com.svartifoss.snfell.watch.view.face.CarouselFace
import com.svartifoss.snfell.watch.view.face.ChatFace
import com.svartifoss.snfell.watch.view.face.ChronoAmbientFace
import com.svartifoss.snfell.watch.view.face.DepthFace
import com.svartifoss.snfell.watch.view.face.EclipseFace
import com.svartifoss.snfell.watch.view.face.ExpressiveFace
import com.svartifoss.snfell.watch.view.face.FaceMiniButton
import com.svartifoss.snfell.watch.view.face.FaceSong
import com.svartifoss.snfell.watch.view.face.FrameFace
import com.svartifoss.snfell.watch.view.face.HaloFace
import com.svartifoss.snfell.watch.view.face.HexFrameAmbientFace
import com.svartifoss.snfell.watch.view.face.ImmersiveFace
import com.svartifoss.snfell.watch.view.face.MaterialFace
import com.svartifoss.snfell.watch.view.face.MetadataFace
import com.svartifoss.snfell.watch.view.face.MinuteRingAmbientFace
import com.svartifoss.snfell.watch.view.face.NoteFace
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceListener
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceState
import com.svartifoss.snfell.watch.view.face.PosterFace
import com.svartifoss.snfell.watch.view.face.QueueCard
import com.svartifoss.snfell.watch.view.face.RibbonFace
import com.svartifoss.snfell.watch.view.face.ScenePlayerFace
import com.svartifoss.snfell.watch.view.face.SceneStudio
import com.svartifoss.snfell.watch.view.face.SpectrumFace
import com.svartifoss.snfell.watch.view.face.SplitFace
import com.svartifoss.snfell.watch.view.face.StudioFace
import com.svartifoss.snfell.watch.view.face.TransportFace
import com.svartifoss.snfell.watch.view.face.VerseFace
import com.svartifoss.snfell.watch.view.face.VinylFace
import com.svartifoss.snfell.watch.view.face.withSystemFontScale
import com.svartifoss.snfell.common.R as commonR
import org.json.JSONObject
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/**
 * Every Compose face of the watch, drawn on a small round watch (192dp, the size Google's Wear OS
 * review uses) with a song playing, then again at the large system font size the same review
 * checks, plus the nothing-playing screen and the always-on faces.
 *
 * The faces are drawn straight from a [NowPlayingFaceState], the same contract `MainActivity`
 * feeds them, so a picture shows what the face does with that state and nothing of the host
 * around it (stem buttons, mini-button row, quick panel, the Classic and Matejdro View faces).
 * The emulator workflow covers the real activity.
 *
 * Pictures go to `build/screenshots/wear/`. See `gradle/screenshots.gradle`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w192dp-h192dp-round-xhdpi")
class WatchFacesScreenshotTest {

    @get:Rule
    val compose = createComposeRule()

    @Test
    fun playing() = eachFace("playing") { playingState() }

    /** The same song with a cover that is almost white, which is where light ink disappears. */
    @Test
    fun paleCover() = eachFace("pale") {
        val cover = paleCoverArt().asImageBitmap()
        playingState().let { state ->
            state.copy(albumArt = cover, queueCards = state.queueCards.map {
                if (it.art == null) it else it.copy(art = cover)
            })
        }
    }

    @Test
    fun largeFont() = eachFace("large_font", fontScale = 1.24f) {
        playingState().copy(
                title = "An Unusually Long Song Title That Has To Wrap",
                artist = "A Band With A Long Name Too")
    }

    @Test
    fun nothingPlaying() {
        for (face in listOf("expressive", "poster", "studio", "material")) {
            shoot("idle_$face") {
                Face(face, NowPlayingFaceState(idle = true, idleMessage = "Nothing playing"))
            }
        }
    }

    @Test
    fun alwaysOn() {
        val ambient = playingState().copy(ambient = true)
        for (face in AMBIENT_FACES) {
            shoot("aod_$face") { Face(face, ambient) }
        }
    }

    /** Chat lays its circles out with the messages, which a third one leaves the least room. */
    @Test
    fun chatCircles() = chatCircles("small")

    /** As large as a TicWatch Pro 5. */
    @Test
    @Config(qualifiers = "w233dp-h233dp-round-xhdpi")
    fun chatCirclesOnALargeWatch() = chatCircles("large")

    @Test
    fun pillErasSmall() = pillEras("192")

    @Test
    @Config(qualifiers = "w225dp-h225dp-round-xhdpi")
    fun pillErasMiddle() = pillEras("225")

    @Test
    @Config(qualifiers = "w233dp-h233dp-round-xhdpi")
    fun pillErasLarge() = pillEras("233")

    private fun pillEras(size: String) {
        val state = playingState().copy(ambient = true)
        for (era in 0..2) for (face in listOf("expressive", "material", "vinyl", "poster", "studio", "eclipse")) {
            com.svartifoss.snfell.common.AmbientGeometry.era = era
            shoot("era${era}_${face}_$size") { Face(face, state) }
        }
        com.svartifoss.snfell.common.AmbientGeometry.era = 2
    }

    private fun chatCircles(watch: String) {
        val context = ApplicationProvider.getApplicationContext<Application>()
        val buttons = listOf(commonR.drawable.action_shuffle, commonR.drawable.action_open_playlist,
                commonR.drawable.action_open_menu).mapIndexed { index, icon ->
            FaceMiniButton(index, ContextCompat.getDrawable(context, icon)!!.toBitmap(96, 96).asImageBitmap())
        }
        val state = playingState().copy(showClock = true)
        for (count in 0..3) {
            val shown = state.copy(miniButtons = buttons.take(count))
            shoot("chat_${watch}_$count") { Face("chat", shown) }
            shoot("aod_chat_${watch}_$count") { Face("chat", shown.copy(ambient = true)) }
        }
        val three = state.copy(miniButtons = buttons)
        shoot("chat_${watch}_3_no_clock") { Face("chat", three.copy(showClock = false)) }
        shoot("chat_${watch}_3_no_time") { Face("chat", three.copy(showTrackTime = false)) }
        for (position in listOf(TextBlockPosition.TOP, TextBlockPosition.MIDDLE)) {
            shoot("chat_${watch}_3_${position.preferenceValue}") {
                Face("chat", three.copy(textBlockPosition = position))
            }
        }
    }

    private fun eachFace(
            prefix: String,
            fontScale: Float = 1f,
            state: () -> NowPlayingFaceState
    ) {
        val failures = mutableListOf<String>()
        for (face in PLAYER_FACES) {
            try {
                shoot("${prefix}_$face", face) {
                    // Same as MainActivity: the system font size goes into the faces' own sizes.
                    val own = asNew(state(), face)
                    val sized = if (face == "chat") own else own.withSystemFontScale(fontScale)
                    Face(face, sized)
                }
            } catch (e: Throwable) {
                failures += "$face: ${e.javaClass.simpleName}: ${e.message?.lineSequence()?.firstOrNull()}"
            }
        }
        check(failures.isEmpty()) { "Faces that could not be drawn:\n" + failures.joinToString("\n") }
    }

    /** What the phone writes on a new install, as the watch then receives it. */
    private val newInstall: SharedPreferences by lazy {
        val shipped = JSONObject(File("../mobile/src/main/res/raw/default_config.json").readText())
                .getJSONObject("preferences")
        ApplicationProvider.getApplicationContext<Application>()
                .getSharedPreferences("new install", Context.MODE_PRIVATE)
                .also { prefs ->
                    prefs.edit {
                        for (key in shipped.keys()) {
                            when (val value = shipped.getJSONObject(key).get("value")) {
                                is Boolean -> putBoolean(key, value)
                                else -> putString(key, value.toString())
                            }
                        }
                    }
                }
    }

    /**
     * [state] as `MainActivity` has it for [face] on a new install: what sits at the bottom of the
     * screen is the row of mini buttons where the face comes with it, and nothing where it does
     * not. The row itself is a View of the host, so it is a gap here. Half of each, which is what
     * the state's own defaults are, pushed the time up into the covers and the controls.
     */
    private fun asNew(state: NowPlayingFaceState, face: String): NowPlayingFaceState {
        val context = AppearanceContext.BuiltIn(face)
        fun on(setting: PreferenceDefinition<Boolean>) =
                FaceScopedPreferences.getBoolean(newInstall, setting, context)
        fun text(setting: PreferenceDefinition<String>) =
                FaceScopedPreferences.getString(newInstall, setting, context)
        val buttons = text(MiscPreferences.WEAR_MINI_BUTTONS_MODE) != ActivityVisibility.NEVER
        return state.copy(
                showDefaultBottomPills = !buttons,
                miniButtonsTopFraction = if (buttons) TitleBand.UP_NEXT_PILL_TOP else 1f,
                showControls = on(MiscPreferences.WEAR_PLAYER_CONTROLS_VISIBLE) ||
                        face == "expressive" || face == "material",
                showInternalProgress = on(MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE),
                showTrackTime = text(MiscPreferences.WEAR_TRACK_TIME_MODE) != "never",
                titleTextMode = text(MiscPreferences.WEAR_TITLE_TEXT_MODE),
                showClock = on(MiscPreferences.ALWAYS_SHOW_TIME),
                titleCentered = on(MiscPreferences.WEAR_TITLE_CENTERED))
    }

    /** What the one composition shows; swapped per picture, since a rule takes one setContent. */
    private var showing by mutableStateOf<Pair<String, @Composable () -> Unit>?>(null)
    private var started = false

    private fun shoot(name: String, face: String? = null, content: @Composable () -> Unit) {
        if (!started) {
            started = true
            compose.mainClock.autoAdvance = false
            compose.setContent {
                val density = LocalDensity.current
                CompositionLocalProvider(LocalDensity provides Density(density.density, fontScale = 1f)) {
                    Box(Modifier.fillMaxSize().clip(CircleShape).background(Color.Black)) {
                        showing?.let { (id, draw) -> key(id) { draw() } }
                    }
                }
            }
        }
        // Told to the composition before its clock moves. Written from here and left at that, the
        // change was still waiting when the picture was taken, which then showed the face before it
        // (and black, for the first of each test).
        compose.runOnIdle {
            showing = name to content
            Snapshot.sendApplyNotifications()
        }
        // Past the entrance animations (track text slide-in, cover cross-fade).
        settle(2_500)
        SceneFaces.of(face)?.let { scene ->
            // The pictures of a drawn layout are made on a thread of their own, in real time.
            val limit = System.currentTimeMillis() + SCENE_WAIT_MS
            while (SceneStudio.shown?.scene !== scene.scene && System.currentTimeMillis() < limit) {
                Thread.sleep(20)
                settle(100)
            }
            check(SceneStudio.shown?.scene === scene.scene) { "The pictures of $face were not made" }
            settle(2_500)
        }
        compose.onRoot().captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    private fun settle(ms: Long) {
        compose.mainClock.advanceTimeBy(ms)
        compose.waitForIdle()
        compose.runOnIdle { Snapshot.sendApplyNotifications() }
        compose.mainClock.advanceTimeBy(100)
        compose.waitForIdle()
    }

    /**
     * Mirrors the `when` in `MainActivity.onCreate` that picks a face for the shared ComposeView,
     * with that activity's default cover shapes.
     */
    @Composable
    private fun Face(face: String, state: NowPlayingFaceState) {
        val listener = NoOpListener
        when (face) {
            "vinyl" -> VinylFace(state = state, listener = listener)
            "poster" -> PosterFace(state = state, listener = listener)
            "studio" -> StudioFace(state = state, listener = listener)
            "halo" -> HaloFace(state = state, listener = listener)
            "aurora" -> AuroraFace(state = state, listener = listener)
            "eclipse" -> EclipseFace(state = state, listener = listener)
            "spectrum" -> SpectrumFace(state = state, listener = listener)
            "material" -> MaterialFace(state = state, listener = listener)
            "immersive" -> ImmersiveFace(state = state, listener = listener)
            "depth" -> DepthFace(state = state, listener = listener)
            "now_playing", "kitkat" -> TransportFace(face, state, listener)
            "chat" -> ChatFace(state = state, listener = listener,
                    coverShape = CoverShape.CIRCLE, showCover = true)
            "split" -> SplitFace(state = state, listener = listener)
            "note" -> NoteFace(state = state, listener = listener,
                    coverShape = CoverShape.CIRCLE, showCover = true)
            "verse" -> VerseFace(state = state, listener = listener)
            "metadata" -> MetadataFace(state = state, listener = listener,
                    coverShape = CoverShape.ROUNDED, showCover = true)
            "ribbon" -> RibbonFace(state = state, listener = listener)
            "frame" -> FrameFace(state = state, listener = listener)
            "artist" -> ArtistFace(state = state, listener = listener)
            "carousel" -> CarouselFace(state = state, listener = listener,
                    cardShape = CoverShape.ROUNDED)
            in SceneFaces.KEYS -> ScenePlayerFace(face, state, listener)
            "chrono" -> ChronoAmbientFace(state = state)
            "minute_ring" -> MinuteRingAmbientFace(state = state)
            "hex_frame" -> HexFrameAmbientFace(state = state)
            else -> ExpressiveFace(state = state, listener = listener)
        }
    }

    private fun playingState(): NowPlayingFaceState {
        val title = "Harbour Lights"
        val artist = "The Quiet Tides"
        val cover = sampleCover().asImageBitmap()
        return NowPlayingFaceState(
                title = title,
                artist = artist,
                song = FaceSong(title, artist, ACCENT, true),
                idle = false,
                playing = true,
                progress = .42f,
                seekable = true,
                positionMs = 96_000L,
                durationMs = 228_000L,
                showTrackTime = true,
                accentColor = ACCENT,
                materialSurfaceColor = ACCENT,
                secondaryAccentColor = SECONDARY,
                tertiaryAccentColor = TERTIARY,
                progressColor = ACCENT,
                artistColor = ACCENT,
                albumArt = cover,
                upNextTitle = "Low Tide",
                upNextArtist = artist,
                previousTitle = "Breakwater",
                queueCards = listOf(
                        QueueCard("1", "Low Tide", artist, cover),
                        QueueCard("2", "Fog Signal", artist, null),
                        QueueCard("3", "Lantern", "Second Artist", cover)),
                clockText = "10:09")
    }

    /** A made-up cover: warm sunset gradient, a pale sun and a dark horizon. */
    private fun sampleCover(): Bitmap {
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

    /** Another made-up cover: a pale paper sky with one soft shape on it. */
    private fun paleCoverArt(): Bitmap {
        val size = 300
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(0xFFF3F0EA.toInt())
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)
        paint.color = 0xFFF2C9A8.toInt()
        canvas.drawCircle(size * .7f, size * .3f, size * .18f, paint)
        paint.color = 0xFFDDE6EC.toInt()
        canvas.drawRect(0f, size * .72f, size.toFloat(), size.toFloat(), paint)
        return bitmap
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
        const val ACCENT = 0xFFF2A65A.toInt()
        const val SECONDARY = 0xFFC4566B.toInt()
        const val TERTIARY = 0xFF6D5BA8.toInt()

        /** The faces a person can pick for the awake screen. Classic and Matejdro are Views. */
        val PLAYER_FACES: List<String> =
                (ThemeAppearance.ALLOWED_BASE_FACES - setOf("classic", "matejdro")).toList()

        /** Every always-on screen on the phone's list, except Classic's, which is a View. */
        val AMBIENT_FACES = listOf("expressive", "chrono", "minute_ring", "hex_frame", "material",
                "poster", "studio", "immersive", "carousel", "chat", "split", "note", "verse", "artist",
                "ribbon", "frame", "eclipse") + AodLayouts.KEYS

        /** How long the pictures of one drawn layout may take on a busy machine. */
        const val SCENE_WAIT_MS = 20_000L
    }
}
