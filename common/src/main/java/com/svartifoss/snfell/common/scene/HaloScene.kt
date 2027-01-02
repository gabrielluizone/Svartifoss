package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.asin
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/**
 * The ring that ice in the air draws around a low winter sun. The cover is the sun over a field of
 * snow, the ring is split into the cover's three colours, and its bright spot, which is called a sun
 * dog, climbs out of the snow on one side as the song begins and sets on the other as it ends.
 */
internal object HaloScene : Scene() {
    private const val SUN_Y = 99f
    private const val SUN = 37f
    private const val RING = 79f
    private const val HORIZON = 140f
    private const val CRYSTALS = 34

    /** How many steps the light of the ring ends in, and how wide one is, in degrees. */
    private const val FADE = 7
    private const val STEP = 2.5f
    private const val AROUND = 2f * PI.toFloat()

    /** How far below the height of the sun the ring meets the snow, as an angle. */
    private val dip = asin((HORIZON - SUN_Y) / RING)
    private val sweep = PI.toFloat() + 2f * dip

    /** Where the sun dog is when [heard] of the song is, in radians from three o'clock. */
    fun dogAt(heard: Float): Float = PI.toFloat() - dip + sweep * heard.coerceIn(0f, 1f)

    private fun degrees(angle: Float): Float = angle * 180f / PI.toFloat()

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Halo(song, pen)

    private class Halo(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val ring = ring(song, pen, crowned = false)
        private val dim = ring(song, pen, crowned = true)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(SUN, song.coverShape)
        private val edge = coverEdge(song, CENTER, SUN_Y, SUN, .6f)
        private val light = song.colors.m[80]
        private val core = mix(song.colors.m[90], WHITE, .6f)
        // The spot is drawn out along the ring, and is gone a little way to each side.
        private val drawnOut = SweepGradient(0f, 0f, intArrayOf(core, faded(core, 0f), faded(core, 0f), core),
                floatArrayOf(0f, .045f, .955f, 1f))
        private val wide = RectF(CENTER - SIZE, SUN_Y - SIZE, CENTER + SIZE, SUN_Y + SIZE)
        private val lit = BitmapShader(ring, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(SIZE / ring.width, SIZE / ring.height) })
        }
        private val glint = Path()
        private val tempo = tempoOf(song, 72f, 104f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val beat = if (now.details) beatOf(now, tempo, decay = 2.4f) else 0f
            if (now.ground) pen.picture(ground)
            pen.glow(CENTER, SUN_Y, SUN + 24f + 5f * beat, light, .42f + .14f * beat)
            pen.picture(if (now.details) dim else ring, if (now.isMessage) .5f else .34f)
            if (!now.isMessage) {
                shine(pen, now)
                if (now.showHeard) dog(pen, now, dogAt(now.heard), beat)
            }
            if (now.details) crystals(pen, now)
            disc.draw(pen, cover, CENTER, SUN_Y, heard = now.moonHeard)
            canvas.drawPath(edge, pen.stroke(faded(core, .85f), 1.3f))
            if (!now.isMessage) pen.pausedMark(CENTER, SUN_Y, 13f, shown = 1f - now.flow)
        }

        /**
         * The part of the ring the song has lit, as a slice around the sun. It fades out in a few steps
         * before the sun dog, whose light covers them: its end was a straight edge through the sky.
         */
        private fun shine(pen: ScenePen, now: SceneMoment) {
            val strong = .8f + .2f * now.flow
            val from = degrees(dogAt(0f)) - 8f
            val until = degrees(dogAt(now.heard)) - FADE * STEP
            if (until > from) pen.canvas.drawArc(wide, from, until - from, true, pen.shade(lit, strong))
            for (step in 0 until FADE) {
                pen.canvas.drawArc(wide, until + step * STEP, STEP, true,
                        pen.shade(lit, strong * (1f - (step + 1f) / (FADE + 1f))))
            }
        }

        private fun dog(pen: ScenePen, now: SceneMoment, at: Float, beat: Float) {
            val canvas = pen.canvas
            val light = now.lit(light)
            val core = now.lit(core)
            val x = CENTER + RING * cos(at)
            val y = SUN_Y + RING * sin(at)
            // Its light runs out away from the sun.
            pen.glow(x + 5f * cos(at), y + 5f * sin(at), 20f + 4f * beat, light, .55f + .3f * beat)
            pen.glow(x, y, 9f + 2f * beat, core, .8f)
            canvas.save()
            canvas.translate(CENTER, SUN_Y)
            canvas.rotate(degrees(at))
            val line = pen.stroke(WHITE, 3.4f)
            if (now.heardInk == null) line.shader = drawnOut else line.color = faded(core, .45f)
            canvas.drawArc(-RING, -RING, RING, RING, -16f, 32f, false, line)
            line.shader = null
            canvas.restore()
            canvas.drawCircle(x, y, 3.1f, pen.fill(mix(core, WHITE, .6f)))
        }

        /** Crystals sink through the air and flash where they turn towards the light. */
        private fun crystals(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            for (one in 0 until CRYSTALS) {
                val fall = 3f + scatter(one * 7 + 1) * 5f
                val y = (scatter(one * 7 + 2) * 170f + now.seconds * fall) % 170f + 8f
                val x = scatter(one * 7 + 3) * SIZE + sin(now.seconds * .4f + one) * 3f
                val turn = sin(now.seconds * (1.2f + scatter(one * 7 + 4) * 1.6f) + one * 2.4f)
                val flash = smooth(.45f, 1f, turn)
                val size = .8f + scatter(one * 7 + 5) * 1.1f
                if (flash <= 0f) {
                    canvas.drawCircle(x, y, .45f, pen.fill(faded(core, .25f)))
                } else {
                    canvas.drawPath(sparklePath(glint, x, y, size * (1f + 1.6f * flash)),
                            pen.fill(faded(core, .25f + .7f * flash)))
                }
            }
        }
    }

    /**
     * The ring alone. Its inner edge is sharp and its light runs out beyond it, as in the sky, where
     * the colours lie in that order too. [crowned], a second arc opens away from it at its top, where
     * they touch.
     */
    private fun ring(song: SceneSong, pen: ScenePen, crowned: Boolean): Bitmap {
        val inner = mix(song.colors.m[70], WHITE, .1f)
        val middle = mix(song.colors.s[80], WHITE, .45f)
        val outer = song.colors.t[70]
        return pen.dots(song.scale * .6f, SIZE, SIZE) { x, y ->
            val from = hypot(x - CENTER, y - SUN_Y) - RING
            val rise = smooth(-4.5f, 0f, from)
            val aside = abs(x - CENTER)
            val above = SUN_Y - RING - aside * aside / 190f - y
            val arc = if (!crowned) 0f else
                .7f * exp(-aside / 20f) * smooth(-3f, 0f, above) * exp(-maxOf(0f, above) / 5f)
            val strength = maxOf(rise * exp(-maxOf(0f, from) / 7.5f), arc) * smooth(HORIZON + 1f, HORIZON - 9f, y)
            if (strength < .004f) 0 else {
                val color = if (from < 2f) mix(inner, middle, smooth(-3f, 2f, from))
                        else mix(middle, outer, smooth(2f, 11f, from))
                faded(color, strength)
            }
        }
    }

    /** A clear cold evening, darker inside the ring, and snow that holds the last light. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, HORIZON + 4f, shade(LinearGradient(0f, 0f, 0f, HORIZON,
                intArrayOf(mix(song.colors.s[8], 0xFF0A101C.toInt(), .5f),
                        mix(song.colors.s[20], 0xFF1B2A40.toInt(), .45f),
                        mix(song.colors.m[40], 0xFF5A6C86.toInt(), .4f)),
                        floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)))
        glow(CENTER, HORIZON - 6f, 120f, song.colors.m[70], .34f)
        canvas.drawCircle(CENTER, SUN_Y, RING - 3f, fill(faded(BLACK, .16f)))
        glow(CENTER, SUN_Y, 62f, song.colors.m[80], .35f)
        // Hills far away, then the field.
        val far = mix(song.colors.s[25], 0xFF2C3A52.toInt(), .45f)
        canvas.drawPath(shape {
            moveTo(0f, HORIZON + 3f)
            cubicTo(30f, HORIZON - 9f, 52f, HORIZON - 1f, 78f, HORIZON - 3f)
            cubicTo(112f, HORIZON - 6f, 146f, HORIZON + 2f, 170f, HORIZON - 5f)
            cubicTo(190f, HORIZON - 11f, 208f, HORIZON - 4f, SIZE, HORIZON - 2f)
            lineTo(SIZE, HORIZON + 10f)
            lineTo(0f, HORIZON + 10f)
            close()
        }, fill(far))
        canvas.drawPath(shape {
            moveTo(0f, HORIZON + 4f)
            cubicTo(60f, HORIZON - 3f, 150f, HORIZON - 2f, SIZE, HORIZON + 5f)
            lineTo(SIZE, SIZE)
            lineTo(0f, SIZE)
            close()
        }, shade(LinearGradient(0f, HORIZON, 0f, SIZE,
                intArrayOf(mix(song.colors.m[60], 0xFFB9C7DA.toInt(), .5f),
                        mix(song.colors.s[30], 0xFF35445E.toInt(), .5f),
                        mix(song.colors.s[12], 0xFF111A2A.toInt(), .5f)),
                        floatArrayOf(0f, .2f, 1f), Shader.TileMode.CLAMP)))
        glow(CENTER, HORIZON + 6f, 46f, mix(song.colors.m[90], WHITE, .4f), .5f)
        val random = SongRandom(61)
        repeat(7) {
            val y = HORIZON + 12f + random.next() * 60f
            val x = random.next() * SIZE
            val long = 30f + random.next() * 50f
            canvas.drawPath(shape {
                moveTo(x - long, y)
                quadTo(x, y - 3f - random.next() * 3f, x + long, y + 1f)
            }, stroke(faded(WHITE, .07f), 1.2f, round = true))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 51f, size = 13f, color = faded(WHITE, .9f), width = 70f, top = 37f),
            SceneLine(SceneLine.Part.TITLE, y = 170f, size = 18f, color = WHITE,
                    width = SceneMath.lineWidth(170f, 18f, 16f), top = 154f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 187f, size = 12f, color = mix(now.colors.m[90], WHITE, .4f),
                    width = SceneMath.lineWidth(187f, 12f, 16f), top = 176f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 202f, size = 10.5f,
                    color = faded(WHITE, .68f), width = SceneMath.lineWidth(202f, 10.5f, 12f), top = 191f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 9f
        else -> now.pace(RING * sweep)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val from = degrees(dogAt(0f))
        canvas.drawArc(CENTER - RING, SUN_Y - RING, CENTER + RING, SUN_Y + RING, from, degrees(sweep), false,
                pen.stroke(now.ink(.2f), 1f))
        canvas.drawLine(CENTER - 88f, HORIZON, CENTER + 88f, HORIZON, pen.stroke(now.ink(.16f), .8f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - RING, SUN_Y - RING, CENTER + RING, SUN_Y + RING, from, degrees(sweep) * now.heard,
                    false,
                    pen.stroke(now.ink(.62f), 1.6f, round = true))
            val at = dogAt(now.heard)
            canvas.drawCircle(CENTER + RING * cos(at), SUN_Y + RING * sin(at), 3f, pen.fill(now.ink(.9f)))
        }
        now.clock?.let {
            pen.clock(it, CENTER, SUN_Y + 16f, Lettering(SceneFont(now.clockFamily, 300), 40f), now.ink(.88f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 168f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
