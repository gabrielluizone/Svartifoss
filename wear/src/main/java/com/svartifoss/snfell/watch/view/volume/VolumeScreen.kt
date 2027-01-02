package com.svartifoss.snfell.watch.view.volume

import android.graphics.Bitmap
import android.graphics.Typeface
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MeterShape
import com.svartifoss.snfell.common.PanelPlace
import com.svartifoss.snfell.common.PhoneAudioBlock
import com.svartifoss.snfell.common.TransportRow
import com.svartifoss.snfell.common.TOUCH_TARGET_DP
import com.svartifoss.snfell.common.VolumePanelPlaces
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.watch.view.CircularVolumeBar
import com.svartifoss.snfell.watch.view.VolumeLayout
import com.svartifoss.snfell.watch.view.VolumeStyle
import com.svartifoss.snfell.watch.view.panel.LocalGroundPicture
import com.svartifoss.snfell.watch.view.panel.PanelAppearance
import com.svartifoss.snfell.watch.view.panel.PanelBackdrop
import com.svartifoss.snfell.watch.view.panel.PanelCenterPlayPauseTarget
import com.svartifoss.snfell.watch.view.panel.PanelControl
import com.svartifoss.snfell.watch.view.panel.PanelReadout
import com.svartifoss.snfell.watch.view.panel.PanelReadoutText
import com.svartifoss.snfell.watch.view.panel.PanelScaffold
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The dedicated volume screen: the user's *configured* volume panel, drawn by the same
 * [CircularVolumeBar] the transient overlay uses, over the Shared panel appearance backdrop and in
 * the album's colours.
 *
 * The arc is draggable here, as it is on the player. It claims the gesture only inside its own
 * band (`isTouchOnArc`) and takes the touch stream with `requestDisallowInterceptTouchEvent`, so a
 * drag on the arc scrubs the volume while a swipe anywhere else still dismisses the screen. That is
 * the sharing the first version refused to attempt - it turned touch off entirely, which fixed a
 * collision nobody had by removing the control everybody reaches for first.
 *
 * Everything stands where that overlay keeps it: the glyphs and the percentage come from
 * [VolumePanelPlaces], which both read, and the glyphs are the overlay's own. A style that draws its
 * own buttons keeps them here, since these can be pressed.
 */
@Composable
fun VolumeScreen(
        volume: Float,
        appearance: PanelAppearance,
        backdrop: PanelBackdrop,
        albumArt: Bitmap?,
        showBackdrop: Boolean = true,
        screenFace: String,
        themeAccentColor: Int,
        uiTypeface: Typeface?,
        onVolumeChange: (Float) -> Unit,
        onStep: (Float) -> Unit,
        onTogglePlayPause: () -> Unit,
        onDismiss: () -> Unit,
        /** Why the phone may not be heard, which the readout shows as a glyph - see
         *  [PanelReadout.applyAudioBlock]. */
        audioBlock: PhoneAudioBlock = PhoneAudioBlock.NONE
) {
    PanelScaffold(appearance, backdrop, albumArt, showBackdrop, onDismiss) {
        val configuration = LocalConfiguration.current
        val width = configuration.screenWidthDp.toFloat()
        val height = configuration.screenHeightDp.toFloat()
        val layout = VolumeLayout.fromPref(appearance.volumeLayout)
        val style = VolumeStyle.fromPref(appearance.volumeStyle)
        val skin = PanelSkins.of(appearance.volumeStyle)
        val colors = PanelColors(appearance.triad.primary, appearance.triad.secondary,
                appearance.triad.tertiary)
        // The overlay asks the same of the bar, whatever its layout.
        val centered = screenFace in TransportRow.faces
        val readout = VolumePanelPlaces.readout(layout.token, centered, width, height)
        val louder: PanelPlace
        val quieter: PanelPlace
        if (skin == null) {
            louder = VolumePanelPlaces.louder(layout.token, centered, width, height)
            quieter = VolumePanelPlaces.quieter(layout.token, centered, width, height)
        } else {
            louder = VolumePanelPlaces.louderButton(layout.token, centered, width, height)
            quieter = VolumePanelPlaces.quieterButton(layout.token, centered, width, height)
        }
        // A plate has the room between its buttons, or the inside of the halo.
        val plateRoom = with(LocalDensity.current) {
            when {
                abs(louder.y - readout.y) < MeterShape.VOLUME_STEP_DP ->
                    (louder.x * 2f - MeterShape.VOLUME_STEP_DP).dp.roundToPx()
                layout == VolumeLayout.HALO ->
                    (VolumePanelPlaces.haloRadius(min(width, height)) * 2f - 30f).dp.roundToPx()
                else -> 0
            }
        }

        val ground = LocalGroundPicture.current
        AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { CircularVolumeBar(it) },
                update = { bar ->
                    bar.skin = skin
                    bar.barStyle = style
                    bar.barLayout = layout
                    bar.centeredMeter = centered
                    bar.thickness = appearance.volumeThickness
                    bar.progressColor = appearance.triad.primary
                    bar.secondaryColor = appearance.triad.secondary
                    bar.tertiaryColor = appearance.triad.tertiary
                    bar.ground = ground
                    // Assigned before the callback so the first frame's write cannot be reported
                    // back to the phone as if the user had made it.
                    bar.volume = volume
                    bar.onVolumeChanged = onVolumeChange
                })

        val percent = (volume * 100).roundToInt()
        PanelReadoutText(
                style = appearance.readoutStyle,
                content = stringResource(R.string.volume_percent_format, percent),
                accentColor = appearance.triad.primary,
                secondaryColor = appearance.triad.secondary,
                themeAccentColor = themeAccentColor,
                screenFace = screenFace,
                typeface = uiTypeface,
                modifier = Modifier
                        .align(Alignment.Center)
                        .offset(readout.x.dp, readout.y.dp),
                afterStyle = {
                    if (skin != null) PanelReadout.applySkinPlate(it, skin, colors, plateRoom)
                    PanelReadout.applyAudioBlock(it, audioBlock, percent)
                })

        // Where the panel is a group round the middle, its glyphs are close to the percentage.
        val group = centered && layout == VolumeLayout.METER
        PanelCenterPlayPauseTarget(
                onClick = onTogglePlayPause,
                modifier = Modifier.align(Alignment.Center).offset(readout.x.dp, readout.y.dp),
                size = if (group) 48.dp else 64.dp)

        // A skin's own buttons stand clear of every meter.
        fun lean(glyph: PanelPlace) =
                if (skin == null) VolumePanelPlaces.lean(layout.token, glyph) else PanelPlace.MIDDLE
        PanelControl(
                icon = if (skin == null) commonR.drawable.volume_icon_up_outline else commonR.drawable.action_volume_up,
                description = stringResource(R.string.action_name_volume_up),
                place = louder,
                glyph = VolumePanelPlaces.GLYPH_DP.dp,
                size = MeterShape.VOLUME_STEP_DP.dp,
                target = TOUCH_TARGET_DP.dp,
                lean = lean(louder),
                colors = colors,
                skin = skin,
                ink = style.glyphInk,
                onClick = { onStep(VOLUME_STEP) })
        PanelControl(
                icon = if (skin == null) commonR.drawable.volume_icon_down_outline else commonR.drawable.action_volume_down,
                description = stringResource(R.string.action_name_volume_down),
                place = quieter,
                glyph = VolumePanelPlaces.GLYPH_DP.dp,
                size = MeterShape.VOLUME_STEP_DP.dp,
                target = TOUCH_TARGET_DP.dp,
                lean = lean(quieter),
                colors = colors,
                skin = skin,
                ink = style.glyphInk,
                onClick = { onStep(-VOLUME_STEP) })
    }
}
