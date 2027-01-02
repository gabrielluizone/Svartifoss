package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.max
import kotlin.math.sin

/**
 * The pipes of an organ behind a choir in velvet. The cover is in a gold ring in front of them, a
 * light runs through the pipes with the music, and they turn to gold one after another from left to
 * right as the song goes on.
 */
internal object ChoirScene : Scene() {
    const val PIPES = 15
    private const val PIPE = 8f
    private const val GAP = 3.2f
    private const val FOOT = 124f
    private const val COVER_Y = 98f
    private const val COVER = 36f

    /** The height of a pipe, tallest in the middle. */
    fun heightOf(pipe: Int): Float {
        val off = kotlin.math.abs(pipe - (PIPES - 1) / 2f) / ((PIPES - 1) / 2f)
        return 92f - 52f * off * off
    }

    /** How many pipes are gold when [heard] of the song is. */
    fun goldAt(heard: Float): Int = (heard.coerceIn(0f, 1f) * (PIPES - 1) + 1e-3f).toInt() + 1

    private fun leftOf(pipe: Int): Float = CENTER - (PIPES * PIPE + (PIPES - 1) * GAP) / 2f + pipe * (PIPE + GAP)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Choir(song, pen)

    private class Choir(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val ring = coverEdge(song, CENTER, COVER_Y, COVER, 1.5f)
        private val outer = coverEdge(song, CENTER, COVER_Y, COVER, 5f)
        private val gold = mix(0xFFE8C272.toInt(), song.colors.m[80], .2f)
        private val bright = mix(0xFFFFE9A8.toInt(), song.colors.m[95], .2f)
        private val pipes = Array(PIPES) { pipe ->
            RectF(leftOf(pipe), FOOT - heightOf(pipe), leftOf(pipe) + PIPE, FOOT)
        }
        private val lit = Array(PIPES) { pipe ->
            LinearGradient(pipes[pipe].left, 0f, pipes[pipe].right, 0f,
                    intArrayOf(mix(0xFF8A6220.toInt(), song.colors.m[30], .2f), bright, 0xFF7A5418.toInt()),
                    floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        }
        private val unlit = Array(PIPES) { pipe ->
            LinearGradient(pipes[pipe].left, 0f, pipes[pipe].right, 0f,
                    intArrayOf(0xFF3A2414.toInt(), mix(0xFF7A5A34.toInt(), song.colors.m[30], .2f), 0xFF2E1C10.toInt()),
                    floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        }
        private val shapes = Array(PIPES) { pipe ->
            Path().apply { addRoundRect(pipes[pipe], floatArrayOf(4f, 4f, 4f, 4f, 0f, 0f, 0f, 0f), Path.Direction.CW) }
        }
        private val mouths = Array(PIPES) { pipe ->
            val left = pipes[pipe].left
            Path().apply {
                moveTo(left + 1.5f, FOOT - 16f)
                lineTo(left + PIPE - 1.5f, FOOT - 16f)
                lineTo(left + PIPE / 2f, FOOT - 21f)
                close()
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val gold = if (now.isMessage) 0 else goldAt(now.heard)
            for (pipe in 0 until PIPES) {
                canvas.drawPath(shapes[pipe], now.heardInk?.takeIf { pipe < gold }?.let(pen::fill)
                        ?: pen.shade(if (pipe < gold) lit[pipe] else unlit[pipe]))
                if (now.details) {
                    val wave = now.flow * max(0f, sin(now.seconds * 3f - pipe * .55f)).let { it * it * it * it * it * it }
                    if (wave > .01f) canvas.drawPath(shapes[pipe], pen.fill(faded(WHITE, .45f * wave)))
                }
                canvas.drawPath(mouths[pipe], pen.fill(faded(BLACK, .55f)))
            }
            if (now.details) pen.glow(CENTER, COVER_Y, COVER * 2f, bright, .25f + .1f * now.flow)
            disc.draw(pen, cover, CENTER, COVER_Y, heard = now.moonHeard)
            canvas.drawPath(ring, pen.stroke(this.gold, 2.6f))
            if (now.details) canvas.drawPath(outer, pen.stroke(faded(this.gold, .3f), .8f))
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
        }
    }

    /** Wine-coloured velvet with a dust of gold. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 60f, RADIUS * 1.25f,
                intArrayOf(mix(song.colors.m[20], 0xFF4A1240.toInt(), .6f), mix(song.colors.m[6], 0xFF13030F.toInt(), .7f)),
                null, Shader.TileMode.CLAMP)))
        grain(1200, 9, faded(0xFFFFD78C.toInt(), .06f), faded(BLACK, .15f), .8f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 11f, color = faded(0xFFFFF0D2.toInt(), .75f),
                    width = SceneMath.lineWidth(19f, 11f, 8f), top = 8f),
            SceneLine(SceneLine.Part.TITLE, y = 165f, size = 17f, color = mix(0xFFF6E3B0.toInt(), now.colors.m[95], .2f),
                    width = SceneMath.lineWidth(165f, 17f, 14f), top = 150f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 182f, size = 12f, color = mix(now.colors.m[80], 0xFFE8C272.toInt(), .5f),
                    width = SceneMath.lineWidth(182f, 12f, 14f), top = 169f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 198f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(198f, 10f, 10f), top = 187f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 10f
        else -> now.pace(PIPES * (PIPE + GAP))
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val gold = if (now.isMessage || !now.showProgress) 0 else goldAt(now.heard)
        for (pipe in 0 until PIPES) {
            val top = FOOT - heightOf(pipe)
            canvas.drawRoundRect(leftOf(pipe), top, leftOf(pipe) + PIPE, FOOT, 4f, 4f,
                    pen.stroke(now.ink(if (pipe < gold) .6f else .18f), .8f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, COVER_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 168f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
