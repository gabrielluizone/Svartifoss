package com.svartifoss.snfell.watch.view.face

import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.rememberDrawnProgress
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.gestures.detectTapGestures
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
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.MutableIntState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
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
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.setProgress
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.CenterTouchSize
import com.svartifoss.snfell.common.PaletteTransforms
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
import kotlin.math.abs
import kotlin.math.sin

/**
 * Curated, watch-first player collection. Every face follows the same interaction contract:
 * the single visual focus toggles playback, double tap opens quick actions, and long press opens
 * the queue. Previous/next/menu/volume are intentionally left to the three configurable mini
 * buttons and gestures, so the user owns that scarce space instead of each layout filling it.
 */
private enum class CuratedLayout { VINYL, POSTER, STUDIO, HALO, AURORA, ECLIPSE, SPECTRUM, MATERIAL, IMMERSIVE, DEPTH }

@Composable fun VinylFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.VINYL)

@Composable fun PosterFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.POSTER)

@Composable fun StudioFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.STUDIO)

@Composable fun HaloFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.HALO)

@Composable fun AuroraFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.AURORA)

@Composable fun EclipseFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.ECLIPSE)

@Composable fun SpectrumFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.SPECTRUM)

@Composable fun MaterialFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.MATERIAL)

@Composable fun ImmersiveFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.IMMERSIVE)

@Composable fun DepthFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) =
        CuratedPlayerFace(state, listener, CuratedLayout.DEPTH)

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
        val palette = remember(
                state.accentColor,
                state.secondaryAccentColor,
                state.tertiaryAccentColor
        ) {
            CuratedPalette.from(
                    state.accentColor,
                    state.secondaryAccentColor,
                    state.tertiaryAccentColor
            )
        }
        // Eased between position ticks and snapped to what can visibly move - see DrawnProgress.
        val animatedProgress = rememberDrawnProgress(state.progress, label = "curatedProgress")
        // Read the animation only in Canvas draw phases. This avoids recomposing album art,
        // typography and layout on every animation frame on the watch.
        val progress = remember(animatedProgress) {
            { animatedProgress.value }
        }

        PlayerBackgroundTreatment(state)

        when (layout) {
            CuratedLayout.VINYL -> VinylComposition(state, listener, palette, progress, screen)
            CuratedLayout.POSTER -> PosterComposition(state, listener, progress, screen)
            CuratedLayout.STUDIO -> StudioComposition(state, listener, palette, progress, screen)
            CuratedLayout.HALO -> HaloComposition(state, listener, palette, progress, screen)
            CuratedLayout.AURORA -> AuroraComposition(state, listener, palette, progress, screen)
            CuratedLayout.ECLIPSE -> EclipseComposition(state, listener, palette, progress, screen)
            CuratedLayout.SPECTRUM -> SpectrumComposition(state, listener, palette, progress, screen)
            CuratedLayout.MATERIAL -> MaterialComposition(state, listener, progress, screen)
            CuratedLayout.IMMERSIVE -> ImmersiveComposition(state, listener, screen)
            CuratedLayout.DEPTH -> DepthComposition(state, listener, palette, progress, screen)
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

private data class CuratedPalette(
        val primary: Color,
        val secondary: Color,
        val tertiary: Color,
        val deep: Color,
        val surface: Color
) {
    companion object {
        fun from(primary: Int, secondary: Int, tertiary: Int): CuratedPalette {
            val resolvedSecondary = if (secondary == primary) {
                // Missing swatches become lightness variants of the real album accent. Never
                // invent a complementary hue: that made a blue cover look red or a green one
                // purple when the extractor returned only one usable colour.
                tunedFaceColor(primary, .46f, .64f)
            } else {
                tunedFaceColor(secondary, .58f, .70f)
            }
            val resolvedTertiary = if (tertiary == primary || tertiary == resolvedSecondary) {
                tunedFaceColor(primary, .76f, .56f)
            } else {
                tunedFaceColor(tertiary, .62f, .72f)
            }
            return CuratedPalette(
                    primary = Color(tunedFaceColor(primary, .62f, .74f)),
                    secondary = Color(resolvedSecondary),
                    tertiary = Color(resolvedTertiary),
                    deep = Color(tunedFaceColor(primary, .075f, .48f)),
                    surface = Color(tunedFaceColor(resolvedSecondary, .16f, .42f))
            )
        }
    }
}

private fun tunedFaceColor(color: Int, lightness: Float, saturation: Float): Int =
        PaletteTransforms.tunedFaceColor(color, lightness, saturation)

@Composable
private fun BoxScope.VinylComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    if (state.showTitle || state.showArtist) {
        VinylMetadata(state, screen)
    }
    val disc = screen * FaceGeometry.CuratedText.VINYL_DISC_FRACTION
    InteractiveFocus(
            state, listener, CircleShape,
            modifier = Modifier.align(Alignment.Center).size(disc)
    ) {
        Canvas(Modifier.fillMaxSize()) {
            val edge = 3.dp.toPx()
            drawCircle(
                    brush = Brush.radialGradient(
                            0f to p.deep,
                            .34f to Color(0xFF18191C),
                            .74f to Color(0xFF08090B),
                            1f to Color.Black
                    )
            )
            repeat(11) { index ->
                drawCircle(
                        Color.White.copy(alpha = if (index % 3 == 0) .075f else .035f),
                        radius = size.minDimension * (.18f + index * .028f),
                        style = Stroke(if (index % 3 == 0) .75.dp.toPx() else .45.dp.toPx())
                )
            }
            drawArc(
                    Color.White.copy(alpha = .12f),
                    startAngle = 206f,
                    sweepAngle = 76f,
                    useCenter = false,
                    topLeft = Offset(size.width * .09f, size.height * .09f),
                    size = Size(size.width * .82f, size.height * .82f),
                    style = Stroke(size.minDimension * .075f, cap = StrokeCap.Round)
            )
            if (state.showInternalProgress) {
                drawArc(Color.White.copy(alpha = .16f), -90f, 360f, false,
                        topLeft = Offset(edge, edge), size = Size(size.width - edge * 2, size.height - edge * 2),
                        style = Stroke(edge, cap = StrokeCap.Round))
                drawArc(Color(state.progressColor), -90f, progress() * 360f, false,
                        topLeft = Offset(edge, edge), size = Size(size.width - edge * 2, size.height - edge * 2),
                        style = Stroke(edge, cap = StrokeCap.Round))
            }
        }
        Box(
                Modifier.align(Alignment.Center).size(disc * .38f).clip(CircleShape),
                contentAlignment = Alignment.Center
        ) {
            AlbumArtwork(state, CircleShape, p)
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.Black.copy(alpha = .26f))
                if (state.showControls) markShade(size.minDimension / 2f)
                drawCircle(Color.White.copy(alpha = .22f), style = Stroke(.7.dp.toPx()))
                drawCircle(Color.Black.copy(alpha = .72f), radius = size.minDimension * .07f)
            }
        }
        PlayPauseGlyph(state, Color.White, screen * .078f)
    }
    TrackFooter(state, y = screen * FaceGeometry.CuratedText.VINYL_TIME_OFFSET,
            screen = screen, width = screen * .68f,
            subjectBottom = .5f + FaceGeometry.CuratedText.VINYL_DISC_FRACTION / 2f)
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
                            fontFamily = state.artistFont,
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

/**
 * Depth: the cover is the whole screen, layered rather than framed.
 *
 * The face has no controls of its own - not even the transport row every other layout keeps -
 * because the point is that nothing competes with the artwork. Depth comes from *static* optical
 * cues stacked over the cover: two off-axis album-coloured hazes at different radii, a vignette
 * that lets the edges recede, and a floor gradient the text sits on. Each layer is anchored to a
 * different part of the frame, so they read as separate planes at different distances.
 *
 * An earlier revision produced that separation with a slow parallax drift instead. It was dropped
 * deliberately: continuous motion on the one screen a user glances at all day is a distraction
 * rather than a feature, and the rest of the collection is still except for Spectrum's per-track
 * bars. Keeping the layers and losing the movement keeps the composition and the calm.
 */
@Composable
private fun BoxScope.DepthComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    InteractiveFocus(
            state = state,
            listener = listener,
            shape = RoundedCornerShape(0.dp),
            modifier = Modifier.fillMaxSize(),
            // No press-squeeze: scaling the entire screen on every tap would fight the drift and
            // announce a "button" where the design insists there is none.
            animateHero = false,
            showCoreInteraction = false
    ) {
        // The cover, plain and full-bleed. No over-scaling: with nothing moving there is no edge
        // to hide, and cropping further would throw away artwork for no reason.
        FaceCoverImage(
                state = state,
                art = state.albumArt,
                modifier = Modifier.matchParentSize())

        // The two album-coloured hazes, anchored to opposite corners at different radii. Being
        // off-axis (rather than centred) is what stops them reading as one flat wash over the art.
        Canvas(Modifier.matchParentSize()) {
            drawRect(brush = Brush.radialGradient(
                    0f to p.primary.copy(alpha = .30f),
                    .55f to p.secondary.copy(alpha = .16f),
                    1f to Color.Transparent,
                    center = Offset(size.width * .30f, size.height * .28f),
                    radius = size.maxDimension * .78f))
            drawRect(brush = Brush.radialGradient(
                    0f to p.tertiary.copy(alpha = .22f),
                    1f to Color.Transparent,
                    center = Offset(size.width * .78f, size.height * .76f),
                    radius = size.maxDimension * .58f))

            // Vignette: the depth-of-field cue that replaced the parallax. Darkening only the
            // outer third lets the centre of the cover sit forward while the rim falls back,
            // which is the same read the drifting layers used to produce - and it costs one
            // gradient instead of a frame callback. Kept subtle; a heavy vignette looks like a
            // filter applied to the art rather than like space around it.
            drawRect(brush = Brush.radialGradient(
                    0f to Color.Transparent,
                    .62f to Color.Transparent,
                    1f to Color.Black.copy(alpha = .46f),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = size.maxDimension * .62f))
        }

        // Legibility floor for the text block below.
        Canvas(Modifier.matchParentSize()) {
            drawRect(brush = Brush.verticalGradient(
                    0f to Color.Black.copy(alpha = .30f),
                    .38f to Color.Transparent,
                    .62f to Color.Transparent,
                    1f to Color.Black.copy(alpha = .80f)))
        }

        if (state.showTitle || state.showArtist) {
            val insets = state.blockLineInsets(
                    screen,
                    BlockAnchor.BOTTOM,
                    FaceGeometry.CuratedText.DEPTH_BOTTOM_FRACTION,
                    listOf(
                            FaceGeometry.CuratedText.DEPTH_TITLE_LINE_DP.dp,
                            FaceGeometry.CuratedText.DEPTH_ARTIST_ROW_DP.dp),
                    floor = screen * .11f)
            Column(
                    Modifier.align(state.blockPlacement(Alignment.BottomCenter))
                            .padding(horizontal = insets.outer)
                            .padding(vertical = state.blockSafeVerticalInset(screen))
                            .padding(
                                    bottom = state.blockDesignedBottomPadding(
                                            screen * FaceGeometry.CuratedText.DEPTH_BOTTOM_FRACTION),
                                    start = if (state.blockPlacementOverridden) 0.dp
                                            else screen * .11f,
                                    end = if (state.blockPlacementOverridden) 0.dp
                                            else screen * .11f)
                            .fillMaxWidth(),
                    horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
            ) {
                if (state.showTitle) {
                    AdaptiveTitleText(
                            text = state.title,
                            mode = state.titleTextMode,
                            state = state,
                            typography = state.titleTypography,
                            color = titleTextColor(state, Color.White),
                            fontSize = 16.sp,
                            lineHeight = 18.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = state.titleFont,
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(horizontal = insets.extra(0))
                    )
                }
                if (state.showArtist) {
                    Row(
                            modifier = Modifier
                                    .padding(horizontal = insets.extra(1))
                                    .padding(top = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = state.blockArrangement(Arrangement.Center)
                    ) {
                        SourceIconGlyph(state, 13.dp, artistOrStatusColor(state, .78f))
                        ArtistLineText(
                                text = artistOrStatus(state),
                                state = state,
                                color = artistOrStatusColor(state, .78f),
                                fontSize = 12.sp,
                                lineHeight = 14.sp,
                                textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        // Progress as a hairline hugging the very bottom edge, not a ring around the art: an arc
        // would frame the cover, and framing is the one thing this face refuses to do.
        if (state.showInternalProgress) {
            Canvas(
                    Modifier.align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(2.dp)
                            .padding(horizontal = screen * .22f)
            ) {
                val y = size.height / 2f
                drawLine(Color.White.copy(alpha = .18f), Offset(0f, y), Offset(size.width, y),
                        strokeWidth = size.height, cap = StrokeCap.Round)
                val played = size.width * progress()
                if (played > 0f) {
                    drawLine(p.primary.copy(alpha = .92f), Offset(0f, y), Offset(played, y),
                            strokeWidth = size.height, cap = StrokeCap.Round)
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
                .width(screen * FaceGeometry.Poster.LINE_WIDTH), Color(state.progressColor))
    }
    // With no progress line above it the time sits on the floor of the screen instead of
    // floating in the empty band the line used to occupy.
    TrackFooter(state, y = screen * (if (posterProgressShown) FaceGeometry.Poster.TIME_OFFSET_WITH_LINE
            else FaceGeometry.Poster.TIME_OFFSET),
            screen = screen, width = screen * .72f,
            fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp, color = Color.White.copy(alpha = .76f),
            letterSpacing = FaceGeometry.CuratedText.POSTER_TIME_TRACKING_EM.em, fontFamily = state.artistFont)
}

@Composable
private fun BoxScope.StudioComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    if (state.showTitle || state.showArtist) {
        StudioMetadata(state, screen, p)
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
                drawArc(line.played(state.progressColor), -90f, progress() * 360f, false,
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
            letterSpacing = FaceGeometry.CuratedText.STUDIO_TIME_TRACKING_EM.em, fontFamily = state.artistFont)
}

@Composable
private fun BoxScope.HaloComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    if (state.showTitle || state.showArtist) {
        HaloMetadata(state, screen)
    }
    val halo = screen * FaceGeometry.CuratedText.HALO_COVER_FRACTION
    val hasMiniButtons = !state.showDefaultBottomPills
    val haloFieldScale = if (hasMiniButtons) 1.15f else 1.42f
    Box(Modifier.align(Alignment.Center).size(halo * haloFieldScale),
            contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            repeat(3) { index ->
                drawCircle(
                        color = listOf(p.primary, p.secondary, p.tertiary)[index].copy(alpha = .20f - index * .035f),
                        radius = size.minDimension * (.26f + index * .09f),
                        style = Stroke((7 - index * 1.5f).dp.toPx())
                )
            }
        }
        InteractiveFocus(state, listener, CircleShape, Modifier.size(halo)) {
            AlbumArtwork(state, CircleShape, p)
            Canvas(Modifier.fillMaxSize()) {
                val stroke = 4.dp.toPx()
                if (state.showInternalProgress) {
                    drawArc(Color.White.copy(alpha = .18f), -90f, 360f, false,
                            topLeft = Offset(stroke, stroke), size = Size(size.width - stroke * 2, size.height - stroke * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round))
                    drawArc(Color(state.progressColor), -90f, progress() * 360f, false,
                            topLeft = Offset(stroke, stroke), size = Size(size.width - stroke * 2, size.height - stroke * 2),
                            style = Stroke(stroke, cap = StrokeCap.Round))
                }
            }
            if (state.showControls) {
                Canvas(Modifier.fillMaxSize()) { markShade(size.minDimension * .34f) }
                PlayPauseGlyph(state, Color.White, halo * .24f)
            }
        }
    }
    TrackFooter(state, y = screen * FaceGeometry.CuratedText.HALO_TIME_OFFSET,
            screen = screen, width = screen * .68f,
            subjectBottom = .5f + FaceGeometry.CuratedText.HALO_COVER_FRACTION / 2f)
}

@Composable
private fun BoxScope.AuroraComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    val hasMetadata = state.showTitle || state.showArtist
    val hasMiniButtons = !state.showDefaultBottomPills
    val cardWidth = screen * .72f
    val cardHeight = screen * if (hasMetadata) .50f else .34f
    val cardShape = RoundedCornerShape(screen * .075f)
    Canvas(
            Modifier.align(Alignment.Center)
                    .size(cardWidth, cardHeight)
                    .clip(cardShape)
    ) {
        drawRoundRect(
                brush = Brush.linearGradient(
                        listOf(
                                p.deep.copy(alpha = .96f),
                                p.primary.copy(alpha = .52f),
                                p.secondary.copy(alpha = .34f),
                                p.surface.copy(alpha = .96f)
                        ),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                ),
                cornerRadius = CornerRadius(size.minDimension * .16f)
        )
        drawCircle(
                brush = Brush.radialGradient(
                        0f to p.tertiary.copy(alpha = .56f),
                        .42f to p.primary.copy(alpha = .15f),
                        1f to Color.Transparent
                ),
                radius = size.minDimension * .82f,
                center = Offset(size.width * .12f, size.height * .05f)
        )
        val flare = Path().apply {
            moveTo(-size.width * .12f, size.height * .78f)
            cubicTo(
                    size.width * .28f, size.height * .30f,
                    size.width * .64f, size.height * 1.08f,
                    size.width * 1.10f, size.height * .36f
            )
        }
        drawPath(
                flare,
                brush = Brush.linearGradient(listOf(p.tertiary, p.secondary, p.primary)),
                style = Stroke(size.minDimension * .12f, cap = StrokeCap.Round),
                alpha = .26f
        )
        drawRoundRect(
                color = Color.White.copy(alpha = .24f),
                cornerRadius = CornerRadius(size.minDimension * .16f),
                style = Stroke(.8.dp.toPx())
        )
    }
    if (hasMetadata) {
        // Aurora was the one awake face in the collection that called none of the block helpers,
        // so both placement rows were offered here and did visibly nothing beyond re-aligning
        // each line inside a card-width column that never moved. A control that appears inert is
        // worse than one that is absent, so the block is wired like every other face's - and it
        // keeps its authored offsets while the placement still follows the face.
        val insets = state.blockLineInsets(
                screen,
                BlockAnchor.CENTER,
                0f,
                listOf(FaceGeometry.CuratedText.AURORA_ARTIST_ROW_DP.dp, FaceGeometry.CuratedText.AURORA_TITLE_LINE_DP.dp))
            .limitToWidth(screen, cardWidth * FaceGeometry.CuratedText.AURORA_CARD_WIDTH_FRACTION)
        val designed = !state.blockPlacementOverridden
        Column(
                Modifier.align(state.blockPlacement(Alignment.Center))
                        .offset(
                                x = if (designed) cardWidth * -.06f else 0.dp,
                                y = if (designed) {
                                    cardHeight * -.08f + metadataSingleLineOffset(state)
                                } else 0.dp
                        )
                        .padding(horizontal = insets.outer)
                        .padding(vertical = state.blockSafeVerticalInset(screen))
                        .fillMaxWidth(),
                horizontalAlignment = state.blockAlignment(Alignment.Start)
        ) {
            if (state.showArtist) {
                Row(modifier = Modifier.padding(horizontal = insets.extra(0)),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = state.blockArrangement(Arrangement.Start)) {
                    SourceIconGlyph(state, 10.dp, artistOrStatusColor(state, .70f))
                    ArtistLineText(
                            text = artistOrStatus(state).uppercase(),
                            state = state,
                            color = artistOrStatusColor(state, .70f),
                            fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                            lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                            letterSpacing = FaceGeometry.CuratedText.AURORA_ARTIST_TRACKING_EM.em,
                            textAlign = TextAlign.Start
                    )
                }
            }
            if (state.showTitle) {
                AdaptiveTitleText(
                        state.title,
                        mode = state.titleTextMode,
                        state = state,
                        typography = state.titleTypography,
                        color = titleTextColor(state, Color.White),
                        fontSize = 19.sp,
                        lineHeight = 20.sp,
                        fontWeight = FontWeight.Medium,
                        fontFamily = state.titleFont,
                        fontStyle = FontStyle.Italic,
                        textAlign = TextAlign.Start,
                        modifier = Modifier
                                .padding(horizontal = insets.extra(1))
                                .padding(top = if (state.showArtist) 3.dp else 0.dp)
                )
            }
        }
    }
    val button = screen * if (hasMiniButtons) .19f else .22f
    val buttonOffsetX = if (hasMetadata) cardWidth * .29f else 0.dp
    val buttonOffsetY = if (hasMetadata) cardHeight * .30f else 0.dp
    InteractiveFocus(
            state,
            listener,
            CircleShape,
            Modifier.align(Alignment.Center)
                    .offset(x = buttonOffsetX, y = buttonOffsetY)
                    .size(button)
    ) {
        if (state.showControls) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.Black.copy(alpha = .48f))
                drawCircle(
                        brush = Brush.sweepGradient(
                                listOf(p.primary, p.tertiary, p.secondary, p.primary)
                        ),
                        style = Stroke(2.dp.toPx())
                )
                drawCircle(Color.White.copy(alpha = .10f), radius = size.minDimension * .38f)
            }
            PlayPauseGlyph(state, Color.White, button * .34f)
        }
    }
    if (state.showInternalProgress) {
        val progressOffsetX = if (hasMetadata) cardWidth * -.15f else 0.dp
        val progressOffsetY = if (hasMetadata) cardHeight * .31f else cardHeight * .26f
        LinearProgress(
                progress,
                Modifier.offset(x = progressOffsetX, y = progressOffsetY)
                        .width(if (hasMetadata) cardWidth * .43f else cardWidth * .56f),
                Color(state.progressColor)
        )
    }
    TrackFooter(state, y = screen * FaceGeometry.CuratedText.AURORA_TIME_OFFSET,
            screen = screen, width = screen * .60f,
            subjectBottom = FaceGeometry.CuratedText.AURORA_CARD_BOTTOM)
}

@Composable
private fun BoxScope.EclipseComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    if (state.showInternalProgress) {
        Canvas(Modifier.fillMaxSize()) {
            val stroke = 3.dp.toPx()
            val inset = size.minDimension * .075f
            drawArc(p.primary.copy(alpha = .20f), 145f, 250f, false,
                    topLeft = Offset(inset, inset), size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round))
            drawArc(Color(state.progressColor), 145f, progress() * 250f, false,
                    topLeft = Offset(inset, inset), size = Size(size.width - inset * 2, size.height - inset * 2),
                    style = Stroke(stroke, cap = StrokeCap.Round))
        }
    }
    if (state.showTitle || state.showArtist) {
        EclipseMetadata(state, screen)
    }
    val core = screen * FaceGeometry.CuratedText.ECLIPSE_CORE_FRACTION
    InteractiveFocus(state, listener, CircleShape,
            Modifier.align(Alignment.Center).size(core)) {
        if (state.showControls) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(Color.Black)
                drawCircle(
                        brush = Brush.sweepGradient(
                                listOf(p.primary, p.secondary, p.tertiary, p.primary)
                        ),
                        style = Stroke(2.dp.toPx())
                )
                drawCircle(p.surface.copy(alpha = .42f), radius = size.minDimension * .36f)
            }
            PlayPauseGlyph(state, Color.White, core * .35f)
        }
    }
    TrackFooter(state, y = screen * FaceGeometry.CuratedText.ECLIPSE_TIME_OFFSET,
            screen = screen, width = screen * .61f,
            subjectBottom = .5f + FaceGeometry.CuratedText.ECLIPSE_CORE_FRACTION / 2f)
}

@Composable
private fun BoxScope.SpectrumComposition(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, p: CuratedPalette,
        progress: () -> Float, screen: Dp
) {
    if (state.showTitle || state.showArtist) {
        SpectrumHeader(state, screen, showArtist = true)
    }
    val groupWidth = screen * .80f
    val playSize = 48.dp
    val groupGap = 8.dp
    val field = maxOf(72.dp, groupWidth - playSize - groupGap)
    val fieldHeight = screen * .34f
    val groupY = if (state.showTitle || state.showArtist) screen * .05f else 0.dp
    val playX = -groupWidth / 2f + playSize / 2f
    val fieldX = groupWidth / 2f - field / 2f
    val trackSeed = remember(state.title, state.artist, state.durationMs) {
        spectrumTrackSeed(state.title, state.artist, state.durationMs)
    }
    // This state is intentionally consumed only by the Canvas draw block. Frame updates
    // invalidate that draw layer without recomposing artwork, text or the interaction tree.
    val animationPhase = remember(trackSeed) { mutableFloatStateOf(0f) }
    val moves = state.playing && WatchMotion.faceDecoration
    LaunchedEffect(moves, trackSeed) {
        if (!moves) return@LaunchedEffect
        var previousFrame = withFrameNanos { it }
        while (true) {
            previousFrame = withFrameNanos { frameTime ->
                val elapsedSeconds = ((frameTime - previousFrame).coerceAtLeast(0L) / 1_000_000_000f)
                        .coerceAtMost(.05f)
                animationPhase.floatValue = (animationPhase.floatValue + elapsedSeconds) % 120f
                frameTime
            }
        }
    }

    InteractiveFocus(
            state, listener, CircleShape,
            Modifier.align(Alignment.Center)
                    .offset(x = playX, y = groupY)
                    .size(playSize),
    ) {
        if (state.showControls) {
            Canvas(Modifier.fillMaxSize()) {
                drawCircle(p.surface.copy(alpha = .28f))
                drawCircle(Color.White.copy(alpha = .30f), style = Stroke(1.dp.toPx()))
            }
            PlayPauseGlyph(state, Color.White, 19.dp)
        }
    }

    InteractiveFocus(state, listener, RoundedCornerShape(30.dp),
            Modifier.align(Alignment.Center)
                    .offset(x = fieldX, y = groupY)
                    .size(field, fieldHeight),
            animateHero = false,
            onSurfaceTap = if (state.seekable && state.durationMs > 0L) {
                { fraction -> listener.onSeek(fraction) }
            } else null,
            surfaceProgress = state.progress.coerceIn(0f, 1f),
            showCoreInteraction = false) {
        Canvas(Modifier.fillMaxSize()) {
            val bars = 15
            val barWidth = size.width / (bars * 1.72f)
            val gap = (size.width - bars * barWidth) / (bars - 1)
            val activeColor = Color(state.progressColor)
            // Do not observe the progress animation when its visual encoding is disabled. Seek
            // semantics still receive state.progress above, while this draw layer only animates
            // the neutral audio field.
            val fraction = if (state.showInternalProgress) progress() else -1f
            val phaseSeconds = animationPhase.floatValue
            repeat(bars) { index ->
                val barProgress = index / (bars - 1f)
                val wave = spectrumBarHeight(trackSeed, index, phaseSeconds)
                val height = size.height * wave
                val topLeft = Offset(index * (barWidth + gap), (size.height - height) / 2f)
                if (state.showInternalProgress && barProgress <= fraction) {
                    drawRoundRect(
                            color = activeColor,
                            topLeft = topLeft,
                            size = Size(barWidth, height),
                            cornerRadius = CornerRadius(barWidth / 2f),
                            alpha = .92f
                    )
                } else {
                    drawRoundRect(
                            color = Color.White.copy(alpha = .16f),
                            topLeft = topLeft,
                            size = Size(barWidth, height),
                            cornerRadius = CornerRadius(barWidth / 2f)
                    )
                }
            }
        }
    }
    TrackFooter(state, y = screen * FaceGeometry.CuratedText.SPECTRUM_TIME_OFFSET,
            screen = screen, width = screen * .64f,
            subjectBottom = FaceGeometry.CuratedText.SPECTRUM_FIELD_BOTTOM)
}

@Composable
private fun BoxScope.SpectrumHeader(
        state: NowPlayingFaceState,
        screen: Dp,
        showArtist: Boolean
) {
    val insets = state.blockLineInsets(
            screen,
            BlockAnchor.TOP,
            FaceGeometry.CuratedText.SPECTRUM_TOP_FRACTION,
            listOf(FaceGeometry.CuratedText.SPECTRUM_TITLE_LINE_DP.dp, FaceGeometry.CuratedText.SPECTRUM_ARTIST_ROW_DP.dp))
            .limitToWidth(screen, screen * FaceGeometry.CuratedText.SPECTRUM_WIDTH_FRACTION)
    Column(
            Modifier.align(state.blockPlacement(Alignment.TopCenter))
                    .padding(horizontal = insets.outer)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    .padding(top = state.blockDesignedTopPadding(
                            screen * FaceGeometry.CuratedText.SPECTRUM_TOP_FRACTION + metadataSingleLineOffset(state)))
                    .fillMaxWidth(),
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        if (state.showTitle) {
            AdaptiveTitleText(state.title.uppercase(), mode = state.titleTextMode,
                    state = state,
                    typography = state.titleTypography,
                    color = titleTextColor(state, Color.White.copy(alpha = .92f)),
                    fontSize = 12.sp, lineHeight = 14.sp,
                    letterSpacing = 1.1.sp, fontWeight = FontWeight.Bold,
                    fontFamily = state.titleFont, textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = insets.extra(0)))
        }
        if (showArtist && state.showArtist) {
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = 2.dp)) {
                SourceIconGlyph(state, 11.dp, Color(state.artistColor).copy(alpha = .78f))
                ArtistLineText(artistOrStatus(state), state,
                        color = Color(state.artistColor).copy(alpha = .78f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.SPECTRUM_ARTIST_TRACKING_EM.em)
            }
        }
    }
}

/** A soft shade under the white play mark, which a pale cover would swallow. */
private fun DrawScope.markShade(radius: Float) = drawCircle(
        Brush.radialGradient(
                0f to Color.Black.copy(alpha = .46f), .45f to Color.Black.copy(alpha = .42f),
                1f to Color.Transparent, radius = radius),
        radius = radius)

/** The text Vinyl, Halo and Eclipse hang over the middle, as large and as high as it has room for. */
private class HungText(
        /** The state with the sizes to write the text in. */
        val state: NowPlayingFaceState,
        /** The most lines of the title, or null where the user has moved the text. */
        val titleLines: Int?,
        val wrapped: MutableIntState,
        val top: Float,
        val insets: BlockLineInsets
)

@Composable
private fun rememberHungText(
        state: NowPlayingFaceState, screen: Dp, designedTop: Float, subject: Float,
        titleLineDp: Float, artistRowDp: Float, widthFraction: Float, artistFirst: Boolean = false,
        reach: Float = FaceGeometry.CuratedText.HUNG_REACH
): HungText {
    val moved = state.blockPlacementOverridden
    val room = TitleBand.hung(designedTop, subject, state.showClock)
    val titleDp = if (state.showTitle) titleLineDp else 0f
    val artistDp = if (state.showArtist) artistRowDp else 0f
    val text = if (moved) state else state.withTextFit(TitleBand.fitScale(
            room.bandDp(screen.value), titleDp, state.titleTypography.scale,
            artistDp, state.artistTypography.scale))
    val titleLines = if (moved) null else TitleBand.lineCeiling(
            room.bandDp(screen.value), titleLineDp, text.titleTypography.scale,
            artistDp, text.artistTypography.scale)
    val wrapped = rememberWrappedTitleLines(text)
    val lines = minOf(wrapped.intValue, titleLines ?: wrapped.intValue)
    val title = titleDp * text.titleTypography.scale * lines
    val artist = artistDp * text.artistTypography.scale
    val top = if (moved) designedTop else room.top(
            title + artist + metadataSingleLineOffset(state).value, screen.value)
    val insets = if (moved) {
        state.blockLineInsets(screen, BlockAnchor.TOP, top,
                if (artistFirst) listOf(artist.dp, title.dp) else listOf(title.dp, artist.dp))
                .limitToWidth(screen, screen * widthFraction)
    } else {
        // Both lines have the width the glass leaves at their own height.
        fun inset(above: Float, line: Float): Dp = screen * (.5f - minOf(widthFraction,
                TitleBand.widthWithin(reach, top + above / screen.value, line / screen.value)) / 2f)
        val titleInset = inset(if (artistFirst) artist else 0f, title / lines)
        val artistInset = inset(if (artistFirst) 0f else title, artist)
        val outer = minOf(titleInset, artistInset)
        BlockLineInsets(outer, if (artistFirst) listOf(artistInset - outer, titleInset - outer)
                else listOf(titleInset - outer, artistInset - outer))
    }
    return HungText(text, titleLines, wrapped, top, insets)
}

@Composable
private fun BoxScope.VinylMetadata(state: NowPlayingFaceState, screen: Dp) {
    val hung = rememberHungText(
            state, screen, FaceGeometry.CuratedText.VINYL_TOP_FRACTION,
            FaceGeometry.CuratedText.VINYL_DISC_FRACTION,
            FaceGeometry.CuratedText.VINYL_TITLE_ROW_DP,
            FaceGeometry.CuratedText.VINYL_ARTIST_ROW_DP,
            FaceGeometry.CuratedText.VINYL_WIDTH_FRACTION, artistFirst = true)
    val text = hung.state
    val insets = hung.insets
    Column(
            Modifier.align(state.blockPlacement(Alignment.TopCenter))
                    .padding(horizontal = insets.outer)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    .padding(top = state.blockDesignedTopPadding(
                            screen * hung.top + metadataSingleLineOffset(state)))
                    .fillMaxWidth(),
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        if (state.showArtist) {
            Row(modifier = Modifier.padding(horizontal = insets.extra(0)),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center)) {
                SourceIconGlyph(text, 10.dp, artistOrStatusColor(state, .58f))
                ArtistLineText(
                        text = artistOrStatus(state).uppercase(),
                        state = text,
                        color = artistOrStatusColor(state, .58f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.VINYL_ARTIST_TRACKING_EM.em,
                        textAlign = TextAlign.Center
                )
            }
        }
        if (state.showTitle) {
            AdaptiveTitleText(
                    state.title.uppercase(),
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    maxLines = hung.titleLines,
                    onLineCount = { if (it > hung.wrapped.intValue) hung.wrapped.intValue = it },
                    color = titleTextColor(state, Color.White),
                    fontSize = FaceGeometry.CuratedText.VINYL_TITLE_SP.sp,
                    lineHeight = FaceGeometry.CuratedText.VINYL_TITLE_LINE_SP.sp,
                    letterSpacing = 1.15.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                            .padding(horizontal = insets.extra(1))
                            .padding(top = if (state.showArtist) 2.dp else 0.dp)
            )
        }
    }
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
private fun BoxScope.StudioMetadata(state: NowPlayingFaceState, screen: Dp, p: CuratedPalette) {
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

@Composable
private fun BoxScope.HaloMetadata(state: NowPlayingFaceState, screen: Dp) {
    val hung = rememberHungText(
            state, screen, FaceGeometry.CuratedText.HALO_TOP_FRACTION,
            FaceGeometry.CuratedText.HALO_COVER_FRACTION,
            FaceGeometry.CuratedText.HALO_TITLE_LINE_DP,
            FaceGeometry.CuratedText.HALO_ARTIST_ROW_DP,
            FaceGeometry.CuratedText.HALO_WIDTH_FRACTION)
    val text = hung.state
    val insets = hung.insets
    Column(
            Modifier.align(state.blockPlacement(Alignment.TopCenter))
                    .padding(horizontal = insets.outer)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    .padding(top = state.blockDesignedTopPadding(
                            screen * hung.top + metadataSingleLineOffset(state)))
                    .fillMaxWidth(),
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        if (state.showTitle) {
            AdaptiveTitleText(
                    state.title,
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    maxLines = hung.titleLines,
                    onLineCount = { if (it > hung.wrapped.intValue) hung.wrapped.intValue = it },
                    color = titleTextColor(state, Color.White.copy(alpha = .94f)),
                    fontSize = 14.sp,
                    lineHeight = 16.sp,
                    letterSpacing = .75.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = insets.extra(0))
            )
        }
        if (state.showArtist) {
            // The tonal pill wraps the icon too, so the glyph reads as part of the same chip
            // rather than floating loose beside it.
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = if (state.showTitle) 3.dp else 0.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(Color.White.copy(alpha = .09f))
                            .padding(horizontal = 8.dp, vertical = 2.dp)) {
                SourceIconGlyph(text, 10.dp, artistOrStatusColor(state, .70f))
                ArtistLineText(
                        text = artistOrStatus(state),
                        state = text,
                        color = artistOrStatusColor(state, .70f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.HALO_ARTIST_TRACKING_EM.em,
                        textAlign = TextAlign.Center
                )
            }
        }
    }
}

@Composable
private fun BoxScope.EclipseMetadata(state: NowPlayingFaceState, screen: Dp) {
    val hung = rememberHungText(
            state, screen, FaceGeometry.CuratedText.ECLIPSE_TOP_FRACTION,
            FaceGeometry.CuratedText.ECLIPSE_CORE_FRACTION,
            FaceGeometry.CuratedText.ECLIPSE_TITLE_LINE_DP,
            FaceGeometry.CuratedText.ECLIPSE_ARTIST_ROW_DP,
            FaceGeometry.CuratedText.ECLIPSE_WIDTH_FRACTION,
            reach = if (state.showInternalProgress) FaceGeometry.CuratedText.ECLIPSE_ARC_REACH
                    else FaceGeometry.CuratedText.HUNG_REACH)
    val text = hung.state
    val insets = hung.insets
    Column(
            Modifier.align(state.blockPlacement(Alignment.TopCenter))
                    .padding(horizontal = insets.outer)
                    .padding(vertical = state.blockSafeVerticalInset(screen))
                    .padding(top = state.blockDesignedTopPadding(
                            screen * hung.top + metadataSingleLineOffset(state)))
                    .fillMaxWidth(),
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        if (state.showTitle) {
            AdaptiveTitleText(
                    state.title.uppercase(),
                    mode = state.titleTextMode,
                    state = text,
                    typography = text.titleTypography,
                    maxLines = hung.titleLines,
                    onLineCount = { if (it > hung.wrapped.intValue) hung.wrapped.intValue = it },
                    color = titleTextColor(state, Color.White.copy(alpha = .88f)),
                    fontSize = 14.sp,
                    lineHeight = FaceGeometry.CuratedText.ECLIPSE_TITLE_LINE_DP.sp,
                    letterSpacing = 2.sp,
                    fontWeight = FontWeight.Light,
                    fontFamily = state.titleFont,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(horizontal = insets.extra(0))
            )
        }
        if (state.showArtist) {
            Row(verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = state.blockArrangement(Arrangement.Center),
                    modifier = Modifier.padding(horizontal = insets.extra(1))
                            .padding(top = if (state.showTitle) 3.dp else 0.dp)) {
                SourceIconGlyph(text, 10.dp, artistOrStatusColor(state, .48f))
                ArtistLineText(
                        text = artistOrStatus(state).uppercase(),
                        state = text,
                        color = artistOrStatusColor(state, .48f),
                        fontSize = FaceGeometry.CuratedText.CAPTION_SP.sp,
                        lineHeight = FaceGeometry.CuratedText.CAPTION_LINE_SP.sp,
                        letterSpacing = FaceGeometry.CuratedText.ECLIPSE_ARTIST_TRACKING_EM.em,
                        fontWeight = FontWeight.Light,
                        textAlign = TextAlign.Center
                )
            }
        }
    }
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
        fontSize: androidx.compose.ui.unit.TextUnit = FaceGeometry.CuratedText.FOOTER_TIME_SP.sp,
        color: Color = Color.White,
        letterSpacing: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified,
        fontFamily: androidx.compose.ui.text.font.FontFamily = GoogleSansFamily,
        /** Where what the face draws in the middle ends, if the time can be lifted onto it. */
        subjectBottom: Float = 0f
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
    val place = Modifier.align(Alignment.Center).offset(y = screen * offset)
    // Over the row of mini buttons the time lies on the disc or the cover, across its progress ring.
    val liesOnSubject = TitleBand.timeLiesOn(
            subjectBottom, offset, fontSize.value * state.trackTimeTypography.scale, screen.value)
    TrackTimeText(
            text = faceTrackTime(state, TrackTimeFormat.Count.ELAPSED_WITH_LENGTH),
            state = state,
            color = color, fontSize = fontSize, lineHeight = fontSize, fontFamily = fontFamily,
            letterSpacing = letterSpacing,
            modifier = if (!liesOnSubject) place.width(width) else {
                place.clip(CircleShape).background(Color.Black.copy(alpha = .66f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
            },
            textAlign = TextAlign.Center, maxLines = 1
    )
}

@Composable
private fun BoxScope.LinearProgress(
        progress: () -> Float, modifier: Modifier, activeColor: Color
) {
    val line = rememberCoverLine()
    Canvas(Modifier.align(Alignment.Center).then(modifier).height(4.dp).then(line.modifier)) {
        drawRoundRect(line.toCome(.17f), cornerRadius = CornerRadius(size.height / 2f))
        val fraction = progress()
        if (fraction > 0f) {
            drawRoundRect(color = line.ink(activeColor, CoverInk.Size.LARGE),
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
        onSurfaceTap: ((Float) -> Unit)? = null,
        surfaceProgress: Float? = null,
        showCoreInteraction: Boolean = true,
        content: @Composable androidx.compose.foundation.layout.BoxScope.() -> Unit
) {
    var pressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(if (pressed) .95f else 1f, label = "curatedPress")
    val actionDescription = stringResource(
            if (state.playing) R.string.action_name_pause else R.string.action_name_play
    )
    val seekDescription = stringResource(R.string.action_name_seek)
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
        if (onSurfaceTap != null) {
            Box(
                    Modifier.fillMaxSize()
                            .pointerInput(listener, onSurfaceTap) {
                                detectTapGestures(onTap = { point ->
                                    if (size.width > 0) {
                                        onSurfaceTap(spectrumSeekFraction(point.x, size.width.toFloat()))
                                    }
                                })
                            }
                            .semantics {
                                contentDescription = seekDescription
                                progressBarRangeInfo = ProgressBarRangeInfo(
                                        surfaceProgress?.coerceIn(0f, 1f) ?: 0f,
                                        0f..1f
                                )
                                setProgress { target ->
                                    onSurfaceTap(target.coerceIn(0f, 1f))
                                    true
                                }
                            }
            )
        }
        // Only the adjustable core captures taps. The host's full-screen Compose bridge
        // observes swipes over both this core and the visual surface around it.
        if (showCoreInteraction) Box(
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

/** Renders a composition-owned mini cover using the resolved flags from PlayerBackgroundStyle.
 * Hidden/Eclipse fall back to the palette gradient; monochrome and blurred treatments mirror the
 * shared host artwork pipeline. */
@Composable
private fun AlbumArtwork(state: NowPlayingFaceState, shape: Shape, p: CuratedPalette) {
    Box(Modifier.fillMaxSize().clip(shape), contentAlignment = Alignment.Center) {
        FaceCoverImage(
                state = state,
                art = state.albumArt.takeUnless { state.albumArtHidden },
                modifier = Modifier.fillMaxSize()
        ) {
            Canvas(Modifier.fillMaxSize()) {
                drawRect(brush = Brush.linearGradient(listOf(p.primary, p.secondary, p.tertiary)))
            }
        }
    }
}

@Composable
internal fun artistOrStatus(state: NowPlayingFaceState): String =
        if (state.playing) state.artist else stringResource(R.string.playback_stopped)

/** Album tint belongs to real metadata; operational stopped/status copy remains neutral white. */
internal fun artistOrStatusColor(state: NowPlayingFaceState, alpha: Float): Color =
        (if (state.playing) Color(state.artistColor) else Color.White).copy(alpha = alpha)

/** Keeps either remaining metadata line centred in the vertical slot previously shared by two
 * lines. With both lines hidden, the face-specific hero moves to the geometric centre instead. */
private fun metadataSingleLineOffset(state: NowPlayingFaceState): Dp =
        if (state.showTitle.xor(state.showArtist)) 5.dp else 0.dp

/** Pure mapping shared with unit tests; clamping also protects accessibility/synthetic pointer
 * events that can report a coordinate just outside the laid-out timeline. */
internal fun spectrumSeekFraction(x: Float, width: Float): Float =
        if (width <= 0f) 0f else (x / width).coerceIn(0f, 1f)

/** Stable per-track seed: bars change with the media item, but never flicker because of a
 * recomposition or a progress update. */
internal fun spectrumTrackSeed(title: String, artist: String, durationMs: Long): Int {
    var result = 17
    result = 31 * result + title.hashCode()
    result = 31 * result + artist.hashCode()
    result = 31 * result + (durationMs xor (durationMs ushr 32)).toInt()
    return result
}

/** Pseudo-random bar envelope. [phaseSeconds] animates smoothly while playback is active; the
 * three independent hashes give every bar its own resting height, phase and speed. */
internal fun spectrumBarHeight(seed: Int, index: Int, phaseSeconds: Float): Float {
    val rest = spectrumUnitHash(seed, index, 0x2C1B3C6D)
    val offset = spectrumUnitHash(seed, index, 0x6A09E667) * (Math.PI * 2.0).toFloat()
    val speed = .75f + spectrumUnitHash(seed, index, 0x3C6EF372) * 1.35f
    val pulse = .5f + .5f * sin((offset + phaseSeconds * speed).toDouble()).toFloat()
    return (.20f + rest * .20f + pulse * (.42f + (1f - rest) * .16f)).coerceIn(.20f, .94f)
}

private fun spectrumUnitHash(seed: Int, index: Int, salt: Int): Float {
    var value = seed xor salt xor (index * 0x45D9F3B)
    value = (value xor (value ushr 16)) * 0x45D9F3B
    value = (value xor (value ushr 16)) * 0x45D9F3B
    value = value xor (value ushr 16)
    return (value ushr 8) / 16_777_215f
}

/** What plays and pauses over the Up Next of the always-on screen, which keeps its distance to it. */
private fun ambientPlay(state: NowPlayingFaceState, layout: CuratedLayout): AmbientGeometry.Play = when {
    !state.ambientShowTransport -> AmbientGeometry.Play.NONE
    layout == CuratedLayout.MATERIAL -> AmbientGeometry.Play.RING
    layout in setOf(CuratedLayout.POSTER, CuratedLayout.STUDIO, CuratedLayout.ECLIPSE,
            CuratedLayout.IMMERSIVE, CuratedLayout.DEPTH) -> AmbientGeometry.Play.NONE
    else -> AmbientGeometry.Play.CIRCLE
}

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
            // Non-AMOLED layouts leave the host's optional ambient artwork visible. Eclipse is
            // deliberately the exception: its identity is a true-black, low-emission canvas.
            if (layout == CuratedLayout.ECLIPSE) drawRect(Color.Black)
            if (layout != CuratedLayout.MATERIAL) {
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
                if (state.ambientShowTransport &&
                        layout !in setOf(
                                CuratedLayout.ECLIPSE,
                                CuratedLayout.POSTER,
                                CuratedLayout.STUDIO,
                                CuratedLayout.IMMERSIVE,
                                // Depth's awake screen has no circular element at all; drawing one
                                // only in ambient would introduce a control that does not exist.
                                CuratedLayout.DEPTH
                        )) {
                    drawCircle(tint.copy(alpha = .42f * intensity),
                            radius = size.minDimension * AmbientGeometry.CENTRE_RADIUS_FRACTION,
                            style = Stroke(1.5.dp.toPx()))
                }
            }
        }
        if (state.ambientShowTrackInfo && (state.showTitle || state.showArtist)) {
            // Immersive and Eclipse (AMOLED) share Poster/Studio's centred two-line AOD metadata
            // so every full-art/true-black layout reads consistently in ambient.
            val centredMetadata = layout in setOf(
                    CuratedLayout.POSTER,
                    CuratedLayout.STUDIO,
                    CuratedLayout.ECLIPSE,
                    CuratedLayout.IMMERSIVE,
                    CuratedLayout.DEPTH
            )
            // Intersect the designed width with the chord instead of subtracting the chord from
            // an already narrow column. Depth retains its existing ambient geometry.
            val textTop = AmbientGeometry.topTextDp(screen.value,
                    aboveRing = layout == CuratedLayout.MATERIAL && state.ambientShowTransport).dp
            val ambientInset = state.blockSafeSideInset(
                    screen,
                    designedTop = if (centredMetadata) AMBIENT_CENTRED_TOP_FRACTION else textTop / screen,
                    designedHeight = AMBIENT_BLOCK_HEIGHT_FRACTION)
            val metadataModifier = if (layout != CuratedLayout.DEPTH) {
                val designedWidth = screen * if (centredMetadata) {
                    FaceGeometry.CuratedText.ambientCentredWidth(
                            insideRing = showsRing && !state.blockPlacementOverridden)
                } else {
                    FaceGeometry.CuratedText.AMBIENT_TOP_WIDTH_FRACTION
                }
                val side = (screen - textColumnWidth(screen, designedWidth, ambientInset)) / 2
                Modifier.align(state.blockPlacement(
                                if (centredMetadata) Alignment.Center else Alignment.TopCenter))
                        .then(if (centredMetadata && state.textBlockPosition == TextBlockPosition.FOLLOW) {
                            Modifier.aboveAmbientChrome(screen, state, pillTop)
                        } else Modifier)
                        .fillMaxWidth()
                        .padding(horizontal = side)
                        .padding(vertical = state.blockSafeVerticalInset(screen))
                        .padding(top = if (centredMetadata) 0.dp else state.blockDesignedTopPadding(textTop))
            } else {
                // Depth is intentionally excluded from this correction.
                Modifier.align(state.blockPlacement(Alignment.Center))
                        .padding(horizontal = ambientInset)
                        .padding(vertical = state.blockSafeVerticalInset(screen))
                        .width((screen * .72f - ambientInset * 2)
                                .coerceAtLeast(MIN_TEXT_COLUMN))
            }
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
        if (state.ambientShowTransport) {
            if (layout == CuratedLayout.MATERIAL) {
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
            } else if (layout !in setOf(
                            CuratedLayout.POSTER,
                            CuratedLayout.STUDIO,
                            // Eclipse (true-black AMOLED) and Immersive keep their ambient screen
                            // free of a centre play/pause: a mark that stands there for hours
                            // clutters the one thing they are for.
                            CuratedLayout.ECLIPSE,
                            CuratedLayout.IMMERSIVE,
                            // Its two lines are in the middle.
                            CuratedLayout.DEPTH
                    )) {
                // As large as the circle around the mark, which is what the finger aims at.
                Box(Modifier.align(Alignment.Center)
                        .ambientControl(AmbientControl.PlayPause)
                        .size(screen * AmbientGeometry.CENTRE_RADIUS_FRACTION * 2f),
                        contentAlignment = Alignment.Center) {
                    Icon(painterResource(if (state.playing) commonR.drawable.action_pause else commonR.drawable.action_play),
                            null, tint = tint.copy(alpha = .66f * intensity), modifier = Modifier.size(screen * .09f))
                }
                AmbientSideIcon(AmbientControl.Previous, state.leftActionIcon,
                        commonR.drawable.action_skip_prev, screen, -1, tint.copy(alpha = .5f * intensity))
                AmbientSideIcon(AmbientControl.Next, state.rightActionIcon,
                        commonR.drawable.action_skip_next, screen, 1, tint.copy(alpha = .5f * intensity))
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

/** Previous or next beside the mark in the middle, inside the ring. */
@Composable
private fun BoxScope.AmbientSideIcon(
        control: AmbientControl, own: ImageBitmap?, fallback: Int, screen: Dp, side: Int, tint: Color
) {
    val place = Modifier.align(Alignment.Center)
            .offset(x = screen * AmbientGeometry.CENTRE_SIDE_FRACTION * side)
            .ambientControl(control)
            .size(screen * AmbientGeometry.CENTRE_SIDE_ICON_FRACTION)
    if (own != null) Icon(own, null, place, tint) else Icon(painterResource(fallback), null, place, tint)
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

                // This ring is the Material center control's defining outline, like the contour
                // ring on Expressive, so it remains present independently of the optional extra
                // progress indicators used by the other curated layouts.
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
                drawArc(
                        color = Color(if (sheet == null) ground.ring(state.progressColor) else colors.ring),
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
