package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.watch.view.rememberDrawnProgress
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.CenterTouchSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.TextBlockPosition
import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassRowTints
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassSheet
import com.svartifoss.snfell.common.glass.GlassTint
import com.svartifoss.snfell.watch.view.glass.glass
import androidx.compose.foundation.layout.heightIn
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.R
import com.svartifoss.snfell.watch.theme.GoogleSansFamily
import com.svartifoss.snfell.watch.view.compose.FaceClock
import com.svartifoss.snfell.common.R as commonR

/**
 * Curated, watch-first player collection. Every face follows the same interaction contract:
 * the single visual focus toggles playback, double tap opens quick actions, and long press opens
 * the queue. Previous/next/menu/volume are intentionally left to the three configurable mini
 * buttons and gestures, so the user owns that scarce space instead of each layout filling it.
 */
private enum class CuratedLayout { POSTER, STUDIO, MATERIAL, IMMERSIVE }

@Composable fun PosterFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.POSTER)

@Composable fun StudioFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.STUDIO)

@Composable fun MaterialFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.MATERIAL)

@Composable fun ImmersiveFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.IMMERSIVE)

@Composable
private fun CuratedPlayerFace(
        state: NowPlayingFaceState,
        listener: NowPlayingFaceListener,
        layout: CuratedLayout
) {
    // Deliberately no early return on idle: the face owns the "nothing playing" screen too, so
    // choosing a face is visible even with no session. Every layout below already tolerates absent
    // artwork and metadata, and artistOrStatus() turns the artist line into the stopped-state text.
    if (state.ambient) {
        CuratedAmbientFace(state, layout)
        return
    }

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = maxWidth
        // Eased between position ticks and snapped to what can visibly move - see DrawnProgress.
        val animatedProgress = rememberDrawnProgress(state.progress, label = "curatedProgress")
        // Read the animation only in Canvas draw phases. This avoids recomposing album art,
        // typography and layout on every animation frame on the watch.
        val progress = remember(animatedProgress) {
            { animatedProgress.value }
        }

        PlayerBackgroundTreatment(state)

        when (layout) {
            CuratedLayout.POSTER -> PosterComposition(state, listener, progress, screen)
            CuratedLayout.STUDIO -> StudioComposition(state, listener, progress, screen)
            CuratedLayout.MATERIAL -> MaterialComposition(state, listener, progress, screen)
            CuratedLayout.IMMERSIVE -> ImmersiveComposition(state, listener, screen)
        }

        FaceClock(
                visible = state.showClock,
                color = Color(state.clockColor),
                fontFamily = state.clockFont,
                typography = state.clockTypography
        )

        if (state.showUpNextPill) {
            AwakeUpNextPill(
                    state = state,
                    screen = screen,
                    onClick = listener::onQueueTap,
                    modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(bottom = screen * UP_NEXT_PILL_BOTTOM)
            )
        }
    }
}

/**
 * Minimalist, Spotify-style layout: the full-bleed cover fills the screen, the clock sits at the
 * top, and only the track title and artist sit at the bottom over a legibility scrim. No progress
 * ring or transport chrome - previous/next/volume/menu are left to the mini buttons and gestures,
 * matching the shared curated contract (centre tap = play/pause, double tap = quick actions,
 * long press = queue).
 */
@Composable
private fun BoxScope.ImmersiveComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, screen: Dp
) {
    InteractiveFocus(
            state = state,
            listener = listener,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxSize(),
            animateHero = false
    ) {
        Canvas(Modifier.matchParentSize()) {
            drawRect(brush = Brush.verticalGradient(
                    0f to Color.Transparent,
                    .50f to Color.Transparent,
                    1f to Color.Black.copy(alpha = .74f)))
        }
        if (state.showTitle || state.showArtist || state.showTrackTime) {
            // Immersive deliberately keeps its text on the floor of the screen - that grounded
            // block is the layout. Mini buttons are a separate view stacked above the face's
            // ComposeView (screen_buttons_row is ordered after expressive_face in
            // activity_main.xml), so they simply draw over the text instead of displacing it.
            // Lifting the block to clear them, as this used to, made the text float mid-screen
            // and broke the composition the face exists for.
            val bottomPadding = screen * FaceGeometry.Immersive.BOTTOM_PADDING_FRACTION
            val density = LocalDensity.current
            var titleHeight by remember(state.title) { mutableStateOf<Dp?>(null) }
            var artistHeight by remember(state.artist) { mutableStateOf<Dp?>(null) }
            var timeHeight by remember { mutableStateOf<Dp?>(null) }
            // Grounded low by design, which is exactly where the circle bites hardest: the artist
            // line sits one line below the title and the elapsed readout one below that, so the
            // three get three answers rather than the deepest one applied to all of them.
            val insets = state.blockLineInsets(
                    screen,
                    BlockAnchor.BOTTOM,
                    FaceGeometry.Immersive.BOTTOM_PADDING_FRACTION,
                    listOf(
                            if (state.showTitle) titleHeight
                                    ?: FaceGeometry.Immersive.TITLE_LINE_HEIGHT_SP.dp else 0.dp,
                            if (state.showArtist) artistHeight
                                    ?: (FaceGeometry.Immersive.ARTIST_TOP_PADDING_DP +
                                            FaceGeometry.Immersive.SOURCE_ICON_SIZE_DP).dp else 0.dp,
                            if (state.showTrackTime) timeHeight
                                    ?: (FaceGeometry.Immersive.TRACK_TIME_TOP_PADDING_DP +
                                            FaceGeometry.Immersive.TRACK_TIME_LINE_HEIGHT_SP).dp else 0.dp),
                    floor = screen * FaceGeometry.Immersive.SIDE_PADDING_FRACTION,
                    fitToScreen = true,
                    isRound = LocalConfiguration.current.isScreenRound)
            Column(
                    Modifier.align(state.blockPlacement(Alignment.BottomCenter))
                            .padding(horizontal = insets.outer)
                            .padding(vertical = state.blockSafeVerticalInset(screen))
                            .padding(
                                    bottom = state.blockDesignedBottomPadding(bottomPadding)
                            )
                            .fillMaxWidth(),
                    horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
            ) {
                if (state.showTitle) {
                    // AdaptiveTitleText, not a bare Text, so the user's Title text behaviour
                    // (marquee / wrap / shrink-to-fit) actually applies here like it does on every
                    // other face - Immersive was the one layout still hardcoding single-line ellipsis.
                    AdaptiveTitleText(
                            text = state.title,
                            mode = state.titleTextMode,
                            state = state,
                            typography = state.titleTypography,
                            color = titleTextColor(state, Color.White),
                            fontSize = FaceGeometry.Immersive.TITLE_SP.sp,
                            lineHeight = FaceGeometry.Immersive.TITLE_LINE_HEIGHT_SP.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = state.titleFont,
                            textAlign = TextAlign.Center,
                            maxLines = FaceGeometry.Immersive.titleLines(screen.value, state.showClock,
                                    state.titleTypography.scale,
                                    if (state.showArtist) state.artistTypography.scale else 0f,
                                    if (state.showTrackTime) state.trackTimeTypography.scale else 0f),
                            modifier = Modifier
                                    .onSizeChanged { titleHeight = with(density) { it.height.toDp() } }
                                    .padding(horizontal = insets.extra(0))
                    )
                }
                if (state.showArtist) {
                    Row(
                            modifier = Modifier
                                    .onSizeChanged { artistHeight = with(density) { it.height.toDp() } }
                                    .padding(horizontal = insets.extra(1))
                                    .padding(
                                            top = FaceGeometry.Immersive.ARTIST_TOP_PADDING_DP.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = state.blockArrangement(Arrangement.Center)
                    ) {
                        // Immersive's artist line is the largest of any face (13sp), so it carries
                        // the full-size glyph.
                        SourceIconGlyph(
                                state,
                                FaceGeometry.Immersive.SOURCE_ICON_SIZE_DP.dp,
                                artistOrStatusColor(state, .82f)
                        )
                        ArtistLineText(
                                text = artistOrStatus(state),
                                state = state,
                                color = artistOrStatusColor(state, .82f),
                                fontSize = FaceGeometry.Immersive.ARTIST_SP.sp,
                                lineHeight = FaceGeometry.Immersive.ARTIST_LINE_HEIGHT_SP.sp,
                                textAlign = TextAlign.Center,
                                // The icon and its gap are measured first. Only the name gives
                                // up width; static artist text ellipsizes inside what remains.
                                modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                }
                // Track time in the same MM:SS / MM:SS form as Poster/Studio (TrackFooter).
                if (state.showTrackTime) {
                    TrackTimeText(
                            faceTrackTime(state, TrackTimeFormat.Count.ELAPSED_WITH_LENGTH),
                            state = state,
                            color = Color.White.copy(alpha = .70f),
                            fontSize = FaceGeometry.Immersive.TRACK_TIME_SP.sp,
                            lineHeight = FaceGeometry.Immersive.TRACK_TIME_LINE_HEIGHT_SP.sp,
                            fontFamily = state.artistFontOfTime,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            modifier = Modifier
                                    .onSizeChanged { timeHeight = with(density) { it.height.toDp() } }
                                    .padding(horizontal = insets.extra(2))
                                    .padding(
                                            top = FaceGeometry.Immersive.TRACK_TIME_TOP_PADDING_DP.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun BoxScope.PosterComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener,
        progress: () -> Float, screen: Dp
) {
    val posterProgressShown = state.showDefaultBottomPills && state.showInternalProgress
    InteractiveFocus(
            state = state,
            listener = listener,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxSize(),
            animateHero = false
    ) {
        if (state.showTitle || state.showArtist) PosterMetadata(state, screen)
        // The artwork otherwise stays unobscured (no glyph at all) - this only appears when the
        // user turns "Show player controls" on, same as every other curated face.
        PlayPauseGlyph(
                state, Color.White, screen * FaceGeometry.Poster.MARK_FRACTION,
                modifier = Modifier.align(Alignment.BottomCenter)
                        .offset(y = -screen * (if (posterProgressShown) FaceGeometry.Poster.MARK_LIFT_WITH_LINE
                                else FaceGeometry.Poster.MARK_LIFT))
        )
    }
    if (posterProgressShown) {
        LinearProgress(progress, Modifier.offset(y = screen * FaceGeometry.Poster.LINE_OFFSET)
                .width(screen * FaceGeometry.Poster.LINE_WIDTH), state)
    }
    // With no progress line above it the time sits on the floor of the screen instead of
    // floating in the empty band the line used to occupy.
    TrackFooter(state, y = screen * (if (posterProgressShown) FaceGeometry.Poster.TIME_OFFSET_WITH_LINE
            else FaceGeometry.Poster.TIME_OFFSET),
            screen = screen, width = screen * .72f,
            fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp, color = Color.White.copy(alpha = .76f),
            letterSpacing = FaceGeometry.CuratedText.POSTER_TIME_TRACKING_EM.em, fontFamily = state.artistFontOfTime)
}

@Composable
private fun BoxScope.StudioComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener,
        progress: () -> Float, screen: Dp
) {
    if (state.showTitle || state.showArtist) {
        StudioMetadata(state, screen)
    }
    val orbR = screen * FaceGeometry.Studio.ORB_RADIUS
    InteractiveFocus(state, listener, RoundedCornerShape(0.dp),
            Modifier.fillMaxSize()) {
        if (state.showInternalProgress) {
            val line = rememberCoverLine()
            Canvas(Modifier.align(Alignment.BottomCenter)
                    .padding(bottom = screen * FaceGeometry.Studio.ORB_LIFT)
                    .size(orbR * 2).then(line.modifier)) {
                val stroke = 4.dp.toPx()
                drawArc(line.toCome(.24f), -90f, 360f, false,
                        topLeft = Offset(stroke, stroke), size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round))
                drawArc(line.played(state), -90f, progress() * 360f, false,
                        topLeft = Offset(stroke, stroke), size = Size(size.width - stroke * 2, size.height - stroke * 2),
                        style = Stroke(stroke, cap = StrokeCap.Round))
            }
        }
        // Same bottom spot as the progress ring above (nests inside it when both show), so
        // "Show player controls" actually does something here instead of the artwork always
        // staying completely unobscured.
        PlayPauseGlyph(
                state, Color.White, orbR * FaceGeometry.Studio.MARK_OF_ORB,
                modifier = Modifier.align(Alignment.BottomCenter)
                        .padding(bottom = screen * FaceGeometry.Studio.ORB_LIFT)
        )
    }
    // Inside the bottom progress orb when it's drawn; anchored to the floor when it isn't,
    // instead of floating in the space the absent orb used to occupy.
    TrackFooter(state, y = screen * (if (state.showInternalProgress) FaceGeometry.Studio.TIME_OFFSET_IN_ORB
            else FaceGeometry.Studio.TIME_OFFSET),
            screen = screen, width = screen * .72f,
            fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp, color = Color.White.copy(alpha = .62f),
            letterSpacing = FaceGeometry.CuratedText.STUDIO_TIME_TRACKING_EM.em, fontFamily = state.artistFontOfTime)
}

/**
 * The metadata column Poster and Studio share, placed so the point that lands on the middle of the
 * screen is the one the user asked for.
 *
 * Off, the whole block is centred, which is the older behaviour and still the default: the middle
 * of the display falls somewhere between the title and the artist, and moves as soon as the title
 * wraps to a second line. On, the block slides down by half of everything below the title, which
 * puts the title's own centre on the middle and leaves the rest hanging beneath it.
 *
 * Two details. The shift is applied in `Modifier.offset { }`, the lambda form, so reading the
 * measured heights happens at *placement*: a settling measurement re-places the block instead of
 * recomposing it. And it is skipped entirely when the title is hidden - there is then nothing to
 * centre, and shifting by half the block would push a lone artist line off the middle for no
 * reason at all.
 */
@Composable
private fun BoxScope.TitleAnchoredMetadata(
        state: NowPlayingFaceState,
        modifier: Modifier,
        insets: BlockLineInsets,
        room: BlockRoom,
        title: @Composable () -> Unit,
        rest: @Composable () -> Unit
) {
    var blockHeight by remember { mutableIntStateOf(0) }
    var titleHeight by remember { mutableIntStateOf(0) }
    // Only while the block is centred. Sent to the top or the bottom it is placed against an edge,
    // and sliding it down by half the artist row there pushed the artist past the face's floor -
    // onto Poster's play mark or Studio's orb. curatedTitleCeiling reserves the shift for the same
    // two placements, so the ceiling and the shift agree.
    val anchorTitle = state.titleCentered && state.showTitle &&
            (state.textBlockPosition == TextBlockPosition.FOLLOW ||
                    state.textBlockPosition == TextBlockPosition.MIDDLE)
    Column(
            modifier
                    // Never past the face's own controls - see blockRoomAbove. The cap is the
                    // safety net under the title's line ceiling: a typeface taller than the
                    // reference metrics still cannot push the artist row into the play mark.
                    .padding(top = room.top, bottom = room.bottom)
                    .heightIn(max = room.maxHeight)
                    .align(state.blockPlacement(Alignment.Center))
                    .offset {
                        IntOffset(0, if (anchorTitle) (blockHeight - titleHeight) / 2 else 0)
                    }
                    .onSizeChanged { blockHeight = it.height },
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        // Full width so the title measures and wraps exactly as it did before this box existed -
        // and centred, because that is the other half of what it replaced. The title used to be a
        // direct child of this Column, whose horizontalAlignment centred it; wrapped in a
        // fillMaxWidth Box it inherits the Box's default TopStart instead, and a title narrower
        // than the column - which is most of them - was left sitting against the left edge on both
        // faces that use this. TextAlign.Center cannot fix that: it aligns lines inside the text's
        // own measured width, and a wrap-content Text is exactly as wide as its longest line.
        Box(
                // Weighted, so the artist row below is measured first and the title takes what is
                // left: when the room runs out it is the title that ellipsizes, not the artist that
                // is pushed out of the block.
                modifier = Modifier.weight(1f, fill = false)
                        .fillMaxWidth()
                        .padding(horizontal = insets.extra(0))
                        .onSizeChanged { titleHeight = it.height },
                contentAlignment = Alignment.TopCenter
        ) { title() }
        rest()
    }
}

/**
 * The title's line ceiling inside [room] for a title-anchored block, through [TitleBand] - the same
 * call the phone's miniature makes, so the two stop at the same line.
 *
 * With "Centre the title" on, the block is shifted down by half the artist row so the title's own
 * centre sits on the screen's; that half has to come out of the room the title may use.
 */
private fun curatedTitleCeiling(
        state: NowPlayingFaceState,
        room: BlockRoom,
        titleLineDp: Float,
        artistRowDp: Float
): Int {
    val artistShown = state.showArtist
    val anchored = state.titleCentered && state.showTitle && artistShown &&
            state.textBlockPosition.let {
                it == TextBlockPosition.FOLLOW || it == TextBlockPosition.MIDDLE
            }
    val band = room.maxHeight.value -
            (if (anchored) artistRowDp * state.artistTypography.scale else 0f)
    return TitleBand.lineCeiling(
            bandDp = band,
            titleLineDp = titleLineDp,
            titleScale = state.titleTypography.scale,
            artistRowDp = if (artistShown) artistRowDp else 0f,
            artistScale = state.artistTypography.scale)
}

/**
 * The shrink [TitleBand.fitScale] asks of a title-anchored block in [room]: 1 while one title line
 * and the artist row fit at the user's sizes, less past them - at 300% Studio's title was squeezed
 * under its own line and only its top half showed. With "Centre the title" the artist row counts
 * twice, because the shift that centres the title hangs half of it below the block's own room
 * (the same reservation [curatedTitleCeiling] makes).
 */
private fun curatedTextFit(
        state: NowPlayingFaceState,
        room: BlockRoom,
        titleLineDp: Float,
        artistRowDp: Float
): Float {
    val anchored = state.titleCentered && state.showTitle && state.showArtist &&
            state.textBlockPosition.let {
                it == TextBlockPosition.FOLLOW || it == TextBlockPosition.MIDDLE
            }
    return TitleBand.fitScale(
            bandDp = room.maxHeight.value,
            titleLineDp = if (state.showTitle) titleLineDp else 0f,
            titleScale = state.titleTypography.scale,
            artistRowDp = if (state.showArtist) artistRowDp * (if (anchored) 2f else 1f) else 0f,
            artistScale = state.artistTypography.scale)
}

/**
 * The heights [blockLineInsets] measures a title-anchored block with: the title as the lines it
 * actually wrapped to, then the artist row, both at the user's size.
 *
 * The title used to count as one line whatever it wrapped to. A four-line title sent to the bottom
 * of Poster was therefore measured as a block two lines deep, and its first line - three lines
 * higher on the round screen than assumed - ran out to the bezel.
 */
private fun curatedElementHeights(
        state: NowPlayingFaceState,
        titleLines: Int,
        titleLineDp: Float,
        artistRowDp: Float
): List<Dp> = listOf(
        if (state.showTitle) (titleLineDp * state.titleTypography.scale * titleLines).dp else 0.dp,
        if (state.showArtist) (artistRowDp * state.artistTypography.scale).dp else 0.dp)

/**
 * How many lines the title settled on, for [curatedElementHeights]: it only grows, and starts over
 * whenever the title or anything that re-wraps it changes. The settle CarouselFace uses - a column
 * narrowed for a taller title can push the text onto one more line, which narrows it again, and
 * growing monotonically up to the title's own line ceiling is what makes that stop.
 */
@Composable
private fun rememberWrappedTitleLines(state: NowPlayingFaceState): MutableIntState = remember(
        state.title, state.titleTextMode, state.titleTypography,
        state.textBlockPosition, state.textBlockAlign) { mutableIntStateOf(1) }

@Composable
private fun BoxScope.PosterMetadata(state: NowPlayingFaceState, screen: Dp) {
    val posterLine = state.showDefaultBottomPills && state.showInternalProgress
    val room = state.blockRoomAbove(screen, minOf(
            TitleBand.posterFloor(
                    controls = state.showControls,
                    progressLine = posterLine,
                    trackTime = state.showTrackTime),
            state.trackFooterTop(
                    if (posterLine) FaceGeometry.Poster.TIME_OFFSET_WITH_LINE
                    else FaceGeometry.Poster.TIME_OFFSET,
                    FaceGeometry.CuratedText.CAPTION_SP, screen)))
    // Past the sizes the room holds, the title and the artist shrink together - see curatedTextFit.
    val text = state.withTextFit(curatedTextFit(
            state, room, FaceGeometry.CuratedText.POSTER_TITLE_LINE_DP,
            FaceGeometry.CuratedText.POSTER_ARTIST_ROW_DP))
    val titleLines = curatedTitleCeiling(
            text, room, FaceGeometry.CuratedText.POSTER_TITLE_LINE_DP,
            FaceGeometry.CuratedText.POSTER_ARTIST_ROW_DP)
    val wrapped = rememberWrappedTitleLines(text)
    val insets = state.blockLineInsets(
            screen,
            BlockAnchor.CENTER,
            0f,
            curatedElementHeights(
                    text, wrapped.intValue, FaceGeometry.CuratedText.POSTER_TITLE_LINE_DP,
                    FaceGeometry.CuratedText.POSTER_ARTIST_ROW_DP),
            bottomEdge = room.floor)
            .limitToWidth(screen, screen * FaceGeometry.CuratedText.POSTER_WIDTH_FRACTION)
    TitleAnchoredMetadata(
            state,
            Modifier.padding(horizontal = insets.outer)
                    .fillMaxWidth(),
            insets,
            room,
            title = {
        if (state.showTitle) {
            // AdaptiveTitleText, not a bare Text, so the user's Title text behaviour actually
            // applies here like it does on every other face - this centered block growing with
            // more lines can shift the composition below it, but that's the user's own choice of
            // text mode to accept, the same trade-off every other face already lives with.
            AdaptiveTitleText(
                    text = state.title,
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    color = titleTextColor(state, Color.White),
                    fontSize = 22.sp,
                    lineHeight = 24.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    maxLines = titleLines,
                    onLineCount = { if (it > wrapped.intValue) wrapped.intValue = it }
            )
        }
    }, rest = {
        if (state.showArtist) {
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = if (state.showTitle) 6.dp else 0.dp)) {
                SourceIconGlyph(text, 10.dp, artistOrStatusColor(state, .76f))
                ArtistLineText(
                        text = artistOrStatus(state).uppercase(),
                        state = text,
                        color = artistOrStatusColor(state, .76f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.POSTER_ARTIST_TRACKING_EM.em,
                        textAlign = TextAlign.Center
                )
            }
        }
    })
}

@Composable
private fun BoxScope.StudioMetadata(state: NowPlayingFaceState, screen: Dp) {
    val room = state.blockRoomAbove(screen, minOf(
            TitleBand.studioFloor(
                    progressOrb = state.showInternalProgress,
                    controls = state.showControls,
                    trackTime = state.showTrackTime),
            state.trackFooterTop(
                    if (state.showInternalProgress) FaceGeometry.Studio.TIME_OFFSET_IN_ORB
                    else FaceGeometry.Studio.TIME_OFFSET,
                    FaceGeometry.CuratedText.CAPTION_SP, screen)))
    // Past the sizes the room holds, the title and the artist shrink together - see curatedTextFit.
    val text = state.withTextFit(curatedTextFit(
            state, room, FaceGeometry.CuratedText.STUDIO_TITLE_LINE_DP,
            FaceGeometry.CuratedText.STUDIO_ARTIST_ROW_DP))
    val titleLines = curatedTitleCeiling(
            text, room, FaceGeometry.CuratedText.STUDIO_TITLE_LINE_DP,
            FaceGeometry.CuratedText.STUDIO_ARTIST_ROW_DP)
    val wrapped = rememberWrappedTitleLines(text)
    val insets = state.blockLineInsets(
            screen,
            BlockAnchor.CENTER,
            0f,
            curatedElementHeights(
                    text, wrapped.intValue, FaceGeometry.CuratedText.STUDIO_TITLE_LINE_DP,
                    FaceGeometry.CuratedText.STUDIO_ARTIST_ROW_DP),
            bottomEdge = room.floor)
            .limitToWidth(screen, screen * FaceGeometry.CuratedText.STUDIO_WIDTH_FRACTION)
    TitleAnchoredMetadata(
            state,
            Modifier.padding(horizontal = insets.outer)
                    .fillMaxWidth(),
            insets,
            room,
            title = {
        if (state.showTitle) {
            // AdaptiveTitleText for the same reason as PosterMetadata above.
            AdaptiveTitleText(
                    text = state.title,
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    color = titleTextColor(state, Color.White),
                    fontSize = 15.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Medium,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    maxLines = titleLines,
                    onLineCount = { if (it > wrapped.intValue) wrapped.intValue = it }
            )
        }
    }, rest = {
        if (state.showArtist) {
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = if (state.showTitle) 5.dp else 0.dp)) {
                SourceIconGlyph(text, 10.dp, artistOrStatusColor(state, .62f))
                ArtistLineText(
                        text = artistOrStatus(state).uppercase(),
                        state = text,
                        color = artistOrStatusColor(state, .62f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.STUDIO_ARTIST_TRACKING_EM.em,
                        textAlign = TextAlign.Center
                )
            }
        }
    })
}

/** [TrackFooter]'s offset below the centre, as a screen fraction, once lifted clear of the chrome. */
private fun NowPlayingFaceState.trackFooterOffset(designed: Float, screen: Dp): Float =
        TitleBand.footerOffset(designed, miniButtonsTopFraction, TRACK_FOOTER_GAP / screen)

/**
 * Where [TrackFooter]'s line begins, as a screen fraction from the top, or 1 when the time is not
 * shown - the part of a face's floor that moves: with the Up Next pill or a mini-button row in the
 * bottom band, the time is lifted above it, and a block of text has to stop above the time too.
 */
private fun NowPlayingFaceState.trackFooterTop(designed: Float, fontSizeSp: Float, screen: Dp): Float =
        if (!showTrackTime) 1f
        else .5f + trackFooterOffset(designed, screen) - (fontSizeSp / 2f).dp / screen

/** The clearance [TrackFooter] keeps above the shared chrome in the bottom band. */
private val TRACK_FOOTER_GAP = 10.dp

@Composable
private fun BoxScope.TrackFooter(
        state: NowPlayingFaceState,
        y: Dp,
        screen: Dp,
        width: Dp,
        fontSize: TextUnit,
        color: Color,
        letterSpacing: TextUnit,
        fontFamily: FontFamily
) {
    // Matches Classic's track-time line exactly (text_playback_time in activity_main.xml):
    // fully opaque white at 13sp, visible whenever there's a position to show - Classic never
    // hides its time line just because mini buttons are configured, so this doesn't either.
    if (!state.showTrackTime) return
    // Same defensive clearance as ExpressiveFace's track time: clamp above wherever the
    // mini-button row actually settled (see NowPlayingFaceState.miniButtonsTopFraction) instead
    // of the row occupying a fixed lower band this text used to just avoid by disappearing.
    // The clearance term goes negative when the row settles high (fraction near its .20f floor);
    // coerceAtLeast keeps this from yanking the time up over the face's central focus. The floor
    // is the caller's desired y, but never above screen*0.16f, so it always stays below center.
    // TitleBand holds the clamp so a block of text above this line can stop where it really is.
    val offset = state.trackFooterOffset(y / screen, screen)
    TrackTimeText(
            text = faceTrackTime(state, TrackTimeFormat.Count.ELAPSED_WITH_LENGTH),
            state = state,
            color = color, fontSize = fontSize, lineHeight = fontSize, fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            modifier = Modifier.align(Alignment.Center).offset(y = screen * offset).width(width),
            textAlign = TextAlign.Center, maxLines = 1
    )
}

@Composable
private fun BoxScope.LinearProgress(
        progress: () -> Float, modifier: Modifier, state: NowPlayingFaceState
) {
    val line = rememberCoverLine()
    Canvas(Modifier.align(Alignment.Center).then(modifier).height(4.dp).then(line.modifier)) {
        drawRoundRect(line.toCome(.17f), cornerRadius = CornerRadius(size.height / 2f))
        val fraction = progress()
        if (fraction > 0f) {
            drawRoundRect(color = line.played(state),
                    size = Size(size.width * fraction, size.height), cornerRadius = CornerRadius(size.height / 2f))
        }
    }
}

@Composable
private fun InteractiveFocus(
        state: NowPlayingFaceState,
        listener: NowPlayingFaceListener,
        shape: Shape,
        modifier: Modifier,
        touchOffsetY: Dp = 0.dp,
        animateHero: Boolean = true,
        content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) .95f else 1f, label = "curatedPress")
    val actionDescription = stringResource(
            if (state.playing) R.string.action_name_pause else R.string.action_name_play
    )
    Box(
            modifier = modifier,
            contentAlignment = Alignment.Center
    ) {
        Box(
                modifier = Modifier.fillMaxSize()
                        .graphicsLayer {
                            if (animateHero) {
                                scaleX = scale
                                scaleY = scale
                            }
                        }
                        .clip(shape),
                contentAlignment = Alignment.Center,
                content = content
        )
        // Only the adjustable core captures taps. The host's full-screen Compose bridge
        // observes swipes over both this core and the visual surface around it.
        Box(
                Modifier.align(Alignment.Center)
                        .offset(y = touchOffsetY)
                        .size(CenterTouchSize.CURATED_DP.dp)
                        .semantics(mergeDescendants = true) {
                            contentDescription = actionDescription
                            role = Role.Button
                            onClick(actionDescription) {
                                listener.onPlayPauseTap()
                                true
                            }
                        }
        ) {
            CenterTouchTarget(state.centerTouchScale, listener, onPressed = { pressed = it })
        }
    }
}

@Composable
internal fun artistOrStatus(state: NowPlayingFaceState): String =
        if (state.playing) state.artist else stringResource(R.string.playback_stopped)

/** Album tint belongs to real metadata; operational stopped/status copy remains neutral white. */
internal fun artistOrStatusColor(state: NowPlayingFaceState, alpha: Float): Color =
        (if (state.playing) Color(state.artistColor) else Color.White).copy(alpha = alpha)

/** What plays and pauses over the Up Next of the always-on screen, which keeps its distance to it. */
private fun ambientPlay(state: NowPlayingFaceState, layout: CuratedLayout): AmbientGeometry.Play =
        if (state.ambientShowTransport && layout == CuratedLayout.MATERIAL) AmbientGeometry.Play.RING
        else AmbientGeometry.Play.NONE

/** Where Up Next begins there, in dp from the top, or null without it. */
@Composable
private fun ambientPillTop(screen: Dp, state: NowPlayingFaceState, layout: CuratedLayout): Float? =
        if (!state.ambientShowPills) null
        else AmbientGeometry.pill(screen.value, ambientPlay(state, layout),
                LocalConfiguration.current.isScreenRound).top

/** Raises a block in the middle of the screen until it ends above Up Next or the mini buttons. */
private fun Modifier.aboveAmbientChrome(screen: Dp, state: NowPlayingFaceState, pillTop: Float?): Modifier =
        layout { measurable, constraints ->
            val block = measurable.measure(constraints)
            val lift = AmbientGeometry.centredLiftDp(
                    screen.value, block.height.toDp().value, pillTop, state.ambientRowTop)
            layout(block.width, block.height) { block.place(0, -lift.dp.roundToPx()) }
        }

/** Static, burn-in-conscious AOD counterpart shared by the curated faces. */
@Composable
private fun CuratedAmbientFace(state: NowPlayingFaceState, layout: CuratedLayout) {
    val intensity = state.ambientIntensity.coerceIn(.2f, 1f)
    val tint = Color(state.ambientTint)
    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = maxWidth
        val showsRing = layout != CuratedLayout.MATERIAL &&
                state.ambientShowTransport && state.ambientShowProgress
        val pillTop = ambientPillTop(screen, state, layout)
        Canvas(Modifier.fillMaxSize()) {
            // The host's optional ambient artwork stays visible behind all of them.
            if (showsRing) {
                val stroke = 1.5.dp.toPx()
                val inset = size.minDimension * AmbientGeometry.RING_INSET_FRACTION
                drawAmbientCircularProgress(
                        progress = state.progress,
                        styleKey = state.progressRingStyle,
                        trackColor = tint.copy(alpha = .18f * intensity),
                        playedColor = tint.copy(alpha = .68f * intensity),
                        baseWidth = stroke,
                        startAngle = AmbientGeometry.ringStartDegrees(
                                screen.value, pillTop, state.ambientRowTop),
                        totalSweep = AmbientGeometry.ringSweepDegrees(
                                screen.value, pillTop, state.ambientRowTop),
                        topLeft = Offset(inset, inset),
                        arcSize = Size(size.width - inset * 2, size.height - inset * 2)
                )
            }
        }
        if (state.ambientShowTrackInfo && (state.showTitle || state.showArtist)) {
            // Immersive shares Poster/Studio's centred two-line AOD metadata, so every full-art
            // layout reads consistently in ambient.
            val centredMetadata = layout != CuratedLayout.MATERIAL
            // Intersect the designed width with the chord instead of subtracting the chord from
            // an already narrow column.
            val textTop = AmbientGeometry.topTextDp(screen.value,
                    aboveRing = layout == CuratedLayout.MATERIAL && state.ambientShowTransport).dp
            val ambientInset = state.blockSafeSideInset(
                    screen,
                    designedTop = if (centredMetadata) AMBIENT_CENTRED_TOP_FRACTION else textTop / screen,
                    designedHeight = AMBIENT_BLOCK_HEIGHT_FRACTION)
            val designedWidth = screen * if (centredMetadata) {
                FaceGeometry.CuratedText.ambientCentredWidth(
                        insideRing = showsRing && !state.blockPlacementOverridden)
            } else {
                FaceGeometry.CuratedText.AMBIENT_TOP_WIDTH_FRACTION
            }
            val side = (screen - textColumnWidth(screen, designedWidth, ambientInset)) / 2
            val metadataModifier = Modifier.align(state.blockPlacement(
                            if (centredMetadata) Alignment.Center else Alignment.TopCenter))
                    .then(if (centredMetadata && state.textBlockPosition == TextBlockPosition.FOLLOW) {
                        Modifier.aboveAmbientChrome(screen, state, pillTop)
                    } else Modifier)
                    .fillMaxWidth()
                    .padding(horizontal = side)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    .padding(top = if (centredMetadata) 0.dp else state.blockDesignedTopPadding(textTop))
            Column(metadataModifier,
                    horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)) {
                if (state.showTitle) {
                    Text(state.title, color = tint.copy(alpha = .82f * intensity),
                            fontSize = if (layout == CuratedLayout.POSTER) 17.sp else 15.sp,
                            fontWeight = FontWeight.Bold, fontFamily = state.titleFont,
                            textAlign = state.blockTextAlign(TextAlign.Center),
                            maxLines = if (centredMetadata) 2 else 1,
                            overflow = TextOverflow.Ellipsis)
                }
                if (state.showArtist) {
                    Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = state.blockArrangement(Arrangement.Center),
                            modifier = Modifier.padding(top = if (state.showTitle) 4.dp else 0.dp)
                    ) {
                        // Which app is playing, as a monochrome template flattened to the AOD tint.
                        AmbientSourceIconGlyph(state, 11.dp, tint.copy(alpha = .48f * intensity))
                        Text(state.artist, color = tint.copy(alpha = .48f * intensity), fontSize = 10.sp,
                                fontFamily = state.artistFont, textAlign = TextAlign.Center,
                                maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
        if (state.ambientShowTransport && layout == CuratedLayout.MATERIAL) {
            Row(
                    modifier = Modifier.align(Alignment.Center).fillMaxWidth(),
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.leftActionIcon != null) {
                    Icon(
                            bitmap = state.leftActionIcon,
                            contentDescription = null,
                            // AOD deliberately flattens even artwork to the configured
                            // low-emission tint; awake mode preserves full-colour artwork.
                            tint = tint.copy(alpha = .5f * intensity),
                            modifier = Modifier.ambientControl(AmbientControl.Previous).size(30.dp)
                    )
                } else {
                    Icon(
                            painter = painterResource(commonR.drawable.action_skip_prev),
                            contentDescription = null,
                            tint = tint.copy(alpha = .5f * intensity),
                            modifier = Modifier.ambientControl(AmbientControl.Previous).size(30.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Box(
                        modifier = Modifier
                                .ambientControl(AmbientControl.PlayPause)
                                .size(screen * AmbientGeometry.MATERIAL_RING_FRACTION),
                        contentAlignment = Alignment.Center
                ) {
                    Canvas(Modifier.fillMaxSize()) {
                        val stroke = 2.dp.toPx()
                        val inset = stroke / 2f
                        val arcSize = Size(size.width - stroke, size.height - stroke)
                        if (state.ambientShowProgress) {
                            drawAmbientCircularProgress(
                                    progress = state.progress,
                                    styleKey = state.progressRingStyle,
                                    trackColor = tint.copy(alpha = .4f * intensity),
                                    playedColor = tint.copy(alpha = .72f * intensity),
                                    baseWidth = stroke,
                                    startAngle = -90f,
                                    totalSweep = 360f,
                                    topLeft = Offset(inset, inset),
                                    arcSize = arcSize
                            )
                        } else {
                            drawArc(
                                    tint.copy(alpha = .4f * intensity),
                                    -90f,
                                    360f,
                                    false,
                                    Offset(inset, inset),
                                    arcSize,
                                    style = Stroke(stroke)
                            )
                        }
                    }
                    Icon(
                            painter = painterResource(if (state.playing) commonR.drawable.action_pause_filled else commonR.drawable.action_play_filled),
                            contentDescription = null,
                            tint = tint.copy(alpha = .7f * intensity),
                            modifier = Modifier.size(if (state.playing) 24.dp else 28.dp)
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                if (state.rightActionIcon != null) {
                    Icon(
                            bitmap = state.rightActionIcon,
                            contentDescription = null,
                            tint = tint.copy(alpha = .5f * intensity),
                            modifier = Modifier.ambientControl(AmbientControl.Next).size(30.dp)
                    )
                } else {
                    Icon(
                            painter = painterResource(commonR.drawable.action_skip_next),
                            contentDescription = null,
                            tint = tint.copy(alpha = .5f * intensity),
                            modifier = Modifier.ambientControl(AmbientControl.Next).size(30.dp)
                    )
                }
            }
        }
        // Every curated layout offers the pill, not just Material. Nothing else is anchored to the
        // bottom in any of them, and the ring opens wider while the pill is there, so the one
        // placement clears the centre glyph, the ring and the centred metadata alike.
        if (state.ambientShowPills) {
            AmbientUpNextPill(state = state, screen = screen, tint = tint, intensity = intensity,
                    play = ambientPlay(state, layout))
        }
    }
}

@Composable
private fun BoxScope.MaterialComposition(
        state: NowPlayingFaceState,
        listener: NowPlayingFaceListener,
        progress: () -> Float,
        screen: Dp
) {
    // The awake typography is larger than Material AOD's, so 17% places the visible baselines in
    // the same clock-to-control band without letting the artist line touch the center disc.
    val artistShown = state.showArtist && state.artist.isNotEmpty()
    val band = (screen * (TitleBand.MATERIAL_FLOOR - TitleBand.MATERIAL_TOP)).value
    // Past the sizes the band holds, the title and the artist shrink together rather than the
    // title being squeezed under its own line and clipped by the cap - from about 110% the foot of
    // the title was cut, at 140% only its top half showed. See TitleBand.fitScale.
    val text = state.withTextFit(TitleBand.fitScale(
            bandDp = band,
            titleLineDp = if (state.showTitle) FaceGeometry.CuratedText.MATERIAL_TITLE_LINE_DP else 0f,
            titleScale = state.titleTypography.scale,
            artistRowDp = if (artistShown) FaceGeometry.CuratedText.MATERIAL_ARTIST_ROW_DP else 0f,
            artistScale = state.artistTypography.scale))
    val titleLines = TitleBand.lineCeiling(
            bandDp = band,
            titleLineDp = FaceGeometry.CuratedText.MATERIAL_TITLE_LINE_DP,
            titleScale = text.titleTypography.scale,
            artistRowDp = if (artistShown) FaceGeometry.CuratedText.MATERIAL_ARTIST_ROW_DP else 0f,
            artistScale = text.artistTypography.scale)
    val shown = state.showControls && state.screenTheme.tokens.iconAlpha > 0f
    val sheet = TransportRow.sheet(TransportRow.MATERIAL, state.transportStyle)?.takeIf { shown }
    // A sheet comes nearer to the text than the ring does.
    val textTop = FaceGeometry.CuratedText.MATERIAL_TOP_FRACTION - if (sheet == null) 0f else GlassSheet.LIFT
    val insets = state.blockLineInsets(
            screen,
            BlockAnchor.TOP,
            textTop,
            listOf(
                    if (state.showTitle) (FaceGeometry.CuratedText.MATERIAL_TITLE_LINE_DP *
                            text.titleTypography.scale * titleLines).dp else 0.dp,
                    if (artistShown) (FaceGeometry.CuratedText.MATERIAL_ARTIST_ROW_DP *
                            text.artistTypography.scale).dp else 0.dp),
            floor = screen * .12f,
            // Measured where the text is even at the default placement, as Immersive does. The
            // title sits high on the round screen, where the designed 12% margin is wider than
            // the glass, and with the line ceiling keeping a long title on one line, that line
            // ran full width into the edge ring. The artist row, lower down, keeps the 12%.
            fitToScreen = true,
            isRound = LocalConfiguration.current.isScreenRound)
    Column(
            modifier = Modifier
                    .align(state.blockPlacement(Alignment.TopCenter))
                    .padding(horizontal = insets.outer)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    // The inset already includes the designed margin. Fill what remains instead
                    // of subtracting the chord from a column that has its own side margins.
                    .fillMaxWidth()
                    // The band ends at the disc's top. A two-line title in the default mode used
                    // to carry the artist line straight across the disc's progress ring. On a
                    // small watch the block moves up under the clock to keep its size.
                    .then(if (state.textBlockPosition != TextBlockPosition.FOLLOW) {
                        Modifier.heightIn(max = band.dp)
                    } else Modifier.hangsOver(
                            designedTop = screen * textTop,
                            end = if (sheet == null) screen * TitleBand.MATERIAL_FLOOR
                                    else GlassSheet.material(screen.value).top.dp,
                            state = state)),
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        if (state.showTitle) {
            AdaptiveTitleText(
                    text = state.title,
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    color = titleTextColor(state, Color.White),
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    minFontSize = 13.sp,
                    maxLines = titleLines,
                    // Measured after the artist row, so the title is what gives way.
                    modifier = Modifier.weight(1f, fill = false)
                            .padding(horizontal = insets.extra(0))
            )
        }
        if (artistShown) {
            Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = 2.dp)
            ) {
                SourceIconGlyph(text, 13.dp, artistOrStatusColor(state, 0.70f))
                ArtistLineText(
                        text = state.artist,
                        state = text,
                        color = artistOrStatusColor(state, 0.70f),
                        fontSize = 13.sp
                )
            }
        }
    }

    val discSize = screen * FaceGeometry.Material.DISC
    val colors = state.rowColors(TransportRow.MATERIAL)
    val own = sheet == null && state.transportStyle !in TransportColors.styles
    val ground = state.rowGround
    val glass = TransportRow.glass(TransportRow.MATERIAL, state.transportStyle)?.takeIf { shown }
    val glassTints = remember(glass, state.accentColor) {
        glass?.let { GlassRowTints(it.tone, state.accentColor) }
    }
    val sideTint = glassTints?.at(0f)?.first()
    if (sheet != null) {
        TransportSheet(sheet, remember(screen) { GlassSheet.material(screen.value) }, screen, state)
    }
    Row(
            modifier = Modifier
                    .align(Alignment.Center)
                    .fillMaxWidth()
                    .padding(horizontal = screen * 0.05f),
            horizontalArrangement = Arrangement.SpaceAround,
            verticalAlignment = Alignment.CenterVertically
    ) {
        MaterialSideAction(
                iconRes = state.skipGlyph(false) ?: commonR.drawable.action_skip_prev,
                iconOverride = state.leftActionIcon.takeIf { state.skipGlyph(false) == null },
                iconOverrideTintable = state.leftActionIconTintable,
                iconInk = state.leftIconInk,
                description = state.leftActionDescription
                        ?: stringResource(R.string.action_name_skip_prev),
                visible = state.showControls,
                iconAlpha = state.screenTheme.tokens.iconAlpha,
                iconScale = state.screenTheme.tokens.iconScale,
                nudge = Modifier.skipNudge(state, false),
                onClick = listener::onSkipPreviousTap,
                onLongClick = listener::onSkipPreviousHold,
                colors = colors, glass = glass, glassTint = sideTint, behind = state.glassBehind
        )

        // The disc keeps its shape, so with two tones it is the colour that says what it is doing.
        val turned = animateFloatAsState(if (state.playing) 1f else 0f, label = "materialGlass")
        InteractiveFocus(
                state = state,
                listener = listener,
                shape = CircleShape,
                modifier = Modifier.size(discSize)
        ) {
            if (glass != null && glassTints != null) {
                val middle = discSize.value / 2f
                Box(Modifier.fillMaxSize().glass(state.glassBehind, glass.style,
                        GlassShape.circle(middle, middle, FaceGeometry.Material.discRadiusDp(screen.value)),
                        { glassTints.at(turned.value)[1] }))
            }
            Canvas(Modifier.fillMaxSize()) {
                val stroke = FaceGeometry.Material.RING_DP.dp.toPx()
                val inset = stroke / 2f
                val arcSize = Size(size.width - stroke, size.height - stroke)
                val topLeft = Offset(inset, inset)

                // The outline of the button in the middle, like the contour ring on Expressive. It
                // stays where it does not show how far the song is.
                drawArc(
                        color = if (sheet != null) Color(colors.ringRest)
                                else Color(ground.ringRest(.18f)),
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke)
                )
                if (state.showInternalProgress) drawArc(
                        color = if (sheet == null) state.ringColor() else Color(colors.ring),
                        startAngle = -90f,
                        sweepAngle = progress() * 360f,
                        useCenter = false,
                        topLeft = topLeft,
                        size = arcSize,
                        style = Stroke(width = stroke, cap = StrokeCap.Round)
                )

                // The layout's own disc stays when only the icons are hidden.
                if (glass == null && if (own) state.showControls else shown) {
                    drawCircle(Color(colors.fill),
                            FaceGeometry.Material.discRadiusDp(screen.value, own).dp.toPx())
                }
            }

            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                if (state.showControls) {
                    // The narrower play triangle keeps the small optical increase and offset it
                    // always had, and loses both on its way to the bars.
                    PlayPauseIcon(
                            state = state,
                            tint = {
                                Color(glassTints?.at(turned.value)?.get(1)?.shownInk ?: colors.ink)
                                        .copy(alpha = state.screenTheme.tokens.iconAlpha)
                            },
                            size = 38.dp * state.screenTheme.tokens.iconScale,
                            pauseSize = 34.dp * state.screenTheme.tokens.iconScale,
                            playOffsetX = 1.dp,
                            ground = colors.fill.takeIf { glassTints == null }
                    )
                }
            }
        }

        MaterialSideAction(
                iconRes = state.skipGlyph(true) ?: commonR.drawable.action_skip_next,
                iconOverride = state.rightActionIcon.takeIf { state.skipGlyph(true) == null },
                iconOverrideTintable = state.rightActionIconTintable,
                iconInk = state.rightIconInk,
                description = state.rightActionDescription
                        ?: stringResource(R.string.action_name_skip_next),
                visible = state.showControls,
                iconAlpha = state.screenTheme.tokens.iconAlpha,
                iconScale = state.screenTheme.tokens.iconScale,
                nudge = Modifier.skipNudge(state, true),
                onClick = listener::onSkipNextTap,
                onLongClick = listener::onSkipNextHold,
                colors = colors, glass = glass, glassTint = sideTint, behind = state.glassBehind
        )
    }

    if (state.showTrackTime) {
        TrackTimeText(
                text = faceTrackTime(state, TrackTimeFormat.Count.ELAPSED_WITH_LENGTH),
                state = state,
                color = Color.White.copy(alpha = .70f),
                fontSize = FaceGeometry.CuratedText.TRANSPORT_TIME_SP.sp,
                fontFamily = GoogleSansFamily,
                textAlign = TextAlign.Center,
                maxLines = 1,
                modifier = Modifier
                        .align(Alignment.Center)
                        .offset(y = centeredTransportTrackTimeOffset(
                                screen, state.miniButtonsTopFraction))
                        .width(screen * .68f)
        )
    }
}

/** The Material face's side actions use a 48dp hit target while keeping their original 30dp
 * visual weight. Configured quadrant icons and descriptions travel together so the glyph, spoken
 * label and action can never disagree. */
@Composable
private fun MaterialSideAction(
        iconRes: Int,
        iconOverride: ImageBitmap?,
        iconOverrideTintable: Boolean,
        iconInk: IconInk?,
        description: String,
        visible: Boolean,
        iconAlpha: Float,
        iconScale: Float,
        nudge: Modifier,
        onClick: () -> Unit,
        onLongClick: () -> Unit,
        colors: TransportColors,
        /** Lays the icon on a round piece of glass, in the ink of [glassTint]. */
        glass: GlassLook? = null,
        glassTint: GlassTint? = null,
        behind: GlassBehind? = null
) {
    val ink = iconInk.over(Color(glassTint?.ink ?: colors.sideInk),
            colors.sideFill.takeIf { glassTint == null })
    val skin = when {
        glass != null && glassTint != null -> {
            val radius = FaceGeometry.Material.SIDE_DP / 2f
            Modifier.glass(behind, glass.style, GlassShape.circle(radius, radius, radius), { glassTint })
        }
        visible && iconAlpha > 0f -> Modifier.painted(colors.sideFill, colors.sideLine, CircleShape)
        else -> Modifier
    }
    Box(
            modifier = Modifier
                    .size(FaceGeometry.Material.SIDE_DP.dp)
                    .then(skin)
                    .clip(CircleShape)
                    .combinedClickable(onLongClick = onLongClick, onClick = onClick)
                    .semantics {
                        contentDescription = description
                        role = Role.Button
                    },
            contentAlignment = Alignment.Center
    ) {
        if (!visible) return@Box
        if (iconOverride != null) {
            Icon(
                    bitmap = iconOverride,
                    contentDescription = null,
                    tint = if (iconOverrideTintable) {
                        ink.copy(alpha = iconAlpha)
                    } else {
                        Color.Unspecified
                    },
                    modifier = nudge
                            .size(30.dp * iconScale)
                            .then(
                                    if (iconOverrideTintable) Modifier
                                    else Modifier.alpha(iconAlpha)
                            )
            )
        } else {
            Icon(
                    painter = painterResource(iconRes),
                    contentDescription = null,
                    tint = ink.copy(alpha = iconAlpha),
                    modifier = nudge.size(30.dp * iconScale)
            )
        }
    }
}

/**
 * Where the shared curated AOD puts its two lines, for the round-screen chord only.
 *
 * The ambient variants are outline-only reductions of the awake faces and keep their geometry, so
 * this describes the same band: a centred pair for the layouts whose awake block is centred. Where the
 * pair of the others hangs from the top is [AmbientGeometry.topTextDp].
 */
private const val AMBIENT_CENTRED_TOP_FRACTION = .42f

/** Two ambient lines and the gap between them. */
private const val AMBIENT_BLOCK_HEIGHT_FRACTION = .16f
