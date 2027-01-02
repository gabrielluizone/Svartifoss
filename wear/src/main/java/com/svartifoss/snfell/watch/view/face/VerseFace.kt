package com.svartifoss.snfell.watch.view.face

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.FloatState
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.common.LyricLine
import com.svartifoss.snfell.common.LyricsParser
import com.svartifoss.snfell.common.MusicGlyphs
import com.svartifoss.snfell.common.RoundScreenText
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.watch.view.rememberLineProgress
import com.svartifoss.snfell.watch.view.compose.KaraokeLyricLine
import com.svartifoss.snfell.watch.view.compose.rememberLyricText
import com.svartifoss.snfell.watch.view.compose.svartifossNoteContent
import com.svartifoss.snfell.watch.theme.WatchTheme
import com.svartifoss.snfell.watch.view.compose.FaceClock

/** Alpha of the lines either side of the one being sung. */
private const val NEIGHBOUR_ALPHA = FaceGeometry.Verse.NEIGHBOUR_ALPHA

/** Marker for a timed line with no words - an instrumental break the LRC marks explicitly. Drawn
 *  as the Svartifoss mark like any other note character - see [MusicGlyphs]. */
private val INSTRUMENTAL_MARKER = MusicGlyphs.INSTRUMENTAL_MARKER

/**
 * Vertical band the three lyric lines occupy, as fractions of screen height.
 *
 * It sets how wide the text may be without running into the bezel (a round screen's usable chord
 * collapses fast towards the bottom - see [RoundScreenText]). The block itself stays centred on
 * the display.
 *
 * The band reaches into the former empty strip above the elapsed time. The cost is real and worth
 * stating: a deeper band means a narrower chord, so each line holds fewer characters than it did.
 * Three narrower lines still carry appreciably more of a lyric than two wide ones, which is the
 * trade this is making.
 */
private const val VERSE_BAND_TOP = FaceGeometry.Verse.BAND_TOP
private const val VERSE_BAND_BOTTOM = FaceGeometry.Verse.BAND_BOTTOM
private const val VERSE_HEADER_TOP = FaceGeometry.Verse.HEADER_TOP

/**
 * Where the block's centre sits, as a fraction of screen height. This is deliberately independent
 * of the asymmetric safe-width band: users perceive the title card and current lyric against the
 * centre of the dial, not the centre of that calculation.
 */
private const val VERSE_BAND_CENTER = FaceGeometry.Verse.BAND_CENTER

/**
 * Verse: the song's words on the main screen, three lines at a time.
 *
 * Where the full lyrics screen is something you open and read, this is something you glance at. It
 * shows only the line before, the line now, and the line next - which is as much as a wrist-sized
 * screen can carry without becoming a page - over the same black-and-accent floor the lyrics screen
 * uses, so the two read as one feature on two surfaces.
 *
 * Four things are deliberate:
 *
 *  - **The lyric lines take their typeface from the theme**, through
 *    [NowPlayingFaceState.lyricFont] rather than from anything named here
 *    (MiscPreferences.WEAR_LYRICS_FONT, which follows the track typeface until you set it). This
 *    face was designed around Marcellus - every other face in the collection is sans, and a face
 *    whose entire subject is written language should not look like a dashboard - but that is now a
 *    recommendation the picker can honour, not a fixture: welding it in was what made the one thing
 *    this face is *about* the one thing about it nobody could change. Whatever it resolves to is
 *    scoped to the *words* - the running head, the elapsed time and everything else ordinary go
 *    through the shared text helpers, so the font, colour and typography preferences reach this
 *    face exactly as they reach the others. The face designs its own composition, not its own
 *    settings.
 *  - **The hairline under the current line tracks that line, not the track.** The progress arc and
 *    the mini-button row are both off by default here (this face composes the whole screen edge to
 *    edge, as Chat and Split do), which would otherwise leave a screen with no motion at all
 *    between one line and the next - several seconds of a still image, on a device where stillness
 *    reads as "frozen". Tying it to the current line also answers a question the track-level bar
 *    cannot: how long this line has left.
 *  - **The accent is lifted before use.** A near-black cover yields a near-black accent, and on
 *    this backdrop that renders the current line invisible - taking with it the only thing marking
 *    where the song is. [AdaptiveTextContrast] raises lightness only, so it stays the album's
 *    colour rather than becoming white.
 *  - **A track with no lyric gets a composition, not an error.** That is the common case, not a
 *    failure, so the face falls back to a title card: the track set large in the same serif with
 *    the artist beneath it. A face that can look broken is a face people switch away from.
 */
@Composable
fun VerseFace(state: NowPlayingFaceState, listener: NowPlayingFaceListener) {
    if (state.ambient) {
        VerseAmbient(state)
        return
    }

    val accent = Color(AdaptiveTextContrast.adapt(state.accentColor, BACKDROP_LUMINANCE))

    BoxWithConstraints(Modifier.fillMaxSize()) {
        val screen = maxWidth

        // Shared pipeline, not a backdrop of its own. This face *defaults* to the black backdrop
        // and to wearing the accent floor, but both are ordinary face-scoped choices: someone who
        // wants these words over an Expressive blur can have that, and the floor is a piece any
        // face can wear (see AccentFloorStyle). Painting black here instead is what made the
        // background picker do nothing on this face.
        PlayerBackgroundTreatment(state)

        // With no lyric the band falls back to a title card, which *is* the track's name and
        // artist set large - so the running head above would print both of them a second time.
        // The header is a caption for the words; with no words there is nothing to caption.
        val hasLyrics = state.lyricLines.isNotEmpty()
        val headEnd = remember { mutableFloatStateOf(0f) }
        if (hasLyrics) {
            Header(state, screen, headEnd)
        }

        VerseBand(state = state, accent = accent, screen = screen, headEnd = headEnd)

        ElapsedTime(state, screen)

        FaceClock(
                visible = state.showClock,
                color = Color(state.clockColor),
                fontFamily = state.clockFont,
                typography = state.clockTypography)

        // No central control to hang gestures on, so the whole middle of the screen is the target.
        CenterGestureRegion(listener, touchScale = state.centerTouchScale, size = screen * .52f)
    }
}

/** Artist over title, small and letterspaced, sitting above the words like a running head. */
@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.Header(
        state: NowPlayingFaceState,
        screen: Dp,
        /** Told where this ends, in px, for the reel to keep out of it. */
        headEnd: MutableFloatState,
) {
    val visibility = resolveMetadataVisibility(
            title = state.title,
            artist = state.artist,
            showTitle = state.showTitle,
            showArtist = state.showArtist,
            titleIsStatus = state.titleIsStatus,
            artistIsStatus = state.artistIsStatus)

    val inset = RoundScreenText.sideInsetFor(
            top = FaceGeometry.Verse.HEADER_BAND_TOP, bottom = FaceGeometry.Verse.HEADER_BAND_BOTTOM)

    Column(
            modifier = Modifier
                    .fillMaxWidth()
                    .align(state.blockPlacement(Alignment.TopCenter))
                            .padding(horizontal = state.blockSafeSideInset(screen))
                            .padding(vertical = state.blockSafeVerticalInset(screen))
                    // Leave a small extra gap above a three-line current lyric without moving the
                    // lyrics themselves away from the centre of the dial.
                    .padding(
                            top = state.blockDesignedTopPadding(screen * VERSE_HEADER_TOP),
                            start = screen * inset,
                            end = screen * inset)
                    .onGloballyPositioned { headEnd.floatValue = it.boundsInRoot().bottom },
            horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
    ) {
        // Both through the shared helpers, so the artist/title colour treatments, the per-element
        // typography (weight, italic, scale, opacity, tracking) and the title's wrap/marquee/shrink
        // mode all reach this face. The header is ordinary metadata; only the *lyric* lines below
        // are this face's own design.
        if (visibility.artist) {
            ArtistLineText(
                    text = state.artist.uppercase(),
                    state = state,
                    color = Color(state.artistColor).copy(alpha = 0.78f),
                    fontSize = FaceGeometry.Verse.HEADER_ARTIST_SP.sp,
                    letterSpacing = FaceGeometry.Verse.HEADER_ARTIST_TRACKING_EM.em)
        }
        if (visibility.title) {
            // It applies the typography spec itself, so the size passed here is the one this face
            // designed and the user's scale multiplies it rather than replacing it.
            AdaptiveTitleText(
                    text = state.title,
                    mode = state.titleTextMode,
                    state = state,
                    fontSize = FaceGeometry.Verse.HEADER_TITLE_SP.sp,
                    color = titleTextColor(state, Color.White.copy(alpha = 0.92f)),
                    fontWeight = state.titleFontWeight,
                    fontStyle = state.titleFontStyle,
                    fontFamily = state.titleFont,
                    typography = state.titleTypography,
                    maxLines = FaceGeometry.Verse.headTitleLines(screen.value, state.titleTypography.scale,
                            if (visibility.artist) state.artistTypography.scale else 0f))
        }
    }
}

/** Previous / current / next, or the title card when this track has no words. */
@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.VerseBand(
        state: NowPlayingFaceState,
        accent: Color,
        screen: Dp,
        headEnd: FloatState,
) {
    val inset = RoundScreenText.sideInsetFor(top = VERSE_BAND_TOP, bottom = VERSE_BAND_BOTTOM)

    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .padding(start = screen * inset, end = screen * inset)
                    // Keep the fallback title card and the lyric reel at the same central anchor.
                    // The asymmetric band above only narrows their safe text width.
                    .offset(y = screen * (VERSE_BAND_CENTER - 0.5f)),
            contentAlignment = Alignment.Center
    ) {
        val lines = state.lyricLines
        if (lines.isEmpty()) {
            TitleCard(state, accent, pending = state.lyricsPending)
            return@Box
        }

        val index = LyricsParser.indexAt(lines, state.positionMs)
        // -1 is the intro: the song has started but the first line has not. Showing the opening
        // line as "current" there would have it highlighted for several seconds before it is sung,
        // so it sits as the *next* line instead and lights up on cue.
        val current = lines.getOrNull(index)
        val previous = lines.getOrNull(index - 1)
        val next = lines.getOrNull(index + 1)

        Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
        ) {
            val previousTop = remember { mutableFloatStateOf(Float.MAX_VALUE) }
            NeighbourLine(previous, state.lyricFont,
                    // Its place is kept, so the words being sung do not move when it goes.
                    Modifier.onGloballyPositioned { previousTop.floatValue = it.positionInRoot().y }
                            .graphicsLayer {
                                alpha = if (FaceGeometry.Verse.showsLineBefore(
                                                headEnd.floatValue / density,
                                                previousTop.floatValue / density)) 1f else 0f
                            })
            Box(Modifier.height(screen * FaceGeometry.Verse.REEL_GAP_FRACTION))
            CurrentLine(
                    line = current,
                    // Shared with the lyrics screen, so the two cannot disagree about how far
                    // through a line the song is.
                    rawFraction = LyricsParser.lineProgress(
                            lines, index, state.positionMs, state.durationMs),
                    accent = accent,
                    state = state,
                    showProgress = state.showInternalProgress,
                    fontFamily = state.lyricFont,
                    screen = screen,
                    align = state.blockAlignment(Alignment.CenterHorizontally),
                    positionMs = state.positionMs,
                    // Same end-of-line boundary the progress hairline above already resolves,
                    // so the current line's last word runs out exactly when the hairline fills.
                    lineEndMs = LyricsParser.lineEnd(lines, index, state.durationMs)
                            ?: state.positionMs)
            Box(Modifier.height(screen * FaceGeometry.Verse.REEL_GAP_FRACTION))
            NeighbourLine(next, state.lyricFont)
        }
    }
}

@Composable
private fun NeighbourLine(line: LyricLine?, fontFamily: FontFamily, modifier: Modifier = Modifier) {
    val place = rememberCoverLine()
    val color = place.ink(Color.White.copy(alpha = NEIGHBOUR_ALPHA), CoverInk.Size.FAINT)
    Text(
            text = rememberLyricText(line?.let { it.text.ifBlank { INSTRUMENTAL_MARKER } } ?: ""),
            color = color,
            fontFamily = fontFamily,
            inlineContent = svartifossNoteContent(color),
            fontSize = FaceGeometry.Verse.NEIGHBOUR_SP.sp,
            lineHeight = FaceGeometry.Verse.NEIGHBOUR_LINE_HEIGHT_SP.sp,
            // One line each, and the line below is why: at two lines apiece the worst case runs to
            // 71% of the screen height once the current line also wraps, which collides with the
            // running head above and the time below. Anyone who wants the full text has the lyrics
            // screen; this face is a glance.
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = modifier.fillMaxWidth().then(place.modifier))
}

/**
 * The line being sung, with a hairline beneath it filling as that line runs out.
 *
 * The fill needs the *next* line's timestamp to know how long this one lasts; on the final line
 * there is none, so it falls back to the end of the track. A line with no measurable span (two
 * timestamps on the same millisecond, which malformed files do contain) draws the hairline empty
 * rather than dividing by zero.
 */
@Composable
private fun CurrentLine(
        line: LyricLine?,
        rawFraction: Float,
        accent: Color,
        /** For the colour of the progress, and for which of the two the user picked. */
        state: NowPlayingFaceState,
        showProgress: Boolean,
        fontFamily: FontFamily,
        screen: Dp,
        /** Resolved by the caller, which is the one place that holds the face state. The lyric is
         *  part of this face's text block, so it follows the block's alignment like the rest. */
        align: Alignment.Horizontal,
        positionMs: Long,
        lineEndMs: Long,
) {
    val place = rememberCoverLine()
    val quiet = place.ink(Color.White.copy(alpha = NEIGHBOUR_ALPHA), CoverInk.Size.FAINT)
    val sung = if (state.accentPicked) place.picked(accent, CoverInk.Size.LARGE)
            else place.letters(accent, CoverInk.Size.LARGE)
    val color by animateColorAsState(
            targetValue = if (line == null) quiet else sung.color,
            animationSpec = tween(260),
            label = "verseCurrentColor")

    Column(horizontalAlignment = align) {
        // Word-by-word only when this track's lyric actually carries per-word timing (most do
        // not, even synced ones - see LyricLine.words). Ambient never reaches this composable at
        // all: VerseAmbient draws its own single line, so there is no ambient branch to guard here.
        CompositionLocalProvider(LocalTextStyle provides LocalTextStyle.current.held(sung)) {
            if (line != null && line.words.isNotEmpty()) {
                KaraokeLyricLine(
                        words = line.words,
                        positionMs = positionMs,
                        lineEndMs = lineEndMs,
                        sungColor = color,
                        upcomingColor = quiet,
                        fontFamily = fontFamily,
                        fontSize = FaceGeometry.Verse.CURRENT_SP.sp,
                        maxLines = FaceGeometry.Verse.CURRENT_MAX_LINES,
                        modifier = Modifier.fillMaxWidth().then(place.modifier)
                                .shaded(sung.shadow, FaceGeometry.Verse.CURRENT_SP.sp))
            } else {
                Text(
                        text = rememberLyricText(
                                line?.let { it.text.ifBlank { INSTRUMENTAL_MARKER } }
                                        ?: INSTRUMENTAL_MARKER),
                        color = color,
                        fontFamily = fontFamily,
                        inlineContent = svartifossNoteContent(color),
                        fontSize = FaceGeometry.Verse.CURRENT_SP.sp,
                        lineHeight = FaceGeometry.Verse.CURRENT_LINE_HEIGHT_SP.sp,
                        // Three. Two was chosen when the band stopped at 0.72 and the block was
                        // centred on the screen, where a third row genuinely did collide with the
                        // running head; the band now reaches lower and the block is centred within
                        // it, so the row it needed is there. Deliberately not more: past three the
                        // block is deep enough that the chord narrows faster than the extra row adds,
                        // and the neighbours start being squeezed out of a face whose whole point is
                        // showing three lines at once.
                        maxLines = FaceGeometry.Verse.CURRENT_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().then(place.modifier)
                                .shaded(sung.shadow, FaceGeometry.Verse.CURRENT_SP.sp))
            }
        }

        // It is a progress indicator, so it answers to the progress preferences like any other:
        // hidden when the user turns composition-owned progress off, and drawn in the resolved
        // progress colour rather than the raw accent.
        if (showProgress) {
            // Eased and stepped like every progress element, and only while it is drawn - see
            // DrawnProgress.
            val fraction = rememberLineProgress(rawFraction, label = "verseLineProgress")
            Box(Modifier.height(screen * FaceGeometry.Verse.HAIRLINE_GAP_FRACTION))

            val hairline = rememberCoverLine()
            Box(
                    modifier = Modifier
                            .fillMaxWidth(FaceGeometry.Verse.HAIRLINE_WIDTH_FRACTION)
                            .height(1.dp)
                            .then(hairline.modifier)
                            .drawBehind {
                                drawRect(color = hairline.ink(
                                        Color(state.progressColor).copy(alpha = 0.16f), CoverInk.Size.FAINT))
                                drawRect(
                                        color = hairline.played(state, .85f),
                                        topLeft = Offset.Zero,
                                        size = Size(size.width * fraction.value, size.height))
                            })
        }
    }
}

/**
 * What the face shows when the track has no synced lyric - the common case, not a failure.
 *
 * Deliberately not an error message: the track set large in the same serif reads as a designed
 * title card, and the only hint that anything is missing is the accent rule being absent.
 *
 * It carries the title and artist itself, which is why the caller drops the running head while
 * this is showing - otherwise both lines appear twice on one screen.
 */
@Composable
private fun TitleCard(state: NowPlayingFaceState, accent: Color, pending: Boolean) {
    // Now the only place the metadata is drawn on this face, so it answers to the same visibility
    // rules the header did - including status text, which stays visible whatever the user chose.
    val visibility = resolveMetadataVisibility(
            title = state.title,
            artist = state.artist,
            showTitle = state.showTitle,
            showArtist = state.showArtist,
            titleIsStatus = state.titleIsStatus,
            artistIsStatus = state.artistIsStatus)

    // Through the shared line helpers, in the lyric face the card is designed around. As two bare
    // Texts this was the one place on the face the title and artist were drawn whenever a track had
    // no synced lyric - the common case - and every title and artist control (colour, weight,
    // size, case, shadow, outline, backdrop) did nothing here, while the running head they replace
    // honoured all of them. A font that was picked for the title or the artist is theirs here too.
    Column(horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)) {
        if (visibility.title) {
            TitleLineText(
                    text = state.title,
                    state = state,
                    color = titleTextColor(
                            state, Color.White.copy(alpha = if (pending) 0.55f else 0.90f)),
                    fontSize = 19.sp,
                    fontFamily = if (state.hasOwnTitleFont) state.titleFont else state.lyricFont,
                    lineHeight = 24.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth())
        }

        if (visibility.title && visibility.artist) {
            Box(Modifier.height(10.dp))
        }

        if (visibility.artist) {
            ArtistLineText(
                    text = state.artist,
                    state = state,
                    // The user's artist colour when they chose one; the card's accent otherwise.
                    color = (if (state.artistColorChosen) Color(state.artistColor) else accent)
                            .copy(alpha = if (pending) 0.45f else 0.80f),
                    fontSize = 12.sp,
                    textAlign = TextAlign.Center,
                    fontFamily = if (state.hasOwnArtistFont) state.artistFont else state.lyricFont,
                    modifier = Modifier.fillMaxWidth())
        }
    }
}

@Composable
private fun androidx.compose.foundation.layout.BoxWithConstraintsScope.ElapsedTime(
        state: NowPlayingFaceState,
        screen: Dp,
) {
    if (!state.showTrackTime) return

    TrackTimeText(
            text = faceTrackTime(state, TrackTimeFormat.Count.ELAPSED),
            state = state,
            color = Color.White.copy(alpha = 0.62f),
            fontSize = FaceGeometry.Verse.TIME_SP.sp,
            fontFamily = state.artistFontOfTime,
            letterSpacing = FaceGeometry.Verse.TIME_TRACKING_EM.em,
            modifier = Modifier
                    .align(Alignment.BottomCenter)
                    // Closer to the floor than the 0.09 it shipped with: the strip it was
                    // floating above was the emptiest part of the composition.
                    .padding(bottom = screen * FaceGeometry.Verse.TIME_BOTTOM_FRACTION))
}

/**
 * Ambient Verse: the song and who plays it, and none of its words.
 *
 * It used to have the line that was being sung when the display last refreshed. That is about once a
 * minute, so the line was nearly always an old one, and the phone looked up the words of every song
 * for it.
 */
@Composable
private fun VerseAmbient(state: NowPlayingFaceState) {
    if (!state.ambientShowTrackInfo) return
    val geo = FaceGeometry.Verse.Ambient
    val tint = Color(state.ambientTint)

    BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
    ) {
        // No backdrop of its own, matching Expressive. The host owns the ambient canvas: it hides
        // its artwork layer when "Show artwork" is off, leaving black, and shows the treated cover
        // when it is on. Painting black here made those AOD preferences do nothing on this face -
        // the same mistake as the awake side, in the one place it is easiest to justify.
        val inset = RoundScreenText.sideInsetFor(top = geo.BAND_TOP, bottom = geo.BAND_BOTTOM)
        Column(
                modifier = Modifier.padding(horizontal = maxWidth * inset),
                horizontalAlignment = state.blockAlignment(Alignment.CenterHorizontally)
        ) {
            val hasTitle = state.showTitle && state.title.isNotEmpty()
            if (hasTitle) {
                Text(
                        text = state.title,
                        color = tint.copy(alpha = geo.TITLE_ALPHA * state.ambientIntensity),
                        fontFamily = state.titleFont,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = geo.TITLE_SP.sp,
                        lineHeight = geo.TITLE_LINE_HEIGHT_SP.sp,
                        maxLines = geo.TITLE_MAX_LINES,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center)
            }
            if (state.showArtist && state.artist.isNotEmpty()) {
                Text(
                        text = state.artist,
                        color = tint.copy(alpha = geo.ARTIST_ALPHA * state.ambientIntensity),
                        fontFamily = state.artistFont,
                        fontSize = geo.ARTIST_SP.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = if (hasTitle) geo.TITLE_TO_ARTIST_GAP_DP.dp else 0.dp))
            }
        }
    }
}

/**
 * The accent is lifted against this before use.
 *
 * A constant, and knowingly an approximation: this face *defaults* to the black backdrop, and on
 * that default it is exact. A user who puts the words over bright artwork gets a colour lifted for
 * a darker background than they actually have - still legible, since lifting only ever increases
 * separation from black, and the shading overlay above keeps the artwork itself dark enough to
 * read on. Sampling the real backdrop per frame is what AdaptiveTextContrast's opt-in artist mode
 * does; it is not worth the per-frame cost for a line that changes every few seconds.
 */
private const val BACKDROP_LUMINANCE = 0f
