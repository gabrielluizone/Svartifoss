package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.cos
import kotlin.math.sin

/**
 * The main stage of a dance festival. Beams of light in the cover's three colours sweep through the
 * haze to the beat, the cover is shown on the screen of lights behind the decks, and a row of lights
 * below it fills as the song goes on.
 */
internal object LaserScene : Scene() {
    private const val COVER_Y = 82f
    private const val SIDE = 84f
    const val DOTS = 14
    const val LIGHTS = 24
    private const val ROW_Y = 136f
    private const val BEAMS = 6

    private val rowLeft = CENTER - SceneMath.halfWidth(ROW_Y, 22f)
    private val rowRight = CENTER + SceneMath.halfWidth(ROW_Y, 22f)

    /** How many lights of the row are on when [heard] of the song is. */
    fun litAt(heard: Float): Int = (heard.coerceIn(0f, 1f) * LIGHTS + .001f).toInt().coerceAtMost(LIGHTS)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Laser(song, pen)

    private class Laser(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val cover = CoverBox(song, pen, box, 2f)
        private val edge = cover.edge(0f)
        private val frame = cover.edge(2.5f)
        private val tempo = tempoOf(song, 122f, 132f)
        private val beams = intArrayOf(song.colors.m[60], song.colors.s[60], song.colors.t[60])
        private val dots = stillCover(song, pen).colors(DOTS)
        private val lights = IntArray(LIGHTS) { mix(song.colors.m[65], song.colors.t[65], it / (LIGHTS - 1f)) }
        private val sway = FloatArray(BEAMS)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 59)
            for (beam in 0 until BEAMS) sway[beam] = .4f + random.next() * .6f
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val beat = if (now.details) beatOf(now, tempo, decay = 6f) else 0f
            if (now.details && now.decorated) {
                for (beam in 0 until BEAMS) {
                    val left = beam % 2 == 0
                    val fromX = if (left) 28f else SIZE - 28f
                    val angle = (if (left) -.2f else .2f) + sin(now.seconds * sway[beam] + beam) * .55f
                    val toX = fromX + sin(angle) * 260f * if (left) 1f else -1f
                    val toY = 20f + cos(angle) * 40f
                    val color = beams[beam % beams.size]
                    canvas.drawLine(fromX, SIZE - 24f, toX, toY, pen.stroke(faded(color, .18f + .25f * beat), 3.4f))
                    canvas.drawLine(fromX, SIZE - 24f, toX, toY, pen.stroke(faded(mix(color, WHITE, .5f), .4f + .4f * beat), .7f))
                }
            }
            canvas.drawPath(frame, pen.fill(0xFF0A0A0C.toInt()))
            if (now.details) {
                canvas.save()
                cover.clip(pen)
                val cell = cover.bounds.width() / DOTS
                val dot = cell * .38f
                for (row in 0 until DOTS) {
                    for (column in 0 until DOTS) {
                        val color = dots[row * DOTS + column]
                        canvas.drawCircle(cover.bounds.left + (column + .5f) * cell, cover.bounds.top + (row + .5f) * cell,
                                dot * (1f + .15f * beat), pen.fill(color))
                    }
                }
                canvas.restore()
                cover.night(pen, now)
                if (beat > 0f) canvas.drawPath(edge, pen.fill(faded(WHITE, .07f * beat)))
            } else {
                cover.draw(pen, now)
            }
            if (now.showHeard) {
                val lit = if (now.isMessage) 0 else litAt(now.heard)
                val step = (rowRight - rowLeft) / (LIGHTS - 1)
                for (light in 0 until LIGHTS) {
                    val x = rowLeft + light * step
                    val on = light < lit
                    val color = now.lit(lights[light])
                    canvas.drawCircle(x, ROW_Y, 1.8f, pen.fill(if (on) color else faded(color, .18f)))
                    if (on && light == lit - 1 && now.details) pen.glow(x, ROW_Y, 6f, color, .6f)
                }
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
        }
    }

    /** A dark stage in haze, the haze lit faintly in the cover's colour. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                mix(0xFF07060C.toInt(), song.colors.m[6], .2f), mix(0xFF120C1E.toInt(), song.colors.t[14], .3f), Shader.TileMode.CLAMP)))
        glow(CENTER, COVER_Y, 120f, song.colors.m[50], .12f)
        canvas.drawRect(0f, SIZE - 30f, SIZE, SIZE, fill(faded(BLACK, .6f)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 10f, color = faded(WHITE, .75f),
                    width = SceneMath.lineWidth(22f, 10f, 12f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 162f, size = 13f, color = WHITE,
                    width = SceneMath.lineWidth(162f, 13f, 14f), top = 149f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 178f, size = 10f, color = mix(now.colors.s[75], WHITE, .3f),
                    width = SceneMath.lineWidth(178f, 10f, 16f), top = 167f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 194f, size = 10f,
                    color = faded(WHITE, .5f), width = SceneMath.lineWidth(194f, 10f, 18f), top = 184f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 60f
        else -> now.pace(rowRight - rowLeft)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawRect(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f,
                pen.stroke(now.ink(.16f), 1f))
        if (now.showProgress && !now.isMessage) {
            val lit = litAt(now.heard)
            val step = (rowRight - rowLeft) / (LIGHTS - 1)
            for (light in 0 until LIGHTS) canvas.drawCircle(rowLeft + light * step, ROW_Y, if (light < lit) 1.4f else 1f,
                    pen.fill(now.ink(if (light < lit) .55f else .2f)))
        }
        now.clock?.let {
            pen.clock(it, CENTER, COVER_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 162f, Lettering(SceneFont(now.titleFamily), 12f, tracking = 1.5f), now.titleInk, 150f, min = 12f)
        }
    }
}
