package com.svartifoss.snfell.common.scene

import android.graphics.Paint
import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.AmbientGeometry
import com.svartifoss.snfell.common.AodTransportRow
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneColors.Companion.veil
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * The four touch zones as a ring of buttons round the cover, with the icons of whatever the user put
 * on them. The ring fills as the song plays.
 */
internal object WheelScene : Scene() {
    private const val INNER = 76f
    private const val OUTER = 110.5f
    private const val HUB = 71f
    private const val ICON = 25f

    /** How dark it is at the foot of the clock, if the cover does not ask for more. */
    private const val CLOCK_DARK = .27f

    /** Half of the room between two pieces, in radians, and the size of their corners in dp. */
    private const val GAP = .028f
    private const val CORNER = 6f

    private const val QUARTER = PI.toFloat() / 2f
    private const val DEGREES = 90f / QUARTER

    /** The middle of each piece, by the number of its touch zone: left, top, right, bottom. */
    private val PLACES = floatArrayOf(2f * QUARTER, 3f * QUARTER, 0f, QUARTER)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Wheel(song, pen)

    private class Wheel(song: SceneSong, pen: ScenePen) : Prepared() {
        private val window = song.coverShape?.let { CoverWindow(it, CENTER, CENTER, HUB) }
        private val still = still(song, pen, window)
        private val heard = SceneCover(pen.paint(song.scale) {
            pieces { canvas.drawPath(it, fill(mix(BLACK, song.colors.m[40], .92f))) }
        }).shader(0f, 0f, SIZE, SIZE)
        private val whole = RectF(-4f, -4f, SIZE + 4f, SIZE + 4f)
        private val hand = song.colors.m[80]
        private val icons = song.colors.m[90]

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            pen.picture(still)
            window?.night(canvas, now.moonHeard)
            val turn = if (now.isMessage) 0f else now.heard * 4f * QUARTER
            if (turn > 0f) {
                canvas.drawArc(whole, -90f, turn * DEGREES, true, pen.shade(heard))
                if (now.progress != null && now.showHeard) {
                    val across = sin(turn)
                    val up = -cos(turn)
                    canvas.drawLine(CENTER + (INNER + 3f) * across, CENTER + (INNER + 3f) * up,
                            CENTER + (OUTER - 3f) * across, CENTER + (OUTER - 3f) * up,
                            pen.stroke(now.lit(hand), 2.4f, round = true))
                }
            }
            icons(pen, now, (INNER + OUTER) / 2f, ICON, icons)
            if (!now.isMessage) pen.pausedMark(CENTER, CENTER - 9f, 21f, shown = 1f - now.flow)
        }
    }

    private fun icons(pen: ScenePen, now: SceneMoment, radius: Float, size: Float, color: Int) {
        for (zone in PLACES.indices) {
            val icon = now.zones[zone] ?: continue
            pen.icon(icon, CENTER + radius * cos(PLACES[zone]), CENTER + radius * sin(PLACES[zone]), size, color)
        }
    }

    /** Everything that does not move: the ring before any of it was heard, and the cover inside it. */
    private fun still(song: SceneSong, pen: ScenePen, window: CoverWindow?): Bitmap = pen.paint(song.scale) {
        pieces { canvas.drawPath(it, fill(mix(BLACK, song.colors.m[20], .78f))) }
        val top = CENTER - HUB
        val bottom = CENTER + HUB
        val box = window?.box ?: RectF(top, top, bottom, bottom)
        val cover = song.cover?.shader(box.left, box.top, box.width(), box.height())
                ?: LinearGradient(0f, top - 1f, 0f, bottom + 1f, song.colors.m[30], song.colors.m[9], Shader.TileMode.CLAMP)
        val outline = window?.path()
        val wider = window?.path(.3f)
        fun hub(paint: Paint, over: Boolean = true) {
            val path = if (over) wider else outline
            if (path == null) canvas.drawCircle(CENTER, CENTER, if (over) HUB + .3f else HUB, paint)
            else canvas.drawPath(path, paint)
        }
        hub(shade(cover), over = false)
        // Dark at both ends, where the text is. A hair wider, so that none of the cover shows round it.
        hub(shade(LinearGradient(0f, CENTER - 6f, 0f, bottom,
                intArrayOf(faded(BLACK, 0f), faded(BLACK, .66f), faded(BLACK, .92f)), floatArrayOf(0f, .45f, 1f),
                Shader.TileMode.CLAMP)))
        val clock = song.cover?.let { veil(it.lightest(.36f, .07f, .64f, .15f), CLOCK_DARK) } ?: CLOCK_DARK
        hub(shade(LinearGradient(0f, top, 0f, top + 38f,
                intArrayOf(faded(BLACK, max(.6f, clock)), faded(BLACK, clock), faded(BLACK, 0f)),
                floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)))
    }

    private inline fun pieces(outer: Float = OUTER, draw: (Path) -> Unit) =
            PLACES.forEach { draw(piece(it, outer)) }

    /** A quarter of the ring round [middle], with soft corners. */
    private fun piece(middle: Float, outer: Float): Path = Path().apply {
        val from = middle - QUARTER / 2f + GAP
        val to = middle + QUARTER / 2f - GAP
        fun x(radius: Float, angle: Float) = CENTER + radius * cos(angle)
        fun y(radius: Float, angle: Float) = CENTER + radius * sin(angle)
        fun corner(radius: Float, angle: Float, toRadius: Float, toAngle: Float) =
                quadTo(x(radius, angle), y(radius, angle), x(toRadius, toAngle), y(toRadius, toAngle))
        fun arc(radius: Float, start: Float, end: Float) =
                arcTo(RectF(CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius),
                        start * DEGREES, (end - start) * DEGREES)
        arc(outer, from + CORNER / outer, to - CORNER / outer)
        corner(outer, to, outer - CORNER, to)
        lineTo(x(INNER + CORNER, to), y(INNER + CORNER, to))
        corner(INNER, to, INNER, to - CORNER / INNER)
        arc(INNER, to - CORNER / INNER, from + CORNER / INNER)
        corner(INNER, from, INNER + CORNER, from)
        lineTo(x(outer - CORNER, from), y(outer - CORNER, from))
        corner(outer, from, outer, from + CORNER / outer)
        close()
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = CENTER - 51f, size = 13f, color = WHITE, width = 88f,
                    top = CENTER - HUB + 4f),
            SceneLine(SceneLine.Part.TITLE, y = CENTER + 37f, size = 17f, color = WHITE, width = 112f,
                    top = CENTER + 15f),
            SceneLine(SceneLine.Part.ARTIST, y = CENTER + 53f, size = 12.5f, color = now.colors.m[80], width = 88f,
                    top = CENTER + 40f))

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.progress == null || now.durationMs <= 0L) 0f
            else 4f * QUARTER * OUTER * 1000f / now.durationMs

    /** The ring is a little smaller, which keeps it off the edge. */
    private const val OUTER_ALWAYS_ON = RADIUS - AmbientGeometry.EDGE_MARGIN_DP - .5f

    /** The pieces at the left and the right, and a mark in the hub. */
    override val alwaysOnButtons = ((INNER + OUTER_ALWAYS_ON) / 2f).let { middle ->
        listOf(SceneButton(AodTransportRow.PREVIOUS, CENTER - middle, CENTER, 28f, 88f),
                SceneButton(AodTransportRow.PLAY, CENTER, PLAY_Y, 40f, 26f),
                SceneButton(AodTransportRow.NEXT, CENTER + middle, CENTER, 28f, 88f))
    }

    private const val PLAY_Y = CENTER + 53f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val line = now.ink(.4f)
        pieces(OUTER_ALWAYS_ON) { pen.canvas.drawPath(it, pen.stroke(line, 1f)) }
        icons(pen, now, (INNER + OUTER_ALWAYS_ON) / 2f, 20f, now.ink(.6f))
        if (now.showProgress && !now.isMessage && now.progress != null) {
            val turn = now.heard * 4f * QUARTER
            pen.canvas.drawLine(CENTER + (INNER + 3f) * sin(turn), CENTER - (INNER + 3f) * cos(turn),
                    CENTER + (OUTER_ALWAYS_ON - 3f) * sin(turn), CENTER - (OUTER_ALWAYS_ON - 3f) * cos(turn),
                    pen.stroke(now.ink(.9f), 1.6f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 6f, Lettering(SceneFont(now.clockFamily), 42f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 30f, Lettering(SceneFont(now.titleFamily), 14.1f), now.titleInk,
                    118f, min = SceneMath.LEAST_TITLE)
        }
        if (now.showTransport && !now.isMessage) {
            pen.playMark(CENTER, PLAY_Y, 9f, now.playing, now.ink(.6f))
            pen.reaches(PLAY_Y + 9f)
        }
    }
}
