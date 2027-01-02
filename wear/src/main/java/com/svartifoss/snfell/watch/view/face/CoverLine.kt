package com.svartifoss.snfell.watch.view.face

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.TextArea
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * What the layout on the screen writes on, where that is the cover itself ([CoverInk.LAYOUTS]).
 * Null on a layout with a ground of its own and on the always-on screen: nothing is turned there.
 */
internal val LocalCoverGround = compositionLocalOf<GroundPicture?> { null }

/** Where one line of a layout lies on the glass. */
@Stable
internal class CoverSpot {
    var area by mutableStateOf<TextArea?>(null)
        private set

    /**
     * Takes the room of the whole row that [line] stands in the middle of, so that the mark of the
     * app and the name beside it are written in one ink. In hundredths of the screen, so that a line
     * that is only nudged is not measured again.
     */
    fun put(line: LayoutCoordinates) {
        val root = line.findRootCoordinates()
        if (!line.isAttached || root.size.width == 0 || root.size.height == 0) return
        val box = root.localBoundingBoxOf(line, clipBounds = false)
        fun hundredths(value: Float) = (value * 100f).roundToInt().coerceIn(0, 100) / 100f
        val left = box.left / root.size.width
        val right = box.right / root.size.width
        val next = TextArea(
                hundredths(min(left, 1f - right)).coerceIn(.08f, .45f),
                hundredths(max(right, 1f - left)).coerceIn(.55f, .92f),
                hundredths(box.top / root.size.height), hundredths(box.bottom / root.size.height))
        if (next != area) area = next
    }
}

/** A line that is measured where it lies and drawn in an ink that reads there, see [CoverInk]. */
@Stable
internal class CoverLine(private val spot: CoverSpot, private val ground: GroundPicture?) {
    /** Goes on the line outside of anything that moves it, or it would be measured as it slides. */
    val modifier: Modifier = if (ground == null) Modifier else Modifier.onGloballyPositioned(spot::put)

    fun ink(designed: Color, size: CoverInk.Size): Color {
        val area = spot.area
        if (ground == null || area == null) return designed
        return Color(CoverInk.of(designed.toArgb(), ground.band(area), size))
    }
}

/** What a progress line is drawn in: what has been played, and what is still to come. */
internal fun CoverLine.played(color: Int): Color = ink(Color(color), CoverInk.Size.LARGE)

internal fun CoverLine.toCome(designed: Float): Color =
        ink(Color.White.copy(alpha = designed), CoverInk.Size.FAINT)

/** [held] is false for a line whose colour the user wants as it was picked. */
@Composable
internal fun rememberCoverLine(held: Boolean = true): CoverLine {
    val ground = LocalCoverGround.current.takeIf { held }
    val spot = remember { CoverSpot() }
    return remember(ground) { CoverLine(spot, ground) }
}
