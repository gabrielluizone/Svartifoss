package com.svartifoss.snfell.watch.view.face

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.TransportColors
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.glass.GlassRowTints
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassSheet
import com.svartifoss.snfell.common.scene.SceneButtons
import com.svartifoss.snfell.common.scene.SceneMath
import com.svartifoss.snfell.watch.view.glass.glass
import com.svartifoss.snfell.watch.view.rememberDrawnProgress

/** Whether the playback buttons are to be seen. They answer to a finger either way. */
internal val NowPlayingFaceState.showsButtons: Boolean
    get() = showControls && screenTheme.tokens.iconAlpha > 0f

/**
 * The playback buttons of a layout that is drawn once for both apps, in the room its [SceneButtons]
 * leave for them: play with the progress inside its edge, and a pill for previous and next.
 *
 * Play is not in the middle of the screen, so it does what its mark shows whatever a tap in the
 * middle is assigned to, and at once, since there is no second tap to wait for.
 */
@Composable
internal fun SceneControls(
        face: String, buttons: SceneButtons, screen: Dp,
        state: NowPlayingFaceState, listener: NowPlayingFaceListener
) {
    val scale = screen.value / SceneMath.SIZE
    val shown = state.showsButtons
    val look = TransportRow.glass(face, state.transportStyle)?.takeIf { shown }
    val sheet = TransportRow.sheet(face, state.transportStyle)?.takeIf { shown }
    val tints = remember(look, state.accentColor) {
        look?.let { GlassRowTints(it.tone, state.accentColor) }
    }
    val colors = state.transportColors(face)
    val iconScale = scale * state.screenTheme.tokens.iconScale

    Box(Modifier.size(screen), contentAlignment = AbsoluteAlignment.TopLeft) {
        val pill = buttons.steps
        val sides = tints?.at(0f)?.first()
        if (sheet != null) {
            TransportSheet(sheet, remember(buttons, scale) { GlassSheet.scene(buttons, scale) }, screen, state)
        }
        Box(Modifier.lies(pill, scale).then(when {
            look != null && sides != null -> Modifier.glass(state.glassBehind, look.style,
                    pill.atItsCorner(scale), { sides })
            shown -> Modifier.painted(colors.sideFill, colors.sideLine, RoundedCornerShape(50))
            else -> Modifier
        }))
        for (next in listOf(false, true)) {
            val area = buttons.touch(next, scale)
            FaceTapTarget(
                    width = (area.width * scale).dp, height = (area.height * scale).dp, shape = RectangleShape,
                    modifier = Modifier.absoluteOffset((area.left * scale).dp, (area.top * scale).dp),
                    background = Color.Transparent, label = transportStepLabel(state, next),
                    onClick = if (next) listener::onSkipNextTap else listener::onSkipPreviousTap,
                    onLongClick = if (next) listener::onSkipNextHold else listener::onSkipPreviousHold
            ) {
                if (shown) {
                    TransportStepIcon(state, next, Color(sides?.ink ?: colors.sideInk),
                            (buttons.stepIcon * iconScale).dp,
                            Modifier.absoluteOffset(((buttons.stepX(next) - area.centerX) * scale).dp),
                            ground = colors.sideFill.takeIf { sides == null })
                }
            }
        }

        val play = buttons.play
        // The button keeps its shape, so with two tones of glass its colour says what it is doing.
        val turned = animateFloatAsState(if (state.playing) 1f else 0f, label = "scenePlay")
        fun ink() = Color(tints?.at(turned.value)?.get(1)?.shownInk ?: colors.ink)
        FaceTapTarget(
                width = (play.width * scale).dp, height = (play.height * scale).dp, shape = CircleShape,
                modifier = Modifier.absoluteOffset((play.left * scale).dp, (play.top * scale).dp),
                background = if (shown && look == null) Color(colors.fill) else Color.Transparent,
                borderColor = if (shown && look == null) Color(colors.line) else Color.Transparent,
                borderWidth = TransportColors.LINE_DP.dp,
                label = stringResource(if (state.playing) R.string.action_name_pause else R.string.action_name_play),
                onClick = listener::onPlayButtonTap,
                skin = if (look == null || tints == null) Modifier else {
                    Modifier.glass(state.glassBehind, look.style, play.atItsCorner(scale), { tints.at(turned.value)[1] })
                }
        ) {
            if (shown) {
                if (state.showInternalProgress) {
                    val heard = Color(SceneButtons.heard(colors, state.progressColor))
                    PlayRing(state, (buttons.ring * scale).dp, (SceneButtons.RING_WIDTH * scale).dp,
                            rest = ::ink, heard = { if (look == null) heard else ink() })
                }
                PlayPauseIcon(state, tint = { ink().copy(alpha = state.screenTheme.tokens.iconAlpha) },
                        size = (buttons.playIcon * iconScale).dp,
                        ground = colors.fill.takeIf { look == null })
            }
        }
    }
}

/** The colours are read while drawing, as those of glass turn with the button. */
@Composable
private fun PlayRing(state: NowPlayingFaceState, radius: Dp, width: Dp, rest: () -> Color, heard: () -> Color) {
    val progress = rememberDrawnProgress(state.progress, label = "scenePlayRing")
    Canvas(Modifier.fillMaxSize()) {
        val line = Stroke(width.toPx(), cap = StrokeCap.Round)
        val reach = radius.toPx()
        drawCircle(rest().copy(alpha = SceneButtons.RING_REST), reach, style = line)
        // A stream is always at its end, as in the drawings.
        drawArc(heard(), -90f, 360f * (if (state.live) 1f else progress.value), useCenter = false,
                topLeft = center - Offset(reach, reach), size = Size(reach * 2f, reach * 2f), style = line)
    }
}

private fun Modifier.lies(area: GlassShape, scale: Float): Modifier =
        absoluteOffset((area.left * scale).dp, (area.top * scale).dp)
                .size((area.width * scale).dp, (area.height * scale).dp)

/** The same shape in dp of the watch, from the corner of the element that is made of it. */
private fun GlassShape.atItsCorner(scale: Float): GlassShape =
        GlassShape(0f, 0f, width * scale, height * scale,
                topLeft * scale, topRight * scale, bottomRight * scale, bottomLeft * scale)
