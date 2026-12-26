package com.svartifoss.snfell.watch.view.face

import android.content.Context
import android.os.SystemClock
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.layout.LastBaseline
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AlbumArtMotion
import com.svartifoss.snfell.common.CoverMotion
import com.svartifoss.snfell.common.SpecialEliteKeywordPolicy
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.scene.AppSceneFonts
import com.svartifoss.snfell.common.scene.SceneClock
import com.svartifoss.snfell.common.scene.SceneColors
import com.svartifoss.snfell.common.scene.SceneCover
import com.svartifoss.snfell.common.scene.SceneFace
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.common.scene.SceneFont
import com.svartifoss.snfell.common.scene.SceneLine
import com.svartifoss.snfell.common.scene.SceneMath
import com.svartifoss.snfell.common.scene.SceneMoment
import com.svartifoss.snfell.common.scene.ScenePen
import com.svartifoss.snfell.common.scene.SceneSong
import com.svartifoss.snfell.common.scene.SceneStage
import com.svartifoss.snfell.watch.communication.PhoneConnection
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
    BoxWithConstraints(Modifier.fillMaxSize().describing(state, listener), contentAlignment = Alignment.Center) {
        val screen = minOf(maxWidth, maxHeight)
        PlayerBackgroundTreatment(state)
        Box(Modifier.size(screen)) {
            ScenePictures(face, state, screen)
            SceneText(face, state, screen)
            CenterGestureRegion(listener, touchScale = state.centerTouchScale, size = screen * .5f)
        }
    }
}

/** Letters on a canvas say nothing to a screen reader, so all of it is described as one control. */
@Composable
private fun Modifier.describing(state: NowPlayingFaceState, listener: NowPlayingFaceListener): Modifier {
    val said = listOfNotNull(
            state.song?.title ?: state.title.ifBlank { state.idleMessage },
            state.song?.artist,
            stringResource(R.string.playback_stopped).takeIf { state.song != null && !state.playing })
            .filter { it.isNotBlank() }.joinToString()
    val action = stringResource(if (state.playing) R.string.action_name_pause else R.string.action_name_play)
    return clearAndSetSemantics {
        contentDescription = said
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
    this.colors = colors
}

@Composable
private fun rememberSceneColors(state: NowPlayingFaceState): SceneColors =
        remember(state.accentColor, state.secondaryAccentColor, state.tertiaryAccentColor) {
            SceneColors(state.accentColor, state.secondaryAccentColor, state.tertiaryAccentColor)
        }

/**
 * The drawing. Its pictures are made once for a song, and the next song's fade in over them. Until
 * those are ready the old ones stay as the last song left them.
 */
@Composable
private fun ScenePictures(face: SceneFace, state: NowPlayingFaceState, screen: Dp) {
    val context = LocalContext.current
    val fonts = remember { watchSceneFonts(context) }
    val pen = remember { ScenePen(fonts) }
    val colors = rememberSceneColors(state)
    val scale = with(LocalDensity.current) { screen.toPx() } / SceneMath.SIZE
    val cover = state.albumArt.takeIf { state.song != null }
    val title = state.song?.title.orEmpty()
    val artist = state.song?.artist.orEmpty()
    val song = remember(title, artist, cover, colors, scale) {
        SceneSong(title, artist, cover?.asAndroidBitmap()?.let(::SceneCover), colors, scale)
    }
    val shown = SceneStudio.shown
    LaunchedEffect(face, song, shown == null) {
        // A new song brings its name, its cover and its colours one after the other.
        if (shown != null) delay(SETTLE_MS)
        SceneStudio.show(context, face, song)
    }

    val clock = remember { SceneClock() }
    val frame = remember { mutableIntStateOf(0) }
    SceneFrames(face, state, colors, clock, scale) { frame.intValue = it }

    // Where the song is between two samples, by this watch's own clock.
    val sampledAt = remember(state.positionMs, state.playing) { SystemClock.elapsedRealtime() }
    val moves = state.playing && !WatchMotion.batterySaver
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
            // Read here, so that a frame is drawn again without composing anything.
            frame.intValue
            if (current) {
                now.take(face, state, colors)
                if (moves) now.move(SystemClock.elapsedRealtime() - sampledAt, state.playbackSpeed)
            }
            now.flow = clock.flow
            now.seconds = clock.seconds
            draw(pen) { made.pictures.draw(pen, now) }
        }
    }
}

private fun SceneMoment.move(passedMs: Long, speed: Float) {
    if (durationMs <= 0L) {
        positionMs += (passedMs * speed).toLong()
        return
    }
    positionMs = (positionMs + (passedMs * speed).toLong()).coerceIn(0L, durationMs)
    if (progress != null) progress = positionMs.toFloat() / durationMs
}

private inline fun DrawScope.draw(pen: ScenePen, crossinline drawing: () -> Unit) =
        drawIntoCanvas { pen.on(it.nativeCanvas, size.minDimension) { drawing() } }

/**
 * Asks for a frame whenever the drawing has moved by one pixel, and for none while it stands still.
 */
@Composable
private fun SceneFrames(
        face: SceneFace, state: NowPlayingFaceState, colors: SceneColors, clock: SceneClock,
        scale: Float, onFrame: (Int) -> Unit
) {
    val decorated = WatchMotion.decoration
    val now = remember { SceneMoment() }
    now.take(face, state, colors)
    now.decorated = decorated
    // Battery saver keeps the host's own samples, two a second, and draws nothing in between.
    val speed = if (WatchMotion.batterySaver) 0f else face.scene.speed(now) * scale
    val pause = if (speed <= 0f) LONGEST_PAUSE_MS
            else (1000f / speed).toLong().coerceIn(SHORTEST_PAUSE_MS, LONGEST_PAUSE_MS)
    val view = LocalView.current
    val still by rememberUpdatedState(speed <= 0f)
    LaunchedEffect(state.playing, decorated, pause) {
        var count = 0
        while (true) {
            withFrameNanos { clock.advance(it / 1_000_000L, state.playing, decorated) }
            onFrame(count++)
            val easing = clock.isEasing(state.playing)
            if (still && !easing) return@LaunchedEffect
            // The wait for the frame itself is part of the time between two of them. An overlay
            // hides the face, and nobody sees it move until that closes.
            delay(if (view.isShown) (if (easing) SHORTEST_PAUSE_MS else pause) - FRAME_MS else LONGEST_PAUSE_MS)
        }
    }
}

/** The always-on version, which draws its own text and moves with the minute. */
@Composable
private fun SceneAmbient(face: SceneFace, state: NowPlayingFaceState) {
    val context = LocalContext.current
    val pen = remember { ScenePen(watchSceneFonts(context)) }
    val now = remember { SceneMoment() }
    val colors = rememberSceneColors(state)
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            now.take(face, state, colors)
            now.flow = 1f
            now.seconds = 0f
            now.decorated = false
            now.clock = state.clockText.takeIf { state.ambientShowClock && it.isNotBlank() }
            now.showTitle = now.showTitle && state.ambientShowTrackInfo
            now.showArtist = now.showArtist && state.ambientShowTrackInfo
            now.showProgress = state.ambientShowProgress
            now.ink = state.ambientTint
            now.brightness = state.ambientIntensity.coerceIn(.2f, 1f)
            now.titleFamily = WatchTypography.titleFontKey(state.titleFontKey, state.fontKey)
                    ?: AppSceneFonts.GOOGLE_SANS
            now.clockFamily = WatchTypography.clockFontKey(state.clockFontKey, state.fontKey)
                    ?: AppSceneFonts.GOOGLE_SANS
            draw(pen) { face.scene.drawAlwaysOn(pen, now) }
        }
    }
}

/** The ordinary lines, where the scene wants them and with every setting the text has. */
@Composable
private fun BoxScope.SceneText(face: SceneFace, state: NowPlayingFaceState, screen: Dp) {
    val now = remember { SceneMoment() }
    now.take(face, state, rememberSceneColors(state))
    now.clock = if (state.showClock) rememberWallClockTime() else null
    face.scene.lines(now).forEach { line -> key(line.part) { SceneText(line, state, now, screen) } }
}

@Composable
private fun SceneText(line: SceneLine, state: NowPlayingFaceState, now: SceneMoment, screen: Dp) {
    val scale = screen.value / SceneMath.SIZE
    val spec = when (line.part) {
        SceneLine.Part.TITLE -> state.titleTypography.takeIf { now.showTitle }
        SceneLine.Part.ARTIST -> state.artistTypography.takeIf { now.showArtist }
        SceneLine.Part.CLOCK -> state.clockTypography.takeIf { now.clock != null }
        SceneLine.Part.TIME -> state.trackTimeTypography.takeIf { now.showTime }
    } ?: return
    val size = line.sizeAt(scale, spec.scale).sp
    val align = when (line.side) {
        SceneLine.Side.START -> TextAlign.Start
        SceneLine.Side.CENTER -> TextAlign.Center
        SceneLine.Side.END -> TextAlign.End
    }
    val place = Modifier.onBaseline(line, scale)
    when (line.part) {
        SceneLine.Part.TITLE -> {
            val text = line.text ?: now.title
            if (text.isBlank()) return
            AdaptiveTitleText(
                    text = text, mode = state.titleTextMode, state = state, fontSize = size,
                    color = titleTextColor(state, Color(line.color)), modifier = place,
                    fontStyle = state.titleFontStyle,
                    fontFamily = sceneFont(line.part, text, state), textAlign = align,
                    typography = state.titleTypography, maxLines = line.lines)
        }
        SceneLine.Part.ARTIST -> {
            val text = line.text ?: now.artist
            if (text.isBlank()) return
            ArtistLineText(
                    text = text, state = state, fontSize = size, modifier = place,
                    color = state.song?.artistColor?.takeIf { state.artistColorChosen }?.let(::Color)
                            ?: Color(line.color),
                    textAlign = align, fontFamily = sceneFont(line.part, text, state))
        }
        SceneLine.Part.CLOCK -> {
            val text = now.clock.orEmpty()
            WithPausedMark(line, now, spec.scaled(size.value), place) {
                Text(text = text, color = Color(state.clockColor), fontSize = spec.scaled(size.value).sp,
                        fontFamily = sceneFont(line.part, text, state), maxLines = 1,
                        letterSpacing = if (spec.trackingEm == 0f) TextUnit.Unspecified else spec.trackingEm.em)
            }
        }
        SceneLine.Part.TIME -> {
            val text = line.text ?: stringResource(R.string.playback_time_format,
                    formatFaceClockTime(state.positionMs), formatFaceClockTime(state.durationMs))
            WithPausedMark(line, now, spec.scaled(size.value), place) {
                // Its own family is given here at its real weight, which the setting alone is not.
                TrackTimeText(
                        text = text, state = state.copy(trackTimeFontKey = null),
                        color = Color(line.color), fontSize = size, textAlign = align,
                        fontFamily = sceneFont(line.part, text, state), fontFeatures = "tnum")
            }
        }
    }
}

/**
 * The family of a line at its real weight. Special Elite for the songs that ask for it, and Google
 * Sans Flex with its own axes, come from where every other layout takes them.
 */
@Composable
private fun sceneFont(part: SceneLine.Part, text: String, state: NowPlayingFaceState): FontFamily {
    val context = LocalContext.current
    val key = when (part) {
        SceneLine.Part.TITLE -> WatchTypography.titleFontKey(state.titleFontKey, state.fontKey)
        SceneLine.Part.ARTIST -> WatchTypography.artistFontKey(state.artistFontKey, state.fontKey)
        SceneLine.Part.CLOCK -> WatchTypography.clockFontKey(state.clockFontKey, state.fontKey)
        SceneLine.Part.TIME -> WatchTypography.trackTimeFontKey(state.trackTimeFontKey) ?: state.fontKey
    } ?: AppSceneFonts.GOOGLE_SANS
    val ofSong = part == SceneLine.Part.TITLE || part == SceneLine.Part.ARTIST
    if (WatchTypography.isFlexFont(key) ||
            ofSong && SpecialEliteKeywordPolicy.matches(state.title, state.artist)) {
        return when (part) {
            SceneLine.Part.TITLE -> state.titleFont
            SceneLine.Part.ARTIST -> state.artistFont
            SceneLine.Part.CLOCK -> state.clockFont
            SceneLine.Part.TIME -> state.trackTimeFont ?: state.titleFont
        }
    }
    val spec = when (part) {
        SceneLine.Part.TITLE -> state.titleTypography
        SceneLine.Part.ARTIST -> state.artistTypography
        SceneLine.Part.CLOCK -> state.clockTypography
        SceneLine.Part.TIME -> state.trackTimeTypography
    }
    val font = SceneFont(key, spec.weight, italic = spec.italic)
    return FontFamily(watchSceneFonts(context).typefaceFor(font, text))
}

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
    // The triangle is a row with the text, which centres them together as the drawings do.
    Row(modifier) {
        Canvas(Modifier
                .alignBy { (it.measuredHeight / 2f + SceneLine.MARK_ABOVE * letters).roundToInt() }
                .size((size * SceneLine.MARK * 1.36f).dp, (size * SceneLine.MARK * 1.64f).dp)) {
            val middle = Offset(this.size.width * (.5f / 1.36f), this.size.height / 2f)
            drawIntoCanvas {
                pen.on(it.nativeCanvas, SceneMath.SIZE) {
                    pen.playMark(middle.x, middle.y, letters * SceneLine.MARK, playing = false,
                            color = ScenePen.WHITE)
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

    private var stage: SceneStage? = null

    fun show(context: Context, face: SceneFace, song: SceneSong) =
            (stage ?: open(context)).show(face.scene, song)

    private fun open(context: Context): SceneStage {
        val made = SceneStage(watchSceneFonts(context)) { shown = stage?.shown }
        stage = made
        CoroutineScope(SupervisorJob() + Dispatchers.Main).launch {
            FrontActivity.anyVisible.collectLatest { visible ->
                if (visible) return@collectLatest
                delay(PhoneConnection.CONNECTION_CLOSE_DELAY_MS)
                made.clear()
                shown = null
            }
        }
        return made
    }
}

private const val SETTLE_MS = 120L
private const val SHORTEST_PAUSE_MS = 33L
private const val LONGEST_PAUSE_MS = 1000L

/** What a frame of a 60 Hz screen takes, less a little, or every wait would end just after one. */
private const val FRAME_MS = 14L
