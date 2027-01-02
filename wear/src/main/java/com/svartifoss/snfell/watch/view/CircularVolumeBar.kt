package com.svartifoss.snfell.watch.view

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.util.AttributeSet
import android.graphics.SweepGradient
import android.view.MotionEvent
import android.view.animation.DecelerateInterpolator
import androidx.core.graphics.ColorUtils
import android.graphics.Path
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MeterInk
import com.svartifoss.snfell.common.MeterShape
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.VolumeFx
import com.svartifoss.snfell.common.VolumePanelPlaces
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.panel.SkinPen
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.watch.util.WatchMotion
import com.svartifoss.snfell.watch.view.panel.MeterGround
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/** User-selectable paint style of the volume overlay. Geometry is selected independently through
 * [VolumeLayout], so a theme is no longer just another colour on the same left-edge arc. */
enum class VolumeStyle {
    /** Frosted rounded arc over the blur backdrop (original look). */
    GLASS,
    /** Thin AMOLED hairline arc, faint track. */
    MINIMAL,
    /** Material Design 2: flat-capped grey track + accent fill with a round thumb. */
    MATERIAL,
    /** Fat rounded accent capsule with a tonal track. */
    TONAL,
    /** Bright accent line with a faint accent track (neon glow). */
    NEON,
    /** Light track with an accent fill. */
    LIGHT,
    /** Two real album swatches blended through a vertical-gradient fill. */
    GRADIENT,
    /** Neutral greyscale fill, ignoring the album accent. */
    MONO,
    /** Rich three-swatch album spectrum with a slim glass highlight. */
    PRISM,
    /** Bold chunky bar (cartoon outline). */
    OUTLINE,
    /** Two-hue: secondary album swatch track, primary album swatch fill. */
    DUOTONE,
    /** Pure white fill on a faint track (high contrast). */
    CONTRAST,
    /** Monochrome-green CRT fill. */
    TERMINAL,
    /** Brighter frosted track with an accent fill. */
    FROST,
    /** The arc broken into discrete tick blocks, lighting up like a level meter. */
    SEGMENTS,
    /** Multi-hue gradient fill made from three album swatches (northern-lights look). */
    AURORA,
    /** Wide translucent accent halo with a thin solid core, like a wet ink stroke. */
    INK,
    /** Recessed dark channel with a slim bright accent core running inside it. */
    GROOVE,
    /** Large round markers, for a tactile jewellery-like scale. */
    BEADS,
    /** Two parallel rails using the primary and secondary palette colors. */
    DUAL,
    /** Slim level line with a soft expanding marker at the current value. */
    PULSE,
    /** Polished neutral metal with a bright specular highlight. */
    CHROME,
    /** A fixed full-hue rainbow rather than an album-derived gradient. */
    SPECTRUM,
    /** Graduated radial/linear blocks that grow with the level. */
    STEPS,
    /** Alternating pink and amber candy rail. */
    CANDY,
    /** Nearly transparent track with a fine white value trace. */
    GHOST,
    /** A wave that grows with the level: nearly straight when quiet, sharply bent when loud. */
    WAVE,
    /** A graduated scale - a mark every 5 percent, a longer one every 25 - with a bright pointer. */
    RULER;

    /**
     * The glyphs beside the panel, on a dark ground: white on every style, the percentage's own
     * colour. Whoever draws them turns both dark where the ground is light.
     */
    val glyphInk: Int get() = if (this == TERMINAL) TERMINAL_GREEN else Color.WHITE

    companion object {
        fun fromPref(value: String?): VolumeStyle = when (value) {
            "minimal" -> MINIMAL
            "material" -> MATERIAL
            "tonal" -> TONAL
            "neon" -> NEON
            "prism" -> PRISM
            "light" -> LIGHT
            "gradient" -> GRADIENT
            "mono" -> MONO
            "outline" -> OUTLINE
            "duotone" -> DUOTONE
            "contrast" -> CONTRAST
            "terminal" -> TERMINAL
            "frost" -> FROST
            "segments" -> SEGMENTS
            "aurora" -> AURORA
            "ink" -> INK
            "groove" -> GROOVE
            "beads" -> BEADS
            "dual" -> DUAL
            "pulse" -> PULSE
            "chrome" -> CHROME
            "spectrum" -> SPECTRUM
            "steps" -> STEPS
            "candy" -> CANDY
            "ghost" -> GHOST
            "wave" -> WAVE
            "ruler" -> RULER
            else -> GLASS
        }
    }
}

/**
 * Composition of the volume indicator. Every arc variant is expressed purely as a bounds/start/
 * sweep triple ([activeArcBounds], [activeArcStart], [activeArcSweep]), which drawing, the
 * Material thumb and hit-testing all read - so a new arc geometry works with all 24 [VolumeStyle]s
 * and stays draggable without touching any of them.
 *
 * A **negative sweep** means the arc fills counter-clockwise from its start. That is what keeps
 * "up is louder" true on the mirrored right-hand and bottom arcs, instead of having them fill
 * downwards or right-to-left.
 */
enum class VolumeLayout {
    /** Left bezel arc, filling bottom-to-top (the original look). */
    EDGE,
    /** The left arc stretched over a longer span of the bezel, for finer dragging. */
    EDGE_TALL,
    /** Mirror of [EDGE] on the right bezel, for left-handed wear or a rotated watch. */
    EDGE_RIGHT,
    /** Arc across the top of the bezel, filling left-to-right. */
    EDGE_TOP,
    /** Arc across the bottom of the bezel, filling left-to-right. */
    EDGE_BOTTOM,
    /** Complete bezel ring, filling clockwise from 12 o'clock. */
    RING,
    /** Small centred arc rather than a bezel one. */
    HALO,
    /** Horizontal level bar, unrelated to the bezel geometry. */
    METER,
    /** Matching left and right bezel arcs; either side can be dragged. */
    DOUBLE_EDGE,
    /** Upright bottom-to-top level meter near the left side. */
    VERTICAL_LEFT,
    /** Upright bottom-to-top level meter near the right side. */
    VERTICAL_RIGHT,
    /** Horizontal level meter above the readout. */
    METER_TOP,
    /** Horizontal level meter close to the lower edge. */
    METER_BOTTOM,
    /** Compact centre dial with a radial value needle. */
    DIAL,
    /** Compact arc floating above the player controls. */
    HALO_TOP,
    /** Compact arc floating below the player controls. */
    HALO_BOTTOM,
    /** A centred upright capsule, wider than the side meters and filling bottom-to-top. */
    PILLAR,
    /** Seven hexagonal basalt columns of uneven height, lit from the quiet end. */
    BASALT;

    /** The stored value, which [VolumePanelPlaces] knows a layout by. */
    val token: String get() = name.lowercase()

    companion object {
        fun fromPref(value: String?): VolumeLayout = when (value) {
            "halo" -> HALO
            "meter" -> METER
            "edge_tall" -> EDGE_TALL
            "edge_right" -> EDGE_RIGHT
            "edge_top" -> EDGE_TOP
            "edge_bottom" -> EDGE_BOTTOM
            "ring" -> RING
            "double_edge" -> DOUBLE_EDGE
            "vertical_left" -> VERTICAL_LEFT
            "vertical_right" -> VERTICAL_RIGHT
            "meter_top" -> METER_TOP
            "meter_bottom" -> METER_BOTTOM
            "dial" -> DIAL
            "halo_top" -> HALO_TOP
            "halo_bottom" -> HALO_BOTTOM
            "pillar" -> PILLAR
            "basalt" -> BASALT
            else -> EDGE
        }
    }
}

/** Monochrome-green used by the terminal/CRT style. */
private val TERMINAL_GREEN = 0xFF33FF66.toInt()

/**
 * Volume indicator styled after the stock Wear OS media controls: a vertical arc hugging the
 * left edge of the screen (not the old screen-spanning ring, nor a bottom arc), filling from the
 * bottom upwards as volume increases. It shows the level the crown sets and takes a drag along the
 * arc itself.
 */
class CircularVolumeBar : android.view.View {
    companion object {
        // Canvas.drawArc() convention: 0deg = 3 o'clock, increasing clockwise. 180deg = 9
        // o'clock (true left) - centering the arc there puts it on the left edge of the screen.
        private const val ARC_START_DEG = 130f
        private const val ARC_SWEEP_DEG = 100f
        private const val HALO_START_DEG = 135f
        private const val HALO_SWEEP_DEG = 270f
        private const val DIAL_START_DEG = 120f
        private const val DIAL_SWEEP_DEG = 300f
        private const val LIGHT_TRACK = 0x88CCCCCC.toInt()

        /** Shorter than the time between two steps of a steady turn, so the bar stays with the crown. */
        private const val GLIDE_MS = 120L
    }

    private data class ArcGeometry(
            val bounds: RectF,
            val start: Float,
            val sweep: Float
    )

    // Scratch stroke paint reconfigured per style each draw; and a fill paint for the material thumb.
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE }
    private val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL }
    private val circleBounds = RectF()
    private val haloBounds = RectF()
    private val haloTopBounds = RectF()
    private val haloBottomBounds = RectF()
    private val dialBounds = RectF()
    private val meterBounds = RectF()
    private val meterTopBounds = RectF()
    private val meterBottomBounds = RectF()
    private val verticalLeftBounds = RectF()
    private val verticalRightBounds = RectF()
    private val pillarBounds = RectF()
    private val basaltBounds = RectF()
    private val scratchPath = Path()

    /** Moves [VolumeStyle.WAVE], for as long as the bar is on the screen. */
    private val wave = WaveFrames(this)

    /** A layout's own meter, which then takes the place of the arc and bar drawings. */
    var skin: PanelSkin? = null
        set(value) {
            field = value
            invalidate()
        }

    private val skinPen by lazy { SkinPen(resources.displayMetrics.density) }
    private val touchBand = resources.getDimension(R.dimen.seek_bar_touch_band)

    private val nominalStroke = resources.getDimension(R.dimen.seek_bar_width)

    /** Stroke weight as a percentage of the default (50-180); see [MeterShape.thicknessScale]. */
    var thickness: Int = MeterShape.THICKNESS_DEFAULT
        set(value) {
            val clamped = value.coerceIn(MeterShape.THICKNESS_MIN, MeterShape.THICKNESS_MAX)
            if (field != clamped) {
                field = clamped
                // The arc is inset by the fattest stroke it can draw, so a new weight can move it.
                requestLayout()
                invalidate()
            }
        }

    private val baseStroke: Float get() = nominalStroke * MeterShape.thicknessScale(thickness)

    // The bounds inset uses the fattest style's stroke so no style ever clips at the screen edge.
    // It only ever grows with the setting: thinning the stroke must not also move the arc inwards.
    private val maxStroke: Float
        get() = nominalStroke * 1.7f * MeterShape.reservedScale(thickness)
    private val glassTrackColor = resources.getColor(R.color.music_screen_volume_bar_background_color, null)

    // The accent (album/theme) color, set via progressColor. Kept in its own field so per-draw
    // recolouring of the scratch paints never clobbers it.
    private var accentColorInt = resources.getColor(R.color.music_screen_volume_bar_foreground_color, null)
    private var secondaryColorInt = accentColorInt
    private var tertiaryColorInt = accentColorInt

    var barStyle: VolumeStyle = VolumeStyle.GLASS
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var barLayout: VolumeLayout = VolumeLayout.EDGE
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    var centeredMeter = false
        set(value) {
            if (field != value) {
                field = value
                requestLayout()
                invalidate()
            }
        }

    private var isDragging = false
    private var draggingArcIndex = 0

    var onVolumeChanged: ((Float) -> Unit)? = null

    constructor(context: Context?) : this(context, null)
    constructor(context: Context?, attrs: AttributeSet?) : this(context, attrs, 0)
    constructor(context: Context?, attrs: AttributeSet?, defStyleAttr: Int) : this(context, attrs, defStyleAttr, 0)
    constructor(context: Context?, attrs: AttributeSet?, defStyleAttr: Int, defStyleRes: Int) : super(context, attrs, defStyleAttr, defStyleRes)

    /**
     * The level. The bar glides to a new one, as Android's own volume does: a phone has few of
     * them, and jumping from one to the next looks like a screen that cannot keep up. Under a
     * finger it stays with the finger.
     */
    var volume = 0.5f
        set(value) {
            field = value.coerceIn(0f, 1f)
            glide?.cancel()
            if (isDragging || !isShown || WatchMotion.batterySaver) {
                shown = field
                invalidate()
                return
            }
            if (shown == field) return
            glide = ValueAnimator.ofFloat(shown, field).apply {
                duration = GLIDE_MS
                interpolator = DecelerateInterpolator()
                addUpdateListener {
                    shown = it.animatedValue as Float
                    invalidate()
                }
                start()
            }
        }

    /** Where the bar is drawn, on its way to [volume]. */
    private var shown = 0.5f
    private var glide: ValueAnimator? = null

    /** Tints the filled arc, e.g. with the same color extracted from the current album art. */
    var progressColor: Int
        get() = accentColorInt
        set(value) {
            accentColorInt = value
            invalidate()
        }

    /** Additional album-palette swatches for styles that intentionally use more than one hue. */
    var secondaryColor: Int
        get() = secondaryColorInt
        set(value) {
            secondaryColorInt = value
            invalidate()
        }

    var tertiaryColor: Int
        get() = tertiaryColorInt
        set(value) {
            tertiaryColorInt = value
            invalidate()
        }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)

        val viewSize = min(measuredWidth, measuredHeight).toFloat()

        val circleStroke = maxStroke / 2
        val circleSize = viewSize - maxStroke

        val horizontalMargin = measuredWidth - viewSize
        val verticalMargin = measuredHeight - viewSize

        circleBounds.left = circleStroke + horizontalMargin / 2
        circleBounds.top = circleStroke + verticalMargin / 2
        circleBounds.right = circleBounds.left + circleSize
        circleBounds.bottom = circleBounds.top + circleSize

        val density = resources.displayMetrics.density
        val haloSize = VolumePanelPlaces.haloRadius(viewSize / density) * 2f * density
        haloBounds.set(
                measuredWidth / 2f - haloSize / 2f,
                measuredHeight / 2f - haloSize / 2f,
                measuredWidth / 2f + haloSize / 2f,
                measuredHeight / 2f + haloSize / 2f)
        val haloShift = VolumePanelPlaces.haloShift(viewSize / density) * density
        haloTopBounds.set(haloBounds).also { haloTopBounds.offset(0f, -haloShift) }
        haloBottomBounds.set(haloBounds).also { haloBottomBounds.offset(0f, haloShift) }

        val dialSize = min(viewSize - 76f * density, 104f * density)
                .coerceAtLeast(68f * density)
        dialBounds.set(
                measuredWidth / 2f - dialSize / 2f,
                measuredHeight / 2f - dialSize / 2f,
                measuredWidth / 2f + dialSize / 2f,
                measuredHeight / 2f + dialSize / 2f)

        val meterWidth = min(measuredWidth * .68f, 132f * density)
        // The slim meters take the stroke setting too, so "thicker" means the same on every layout.
        val meterHeight = 11f * density * MeterShape.thicknessScale(thickness)
        val meterOffset = if (centeredMeter) viewSize * MeterShape.METER_TRACK_Y else 29f * density
        val meterY = measuredHeight / 2f + meterOffset
        meterBounds.set(
                measuredWidth / 2f - meterWidth / 2f,
                meterY - meterHeight / 2f,
                measuredWidth / 2f + meterWidth / 2f,
                meterY + meterHeight / 2f)

        val edgeMeterWidth = min(measuredWidth * .58f, 116f * density)
        val upperY = measuredHeight / 2f - 45f * density
        val lowerY = measuredHeight / 2f + 45f * density
        meterTopBounds.set(
                measuredWidth / 2f - edgeMeterWidth / 2f,
                upperY - meterHeight / 2f,
                measuredWidth / 2f + edgeMeterWidth / 2f,
                upperY + meterHeight / 2f)
        meterBottomBounds.set(
                measuredWidth / 2f - edgeMeterWidth / 2f,
                lowerY - meterHeight / 2f,
                measuredWidth / 2f + edgeMeterWidth / 2f,
                lowerY + meterHeight / 2f)

        val verticalHeight = min(measuredHeight * .54f, 112f * density)
        val verticalWidth = meterHeight
        val verticalCenterY = measuredHeight / 2f
        val verticalInset = max(22f * density, (measuredWidth - viewSize) / 2f + 22f * density)
        verticalLeftBounds.set(
                verticalInset - verticalWidth / 2f,
                verticalCenterY - verticalHeight / 2f,
                verticalInset + verticalWidth / 2f,
                verticalCenterY + verticalHeight / 2f)
        verticalRightBounds.set(
                measuredWidth - verticalInset - verticalWidth / 2f,
                verticalCenterY - verticalHeight / 2f,
                measuredWidth - verticalInset + verticalWidth / 2f,
                verticalCenterY + verticalHeight / 2f)

        val pillarWidth = MeterShape.PILLAR_WIDTH_DP * density * MeterShape.thicknessScale(thickness)
        val pillarHeight = min(
                measuredHeight * MeterShape.PILLAR_HEIGHT_FRACTION,
                MeterShape.PILLAR_HEIGHT_DP * density)
        val pillarCenterX = measuredWidth / 2f + MeterShape.PILLAR_OFFSET_X_DP * density
        pillarBounds.set(
                pillarCenterX - pillarWidth / 2f,
                verticalCenterY - pillarHeight / 2f,
                pillarCenterX + pillarWidth / 2f,
                verticalCenterY + pillarHeight / 2f)

        val basaltWidth = min(
                measuredWidth * MeterShape.BASALT_WIDTH_FRACTION,
                MeterShape.BASALT_WIDTH_DP * density)
        val basaltBottom = measuredHeight / 2f + MeterShape.BASALT_BOTTOM_OFFSET_DP * density
        basaltBounds.set(
                measuredWidth / 2f - basaltWidth / 2f,
                basaltBottom - MeterShape.BASALT_HEIGHT_DP * density,
                measuredWidth / 2f + basaltWidth / 2f,
                basaltBottom)
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)

        // It travels whether or not music plays: the panel is only up while somebody turns the
        // volume.
        if (barStyle == VolumeStyle.WAVE) wave.next(playing = true)
        meterGround.draw(canvas, width, height, baseStroke, listOf(barLayout, centeredMeter, thickness),
                // The basalt columns are a layout of their own and take no skin.
                skin.takeIf { barLayout != VolumeLayout.BASALT }, ::meterTracks) { ink ->
            // A layout's own meter keeps the colours it was made for, unless it is turned over.
            if (ink == null || (skin != null && !ink.mirrored)) {
                drawVolume(canvas)
                return@draw
            }
            val own = intArrayOf(accentColorInt, secondaryColorInt, tertiaryColorInt)
            shownInk = ink
            accentColorInt = ink.lit(own[0])
            secondaryColorInt = ink.lit(own[1])
            tertiaryColorInt = ink.lit(own[2])
            drawVolume(canvas)
            shownInk = null
            accentColorInt = own[0]
            secondaryColorInt = own[1]
            tertiaryColorInt = own[2]
        }
    }

    private val meterGround = MeterGround()

    /** What the bar lies on: every style was drawn for a dark ground, and this is what makes it
     *  seen on another. Null draws it as designed. */
    var ground: GroundPicture?
        get() = meterGround.picture
        set(value) {
            if (meterGround.lieOn(value)) invalidate()
        }

    /** The ink of the drawing in progress. */
    private var shownInk: MeterInk? = null

    /** A colour of the style's own that says the level, made to be seen like the album's. */
    private fun lit(color: Int): Int = shownInk?.lit(color) ?: color

    private fun lit(vararg colors: Int): IntArray = IntArray(colors.size) { lit(colors[it]) }

    /** The Light style's track is strong enough to swallow a fill of its own tone. */
    private fun onLightTrack(color: Int): Int = shownInk?.lit(color, LIGHT_TRACK) ?: color

    private fun meterTracks(): List<MeterTrack> = when (barLayout) {
        VolumeLayout.METER,
        VolumeLayout.METER_TOP,
        VolumeLayout.METER_BOTTOM,
        VolumeLayout.BASALT -> listOf(lineTrack(activeHorizontalMeterBounds(), vertical = false))
        VolumeLayout.VERTICAL_LEFT,
        VolumeLayout.VERTICAL_RIGHT,
        VolumeLayout.PILLAR -> listOf(lineTrack(activeVerticalMeterBounds(), vertical = true))
        else -> activeArcGeometries().map(::arcTrack)
    }

    /** Fading a view in does not draw it again, and the wave stood still while it was out. */
    override fun onSetAlpha(alpha: Int): Boolean {
        if (barStyle == VolumeStyle.WAVE) invalidate()
        return super.onSetAlpha(alpha)
    }

    /** The wave stands higher the louder it is. */
    private fun drawWave(canvas: Canvas, track: MeterTrack, stroke: Float, trackColor: Int, fillColor: Int) {
        WavyProgress.draw(
                canvas, track, shown, stroke, resources.displayMetrics.density,
                trackColor, fillColor, strokePaint, scratchPath,
                wave.height * MeterShape.waveAmplitude(shown), wave.phase)
    }

    private fun drawVolume(canvas: Canvas) {
        skin?.let { if (drawSkin(canvas, it)) return }
        when (barLayout) {
            VolumeLayout.METER,
            VolumeLayout.METER_TOP,
            VolumeLayout.METER_BOTTOM -> {
                drawLinearMeter(canvas, activeHorizontalMeterBounds(), vertical = false)
                return
            }
            VolumeLayout.VERTICAL_LEFT,
            VolumeLayout.VERTICAL_RIGHT,
            VolumeLayout.PILLAR -> {
                drawLinearMeter(canvas, activeVerticalMeterBounds(), vertical = true)
                return
            }
            VolumeLayout.BASALT -> {
                VolumeFx.basalt(
                        canvas,
                        basaltBounds.left, basaltBounds.top, basaltBounds.right, basaltBounds.bottom,
                        shown, meterTrackColor(), meterFillColor(),
                        MeterShape.BASALT_OUTLINE_COLOR,
                        MeterShape.BASALT_OUTLINE_DP * resources.displayMetrics.density,
                        fillPaint, scratchPath)
                return
            }
            else -> Unit
        }

        when (barStyle) {
            VolumeStyle.GLASS ->
                drawArc(canvas, baseStroke, Paint.Cap.ROUND, glassTrackColor, accentColorInt)
            VolumeStyle.MINIMAL ->
                drawArc(canvas, baseStroke * 0.5f, Paint.Cap.ROUND, 0x22FFFFFF, accentColorInt)
            VolumeStyle.MATERIAL -> {
                drawArc(canvas, baseStroke * 1.1f, Paint.Cap.BUTT, 0x33FFFFFF, accentColorInt)
                drawThumb(canvas, accentColorInt)
            }
            VolumeStyle.TONAL ->
                drawArc(canvas, baseStroke * 1.7f, Paint.Cap.ROUND,
                        tonal(accentColorInt, 0.22f), lit(tonal(accentColorInt, 0.72f)))
            VolumeStyle.NEON ->
                drawArc(canvas, baseStroke * 0.8f, Paint.Cap.ROUND,
                        ColorUtils.setAlphaComponent(accentColorInt, 0x40), accentColorInt)
            VolumeStyle.LIGHT ->
                drawArc(canvas, baseStroke, Paint.Cap.ROUND, LIGHT_TRACK, onLightTrack(accentColorInt))
            VolumeStyle.GRADIENT ->
                drawArc(canvas, baseStroke * 1.2f, Paint.Cap.ROUND,
                        tonal(accentColorInt, 0.18f), 0, fillShader = verticalArcShader())
            VolumeStyle.MONO ->
                drawArc(canvas, baseStroke, Paint.Cap.ROUND, 0x33FFFFFF, 0xFFE0E0E0.toInt())
            VolumeStyle.OUTLINE ->
                drawArc(canvas, baseStroke * 1.4f, Paint.Cap.BUTT, 0x55FFFFFF, accentColorInt)
            VolumeStyle.DUOTONE ->
                drawArc(canvas, baseStroke, Paint.Cap.ROUND,
                        tonal(secondaryColorInt, 0.30f), accentColorInt)
            VolumeStyle.PRISM -> {
                drawArc(canvas, baseStroke * 1.7f, Paint.Cap.ROUND,
                        0x22FFFFFF, 0, fillShader = prismShader())
                drawArc(canvas, baseStroke * 0.35f, Paint.Cap.ROUND, 0, 0xA6FFFFFF.toInt())
            }
            VolumeStyle.CONTRAST ->
                drawArc(canvas, baseStroke * 1.3f, Paint.Cap.BUTT, 0x55FFFFFF, 0xFFFFFFFF.toInt())
            VolumeStyle.TERMINAL ->
                drawArc(canvas, baseStroke * 0.9f, Paint.Cap.BUTT, ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x40), lit(TERMINAL_GREEN))
            VolumeStyle.FROST ->
                drawArc(canvas, baseStroke, Paint.Cap.ROUND, 0x44FFFFFF, accentColorInt)
            VolumeStyle.SEGMENTS -> {
                // Discrete tick blocks lighting up like a level meter.
                val segments = DashPathEffect(floatArrayOf(baseStroke * 1.3f, baseStroke * 0.9f), 0f)
                strokePaint.pathEffect = segments
                drawArc(canvas, baseStroke * 1.5f, Paint.Cap.BUTT,
                        ColorUtils.setAlphaComponent(accentColorInt, 0x28), accentColorInt)
                strokePaint.pathEffect = null
            }
            VolumeStyle.AURORA ->
                drawArc(canvas, baseStroke * 1.3f, Paint.Cap.ROUND,
                        0x22FFFFFF, 0, fillShader = auroraShader())
            VolumeStyle.INK -> {
                // Halo pass first (wide, translucent), then the solid core on top.
                drawArc(canvas, baseStroke * 2.1f, Paint.Cap.ROUND,
                        0x00000000, ColorUtils.setAlphaComponent(accentColorInt, 0x3A))
                drawArc(canvas, baseStroke * 0.7f, Paint.Cap.ROUND, 0x22FFFFFF, accentColorInt)
            }
            VolumeStyle.GROOVE -> {
                // Wide dark channel first (track only), then a slim bright accent core inside it.
                drawArc(canvas, baseStroke * 1.8f, Paint.Cap.ROUND, 0x55000000, 0)
                drawArc(canvas, baseStroke * 0.6f, Paint.Cap.ROUND, 0, accentColorInt)
            }
            VolumeStyle.BEADS -> {
                val beads = DashPathEffect(floatArrayOf(0.01f, baseStroke * 2.55f), 0f)
                strokePaint.pathEffect = beads
                drawArc(canvas, baseStroke * 1.45f, Paint.Cap.ROUND,
                        ColorUtils.setAlphaComponent(accentColorInt, 0x30), accentColorInt)
                strokePaint.pathEffect = null
            }
            VolumeStyle.DUAL -> drawDualArc(canvas)
            VolumeStyle.PULSE -> drawPulseArc(canvas)
            VolumeStyle.CHROME -> {
                drawArc(canvas, baseStroke * 1.55f, Paint.Cap.ROUND,
                        0x66000000, 0, fillShader = chromeShader())
                drawArc(canvas, baseStroke * 0.28f, Paint.Cap.ROUND,
                        0x22FFFFFF, 0xCCFFFFFF.toInt())
            }
            VolumeStyle.SPECTRUM ->
                drawArc(canvas, baseStroke * 1.25f, Paint.Cap.ROUND,
                        0x24FFFFFF, 0, fillShader = spectrumShader())
            VolumeStyle.STEPS -> drawVolumeSteps(canvas)
            VolumeStyle.CANDY ->
                drawArc(canvas, baseStroke * 1.35f, Paint.Cap.ROUND,
                        0x24FFFFFF, 0, fillShader = LinearGradient(
                                activeArcBounds().left, activeArcBounds().bottom,
                                activeArcBounds().right, activeArcBounds().top,
                                lit(0xFFFF4F9A.toInt(), 0xFFFFC857.toInt(), 0xFF65D6FF.toInt()),
                                null, Shader.TileMode.CLAMP))
            VolumeStyle.GHOST ->
                drawArc(canvas, baseStroke * .42f, Paint.Cap.ROUND,
                        0x16FFFFFF, 0xD9FFFFFF.toInt())
            VolumeStyle.WAVE -> activeArcGeometries().forEach { geometry ->
                drawWave(canvas, arcTrack(geometry), baseStroke * 0.95f, 0x35FFFFFF, accentColorInt)
            }
            VolumeStyle.RULER -> activeArcGeometries().forEach { geometry ->
                VolumeFx.ruler(
                        canvas, arcTrack(geometry), shown, baseStroke * 1.4f,
                        measuredWidth / 2f, measuredHeight / 2f,
                        0x40FFFFFF, accentColorInt, Color.WHITE, strokePaint, scratchPath)
            }
        }

        if (barLayout == VolumeLayout.DIAL) {
            drawDialNeedle(canvas)
        }
    }

    /** False for the basalt columns, a layout of their own that keeps its drawing. */
    private fun drawSkin(canvas: Canvas, chosen: PanelSkin): Boolean {
        val pen = skinPen.on(canvas)
        val colors = PanelColors(accentColorInt, secondaryColorInt, tertiaryColorInt)
        val cx = measuredWidth / 2f
        val cy = measuredHeight / 2f
        when (barLayout) {
            VolumeLayout.METER,
            VolumeLayout.METER_TOP,
            VolumeLayout.METER_BOTTOM -> {
                val bounds = activeHorizontalMeterBounds()
                chosen.meter(pen, lineTrack(bounds, false), shown,
                        min(bounds.width(), bounds.height()), cx, cy, colors)
            }
            VolumeLayout.VERTICAL_LEFT,
            VolumeLayout.VERTICAL_RIGHT,
            VolumeLayout.PILLAR -> {
                val bounds = activeVerticalMeterBounds()
                chosen.meter(pen, lineTrack(bounds, true), shown,
                        min(bounds.width(), bounds.height()), cx, cy, colors)
            }
            VolumeLayout.BASALT -> return false
            else -> activeArcGeometries().forEach { geometry ->
                chosen.meter(pen, arcTrack(geometry), shown, baseStroke * 1.6f, cx, cy, colors)
            }
        }
        return true
    }

    private fun arcTrack(geometry: ArcGeometry): MeterTrack = MeterTrack.Arc(
            geometry.bounds.centerX(),
            geometry.bounds.centerY(),
            geometry.bounds.width() / 2f,
            geometry.start,
            geometry.sweep)

    /** The straight track of a linear meter, from its quiet end to its loud end. */
    private fun lineTrack(bounds: RectF, vertical: Boolean): MeterTrack = if (vertical) {
        MeterTrack.Line(bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top)
    } else {
        MeterTrack.Line(bounds.left, bounds.centerY(), bounds.right, bounds.centerY())
    }

    /** Vertical gradient through real tertiary/primary/secondary album-art swatches. */
    private fun auroraShader(): Shader {
        val bounds = activeArcBounds()
        return LinearGradient(
                bounds.left, bounds.top, bounds.left, bounds.bottom,
                lit(
                        tonal(tertiaryColorInt, 0.60f),
                        tonal(accentColorInt, 0.60f),
                        tonal(secondaryColorInt, 0.60f)
                ),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP
        )
    }

    /** Vertical accent gradient (light at top, dark at bottom) spanning the arc bounds, for the
     *  gradient style's fill. */
    private fun verticalArcShader(): Shader {
        val bounds = activeArcBounds()
        return LinearGradient(
                bounds.left, bounds.top, bounds.left, bounds.bottom,
                lit(tonal(accentColorInt, 0.62f)), lit(tonal(secondaryColorInt, 0.30f)),
                Shader.TileMode.CLAMP)
    }

    /** Repeats the three real cover swatches around the circle so this left-edge arc receives
     *  all three hues, unlike a two-stop vertical gradient that only exposes its middle. */
    private fun prismShader(): Shader {
        val bounds = activeArcBounds()
        return SweepGradient(
                bounds.centerX(),
                bounds.centerY(),
                lit(
                        tonal(tertiaryColorInt, .38f),
                        tonal(accentColorInt, .62f),
                        tonal(secondaryColorInt, .48f),
                        tonal(tertiaryColorInt, .38f),
                        tonal(accentColorInt, .62f)
                ),
                floatArrayOf(0f, .36f, .50f, .64f, 1f))
    }

    /** Neutral alternating highlights make the fill read as curved polished metal. */
    private fun chromeShader(): Shader {
        val bounds = activeArcBounds()
        return LinearGradient(
                bounds.left,
                bounds.top,
                bounds.right,
                bounds.bottom,
                lit(
                        0xFF62666B.toInt(),
                        0xFFF8FAFC.toInt(),
                        0xFF8B9097.toInt(),
                        0xFFFFFFFF.toInt(),
                        0xFF555A60.toInt()),
                floatArrayOf(0f, .22f, .48f, .7f, 1f),
                Shader.TileMode.CLAMP)
    }

    /** Fixed hue wheel, deliberately independent of the current cover palette. */
    private fun spectrumShader(): Shader {
        val bounds = activeArcBounds()
        return SweepGradient(
                bounds.centerX(),
                bounds.centerY(),
                lit(
                        0xFFFF3B30.toInt(),
                        0xFFFFCC00.toInt(),
                        0xFF34C759.toInt(),
                        0xFF32ADE6.toInt(),
                        0xFF5856D6.toInt(),
                        0xFFAF52DE.toInt(),
                        0xFFFF3B30.toInt()),
                null)
    }

    /** Draws the track arc plus the volume-filled arc from the bottom end upwards. When
     *  [fillShader] is set it paints the fill instead of [fillColor]. */
    private fun drawArc(
            canvas: Canvas,
            stroke: Float,
            cap: Paint.Cap,
            trackColor: Int,
            fillColor: Int,
            fillShader: Shader? = null
    ) {
        drawArcGeometries(
                canvas = canvas,
                geometries = activeArcGeometries(),
                stroke = stroke,
                cap = cap,
                trackColor = trackColor,
                fillColor = fillColor,
                fillShader = fillShader)
    }

    private fun drawArcGeometries(
            canvas: Canvas,
            geometries: List<ArcGeometry>,
            stroke: Float,
            cap: Paint.Cap,
            trackColor: Int,
            fillColor: Int,
            fillShader: Shader? = null
    ) {
        strokePaint.strokeWidth = stroke
        strokePaint.strokeCap = cap

        strokePaint.shader = null
        strokePaint.color = trackColor
        geometries.forEach { geometry ->
            canvas.drawArc(
                    geometry.bounds, geometry.start, geometry.sweep, false, strokePaint)
        }

        if (shown > 0.001f) {
            if (fillShader != null) {
                strokePaint.shader = fillShader
                // A blend is drawn as clear as the paint's own colour, which was still the track's:
                // Aurora, Spectrum and Candy were a seventh of themselves.
                strokePaint.color = Color.BLACK
            } else {
                strokePaint.shader = null
                strokePaint.color = fillColor
            }
            geometries.forEach { geometry ->
                canvas.drawArc(
                        geometry.bounds,
                        geometry.start,
                        shown * geometry.sweep,
                        false,
                        strokePaint)
            }
            strokePaint.shader = null
        }
    }

    /** Two separated rails remain readable even when the selected layout itself has two edges. */
    private fun drawDualArc(canvas: Canvas) {
        val geometries = activeArcGeometries()
        drawArcGeometries(
                canvas,
                geometries,
                baseStroke * .48f,
                Paint.Cap.ROUND,
                ColorUtils.setAlphaComponent(accentColorInt, 0x28),
                accentColorInt)
        val inner = geometries.map { geometry ->
            ArcGeometry(
                    RectF(geometry.bounds).apply { inset(baseStroke * 1.15f, baseStroke * 1.15f) },
                    geometry.start,
                    geometry.sweep)
        }
        drawArcGeometries(
                canvas,
                inner,
                baseStroke * .48f,
                Paint.Cap.ROUND,
                ColorUtils.setAlphaComponent(secondaryColorInt, 0x28),
                secondaryColorInt)
    }

    /** A thin trail plus three concentric alpha levels around the current-value marker. */
    private fun drawPulseArc(canvas: Canvas) {
        drawArc(
                canvas,
                baseStroke * .5f,
                Paint.Cap.ROUND,
                ColorUtils.setAlphaComponent(accentColorInt, 0x22),
                accentColorInt)
        if (shown <= .001f) return

        fillPaint.shader = null
        activeArcGeometries().forEach { geometry ->
            val angle = Math.toRadians((geometry.start + shown * geometry.sweep).toDouble())
            val radius = geometry.bounds.width() / 2f
            val x = geometry.bounds.centerX() + radius * cos(angle).toFloat()
            val y = geometry.bounds.centerY() + radius * sin(angle).toFloat()
            fillPaint.color = ColorUtils.setAlphaComponent(accentColorInt, 0x20)
            canvas.drawCircle(x, y, baseStroke * 2.1f, fillPaint)
            fillPaint.color = ColorUtils.setAlphaComponent(accentColorInt, 0x58)
            canvas.drawCircle(x, y, baseStroke * 1.25f, fillPaint)
            fillPaint.color = accentColorInt
            canvas.drawCircle(x, y, baseStroke * .52f, fillPaint)
        }
    }

    /** Twelve marks grow toward the loud end, unlike SEGMENTS' equal-width dash pattern. */
    private fun drawVolumeSteps(canvas: Canvas) {
        strokePaint.shader = null
        strokePaint.pathEffect = null
        strokePaint.strokeCap = Paint.Cap.BUTT
        val count = 12
        activeArcGeometries().forEach { geometry ->
            repeat(count) { index ->
                val fraction = (index + .5f) / count
                val angle = Math.toRadians(
                        (geometry.start + geometry.sweep * fraction).toDouble())
                val length = baseStroke * (.65f + 1.25f * fraction)
                val radius = geometry.bounds.width() / 2f
                val cosAngle = cos(angle).toFloat()
                val sinAngle = sin(angle).toFloat()
                strokePaint.strokeWidth = baseStroke * (.38f + .35f * fraction)
                strokePaint.color = if (fraction <= shown + .001f) {
                    accentColorInt
                } else {
                    ColorUtils.setAlphaComponent(accentColorInt, 0x2C)
                }
                canvas.drawLine(
                        geometry.bounds.centerX() + (radius - length) * cosAngle,
                        geometry.bounds.centerY() + (radius - length) * sinAngle,
                        geometry.bounds.centerX() + radius * cosAngle,
                        geometry.bounds.centerY() + radius * sinAngle,
                        strokePaint)
            }
        }
    }

    /** Material slider-style dot sitting on the arc at the current volume level. */
    private fun drawThumb(canvas: Canvas, color: Int) {
        fillPaint.color = color
        fillPaint.shader = null
        activeArcGeometries().forEach { geometry ->
            val angleRad = Math.toRadians(
                    (geometry.start + shown * geometry.sweep).toDouble())
            val radius = geometry.bounds.width() / 2f
            canvas.drawCircle(
                    geometry.bounds.centerX() + radius * cos(angleRad).toFloat(),
                    geometry.bounds.centerY() + radius * sin(angleRad).toFloat(),
                    baseStroke * 0.95f,
                    fillPaint)
        }
    }

    /** Album accent mapped to a chosen lightness, saturation kept in a readable band - for the
     *  tonal style's track (dark) and fill (light). */
    private fun tonal(accent: Int, lightness: Float): Int {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(accent, hsl)
        hsl[1] = hsl[1].coerceIn(0.25f, 0.60f)
        hsl[2] = lightness
        return ColorUtils.HSLToColor(hsl)
    }

    private fun activeArcBounds(): RectF = when (barLayout) {
        VolumeLayout.HALO -> haloBounds
        VolumeLayout.HALO_TOP -> haloTopBounds
        VolumeLayout.HALO_BOTTOM -> haloBottomBounds
        VolumeLayout.DIAL -> dialBounds
        else -> circleBounds
    }

    private fun activeArcGeometries(): List<ArcGeometry> {
        if (barLayout == VolumeLayout.DOUBLE_EDGE) {
            return listOf(
                    ArcGeometry(circleBounds, ARC_START_DEG, ARC_SWEEP_DEG),
                    ArcGeometry(circleBounds, 50f, -ARC_SWEEP_DEG))
        }
        return listOf(ArcGeometry(activeArcBounds(), activeArcStart(), activeArcSweep()))
    }

    // Canvas.drawArc convention: 0deg = 3 o'clock, increasing clockwise. So 90 = bottom,
    // 180 = left, 270 = top. Each pair below is written as (start, sweep) with the start at the
    // *quiet* end, so a negative sweep is used wherever filling towards "louder" runs
    // counter-clockwise.
    private fun activeArcStart(): Float = when (barLayout) {
        VolumeLayout.HALO -> HALO_START_DEG
        VolumeLayout.HALO_TOP, VolumeLayout.HALO_BOTTOM -> 155f
        VolumeLayout.EDGE_TALL -> 100f
        // 50deg is the lower-right; sweeping back through 0deg reaches the upper right.
        VolumeLayout.EDGE_RIGHT -> 50f
        VolumeLayout.EDGE_TOP -> 235f
        // 125deg is the lower-left; sweeping back through 90deg reaches the lower right.
        VolumeLayout.EDGE_BOTTOM -> 125f
        VolumeLayout.RING -> 270f
        VolumeLayout.DIAL -> DIAL_START_DEG
        else -> ARC_START_DEG
    }

    private fun activeArcSweep(): Float = when (barLayout) {
        VolumeLayout.HALO -> HALO_SWEEP_DEG
        VolumeLayout.HALO_TOP, VolumeLayout.HALO_BOTTOM -> 230f
        VolumeLayout.EDGE_TALL -> 160f
        VolumeLayout.EDGE_RIGHT -> -100f
        VolumeLayout.EDGE_TOP -> 70f
        VolumeLayout.EDGE_BOTTOM -> -70f
        VolumeLayout.RING -> 360f
        VolumeLayout.DIAL -> DIAL_SWEEP_DEG
        else -> ARC_SWEEP_DEG
    }

    /** The dial layout adds a real radial pointer and hub instead of reading as a smaller halo. */
    private fun drawDialNeedle(canvas: Canvas) {
        val geometry = activeArcGeometries().first()
        val angle = Math.toRadians((geometry.start + geometry.sweep * shown).toDouble())
        val cosAngle = cos(angle).toFloat()
        val sinAngle = sin(angle).toFloat()
        val radius = geometry.bounds.width() / 2f
        val cx = geometry.bounds.centerX()
        val cy = geometry.bounds.centerY()

        strokePaint.pathEffect = null
        strokePaint.shader = null
        strokePaint.strokeCap = Paint.Cap.ROUND
        strokePaint.strokeWidth = baseStroke * .72f
        strokePaint.color = 0x66000000
        canvas.drawLine(
                cx + radius * .13f * cosAngle + baseStroke * .2f,
                cy + radius * .13f * sinAngle + baseStroke * .2f,
                cx + radius * .62f * cosAngle + baseStroke * .2f,
                cy + radius * .62f * sinAngle + baseStroke * .2f,
                strokePaint)
        strokePaint.strokeWidth = baseStroke * .42f
        strokePaint.color = if (barStyle == VolumeStyle.CHROME) {
            0xFFFFFFFF.toInt()
        } else {
            accentColorInt
        }
        canvas.drawLine(
                cx + radius * .13f * cosAngle,
                cy + radius * .13f * sinAngle,
                cx + radius * .62f * cosAngle,
                cy + radius * .62f * sinAngle,
                strokePaint)
        fillPaint.shader = null
        fillPaint.color = strokePaint.color
        canvas.drawCircle(cx, cy, baseStroke * .62f, fillPaint)
    }

    private fun activeHorizontalMeterBounds(): RectF = when (barLayout) {
        VolumeLayout.METER_TOP -> meterTopBounds
        VolumeLayout.METER_BOTTOM -> meterBottomBounds
        VolumeLayout.BASALT -> basaltBounds
        else -> meterBounds
    }

    private fun activeVerticalMeterBounds(): RectF = when (barLayout) {
        VolumeLayout.VERTICAL_RIGHT -> verticalRightBounds
        VolumeLayout.PILLAR -> pillarBounds
        else -> verticalLeftBounds
    }

    /** The unfilled part of a linear meter, per style. Shared with the basalt columns. */
    private fun meterTrackColor(): Int = when (barStyle) {
        VolumeStyle.LIGHT -> LIGHT_TRACK
        VolumeStyle.TERMINAL -> ColorUtils.setAlphaComponent(TERMINAL_GREEN, 0x40)
        VolumeStyle.DUOTONE -> tonal(secondaryColorInt, .30f)
        VolumeStyle.TONAL -> tonal(accentColorInt, .22f)
        VolumeStyle.GHOST -> 0x16FFFFFF
        else -> 0x35FFFFFF
    }

    /** The filled part of a linear meter, per style. Shared with the basalt columns. */
    private fun meterFillColor(): Int = when (barStyle) {
        VolumeStyle.MONO -> 0xFFE0E0E0.toInt()
        VolumeStyle.CONTRAST -> 0xFFFFFFFF.toInt()
        VolumeStyle.TERMINAL -> lit(TERMINAL_GREEN)
        VolumeStyle.TONAL -> lit(tonal(accentColorInt, .72f))
        VolumeStyle.GHOST -> 0xD9FFFFFF.toInt()
        VolumeStyle.LIGHT -> onLightTrack(accentColorInt)
        else -> accentColorInt
    }

    /** Linear compositions use the same style vocabulary in either orientation. Vertical meters
     * fill bottom-to-top, while horizontal ones keep the established left-to-right direction. */
    private fun drawLinearMeter(canvas: Canvas, bounds: RectF, vertical: Boolean) {
        val trackColor = meterTrackColor()
        val fillColor = meterFillColor()

        val thicknessPx = min(bounds.width(), bounds.height())
        when (barStyle) {
            VolumeStyle.WAVE -> {
                drawWave(canvas, lineTrack(bounds, vertical), thicknessPx * MeterShape.WAVE_SHARE,
                        trackColor, fillColor)
                return
            }
            VolumeStyle.RULER -> {
                VolumeFx.ruler(
                        canvas, lineTrack(bounds, vertical), shown, thicknessPx * 1.1f,
                        measuredWidth / 2f, measuredHeight / 2f,
                        trackColor, fillColor, Color.WHITE, strokePaint, scratchPath)
                return
            }
            else -> Unit
        }

        when (barStyle) {
            VolumeStyle.BEADS -> {
                drawBeadMeter(canvas, bounds, vertical, fillColor)
                return
            }
            VolumeStyle.DUAL -> {
                drawDualMeter(canvas, bounds, vertical)
                return
            }
            VolumeStyle.PULSE -> {
                drawPulseMeter(canvas, bounds, vertical)
                return
            }
            VolumeStyle.STEPS -> {
                drawStepMeter(canvas, bounds, vertical, fillColor)
                return
            }
            VolumeStyle.SEGMENTS -> {
                drawSegmentMeter(canvas, bounds, vertical, fillColor)
                return
            }
            else -> Unit
        }

        val fillShader = linearMeterShader(bounds, vertical)
        drawBasicLinearMeter(
                canvas, bounds, vertical, trackColor, fillColor, fillShader)

        if (barStyle == VolumeStyle.CHROME && shown > .001f) {
            // A single offset highlight turns the neutral gradient into a visibly polished rail.
            strokePaint.shader = null
            strokePaint.pathEffect = null
            strokePaint.strokeCap = Paint.Cap.ROUND
            strokePaint.strokeWidth = min(bounds.width(), bounds.height()) * .16f
            strokePaint.color = 0xB3FFFFFF.toInt()
            val point = linearPoint(bounds, vertical, shown)
            if (vertical) {
                val x = bounds.centerX() - bounds.width() * .18f
                canvas.drawLine(x, bounds.bottom, x, point.second, strokePaint)
            } else {
                val y = bounds.centerY() - bounds.height() * .18f
                canvas.drawLine(bounds.left, y, point.first, y, strokePaint)
            }
        }

        if (barStyle in setOf(VolumeStyle.MATERIAL, VolumeStyle.GLASS, VolumeStyle.TONAL)) {
            val point = linearPoint(bounds, vertical, shown)
            fillPaint.shader = null
            fillPaint.color = Color.WHITE
            canvas.drawCircle(
                    point.first,
                    point.second,
                    min(bounds.width(), bounds.height()) * .36f,
                    fillPaint)
        }
    }

    private fun drawBasicLinearMeter(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            trackColor: Int,
            fillColor: Int,
            fillShader: Shader? = null
    ) {
        val radius = min(bounds.width(), bounds.height()) / 2f
        fillPaint.shader = null
        fillPaint.color = trackColor
        canvas.drawRoundRect(bounds, radius, radius, fillPaint)

        if (shown > .001f) {
            val fill = if (vertical) {
                RectF(
                        bounds.left,
                        bounds.bottom - bounds.height() * shown,
                        bounds.right,
                        bounds.bottom)
            } else {
                RectF(
                        bounds.left,
                        bounds.top,
                        bounds.left + bounds.width() * shown,
                        bounds.bottom)
            }
            fillPaint.shader = fillShader
            fillPaint.color = fillColor
            canvas.drawRoundRect(fill, radius, radius, fillPaint)
            fillPaint.shader = null
        }
    }

    private fun linearMeterShader(bounds: RectF, vertical: Boolean): Shader? = when (barStyle) {
        VolumeStyle.GRADIENT,
        VolumeStyle.AURORA,
        VolumeStyle.PRISM -> if (vertical) {
            LinearGradient(
                    bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                    tertiaryColorInt, secondaryColorInt, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(
                    bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                    tertiaryColorInt, secondaryColorInt, Shader.TileMode.CLAMP)
        }
        VolumeStyle.CHROME -> {
            val colors = lit(
                    0xFF555A60.toInt(), 0xFFF8FAFC.toInt(), 0xFF81868D.toInt(),
                    0xFFFFFFFF.toInt(), 0xFF4D5258.toInt())
            val stops = floatArrayOf(0f, .2f, .48f, .72f, 1f)
            if (vertical) {
                LinearGradient(
                        bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                        colors, stops, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(
                        bounds.centerX(), bounds.top, bounds.centerX(), bounds.bottom,
                        colors, stops, Shader.TileMode.CLAMP)
            }
        }
        VolumeStyle.SPECTRUM -> {
            val colors = lit(
                    0xFFFF3B30.toInt(), 0xFFFFCC00.toInt(), 0xFF34C759.toInt(),
                    0xFF32ADE6.toInt(), 0xFF5856D6.toInt(), 0xFFAF52DE.toInt())
            if (vertical) {
                LinearGradient(
                        bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                        colors, null, Shader.TileMode.CLAMP)
            } else {
                LinearGradient(
                        bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                        colors, null, Shader.TileMode.CLAMP)
            }
        }
        VolumeStyle.CANDY -> if (vertical) {
            LinearGradient(bounds.centerX(), bounds.bottom, bounds.centerX(), bounds.top,
                    lit(0xFFFF4F9A.toInt(), 0xFFFFC857.toInt(), 0xFF65D6FF.toInt()),
                    null, Shader.TileMode.CLAMP)
        } else {
            LinearGradient(bounds.left, bounds.centerY(), bounds.right, bounds.centerY(),
                    lit(0xFFFF4F9A.toInt(), 0xFFFFC857.toInt(), 0xFF65D6FF.toInt()),
                    null, Shader.TileMode.CLAMP)
        }
        else -> null
    }

    private fun drawSegmentMeter(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            fillColor: Int
    ) {
        val count = 10
        val gap = resources.displayMetrics.density * 3f
        val axisLength = if (vertical) bounds.height() else bounds.width()
        val segmentLength = (axisLength - gap * (count - 1)) / count
        repeat(count) { index ->
            val fraction = (index + 1f) / count
            fillPaint.shader = null
            fillPaint.color = if (fraction <= shown + .001f) {
                fillColor
            } else {
                ColorUtils.setAlphaComponent(fillColor, 0x28)
            }
            val segment = if (vertical) {
                val bottom = bounds.bottom - index * (segmentLength + gap)
                RectF(bounds.left, bottom - segmentLength, bounds.right, bottom)
            } else {
                val left = bounds.left + index * (segmentLength + gap)
                RectF(left, bounds.top, left + segmentLength, bounds.bottom)
            }
            val radius = min(segment.width(), segment.height()) / 2f
            canvas.drawRoundRect(segment, radius, radius, fillPaint)
        }
    }

    private fun drawBeadMeter(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            fillColor: Int
    ) {
        val count = 9
        val beadRadius = min(bounds.width(), bounds.height()) * .48f
        fillPaint.shader = null
        repeat(count) { index ->
            val fraction = index.toFloat() / (count - 1)
            val point = linearPoint(bounds, vertical, fraction, beadRadius)
            fillPaint.color = if (shown > .001f && fraction <= shown + .001f) {
                fillColor
            } else {
                ColorUtils.setAlphaComponent(fillColor, 0x2C)
            }
            val majorScale = if (index == 0 || index == count - 1) 1f else .78f
            canvas.drawCircle(
                    point.first, point.second, beadRadius * majorScale, fillPaint)
        }
    }

    private fun drawDualMeter(canvas: Canvas, bounds: RectF, vertical: Boolean) {
        val first: RectF
        val second: RectF
        if (vertical) {
            val rail = bounds.width() * .3f
            first = RectF(bounds.left, bounds.top, bounds.left + rail, bounds.bottom)
            second = RectF(bounds.right - rail, bounds.top, bounds.right, bounds.bottom)
        } else {
            val rail = bounds.height() * .3f
            first = RectF(bounds.left, bounds.top, bounds.right, bounds.top + rail)
            second = RectF(bounds.left, bounds.bottom - rail, bounds.right, bounds.bottom)
        }
        drawBasicLinearMeter(
                canvas,
                first,
                vertical,
                ColorUtils.setAlphaComponent(accentColorInt, 0x28),
                accentColorInt)
        drawBasicLinearMeter(
                canvas,
                second,
                vertical,
                ColorUtils.setAlphaComponent(secondaryColorInt, 0x28),
                secondaryColorInt)
    }

    private fun drawPulseMeter(canvas: Canvas, bounds: RectF, vertical: Boolean) {
        val slim = RectF(bounds)
        if (vertical) {
            slim.inset(bounds.width() * .31f, 0f)
        } else {
            slim.inset(0f, bounds.height() * .31f)
        }
        drawBasicLinearMeter(
                canvas,
                slim,
                vertical,
                ColorUtils.setAlphaComponent(accentColorInt, 0x22),
                accentColorInt)
        if (shown <= .001f) return
        val point = linearPoint(bounds, vertical, shown)
        val base = min(bounds.width(), bounds.height())
        fillPaint.shader = null
        fillPaint.color = ColorUtils.setAlphaComponent(accentColorInt, 0x20)
        canvas.drawCircle(point.first, point.second, base * 1.3f, fillPaint)
        fillPaint.color = ColorUtils.setAlphaComponent(accentColorInt, 0x60)
        canvas.drawCircle(point.first, point.second, base * .78f, fillPaint)
        fillPaint.color = accentColorInt
        canvas.drawCircle(point.first, point.second, base * .34f, fillPaint)
    }

    private fun drawStepMeter(
            canvas: Canvas,
            bounds: RectF,
            vertical: Boolean,
            fillColor: Int
    ) {
        val count = 9
        val gap = resources.displayMetrics.density * 2f
        val axisLength = if (vertical) bounds.height() else bounds.width()
        val segmentLength = (axisLength - gap * (count - 1)) / count
        fillPaint.shader = null
        repeat(count) { index ->
            val fraction = (index + 1f) / count
            val crossScale = .3f + .7f * fraction
            fillPaint.color = if (fraction <= shown + .001f) {
                fillColor
            } else {
                ColorUtils.setAlphaComponent(fillColor, 0x2C)
            }
            val step = if (vertical) {
                val bottom = bounds.bottom - index * (segmentLength + gap)
                val width = bounds.width() * crossScale
                RectF(
                        bounds.centerX() - width / 2f,
                        bottom - segmentLength,
                        bounds.centerX() + width / 2f,
                        bottom)
            } else {
                val left = bounds.left + index * (segmentLength + gap)
                val height = bounds.height() * crossScale
                RectF(
                        left,
                        bounds.centerY() - height / 2f,
                        left + segmentLength,
                        bounds.centerY() + height / 2f)
            }
            canvas.drawRoundRect(step, baseStroke * .18f, baseStroke * .18f, fillPaint)
        }
    }

    /** Point on a linear meter. [edgeInset] keeps large beads inside their nominal bounds. */
    private fun linearPoint(
            bounds: RectF,
            vertical: Boolean,
            fraction: Float,
            edgeInset: Float = 0f
    ): Pair<Float, Float> {
        val safeFraction = fraction.coerceIn(0f, 1f)
        return if (vertical) {
            Pair(
                    bounds.centerX(),
                    bounds.bottom - edgeInset -
                            (bounds.height() - edgeInset * 2f) * safeFraction)
        } else {
            Pair(
                    bounds.left + edgeInset +
                            (bounds.width() - edgeInset * 2f) * safeFraction,
                    bounds.centerY())
        }
    }

    /**
     * Whether a finger on the arc adjusts the volume.
     *
     * Off on the dedicated volume screen, whose whole surface is this arc: on a persistent screen
     * the arc lands under the swipe-back gesture, so a drag meant to leave was also a volume
     * change. There the crown and the step buttons do the adjusting and the arc is the readout.
     * The transient overlay in `MainActivity` leaves it on - it dismisses itself in a couple of
     * seconds and never competes with a dismissal.
     *
     * Mirrors [CircularProgressSeekBar.touchSeekingEnabled], including seeing an in-flight drag
     * through rather than bailing out mid-gesture.
     */
    var touchAdjustEnabled: Boolean = true

    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!touchAdjustEnabled && !isDragging) return false

        when (barLayout) {
            VolumeLayout.METER,
            VolumeLayout.METER_TOP,
            VolumeLayout.METER_BOTTOM,
            VolumeLayout.BASALT ->
                return handleLinearMeterTouch(
                        event, activeHorizontalMeterBounds(), vertical = false)
            VolumeLayout.VERTICAL_LEFT,
            VolumeLayout.VERTICAL_RIGHT,
            VolumeLayout.PILLAR ->
                return handleLinearMeterTouch(
                        event, activeVerticalMeterBounds(), vertical = true)
            else -> Unit
        }

        val geometries = activeArcGeometries()

        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                val touchedIndex = geometries.indexOfFirst { geometry ->
                    isTouchOnArc(event.x, event.y, geometry)
                }
                if (touchedIndex < 0) return false
                draggingArcIndex = touchedIndex
                isDragging = true
                // The arc sits right where WearableDrawerLayout watches for an edge swipe/hold
                // to open the drawer - without this, a held drag here could get stolen mid-touch.
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> {
                if (!isDragging) {
                    return false
                }
            }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!isDragging) {
                    return false
                }
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            else -> return false
        }

        val geometry = geometries[draggingArcIndex.coerceIn(0, geometries.lastIndex)]
        val fraction = arcTouchFraction(event.x, event.y, geometry)
        volume = fraction
        onVolumeChanged?.invoke(fraction)

        return true
    }

    private fun isTouchOnArc(x: Float, y: Float, geometry: ArcGeometry): Boolean {
        val dx = x - geometry.bounds.centerX()
        val dy = y - geometry.bounds.centerY()
        val radius = geometry.bounds.width() / 2f
        if (kotlin.math.abs(hypot(dx, dy) - radius) > touchBand) return false

        val angleDeg = (Math.toDegrees(atan2(dy, dx).toDouble()) + 360.0) % 360.0
        val delta = directedAngleDelta(angleDeg, geometry.start, geometry.sweep)
        return delta <= kotlin.math.abs(geometry.sweep).toDouble()
    }

    private fun arcTouchFraction(x: Float, y: Float, geometry: ArcGeometry): Float {
        val dx = x - geometry.bounds.centerX()
        val dy = y - geometry.bounds.centerY()
        val angleDeg = (Math.toDegrees(atan2(dy, dx).toDouble()) + 360.0) % 360.0
        val span = kotlin.math.abs(geometry.sweep).toDouble()
        return (directedAngleDelta(angleDeg, geometry.start, geometry.sweep) / span)
                .toFloat()
                .coerceIn(0f, 1f)
    }

    /** Angular distance from [start] measured in [sweep]'s drawing/fill direction. */
    private fun directedAngleDelta(angle: Double, start: Float, sweep: Float): Double =
            if (sweep >= 0f) {
                ((angle - start) + 360.0) % 360.0
            } else {
                ((start - angle) + 360.0) % 360.0
            }

    private fun handleLinearMeterTouch(
            event: MotionEvent,
            bounds: RectF,
            vertical: Boolean
    ): Boolean {
        val expanded = RectF(bounds).apply { inset(-touchBand, -touchBand) }
        when (event.action) {
            MotionEvent.ACTION_DOWN -> {
                if (!expanded.contains(event.x, event.y)) return false
                isDragging = true
                parent?.requestDisallowInterceptTouchEvent(true)
            }
            MotionEvent.ACTION_MOVE -> if (!isDragging) return false
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                if (!isDragging) return false
                isDragging = false
                parent?.requestDisallowInterceptTouchEvent(false)
                return true
            }
            else -> return false
        }
        val fraction = if (vertical) {
            ((bounds.bottom - event.y) / bounds.height()).coerceIn(0f, 1f)
        } else {
            ((event.x - bounds.left) / bounds.width()).coerceIn(0f, 1f)
        }
        volume = fraction
        onVolumeChanged?.invoke(fraction)
        return true
    }
}
