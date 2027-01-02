package com.svartifoss.snfell.watch.view.face

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Text
import androidx.annotation.DrawableRes
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.graphics.toArgb
import androidx.wear.compose.material3.Icon
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.common.AodMiniButtons
import com.svartifoss.snfell.common.ChatThread
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.MiniButtonSurfaces
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.watch.view.compose.moonShadow
import com.svartifoss.snfell.watch.view.glass.glass
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.R
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.compose.FaceClock

/**
 * Chat: the listening session rendered as a message thread.
 *
 * The track playing right now is a message and its voice note: one bubble carrying the title and
 * artist, and under it the wide voice-message bubble - the cover as the sender's avatar, a waveform
 * that fills as the track advances, the elapsed time and the delivered ticks.
 *
 * The palette is the album's: the outgoing (current-track) bubble takes the album accent, the
 * received bubbles a dark tonal derivative of it, so the whole conversation re-skins per track
 * without any per-face colour preference of its own.
 *
 * It deliberately shows **only the current track**. An earlier version kept a session thread of
 * previously played tracks above these, which is the more literal reading of "a chat", but on a
 * 192dp screen every past bubble came directly out of the two elements that carry the information,
 * and neither could then be the size the composition wants. The queue button below is the way back
 * through what has played.
 *
 * Interaction keeps the shared contract, but the target is the **centre of the screen** rather than
 * a control inside the layout: tap toggles playback, double tap opens quick actions, long press
 * opens the face picker. The voice bubble deliberately is not clickable - it sits over that centre,
 * and making it a tap target is what swallowed the play/pause taps in the first version.
 *
 * It does carry a row of round actions, which the rest of the curated collection deliberately does
 * not, and that row is where this face *hosts* the configured mini buttons rather than letting the
 * shared row float over the thread - one circle per configured slot. With none configured it keeps
 * the queue and skip-next pair it has always had, since the thread occupies the band any other
 * shortcut would live in. Play/pause is not among them either way - it stays on the centre tap, as
 * everywhere else. See [ChatActionRow].
 */
@Composable
fun ChatFace(
        state: NowPlayingFaceState,
        listener: NowPlayingFaceListener,
        coverShape: CoverShape = CoverShape.CIRCLE,
        showCover: Boolean = true
) {
    if (state.ambient) {
        ChatAmbient(state)
        return
    }

    val accent = Color(state.accentColor)
    val incoming = Color(faceTonal(state.accentColor, INCOMING_LIGHTNESS))
    val outgoing = Color(faceTonal(state.accentColor, OUTGOING_LIGHTNESS, minSat = .35f))

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = maxWidth
        // Shared pipeline, same as every Compose face: the host's artwork View sits under this
        // ComposeView and the background style composes on top of it.
        PlayerBackgroundTreatment(state)

        // The centre of the screen carries the standard contract - tap play/pause, double tap quick
        // actions, long press the face picker.
        // Placed under the content: the bubbles are not interactive, so taps land here, while the
        // two round actions below sit on top and take their own.
        CenterGestureRegion(listener, touchScale = state.centerTouchScale, size = screen * FaceGeometry.Chat.CENTER_REGION_FRACTION)

        // Wide side padding: bubbles are rectangles on a round screen, so their corners are the
        // first thing the bezel eats. Chat offers the vertical control only: a bubble's side is who
        // is speaking, not a preference, so the band never moves horizontally. It keeps its width
        // there too. The thread has next to no room to move in, and the width that is safe at the
        // very top of the glass left three letters of the title.
        val side = screen * SIDE_PADDING_FRACTION
        // One circle per configured mini button; the face's own pair only when there are none.
        val circles = chatCircles(screen, if (state.miniButtons.isEmpty()) 2 else state.miniButtons.size)
        // Just the day chip, the current track and its voice note. The thread used to draw past
        // tracks above these, but on a 192dp screen every past bubble came straight out of the two
        // elements that matter, and neither could then be the size the design wants. Looking
        // further back is what the queue button below is for. Where each of them goes is worked out
        // in ChatThread, for the miniature too.
        Layout(
                modifier = Modifier.fillMaxSize().padding(horizontal = side),
                content = {
                    Box(Modifier.layoutId(ThreadPart.DAY)) { DayChip(incoming) }
                    // The current track's own text. It has to be here: the voice bubble below shows
                    // a cover and a waveform but names nothing. Sent as an outgoing bubble like the
                    // voice note under it - same sender, two messages.
                    Box(Modifier.layoutId(ThreadPart.MESSAGE)) {
                        CurrentMessageBubble(state = state, color = outgoing)
                    }
                    Box(Modifier.layoutId(ThreadPart.VOICE)) {
                        VoiceBubble(
                                state = state,
                                bubbleColor = outgoing,
                                accent = accent,
                                coverShape = coverShape,
                                showCover = showCover)
                    }
                    if (state.showTrackTime) {
                        Box(Modifier.layoutId(ThreadPart.TIME)) { MessageTime(state, accent) }
                    }
                    Box(Modifier.layoutId(ThreadPart.ACTIONS)) {
                        ChatActionRow(state = state, listener = listener, accent = accent, circles = circles)
                    }
                }
        ) { parts, constraints ->
            val loose = constraints.copy(minWidth = 0, minHeight = 0)
            fun part(which: ThreadPart) = parts.firstOrNull { it.layoutId == which }
            val day = part(ThreadPart.DAY)!!.measure(loose)
            val message = part(ThreadPart.MESSAGE)!!.measure(loose)
            val time = part(ThreadPart.TIME)?.measure(loose)
            val actions = part(ThreadPart.ACTIONS)!!.measure(loose.copy(maxWidth = screen.roundToPx()))
            val thread = ChatThread.of(
                    screen = screen.value, circles = circles, day = day.height.toDp().value,
                    message = message.height.toDp().value, time = time?.height?.toDp()?.value ?: 0f,
                    clock = state.showClock, position = state.textBlockPosition)
            val voice = part(ThreadPart.VOICE)!!.measure(Constraints.fixed(
                    constraints.maxWidth, thread.voiceHeight.dp.roundToPx()))
            val width = constraints.maxWidth
            layout(width, constraints.maxHeight) {
                thread.day?.let { day.place((width - day.width) / 2, it.dp.roundToPx()) }
                message.place(0, thread.message.dp.roundToPx())
                voice.place(0, thread.voice.dp.roundToPx())
                time?.place(
                        if (thread.timeInRow) (width - time.width) / 2
                        else width - time.width - FaceGeometry.Chat.TIME_END_PADDING_DP.dp.roundToPx(),
                        thread.time.dp.roundToPx())
                actions.place((width - actions.width) / 2,
                        (circles.centre(0) - thread.lift).dp.roundToPx() - touchOf(circles).roundToPx() / 2)
            }
        }

        FaceClock(
                visible = state.showClock,
                color = Color(state.clockColor),
                fontFamily = state.clockFont,
                typography = state.clockTypography)
    }
}

/** What [ChatFace] lays out. */
private enum class ThreadPart { DAY, MESSAGE, VOICE, TIME, ACTIONS }

/** Bubble rounding. Softer than a card but well short of a stadium: at the full half-height the
 *  bubble stops reading as a bubble and starts reading as a pill. The tail corner - the one facing
 *  the sender - stays small, which is the single detail that makes the shape a speech bubble. */
private val BUBBLE_CORNER = FaceGeometry.Chat.BUBBLE_CORNER_DP.dp
private val BUBBLE_TAIL_CORNER = FaceGeometry.Chat.BUBBLE_TAIL_CORNER_DP.dp
private const val ACTION_DIAMETER_FRACTION = FaceGeometry.Chat.ACTION_DIAMETER_FRACTION
private const val GLYPH_FRACTION = FaceGeometry.Chat.ACTION_GLYPH_FRACTION
private const val SIDE_PADDING_FRACTION = FaceGeometry.Chat.SIDE_PADDING_FRACTION

private const val ACTION_GAP_FRACTION = FaceGeometry.Chat.ACTION_GAP_FRACTION

/** Floor on a circle's diameter once three of them have to share the row. Below this the target
 *  stops being reliably hittable on a wrist, which is the point at which shrinking to fit stops
 *  being the right answer. */
private val MIN_ACTION_DIAMETER = FaceGeometry.Chat.ACTION_MIN_DIAMETER_DP.dp
/** The smallest touch area a control on this face answers to, whatever size it is drawn at. */
private val MIN_TOUCH_TARGET = 48.dp

private const val INCOMING_LIGHTNESS = FaceGeometry.Chat.INCOMING_LIGHTNESS
private const val OUTGOING_LIGHTNESS = FaceGeometry.Chat.OUTGOING_LIGHTNESS

/**
 * The "Today" divider a chat puts above the day's first message. Scene-setting: it is what makes
 * the screen read as a conversation at a glance rather than as two coloured pills.
 */
@Composable
private fun DayChip(color: Color) {
    Box(
            modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .background(color.copy(alpha = FaceGeometry.Chat.DAY_CHIP_ALPHA))
                    .padding(
                            horizontal = FaceGeometry.Chat.DAY_CHIP_HORIZONTAL_PADDING_DP.dp,
                            vertical = FaceGeometry.Chat.DAY_CHIP_VERTICAL_PADDING_DP.dp)
    ) {
        Text(
                text = stringResource(R.string.chat_face_today),
                color = Color.White.copy(alpha = FaceGeometry.Chat.DAY_CHIP_TEXT_ALPHA),
                fontSize = FaceGeometry.Chat.DAY_CHIP_TEXT_SP.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1
        )
    }
}

/**
 * Title over artist for the track playing now, as one outgoing bubble.
 *
 * One bubble with two lines rather than the two separate bubbles this face started with: on a
 * 192dp screen the pair cost about twenty vertical dp in padding and gap alone, and that is the
 * difference between the thread fitting and the oldest message being clipped off the top.
 */
@Composable
private fun CurrentMessageBubble(state: NowPlayingFaceState, color: Color) {
    val showTitle = state.showTitle && state.title.isNotEmpty()
    val showArtist = state.showArtist && state.artist.isNotEmpty()
    if (!showTitle && !showArtist) return
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
        ChatBubble(color = color, incoming = false) {
            Column {
                if (showTitle) {
                    // TitleLineText, not a bare Text: this bubble is start-aligned inside a width
                    // it does not own, so AdaptiveTitleText's overflow cascade cannot serve it -
                    // but the merge is the same one. Bold is passed as the *designed* weight, so
                    // the Text tab's weight control now moves it (it was hardcoded here, which is
                    // why that one control did nothing on Chat), and the shadow, outline and
                    // backdrop the host resolves arrive with it.
                    TitleLineText(
                            text = state.title,
                            state = state,
                            // Was a hardcoded white, which made the title colour treatment, the
                            // custom colour and the adaptive-contrast option all inert on this
                            // face. titleTextColor keeps the face's designed colour when the user
                            // has not chosen one.
                            color = titleTextColor(state, Color.White).let {
                                if (state.titleHeld) Color(CoverInk.onPanel(it.toArgb(), color.toArgb())) else it
                            },
                            fontSize = FaceGeometry.Chat.CURRENT_BUBBLE_TITLE_SP.sp,
                            fontWeight = FontWeight.Bold
                    )
                }
                if (showArtist) {
                    // Not ArtistLineText: that helper centres and this bubble's text is
                    // start-aligned inside a Column it does not own. The spec is therefore applied
                    // here, and all of it - family, slant, size and case were already read while
                    // weight, tracking and opacity were not, so three of the six controls moved
                    // this line and three silently did nothing.
                    val artistSpec = state.artistTypography
                    // The track-change slide the helpers carry for every other face's artist
                    // line, asked for directly: this one cannot go through ArtistLineText (see
                    // above), and a bubble whose title slid while the name under it swapped
                    // would read as the animation being broken here.
                    TrackTextSlide(state.artist, state) { artist, slide ->
                        Text(
                                text = artistSpec.case.apply(artist),
                                // Same: the artist colour mode reaches every other face and was
                                // dropped here. The face's own .70f alpha is preserved.
                                color = Color(state.artistColor).copy(alpha = .70f).let {
                                    if (!state.artistHeld) it
                                    else Color(CoverInk.onPanel(it.toArgb(), color.toArgb(), CoverInk.Size.SMALL))
                                }.let { it.copy(alpha = it.alpha * artistSpec.alpha) },
                                fontFamily = state.artistFont,
                                fontStyle = state.artistFontStyle,
                                fontWeight = state.artistFontWeight,
                                letterSpacing = state.artistLetterSpacing,
                                fontSize = artistSpec.scaled(
                                        FaceGeometry.Chat.CURRENT_BUBBLE_ARTIST_SP).sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = slide
                        )
                    }
                }
            }
        }
    }
}

/**
 * A message bubble. The corner facing the sender is squared off, which is the one detail that makes
 * a rounded rectangle read as a speech bubble rather than as a button.
 */
@Composable
private fun ChatBubble(
        color: Color,
        incoming: Boolean,
        content: @Composable () -> Unit
) {
    val shape = if (incoming) {
        RoundedCornerShape(
                topStart = BUBBLE_TAIL_CORNER,
                topEnd = BUBBLE_CORNER,
                bottomEnd = BUBBLE_CORNER,
                bottomStart = BUBBLE_CORNER)
    } else {
        RoundedCornerShape(
                topStart = BUBBLE_CORNER,
                topEnd = BUBBLE_TAIL_CORNER,
                bottomEnd = BUBBLE_CORNER,
                bottomStart = BUBBLE_CORNER)
    }
    Box(
            modifier = Modifier
                    .widthIn(max = FaceGeometry.Chat.CURRENT_BUBBLE_MAX_WIDTH_DP.dp)
                    .clip(shape)
                    .background(color)
                    .padding(
                            horizontal = FaceGeometry.Chat.CURRENT_BUBBLE_HORIZONTAL_PADDING_DP.dp,
                            vertical = FaceGeometry.Chat.CURRENT_BUBBLE_VERTICAL_PADDING_DP.dp),
            contentAlignment = Alignment.CenterStart
    ) {
        content()
    }
}

/**
 * The current track as a voice message: avatar, waveform, play glyph. It is as tall as [ChatThread]
 * has room for.
 *
 * The bubble is deliberately NOT a tap target. The gesture already belongs to the centre of the
 * screen, and making it clickable would swallow the taps meant for [CenterGestureRegion]
 * underneath - exactly why centre play/pause did nothing on the first version of this face.
 */
@Composable
private fun VoiceBubble(
        state: NowPlayingFaceState,
        bubbleColor: Color,
        accent: Color,
        coverShape: CoverShape,
        showCover: Boolean
) {
    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(
                            topStart = BUBBLE_CORNER,
                            topEnd = BUBBLE_TAIL_CORNER,
                            bottomEnd = BUBBLE_CORNER,
                            bottomStart = BUBBLE_CORNER))
                    .background(bubbleColor)
                    .padding(horizontal = FaceGeometry.Chat.VOICE_BUBBLE_HORIZONTAL_PADDING_DP.dp)
    ) {
        Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically
        ) {
            // Hiding the avatar is a layout choice, not a shape: the waveform's own weight(1f)
            // already claims whatever width a hidden avatar and its gap would have taken, so
            // nothing else here has to change to make room for it.
            if (showCover) {
                Avatar(
                        state = state,
                        art = state.albumArt,
                        accent = accent,
                        shape = coverShape,
                        size = FaceGeometry.Chat.AVATAR_SIZE_DP.dp)
                Spacer(Modifier.width(FaceGeometry.Chat.AVATAR_TO_WAVE_GAP_DP.dp))
            }
            // Centred in what is left, with nothing stacked under it - that stacking is what
            // used to push the waveform above the bubble's midline by half a line of text.
            Box(
                    modifier = Modifier.weight(1f).fillMaxHeight(),
                    contentAlignment = Alignment.Center
            ) {
                // The waveform *is* this face's progress indicator, so it takes the resolved
                // progress colour rather than the raw accent - the progress colour treatment
                // reached every other face and was dropped here. It stays drawn regardless of
                // showInternalProgress for the reason Expressive's cookie ring does: it is
                // structural, not an optional overlay. Without it the voice bubble is a blank
                // capsule and the composition stops reading as a message at all.
                Waveform(
                        progress = state.progress,
                        playing = state.playing,
                        played = Color(state.progressColor),
                        remaining = Color.White.copy(alpha = .35f))
            }
            Spacer(Modifier.width(FaceGeometry.Chat.WAVE_TO_GLYPH_GAP_DP.dp))
            // Display-only: it mirrors playback state so the bubble reads as a voice note, but
            // the gesture that changes it is the centre tap.
            PlayGlyph(state)
        }
    }
}

/**
 * The elapsed time and the delivered ticks, below the voice bubble.
 *
 * They sit outside it because that is where a chat puts them: the timestamp and the read receipt
 * belong to the message, not to its contents, and inside they were competing with the waveform for
 * the same band. Outside they also stop constraining the bubble's height.
 */
@Composable
private fun MessageTime(state: NowPlayingFaceState, accent: Color) {
    // The one line of the thread that stands on the cover, and not in a bubble.
    CompositionLocalProvider(LocalCoverGround provides state.coverGround) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            TrackTimeText(
                    text = faceTrackTime(state, TrackTimeFormat.Count.ELAPSED),
                    state = state,
                    color = Color.White.copy(alpha = .60f),
                    fontFamily = state.artistFont,
                    fontSize = FaceGeometry.Chat.TIME_TEXT_SP.sp,
                    maxLines = 1
            )
            Spacer(Modifier.width(FaceGeometry.Chat.TIME_TO_TICKS_GAP_DP.dp))
            DoubleTick(if (state.playing) accent else Color.White.copy(alpha = .35f))
        }
    }
}

/** The album cover as the sender's profile picture; a flat accent disc before any art arrives.
 *  Cut to the user's chosen [shape] - the same [CoverShape] vocabulary Note's disc and Carousel's
 *  rail already offer, since a circle is only this face's default, not a rule. */
@Composable
private fun Avatar(
        state: NowPlayingFaceState,
        art: ImageBitmap?,
        accent: Color,
        shape: CoverShape,
        size: Dp
) {
    Box(
            modifier = Modifier
                    .size(size)
                    .clip(shape.toComposeShape(size))
                    .moonShadow(shape.isMoon, state.moonHeard)
                    .background(accent.copy(alpha = .55f)),
            contentAlignment = Alignment.Center
    ) {
        FaceCoverImage(state = state, art = art, modifier = Modifier.fillMaxSize())
    }
}

/**
 * Voice-note waveform doubling as the progress bar: bars left of [progress] are filled, the rest
 * are not, and the bar at the playhead breathes while playing.
 *
 * The bar heights are a fixed pattern rather than real audio, which the watch has no access to -
 * randomising them per frame would read as noise, and re-randomising per track would make the
 * waveform jump on every skip for no information gain.
 */
@Composable
private fun Waveform(
        progress: Float,
        playing: Boolean,
        played: Color,
        remaining: Color
) {
    // Null while nothing breathes. An infinite transition asks for every frame for as long as it is
    // composed, even one whose two ends are the same value - which is what a paused chat had.
    val pulse = if (playing && WatchMotion.faceDecoration) {
        rememberInfiniteTransition(label = "chatWave").animateFloat(
                initialValue = FaceGeometry.Chat.WAVE_PLAYHEAD_PULSE_MIN_SCALE,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                        tween(FaceGeometry.Chat.WAVE_PLAYHEAD_PULSE_HALF_CYCLE_MS),
                        RepeatMode.Reverse),
                label = "chatWavePulse")
    } else {
        null
    }
    Canvas(Modifier.fillMaxWidth().height(FaceGeometry.Chat.WAVE_HEIGHT_DP.dp)) {
        val count = WAVE_PATTERN.size
        val slot = size.width / count
        val barWidth = (slot * .45f).coerceAtLeast(1f)
        val playedBars = (progress.coerceIn(0f, 1f) * count).toInt()
        WAVE_PATTERN.forEachIndexed { index, fraction ->
            // Only the bar at the playhead breathes; animating all of them made the whole bubble
            // shimmer, which fights the text sitting right under it.
            val scale = if (index == playedBars) pulse?.value ?: 1f else 1f
            val barHeight = (size.height * fraction * scale).coerceAtLeast(2f)
            drawRoundRect(
                    color = if (index < playedBars) played else remaining,
                    topLeft = Offset(
                            index * slot + (slot - barWidth) / 2f,
                            (size.height - barHeight) / 2f),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(barWidth / 2f)
            )
        }
    }
}

/** Static, deliberately irregular bar heights - see [Waveform]. */
private val WAVE_PATTERN = FaceGeometry.Chat.WAVE_PATTERN

/** The play or pause mark in the dark circle the reference chat uses. A hidden mark leaves the
 *  circle, as in a message whose sound is still loading. */
@Composable
private fun PlayGlyph(state: NowPlayingFaceState) {
    Box(
            modifier = Modifier
                    .size(FaceGeometry.Chat.PLAY_GLYPH_SIZE_DP.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = .45f)),
            contentAlignment = Alignment.Center
    ) {
        PlayPauseGlyph(state, Color.White, FaceGeometry.Chat.PLAY_GLYPH_ICON_DP.dp)
    }
}

/** The two "delivered" ticks. */
@Composable
private fun DoubleTick(designed: Color) {
    val line = rememberCoverLine()
    val color = line.ink(designed, CoverInk.Size.LARGE)
    Canvas(
            Modifier.size(
                    width = FaceGeometry.Chat.TICK_WIDTH_DP.dp,
                    height = FaceGeometry.Chat.TICK_HEIGHT_DP.dp).then(line.modifier)) {
        val stroke = Stroke(width = size.height * .18f)
        fun tick(offsetX: Float) {
            drawPath(
                    Path().apply {
                        moveTo(offsetX, size.height * .55f)
                        lineTo(offsetX + size.width * .18f, size.height * .85f)
                        lineTo(offsetX + size.width * .52f, size.height * .18f)
                    },
                    color = color,
                    style = stroke
            )
        }
        tick(0f)
        tick(size.width * .33f)
    }
}

/**
 * The round actions under the thread, where the reference chat puts its microphone and keyboard.
 *
 * With mini buttons configured this row *is* the mini-button row: one circle per configured slot,
 * so the count follows the configuration rather than the face, and each circle runs that slot's own
 * tap and long-press actions. The shared View row that would otherwise float over the thread is
 * switched off for this face by the host - see
 * [MiniButtonPlacement.isHostedByFace][com.svartifoss.snfell.common.MiniButtonPlacement.Companion.isHostedByFace].
 * The two used to land in the same band and draw on top of one another, which is the whole reason
 * this face used to default the row off.
 *
 * Their position is fixed by this composition, so the curve/rail preference cannot reach them and
 * the phone hides that picker here rather than offering one that changes nothing. Their appearance
 * is still the user's: [NowPlayingFaceState.miniButtonSurface] is the same surface the View row
 * paints itself with, and its default - "Follow layout" - is what keeps this face's own accent
 * circle until a style is picked.
 *
 * With nothing configured it falls back to the pair this face has always carried: queue takes the
 * microphone's place and skip-next the keyboard's, because the conversation occupies the band any
 * other shortcut would live in and the face would otherwise ship with no way to reach anything.
 * Play/pause is deliberately not here either way - it stays on the centre tap, as on every face.
 */
@Composable
private fun ChatActionRow(
        state: NowPlayingFaceState,
        listener: NowPlayingFaceListener,
        accent: Color,
        circles: ChatThread.Circles
) {
    val buttons = state.miniButtons
    val gap = circles.gap.dp
    val diameter = circles.diameter.dp
    // The circle can shrink below a comfortable finger, but what it answers to cannot: the touch
    // area keeps 48 dp and takes the extra out of the gap, so the circles sit where they did.
    val touch = touchOf(circles)
    val inset = (touch - diameter) / 2f
    val touchGap = maxOf(0.dp, gap - (touch - diameter))
    // Worked out against the button's own fill rather than assumed dark. The buttons are painted in
    // the album accent, which arrives anywhere from near-black to near-white, so a fixed dark glyph
    // disappeared entirely on dark covers - which is exactly what happened.
    val onAccent = if (AdaptiveTextContrast.prefersDarkText(accent.toArgb())) {
        Color.Black.copy(alpha = .82f)
    } else {
        Color.White
    }
    // A circle in the middle of three hangs lower than the other two, which follow the glass.
    fun lowered(index: Int) = Modifier.padding(top = (circles.centre(index) - circles.centre(0)).dp)
    Row(
            // The group opacity preference belongs to the mini buttons, not to this face's own
            // controls.
            modifier = if (buttons.isEmpty()) Modifier
                    else Modifier.alpha(state.miniButtonsAlpha.coerceIn(0f, 1f)),
            verticalAlignment = Alignment.Top
    ) {
        if (buttons.isEmpty()) {
            FaceTapTarget(
                    width = touch,
                    height = touch,
                    shape = CircleShape,
                    background = accent,
                    label = stringResource(R.string.quick_action_up_next),
                    onClick = listener::onQueueTap,
                    visualInset = inset
            ) {
                ActionGlyph(commonR.drawable.ic_face_queue_music, onAccent, diameter * GLYPH_FRACTION)
            }
            Spacer(Modifier.width(touchGap))
            FaceTapTarget(
                    width = touch,
                    height = touch,
                    shape = CircleShape,
                    background = accent,
                    label = stringResource(R.string.action_name_skip_next),
                    onClick = listener::onSkipNextTap,
                    visualInset = inset
            ) {
                ActionGlyph(commonR.drawable.ic_face_skip_next, onAccent, diameter * GLYPH_FRACTION)
            }
        } else {
            buttons.forEachIndexed { index, button ->
                if (index > 0) Spacer(Modifier.width(touchGap))
                Box(lowered(index)) {
                    MiniButtonCircle(
                            button = button,
                            surface = state.miniButtonSurface,
                            faceAccent = accent,
                            onFaceAccent = onAccent,
                            diameter = diameter,
                            touch = touch,
                            behind = state.glassBehind,
                            listener = listener)
                }
            }
        }
    }
}

/**
 * The designed diameter is kept whenever the count leaves room for it and only shrinks when a third
 * circle needs the space, so adding a button re-fits the row instead of overflowing it into the
 * bezel.
 */
private fun actionDiameter(screen: Dp, count: Int): Dp = minOf(
        (screen * ACTION_DIAMETER_FRACTION).coerceIn(
                FaceGeometry.Chat.ACTION_MIN_DESIGNED_DIAMETER_DP.dp,
                FaceGeometry.Chat.ACTION_MAX_DESIGNED_DIAMETER_DP.dp),
        (screen * (1f - SIDE_PADDING_FRACTION * 2f) - screen * ACTION_GAP_FRACTION * (count - 1)) / count
).coerceAtLeast(MIN_ACTION_DIAMETER)

/** The circles where the glass has room for them, on the player and the always-on screen alike. */
@Composable
private fun chatCircles(screen: Dp, count: Int): ChatThread.Circles = ChatThread.circles(
        screen.value, count, actionDiameter(screen, count).value, (screen * ACTION_GAP_FRACTION).value,
        LocalConfiguration.current.isScreenRound)

/** What a circle answers to, which can be more than it is drawn at. */
private fun touchOf(circles: ChatThread.Circles): Dp = maxOf(circles.diameter.dp, MIN_TOUCH_TARGET)

/**
 * One configured mini button drawn as one of this face's circles.
 *
 * The surface comes from the host, already resolved from the user's own `screen_buttons_bg_style`
 * by [MiniButtonSurfaces] - the same object the shared View row paints itself with, so a button
 * hosted here and one in the row cannot end up looking like two different features. Its default,
 * "Follow layout", is what keeps this face's designed accent circle: that value has no colour of
 * its own precisely so the layout can supply one.
 *
 * The shape stays a circle whatever the mini-button shape preference says. It is not a control
 * borrowed into the composition, it is the composition's own control with the user's action in it,
 * and a square in this row would break the rhythm the bubbles above it set.
 */
@Composable
private fun MiniButtonCircle(
        button: FaceMiniButton,
        surface: MiniButtonSurfaces.Surface,
        faceAccent: Color,
        onFaceAccent: Color,
        diameter: Dp,
        touch: Dp,
        behind: GlassBehind?,
        listener: NowPlayingFaceListener
) {
    val followsFace = surface.followsFaceNeutral
    val styleTint = surface.iconTintArgb
    val glass = surface.glass
    val radius = diameter.value / 2f
    val tint = surface.iconColor(button.iconTintable, button.iconInk, onFaceAccent.toArgb(), faceAccent.toArgb())
    // The glass is drawn on the touch area, so its circle sits in that area's middle.
    val centre = touch.value / 2f
    FaceTapTarget(
            width = touch,
            height = touch,
            visualInset = (touch - diameter) / 2f,
            shape = CircleShape,
            background = when {
                followsFace -> faceAccent
                glass != null -> Color.Transparent
                else -> Color(surface.fillArgb)
            },
            skin = if (glass == null || styleTint == null) Modifier else Modifier.glass(behind, glass,
                    GlassShape.circle(centre, centre, radius), { GlassTint(surface.fillArgb, styleTint) }),
            borderColor = if (followsFace) Color.Transparent else Color(surface.strokeArgb),
            borderWidth = if (followsFace) 0.dp else surface.strokeWidthDp.dp,
            label = button.description.orEmpty(),
            onClick = { listener.onMiniButtonTap(button.slotCode) },
            onLongClick = { listener.onMiniButtonLongPress(button.slotCode) }
    ) {
        button.icon?.let { icon ->
            Image(
                    bitmap = icon,
                    contentDescription = null,
                    colorFilter = tint?.let { ColorFilter.tint(Color(it)) },
                    modifier = Modifier.size(diameter * GLYPH_FRACTION)
            )
        }
    }
}

/**
 * One action glyph, drawn from the Material Symbols vector rather than hand-plotted on a Canvas.
 *
 * The hand-drawn versions this replaced were the wrong shape and sat off-centre in their circles;
 * a real icon asset is centred by its own viewBox and is the same mark the rest of the app uses.
 */
@Composable
private fun ActionGlyph(@DrawableRes icon: Int, tint: Color, size: Dp) {
    Icon(
            painter = painterResource(icon),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(size)
    )
}

/** The mini buttons where the thread has them, as the always-on screen draws them on every layout:
 *  an outline on black and the icon in one colour. See [AodMiniButtons]. */
@Composable
private fun BoxScope.AmbientActionRow(state: NowPlayingFaceState, screen: Dp) {
    val buttons = state.miniButtons
    if (buttons.isEmpty()) return
    val intensity = state.ambientIntensity.coerceIn(.2f, 1f)
    val tint = Color(state.ambientTint)
    val circles = chatCircles(screen, buttons.size)
    val diameter = circles.diameter.dp
    val outlined = AodMiniButtons.hasOutline(state.miniButtonSurface)
    Row(
            modifier = Modifier.align(Alignment.TopCenter)
                    .offset(y = circles.centre(0).dp - diameter / 2f),
            horizontalArrangement = Arrangement.spacedBy(circles.gap.dp)
    ) {
        buttons.forEachIndexed { index, button ->
            Box(
                    modifier = Modifier
                            .padding(top = (circles.centre(index) - circles.centre(0)).dp)
                            .ambientControl(AmbientControl.Mini(button.slotCode))
                            .size(diameter)
                            .then(if (!outlined) Modifier else Modifier.border(
                                    AodMiniButtons.OUTLINE_DP.dp,
                                    tint.copy(alpha = AodMiniButtons.OUTLINE_ALPHA * intensity),
                                    CircleShape)),
                    contentAlignment = Alignment.Center
            ) {
                button.icon?.let { icon ->
                    Image(
                            bitmap = icon,
                            contentDescription = null,
                            alpha = AodMiniButtons.ICON_ALPHA * intensity,
                            colorFilter = if (button.iconTintable) ColorFilter.tint(tint)
                                    else ColorFilter.colorMatrix(ColorMatrix(
                                            AodMiniButtons.iconMatrix(state.ambientTint))),
                            modifier = Modifier.size(diameter * GLYPH_FRACTION)
                    )
                }
            }
        }
    }
}

/**
 * Ambient variant: the thread reduced to one outlined bubble.
 *
 * Outline-only and fill-free for burn-in, like every other ambient face here. The history bubbles
 * are dropped entirely rather than outlined too - on an always-on screen they are stale by
 * definition, and three stacked outlines is a lot of lit pixels for information nobody is reading.
 */
@Composable
private fun ChatAmbient(state: NowPlayingFaceState) {
    val geo = FaceGeometry.Chat.Ambient
    val tint = Color(state.ambientTint).copy(alpha = state.ambientIntensity.coerceIn(.2f, 1f))
    val showTitle = state.showTitle && state.title.isNotEmpty()
    val showArtist = state.showArtist && state.artist.isNotEmpty()
    BoxWithConstraints(Modifier.fillMaxSize().background(Color.Black)) {
        val screen = maxWidth
        Column(
                modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = screen * geo.SIDE_PADDING_FRACTION),
                horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.Center
        ) {
            if (state.ambientShowTrackInfo && (showTitle || showArtist)) {
                Box(
                        modifier = Modifier
                                .widthIn(max = geo.BUBBLE_MAX_WIDTH_DP.dp)
                                .border(
                                        width = geo.BUBBLE_BORDER_DP.dp,
                                        color = tint,
                                        shape = RoundedCornerShape(
                                                topStart = geo.BUBBLE_CORNER_DP.dp,
                                                topEnd = geo.BUBBLE_TAIL_CORNER_DP.dp,
                                                bottomEnd = geo.BUBBLE_CORNER_DP.dp,
                                                bottomStart = geo.BUBBLE_CORNER_DP.dp))
                                .padding(
                                        horizontal = geo.BUBBLE_HORIZONTAL_PADDING_DP.dp,
                                        vertical = geo.BUBBLE_VERTICAL_PADDING_DP.dp)
                ) {
                    Column(horizontalAlignment = Alignment.Start) {
                        if (showTitle) {
                            Text(
                                    text = state.title,
                                    color = tint,
                                    fontFamily = state.titleFont,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = geo.TITLE_SP.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    textAlign = TextAlign.Start
                            )
                        }
                        if (showArtist) {
                            Text(
                                    text = state.artist,
                                    color = tint.copy(alpha = tint.alpha * geo.ARTIST_ALPHA),
                                    fontFamily = state.artistFont,
                                    fontSize = geo.ARTIST_SP.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
        AmbientActionRow(state, screen)
    }
}
