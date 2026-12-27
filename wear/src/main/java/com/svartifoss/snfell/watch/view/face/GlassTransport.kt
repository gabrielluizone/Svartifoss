package com.svartifoss.snfell.watch.view.face

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.absoluteOffset
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CenterTouchSize
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.glass.GlassLook
import com.svartifoss.snfell.common.glass.GlassRow
import com.svartifoss.snfell.common.glass.GlassRowTints
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.glass.GlassSpring
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.glass.glass
import kotlin.math.roundToInt

/**
 * The playback buttons of Glance and KitKat in glass. They lie apart while the music plays and run
 * together into one piece when it pauses, and a button under the finger grows into the room of the
 * one beside it. [GlassRow] says where everything is, for the phone's picture of the layout too.
 *
 * What answers to a finger lies still while the glass moves, so a button on its way is never missed.
 */
@Composable
internal fun GlassTransport(
        look: GlassLook, layout: TransportRow.Layout, screen: Dp,
        state: NowPlayingFaceState, listener: NowPlayingFaceListener
) {
    val tokens = state.screenTheme.tokens
    val visible = state.showControls && tokens.iconAlpha > 0f
    val tints = remember(look, state.accentColor) { GlassRowTints(look.tone, state.accentColor) }
    val open = animateFloatAsState(
            targetValue = if (state.playing) 1f else 0f,
            animationSpec = if (WatchMotion.decoration) {
                spring(GlassSpring.DAMPING, GlassSpring.STIFFNESS)
            } else {
                snap()
            },
            label = "glassOpen")
    val press = rememberTransportPressGroup(NO_WIDTHS)
    val moves = remember(press) {
        derivedStateOf {
            Moves(steps(open.value), steps(press.progress(TransportPressLayout.PREVIOUS)),
                    steps(press.progress(TransportPressLayout.CENTRE)),
                    steps(press.progress(TransportPressLayout.NEXT)))
        }
    }
    val buttons = remember(layout, screen, moves) {
        derivedStateOf {
            val (parted, previous, middle, next) = moves.value
            GlassRow.buttons(layout, screen.value, parted, previous, middle, next)
        }
    }
    val touch = remember(layout, screen) { GlassRow.touch(layout, screen.value) }

    Box(Modifier.size(screen).then(if (!visible) Modifier else {
        Modifier.glass(state.glassBehind) { place ->
            buttons.value.orders(look.style, tints.at(moves.value.open), place)
        }
    }), contentAlignment = AbsoluteAlignment.TopLeft) {
        var pressed by remember { mutableStateOf(false) }
        TransportPressEffect(press, TransportPressLayout.CENTRE, pressed)
        val label = stringResource(if (state.playing) R.string.action_name_pause else R.string.action_name_play)
        Box(Modifier.lies(touch[1])
                .semantics {
                    contentDescription = label
                    role = Role.Button
                    onClick {
                        listener.onPlayPauseTap()
                        true
                    }
                }, contentAlignment = Alignment.Center) {
            if (visible) {
                PlayPauseIcon(state,
                        tint = {
                            Color(tints.at(moves.value.open)[1].shownInk).copy(alpha = tokens.iconAlpha)
                        },
                        size = screen * layout.centerSize * .5f * tokens.iconScale,
                        modifier = Modifier.on(touch[1]) { buttons.value.middle })
            }
            // A circle that the user made smaller than usual leaves the rest to the sides.
            CenterTouchTarget(state.centerTouchScale, listener,
                    whole = state.centerTouchScale >= CenterTouchSize.DEFAULT / 100f,
                    onPressed = { pressed = it })
        }
        for (next in listOf(false, true)) {
            val area = touch[if (next) 2 else 0]
            GlassStep(state, listener, next, press, Modifier.lies(area)) {
                if (visible) {
                    TransportStepIcon(state, next, Color(tints.at(0f)[0].ink),
                            screen * layout.stepSize * .5f * tokens.iconScale,
                            Modifier.on(area) { if (next) buttons.value.next else buttons.value.previous })
                }
            }
        }
    }
}

/** Previous or next, without anything of its own to be seen but the icon. */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun GlassStep(
        state: NowPlayingFaceState, listener: NowPlayingFaceListener, next: Boolean,
        press: TransportPressGroup, modifier: Modifier, icon: @Composable () -> Unit
) {
    val interaction = remember { MutableInteractionSource() }
    val pressed by interaction.collectIsPressedAsState()
    TransportPressEffect(press,
            if (next) TransportPressLayout.NEXT else TransportPressLayout.PREVIOUS, pressed)
    val label = transportStepLabel(state, next)
    Box(modifier
            .combinedClickable(
                    interactionSource = interaction, indication = null, role = Role.Button,
                    onClick = if (next) listener::onSkipNextTap else listener::onSkipPreviousTap,
                    onLongClick = if (next) listener::onSkipNextHold else listener::onSkipPreviousHold)
            .semantics { contentDescription = label },
            contentAlignment = Alignment.Center) { icon() }
}

private fun Modifier.lies(area: GlassShape): Modifier =
        absoluteOffset(area.left.dp, area.top.dp).size(area.width.dp, area.height.dp)

/** Keeps an icon in the middle of its piece of glass, which moves within the [area] it lies in. */
private fun Modifier.on(area: GlassShape, piece: () -> GlassShape): Modifier = graphicsLayer {
    val on = piece()
    translationX = (on.centerX - area.centerX).dp.toPx()
    translationY = (on.centerY - area.centerY).dp.toPx()
}

private data class Moves(val open: Float, val previous: Float, val middle: Float, val next: Float)

/** In steps too small to be seen, so that the last faint swings of a spring draw nothing. */
private fun steps(value: Float): Float = (value * 100f).roundToInt() / 100f

/** The press group shares out widths for a row whose buttons are laid out, which these are not. */
private val NO_WIDTHS = List(TransportPressLayout.SLOTS) { 0f }
