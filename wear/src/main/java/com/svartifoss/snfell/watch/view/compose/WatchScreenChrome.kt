package com.svartifoss.snfell.watch.view.compose

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import android.text.format.DateFormat
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.inset
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.AnchorType
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.foundation.basicCurvedText
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.material3.LocalTextStyle
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.FaceGeometry
import com.svartifoss.snfell.watch.theme.GoogleSansFamily
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.util.WindowPieces
import com.svartifoss.snfell.watch.view.face.shaded
import com.svartifoss.snfell.watch.view.panel.groundInk
import kotlinx.coroutines.delay
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.sin

/**
 * Screen furniture shared by the full-screen Compose list screens (queue, actions menu) so they
 * all get the same clock, scroll indicator and loading spinner without re-implementing them.
 */

/**
 * Wall-clock time, refreshed as each minute turns while the composable is on screen. Follows the
 * system 12/24h setting but never appends AM/PM - the suffix adds clutter without information on a
 * watch-sized clock.
 *
 * It used to refresh every fifteen seconds, which woke the screen four times a minute to redraw
 * a clock that changes once - and could still show the old minute for up to fifteen seconds.
 */
@Composable
internal fun rememberWallClockTime(): String {
    val context = LocalContext.current
    val pattern = if (DateFormat.is24HourFormat(context)) "HH:mm" else "h:mm"
    val time by produceState(initialValue = currentTime(pattern), pattern) {
        while (true) {
            value = currentTime(pattern)
            delay(60_000L - System.currentTimeMillis() % 60_000L)
        }
    }
    return time
}

private fun currentTime(pattern: String): String =
        SimpleDateFormat(pattern, Locale.getDefault()).format(Date())

/** Where the curved clock ends, from the top of the screen. It grows with the font. */
private val CLOCK_FOOT = 18.sp

/**
 * Whether the first row of [listState], its heading, is clear of the curved clock. A heading of two
 * lines, or one in a large font, reaches the clock while the list is still at its top.
 *
 * derivedStateOf: what reads it recomposes when the answer flips and not as the list moves.
 */
@Composable
internal fun rememberHeadingBelowClock(listState: ScalingLazyListState): State<Boolean> {
    val foot = with(LocalDensity.current) { CLOCK_FOOT.toPx() }
    return remember(listState, foot) {
        derivedStateOf {
            val info = listState.layoutInfo
            val heading = info.visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 }
            heading != null &&
                    info.viewportSize.height / 2f + heading.offset - heading.size / 2f >= foot
        }
    }
}

/**
 * Clock curved along the top bezel. Callers fade it out (via [visible]) once the user scrolls
 * down, so it never overlaps list content.
 *
 * The fade alpha is applied in a graphicsLayer block (draw phase) rather than read during
 * composition, so the 200ms fade that fires exactly when a scroll starts doesn't recompose
 * anything mid-scroll. [contentAlpha] lets an interactive player theme quiet the clock without
 * changing visibility or affecting list screens, whose default remains fully opaque.
 */
@Composable
internal fun CurvedClock(
        visible: Boolean,
        contentAlpha: Float = 1f,
        /** Regular on the list screens; a screen that sets its own heading in bold matches it. */
        fontWeight: FontWeight = FontWeight.Normal,
        /** The list it is over. With it the clock can stand on a pill and follow the scroll by
         *  itself, when the windows are set to that - see [PillClock]. */
        list: ScalingLazyListState? = null
) {
    if (list != null && WindowPieces.current.clock) {
        PillClock(rememberWindowScroll(list), fontWeight)
        return
    }
    val clockAlpha = animateFloatAsState(
            targetValue = if (visible) contentAlpha.coerceIn(0f, 1f) else 0f,
            animationSpec = tween(durationMillis = 200),
            label = "clockAlpha"
    )

    // Read here: CurvedLayout's content lambda is a CurvedScope, not a composable context.
    val time = rememberWallClockTime()
    val fontFamily = LocalWatchUiFontFamily.current
    val ink = groundInk()

    CurvedLayout(
            modifier = Modifier.graphicsLayer { alpha = clockAlpha.value },
            anchor = 270f,
            anchorType = AnchorType.Center
    ) {
        basicCurvedText(
                text = time,
                style = CurvedTextStyle(
                        fontSize = 16.sp,
                        color = ink.copy(alpha = 0.75f),
                        fontFamily = fontFamily,
                        fontWeight = fontWeight
                )
        )
    }
}

/** The soft shadow that [FaceClock] needs over the cover behind it, or null. */
internal val LocalClockShadow = compositionLocalOf<Shadow?> { null }

/**
 * Straight top-center clock matching the Classic face's interactive clock (the `ambient_clock`
 * TextView, 5dp below the top edge). The player faces use this instead of [CurvedClock] so
 * switching faces never moves or re-styles the clock; the curved variant stays for the list
 * screens (queue, menu), where hugging the bezel is the point.
 *
 * [color] and [fontFamily] are fully resolved by the host (opacity baked into [color], the
 * dynamic/album/custom colour mode already applied), so this is purely presentational - the
 * identical values drive the Classic View clock. Default arguments keep the historical
 * 15sp Google Sans at #99FFFFFF look for any caller that hasn't wired the prefs through yet.
 */
@Composable
internal fun FaceClock(
        visible: Boolean,
        color: Color = Color(0x99FFFFFF),
        // Deliberately not LocalWatchUiFontFamily: that local is the *chrome* font (menu, queue),
        // while every player face resolves and passes its own per-face font explicitly. This
        // default only covers a caller that hasn't wired the prefs through yet.
        fontFamily: FontFamily = GoogleSansFamily,
        // Identity by default, meaning "the size and weight this chrome was designed at". Only a
        // value the user moved away from identity changes anything here.
        typography: WatchTypography.TextSpec = WatchTypography.IDENTITY_TEXT
) {
    val clockAlpha = animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = tween(durationMillis = 200),
            label = "faceClockAlpha"
    )
    val time = rememberWallClockTime()
    val shadow = LocalClockShadow.current
    Box(Modifier.fillMaxSize().graphicsLayer { alpha = clockAlpha.value }) {
        Text(
                text = time,
                color = color,
                style = LocalTextStyle.current.let { if (shadow == null) it else it.copy(shadow = shadow) },
                fontSize = typography.scaled(FACE_CLOCK_SP).sp,
                fontWeight = FontWeight(typography.weight),
                fontStyle = if (typography.italic) FontStyle.Italic else null,
                fontFamily = fontFamily,
                letterSpacing = if (typography.trackingEm == 0f) {
                    TextUnit.Unspecified
                } else {
                    typography.trackingEm.em
                },
                modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = FaceGeometry.Classic.CLOCK_TOP_PADDING_DP.dp)
                        .shaded(shadow, typography.scaled(FACE_CLOCK_SP).sp)
        )
    }
}

/** The Compose faces' designed clock size, matching the classic face's CLASSIC_CLOCK_SP. */
private const val FACE_CLOCK_SP = FaceGeometry.Classic.CLOCK_SP

/**
 * Thin curved scroll indicator that hugs the right bezel and auto-hides ~1.2s after scrolling stops.
 *
 * All scroll-dependent state ([ScalingLazyListState.layoutInfo], centerItemIndex, the fade
 * alpha) is read inside the Canvas draw lambda, NOT during composition - layoutInfo changes on
 * every scrolled pixel, and reading it in composition recomposed this indicator (and with it,
 * part of the host screen) on every single scroll frame.
 */
@Composable
internal fun BoxScope.CurvedScrollIndicator(listState: ScalingLazyListState) {
    if (WindowPieces.current.scrollBar) {
        SegmentedScrollBar(rememberWindowScroll(listState))
        return
    }
    CurvedScrollIndicatorArc(scrolling = listState.isScrollInProgress) {
        val total = listState.layoutInfo.totalItemsCount
        if (total <= 1) {
            null
        } else {
            (listState.centerItemIndex.toFloat() / (total - 1)).coerceIn(0f, 1f)
        }
    }
}

/**
 * The same indicator for a plain `verticalScroll` column, which has no list state to read.
 *
 * Wear OS quality guideline WO-V8 asks every scrollable view to show its scroll bar while the user
 * scrolls, and Google's review checks it on whichever screen it happens to scroll - 4.4.2 was
 * rejected for the shortcut screen lacking one. Hence one of these on every scrolling surface, and
 * `ScrollIndicatorContractTest` to keep it that way.
 */
@Composable
internal fun BoxScope.CurvedScrollIndicator(scrollState: ScrollState) {
    if (WindowPieces.current.scrollBar) {
        SegmentedScrollBar(rememberWindowScroll(scrollState))
        return
    }
    CurvedScrollIndicatorArc(scrolling = scrollState.isScrollInProgress) {
        val end = scrollState.maxValue
        // Int.MAX_VALUE until the first measure: with no range yet there is nothing to show.
        if (end <= 0 || end == Int.MAX_VALUE) {
            null
        } else {
            (scrollState.value.toFloat() / end).coerceIn(0f, 1f)
        }
    }
}

/**
 * The drawing both overloads share. [fraction] is how far along the scroll is (0 to 1), or null
 * when there is nothing to indicate; it is read inside the draw lambda, never in composition.
 */
@Composable
private fun CurvedScrollIndicatorArc(scrolling: Boolean, fraction: () -> Float?) {
    var active by remember { mutableStateOf(false) }
    LaunchedEffect(scrolling) {
        if (scrolling) {
            active = true
        } else {
            delay(1200L)
            active = false
        }
    }
    val alphaState = animateFloatAsState(
            targetValue = if (active) 1f else 0f,
            animationSpec = tween(300),
            label = "scrollIndicatorAlpha"
    )

    // Short track with a small FIXED-size thumb. (Sizing the thumb by visible-item count made it
    // jump/resize oddly when scrolling with the rotary crown, so it's a constant length now.)
    // Stroke 5.5 dp matches the Wear OS standard indicator weight; arcSpan 22° is compact enough
    // that the bar doesn't feel stretched vertically on the bezel.
    val arcSpan = 22f
    val thumbSweep = 5.5f
    val ink = groundInk()
    Canvas(Modifier.fillMaxSize()) {
        val alpha = alphaState.value
        if (alpha <= 0.01f) return@Canvas

        val scrollFraction = fraction() ?: return@Canvas

        val stroke = 4.dp.toPx()
        val inset = stroke / 2f + 2.dp.toPx()
        val side = size.minDimension - inset * 2f
        val arcSize = Size(side, side)
        val topLeft = Offset((size.width - side) / 2f, (size.height - side) / 2f)

        drawArc(
                color = ink.copy(alpha = 0.12f * alpha),
                startAngle = -arcSpan / 2f,
                sweepAngle = arcSpan,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
        )

        val thumbStart = -arcSpan / 2f + (arcSpan - thumbSweep) * scrollFraction
        drawArc(
                color = ink.copy(alpha = 0.8f * alpha),
                startAngle = thumbStart,
                sweepAngle = thumbSweep,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = stroke, cap = StrokeCap.Round)
        )
    }
}

/**
 * Three pulsing bars - the app's one "something is happening" animation.
 *
 * It began as the queue's now-playing marker and is shared from here because it is now also what
 * *waiting* looks like everywhere in the watch app: the queue loading, a page of it loading, the
 * action menu populating, a lyric being fetched. An arc spinner did that job before, and the reason
 * to drop it is not that it looked bad on its own but that it was a second vocabulary - a generic
 * platform shape sitting inside a screen that already had a house animation for exactly this, and
 * one the user had learned to read as "audio". Three bars pulsing say "your music app is working"
 * in a way a rotating arc never does.
 *
 * Runs through a scroll too. It was frozen to a static pose while the list
 * moved back when each bar was a Box animating `fillMaxHeight` - that re-ran *layout* for the whole
 * row every animation frame and genuinely did cost the scroll its frame budget. Drawing all three
 * in one Canvas and reading the animated values inside the draw lambda (not in composition) makes
 * each frame a redraw-only invalidation of one small node, cheap enough that freezing it bought
 * nothing and only made the playing row look stopped exactly when the user was moving.
 *
 * The three bars carry deliberately mismatched, non-harmonic periods (960/720/1120 ms). Equal ones
 * would beat in step and read as a single block breathing rather than as three independent bars.
 * Their clock comes from Compose frames rather than the platform animation-duration scale: a
 * loading status must keep indicating progress even when a watch disables decorative transitions.
 *
 * [moving] false holds them in their starting pose, for the one use that says nothing by moving:
 * the queue's marker beside music that is paused, or while [WatchMotion.decoration] is off.
 */
@Composable
internal fun EqualizerBars(
        color: Color,
        modifier: Modifier = Modifier,
        barWidth: Dp = 3.dp,
        barGap: Dp = 2.dp,
        height: Dp = 16.dp,
        moving: Boolean = true
) {
    // Unlike InfiniteTransition, this is not suspended when Android's global *Animator duration
    // scale* is zero. Some watches expose that setting as "remove animations", which had frozen
    // the only indicator that a Bluetooth queue request was still pending.
    val frameTimeNanos = remember { mutableLongStateOf(0L) }
    LaunchedEffect(moving) {
        if (!moving) {
            frameTimeNanos.longValue = 0L
            return@LaunchedEffect
        }
        while (true) {
            withFrameNanos { frameTimeNanos.longValue = it }
        }
    }
    Canvas(modifier.size(width = barWidth * 3 + barGap * 2, height = height)) {
        val widthPx = barWidth.toPx()
        val gapPx = barGap.toPx()
        // Half the bar width, so a bar reads as a rounded column rather than as a lozenge - and it
        // scales with the bar, which a fixed radius would not: the loading size is nearly twice the
        // row size and a 2dp corner on it looks square.
        val corner = CornerRadius(widthPx / 2f)
        val elapsedNanos = frameTimeNanos.longValue
        fun pulse(min: Float, max: Float, periodNanos: Long, phase: Double): Float {
            val cycle = (elapsedNanos % periodNanos).toDouble() / periodNanos
            return min + (max - min) * ((sin(cycle * 2.0 * Math.PI + phase) + 1.0) / 2.0).toFloat()
        }
        val heights = floatArrayOf(
                // These are full periods: each preserves the old tween(..., Reverse) rate and
                // starting pose (low / high / low respectively).
                pulse(.30f, 1.0f, 960_000_000L, -Math.PI / 2.0),
                pulse(.40f, 1.0f, 720_000_000L, Math.PI / 2.0),
                pulse(.55f, .90f, 1_120_000_000L, -Math.PI / 2.0))
        heights.forEachIndexed { index, fraction ->
            // Floored at the bar width so a bar at its lowest is still a visible dot rather than a
            // sliver: the animation reads as three bars dancing, not as bars vanishing.
            val barHeight = (size.height * fraction).coerceAtLeast(widthPx)
            drawRoundRect(
                    color = color,
                    topLeft = Offset(index * (widthPx + gapPx), size.height - barHeight),
                    size = Size(widthPx, barHeight),
                    cornerRadius = corner
            )
        }
    }
}

/**
 * [EqualizerBars] at the size a standalone "loading" state wants.
 *
 * A separate entry point rather than a default, because these are two different things that happen
 * to share a drawing: the row marker is an ornament beside text and must not out-weigh it, while
 * this one is alone in the middle of an empty screen and has to be findable there. It replaced a
 * 36dp arc spinner, so it is sized to hold that much of the eye.
 */
@Composable
internal fun LoadingBars(color: Color, modifier: Modifier = Modifier) {
    EqualizerBars(
            color = color,
            modifier = modifier,
            barWidth = 5.dp,
            barGap = 4.dp,
            height = 26.dp)
}
