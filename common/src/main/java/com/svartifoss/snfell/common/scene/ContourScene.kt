package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.hypot

/**
 * A map whose contour lines come from the light and dark of the cover, so each song has its own
 * country. A route crosses it, and the white dot is where the song is.
 */
internal object ContourScene : Scene() {
    private const val GRID = 46
    private const val LEVELS = 14
    private const val STOPS = 9

    /** How fast the ring around the dot spreads, in dp a second. */
    private const val PULSE = 10f

    /**
     * The pieces of the line at [level] through [values], a grid [across] wide whose cells are [cell]
     * dp: x and y of each end, four numbers a piece.
     */
    fun contour(values: FloatArray, across: Int, level: Float, cell: Float): FloatArray {
        val out = ArrayList<Float>()
        val down = values.size / across
        for (row in 0 until down - 1) for (column in 0 until across - 1) {
            val a = values[row * across + column]
            val b = values[row * across + column + 1]
            val c = values[(row + 1) * across + column + 1]
            val d = values[(row + 1) * across + column]
            val ends = ArrayList<Float>(8)
            fun edge(p0: Float, p1: Float, x0: Float, y0: Float, x1: Float, y1: Float) {
                if ((p0 < level) == (p1 < level)) return
                val share = (level - p0) / (p1 - p0)
                ends += (x0 + (x1 - x0) * share) * cell
                ends += (y0 + (y1 - y0) * share) * cell
            }
            val x = column.toFloat()
            val y = row.toFloat()
            edge(a, b, x, y, x + 1f, y)
            edge(b, c, x + 1f, y, x + 1f, y + 1f)
            edge(d, c, x, y + 1f, x + 1f, y + 1f)
            edge(a, d, x, y, x, y + 1f)
            var index = 0
            while (index + 3 < ends.size) {
                out += ends[index]; out += ends[index + 1]; out += ends[index + 2]; out += ends[index + 3]
                index += 4
            }
        }
        return out.toFloatArray()
    }

    /** The light of the cover over the grid, softened twice, or the noise of the song without one. */
    private fun heights(song: SceneSong, pen: ScenePen): FloatArray {
        val values = if (song.cover != null) {
            val colors = song.cover.colors(GRID)
            FloatArray(GRID * GRID) { lightOf(colors[it]) }
        } else {
            val noise = SceneNoise(SongRandom.seedOf(song.title, song.artist), 7, 7)
            FloatArray(GRID * GRID) { noise.at((it % GRID) / 6f, (it / GRID) / 6f) }
        }
        repeat(2) {
            val before = values.copyOf()
            for (row in 1 until GRID - 1) for (column in 1 until GRID - 1) {
                var sum = 0f
                for (dy in -1..1) for (dx in -1..1) sum += before[(row + dy) * GRID + column + dx]
                values[row * GRID + column] = sum / 9f
            }
        }
        return values
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Contour(song, pen)

    private class Contour(song: SceneSong, pen: ScenePen) : Prepared() {
        private val lines = mix(song.colors.m[70], 0xFFE8DCC0.toInt(), .3f)
        private val trail = song.colors.t[60]
        private val stops = FloatArray(STOPS * 2).also {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) xor 0x5bd1)
            for (stop in 0 until STOPS) {
                val share = stop / (STOPS - 1f)
                it[stop * 2] = lerp(40f, 186f, share) + (random.next() - .5f) * 18f
                it[stop * 2 + 1] = lerp(140f, 52f, share) + (random.next() - .5f) * 30f
            }
        }
        private val lengths = FloatArray(STOPS).also {
            for (stop in 1 until STOPS) {
                it[stop] = it[stop - 1] + hypot(stops[stop * 2] - stops[stop * 2 - 2], stops[stop * 2 + 1] - stops[stop * 2 - 1])
            }
        }
        private val map = map(song, pen, lines)
        private val paper = mix(0xFF0C110E.toInt(), song.colors.m[6], .5f)
        private val whole = Path().apply {
            moveTo(stops[0], stops[1])
            for (stop in 1 until STOPS) lineTo(stops[stop * 2], stops[stop * 2 + 1])
        }
        private val walked = Path()
        private val dashes = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f
            color = faded(trail, .55f)
            pathEffect = DashPathEffect(floatArrayOf(3f, 3f), 0f)
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) canvas.drawColor(paper)
            pen.picture(map)
            canvas.drawPath(whole, dashes)
            if (now.isMessage) return
            val goal = lengths[STOPS - 1] * now.heard.coerceIn(0f, 1f)
            walked.rewind()
            walked.moveTo(stops[0], stops[1])
            var x = stops[0]
            var y = stops[1]
            for (stop in 1 until STOPS) {
                if (lengths[stop] <= goal) {
                    x = stops[stop * 2]
                    y = stops[stop * 2 + 1]
                    walked.lineTo(x, y)
                    continue
                }
                val share = (goal - lengths[stop - 1]) / (lengths[stop] - lengths[stop - 1])
                x = lerp(stops[stop * 2 - 2], stops[stop * 2], share)
                y = lerp(stops[stop * 2 - 1], stops[stop * 2 + 1], share)
                walked.lineTo(x, y)
                break
            }
            canvas.drawPath(walked, pen.stroke(trail, 2.2f, round = true))
            if (now.decorated && now.details && now.flow > .01f) {
                val spread = (now.seconds * PULSE / 10f) % 1f
                canvas.drawCircle(x, y, 4f + spread * 10f, pen.stroke(faded(trail, (1f - spread) * now.flow), 1.2f))
            }
            canvas.drawCircle(x, y, 3.6f, pen.fill(WHITE))
            canvas.drawCircle(x, y, 3.6f, pen.stroke(trail, 1.6f))
        }

        /** The contour lines, the end of the route, the north arrow and the legend's box. */
        private fun map(song: SceneSong, pen: ScenePen, lines: Int): Bitmap {
            val values = heights(song, pen)
            val cell = SIZE / (GRID - 1)
            val pieces = (1 until LEVELS).map { level -> level to contour(values, GRID, level / LEVELS.toFloat(), cell) }
            return pen.paint(song.scale) {
                for ((level, ends) in pieces) {
                    val major = level % 4 == 0
                    canvas.drawLines(ends, stroke(faded(lines, if (major) .75f else .38f), if (major) 1.1f else .6f, round = true))
                }
                val endX = stops[(STOPS - 1) * 2]
                val endY = stops[(STOPS - 1) * 2 + 1]
                canvas.drawPath(polygon(endX, endY - 7f, endX + 4f, endY, endX - 4f, endY), fill(faded(WHITE, .85f)))
                canvas.drawPath(polygon(168f, 33f, 171f, 41f, 165f, 41f), fill(faded(WHITE, .7f)))
                text("N", 168f, 50f, Lettering(SceneFont("space_mono", 700), 9f), faded(WHITE, .7f))
                // Its lower corners follow the round screen, which cut the old square ones off.
                canvas.drawRoundRect(48f, 156f, 178f, 210f, 20f, 20f, fill(faded(0xFF080C0A.toInt(), .86f)))
                canvas.drawRoundRect(48f, 156f, 178f, 210f, 20f, 20f, stroke(faded(lines, .6f), 1f))
            }
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 11f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(22f, 11f, 6f), top = 9f),
            SceneLine(SceneLine.Part.TITLE, y = 177f, size = 15f, color = WHITE, width = 128f, top = 161f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 191f, size = 10f, color = now.colors.m[80], width = 124f, top = 178f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 204f, size = 10f,
                    color = faded(WHITE, .6f), width = SceneMath.lineWidth(204f, 10f, 12f), top = 192f, marksPause = true))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> PULSE
        else -> now.pace(200f)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        now.clock?.let {
            pen.clock(it, CENTER, 122f, Lettering(SceneFont(now.clockFamily, 700), 38f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 146f, Lettering(SceneFont(now.titleFamily), 12f), now.ink(.55f), 150f, min = 12f)
        }
        if (now.showProgress && !now.isMessage) {
            val from = CENTER - 50f
            pen.canvas.drawLine(from, 162f, from + 100f, 162f, pen.stroke(now.ink(.2f), 1f, round = true))
            pen.canvas.drawLine(from, 162f, from + 100f * now.heard.coerceIn(0f, 1f), 162f, pen.stroke(now.ink(.65f), 1.4f, round = true))
        }
    }
}
