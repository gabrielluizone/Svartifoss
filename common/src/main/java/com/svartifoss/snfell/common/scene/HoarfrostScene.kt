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
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A frozen forest in fog. The cover is a disc of frost above bare trees, snow falls slowly, and the
 * frost creeps along the horizon as the song goes on. The snow and the frost take the cover's own
 * colours: white or grey on a grey cover, and the colour of any other.
 */
internal object HoarfrostScene : Scene() {
    private const val COVER_Y = 80f
    private const val COVER = 44f
    private const val HORIZON = 148f
    private const val FLAKES = 70
    private const val SPIKES = 26

    private val left = CENTER - SceneMath.halfWidth(HORIZON, 8f)
    private val right = CENTER + SceneMath.halfWidth(HORIZON, 8f)

    /** What the snow is: the cover's lightest colour, near white. */
    fun snowOf(colors: SceneColors): Int = mix(colors.m[90], WHITE, .45f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Hoarfrost(song, pen)

    private class Hoarfrost(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val trees = trees(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val edge = coverEdge(song, CENTER, COVER_Y, COVER, 0f)
        private val snow = snowOf(song.colors)
        private val rime = RadialGradient(CENTER, COVER_Y, COVER, intArrayOf(faded(snow, 0f), faded(snow, .45f)),
                floatArrayOf(.6f, 1f), Shader.TileMode.CLAMP)
        private val spikes = Path().apply {
            val random = SongRandom.of(song.title, song.artist)
            repeat(SPIKES) {
                val angle = random.next() * 2f * PI.toFloat()
                val reach = 2f + random.next() * 5f
                val bend = (random.next() - .5f) * .1f
                moveTo(CENTER + (COVER - 1f) * cos(angle), COVER_Y + (COVER - 1f) * sin(angle))
                lineTo(CENTER + (COVER + reach) * cos(angle + bend), COVER_Y + (COVER + reach) * sin(angle + bend))
            }
        }
        private val flakeX = FloatArray(FLAKES)
        private val flakeY = FloatArray(FLAKES)
        private val flakeFall = FloatArray(FLAKES)
        private val flakeSize = FloatArray(FLAKES)
        private val crystal = Path()
        // A slow song lets its snow fall slowly, a fast one faster.
        private val pace = tempoOf(song, .7f, 1.3f)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 23)
            for (flake in 0 until FLAKES) {
                flakeFall[flake] = 5f + random.next() * 8f
                flakeX[flake] = random.next() * SIZE
                flakeY[flake] = random.next() * SIZE
                flakeSize[flake] = .4f + random.next() * .9f
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            if (now.details) {
                val time = now.seconds * pace
                for (flake in 0 until FLAKES) {
                    val y = ((flakeY[flake] + time * flakeFall[flake]) % SIZE + SIZE) % SIZE
                    val x = flakeX[flake] + sin(time * .6f + flake) * 4f
                    canvas.drawCircle(x, y, flakeSize[flake], pen.fill(faded(snow, .25f + flakeSize[flake] * .4f)))
                }
            }
            disc.draw(pen, cover, CENTER, COVER_Y, heard = now.moonHeard)
            if (now.details) {
                canvas.save()
                canvas.clipPath(edge)
                canvas.drawCircle(CENTER, COVER_Y, COVER, pen.shade(rime))
                canvas.restore()
                canvas.drawPath(spikes, pen.stroke(faded(snow, .45f), .6f))
            }
            if (!now.isMessage && now.showHeard) {
                val end = lerp(left, right, now.heard.coerceIn(.004f, 1f))
                val frost = now.open(snow)
                canvas.drawLine(left, HORIZON, right, HORIZON, pen.stroke(faded(frost, .12f), .8f))
                canvas.drawLine(left, HORIZON, end, HORIZON, pen.stroke(now.lit(faded(frost, .75f)), 1f))
                var x = left + 8f
                while (x < end) {
                    for (arm in 0 until 3) {
                        val angle = arm * PI.toFloat() / 3f
                        crystal.rewind()
                        crystal.moveTo(x - cos(angle) * 2.2f, HORIZON - sin(angle) * 2.2f)
                        crystal.lineTo(x + cos(angle) * 2.2f, HORIZON + sin(angle) * 2.2f)
                        canvas.drawPath(crystal, pen.stroke(now.lit(faded(frost, .6f)), .5f))
                    }
                    x += 14f
                }
            }
            if (now.details) pen.picture(trees)
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
        }
    }

    /** Cold night, lighter where the fog lies on the horizon. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                intArrayOf(mix(0xFF0D1216.toInt(), song.colors.m[10], .15f), mix(0xFF202A32.toInt(), song.colors.m[30], .12f),
                        mix(0xFF090C0F.toInt(), song.colors.m[6], .1f)), floatArrayOf(0f, .62f, 1f), Shader.TileMode.CLAMP)))
        glow(CENTER, HORIZON, 130f, mix(0xFF9FB2C0.toInt(), song.colors.m[70], .25f), .12f)
    }

    /** Bare trees along the foot of the glass, branching the same way every time, and the grain of film. */
    private fun trees(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val random = SongRandom(41)
        val bark = mix(0xFF04070A.toInt(), song.colors.m[6], .2f)
        fun branch(x: Float, y: Float, length: Float, angle: Float, width: Float, depth: Int) {
            val x2 = x + cos(angle) * length
            val y2 = y + sin(angle) * length
            canvas.drawLine(x, y, x2, y2, stroke(bark, width, round = true))
            if (depth <= 0) return
            val forks = 2 + if (random.next() < .4f) 1 else 0
            repeat(forks) {
                branch(x2, y2, length * (.55f + random.next() * .2f), angle + (random.next() - .5f) * 1.3f, width * .62f, depth - 1)
            }
        }
        val stands = floatArrayOf(18f, 62f, 42f, 48f, 70f, 34f, 96f, 26f, 128f, 30f, 152f, 40f, 178f, 52f, 204f, 64f)
        for (tree in 0 until stands.size / 2) {
            branch(stands[tree * 2] + (random.next() - .5f) * 8f, SIZE + 4f, stands[tree * 2 + 1] * .55f,
                    -PI.toFloat() / 2f + (random.next() - .5f) * .2f, 2.6f, 4)
        }
        grain(1600, 50, faded(WHITE, .07f), faded(BLACK, .18f), .8f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 13f, color = faded(snowOf(now.colors), .7f),
                    width = SceneMath.lineWidth(22f, 13f, 10f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 15f, color = mix(snowOf(now.colors), 0xFFDFE6EB.toInt(), .5f),
                    width = SceneMath.lineWidth(172f, 15f, 16f), top = 157f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 189f, size = 12f, color = mix(now.colors.m[70], 0xFF9AA8B2.toInt(), .5f),
                    width = SceneMath.lineWidth(189f, 12f, 16f), top = 177f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 204f, size = 10f,
                    color = faded(snowOf(now.colors), .5f), width = SceneMath.lineWidth(204f, 10f, 10f), top = 193f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 17f
        else -> now.pace(right - left)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, COVER_Y, COVER, pen.stroke(now.ink(.16f), 1f))
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(left, right, HORIZON, now.heard, now.ink(.55f), 1.2f)
        }
        now.clock?.let {
            pen.clock(it, CENTER, COVER_Y + 12f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 172f, Lettering(SceneFont(now.titleFamily), 12f, tracking = 2.5f), now.titleInk, 150f, min = 12f)
        }
    }
}
