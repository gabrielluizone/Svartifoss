package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A radar screen. The sweep turns while the song plays, the next song is a contact that lights up
 * when the sweep passes it, and the outer ring fills with the song.
 */
internal object SonarScene : Scene() {
    private const val RING = RADIUS - 12f
    private const val SWEEP = RADIUS - 14f
    private const val DISC = 24f
    private const val DISC_Y = CENTER - 26f

    /** Turns of the sweep a second, in radians. */
    private const val TURN = .5f

    /** The colour of the screen: the cover's, moved towards green phosphor. */
    fun phosphor(colors: SceneColors): Int = mix(colors.m[80], 0xFF59FFB4.toInt(), .6f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Sonar(song, pen)

    private class Sonar(song: SceneSong, pen: ScenePen) : Prepared() {
        private val lit = phosphor(song.colors)
        private val grid = grid(song, pen, lit)
        private val disc = CoverDisc(DISC, song.coverShape)
        private val cover = SceneCover(toned(stillCover(song, pen).colors(48), 48, 0xFF02110A.toInt(), lit))
        private val sweep = SweepGradient(0f, 0f, intArrayOf(faded(lit, 0f), faded(lit, .34f), faded(lit, 0f), faded(lit, 0f)),
                floatArrayOf(0f, 1.1f / (2f * PI.toFloat()), 1.1f / (2f * PI.toFloat()) + .001f, 1f))
        private val turn = Matrix()
        private val box = RectF(CENTER - RING, CENTER - RING, CENTER + RING, CENTER + RING)
        private val contacts = FloatArray(4).also {
            val random = SongRandom.of(song.title, song.artist)
            for (contact in 0 until 2) {
                it[contact * 2] = -2.6f + random.next() * 1.8f + (contact + 1) * .9f
                it[contact * 2 + 1] = 54f + random.next() * 22f
            }
        }
        private val fade = LinearGradient(0f, 132f, 0f, 200f, intArrayOf(faded(0xFF010A06.toInt(), 0f),
                faded(0xFF010A06.toInt(), .78f), faded(0xFF010A06.toInt(), .78f)), floatArrayOf(0f, .35f, 1f),
                Shader.TileMode.CLAMP)
        private val label = Lettering(SceneFont("share_tech_mono"), 7.5f)
        private val glass = mix(0xFF020C07.toInt(), song.colors.m[6], .3f)
        private var named = ""
        private var written = ""

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) canvas.drawColor(glass)
            pen.picture(grid)
            if (!now.isMessage) {
                canvas.drawArc(box, -90f, 360f * now.heard.coerceIn(.004f, 1f), false, pen.stroke(lit, 2.2f))
            }
            val angle = now.seconds * TURN + .6f - PI.toFloat() / 2f
            turn.setRotate((angle - 1.1f) * 180f / PI.toFloat())
            turn.postTranslate(CENTER, CENTER)
            sweep.setLocalMatrix(turn)
            canvas.drawCircle(CENTER, CENTER, SWEEP, pen.shade(sweep))
            canvas.drawLine(CENTER, CENTER, CENTER + SWEEP * cos(angle), CENTER + SWEEP * sin(angle),
                    pen.stroke(faded(lit, .9f), 1.2f))

            if (!now.isMessage && now.next != null && now.details) {
                for (contact in 0 until 2) {
                    val at = contacts[contact * 2]
                    val away = contacts[contact * 2 + 1]
                    val since = ((angle - at) % (2f * PI.toFloat()) + 2f * PI.toFloat()) % (2f * PI.toFloat())
                    val shine = if (now.playing) 1f - since / (2f * PI.toFloat()) else .55f
                    val x = CENTER + away * cos(at)
                    val y = CENTER + away * sin(at)
                    pen.glow(x, y, 9f, lit, .6f * shine + .1f)
                    canvas.drawCircle(x, y, 1.8f, pen.fill(faded(lit, .4f + .6f * shine)))
                    if (contact == 0) {
                        if (named != now.nextTitle) {
                            named = now.nextTitle
                            written = "NEXT · " + named.uppercase().take(12)
                        }
                        // To the right of the contact where the round screen leaves room, to its
                        // left otherwise: a contact near the edge cut its name off.
                        val room = CENTER + SceneMath.halfWidth(y - 5f) - 8f - (x + 5f)
                        val right = room >= pen.widthOf(written, label)
                        pen.text(written, if (right) x + 5f else x - 5f, y - 5f, label, faded(lit, .4f + .5f * shine),
                                if (right) android.graphics.Paint.Align.LEFT else android.graphics.Paint.Align.RIGHT)
                    }
                }
            }
            disc.draw(pen, cover, CENTER, DISC_Y, heard = now.moonHeard)
            canvas.drawCircle(CENTER, DISC_Y, DISC, pen.stroke(faded(lit, .6f), 1f))
            if (!now.isMessage) pen.pausedMark(CENTER, DISC_Y, 14f, shown = 1f - now.flow)
            if (now.ground) canvas.drawRect(0f, 132f, SIZE, 212f, pen.shade(fade))
        }
    }

    /** The scope: dark green glass, its rings, its cross and the degrees around its edge. */
    private fun grid(song: SceneSong, pen: ScenePen, lit: Int): Bitmap = pen.paint(song.scale) {
        canvas.drawCircle(CENTER, CENTER, RADIUS, shade(RadialGradient(CENTER, CENTER, RADIUS,
                intArrayOf(faded(lit, .1f), faded(lit, 0f)), null, Shader.TileMode.CLAMP)))
        for (radius in floatArrayOf(30f, 58f, 86f)) canvas.drawCircle(CENTER, CENTER, radius, stroke(faded(lit, .18f), .8f))
        canvas.drawLine(CENTER, 12f, CENTER, SIZE - 12f, stroke(faded(lit, .18f), .8f))
        canvas.drawLine(12f, CENTER, SIZE - 12f, CENTER, stroke(faded(lit, .18f), .8f))
        for (tick in 0 until 72) {
            val a = tick * 2f * PI.toFloat() / 72f
            val long = if (tick % 6 == 0) 7f else 3f
            canvas.drawLine(CENTER + (RADIUS - 4f) * cos(a), CENTER + (RADIUS - 4f) * sin(a),
                    CENTER + (RADIUS - 4f - long) * cos(a), CENTER + (RADIUS - 4f - long) * sin(a),
                    stroke(faded(lit, if (tick % 6 == 0) .5f else .25f), .8f))
        }
        canvas.drawCircle(CENTER, CENTER, RING, stroke(faded(lit, .14f), 2.2f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> {
        val lit = phosphor(now.colors)
        return listOf(
                SceneLine(SceneLine.Part.CLOCK, y = 30f, size = 12f, color = faded(lit, .85f),
                        width = SceneMath.lineWidth(30f, 12f, 6f), top = 17f),
                SceneLine(SceneLine.Part.TITLE, y = 160f, size = 17f, color = 0xFFEAFFF4.toInt(),
                        width = SceneMath.lineWidth(160f, 17f, 24f), top = 144f, min = 12f),
                SceneLine(SceneLine.Part.ARTIST, y = 176f, size = 10.5f, color = lit,
                        width = SceneMath.lineWidth(176f, 10.5f, 28f), top = 162f),
                SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 193f, size = 10f,
                        color = faded(lit, .7f), width = SceneMath.lineWidth(193f, 10f, 20f), top = 178f,
                        marksPause = true))
    }

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> TURN * SWEEP
        else -> now.pace(2f * PI.toFloat() * RING)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (radius in floatArrayOf(30f, 58f, 86f)) canvas.drawCircle(CENTER, CENTER, radius, pen.stroke(now.ink(.14f), .8f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - RING, CENTER - RING, CENTER + RING, CENTER + RING, -90f,
                    360f * now.heard.coerceIn(.01f, 1f), false, pen.stroke(now.ink(.6f), 1.4f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 12f, Lettering(SceneFont(now.clockFamily), 36f), now.ink(.88f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 34f, Lettering(SceneFont(now.titleFamily), 12f), now.ink(.5f), 130f, min = 12f)
        }
    }
}
