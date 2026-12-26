package com.svartifoss.snfell.watch.view.face

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.LocalTextStyle
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.common.TitleBand
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.WatchTextSize
import com.svartifoss.snfell.watch.view.compose.FaceClock
import com.svartifoss.snfell.watch.view.rememberDrawnProgress

/** The Tile and lock-screen arrangements share the same controls. The host owns the mini row. */
@Composable
internal fun TransportFace(face: String, state: NowPlayingFaceState, listener: NowPlayingFaceListener) {
    if (state.ambient) {
        // Reuse the low-power three-button outline, including all the user's ambient switches.
        MaterialFace(state, listener)
        return
    }
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        val screen = minOf(maxWidth, maxHeight)
        val time = when {
            !state.showTrackTime -> null
            state.live -> state.liveLabel
            else -> stringResource(R.string.playback_time_format,
                    formatFaceClockTime(state.positionMs), formatFaceClockTime(state.durationMs))
        }
        val timeWidth = if (time == null) 0f else transportTimeWidth(time, state)
        val layout = TransportRow.layout(face, !state.showDefaultBottomPills,
                state.showInternalProgress, state.showTrackTime, state.transportRail,
                screen.value, state.showClock, state.miniButtonsTopFraction,
                headerDp = TransportRow.headerHeight(
                        if (state.showTitle) state.titleTypography.scale else 0f,
                        if (state.showArtist && state.artist.isNotBlank()) state.artistTypography.scale else 0f),
                timeDp = state.trackTimeTypography.scaled(TransportRow.TIME_LINE_DP),
                timeTextWidthDp = timeWidth, glanceRows = state.glanceTimeRows)
        val colors = remember(state.transportStyle, state.accentColor, state.progressColor) {
            TransportRow.colors(state.transportStyle, state.accentColor, state.progressColor)
        }
        PlayerBackgroundTreatment(state)
        FaceClock(visible = state.showClock, color = Color(state.clockColor),
                fontFamily = state.clockFont, typography = state.clockTypography)
        TransportHeader(state, screen, layout, Modifier
                .absoluteOffset(x = screen * layout.headerOffset, y = screen * (layout.header - .5f))
                .width(screen * layout.headerWidth))
        Box(Modifier.offset(y = screen * (layout.controls - .5f)), contentAlignment = Alignment.Center) {
            // Side targets are siblings, so reducing the centre frees space for the quadrants.
            TransportCenter(state, listener, screen * layout.centerSize, colors)
            for (next in listOf(false, true)) {
                val side = screen * layout.stepSize
                val tokens = state.screenTheme.tokens
                val visible = state.showControls && tokens.iconAlpha > 0f
                FaceTapTarget(
                        width = side, height = side, shape = CircleShape,
                        modifier = Modifier.absoluteOffset(x = screen * layout.stepX(next),
                                y = screen * (layout.stepY - layout.controls)),
                        background = if (visible && !colors.outlined) Color(colors.sideFill)
                                else Color.Transparent,
                        label = (if (next) state.rightActionDescription else state.leftActionDescription)
                                ?: stringResource(if (next) R.string.action_name_skip_next
                                        else R.string.action_name_skip_prev),
                        onClick = if (next) listener::onSkipNextTap else listener::onSkipPreviousTap,
                        onLongClick = if (next) listener::onSkipNextHold else listener::onSkipPreviousHold
                ) {
                    if (visible) {
                        val override = state.skipGlyph(next)
                        val action = if (next) state.rightActionIcon else state.leftActionIcon
                        val tintable = if (next) state.rightActionIconTintable else state.leftActionIconTintable
                        val tint = ColorFilter.tint(Color(colors.sideInk))
                        val size = Modifier.skipNudge(state, next).size(side * .5f * tokens.iconScale)
                        if (action != null && override == null) {
                            Image(bitmap = action, contentDescription = null, modifier = size,
                                    alpha = tokens.iconAlpha, colorFilter = tint.takeIf { tintable })
                        } else {
                            Image(painter = painterResource(override ?: if (next) commonR.drawable.action_skip_next
                                    else commonR.drawable.action_skip_prev), contentDescription = null,
                                    colorFilter = tint, alpha = tokens.iconAlpha, modifier = size)
                        }
                    }
                }
            }
        }
        if (state.showInternalProgress) {
            val progress = rememberDrawnProgress(state.progress, label = "transportProgress")
            Canvas(Modifier.absoluteOffset(x = screen * layout.barOffset, y = screen * (layout.timeline - .5f))
                    .width(screen * layout.barWidth).height(8.dp)) {
                val left = Offset(0f, center.y)
                val head = Offset(size.width * progress.value.coerceIn(0f, 1f), center.y)
                val tint = Color(state.progressColor)
                drawLine(Color.White.copy(alpha = .38f), left, Offset(size.width, center.y), 1.dp.toPx())
                drawLine(tint, left, head, 1.5.dp.toPx())
                drawCircle(tint.copy(alpha = .32f), 4.dp.toPx(), head)
                drawCircle(tint, 2.dp.toPx(), head)
            }
        }
        if (time != null && layout.timeScale > 0f) {
            TrackTimeText(
                    text = time, state = state, color = Color(TransportRow.TIME_COLOR),
                    fontSize = (TransportRow.TIME_TEXT_SP * layout.timeScale).sp,
                    lineHeight = (TransportRow.TIME_LINE_DP * layout.timeScale).sp,
                    fontFeatures = "tnum",
                    modifier = Modifier.offset(y = screen * (layout.time - .5f))
                            .width(screen * layout.timeWidth))
        }
    }
}

@Composable
private fun transportTimeWidth(time: String, state: NowPlayingFaceState): Float {
    val base = LocalTextStyle.current
    val style = base.copy(
            fontFamily = state.trackTimeFont ?: base.fontFamily,
            fontSize = state.trackTimeTextSize(TransportRow.TIME_TEXT_SP.sp),
            fontWeight = state.trackTimeFontWeight ?: base.fontWeight,
            fontStyle = state.trackTimeFontStyle ?: base.fontStyle,
            letterSpacing = state.trackTimeLetterSpacing(base.letterSpacing),
            fontFeatureSettings = "tnum")
    val width = rememberTextMeasurer().measure(time, style, maxLines = 1, softWrap = false).size.width
    return with(LocalDensity.current) { (width + 1).toDp().value }
}

@Composable
private fun TransportHeader(
        state: NowPlayingFaceState, screen: Dp, layout: TransportRow.Layout, modifier: Modifier
) {
    val artist = state.showArtist && state.artist.isNotBlank()
    val tile = layout.tile
    val k = if (tile) TransportRow.tileScale(screen.value) else 1f
    val band = screen * layout.headerBand
    val text = state.withTextFit(TitleBand.fitScale(
            bandDp = band.value,
            titleLineDp = if (state.showTitle) 20f * k else 0f, titleScale = state.titleTypography.scale,
            artistRowDp = if (artist) (if (tile) 18f else 15f) * k else 0f,
            artistScale = state.artistTypography.scale))
    Column(modifier.heightIn(max = band),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center) {
        if (state.showTitle) {
            AdaptiveTitleText(text = state.title, mode = state.titleTextMode, state = text,
                    typography = text.titleTypography, color = titleTextColor(state, Color.White),
                    fontSize = (if (tile) 16f * k else 17f).sp, lineHeight = (20f * k).sp,
                    minFontSize = WatchTextSize.MIN_TITLE_SP.sp,
                    fontFamily = state.titleFont, maxLines = 1,
                    modifier = Modifier.weight(1f, fill = false))
        }
        if (artist) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                SourceIconGlyph(text, 12.dp, Color(state.artistColor))
                ArtistLineText(text = state.artist, state = text, color = Color(state.artistColor),
                        fontSize = (if (tile) 14f * k else 12f).sp,
                        lineHeight = (if (tile) 18f * k else 15f).sp)
            }
        }
    }
}

@Composable
private fun TransportCenter(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, diameter: Dp,
        colors: TransportRow.Colors
) {
    var pressed by remember { mutableStateOf(false) }
    val label = stringResource(if (state.playing) R.string.action_name_pause else R.string.action_name_play)
    val tokens = state.screenTheme.tokens
    Box(Modifier.size(diameter)
            .semantics {
                contentDescription = label
                role = Role.Button
                onClick {
                    listener.onPlayPauseTap()
                    true
                }
            }, contentAlignment = Alignment.Center) {
        if (state.showControls && tokens.iconAlpha > 0f) {
            val ink = Color(colors.ink)
            val skin = if (colors.outlined) Modifier.border(1.5.dp, ink, CircleShape)
                    else Modifier.background(Color(colors.fill), CircleShape)
            Box(Modifier.fillMaxSize().scale(if (pressed) .91f else 1f).then(skin),
                    contentAlignment = Alignment.Center) {
                PlayPauseIcon(playing = state.playing, tint = ink.copy(alpha = tokens.iconAlpha),
                        size = diameter * .5f * tokens.iconScale,
                        playIcon = state.playIconRes(), pauseIcon = state.pauseIconRes())
            }
        }
        CenterTouchTarget(state.centerTouchScale, Modifier.pointerInput(listener) {
            detectTapGestures(
                    onPress = {
                        pressed = true
                        try {
                            tryAwaitRelease()
                        } finally {
                            pressed = false
                        }
                    },
                    onTap = { listener.onPlayPauseTap() },
                    onDoubleTap = { listener.onCenterDoubleTap() },
                    onLongPress = { listener.onCenterLongPress() })
        })
    }
}
