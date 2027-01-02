package com.svartifoss.snfell.watch.view.face

import android.graphics.Typeface
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.AodClockArc
import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.AodMiniButtons
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.watch.theme.GoogleSansFamily

/**
 * What the always-on screen of any layout can have besides what the layout itself draws: previous,
 * play and next at its foot where it has none ([AodTransportRow]), and the date, the battery and the
 * paused mark beside the small clock ([AodClockNotes]). The layouts with a large clock write those
 * over its digits by themselves.
 *
 * The host draws it over every one of them, so a new layout has all of it without a line of its own.
 */
@Composable
internal fun AmbientExtras(state: NowPlayingFaceState) {
    if (!state.ambient) return
    BoxWithConstraints(Modifier.fillMaxSize(), contentAlignment = AbsoluteAlignment.TopLeft) {
        val screen = minOf(maxWidth, maxHeight)
        if (state.ambientTransportTop != null) AmbientTransportRow(state, screen)
        state.ambientSmallClock?.let { AmbientClockSides(state, it, screen) }
    }
}

/** The small clock of the host, which is a View: how wide it is and what it stands on, in dp. */
data class AmbientSmallClock(val width: Float, val baseline: Float, val size: Float)

@Composable
private fun AmbientTransportRow(state: NowPlayingFaceState, screen: Dp) {
    val round = LocalConfiguration.current.isScreenRound
    val intensity = state.ambientIntensity.coerceIn(.2f, 1f)
    val tint = Color(state.ambientTint)
    val diameter = AodTransportRow.diameterDp(screen.value)
    for (index in 0 until AodTransportRow.COUNT) {
        Box(
                Modifier
                        .absoluteOffset((AodTransportRow.centreXDp(screen.value, index) - diameter / 2f).dp,
                                (AodTransportRow.centreYDp(screen.value, index, round) - diameter / 2f).dp)
                        .ambientControl(AmbientControl.transport(index))
                        .size(diameter.dp)
                        // Over black the lines of the layout end at the button. Over a cover there
                        // are none down there, and the cover is seen inside it.
                        .then(if (state.ambientCoverBehind) Modifier
                                else Modifier.background(Color.Black, CircleShape))
                        .border(AodMiniButtons.OUTLINE_DP.dp,
                                tint.copy(alpha = AodMiniButtons.OUTLINE_ALPHA * intensity), CircleShape),
                contentAlignment = Alignment.Center
        ) {
            val ink = tint.copy(alpha = AodMiniButtons.ICON_ALPHA * intensity)
            val size = Modifier.size((diameter * AodTransportRow.GLYPH_FRACTION).dp)
            val own: ImageBitmap? = when (index) {
                AodTransportRow.PREVIOUS -> state.leftActionIcon
                AodTransportRow.NEXT -> state.rightActionIcon
                else -> null
            }
            if (own != null) Icon(own, null, size, ink)
            else Icon(painterResource(when {
                index == AodTransportRow.PREVIOUS -> commonR.drawable.action_skip_prev
                index == AodTransportRow.NEXT -> commonR.drawable.action_skip_next
                state.playing -> commonR.drawable.action_pause
                else -> commonR.drawable.action_play
            }), null, size, ink)
        }
    }
}

/** The date and the battery at the sides of the small clock, along the glass. */
@Composable
private fun AmbientClockSides(state: NowPlayingFaceState, clock: AmbientSmallClock, screen: Dp) {
    val notes = state.ambientClockNotes
    if (notes.isEmpty) return
    val round = LocalConfiguration.current.isScreenRound
    val arc = remember { AodClockArc() }
    val typeface by LocalFontFamilyResolver.current.resolve(GoogleSansFamily)
    val color = Color(state.ambientTint).copy(alpha = CLOCK_SIDES_ALPHA * state.ambientIntensity.coerceIn(.2f, 1f))
    Canvas(Modifier.fillMaxSize()) {
        drawIntoCanvas {
            arc.draw(it.nativeCanvas, notes, size.width / 2f, screen.toPx() / 2f, clock.baseline.dp.toPx(),
                    clock.width.dp.toPx(), (clock.size * AodClockArc.SIZE).dp.toPx(), typeface as? Typeface, color.toArgb(), round,
                    reach = screen.toPx() / 2f - AmbientGeometry.EDGE_MARGIN_DP.dp.toPx())
        }
    }
}

/** The same as one line over the large clock of a screen that is drawn in Compose. */
@Composable
internal fun AmbientNotesOverClock(state: NowPlayingFaceState, modifier: Modifier = Modifier) {
    val notes = state.ambientClockNotes
    if (notes.isEmpty) return
    val ink = Color(state.ambientTint).copy(alpha = CLOCK_SIDES_ALPHA * state.ambientIntensity.coerceIn(.2f, 1f))
    Row(modifier, verticalAlignment = Alignment.CenterVertically) {
        val said = notes.lines.first()
        if (notes.paused) {
            Canvas(Modifier.padding(end = if (said.isEmpty()) 0.dp else 5.dp).size(6.dp, 8.dp)) {
                val bar = Size(size.width * .36f, size.height)
                drawRect(ink, Offset.Zero, bar)
                drawRect(ink, Offset(size.width - bar.width, 0f), bar)
            }
        }
        if (said.isNotEmpty()) {
            Text(said, color = ink, fontSize = NOTES_SP.sp, fontFamily = GoogleSansFamily, maxLines = 1)
        }
    }
}

/** The artist, also while the line of it would say that the song is paused: the mark at the clock does. */
internal val NowPlayingFaceState.ambientArtist: String
    get() = if (ambientClockNotes.paused && showsPausedStatus) song?.artist ?: artist else artist

private const val CLOCK_SIDES_ALPHA = .55f
private const val NOTES_SP = 11
