package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RadialGradient
import android.graphics.RectF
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
 * A subwoofer hit by an 808. The cover is the cap of the cone, which pumps in a trap pattern at a
 * tempo of each song's own, and a red ring runs around the rubber edge as the song goes on.
 */
internal object EightOhEightScene : Scene() {
    private const val CONE_Y = 92f
    private const val CAP = 27f
    private const val CONE = 54f
    private const val EDGE = 61f
    private const val RING = 66f

    /** The eighths an 808 hits in a bar of trap. */
    val PATTERN = booleanArrayOf(true, false, false, true, false, false, true, false)

    /** The red of the ring, pulled towards the cover's own colour. */
    fun redOf(colors: SceneColors): Int = mix(0xFFFF2A3C.toInt(), colors.m[60], .3f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Sub(song, pen)

    private class Sub(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val speaker = speaker(song, pen)
        private val cover = stillCover(song, pen)
        private val cap = CoverDisc(CAP, song.coverShape)
        private val bare = CoverDisc(CONE, song.coverShape)
        private val capEdge = coverEdge(song, CENTER, CONE_Y, CAP, 0f)
        private val shine = RadialGradient(CENTER - 8f, CONE_Y - 10f, CAP,
                intArrayOf(faded(WHITE, .25f), faded(BLACK, .35f)), null, Shader.TileMode.CLAMP)
        private val red = redOf(song.colors)
        private val smoke = mix(0xFF9A9AA6.toInt(), song.colors.t[70], .2f)
        private val tempo = tempoOf(song, 130f, 150f)
        private val ring = RectF(CENTER - RING, CONE_Y - RING, CENTER + RING, CONE_Y + RING)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val hit = if (now.details) beatOf(now, tempo, PATTERN, 4f) else 0f
            if (now.details) for (puff in 0 until 4) {
                val rise = (now.seconds * .06f + puff / 4f) % 1f
                pen.glow(CENTER + sin(puff * 2.1f + now.seconds * .3f) * 50f, 230f - rise * 70f, 30f, smoke,
                        .12f * (1f - rise) * (.4f + .6f * now.flow))
            }
            canvas.drawArc(ring, 0f, 360f, false, pen.stroke(faded(red, .15f), 3f))
            if (!now.isMessage) {
                val heard = now.heard.coerceIn(.005f, 1f)
                canvas.drawArc(ring, -90f, 360f * heard, false, pen.stroke(red, 3f, round = true))
                if (now.details) {
                    val end = -PI.toFloat() / 2f + 2f * PI.toFloat() * heard
                    pen.glow(CENTER + RING * cos(end), CONE_Y + RING * sin(end), 9f, red, .7f)
                }
            }
            val pump = 1f + .05f * hit
            canvas.save()
            canvas.scale(pump, pump, CENTER, CONE_Y)
            // The speaker is one of the extras. Without them the cover fills the cone by itself.
            if (now.details) {
                pen.picture(speaker, CENTER - EDGE, CONE_Y - EDGE, 2f * EDGE, 2f * EDGE)
                cap.draw(pen, cover, CENTER, CONE_Y, heard = now.moonHeard)
            } else {
                bare.draw(pen, cover, CENTER, CONE_Y, heard = now.moonHeard)
            }
            if (now.details) {
                canvas.save()
                canvas.clipPath(capEdge)
                canvas.drawCircle(CENTER, CONE_Y, CAP, pen.shade(shine))
                canvas.restore()
            }
            canvas.restore()
            if (!now.isMessage) pen.pausedMark(CENTER, CONE_Y, 14f, shown = 1f - now.flow)
        }
    }

    /** Black, lit red from below and violet from above. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFF050204.toInt(), song.colors.m[6], .2f)))
        glow(CENTER, 250f, 190f, mix(song.colors.m[40], 0xFFB0102A.toInt(), .6f), .7f)
        glow(CENTER, -20f, 120f, mix(song.colors.t[40], 0xFF4A157A.toInt(), .6f), .35f)
    }

    /** The rubber edge and the cone around the cap, made once. */
    private fun speaker(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, 2f * EDGE, 2f * EDGE) {
        val c = EDGE
        canvas.drawCircle(c, c, EDGE, shade(RadialGradient(c, c, EDGE,
                intArrayOf(0xFF111111.toInt(), 0xFF3A3A40.toInt(), 0xFF0A0A0A.toInt()), floatArrayOf(.88f, .94f, 1f),
                Shader.TileMode.CLAMP)))
        canvas.drawCircle(c, c, CONE, shade(RadialGradient(c - 10f, c - 14f, CONE,
                intArrayOf(mix(0xFF2C2C31.toInt(), song.colors.m[20], .15f), 0xFF09090B.toInt()), null, Shader.TileMode.CLAMP)))
        var radius = 30f
        while (radius < CONE) {
            canvas.drawCircle(c, c, radius, stroke(faded(WHITE, .05f), .6f))
            radius += 4f
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 10f, color = faded(WHITE, .75f),
                    width = SceneMath.lineWidth(19f, 10f, 8f), top = 8f),
            SceneLine(SceneLine.Part.TITLE, y = 176f, size = 15f, color = 0xFFEEF1F5.toInt(),
                    width = SceneMath.lineWidth(176f, 15f, 20f), top = 162f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 191f, size = 10f, color = mix(redOf(now.colors), WHITE, .3f),
                    width = SceneMath.lineWidth(191f, 10f, 22f), top = 180f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 206f, size = 10f,
                    color = faded(WHITE, .5f), width = SceneMath.lineWidth(206f, 10f, 10f), top = 195f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 14f
        else -> now.pace(2f * PI.toFloat() * RING)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CONE_Y, EDGE, pen.stroke(now.ink(.12f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - RING, CONE_Y - RING, CENTER + RING, CONE_Y + RING, -90f,
                    360f * now.heard.coerceIn(.01f, 1f), false, pen.stroke(now.ink(.55f), 1.6f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CONE_Y + 10f, Lettering(SceneFont(now.clockFamily), 26f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 180f, Lettering(SceneFont(now.titleFamily), 12f), now.ink(.5f), 150f, min = 12f)
        }
    }
}
