package com.svartifoss.snfell.watch.view.face

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import com.svartifoss.snfell.common.AmbientRoom
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.watch.view.TouchTargets

/** A button that the always-on screen draws. */
internal sealed interface AmbientControl {
    data object Previous : AmbientControl
    data object PlayPause : AmbientControl
    data object Next : AmbientControl
    data object UpNext : AmbientControl

    /** A mini button, by its [com.svartifoss.snfell.common.ScreenButtons] slot. */
    data class Mini(val slotCode: Int) : AmbientControl

    companion object {
        /** The playback button at [index] of [AodTransportRow]. */
        fun transport(index: Int): AmbientControl = when (index) {
            AodTransportRow.PREVIOUS -> Previous
            AodTransportRow.PLAY -> PlayPause
            else -> Next
        }
    }
}

/** Where a button was drawn. */
internal data class AmbientPlace(val control: AmbientControl, val bounds: Rect)

/**
 * Where the buttons of the always-on screen are.
 *
 * Every layout draws its own ones, and some none, so each says where it put them and nothing else
 * has to know. They are drawings and not buttons: the touch that lands on them is kept from
 * everything on the screen ([com.svartifoss.snfell.watch.view.AmbientTouch]), and the player asks
 * here what was under it.
 */
internal class AmbientControls {
    private val drawn = LinkedHashMap<AmbientControl, Rect>()

    /** All of them, moved by where the face itself is. */
    fun places(x: Float, y: Float): List<AmbientPlace> =
            drawn.map { (control, bounds) -> AmbientPlace(control, bounds.translate(x, y)) }

    fun put(control: AmbientControl, bounds: Rect) {
        drawn[control] = bounds
    }

    fun remove(control: AmbientControl) {
        drawn.remove(control)
    }

    companion object {
        /** The button under a finger at ([x], [y]), or null beside all of them. Each answers to
         *  [finger] pixels around its middle, as on the player. */
        fun at(places: List<AmbientPlace>, x: Float, y: Float, finger: Float): AmbientControl? =
                TouchTargets.nearest(places.map { (_, bounds) ->
                    TouchTargets.Spot(x - bounds.center.x, y - bounds.center.y, bounds.width, bounds.height)
                }, finger)?.let { places[it].control }
    }
}

/** Given by the player while it shows a face. A screenshot or a preview has none. */
internal val LocalAmbientControls = staticCompositionLocalOf<AmbientControls?> { null }

/** Says that [control] is drawn here, for as long as it is. */
@Composable
internal fun Modifier.ambientControl(control: AmbientControl): Modifier {
    val controls = LocalAmbientControls.current
    DisposableEffect(controls, control) {
        onDispose { controls?.remove(control) }
    }
    return if (controls == null) this
    else onGloballyPositioned { controls.put(control, it.boundsInRoot()) }
}

/**
 * Keeps an always-on screen clear of the mini buttons below it, see [AmbientRoom]. For the whole of
 * the screen after its own black, or for a part of it, and then [screen] says how large that is.
 */
internal fun Modifier.ambientRoom(state: NowPlayingFaceState, style: String, screen: Dp? = null): Modifier {
    val place = AmbientRoom.of(style, state.ambientRowTop, state.textBlockPosition,
            notes = !state.ambientClockNotes.isEmpty)
    if (place == AmbientRoom.WHOLE) return this
    return graphicsLayer {
        transformOrigin = TransformOrigin(.5f, 0f)
        scaleX = place.scale
        scaleY = place.scale
        translationY = place.shift * (screen?.toPx() ?: size.height)
    }
}
