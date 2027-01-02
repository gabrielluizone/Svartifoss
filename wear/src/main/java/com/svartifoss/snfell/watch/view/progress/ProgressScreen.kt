package com.svartifoss.snfell.watch.view.progress

import android.graphics.Bitmap
import android.graphics.Typeface
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.runtime.remember
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.svartifoss.snfell.common.PlaybackSpeeds
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.wear.compose.material3.Icon
import androidx.wear.compose.material3.Text
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.PanelPlace
import com.svartifoss.snfell.common.PanelRoom
import com.svartifoss.snfell.common.SeekMarkerVisibility
import com.svartifoss.snfell.common.SeekPanelPlaces
import com.svartifoss.snfell.common.ProgressShape
import com.svartifoss.snfell.common.R as commonR
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.PanelSkins
import com.svartifoss.snfell.common.panel.SeekSkinMeter
import com.svartifoss.snfell.watch.view.CircularProgressSeekBar
import com.svartifoss.snfell.watch.view.OverlayProgressMeter
import com.svartifoss.snfell.watch.view.ProgressRingLayout
import com.svartifoss.snfell.watch.view.RingStyle
import com.svartifoss.snfell.watch.view.panel.LocalGroundPicture
import com.svartifoss.snfell.watch.view.panel.PanelAppearance
import com.svartifoss.snfell.watch.view.panel.PanelBackdrop
import com.svartifoss.snfell.watch.view.panel.PanelCenterPlayPauseTarget
import com.svartifoss.snfell.watch.view.panel.PanelControl
import com.svartifoss.snfell.watch.view.panel.PanelReadout
import com.svartifoss.snfell.watch.view.panel.PanelReadoutText
import com.svartifoss.snfell.watch.view.panel.fitInto
import com.svartifoss.snfell.watch.view.panel.PanelScaffold
import com.svartifoss.snfell.watch.view.panel.onGround
import com.svartifoss.snfell.watch.view.panel.skinButton
import com.svartifoss.snfell.watch.view.panel.skinRow
import java.util.Locale
import kotlin.math.min

/**
 * The dedicated progress screen: the user's *configured* seek panel plus focused relative-seek
 * controls. It repeats play/pause only as the primary player's familiar invisible centre tap.
 *
 * Built the same way as [com.svartifoss.snfell.watch.view.volume.VolumeScreen] and for the same
 * reasons - see its doc. The ring is the real [CircularProgressSeekBar] in the chosen ring style
 * and layout, over the Shared panel appearance backdrop, in the album's colours; the earlier
 * version drew a fixed-accent circle of its own in the middle of a black screen, which both
 * ignored every Panels setting and sat exactly where a swipe back lands.
 */
@Composable
fun ProgressScreen(
        state: ProgressUiState,
        /** What the centre readout shows: the position being chosen, if one is. */
        livePositionMs: Long,
        /** What the ring is fed: always the real playback position, because its drag marker draws
         *  from it. See `ProgressActivity` for why the two differ. */
        ringPositionMs: Long,
        appearance: PanelAppearance,
        backdrop: PanelBackdrop,
        albumArt: Bitmap?,
        showBackdrop: Boolean = true,
        screenFace: String,
        themeAccentColor: Int,
        uiTypeface: Typeface?,
        onSeekPreview: (Float) -> Unit,
        onSeekFinished: (Float) -> Unit,
        onSeekCancelled: () -> Unit,
        /** True while the drag sits in the ring's cancel zone. */
        cancelArmed: Boolean,
        onCancelArmedChanged: (Boolean) -> Unit,
        onTogglePlayPause: () -> Unit,
        onSkipBy: (Long) -> Unit,
        onCycleSpeed: () -> Unit,
        onDismiss: () -> Unit,
        /** The speed to show: the one a press just chose, else the reported one. */
        shownSpeed: Float = state.speed,
        /** Whether the fine speed control is open over the screen - see [FineSpeedPanel]. */
        fineSpeedOpen: Boolean = false,
        onOpenFineSpeed: () -> Unit = {},
        onCloseFineSpeed: () -> Unit = {},
        onStepSpeed: (Int) -> Unit = {},
        onResetSpeed: () -> Unit = {}
) {
    PanelScaffold(appearance, backdrop, albumArt, showBackdrop, onDismiss) {
        val configuration = LocalConfiguration.current
        val screenWidth = configuration.screenWidthDp.dp
        val diameter = min(configuration.screenWidthDp, configuration.screenHeightDp).toFloat()

        fun fractionOf(positionMs: Long) = if (state.durationMs > 0L) {
            (positionMs.toFloat() / state.durationMs).coerceIn(0f, 1f)
        } else 0f

        val fraction = fractionOf(livePositionMs)
        val ringFraction = fractionOf(ringPositionMs)
        val customMeter = appearance.seekLayout !in SeekPanelPlaces.EDGE_LAYOUTS
        // A layout's seek style draws the meter, the time's plate and every control here.
        val skin = PanelSkins.of(appearance.readoutStyle)
        val skinColors = PanelColors(appearance.triad.primary, appearance.triad.secondary,
                appearance.triad.tertiary)
        // Where the player's panel keeps the time, with this screen's controls round the meter.
        val readoutY = SeekPanelPlaces.readoutY(appearance.seekLayout).dp
        val controls = SeekPanelPlaces.controls(appearance.seekLayout, diameter, plated = skin != null)
        val stepTarget = SeekPanelPlaces.stepTarget(appearance.seekLayout, diameter, plated = skin != null)
        val plateWidth = with(LocalDensity.current) { (screenWidth * PLATE_WIDTH_FRACTION).roundToPx() }

        val ground = LocalGroundPicture.current
        AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { CircularProgressSeekBar(it) },
                update = { ring ->
                    ring.ground = ground
                    ring.ringStyle = RingStyle.fromPref(appearance.progressStyle)
                    ring.panelStyle =
                            RingStyle.WAVE.takeIf { appearance.seekLayout == "edge_wave" }
                    ring.panelSkin =
                            skin.takeIf { SeekSkinMeter.drawsRing(appearance.seekLayout) }
                    ring.ringLayout = ProgressRingLayout.fromPref(appearance.progressLayout)
                    ring.gradientEnabled = appearance.progressGradient
                    ring.weightScale = ProgressShape.weightScale(appearance.progressWeight)
                    ring.trackDurationMs = state.durationMs
                    // A wave ring travels while the music plays, here as on the player.
                    ring.playing = state.playing
                    ring.setPaletteColors(
                            appearance.triad.primary,
                            appearance.triad.secondary,
                            appearance.triad.tertiary)
                    ring.markerVisibility =
                            SeekMarkerVisibility.fromPreference(appearance.seekMarker)
                    ring.edgeStrokeScale = SeekPanelPlaces.edgeStroke(appearance.seekLayout)
                    // Offered whatever the session claims: an ignored seek is a harmless no-op the
                    // clock's next check undoes, while withholding it on a bit that is routinely
                    // under-reported loses the control entirely - the rule the queue tap and the
                    // lyrics screen's tap-to-seek already follow.
                    ring.seekable = state.durationMs > 0L
                    ring.touchSeekingEnabled = state.durationMs > 0L
                    ring.onSeekPreview = onSeekPreview
                    ring.onSeekFinished = onSeekFinished
                    ring.onSeekCancelled = onSeekCancelled
                    ring.onCancelArmedChanged = onCancelArmedChanged
                    ring.progress = ringFraction
                    // The ring is the meter only for the edge layouts; the others hand the drawing
                    // to OverlayProgressMeter below, exactly as the transient overlay does.
                    ring.alpha = if (customMeter) 0f else 1f
                })

        if (customMeter) {
            AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = {
                        OverlayProgressMeter(it).apply {
                            // Display only - the ring underneath owns the drag.
                            isClickable = false
                            isFocusable = false
                            visibility = View.VISIBLE
                        }
                    },
                    update = { meter ->
                        meter.ground = ground
                        meter.progress = fraction
                        meter.setSong(state.title, state.artist, state.durationMs)
                        meter.accentColor = appearance.triad.primary
                        meter.secondaryColor = appearance.triad.secondary
                        meter.tertiaryColor = appearance.triad.tertiary
                        meter.skin = skin
                        meter.mode = OverlayProgressMeter.Mode.of(appearance.seekLayout)
                        meter.playing = state.playing
                    })
        }

        // "split"/"stacked_pill" stack the target over the total; every other style is the single
        // position, matching applySeekOverlayStyle.
        val readout = when (appearance.readoutStyle) {
            "split", "stacked_pill" ->
                formatDuration(livePositionMs) + "\n" + formatDuration(state.durationMs)
            else -> formatDuration(livePositionMs)
        }
        // The readout gives way to a cancel glyph while the drag is inside the zone: leaving it up
        // would keep advertising a destination the release is about to discard. Same swap the
        // player makes - see `MainActivity.showSeekCancelAffordance`.
        Box(
                modifier = Modifier.align(Alignment.Center).offset(y = readoutY),
                contentAlignment = Alignment.Center
        ) {
            AnimatedVisibility(visible = !cancelArmed, enter = fadeIn(), exit = fadeOut()) {
                PanelReadoutText(
                        style = appearance.readoutStyle,
                        content = readout,
                        accentColor = appearance.triad.primary,
                        secondaryColor = appearance.triad.secondary,
                        themeAccentColor = themeAccentColor,
                        screenFace = screenFace,
                        typeface = uiTypeface,
                        modifier = Modifier.fitInto(
                                SeekPanelPlaces.readoutRoom(appearance.seekLayout, diameter).dp),
                        afterStyle = { view ->
                            skin?.let {
                                PanelReadout.applySkinPlate(view, it, skinColors, plateWidth)
                            }
                        })
            }
            AnimatedVisibility(
                    visible = cancelArmed,
                    enter = fadeIn() + scaleIn(initialScale = CANCEL_GLYPH_ENTER_SCALE),
                    exit = fadeOut() + scaleOut(targetScale = CANCEL_GLYPH_ENTER_SCALE)
            ) {
                Icon(
                        painter = painterResource(commonR.drawable.action_close),
                        contentDescription = stringResource(R.string.progress_screen_cancel_seek),
                        tint = onGround(Color(PanelReadout.liftedAccent(appearance.triad.tertiary))),
                        modifier = Modifier.size(CANCEL_GLYPH_SIZE))
            }
        }

        // Drawn after the readout so the otherwise passive TextView cannot swallow the centre tap.
        // It is intentionally invisible; the time itself remains the only centre affordance.
        PanelCenterPlayPauseTarget(
                onClick = onTogglePlayPause,
                modifier = Modifier.align(Alignment.Center).offset(y = readoutY))

        // Track navigation stays on the primary player. Relative seeking is at the two sides, back
        // on the left and forward on the right, clear of the meter: SeekPanelPlaces has a place for
        // each layout. Ten seconds is the largest, the useful default between fine and coarse.
        for (step in SKIPS) {
            for (forward in listOf(false, true)) {
                PanelControl(
                        icon = if (forward) step.forwardIcon else step.backIcon,
                        description = stringResource(if (forward) {
                            R.string.progress_screen_skip_forward
                        } else {
                            R.string.progress_screen_skip_back
                        }, step.seconds),
                        place = step.place(if (forward) controls.forward else controls.back),
                        glyph = if (step.main) MAIN_GLYPH_SIZE else GLYPH_SIZE,
                        size = (if (step.main) SeekPanelPlaces.MAIN_STEP_DP else SeekPanelPlaces.STEP_DP).dp,
                        target = (if (step.main) SeekPanelPlaces.MAIN_STEP_DP else stepTarget).dp,
                        colors = skinColors,
                        skin = skin,
                        onClick = { onSkipBy(step.seconds * (if (forward) 1_000L else -1_000L)) })
            }
        }

        // After the centre's tap, which would take the lower edge of it.
        SpeedChip(
                speed = shownSpeed,
                appearance = appearance,
                place = controls.speed,
                target = SeekPanelPlaces.speedTarget(appearance.seekLayout, diameter, plated = skin != null),
                skin = skin,
                skinColors = skinColors,
                onClick = onCycleSpeed,
                onLongClick = onOpenFineSpeed)

        // Last, so it sits over every control on the screen and takes their taps while open.
        AnimatedVisibility(
                visible = fineSpeedOpen,
                modifier = Modifier.fillMaxSize(),
                enter = fadeIn(),
                exit = fadeOut()
        ) {
            FineSpeedPanel(
                    speed = shownSpeed,
                    appearance = appearance,
                    skin = skin,
                    skinColors = skinColors,
                    onStep = onStepSpeed,
                    onReset = onResetSpeed,
                    onClose = onCloseFineSpeed)
        }
    }
}

/** A layout's plate behind the time keeps to the room between the two sides. */
private const val PLATE_WIDTH_FRACTION = 0.42f

private val CANCEL_GLYPH_SIZE = 40.dp
private const val CANCEL_GLYPH_ENTER_SCALE = 0.7f

/** The skips' glyphs, with the seconds written in them. */
private val GLYPH_SIZE = 26.dp
private val MAIN_GLYPH_SIZE = 34.dp

/** One length of skip, with the pair of glyphs that stand for it. */
private class Skip(
        val seconds: Int,
        val backIcon: Int,
        val forwardIcon: Int,
        val main: Boolean = false,
        val place: (SeekPanelPlaces.Steps) -> PanelPlace
)

private val SKIPS = listOf(
        Skip(5, commonR.drawable.action_replay_5, commonR.drawable.action_forward_5) { it.five },
        Skip(10, commonR.drawable.action_replay_10, commonR.drawable.action_forward_10,
                main = true) { it.ten },
        Skip(30, commonR.drawable.action_reverse_30_seconds,
                commonR.drawable.action_skip_30_seconds) { it.thirty })

/**
 * The speed pill at [place], in a [target] of its own: it is less than half as tall as a finger
 * needs, and the ring and the centre's tap on either side would take every touch beside it.
 *
 * A tap steps the shared ladder ([PlaybackSpeeds.next]); a long press opens the
 * fine control, which is the only way to reach the tenths and the range above 2x - kept off the
 * tap so the one-press habit the quick panel's chip teaches still works here.
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BoxScope.SpeedChip(
        speed: Float,
        appearance: PanelAppearance,
        place: PanelPlace,
        target: PanelRoom,
        skin: PanelSkin?,
        skinColors: PanelColors,
        onClick: () -> Unit,
        onLongClick: () -> Unit
) {
    val fill = PanelReadout.tonalSurface(appearance.triad.primary, .34f)
    val description = stringResource(R.string.progress_screen_speed_description, PlaybackSpeeds.label(speed))
    val surface = if (skin == null) {
        Modifier.clip(RoundedCornerShape(50)).background(Color(fill))
    } else {
        Modifier.skinRow(skin, skinColors).clip(RoundedCornerShape(50))
    }
    val presses = remember { MutableInteractionSource() }
    Box(
            modifier = Modifier
                    .align(Alignment.Center)
                    .offset(target.middle.x.dp, target.middle.y.dp)
                    .size(target.width.dp, target.height.dp)
                    .combinedClickable(interactionSource = presses, indication = null,
                            onClick = onClick, onLongClick = onLongClick)
                    .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
    ) {
        Box(
                modifier = Modifier
                        .offset((place.x - target.middle.x).dp, (place.y - target.middle.y).dp)
                        // Its own size, whatever the target's: a larger font makes it wider.
                        .wrapContentSize(unbounded = true)
                        .then(surface)
                        .indication(presses, LocalIndication.current)
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                contentAlignment = Alignment.Center
        ) {
            Text(
                    text = PlaybackSpeeds.label(speed),
                    color = Color(skin?.ink(skinColors) ?: PanelReadout.contrastingIconColor(fill)),
                    fontSize = 10.sp,
                    maxLines = 1,
                    softWrap = false)
        }
    }
}

/**
 * The fine speed control: the speed large in the middle, a step of a tenth on either side, and a
 * way back to 1x. The crown steps it too while it is open (see `ProgressActivity`), which is the
 * quicker of the two for a long move. A tap on the dimmed ground closes it.
 *
 * Over the screen rather than a screen of its own because it is a detail of this one: the ring
 * and the time stay visible underneath, and closing it lands exactly where it was opened.
 */
@Composable
private fun FineSpeedPanel(
        speed: Float,
        appearance: PanelAppearance,
        skin: PanelSkin?,
        skinColors: PanelColors,
        onStep: (Int) -> Unit,
        onReset: () -> Unit,
        onClose: () -> Unit
) {
    val fill = PanelReadout.tonalSurface(appearance.triad.primary, .34f)
    val onFill = Color(skin?.ink(skinColors) ?: PanelReadout.contrastingIconColor(fill))
    val onButton = Color(skin?.buttonInk(skinColors) ?: PanelReadout.contrastingIconColor(fill))
    val atNormal = kotlin.math.abs(speed - 1f) < 0.001f
    // A stem press closes the control, not the screen under it.
    BackHandler(onBack = onClose)
    Box(
            modifier = Modifier
                    .fillMaxSize()
                    .background(Color(PanelReadout.tonalSurface(appearance.triad.primary, FINE_SPEED_SCRIM_TONE))
                            .copy(alpha = FINE_SPEED_SCRIM_ALPHA))
                    .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onClose),
            contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                    text = stringResource(R.string.quick_tool_speed),
                    color = Color.White.copy(alpha = .7f),
                    fontSize = 12.sp)
            Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(vertical = 6.dp)
            ) {
                FineSpeedButton(
                        glyph = "\u2212",
                        description = stringResource(R.string.progress_screen_speed_slower),
                        enabled = speed > PlaybackSpeeds.FINE_MIN + 0.001f,
                        fill = fill,
                        onFill = onButton,
                        skin = skin,
                        skinColors = skinColors,
                        onClick = { onStep(-1) })
                // A fixed width, so "1×" and "2.75×" leave the two buttons where the finger
                // already is: a row that re-centred on every step moved its own targets.
                Text(
                        text = PlaybackSpeeds.label(speed),
                        color = Color.White,
                        fontSize = 28.sp,
                        textAlign = TextAlign.Center,
                        maxLines = 1,
                        modifier = Modifier
                                .width(FINE_SPEED_VALUE_WIDTH)
                                .semantics { contentDescription = PlaybackSpeeds.label(speed) })
                FineSpeedButton(
                        glyph = "+",
                        description = stringResource(R.string.progress_screen_speed_faster),
                        enabled = speed < PlaybackSpeeds.FINE_MAX - 0.001f,
                        fill = fill,
                        onFill = onButton,
                        skin = skin,
                        skinColors = skinColors,
                        onClick = { onStep(1) })
            }
            val resetSurface = if (skin == null) {
                Modifier
                        .clip(RoundedCornerShape(50))
                        .background(Color(fill).copy(alpha = if (atNormal) .4f else 1f))
            } else {
                Modifier
                        .alpha(if (atNormal) .5f else 1f)
                        .skinRow(skin, skinColors)
                        .clip(RoundedCornerShape(50))
            }
            Box(
                    modifier = resetSurface
                            .clickable(enabled = !atNormal, onClick = onReset)
                            .padding(horizontal = 12.dp, vertical = 5.dp),
                    contentAlignment = Alignment.Center
            ) {
                Text(
                        text = stringResource(R.string.progress_screen_speed_reset),
                        color = onFill.copy(alpha = if (atNormal) .6f else 1f),
                        fontSize = 11.sp)
            }
        }
    }
}

@Composable
private fun FineSpeedButton(
        glyph: String,
        description: String,
        enabled: Boolean,
        fill: Int,
        onFill: Color,
        skin: PanelSkin?,
        skinColors: PanelColors,
        onClick: () -> Unit
) {
    val surface = if (skin == null) {
        Modifier.clip(CircleShape).background(Color(fill).copy(alpha = if (enabled) 1f else .4f))
    } else {
        Modifier.alpha(if (enabled) 1f else .4f).skinButton(skin, skinColors).clip(CircleShape)
    }
    Box(
            modifier = Modifier
                    .size(FINE_SPEED_BUTTON_SIZE)
                    .then(surface)
                    .clickable(enabled = enabled, onClick = onClick)
                    .semantics { contentDescription = description },
            contentAlignment = Alignment.Center
    ) {
        Text(
                text = glyph,
                color = onFill.copy(alpha = if (enabled) 1f else .5f),
                fontSize = 22.sp)
    }
}

/** Dark enough that the time readout underneath does not show through the speed, in the darkest
 *  tone of the panel's own colour. */
private const val FINE_SPEED_SCRIM_TONE = .07f
private const val FINE_SPEED_SCRIM_ALPHA = 0.94f
private val FINE_SPEED_BUTTON_SIZE = 40.dp
private val FINE_SPEED_VALUE_WIDTH = 76.dp

private fun formatDuration(ms: Long): String = TrackTimeFormat.format(ms, Locale.US)
