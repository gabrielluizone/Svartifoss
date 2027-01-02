package com.svartifoss.snfell.view.watchface

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.common.ScrollBarShape
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The little film over Settings → Behavior → Lists on the watch: the end of a queue that scrolls
 * into view, rests, and goes back. It is a film because the parts are about movement: the bar is
 * there only while the list moves, the clock only while it rests, and the button grows out of the
 * foot of the screen as the last row leaves it.
 *
 * Times and places only, free of `android.*`, so a test can hold them. [ListsPainter] draws the
 * parts and [WatchPreviewView] the rows, in the look of the queue.
 */
internal object ListsDemo {

    /** [bar] and [clock] from 0 to 1, and [restMs] until the picture changes again: 0 as it moves. */
    class Moment(val scroll: Float, val bar: Float, val clock: Float, val restMs: Long)

    private const val MOVE_MS = 1_100L
    private const val FADE_MS = 300L
    private const val REST_MS = 4_200L

    /** Every part at once, for a phone with its animations off. */
    val STILL = Moment(scroll = 1f, bar = 1f, clock = 1f, restMs = Long.MAX_VALUE)

    fun at(timeMs: Long): Moment {
        val half = MOVE_MS + REST_MS
        val time = Math.floorMod(timeMs, half * 2)
        val since = time % half
        val moved = smooth(since.toFloat() / MOVE_MS)
        val idle = MOVE_MS + ScrollBarShape.IDLE_MS
        val left = (since - idle).toFloat() / FADE_MS
        val bar = if (since < MOVE_MS) min(1f, since.toFloat() / FADE_MS) else 1f - left.coerceIn(0f, 1f)
        return Moment(
                scroll = if (time < half) moved else 1f - moved,
                bar = bar,
                clock = 1f - bar,
                restMs = when {
                    since < MOVE_MS -> 0L
                    since < idle -> idle - since
                    since < idle + FADE_MS -> 0L
                    else -> half - since
                })
    }

    /** Where everything is, in dp of the watch from the top of its screen. */
    class Places(
            val rows: List<Float>,
            /** The row of the arrow, and "Load more" as a row of the list, where there is one. */
            val arrow: Float?,
            val loadMore: Float?,
            /** How much of the button at the edge has come out. */
            val button: Float)

    const val ROWS = 7

    /** The queue goes on below what is loaded, and the song that plays is the last but one. */
    const val PLAYING = ROWS - 2

    fun place(rowDp: Float, spacingDp: Float, screenDp: Float, pieces: ExpressiveWindows, scroll: Float): Places {
        val step = rowDp + spacingDp
        val arrow = ROWS * step
        val end = arrow + if (pieces.backToTop) ExpressiveWindows.BACK_TO_TOP_TARGET_DP + spacingDp else 0f
        val foot = if (pieces.edgeButton) {
            ListsPainter.BUTTON_DP + ListsPainter.BUTTON_MARGIN_DP + ListsPainter.BUTTON_GAP_DP
        } else {
            // The list can be turned until its last row is in the middle. With tall rows the film
            // stops before that, or it would end with no song on the screen.
            val lastSongs = end - arrow + spacingDp + rowDp + LEAST_SONG_DP
            max(LIST_FOOT_DP, min((screenDp - rowDp) / 2f, screenDp - lastSongs))
        }
        val length = if (pieces.edgeButton) end - spacingDp else end + rowDp
        val top = screenDp - foot - length + (1f - scroll) * step * STEPS
        return Places(
                rows = List(ROWS) { top + it * step },
                arrow = (top + arrow).takeIf { pieces.backToTop },
                loadMore = (top + end).takeIf { !pieces.edgeButton },
                button = if (!pieces.edgeButton) 0f else {
                    (screenDp - ListsPainter.BUTTON_MARGIN_DP - ListsPainter.BUTTON_GAP_DP - top - length)
                            .coerceIn(0f, ListsPainter.BUTTON_DP)
                })
    }

    /**
     * How far into the curve of the glass a row is, 0 to 1: the watch's own lists shrink and dim
     * their rows towards both ends of the screen (`ListCurve`).
     */
    fun curve(topDp: Float, rowDp: Float, screenDp: Float): Float {
        val above = topDp + rowDp / 2f < screenDp / 2f
        val left = if (above) topDp + rowDp else screenDp - topDp
        val tall = ((rowDp / screenDp - .15f) / .3f).coerceIn(0f, 1f)
        return smooth(1f - left / (screenDp * (.35f + .2f * tall)))
    }

    private fun smooth(at: Float): Float = at.coerceIn(0f, 1f).let { it * it * (3f - 2f * it) }

    private const val LIST_FOOT_DP = 26f
    private const val LEAST_SONG_DP = 20f

    /** How many rows it goes through. */
    private const val STEPS = 1.7f
}

/** The parts themselves, as the watch draws them. [unit] is a dp of the watch in pixels. */
internal object ListsPainter {
    const val BUTTON_DP = 70f
    const val BUTTON_MARGIN_DP = 3f
    const val BUTTON_GAP_DP = 16f

    private const val BUTTON_CORNER_DP = 24f

    /** Half the button's width as a share of half the screen's, grown and as it comes out. */
    private const val BUTTON_WIDTH = .68f
    private const val BUTTON_LEAST = .5f

    /** The app's own bar: short, with a mark of one size. */
    private const val PLAIN_BAR = 22f
    private const val PLAIN_MARK = 5.5f

    private val path = Path()
    private val box = RectF()

    /** The time on its pill, curved along the rim. [text] brings the typeface. */
    fun clock(
            canvas: Canvas, cx: Float, cy: Float, radius: Float, unit: Float, time: String,
            ink: Int, alpha: Float, text: Paint, plate: Paint
    ) {
        if (alpha <= 0f) return
        text.textSize = 16f * unit
        text.textAlign = Paint.Align.CENTER
        val metrics = text.fontMetrics
        val height = metrics.descent - metrics.ascent
        val outer = radius - ExpressiveWindows.CLOCK_MARGIN_DP * unit
        val baseline = outer + metrics.ascent
        val half = Math.toDegrees((text.measureText(time) / 2f / baseline).toDouble()).toFloat()
        plate.shader = null
        plate.pathEffect = null
        plate.style = Paint.Style.STROKE
        plate.strokeCap = Paint.Cap.ROUND
        plate.strokeWidth = height
        plate.color = faded(if (ink == Legibility.WHITE) Color.BLACK else Color.WHITE,
                ExpressiveWindows.CLOCK_PLATE_ALPHA * alpha)
        round(cx, cy, outer - height / 2f)
        canvas.drawArc(box, 270f - half, half * 2f, false, plate)
        text.color = faded(ink, .75f * alpha)
        round(cx, cy, baseline)
        path.rewind()
        path.addArc(box, 180f, 180f)
        canvas.drawTextOnPath(time, path, 0f, 0f, text)
    }

    /** The bar of the app's own look, [position] along the list. */
    fun plainBar(
            canvas: Canvas, cx: Float, cy: Float, radius: Float, unit: Float, position: Float,
            ink: Int, alpha: Float, mirrored: Boolean, paint: Paint
    ) {
        if (alpha <= 0f) return
        val middle = if (mirrored) 180f else 0f
        val way = if (mirrored) -1f else 1f
        paint.shader = null
        paint.pathEffect = null
        paint.style = Paint.Style.STROKE
        paint.strokeCap = Paint.Cap.ROUND
        paint.strokeWidth = 4f * unit
        round(cx, cy, radius - 4f * unit)
        paint.color = faded(ink, .12f * alpha)
        canvas.drawArc(box, middle - way * PLAIN_BAR / 2f, way * PLAIN_BAR, false, paint)
        paint.color = faded(ink, .8f * alpha)
        canvas.drawArc(box, middle + way * (-PLAIN_BAR / 2f + (PLAIN_BAR - PLAIN_MARK) * position),
                way * PLAIN_MARK, false, paint)
    }

    /**
     * The button at the edge with [height] dp of it out: round shoulders, and a foot that follows
     * the glass. Its own box comes back, for what is written on it.
     */
    fun button(
            canvas: Canvas, cx: Float, bottom: Float, radius: Float, unit: Float, height: Float,
            fill: Int, paint: Paint
    ): RectF {
        val out = (height / BUTTON_DP).coerceIn(0f, 1f)
        val half = radius * BUTTON_WIDTH * (BUTTON_LEAST + (1f - BUTTON_LEAST) * out)
        val foot = bottom - BUTTON_MARGIN_DP * unit
        val top = foot - height * unit
        val corner = min(BUTTON_CORNER_DP, height / 2f) * unit
        path.rewind()
        path.moveTo(cx - half, top + corner)
        path.arcTo(cx - half, top, cx - half + corner * 2f, top + corner * 2f, 180f, 90f, false)
        path.lineTo(cx + half - corner, top)
        path.arcTo(cx + half - corner * 2f, top, cx + half, top + corner * 2f, 270f, 90f, false)
        val deep = foot - (top + corner)
        path.arcTo(cx - half, foot - deep * 2f, cx + half, foot, 0f, 180f, false)
        path.close()
        paint.shader = null
        paint.style = Paint.Style.FILL
        paint.color = fill
        canvas.drawPath(path, paint)
        box.set(cx - half, top, cx + half, foot)
        return box
    }

    /** The outline of the arrow back to the top, round [cx], [cy]. */
    fun arrowOutline(canvas: Canvas, cx: Float, cy: Float, unit: Float, ink: Int, alpha: Float, paint: Paint) {
        val line = ExpressiveWindows.BACK_TO_TOP_LINE_DP * unit
        box.set(cx - ExpressiveWindows.BACK_TO_TOP_WIDTH_DP / 2f * unit,
                cy - ExpressiveWindows.BACK_TO_TOP_HEIGHT_DP / 2f * unit,
                cx + ExpressiveWindows.BACK_TO_TOP_WIDTH_DP / 2f * unit,
                cy + ExpressiveWindows.BACK_TO_TOP_HEIGHT_DP / 2f * unit)
        box.inset(line / 2f, line / 2f)
        paint.shader = null
        paint.pathEffect = null
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = line
        paint.color = faded(ink, ExpressiveWindows.BACK_TO_TOP_LINE_ALPHA * alpha)
        canvas.drawRoundRect(box, box.height() / 2f, box.height() / 2f, paint)
    }

    private fun round(cx: Float, cy: Float, radius: Float) =
            box.set(cx - radius, cy - radius, cx + radius, cy + radius)

    private fun faded(color: Int, alpha: Float): Int =
            (color and 0x00FFFFFF) or ((alpha * 255f).roundToInt().coerceIn(0, 255) shl 24)
}
