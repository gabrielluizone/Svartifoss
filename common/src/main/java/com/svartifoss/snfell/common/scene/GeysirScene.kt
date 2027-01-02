package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A hot spring seen from above. The cover lies under the water, rings spread from the middle while
 * the song plays, and the rim of silica around the pool turns white as the song goes on.
 */
internal object GeysirScene : Scene() {
    private const val POOL = 60f
    private const val POOL_Y = 98f
    private const val RIM = POOL + 5f
    private const val RINGS = 6
    private const val RING_REACH = 78f

    /** How fast the rings spread, in dp a second. */
    private const val RIPPLE = 13f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Geysir(song, pen)

    private class Geysir(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val pool = pool(song, pen)
        private val crust = faded(mix(song.colors.m[40], 0xFF6B6253.toInt(), .6f), .55f)
        private val sinter = mix(song.colors.m[90], 0xFFFFF7E6.toInt(), .5f)
        private val spark = mix(song.colors.m[80], WHITE, .4f)
        private val box = RectF(CENTER - RIM, POOL_Y - RIM, CENTER + RIM, POOL_Y + RIM)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            pen.picture(pool, CENTER - POOL, POOL_Y - POOL, 2f * POOL, 2f * POOL)
            val flow = now.flow * if (now.decorated) 1f else 0f
            if (flow > 0f) {
                for (ring in 0 until RINGS) {
                    val reach = (now.seconds * RIPPLE + ring * RING_REACH / RINGS) % RING_REACH
                    if (reach > POOL) continue
                    canvas.drawCircle(CENTER, POOL_Y, reach, pen.stroke(faded(WHITE, (1f - reach / RING_REACH) * .32f * flow), 1.1f))
                }
            }
            canvas.drawArc(box, 0f, 360f, false, pen.stroke(crust, 6f))
            if (!now.isMessage && now.showHeard) {
                val heard = now.heard.coerceIn(.004f, 1f)
                canvas.drawArc(box, -90f, 360f * heard, false, pen.stroke(now.lit(sinter), 6f, round = true))
                val end = -PI.toFloat() / 2f + 2f * PI.toFloat() * heard
                if (now.details) pen.glow(CENTER + RIM * cos(end), POOL_Y + RIM * sin(end), 10f, now.lit(spark), .5f)
            }
            // Steam, which rises more slowly once the song stops.
            if (now.details) for (puff in 0 until 7) {
                val rise = (now.seconds * .12f + puff / 7f) % 1f
                val x = CENTER + sin(puff * 2.3f + now.seconds * .25f) * 32f
                pen.glow(x, POOL_Y + 26f - rise * 92f, 16f + rise * 18f, WHITE, .09f * (1f - rise) * (.35f + .65f * now.flow))
            }
            if (!now.isMessage) pen.pausedMark(CENTER, POOL_Y, 17f, shown = 1f - now.flow)
        }
    }

    /** The dark ground and the terraces of silica around the pool. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SceneMath.SIZE, SceneMath.SIZE, shade(RadialGradient(CENTER, POOL_Y, RADIUS * 1.3f,
                intArrayOf(mix(song.colors.m[12], 0xFF0A1A1C.toInt(), .5f), 0xFF030707.toInt()), null,
                Shader.TileMode.CLAMP)))
        val terrace = mix(song.colors.m[30], 0xFFD8CDB0.toInt(), .5f)
        for (step in 4 downTo 1) {
            canvas.drawCircle(CENTER, POOL_Y + step * 1.5f, RIM + 3f + step * 9f,
                    stroke(faded(terrace, .05f + .03f * (4 - step)), 1f))
        }
    }

    /** The cover under clear water, darker towards the deep edge. */
    private fun pool(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, 2f * POOL, 2f * POOL) {
        val cover = stillCover(song, this)
        canvas.drawCircle(POOL, POOL, POOL, shade(cover.shader(0f, 0f, 2f * POOL, 2f * POOL, zoom = 1.15f)))
        canvas.drawCircle(POOL, POOL, POOL, shade(RadialGradient(POOL, POOL, POOL,
                intArrayOf(faded(mix(song.colors.m[80], 0xFF7FF3FF.toInt(), .45f), .18f),
                        faded(0xFF06343C.toInt(), .42f), faded(0xFF021417.toInt(), .85f)),
                floatArrayOf(0f, .7f, 1f), Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 12f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(24f, 12f, 5f), top = 11f),
            SceneLine(SceneLine.Part.TITLE, y = 183f, size = 17f, color = WHITE,
                    width = SceneMath.lineWidth(183f, 17f, 14f), top = 168f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 199f, size = 11.5f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(199f, 11.5f, 12f), top = 185f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 213f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(213f, 10f, 6f), top = 201f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> RIPPLE
        else -> now.pace(2f * PI.toFloat() * RIM)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, POOL_Y, RIM, pen.stroke(now.ink(.18f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - RIM, POOL_Y - RIM, CENTER + RIM, POOL_Y + RIM, -90f,
                    360f * now.heard.coerceIn(.01f, 1f), false, pen.stroke(now.ink(.7f), 1.6f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, POOL_Y + 12f, Lettering(SceneFont(now.clockFamily), 34f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 186f, Lettering(SceneFont(now.titleFamily), 14f), now.titleInk, 150f, min = 12f)
        }
    }
}
