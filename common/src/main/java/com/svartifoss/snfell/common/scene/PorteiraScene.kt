package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Sunset on the farm, by the gate. The cover is the sun and goes down as the song goes on, behind
 * the field when the layout's own ground is there. The sky takes the cover's colours, birds fly
 * home and fireflies come out as it gets dark.
 */
internal object PorteiraScene : Scene() {
    private const val HORIZON = 142f
    private const val SUN = 34f
    private const val RISEN = 76f
    private const val BIRDS = 5
    private const val FIREFLIES = 12

    /** Where the sun is when [heard] of the song is, behind the field when there is one. */
    fun sunAt(heard: Float, ground: Boolean): Float =
            lerp(RISEN, if (ground) 148f else 118f, SceneMath.smooth(0f, 1f, heard))

    /** The warm light of the sunset, in the cover's colour. */
    fun sunsetOf(colors: SceneColors): Int = mix(0xFFFF9A4A.toInt(), colors.m[60], .35f)

    /** The sun stands well above the field while it does not set. */
    override val rest: Float get() = .35f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Porteira(song, pen)

    private class Porteira(song: SceneSong, pen: ScenePen) : Prepared() {
        private val sky = sky(song, pen)
        private val field = field(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(SUN, song.coverShape)
        private val sunset = sunsetOf(song.colors)
        private val firefly = mix(0xFFFFE27A.toInt(), song.colors.m[90], .25f)
        private val bird = Path()
        private val birdX = FloatArray(BIRDS)
        private val birdY = FloatArray(BIRDS)
        private val birdPace = FloatArray(BIRDS)
        private val flyX = FloatArray(FIREFLIES)
        private val flyY = FloatArray(FIREFLIES)
        private val flyPhase = FloatArray(FIREFLIES)
        // The birds fly home as fast as the song goes.
        private val pace = tempoOf(song, .7f, 1.3f)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 47)
            for (one in 0 until BIRDS) {
                birdX[one] = random.next() * SIZE
                birdY[one] = 34f + random.next() * 40f
                birdPace[one] = 4f + random.next() * 5f
            }
            for (one in 0 until FIREFLIES) {
                flyX[one] = 30f + random.next() * (SIZE - 60f)
                flyY[one] = HORIZON + 6f + random.next() * 26f
                flyPhase[one] = random.next() * 2f * PI.toFloat()
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val heard = if (now.isMessage) rest else now.heard
            val y = sunAt(heard, now.ground)
            if (now.ground) pen.picture(sky)
            if (now.details) pen.glow(CENTER, y, SUN * 2.6f, now.lit(sunset), .45f * (1f - .5f * heard))
            if (now.ground) {
                canvas.save()
                canvas.clipRect(0f, 0f, SIZE, HORIZON)
            }
            pen.through(now.heardInk)
            disc.draw(pen, cover, CENTER, y, heard = now.moonHeard)
            pen.through(null)
            if (now.ground) canvas.restore()
            if (now.details) {
                for (one in 0 until BIRDS) {
                    val x = ((birdX[one] - now.seconds * pace * birdPace[one]) % (SIZE + 20f) + SIZE + 20f) % (SIZE + 20f) - 10f
                    val wing = 2.6f + 1.4f * sin(now.seconds * 5f + one)
                    bird.rewind()
                    bird.moveTo(x - 4f, birdY[one] - wing * .4f)
                    bird.quadTo(x - 2f, birdY[one] - wing, x, birdY[one])
                    bird.quadTo(x + 2f, birdY[one] - wing, x + 4f, birdY[one] - wing * .4f)
                    canvas.drawPath(bird, pen.stroke(faded(mix(BLACK, sunset, .25f), .7f), .9f, round = true))
                }
            }
            if (now.ground) pen.picture(field)
            if (now.details) {
                val dusk = SceneMath.smooth(.45f, 1f, heard)
                if (dusk > 0f) {
                    for (one in 0 until FIREFLIES) {
                        val shine = dusk * (.35f + .65f * abs(sin(now.seconds * 1.3f + flyPhase[one])))
                        val x = flyX[one] + sin(now.seconds * .7f + flyPhase[one]) * 5f
                        val fy = flyY[one] + cos(now.seconds * .5f + flyPhase[one]) * 3f
                        pen.glow(x, fy, 4f, firefly, .45f * shine)
                        canvas.drawCircle(x, fy, .9f, pen.fill(faded(firefly, shine)))
                    }
                }
            }
            if (!now.isMessage) pen.pausedMark(CENTER, minOf(y, HORIZON - 16f), 14f, shown = 1f - now.flow)
        }
    }

    /** The sky of a sunset in the cover's colours: deep above, burning low. */
    private fun sky(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, HORIZON + 1f, shade(LinearGradient(0f, 0f, 0f, HORIZON,
                intArrayOf(mix(0xFF2B2350.toInt(), song.colors.t[25], .3f), mix(0xFFC2506A.toInt(), song.colors.s[55], .3f),
                        mix(0xFFFFB25A.toInt(), song.colors.m[70], .3f)), floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)))
    }

    /** The field below the horizon, the dirt road to the gate, and the fence posts. */
    private fun field(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val dark = mix(0xFF1F2A14.toInt(), song.colors.m[12], .15f)
        canvas.drawRect(0f, HORIZON, SIZE, SIZE, shade(LinearGradient(0f, HORIZON, 0f, SIZE,
                mix(0xFF3E4A22.toInt(), song.colors.m[30], .15f), dark, Shader.TileMode.CLAMP)))
        canvas.drawPath(polygon(CENTER - 4f, HORIZON, CENTER + 4f, HORIZON, CENTER + 70f, SIZE, CENTER - 70f, SIZE),
                shade(LinearGradient(0f, HORIZON, 0f, SIZE, mix(0xFF8A6A44.toInt(), song.colors.m[50], .15f),
                        mix(0xFF3A2A1C.toInt(), song.colors.m[15], .15f), Shader.TileMode.CLAMP), .55f))
        val post = mix(0xFF1A120C.toInt(), song.colors.m[8], .2f)
        for (side in intArrayOf(-1, 1)) {
            var step = 0
            while (step < 6) {
                val depth = step / 5f
                val x = CENTER + side * lerp(14f, 100f, depth)
                val base = lerp(HORIZON + 2f, SIZE - 6f, depth)
                val tall = lerp(4f, 22f, depth)
                canvas.drawLine(x, base, x, base - tall, stroke(post, lerp(.8f, 3f, depth), round = true))
                step++
            }
            canvas.drawLine(CENTER + side * 14f, HORIZON - 1f, CENTER + side * 100f, SIZE - 22f, stroke(faded(post, .8f), .8f))
            canvas.drawLine(CENTER + side * 14f, HORIZON + 1f, CENTER + side * 100f, SIZE - 14f, stroke(faded(post, .8f), .8f))
        }
        canvas.drawLine(0f, HORIZON, SIZE, HORIZON, stroke(faded(WHITE, .12f), .6f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 11f, color = faded(WHITE, .78f),
                    width = SceneMath.lineWidth(24f, 11f, 14f), top = 12f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 16f, color = 0xFFFFF4E2.toInt(),
                    width = SceneMath.lineWidth(172f, 16f, 18f), top = 158f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 188f, size = 11f, color = mix(sunsetOf(now.colors), 0xFFF1D9B8.toInt(), .5f),
                    width = SceneMath.lineWidth(188f, 11f, 18f), top = 177f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                    color = faded(0xFFFFF4E2.toInt(), .62f), width = SceneMath.lineWidth(203f, 10f, 16f), top = 192f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 12f
        else -> now.pace(148f - RISEN)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val half = SceneMath.halfWidth(HORIZON, 10f)
        canvas.drawLine(CENTER - half, HORIZON, CENTER + half, HORIZON, pen.stroke(now.ink(.3f), 1f))
        if (now.showProgress && !now.isMessage) {
            val y = sunAt(now.heard, ground = false)
            canvas.drawCircle(CENTER, y, SUN, pen.stroke(now.ink(.2f), 1f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 92f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 172f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 150f, min = 12f)
        }
    }
}
