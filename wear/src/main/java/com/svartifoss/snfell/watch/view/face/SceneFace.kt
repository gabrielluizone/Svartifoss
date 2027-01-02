package com.svartifoss.snfell.watch.view.face

import androidx.compose.animation.animateColorAsState
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.CoverFrame
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.watch.theme.FetchedFonts
import com.svartifoss.snfell.watch.theme.UserFont
import com.svartifoss.snfell.common.scene.SceneTypes
import com.svartifoss.snfell.common.scene.SceneType
import android.content.Context
import android.graphics.Paint
import android.graphics.Typeface
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AlbumArtMotion
import com.svartifoss.snfell.common.CoverMotion
import com.svartifoss.snfell.common.SpecialEliteKeywordPolicy
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.TransportMorph
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.scene.AppSceneFonts
import com.svartifoss.snfell.common.scene.LetterEffects
import com.svartifoss.snfell.common.scene.SceneAlwaysOn
import com.svartifoss.snfell.common.scene.SceneBlock
import com.svartifoss.snfell.common.scene.SceneClock
import com.svartifoss.snfell.common.scene.SceneColors
import com.svartifoss.snfell.common.scene.SceneCover
import com.svartifoss.snfell.common.scene.SceneDeal
import com.svartifoss.snfell.common.scene.SceneFace
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneFonts
import com.svartifoss.snfell.common.scene.SceneLine
import com.svartifoss.snfell.common.scene.SceneMath
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.common.scene.ScenePage
import com.svartifoss.snfell.common.scene.ScenePen
import com.svartifoss.snfell.common.scene.ScenePose
import com.svartifoss.snfell.common.scene.SceneSong
import com.svartifoss.snfell.common.scene.SceneStage
import com.svartifoss.snfell.watch.communication.PhoneConnection
import com.svartifoss.snfell.watch.theme.flexFontFamily
import com.svartifoss.snfell.watch.theme.watchSceneFonts
import com.svartifoss.snfell.watch.util.FrontActivity
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.compose.rememberWallClockTime
import kotlin.math.roundToInt
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

/**
 * The song itself. The two lines of the state change with what the player has to say, such as
 * "Paused" in the place of the artist, and a layout that draws a picture of its own from the song
 * needs the real names.
 */
data class FaceSong(
        val title: String,
        val artist: String,
        val artistColor: Int,
        val showArtist: Boolean)

/**
 * A layout that both apps draw with the same code, in `common/scene`.
 *
 * What is added here is what only the watch has: the frames, the position between two samples, the
 * ordinary lines of text, the touch in the middle and what a screen reader says.
 */
@Composable
internal fun ScenePlayerFace(key: String, state: NowPlayingFaceState, listener: NowPlayingFaceListener) {
    val face = SceneFaces.of(key) ?: return
    if (state.ambient) {
        SceneAmbient(face, state)
        return
    }
    val buttons = face.scene.buttons
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val screen = minOf(maxWidth, maxHeight)
        Box(Modifier.fillMaxSize().describing(state, listener.takeIf { buttons == null }),
                contentAlignment = Alignment.Center) {
            PlayerBackgroundTreatment(state)
            val veil by animateColorAsState(Color(state.sceneVeil), label = "sceneVeil")
            Canvas(Modifier.fillMaxSize()) { if (veil.alpha > 0f) drawRect(veil) }
            Box(Modifier.size(screen)) {
                val clock = if (state.showClock) rememberWallClockTime() else null
                val next = rememberNext(face, state)
                val frames = rememberSceneFrames(face, state, next != null, screen)
                ScenePictures(face, state, clock, next, frames, screen)
                CompositionLocalProvider(LocalCoverGround provides rememberScenePage(face, state)) {
                    if (face.scene.deals) SceneCards(face, state, frames, screen)
                    SceneText(face, state, clock, frames, screen)
                }
                if (face.scene.drawsOver) SceneOver(face, state, clock, frames)
                CenterGestureRegion(listener, touchScale = state.centerTouchScale, size = screen * .5f)
            }
        }
        if (buttons != null) SceneControls(key, buttons, screen, state, listener)
    }
}


/**
 * Letters on a canvas say nothing to a screen reader, so all of it is described as one thing. It is
 * also the play button of a layout without one, and then has the [listener].
 */
@Composable
private fun Modifier.describing(state: NowPlayingFaceState, listener: NowPlayingFaceListener?): Modifier {
    val said = listOfNotNull(
            state.song?.title ?: state.title.ifBlank { state.idleMessage },
            state.song?.artist,
            stringResource(R.string.playback_stopped).takeIf { state.song != null && !state.playing })
            .filter { it.isNotBlank() }.joinToString()
    val action = stringResource(if (state.playing) R.string.action_name_pause else R.string.action_name_play)
    return clearAndSetSemantics {
        contentDescription = said
        if (listener == null) return@clearAndSetSemantics
        role = Role.Button
        onClick(action) {
            listener.onPlayPauseTap()
            true
        }
    }
}

/** Fills in what [state] says. The position and what moves are set for each frame. */
private fun SceneMoment.take(face: SceneFace, state: NowPlayingFaceState, colors: SceneColors) {
    val song = state.song
    isMessage = song == null
    title = song?.title ?: state.title.ifBlank { state.idleMessage }
    artist = if (song != null) song.artist else state.artist
    playing = state.playing
    progress = if (state.live) null else state.progress
    positionMs = state.positionMs
    durationMs = state.durationMs
    showTitle = state.showTitle || song == null
    showArtist = if (song != null) song.showArtist else state.artist.isNotBlank()
    showTime = face.drawsTime && state.showTrackTime && song != null
    timeCount = state.timeCount
    acousticStrings = state.acousticStrings
    ground = state.sceneGround
    page = face.pageOf(state.coverGround, state.sceneGround)
    details = state.sceneDetails
    countdownDrain = state.countdownDrain
    showHeard = state.showInternalProgress || !face.drawsHeard
    rest = face.scene.rest
    heardInk = state.progressColor.takeIf { state.progressColorChosen && showHeard }
    showButtons = state.showsButtons
    // The queue has an order while it is shuffled too, and the player does not follow it.
    nextTitle = if (state.shuffled) "" else state.upNextTitle
    previousTitle = if (state.shuffled) "" else state.previousTitle
    for (zone in zones.indices) zones[zone] = state.zoneIcons.getOrNull(zone)
    live = state.liveLabel
    clockInk = state.clockColor
    this.colors = colors
}

/** The user's play mark on its way to their pause mark, made again only when they choose another. */
@Composable
private fun rememberMarks(state: NowPlayingFaceState): TransportMorph =
        remember(state.playGlyph, state.pauseGlyph) { TransportMorph(state.playGlyph, state.pauseGlyph) }

@Composable
private fun rememberSceneColors(state: NowPlayingFaceState): SceneColors =
        remember(state.accentColor, state.secondaryAccentColor, state.tertiaryAccentColor) {
            SceneColors(state.accentColor, state.secondaryAccentColor, state.tertiaryAccentColor)
        }

/** What a frame is drawn from, for the canvas under the text and the one over it. */
@Stable
private class SceneFrames(fonts: SceneFonts) {
    val pen = ScenePen(fonts)
    val clock = SceneClock()
    val pose = ScenePose()
    private val count = mutableIntStateOf(0)

    fun next() {
        count.intValue++
    }

    /** Read while drawing, so that a new frame draws again without composing anything. */
    fun follow() = count.intValue

    /** When the position was sampled, by this watch's own clock, and whether it goes on from there. */
    var sampledAt = 0L
    var moves = false

    /** The state of a song that is leaving: it stands where it was. */
    fun SceneMoment.rest() {
        flow = this@SceneFrames.clock.flow
        seconds = this@SceneFrames.clock.seconds
    }

    fun SceneMoment.move(speed: Float) {
        rest()
        if (!moves) return
        val passed = ((SystemClock.elapsedRealtime() - sampledAt) * speed).toLong()
        if (durationMs <= 0L) {
            positionMs += passed
            return
        }
        positionMs = (positionMs + passed).coerceIn(0L, durationMs)
        if (progress != null) progress = positionMs.toFloat() / durationMs
    }
}

/**
 * Asks for a frame whenever the drawing has moved by one pixel, and for none while it stands still.
 */
@Composable
private fun rememberSceneFrames(
        face: SceneFace, state: NowPlayingFaceState, hasNext: Boolean, screen: Dp
): SceneFrames {
    val context = LocalContext.current
    val frames = remember { SceneFrames(watchSceneFonts(context)) }
    frames.sampledAt = remember(state.positionMs, state.playing) { SystemClock.elapsedRealtime() }
    frames.moves = state.playing && !WatchMotion.batterySaver

    val decorated = WatchMotion.decoration
    val scale = with(LocalDensity.current) { screen.toPx() } / SceneMath.SIZE
    val now = remember { SceneMoment() }
    now.take(face, state, rememberSceneColors(state))
    now.decorated = decorated
    // Battery saver keeps the host's own samples, two a second, and draws nothing in between.
    val speed = if (WatchMotion.batterySaver) 0f else face.scene.speed(now) * scale
    val pause = if (speed <= 0f) LONGEST_PAUSE_MS
            else (1000f / speed).toLong().coerceIn(SHORTEST_PAUSE_MS, LONGEST_PAUSE_MS)
    val view = LocalView.current
    val still by rememberUpdatedState(speed <= 0f)
    val deals = face.scene.deals
    // A card that is put down or turned over cannot wait for the end of a long pause.
    val cards = if (deals) SceneStudio.cards else null
    val nextLies = deals && hasNext && state.sceneDetails && state.song != null
    LaunchedEffect(state.playing, decorated, pause, cards, nextLies) {
        while (true) {
            withFrameNanos {
                frames.clock.advance(it / 1_000_000L, state.playing, decorated)
                // With an overlay on the face a card is where it was going at once.
                if (deals) SceneStudio.advance(it / 1_000_000L, decorated && view.isShown, nextLies)
            }
            frames.next()
            // Every frame of a card on its way.
            if (deals && SceneStudio.deal.isMoving) continue
            val easing = frames.clock.isEasing(state.playing)
            if (still && !easing) return@LaunchedEffect
            // The wait for the frame itself is part of the time between two of them. An overlay
            // hides the face, and nobody sees it move until that closes.
            delay(if (view.isShown) (if (easing) SHORTEST_PAUSE_MS else pause) - FRAME_MS else LONGEST_PAUSE_MS)
        }
    }
    return frames
}

/** The cover of the next song, for a layout that shows it. */
@Composable
private fun rememberNext(face: SceneFace, state: NowPlayingFaceState): SceneCover? =
        remember(face, state.upNextCover, state.coverTreatment) {
            if (face.key in SceneFaces.SHOWS_NEXT) state.upNextCover?.takeUnless { it.isRecycled }
                    ?.let { SceneCover(state.coverTreatment.applyTo(it)) } else null
        }

/**
 * The drawing. Its pictures are made once for a song, and the next song's fade in over them. Until
 * those are ready the old ones stay as the last song left them.
 */
@Composable
private fun ScenePictures(
        face: SceneFace, state: NowPlayingFaceState, clock: String?, next: SceneCover?, frames: SceneFrames,
        screen: Dp
) {
    val context = LocalContext.current
    val colors = rememberSceneColors(state)
    val scale = with(LocalDensity.current) { screen.toPx() } / SceneMath.SIZE
    // One that lies on the background has the cover that is to be seen there, also under a message.
    val cover = state.albumArt.takeIf { if (face.drawsCover) state.song != null else !state.albumArtHidden }
    val title = state.song?.title.orEmpty()
    val artist = state.song?.artist.orEmpty()
    val picture = remember(cover) { cover?.asAndroidBitmap()?.let(::SceneCover) }
    val song = face.song(title, artist, picture, colors, scale, titleInk = state.titleColor,
            artistInk = state.song?.artistColor?.takeIf { state.artistColorChosen },
            showTitle = state.showTitle, showArtist = state.song?.showArtist != false,
            type = typesOf(state, LocalDensity.current.density), fontRevision = FetchedFonts.revision * 31 + UserFont.changes, coverShape = state.windowShape,
            titleHeld = state.titleHeld, artistHeld = state.artistHeld,
            page = face.pageOf(state.coverGround, state.sceneGround),
            heardInk = state.progressColor.takeIf { state.progressColorChosen && state.showInternalProgress })
    val shown = SceneStudio.shown
    LaunchedEffect(face, song, shown == null) {
        // A new song brings its name, its cover and its colours one after the other.
        if (shown != null) delay(SETTLE_MS)
        SceneStudio.show(context, face, song)
    }

    val marks = rememberMarks(state)
    val decorated = WatchMotion.decoration
    val frame = remember { CoverFrame() }
    AnimatedContent(
            targetState = shown?.takeIf { it.scene === face.scene },
            transitionSpec = {
                coverTransition(if (state.albumArtFade) CoverMotion(AlbumArtMotion.DURATION_MS, 1f, 0f)
                        else CoverMotion.NONE)
            },
            modifier = Modifier.fillMaxSize(),
            label = "scenePictures"
    ) { made ->
        if (made == null) return@AnimatedContent
        val now = remember { SceneMoment().apply { take(face, state, colors) } }
        val current = made.song.title == title && made.song.artist == artist
        Canvas(Modifier.fillMaxSize()) {
            frames.follow()
            if (current) {
                now.take(face, state, colors)
                now.next = next
                now.deal = SceneStudio.deal
                now.marks = marks
                now.clock = clock
                now.decorated = decorated
            }
            with(frames) { if (current) now.move(state.playbackSpeed) else now.rest() }
            draw(frames.pen) { made.pictures.draw(frames.pen, now) }
            // A layout without a window of its own is cut as a whole, its drawing with it.
            state.frameShape?.let { shape ->
                drawIntoCanvas { frame.draw(it.nativeCanvas, shape, size.width, state.moonHeard) }
            }
        }
    }
}

/**
 * The cards of a layout that deals its songs, each with its names on it. The card on top keeps the
 * names of its own song until the pictures of the next one are ready, so that the photo and what is
 * written on it change together.
 */
@Composable
private fun SceneCards(face: SceneFace, state: NowPlayingFaceState, frames: SceneFrames, screen: Dp) {
    val title = state.song?.title.orEmpty()
    val artist = state.song?.artist.orEmpty()
    val cards = SceneStudio.cards.filter { it.shown.scene === face.scene }
    val top = cards.firstOrNull { it.card === SceneStudio.deal.top }?.shown?.song
    val current = top != null && top.title == title && top.artist == artist
    // The screen may open on a song that changed while it was away. That one is shown at once, and so
    // is one whose pictures did not come.
    var met by remember { mutableStateOf(false) }
    var late by remember(title, artist) { mutableStateOf(false) }
    LaunchedEffect(title, artist, current) {
        if (current) {
            met = true
        } else {
            delay(LATEST_CARD_MS)
            late = true
        }
    }
    val decorated = WatchMotion.decoration
    val dealt = decorated && state.albumArtFade && met && !late
    SideEffect { SceneStudio.deals = dealt }

    val colors = rememberSceneColors(state)
    val fade = if (state.albumArtFade) CoverMotion(AlbumArtMotion.DURATION_MS, 1f, 0f) else CoverMotion.NONE
    cards.forEach { laid ->
        key(laid.card.id) {
            val now = remember { SceneMoment() }
            fun SceneMoment.see() {
                take(face, state, colors)
                this.decorated = decorated
                deal = SceneStudio.deal
                card = laid.card
            }
            now.see()
            // Another picture of the same song, as when its cover comes after its name.
            AnimatedContent(targetState = laid.shown, transitionSpec = { coverTransition(fade) },
                    modifier = Modifier.fillMaxSize(), label = "sceneCard") { made ->
                Canvas(Modifier.fillMaxSize()) {
                    frames.follow()
                    now.see()
                    with(frames) { now.move(state.playbackSpeed) }
                    draw(frames.pen) { made.pictures.drawCard(frames.pen, now) }
                }
            }
            val waits = laid.card === SceneStudio.deal.top && (!met || late)
            // The card brings its text along, which has nothing to slide in on its own for.
            CompositionLocalProvider(LocalTrackTextSlideActive provides true) {
                face.scene.lines(now).filter { it.part in face.scene.onCard }.forEach { line ->
                    val says = if (waits) null else laid.card.says(line.part, now)
                    key(line.part) {
                        SceneText(face, if (says == null) line else line.copy(text = says), state, now, frames, screen)
                    }
                }
            }
        }
    }
}

/** What the words lie on where the background is a pale one that was picked, and null elsewhere. */
@Composable
private fun rememberScenePage(face: SceneFace, state: NowPlayingFaceState): GroundPicture? {
    val background = state.coverGround ?: return null
    val context = LocalContext.current
    val colors = rememberSceneColors(state)
    val made = SceneStudio.shown?.takeIf { it.scene === face.scene }
    val top = SceneStudio.cards.lastOrNull()?.takeIf { face.scene.deals && it.shown.scene === face.scene }
    return remember(background, made, top, colors, state.sceneGround, state.sceneDetails, state.showInternalProgress,
            state.progressColor, state.song == null) {
        if (made == null) return@remember background
        val pen = ScenePen(watchSceneFonts(context))
        val now = SceneMoment().apply {
            take(face, state, colors)
            decorated = false
        }
        ScenePage.of(background, pen) {
            made.pictures.draw(pen, now)
            if (top != null) {
                now.deal = SceneStudio.deal
                now.card = top.card
                top.shown.pictures.drawCard(pen, now)
            }
        }
    }
}

/** What is chosen for the texts, for a scene that draws some of them by itself. */
private fun typesOf(state: NowPlayingFaceState, density: Float): SceneTypes {
    // The axes of a text that has Flex for itself are its own, and those of the theme's font otherwise.
    fun axesOf(key: String?, own: WatchTypography.FlexAxes) =
            if (key == WatchTypography.FLEX_FONT_KEY) own else state.flexAxes
    return SceneTypes(
            countdownArtistPosition = state.countdownArtistPosition,
            countdownTitlePosition = state.countdownTitlePosition,
            title = SceneType.of(WatchTypography.titleFontKey(state.titleFontKey, state.fontKey), state.titleTypography,
                    axesOf(state.titleFontKey, state.titleFlexAxes),
                    effectsOf(state.titleShadow, state.titleOutline, state.titleBackdrop, density), state.titleTextMode),
            artist = SceneType.of(WatchTypography.artistFontKey(state.artistFontKey, state.fontKey),
                    state.artistTypography, axesOf(state.artistFontKey, state.artistFlexAxes),
                    effectsOf(state.artistShadow, state.artistOutline, state.artistBackdrop, density),
                    state.artistTextMode),
            time = SceneType.of(timeFamily(state), state.trackTimeTypography,
                    axesOf(state.trackTimeFontKey, state.trackTimeFlexAxes)),
            clock = SceneType.of(WatchTypography.clockFontKey(state.clockFontKey, state.fontKey), state.clockTypography,
                    axesOf(state.clockFontKey, state.clockFlexAxes)))
}

/** What the other layouts' text has around its letters, for the letters a scene draws. */
private fun effectsOf(shadow: Shadow?, outline: TextOutlinePaint?, plate: Color?, density: Float): LetterEffects? =
        if (shadow == null && outline == null && plate == null) null else LetterEffects(
                shadow = shadow?.color?.toArgb() ?: 0, shadowBlur = (shadow?.blurRadius ?: 0f) / density,
                shadowDrop = (shadow?.offset?.y ?: 0f) / density,
                outline = outline?.color?.toArgb() ?: 0, outlineWidth = outline?.widthFraction ?: 0f,
                outlineLeast = (outline?.minWidthPx ?: 0f) / density,
                plate = plate?.toArgb() ?: 0)

/** What a layout has over its text, for the song on screen. */
@Composable
private fun SceneOver(face: SceneFace, state: NowPlayingFaceState, clock: String?, frames: SceneFrames) {
    val made = SceneStudio.shown?.takeIf { it.scene === face.scene } ?: return
    val colors = rememberSceneColors(state)
    val now = remember { SceneMoment() }
    Canvas(Modifier.fillMaxSize()) {
        frames.follow()
        now.take(face, state, colors)
        now.clock = clock
        with(frames) { now.move(state.playbackSpeed) }
        draw(frames.pen) { made.pictures.drawOver(frames.pen, now) }
    }
}

private inline fun DrawScope.draw(pen: ScenePen, crossinline drawing: () -> Unit) =
        drawIntoCanvas { pen.on(it.nativeCanvas, size.minDimension) { drawing() } }

/** The always-on version, which draws its own text and moves with the minute. */
@Composable
private fun SceneAmbient(face: SceneFace, state: NowPlayingFaceState) {
    val context = LocalContext.current
    val pen = remember { ScenePen(watchSceneFonts(context)) }
    val now = remember { SceneMoment() }
    val colors = rememberSceneColors(state)
    var scale by remember { mutableFloatStateOf(1f) }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        Canvas(Modifier.fillMaxSize()) {
            now.take(face, state, colors)
            now.deal = SceneStudio.deal
            now.flow = 1f
            now.seconds = 0f
            now.decorated = false
            now.clock = state.clockText.takeIf { state.ambientShowClock && it.isNotBlank() }
            now.clockNotes = state.ambientClockNotes
            now.showTransport = state.ambientShowTransport
            now.showTitle = now.showTitle && state.ambientShowTrackInfo
            now.showArtist = now.showArtist && state.ambientShowTrackInfo
            now.showProgress = state.ambientShowProgress
            now.ink = state.ambientTint
            now.brightness = state.ambientIntensity.coerceIn(.2f, 1f)
            now.titleFamily = WatchTypography.titleFontKey(state.titleFontKey, state.fontKey)
                    ?: AppSceneFonts.GOOGLE_SANS
            now.clockFamily = face.aodClockFamily(
                    WatchTypography.clockFontKey(state.clockFontKey, state.fontKey) ?: AppSceneFonts.GOOGLE_SANS)
            drawIntoCanvas {
                scale = SceneAlwaysOn.draw(
                        face.scene, pen, it.nativeCanvas, size.minDimension, now, state.ambientRowTop)
            }
        }
        if (state.ambientShowTransport && state.song != null) {
            val screen = minOf(maxWidth, maxHeight)
            val one = screen * scale / SceneMath.SIZE
            for (button in face.scene.alwaysOnButtons) {
                // An empty zone has no picture there, and what is not drawn cannot be pressed.
                val zone = when (button.index) {
                    AodTransportRow.PREVIOUS -> ScreenQuadrant.LEFT
                    AodTransportRow.NEXT -> ScreenQuadrant.RIGHT
                    else -> null
                }
                if (zone != null && state.zoneIcons.getOrNull(zone) == null) continue
                Box(Modifier
                        .absoluteOffset(screen * (1f - scale) / 2f + one * (button.x - button.width / 2f),
                                one * (button.y - button.height / 2f))
                        .ambientControl(AmbientControl.transport(button.index))
                        .size(one * button.width, one * button.height))
            }
        }
    }
}

/** The ordinary lines, where the scene wants them and with every setting the text has. */
@Composable
private fun SceneText(
        face: SceneFace, state: NowPlayingFaceState, clock: String?, frames: SceneFrames, screen: Dp
) {
    val now = remember { SceneMoment() }
    now.take(face, state, rememberSceneColors(state))
    now.decorated = WatchMotion.decoration
    now.clock = clock
    // A layout may write one part as several lines, side by side.
    val pictures = SceneStudio.shown?.takeIf { it.scene === face.scene }?.pictures
    (pictures?.lines(now) ?: face.scene.lines(now)).forEach { line ->
        if (line.part in face.scene.onCard) return@forEach
        key(line.part, line.x) { SceneText(face, line.timedIn(timeFamily(state)), state, now, frames, screen) }
    }
    face.scene.block(now)?.let { SceneText(face, it, state, now, frames, screen) }
}

/**
 * Turns and moves a line with the thing it is written on. A line that stands straight gets no layer.
 * Put it before [onBaseline], so that it has the size of the screen.
 */
private fun Modifier.lying(
        face: SceneFace, part: SceneLine.Part, now: SceneMoment, frames: SceneFrames
): Modifier = if (!face.scene.lies(part, now, frames.pose)) this else graphicsLayer {
    frames.follow()
    with(frames) { now.rest() }
    val pose = frames.pose
    if (!face.scene.lies(part, now, pose)) return@graphicsLayer
    transformOrigin = TransformOrigin(pose.x / SceneMath.SIZE, pose.y / SceneMath.SIZE)
    rotationZ = pose.turn
    scaleX = pose.size
    scaleY = pose.size
    translationX = pose.right / SceneMath.SIZE * size.width
    translationY = pose.down / SceneMath.SIZE * size.height
}

/** The title and the artist where they share one room. */
@Composable
private fun SceneText(
        face: SceneFace, block: SceneBlock, state: NowPlayingFaceState, now: SceneMoment, frames: SceneFrames,
        screen: Dp
) {
    val scale = screen.value / SceneMath.SIZE
    val on = Modifier.lying(face, SceneLine.Part.TITLE, now, frames)
    val titleSpec = state.titleTypography
    val artistSpec = state.artistTypography
    val title = now.title.takeIf { now.showTitle && it.isNotBlank() }
    // A message has no artist the scene could have drawn.
    val artist = now.artist.takeIf {
        now.showArtist && it.isNotBlank() && (now.isMessage || SceneLine.Part.ARTIST !in face.pictured)
    }
    val family = sceneFont(face, SceneLine.Part.TITLE, now.title, block.title, state)
    val letters = rememberLetters(family, titleSpec)
    val written = remember(block, title, artist == null, state.titleTextMode, scale, titleSpec, artistSpec.scale, letters) {
        block.write(title?.let(titleSpec.case::apply), artist != null, state.titleTextMode, scale,
                titleSpec.scale, artistSpec.scale) { text, size -> letters.measureText(text) * size / letters.textSize }
    }
    if (title != null) {
        // The lines are made already, so they are only written here. A little more room than they
        // were measured with, or a rounded pixel would break one of them again.
        val line = SceneLine(SceneLine.Part.TITLE, y = written.titleY, size = written.title, color = block.titleColor,
                width = if (written.lines.size == 1) block.width else block.width * 1.05f, top = block.top,
                x = block.x, side = block.side)
        AdaptiveTitleText(
                text = written.lines.joinToString("\n"),
                mode = if (TitleTextMode.isMarquee(state.titleTextMode)) state.titleTextMode else WRITTEN_LINES,
                state = state, fontSize = (written.title * scale / titleSpec.scale).sp,
                color = titleTextColor(state, Color(line.color)), modifier = on.onBaseline(line, scale),
                fontStyle = state.titleFontStyle, fontFamily = family, typography = titleSpec,
                textAlign = alignOf(block.side),
                lineHeight = (written.title * scale / titleSpec.scale * block.leading).sp,
                maxLines = written.lines.size)
    }
    if (artist != null) {
        val line = SceneLine(SceneLine.Part.ARTIST, y = written.artistY, size = written.artist,
                color = block.artistColor, width = block.width * SceneBlock.ARTIST_WIDTH, top = block.top,
                x = block.x, side = block.side)
        ArtistLineText(
                text = artist, state = state, fontSize = (written.artist * scale / artistSpec.scale).sp,
                color = artistColor(state, line), modifier = on.onBaseline(line, scale),
                textAlign = alignOf(block.side),
                fontFamily = sceneFont(face, line.part, artist, block.artist, state))
    }
}

private fun alignOf(side: SceneLine.Side): TextAlign = when (side) {
    SceneLine.Side.START -> TextAlign.Start
    SceneLine.Side.CENTER -> TextAlign.Center
    SceneLine.Side.END -> TextAlign.End
}

private fun artistColor(state: NowPlayingFaceState, line: SceneLine): Color =
        state.song?.artistColor?.takeIf { state.artistColorChosen }?.let(::Color) ?: Color(line.color)

/** What a title is measured with, before its size is known. */
@Composable
private fun rememberLetters(family: FontFamily, spec: WatchTypography.TextSpec, features: String? = null): Paint {
    val typeface by LocalFontFamilyResolver.current.resolve(family, FontWeight(spec.weight),
            if (spec.italic) FontStyle.Italic else FontStyle.Normal)
    return remember(typeface, spec.trackingEm, features) {
        Paint(Paint.SUBPIXEL_TEXT_FLAG or Paint.LINEAR_TEXT_FLAG).also {
            it.typeface = typeface as? Typeface
            it.textSize = 100f
            it.letterSpacing = spec.trackingEm
            it.fontFeatureSettings = features
        }
    }
}

@Composable
private fun SceneText(
        face: SceneFace, line: SceneLine, state: NowPlayingFaceState, now: SceneMoment, frames: SceneFrames,
        screen: Dp
) {
    val scale = screen.value / SceneMath.SIZE
    val spec = when (line.part) {
        SceneLine.Part.TITLE -> state.titleTypography.takeIf { now.showTitle }
        SceneLine.Part.ARTIST -> state.artistTypography.takeIf { now.showArtist }
        SceneLine.Part.CLOCK -> state.clockTypography.takeIf { now.clock != null }
        SceneLine.Part.TIME -> state.trackTimeTypography.takeIf { now.showTime }
    } ?: return
    val size = line.sizeAt(scale, spec.scale).sp
    val align = alignOf(line.side)
    val place = Modifier.lying(face, line.part, now, frames).onBaseline(line, scale)
    when (line.part) {
        SceneLine.Part.TITLE -> {
            val text = line.text ?: now.title
            if (text.isBlank()) return
            AdaptiveTitleText(
                    text = text, mode = state.titleTextMode, state = state, fontSize = size,
                    color = titleTextColor(state, Color(line.color)), modifier = place,
                    fontStyle = state.titleFontStyle,
                    fontFamily = sceneFont(face, line.part, text, line.size, state), textAlign = align,
                    typography = state.titleTypography, maxLines = line.lines)
        }
        SceneLine.Part.ARTIST -> {
            val text = line.text ?: now.artist
            if (text.isBlank()) return
            ArtistLineText(
                    text = text, state = state, fontSize = size, modifier = place,
                    color = artistColor(state, line),
                    textAlign = align, fontFamily = sceneFont(face, line.part, text, line.size, state))
        }
        SceneLine.Part.CLOCK -> {
            val text = now.clock.orEmpty()
            val family = sceneFont(face, line.part, text, line.size, state)
            val fitted = size.value * fitOf(text, family, line, spec, size.value, scale)
            val lain = rememberCoverLine(state.clockHeld)
            val held = lain.letters(Color(line.clockIn(state.clockColor)), CoverInk.Size.SMALL)
            WithPausedMark(line, now, spec.scaled(fitted), place) {
                Text(text = text, color = held.color, fontSize = spec.scaled(fitted).sp,
                        fontFamily = family, maxLines = 1,
                        modifier = lain.modifier.shaded(held.shadow, spec.scaled(fitted).sp),
                        style = LocalTextStyle.current.held(held),
                        letterSpacing = if (spec.trackingEm == 0f) TextUnit.Unspecified else spec.trackingEm.em)
            }
        }
        SceneLine.Part.TIME -> {
            val text = line.text ?: faceTrackTime(state, TrackTimeFormat.Count.ELAPSED_WITH_LENGTH)
            val family = sceneFont(face, line.part, text, line.size, state)
            val fitted = size.value * fitOf(text, family, line, spec, size.value, scale)
            WithPausedMark(line, now, spec.scaled(fitted), place) {
                // Its own family is given here at its real weight, which the setting alone is not.
                TrackTimeText(
                        text = text, state = state.copy(trackTimeFontKey = null),
                        color = Color(line.color), fontSize = fitted.sp, textAlign = align,
                        fontFamily = family, fontFeatures = "tnum")
            }
        }
    }
}

/** What is left of the [size] of a clock or a time to stay in the room of its [line]. */
@Composable
private fun fitOf(
        text: String, family: FontFamily, line: SceneLine, spec: WatchTypography.TextSpec, size: Float, scale: Float
): Float {
    // All the figures of a time are as wide as the widest, which in some families is a lot more.
    val letters = rememberLetters(family, spec, if (line.part == SceneLine.Part.TIME) "tnum" else null)
    return line.fit(letters.measureText(text) * spec.scaled(size) / letters.textSize, scale)
}

/**
 * The family of a line at its real weight. Special Elite for the songs that ask for it, and Google
 * Sans Flex with its own axes, come from where every other layout takes them.
 */
@Composable
private fun sceneFont(
        face: SceneFace, part: SceneLine.Part, text: String, size: Float, state: NowPlayingFaceState
): FontFamily {
    val context = LocalContext.current
    val key = when (part) {
        SceneLine.Part.TITLE -> WatchTypography.titleFontKey(state.titleFontKey, state.fontKey)
        SceneLine.Part.ARTIST -> WatchTypography.artistFontKey(state.artistFontKey, state.fontKey)
        SceneLine.Part.CLOCK -> WatchTypography.clockFontKey(state.clockFontKey, state.fontKey)
        SceneLine.Part.TIME -> timeFamily(state)
    } ?: AppSceneFonts.GOOGLE_SANS
    val ofSong = part == SceneLine.Part.TITLE || part == SceneLine.Part.ARTIST
    if (WatchTypography.isFlexFont(key) ||
            ofSong && SpecialEliteKeywordPolicy.matches(state.title, state.artist)) {
        return when (part) {
            SceneLine.Part.TITLE -> state.titleFont
            SceneLine.Part.ARTIST -> state.artistFont
            SceneLine.Part.CLOCK -> state.clockFont
            SceneLine.Part.TIME -> flexTimeFont(state)
        }
    }
    val spec = when (part) {
        SceneLine.Part.TITLE -> state.titleTypography
        SceneLine.Part.ARTIST -> state.artistTypography
        SceneLine.Part.CLOCK -> state.clockTypography
        SceneLine.Part.TIME -> state.trackTimeTypography
    }
    return FontFamily(watchSceneFonts(context)
            .typefaceFor(face.fontOf(part, key, spec.weight, spec.italic, size), text))
}

/** These layouts were drawn with the time in the theme's font, so that is what it follows. */
private fun timeFamily(state: NowPlayingFaceState): String? =
        WatchTypography.trackTimeFontKey(state.trackTimeFontKey) ?: state.fontKey

/** The time in the Flex of the theme takes the theme's axes and its own weight, never the title's. */
internal fun flexTimeFont(state: NowPlayingFaceState): FontFamily =
        state.trackTimeFont ?: flexFontFamily(state.trackTimeTypography, state.flexAxes)

/** [content], with a small triangle before it while the song is paused. */
@Composable
private fun WithPausedMark(
        line: SceneLine, now: SceneMoment, size: Float, modifier: Modifier, content: @Composable () -> Unit
) {
    if (!line.marksPause || now.playing || now.isMessage) {
        Box(modifier) { content() }
        return
    }
    val context = LocalContext.current
    val pen = remember { ScenePen(watchSceneFonts(context)) }
    val letters = with(LocalDensity.current) { size.dp.toPx() }
    val lain = rememberCoverLine()
    val ink = lain.ink(Color.White, CoverInk.Size.SMALL).toArgb()
    // The triangle is a row with the text, which centres them together as the drawings do.
    Row(modifier) {
        Canvas(Modifier
                .alignBy { (it.measuredHeight / 2f + SceneLine.MARK_ABOVE * letters).roundToInt() }
                .then(lain.modifier)
                .size((size * SceneLine.MARK * 1.36f).dp, (size * SceneLine.MARK * 1.64f).dp)) {
            val middle = Offset(this.size.width * (.5f / 1.36f), this.size.height / 2f)
            drawIntoCanvas {
                pen.on(it.nativeCanvas, SceneMath.SIZE) {
                    pen.playMark(middle.x, middle.y, letters * SceneLine.MARK, playing = false, color = ink)
                }
            }
        }
        Spacer(Modifier.width((size * SceneLine.MARK * .79f).dp))
        Box(Modifier.alignBy(LastBaseline)) { content() }
    }
}

/** Puts a text where the scene has its line: by the baseline, and no wider than its room. */
private fun Modifier.onBaseline(line: SceneLine, scale: Float): Modifier = layout { text, constraints ->
    fun px(dp: Float) = (dp * scale).dp.toPx()
    val room = px(line.width).roundToInt()
    val written = text.measure(Constraints(maxWidth = room))
    layout(constraints.maxWidth, constraints.maxHeight) {
        val x = px(line.x)
        val left = when (line.side) {
            SceneLine.Side.START -> x
            SceneLine.Side.CENTER -> x - written.width / 2f
            SceneLine.Side.END -> x - written.width
        }
        written.place(left.roundToInt(), px(line.y).roundToInt() - written[LastBaseline])
    }
}

/**
 * The pictures of the layout on screen. They outlive the screen by as long as the covers of the
 * connection do, so opening the player again shows them at once.
 */
internal object SceneStudio {
    var shown: SceneStage.Shown? by mutableStateOf(null)
        private set

    /** A card and the pictures it has now, so that a change of either is seen. */
    data class Laid(val card: SceneDeal.Card, val shown: SceneStage.Shown)

    /** The songs of a layout that deals them, and its cards from the lowest to the highest. */
    val deal = SceneDeal()
    var cards: List<Laid> by mutableStateOf(emptyList())
        private set

    /** Whether the next song is dealt, or only takes the place of the one before it. */
    var deals = false

    fun advance(nowMs: Long, animated: Boolean, hasNext: Boolean) {
        if (deal.advance(nowMs, animated, hasNext)) lay()
    }

    private fun lay() {
        cards = deal.cards.map { Laid(it, it.shown) }
    }

    private fun show(made: SceneStage.Shown?) {
        shown = made
        deal.show(made?.takeIf { it.scene.deals }, deals)
        lay()
    }

    private var stage: SceneStage? = null

    fun show(context: Context, face: SceneFace, song: SceneSong) =
            (stage ?: open(context)).show(face.scene, song)

    private fun open(context: Context): SceneStage {
        val made = SceneStage(watchSceneFonts(context)) { show(stage?.shown) }
        stage = made
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            FrontActivity.anyVisible.collectLatest { visible ->
                if (visible) return@collectLatest
                delay(PhoneConnection.CONNECTION_CLOSE_DELAY_MS)
                made.clear()
                show(null)
            }
        }
        return made
    }
}

/** The mode that writes a text on as many lines as it has, without fitting it any further. */
private const val WRITTEN_LINES = "wrap5"

private const val SETTLE_MS = 120L

/** How long the card on top may keep the names of a song that is over. */
private const val LATEST_CARD_MS = 1_500L
private const val SHORTEST_PAUSE_MS = 33L
private const val LONGEST_PAUSE_MS = 1000L

/** What a frame of a 60 Hz screen takes, less a little, or every wait would end just after one. */
private const val FRAME_MS = 14L
