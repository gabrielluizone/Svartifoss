package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A forge. The cover sits in a jagged frame of steel on brushed metal, a groove runs around the
 * edge, and the point where the song is throws sparks and glows like hot iron on each beat. The
 * sparks and the glow take the cover's own warm colour, and the pace of the beat is the song's.
 */
internal object AnvilScene : Scene() {
    private const val COVER_Y = 86f
    private const val COVER = 42f
    private const val GROOVE = 100f
    private const val POINTS = 18
    private const val SPARKS = 14

    /** The angle of the point where the song is on the groove, in radians from the top, clockwise. */
    fun angleAt(heard: Float): Float = -PI.toFloat() / 2f + heard.coerceIn(0f, 1f) * 2f * PI.toFloat()

    /** The colour of hot iron, pulled towards the cover's own. */
    fun emberOf(colors: SceneColors): Int = mix(0xFFFF7A26.toInt(), colors.m[60], .3f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Anvil(song, pen)

    private class Anvil(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val edge = coverEdge(song, CENTER, COVER_Y, COVER, 0f)
        private val tempo = tempoOf(song, 150f, 190f)
        private val ember = emberOf(song.colors)
        private val steel = mix(0xFFB9BEC4.toInt(), song.colors.m[70], .15f)
        private val frame = Path().apply {
            val random = SongRandom.of(song.title, song.artist)
            for (point in 0 until POINTS * 2) {
                val angle = point / (POINTS * 2f) * 2f * PI.toFloat() - PI.toFloat() / 2f
                val reach = if (point % 2 == 0) COVER + 13f + random.next() * 4f else COVER + 5f
                val x = CENTER + reach * cos(angle)
                val y = COVER_Y + reach * sin(angle)
                if (point == 0) moveTo(x, y) else lineTo(x, y)
            }
            close()
        }
        private val frameShade = LinearGradient(0f, COVER_Y - COVER - 18f, 0f, COVER_Y + COVER + 18f,
                intArrayOf(mix(0xFFE6E9EC.toInt(), song.colors.m[90], .1f), mix(0xFF4A4F55.toInt(), song.colors.m[30], .1f),
                        mix(0xFF9BA1A8.toInt(), song.colors.m[60], .1f)), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
        private val heat = RadialGradient(CENTER, COVER_Y, COVER, intArrayOf(faded(ember, 0f), faded(ember, .5f)),
                floatArrayOf(.55f, 1f), Shader.TileMode.CLAMP)
        private val sparkAngle = FloatArray(SPARKS)
        private val sparkSpeed = FloatArray(SPARKS)
        private val sparkLife = FloatArray(SPARKS)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 31)
            for (spark in 0 until SPARKS) {
                sparkAngle[spark] = (random.next() - .5f) * 2.2f
                sparkSpeed[spark] = 14f + random.next() * 22f
                sparkLife[spark] = random.next()
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val beat = if (now.details) beatOf(now, tempo, decay = 7f) else 0f
            if (now.details) {
                canvas.drawPath(frame, pen.fill(faded(BLACK, .55f)))
                canvas.drawPath(frame, pen.shade(frameShade))
                canvas.drawPath(frame, pen.stroke(faded(WHITE, .35f), .7f))
            }
            disc.draw(pen, cover, CENTER, COVER_Y, heard = now.moonHeard)
            if (beat > 0f) {
                canvas.save()
                canvas.clipPath(edge)
                canvas.drawCircle(CENTER, COVER_Y, COVER, pen.shade(heat, beat))
                canvas.restore()
            }
            canvas.drawPath(edge, pen.stroke(faded(BLACK, .7f), 1.4f))
            canvas.drawCircle(CENTER, CENTER, GROOVE, pen.stroke(faded(BLACK, .55f), 3f))
            canvas.drawCircle(CENTER, CENTER, GROOVE + 1.4f, pen.stroke(faded(steel, .25f), .6f))
            if (!now.isMessage) {
                val angle = angleAt(now.heard)
                val sweep = Math.toDegrees((angle + PI / 2).toDouble()).toFloat()
                canvas.drawArc(CENTER - GROOVE, CENTER - GROOVE, CENTER + GROOVE, CENTER + GROOVE, -90f, sweep, false,
                        pen.stroke(mix(ember, WHITE, .2f), 2.2f, round = true))
                val x = CENTER + GROOVE * cos(angle)
                val y = CENTER + GROOVE * sin(angle)
                if (now.details) {
                    pen.glow(x, y, 9f + 7f * beat, ember, .55f + .35f * beat)
                    if (now.decorated && now.playing) {
                        for (spark in 0 until SPARKS) {
                            val life = (sparkLife[spark] + now.seconds * 1.6f) % 1f
                            val outward = angle + sparkAngle[spark]
                            val reach = life * sparkSpeed[spark]
                            val sx = x + cos(outward) * reach
                            val sy = y + sin(outward) * reach + life * life * 10f
                            canvas.drawLine(sx, sy, sx - cos(outward) * 2.4f, sy - sin(outward) * 2.4f,
                                    pen.stroke(faded(mix(ember, WHITE, .5f), (1f - life) * now.flow), 1f, round = true))
                        }
                    }
                }
                canvas.drawCircle(x, y, 2.6f, pen.fill(mix(ember, WHITE, .55f)))
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
        }
    }

    /** Brushed steel, lighter in the middle, with a few scratches that are the same for each song. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, SIZE, SIZE,
                intArrayOf(mix(0xFF2C3036.toInt(), song.colors.m[20], .12f), mix(0xFF4B5057.toInt(), song.colors.m[40], .12f),
                        mix(0xFF1A1D21.toInt(), song.colors.m[10], .12f)), floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)))
        val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 5)
        var y = 0f
        while (y < SIZE) {
            canvas.drawLine(0f, y, SIZE, y, stroke(faded(if (random.next() < .5f) WHITE else BLACK, .03f + random.next() * .04f), .5f))
            y += .9f
        }
        repeat(9) {
            val x = random.next() * SIZE
            val y0 = random.next() * SIZE
            canvas.drawLine(x, y0, x + 10f + random.next() * 30f, y0 + (random.next() - .5f) * 8f, stroke(faded(WHITE, .1f), .4f))
        }
        vignette(.55f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 28f, size = 11f, color = faded(0xFFE8ECEF.toInt(), .7f),
                    width = SceneMath.lineWidth(28f, 11f, 16f), top = 17f),
            SceneLine(SceneLine.Part.TITLE, y = 165f, size = 15f, color = 0xFFEFF1F3.toInt(),
                    width = SceneMath.lineWidth(165f, 15f, 16f), top = 151f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 181f, size = 11f, color = mix(emberOf(now.colors), 0xFFC9CED3.toInt(), .45f),
                    width = SceneMath.lineWidth(181f, 11f, 16f), top = 170f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 196f, size = 10f,
                    color = faded(0xFFE8ECEF.toInt(), .64f), width = SceneMath.lineWidth(196f, 10f, 16f), top = 186f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 40f
        else -> now.pace(2f * PI.toFloat() * GROOVE)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, COVER_Y, COVER + 9f, pen.stroke(now.ink(.18f), 1f))
        if (now.showProgress && !now.isMessage) {
            val sweep = now.heard.coerceIn(0f, 1f) * 360f
            canvas.drawArc(CENTER - GROOVE, CENTER - GROOVE, CENTER + GROOVE, CENTER + GROOVE, -90f, sweep, false,
                    pen.stroke(now.ink(.5f), 1.4f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, COVER_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 165f, Lettering(SceneFont(now.titleFamily), 12f, tracking = 1.5f), now.ink(.5f), 150f, min = 12f)
        }
    }
}
