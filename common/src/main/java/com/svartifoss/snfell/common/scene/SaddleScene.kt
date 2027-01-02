package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Stitched leather and brass rivets, like a good belt. The cover is pressed into the leather, and a
 * seam is sewn stitch by stitch around the glass as the song goes on.
 */
internal object SaddleScene : Scene() {
    private const val SIDE = 76f
    private const val COVER_Y = 86f
    private const val SEAM = 102f
    const val STITCHES = 92

    /** How many stitches are sewn when [heard] of the song is. */
    fun sewn(heard: Float): Int = (heard.coerceIn(0f, 1f) * STITCHES).toInt()

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Saddle(song, pen)

    private class Saddle(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val cover = CoverBox(song, pen, box, 5f)
        private val pressed = cover.edge(7f)
        private val seam = cover.edge(3.5f)
        private val thread = mix(0xFFE9D4A6.toInt(), song.colors.m[90], .2f)
        private val brass = intArrayOf(0xFFFBE7AE.toInt(), mix(0xFFC9973E.toInt(), song.colors.m[60], .2f), 0xFF5E3F14.toInt())
        private val rivets = run {
            val b = cover.bounds
            floatArrayOf(b.left - 7f, b.top - 7f, b.right + 7f, b.top - 7f, b.left - 7f, b.bottom + 7f, b.right + 7f, b.bottom + 7f)
        }
        private val rivet = Array(4) { index ->
            RadialGradient(rivets[index * 2] - 1.4f, rivets[index * 2 + 1] - 1.4f, 3.4f, brass, floatArrayOf(0f, .5f, 1f),
                    Shader.TileMode.CLAMP)
        }
        private val dash = android.graphics.DashPathEffect(floatArrayOf(2.6f, 2.2f), 0f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val waxed = now.open(thread)
            val sewn = if (now.isMessage) 0 else sewn(now.heard)
            for (stitch in 0 until STITCHES) {
                val angle = -PI.toFloat() / 2f + stitch / STITCHES.toFloat() * 2f * PI.toFloat()
                val x = CENTER + SEAM * cos(angle)
                val y = CENTER + SEAM * sin(angle)
                if (stitch < sewn) {
                    val dx = -sin(angle) * 1.7f
                    val dy = cos(angle) * 1.7f
                    canvas.drawLine(x - dx, y - dy, x + dx, y + dy, pen.stroke(now.lit(waxed), 1.3f, round = true))
                } else canvas.drawCircle(x, y, .55f, pen.fill(faded(BLACK, .55f)))
            }
            if (now.details && !now.isMessage && now.showHeard && now.flow > .01f) {
                val angle = -PI.toFloat() / 2f + sewn / STITCHES.toFloat() * 2f * PI.toFloat()
                pen.glow(CENTER + SEAM * cos(angle), CENTER + SEAM * sin(angle), 6f, now.lit(thread), .5f * now.flow)
            }
            if (now.details) {
                canvas.drawPath(pressed, pen.fill(faded(BLACK, .35f)))
                canvas.drawPath(pressed, pen.stroke(faded(0xFFFFDCB4.toInt(), .1f), 1f))
            }
            cover.draw(pen, now)
            if (now.details) {
                val paint = pen.stroke(faded(thread, .6f), 1f)
                paint.pathEffect = dash
                canvas.drawPath(seam, paint)
                paint.pathEffect = null
                for (index in 0 until 4) canvas.drawCircle(rivets[index * 2], rivets[index * 2 + 1], 3.4f, pen.shade(rivet[index]))
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
        }
    }

    /** Cognac leather with a grain, darker towards the edge. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 90f, RADIUS * 1.2f,
                intArrayOf(mix(0xFF5A3420.toInt(), song.colors.m[30], .18f), mix(0xFF1A0E08.toInt(), song.colors.m[6], .2f)),
                null, Shader.TileMode.CLAMP)))
        grain(2600, 5, faded(0xFFFFDCB4.toInt(), .05f), faded(BLACK, .22f), 1.4f)
        vignette(.5f, .6f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 12f, color = faded(0xFFE9D4A6.toInt(), .8f),
                    width = SceneMath.lineWidth(24f, 12f, 12f), top = 12f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 17f, color = 0xFFF1DCBE.toInt(),
                    width = SceneMath.lineWidth(172f, 17f, 18f), top = 157f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 189f, size = 11.5f, color = mix(now.colors.m[80], 0xFFD9B77A.toInt(), .6f),
                    width = SceneMath.lineWidth(189f, 11.5f, 16f), top = 176f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                    color = faded(0xFFE9D4A6.toInt(), .62f), width = SceneMath.lineWidth(203f, 10f, 14f), top = 192f))

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(2f * PI.toFloat() * SEAM)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val sewn = if (now.isMessage || !now.showProgress) 0 else sewn(now.heard)
        for (stitch in 0 until STITCHES) {
            val angle = -PI.toFloat() / 2f + stitch / STITCHES.toFloat() * 2f * PI.toFloat()
            val x = CENTER + SEAM * cos(angle)
            val y = CENTER + SEAM * sin(angle)
            if (stitch < sewn) {
                val dx = -sin(angle) * 1.6f
                val dy = cos(angle) * 1.6f
                canvas.drawLine(x - dx, y - dy, x + dx, y + dy, pen.stroke(now.ink(.55f), 1.1f, round = true))
            } else canvas.drawCircle(x, y, .5f, pen.fill(now.ink(.2f)))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 98f, Lettering(SceneFont(now.clockFamily), 34f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 176f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
