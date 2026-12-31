package com.svartifoss.snfell.watch.view

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.common.GroundPicture
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.panel.PanelColors
import com.svartifoss.snfell.common.panel.PanelSkin
import com.svartifoss.snfell.common.meter.SongSeekMeter
import com.svartifoss.snfell.common.panel.SeekSkinMeter
import com.svartifoss.snfell.common.panel.SkinPen
import com.svartifoss.snfell.watch.view.panel.MeterGround
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Display-only progress geometry used while bezel seeking. The edge ring remains the input
 * target underneath; this view only gives the Timeline and Segmented layouts their own visual
 * composition instead of recolouring the same ring. */
class OverlayProgressMeter @JvmOverloads constructor(
        context: Context,
        attrs: AttributeSet? = null,
        defStyleAttr: Int = 0
) : View(context, attrs, defStyleAttr) {

    /** [layout] is the value of `wear_seek_layout` that asks for it. */
    enum class Mode(val layout: String) {
        TIMELINE("timeline"),
        SEGMENTS("segments"),
        TIMELINE_TOP("timeline_top"),
        TIMELINE_BOTTOM("timeline_bottom"),
        SEGMENTS_TOP("segments_top"),
        SEGMENTS_BOTTOM("segments_bottom"),
        CENTER_STACK("center_stack"),
        VERTICAL_LEFT("vertical_left"),
        VERTICAL_RIGHT("vertical_right"),
        DIAL("dial"),
        TWIN("twin"),
        ROSETTE("acoustic_rosette"),
        BARCODE("ticket_barcode"),

        /** The timeline's place, drawn as a travelling wave - see [playing]. */
        WAVE("wave_timeline");

        companion object {
            /** What the player's panel and the progress screen both draw for [layout]. */
            fun of(layout: String): Mode = entries.firstOrNull { it.layout == layout } ?: TIMELINE
        }
    }

    /** A layout's own meter, which takes the place of every drawing but the wave. */
    var skin: PanelSkin? = null
        set(value) {
            if (field !== value) {
                field = value
                invalidate()
            }
        }
    private val skinPen by lazy { SkinPen(resources.displayMetrics.density) }

    /** The colours of the drawing in progress, made to be seen on its ground. */
    private var shownAccent = Color.WHITE
    private var shownSecondary = Color.WHITE

    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val bounds = RectF()
    private val wavePath = Path()

    /** Whether the music plays: the [Mode.WAVE] travels then, and lies flat when it does not.
     *  Nothing else moves here. */
    var playing: Boolean = false
        set(value) {
            if (field != value) {
                field = value
                invalidate()
            }
        }

    private val wave = WaveFrames(this)

    var mode: Mode = Mode.TIMELINE
        set(value) {
            field = value
            invalidate()
        }

    var progress: Float = 0f
        set(value) {
            field = value.coerceIn(0f, 1f)
            invalidate()
        }

    var accentColor: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    var secondaryColor: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    /** Only a [skin] reads it. */
    var tertiaryColor: Int = Color.WHITE
        set(value) {
            field = value
            invalidate()
        }

    private val meterGround = MeterGround()
    private val songMeter by lazy { SongSeekMeter() }
    private var title = ""
    private var artist = ""
    private var timed = false

    fun setSong(title: String, artist: String, durationMs: Long) {
        if (this.title == title && this.artist == artist && timed == (durationMs > 0L)) return
        this.title = title
        this.artist = artist
        timed = durationMs > 0L
        invalidate()
    }

    private fun songTrack() = SongSeekMeter.track(mode.layout, width / 2f, height / 2f,
            min(width, height).toFloat(), resources.displayMetrics.density)

    private val meterSkin: PanelSkin?
        get() = when (mode) {
            Mode.WAVE, Mode.ROSETTE, Mode.BARCODE -> null
            else -> skin
        }

    /** What the meter lies on - see [CircularVolumeBar.ground]. */
    var ground: GroundPicture?
        get() = meterGround.picture
        set(value) {
            if (meterGround.lieOn(value)) invalidate()
        }

    /** Where [mode] draws its meters, which is where the ground is read. */
    private fun tracks(): List<MeterTrack> {
        val density = resources.displayMetrics.density
        fun across(y: Float, half: Float = min(width * .34f, 66f * density)) =
                MeterTrack.Line(width / 2f - half, y, width / 2f + half, y)
        fun upright(x: Float): MeterTrack {
            val half = min(height * .275f, 59f * density)
            return MeterTrack.Line(x, height / 2f + half, x, height / 2f - half)
        }
        return when (mode) {
            Mode.ROSETTE, Mode.BARCODE -> listOfNotNull(songTrack())
            Mode.TIMELINE, Mode.SEGMENTS, Mode.WAVE -> listOf(across(height / 2f + 25f * density))
            Mode.TIMELINE_TOP, Mode.SEGMENTS_TOP -> listOf(across(height * .27f))
            Mode.TIMELINE_BOTTOM, Mode.SEGMENTS_BOTTOM -> listOf(across(height * .73f))
            Mode.CENTER_STACK -> listOf(-15f, 15f).map {
                across(height / 2f + it * density, min(width * .26f, 52f * density))
            }
            Mode.VERTICAL_LEFT -> listOf(upright(width * .22f))
            Mode.VERTICAL_RIGHT -> listOf(upright(width * .78f))
            Mode.DIAL -> listOf(MeterTrack.Arc(
                    width / 2f, height / 2f + 22f * density, min(width, height) * .20f, 135f, 270f))
            Mode.TWIN -> listOf(across(height * .32f), across(height * .68f))
        }
    }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        meterGround.draw(canvas, width, height, 7f * resources.displayMetrics.density, mode,
                meterSkin, ::tracks) { ink ->
            // A layout's own meter keeps the colours it was made for, unless it is turned over.
            if (ink == null || (meterSkin != null && !ink.mirrored)) {
                drawMeter(canvas)
            } else {
                drawMeter(canvas, ink.lit(accentColor), ink.lit(secondaryColor), ink.lit(tertiaryColor))
            }
        }
    }

    private fun drawMeter(
            canvas: Canvas,
            accentColor: Int = this.accentColor,
            secondaryColor: Int = this.secondaryColor,
            tertiaryColor: Int = this.tertiaryColor
    ) {
        shownAccent = accentColor
        shownSecondary = secondaryColor
        val density = resources.displayMetrics.density
        meterSkin?.let { chosen ->
            SeekSkinMeter.panel(
                    skinPen.on(canvas), chosen, mode.layout, width.toFloat(), height.toFloat(),
                    progress, PanelColors(accentColor, secondaryColor, tertiaryColor))
            return
        }
        when (mode) {
            Mode.ROSETTE, Mode.BARCODE -> songTrack()?.let { track ->
                songMeter.draw(canvas, track, title, artist, progress.takeIf { timed },
                        PanelColors(accentColor, secondaryColor, tertiaryColor))
            }
            Mode.TIMELINE -> {
                setHorizontalBounds(density, height / 2f + 25f * density, segmented = false)
                drawTimeline(canvas, density)
            }
            Mode.SEGMENTS -> {
                setHorizontalBounds(density, height / 2f + 25f * density, segmented = true)
                drawSegments(canvas, density)
            }
            Mode.TIMELINE_TOP -> {
                setHorizontalBounds(density, height * .27f, segmented = false)
                drawTimeline(canvas, density)
            }
            Mode.TIMELINE_BOTTOM -> {
                setHorizontalBounds(density, height * .73f, segmented = false)
                drawTimeline(canvas, density)
            }
            Mode.SEGMENTS_TOP -> {
                setHorizontalBounds(density, height * .27f, segmented = true)
                drawSegments(canvas, density)
            }
            Mode.SEGMENTS_BOTTOM -> {
                setHorizontalBounds(density, height * .73f, segmented = true)
                drawSegments(canvas, density)
            }
            Mode.CENTER_STACK -> drawCenterStack(canvas, density)
            Mode.VERTICAL_LEFT -> drawVerticalTimeline(canvas, density, left = true)
            Mode.VERTICAL_RIGHT -> drawVerticalTimeline(canvas, density, left = false)
            Mode.DIAL -> drawDial(canvas, density)
            Mode.TWIN -> drawTwinTimeline(canvas, density)
            Mode.WAVE -> {
                setHorizontalBounds(density, height / 2f + 25f * density, segmented = false)
                wave.next(playing)
                drawWave(canvas, density)
            }
        }
    }

    /** The bar of Android's own media player, at the size it has there. */
    private fun drawWave(canvas: Canvas, density: Float) {
        val stroke = WavyProgress.BAR_DP * density
        val track = MeterTrack.Line(
                bounds.left + stroke / 2f, bounds.centerY(),
                bounds.right - stroke / 2f, bounds.centerY())
        WavyProgress.draw(
                canvas, track, progress, stroke, density,
                0x38FFFFFF, shownAccent, paint, wavePath, wave.height, wave.phase)
        paint.style = Paint.Style.FILL
    }

    private fun setHorizontalBounds(density: Float, centerY: Float, segmented: Boolean) {
        val meterWidth = min(width * .68f, 132f * density)
        val meterHeight = (if (segmented) 9f else 7f) * density
        bounds.set(
                (width - meterWidth) / 2f,
                centerY - meterHeight / 2f,
                (width + meterWidth) / 2f,
                centerY + meterHeight / 2f)
    }

    private fun drawTimeline(canvas: Canvas, density: Float) {
        val radius = bounds.height() / 2f
        paint.style = Paint.Style.FILL
        paint.color = 0x38FFFFFF
        canvas.drawRoundRect(bounds, radius, radius, paint)
        if (progress > 0f) {
            val fill = RectF(bounds.left, bounds.top,
                    bounds.left + bounds.width() * progress, bounds.bottom)
            paint.color = shownAccent
            canvas.drawRoundRect(fill, radius, radius, paint)
        }
        val thumbX = bounds.left + bounds.width() * progress
        paint.color = Color.WHITE
        canvas.drawCircle(thumbX, bounds.centerY(), 4.5f * density, paint)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = density
        paint.color = ColorUtils.setAlphaComponent(shownAccent, 0xD8)
        canvas.drawCircle(thumbX, bounds.centerY(), 6f * density, paint)
        paint.style = Paint.Style.FILL
    }

    private fun drawSegments(canvas: Canvas, density: Float) {
        val count = 12
        val gap = 3f * density
        val segmentWidth = (bounds.width() - gap * (count - 1)) / count
        repeat(count) { index ->
            val left = bounds.left + index * (segmentWidth + gap)
            val segment = RectF(left, bounds.top, left + segmentWidth, bounds.bottom)
            paint.color = if ((index + 1f) / count <= progress + .001f) {
                shownAccent
            } else {
                0x32FFFFFF
            }
            canvas.drawRoundRect(segment, segmentWidth / 2f, segmentWidth / 2f, paint)
        }
    }

    private fun drawVerticalTimeline(canvas: Canvas, density: Float, left: Boolean) {
        val meterHeight = min(height * .55f, 118f * density)
        val meterWidth = 7f * density
        val centerX = if (left) width * .22f else width * .78f
        bounds.set(
                centerX - meterWidth / 2f,
                (height - meterHeight) / 2f,
                centerX + meterWidth / 2f,
                (height + meterHeight) / 2f)
        val radius = meterWidth / 2f
        paint.style = Paint.Style.FILL
        paint.color = 0x38FFFFFF
        canvas.drawRoundRect(bounds, radius, radius, paint)
        val fillTop = bounds.bottom - bounds.height() * progress
        if (progress > 0f) {
            paint.color = shownAccent
            canvas.drawRoundRect(
                    RectF(bounds.left, fillTop, bounds.right, bounds.bottom),
                    radius, radius, paint)
        }
        paint.color = Color.WHITE
        canvas.drawCircle(centerX, fillTop, 4.5f * density, paint)
    }

    private fun drawDial(canvas: Canvas, density: Float) {
        val radius = min(width, height) * .20f
        val cx = width / 2f
        val cy = height / 2f + 22f * density
        bounds.set(cx - radius, cy - radius, cx + radius, cy + radius)
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 7f * density
        paint.color = 0x38FFFFFF
        canvas.drawArc(bounds, 135f, 270f, false, paint)
        paint.color = shownAccent
        canvas.drawArc(bounds, 135f, 270f * progress, false, paint)
        val angle = Math.toRadians((135f + 270f * progress).toDouble())
        val thumbX = cx + cos(angle).toFloat() * radius
        val thumbY = cy + sin(angle).toFloat() * radius
        paint.style = Paint.Style.FILL
        paint.color = Color.WHITE
        canvas.drawCircle(thumbX, thumbY, 4.5f * density, paint)
        paint.strokeCap = Paint.Cap.BUTT
    }

    private fun drawTwinTimeline(canvas: Canvas, density: Float) {
        val meterWidth = min(width * .68f, 132f * density)
        val meterHeight = 7f * density
        val left = (width - meterWidth) / 2f
        val right = (width + meterWidth) / 2f
        listOf(height * .32f, height * .68f).forEachIndexed { index, centerY ->
            bounds.set(
                    left,
                    centerY - meterHeight / 2f,
                    right,
                    centerY + meterHeight / 2f)
            val radius = meterHeight / 2f
            paint.style = Paint.Style.FILL
            paint.color = 0x38FFFFFF
            canvas.drawRoundRect(bounds, radius, radius, paint)

            val fraction = if (index == 0) progress else 1f - progress
            if (fraction > 0f) {
                val fill = if (index == 0) {
                    RectF(left, bounds.top, left + meterWidth * fraction, bounds.bottom)
                } else {
                    RectF(right - meterWidth * fraction, bounds.top, right, bounds.bottom)
                }
                paint.color = if (index == 0) shownAccent else shownSecondary
                canvas.drawRoundRect(fill, radius, radius, paint)
            }
        }
    }

    private fun drawCenterStack(canvas: Canvas, density: Float) {
        val meterWidth = min(width * .52f, 104f * density)
        val meterHeight = 6f * density
        listOf(height / 2f - 15f * density, height / 2f + 15f * density)
                .forEachIndexed { index, centerY ->
                    bounds.set((width - meterWidth) / 2f, centerY - meterHeight / 2f,
                            (width + meterWidth) / 2f, centerY + meterHeight / 2f)
                    val radius = meterHeight / 2f
                    paint.style = Paint.Style.FILL
                    paint.color = 0x30FFFFFF
                    canvas.drawRoundRect(bounds, radius, radius, paint)
                    val fraction = if (index == 0) progress else progress * .72f
                    if (fraction > 0f) {
                        paint.color = if (index == 0) shownAccent else shownSecondary
                        canvas.drawRoundRect(RectF(bounds.left, bounds.top,
                                bounds.left + bounds.width() * fraction, bounds.bottom),
                                radius, radius, paint)
                    }
                }
    }
}
