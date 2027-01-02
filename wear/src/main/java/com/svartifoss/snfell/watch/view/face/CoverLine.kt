package com.svartifoss.snfell.watch.view.face

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.findRootCoordinates
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.unit.TextUnit
import com.svartifoss.snfell.common.CoverInk
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.TextArea
import com.svartifoss.snfell.common.TextAreas
import com.svartifoss.snfell.common.color.BackdropBand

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

    fun put(line: LayoutCoordinates) {
        val root = line.findRootCoordinates()
        if (!line.isAttached || root.size.width == 0 || root.size.height == 0) return
        val box = root.localBoundingBoxOf(line, clipBounds = false)
        val next = TextAreas.row(box.left / root.size.width, box.right / root.size.width,
                box.top / root.size.height, box.bottom / root.size.height)
        if (next != area) area = next
    }
}

/** A line that is measured where it lies and drawn in an ink that reads there, see [CoverInk]. */
@Stable
internal class CoverLine(
        private val spot: CoverSpot, private val ground: GroundPicture?, private val shadow: Shadow
) {
    /** Goes on the line outside of anything that moves it, or it would be measured as it slides. */
    val modifier: Modifier = if (ground == null) Modifier else Modifier.onGloballyPositioned(spot::put)

    /** An icon or a line. */
    fun ink(designed: Color, size: CoverInk.Size): Color {
        val area = spot.area
        if (ground == null || area == null) return designed
        return Color(CoverInk.of(designed.toArgb(), ground.band(area), size))
    }

    /** Letters, which a soft shadow holds where no ink reads from end to end. [lead] is the colour
     *  that they share a sentence with, see [CoverInk.letters]. */
    fun letters(designed: Color, size: CoverInk.Size, lead: Color = designed): CoverLetters =
            letters(designed) { CoverInk.letters(designed.toArgb(), it, size, lead.toArgb()) }

    /** Letters in a colour the user picked, see [CoverInk.picked]. */
    fun picked(color: Color, size: CoverInk.Size): CoverLetters =
            letters(color) { CoverInk.picked(color.toArgb(), it, size) }

    private inline fun letters(designed: Color, over: (BackdropBand) -> CoverInk.Letters): CoverLetters {
        val area = spot.area
        if (ground == null || area == null) return CoverLetters(designed, null)
        val drawn = over(ground.band(area))
        return CoverLetters(Color(drawn.ink), shadow.takeIf { drawn.shadowed })
    }
}

/** What some letters are drawn in. The user's own shadow goes before this one. */
@Immutable
internal data class CoverLetters(val color: Color, val shadow: Shadow?)

/** This style with the shadow of [letters], where there is one. */
internal fun TextStyle.held(letters: CoverLetters): TextStyle =
        if (letters.shadow == null) this else copy(shadow = letters.shadow)

/** Draws letters of [fontSize] as often as [CoverInk.shadowPasses] says where [shadow] is the one that holds
 *  them, which a shadow of the user's is never as dark as. Goes on the line inside of all that moves it. */
internal fun Modifier.shaded(shadow: Shadow?, fontSize: TextUnit): Modifier =
        if (shadow?.color != Color(CoverInk.SHADOW)) this
        else drawWithContent { repeat(CoverInk.shadowPasses(fontSize.toPx() / density)) { drawContent() } }

/** What a progress line is drawn in: what has been played, and what is still to come. A colour that
 *  the user picked for the first stays as it is. */
internal fun CoverLine.played(state: NowPlayingFaceState, opacity: Float = 1f): Color =
        Color(state.progressColor).copy(alpha = opacity)
                .let { if (state.progressPicked) it else ink(it, CoverInk.Size.LARGE) }

internal fun CoverLine.toCome(designed: Float): Color =
        ink(Color.White.copy(alpha = designed), CoverInk.Size.FAINT)

/** The shadow of [CoverInk.letters] on a screen of this [density]. */
internal fun softShadow(density: Float) =
        Shadow(Color(CoverInk.SHADOW), blurRadius = CoverInk.SHADOW_BLUR_DP * density)

/** [held] is false for a line whose colour the user wants as it was picked. */
@Composable
internal fun rememberCoverLine(held: Boolean = true): CoverLine {
    val ground = LocalCoverGround.current.takeIf { held }
    val spot = remember { CoverSpot() }
    val density = LocalDensity.current.density
    return remember(ground, density) {
        CoverLine(spot, ground, softShadow(density))
    }
}
