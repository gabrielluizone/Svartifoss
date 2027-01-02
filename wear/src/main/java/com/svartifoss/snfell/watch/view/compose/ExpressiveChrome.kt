package com.svartifoss.snfell.watch.view.compose

import android.graphics.Paint
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.foundation.AnchorType
import androidx.wear.compose.foundation.CurvedLayout
import androidx.wear.compose.foundation.CurvedModifier
import androidx.wear.compose.foundation.CurvedTextStyle
import androidx.wear.compose.foundation.ScrollInfoProvider
import androidx.wear.compose.foundation.background
import androidx.wear.compose.foundation.basicCurvedText
import androidx.wear.compose.foundation.lazy.ScalingLazyListLayoutInfo
import androidx.wear.compose.foundation.lazy.ScalingLazyListState
import androidx.wear.compose.foundation.padding
import androidx.wear.compose.material3.ButtonDefaults
import androidx.wear.compose.material3.EdgeButton
import androidx.wear.compose.material3.EdgeButtonSize
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.ScreenScaffold
import androidx.wear.compose.material3.ScreenStage
import androidx.wear.compose.material3.Text
import androidx.wear.compose.material3.scrollAway
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.common.PaletteTransforms
import com.svartifoss.snfell.common.ScrollBarShape
import com.svartifoss.snfell.common.WindowColors
import com.svartifoss.snfell.common.WindowFx
import com.svartifoss.snfell.watch.theme.LocalWatchUiFontFamily
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.panel.LocalGround
import com.svartifoss.snfell.watch.view.panel.groundInk
import com.svartifoss.snfell.watch.view.panel.onGround
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.launch

/*
 * The parts of Material 3 Expressive that a window can wear (see ExpressiveWindows): the scroll bar
 * in three pieces, the clock on a pill, the button that grows from the foot of a list and the arrow
 * back to its top. CurvedScrollIndicator and CurvedClock switch to the first two by themselves, so
 * a window asks for the same bar and clock whatever is turned on.
 */

/**
 * A window's scroll as the bar and the clock follow it. All of it changes with every pixel, so it
 * is read while placing or drawing and never in composition.
 */
internal abstract class WindowScroll(library: ScrollInfoProvider) : ScrollInfoProvider by library {
    /** Where the content is. `isScrollInProgress` can stay on after a turn of the crown or a fling
     *  that a finger caught, so this is what tells that the content has come to rest. */
    abstract val place: Any

    /** How far along the content the screen is, and how much of it there is to see. */
    abstract val position: Float
    abstract val share: Float
}

@Composable
internal fun rememberWindowScroll(state: ScalingLazyListState): WindowScroll =
        remember(state) { ListScroll(state) }

@Composable
internal fun rememberWindowScroll(state: ScrollState): WindowScroll =
        remember(state) { ColumnScroll(state) }

private class ListScroll(private val state: ScalingLazyListState) :
        WindowScroll(ScrollInfoProvider(state)) {

    private var countedRows = 0
    private var countedShare = ScrollBarShape.MAX_SIZE

    override val isScrollAwayValid get() = state.layoutInfo.totalItemsCount > 0

    /** How far the first row has gone up from where it rests, or NaN once it is off the screen.
     *  The library's own follows the second row, which not every list here starts with. */
    override val anchorItemOffset: Float
        get() {
            val info = state.layoutInfo
            val first = info.visibleItemsInfo.firstOrNull()?.takeIf { it.index == 0 } ?: return Float.NaN
            val top = info.viewportSize.height / 2f + first.unadjustedOffset - first.unadjustedSize / 2f
            return (before(info) - top).coerceAtLeast(0f)
        }

    override val place get() = state.centerItemIndex to state.centerItemScrollOffset

    override val position: Float
        get() = state.layoutInfo.let {
            ScrollBarShape.position(firstRow(it), lastRow(it), it.totalItemsCount)
        }

    /** Counted once for each length of the list: rows of different heights would make it pulse. */
    override val share: Float
        get() {
            val info = state.layoutInfo
            if (info.visibleItemsInfo.isNotEmpty() && countedRows != info.totalItemsCount) {
                countedRows = info.totalItemsCount
                countedShare = ScrollBarShape.size(
                        lastRow(info) - firstRow(info), countedRows.toFloat())
            }
            return countedShare
        }

    private fun before(info: ScalingLazyListLayoutInfo) =
            info.beforeContentPadding + info.beforeAutoCenteringPadding

    private fun firstRow(info: ScalingLazyListLayoutInfo): Float {
        val row = info.visibleItemsInfo.firstOrNull() ?: return 0f
        val before = if (row.index == 0) before(info) else 0
        val above = -info.viewportSize.height / 2f - (row.offset - row.size / 2f - before)
        return row.index + (above / (row.size + before).coerceAtLeast(1)).coerceAtLeast(0f)
    }

    private fun lastRow(info: ScalingLazyListLayoutInfo): Float {
        val row = info.visibleItemsInfo.lastOrNull() ?: return 0f
        val after = if (row.index == info.totalItemsCount - 1) {
            info.afterContentPadding + info.afterAutoCenteringPadding
        } else {
            0
        }
        val size = (row.size + after).coerceAtLeast(1)
        val below = row.offset - row.size / 2f + size - info.viewportSize.height / 2f
        return row.index + (1f - below / size).coerceAtMost(1f)
    }
}

private class ColumnScroll(private val state: ScrollState) :
        WindowScroll(ScrollInfoProvider(state)) {
    override val isScrollInProgress get() = state.isScrollInProgress
    // Int.MAX_VALUE until the first measure.
    override val isScrollable get() = state.maxValue in 1 until Int.MAX_VALUE
    override val place get() = state.value
    override val position get() = state.value.toFloat() / state.maxValue.coerceAtLeast(1)
    override val share
        get() = ScrollBarShape.size(
                state.viewportSize.toFloat(), state.viewportSize.toFloat() + state.maxValue)
}

/** New until the first scroll, then scrolling, and idle two seconds after the last movement. */
@Composable
private fun rememberScreenStage(scroll: WindowScroll): State<ScreenStage> {
    val stage = remember(scroll) { mutableStateOf(ScreenStage.New) }
    LaunchedEffect(scroll) {
        snapshotFlow { scroll.isScrollInProgress to scroll.place }.collectLatest { (moving, _) ->
            if (moving) stage.value = ScreenStage.Scrolling
            delay(ScrollBarShape.IDLE_MS)
            stage.value = ScreenStage.Idle
        }
    }
    return stage
}

private val FOLLOW = CubicBezierEasing(0f, 0f, 0f, 1f)

@Composable
internal fun SegmentedScrollBar(scroll: WindowScroll) {
    val stage = rememberScreenStage(scroll)
    val visible by remember(scroll) {
        derivedStateOf { stage.value != ScreenStage.Idle && scroll.isScrollable }
    }
    val alpha = animateFloatAsState(
            targetValue = if (visible) 1f else 0f,
            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            label = "scrollBarAlpha")
    val position = remember(scroll) { Animatable(0f) }
    LaunchedEffect(scroll) {
        var placed = false
        snapshotFlow { if (scroll.isScrollable) scroll.position else null }
                .filterNotNull()
                .collectLatest {
                    if (placed && !WatchMotion.batterySaver) {
                        position.animateTo(it, tween(ScrollBarShape.FOLLOW_MS, easing = FOLLOW))
                    } else {
                        position.snapTo(it)
                        placed = true
                    }
                }
    }
    val ink = groundInk().toArgb()
    val mirrored = LocalLayoutDirection.current == LayoutDirection.Rtl
    val shape = remember { ScrollBarShape() }
    val paint = remember { Paint(Paint.ANTI_ALIAS_FLAG) }
    Canvas(Modifier.fillMaxSize()) {
        if (alpha.value <= .01f) return@Canvas
        shape.lay(position.value, scroll.share, size.minDimension / density)
        drawIntoCanvas {
            WindowFx.scrollBar(it.nativeCanvas, shape, center.x, center.y, density, ink,
                    alpha.value.coerceAtMost(1f), mirrored, paint)
        }
    }
}

/**
 * The clock on its pill. It leaves with the first rows and comes back when the list rests, over
 * whatever is there, which is what the pill is for.
 */
@Composable
internal fun PillClock(scroll: WindowScroll, fontWeight: FontWeight) {
    val stage = rememberScreenStage(scroll)
    val currentStage = remember(stage) { { stage.value } }
    // Read here: CurvedLayout's content lambda is a CurvedScope, not a composable context.
    val time = rememberWallClockTime()
    val fontFamily = LocalWatchUiFontFamily.current
    val ink = groundInk()
    val plate = (if (ink == Color.White) Color.Black else Color.White)
            .copy(alpha = ExpressiveWindows.CLOCK_PLATE_ALPHA)
    CurvedLayout(
            modifier = Modifier.fillMaxSize().scrollAway(scroll, currentStage),
            anchor = 270f,
            anchorType = AnchorType.Center
    ) {
        basicCurvedText(
                text = time,
                style = CurvedTextStyle(
                        fontSize = 16.sp,
                        color = ink.copy(alpha = .75f),
                        fontFamily = fontFamily,
                        fontWeight = fontWeight),
                modifier = CurvedModifier
                        .padding(
                                outer = ExpressiveWindows.CLOCK_MARGIN_DP.dp,
                                inner = 0.dp, before = 0.dp, after = 0.dp)
                        .background(plate, StrokeCap.Round))
    }
}

/**
 * A list that ends in a button growing from the foot of the screen as the end comes into view.
 * [label] is null while there is nothing to offer, and the list then just ends.
 *
 * [list] gets the room to leave under its last row and has to have no auto-centring, which would
 * leave half a screen there and stretch the button into it.
 */
@Composable
internal fun EdgeButtonList(
        listState: ScalingLazyListState,
        label: String?,
        loading: Boolean,
        accent: Color,
        onClick: () -> Unit,
        list: @Composable (foot: Dp) -> Unit
) {
    val offered = label != null
    val text by rememberUpdatedState(label)
    val busy by rememberUpdatedState(loading)
    val colour by rememberUpdatedState(accent)
    val click by rememberUpdatedState(onClick)
    // The scaffold measures the button again for every new lambda, so this is a new one only when
    // the button itself comes or goes.
    val button: @Composable BoxScope.() -> Unit = remember(offered) {
        if (offered) {
            { ListEdgeButton(text.orEmpty(), busy, colour) { click() } }
        } else {
            {}
        }
    }
    ScreenScaffold(
            scrollInfoProvider = remember(listState) { ScrollInfoProvider(listState) },
            edgeButton = button,
            contentPadding = PaddingValues(0.dp),
            overscrollEffect = null
    ) { padding ->
        list(if (offered) padding.calculateBottomPadding() else ExpressiveWindows.LIST_FOOT_DP.dp)
    }
}

@Composable
private fun ListEdgeButton(text: String, loading: Boolean, accent: Color, onClick: () -> Unit) {
    val ground = LocalGround.current
    val fill = remember(accent, ground) {
        accent.toArgb().let { WindowColors.control(it, PaletteTransforms.surfaceAccent(it), ground) }
    }
    val ink = remember(fill) { Color(WindowColors.onControl(fill)) }
    EdgeButton(
            // An impatient second tap must not ask for two pages.
            onClick = { if (!loading) onClick() },
            buttonSize = EdgeButtonSize.Medium,
            colors = ButtonDefaults.buttonColors(containerColor = Color(fill), contentColor = ink)
    ) {
        if (loading) {
            EqualizerBars(ink)
        } else {
            Text(
                    text = text,
                    color = ink,
                    fontFamily = LocalWatchUiFontFamily.current,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis)
        }
    }
}

/** The row of the arrow, which no entry of any list can have as its key. */
internal const val BACK_TO_TOP_KEY = "__back_to_top__"

/** Takes [listState] back to its first row. Kept by the window: the row of the arrow is gone as
 *  soon as the list moves, and would take the movement with it. */
@Composable
internal fun rememberBackToTop(listState: ScalingLazyListState): () -> Unit {
    val scope = rememberCoroutineScope()
    return remember(listState, scope) {
        {
            scope.launch {
                if (WatchMotion.batterySaver) {
                    listState.scrollToItem(0)
                } else {
                    // Eighty rows flying past say nothing. The last few show which way it went.
                    if (listState.centerItemIndex > NEAR_THE_TOP) listState.scrollToItem(NEAR_THE_TOP)
                    listState.animateScrollToItem(0)
                }
            }
        }
    }
}

private const val NEAR_THE_TOP = 6

/** The arrow at the end of a long list. */
@Composable
internal fun BackToTopRow(accent: Color, onClick: () -> Unit) {
    val line = groundInk().copy(alpha = ExpressiveWindows.BACK_TO_TOP_LINE_ALPHA)
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
        Box(
                modifier = Modifier
                        .size(
                                maxOf(ExpressiveWindows.BACK_TO_TOP_WIDTH_DP,
                                        ExpressiveWindows.BACK_TO_TOP_TARGET_DP).dp,
                                ExpressiveWindows.BACK_TO_TOP_TARGET_DP.dp)
                        .clip(CircleShape)
                        .clickable(role = Role.Button, onClick = onClick),
                contentAlignment = Alignment.Center
        ) {
            Box(
                    modifier = Modifier
                            .width(ExpressiveWindows.BACK_TO_TOP_WIDTH_DP.dp)
                            .height(ExpressiveWindows.BACK_TO_TOP_HEIGHT_DP.dp)
                            .border(ExpressiveWindows.BACK_TO_TOP_LINE_DP.dp, line, CircleShape),
                    contentAlignment = Alignment.Center
            ) {
                Icon(
                        painter = painterResource(R.drawable.ic_arrow_upward),
                        contentDescription = stringResource(R.string.list_back_to_top),
                        tint = onGround(accent),
                        modifier = Modifier.size(ExpressiveWindows.BACK_TO_TOP_ICON_DP.dp))
            }
        }
    }
}
