package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * A neon sign on a brick wall. The title is the main tube, in the cover's colour, and a straight
 * tube under it lights up with the song.
 */
internal object NeonSignScene : Scene() {
    private const val TUBE_Y = 168f
    private const val TUBE_FROM = 52f
    private const val TUBE_TO = 173f

    /** The colour of the title's tube. */
    fun gas(colors: SceneColors): Int = mix(colors.m[70], WHITE, .45f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = NeonSign(song, pen)

    private class NeonSign(song: SceneSong, pen: ScenePen) : Prepared() {
        private val wall = bricks(song, pen)
        private val glow = song.colors.m[60]
        private val tube = song.colors.s[70]
        private val cold = mix(song.colors.s[40], 0xFF3A3330.toInt(), .7f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(wall)
            pen.glow(CENTER, 105f, 110f, glow, .3f * now.flow)
            canvas.drawLine(TUBE_FROM, TUBE_Y, TUBE_TO, TUBE_Y, pen.stroke(cold, 3f, round = true))
            if (!now.isMessage) {
                val end = lerp(TUBE_FROM, TUBE_TO, now.heard.coerceIn(0f, 1f))
                canvas.drawLine(TUBE_FROM, TUBE_Y, end, TUBE_Y, pen.stroke(faded(tube, .2f), 9f, round = true))
                canvas.drawLine(TUBE_FROM, TUBE_Y, end, TUBE_Y, pen.stroke(faded(tube, .5f), 5f, round = true))
                canvas.drawLine(TUBE_FROM, TUBE_Y, end, TUBE_Y, pen.stroke(mix(tube, WHITE, .55f), 2.2f, round = true))
            }
            if (now.details) for (x in floatArrayOf(TUBE_FROM - 6f, TUBE_TO + 6f)) canvas.drawCircle(x, TUBE_Y, 1.6f, pen.fill(0xFF6B6560.toInt()))
        }
    }

    /** A wall of dark bricks, a little of the cover's colour in each. */
    private fun bricks(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val tint = song.colors.m[30]
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFF140F0D.toInt(), tint, .08f)))
        var y = 0f
        var row = 0
        while (y < SIZE) {
            var x = -(row % 2) * 14f
            while (x < SIZE) {
                val shade = .06f + ((x * 7f + y * 3f).toInt().mod(5)) * .012f
                canvas.drawRect(x + 1f, y + 1f, x + 27f, y + 12f, fill(mix(0xFF211814.toInt(), tint, shade)))
                x += 28f
            }
            y += 13f
            row++
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 40f, size = 15f, color = mix(now.colors.t[70], WHITE, .4f),
                    width = SceneMath.lineWidth(40f, 15f, 8f), top = 25f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 189f, size = 10f, color = faded(WHITE, .55f),
                    width = SceneMath.lineWidth(189f, 10f, 20f), top = 176f, marksPause = true))

    override fun block(now: SceneMoment) = SceneBlock(
            top = 60f, bottom = 152f, width = 168f, title = 27f, titleColor = gas(now.colors),
            smallest = 15f, lines = 2, artist = 12f, artistColor = mix(now.colors.s[70], WHITE, .3f))

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(TUBE_TO - TUBE_FROM)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        if (now.showProgress && !now.isMessage) {
            canvas.drawLine(TUBE_FROM, TUBE_Y, TUBE_TO, TUBE_Y, pen.stroke(now.ink(.2f), 1f, round = true))
            canvas.drawLine(TUBE_FROM, TUBE_Y, lerp(TUBE_FROM, TUBE_TO, now.heard.coerceIn(0f, 1f)), TUBE_Y,
                    pen.stroke(now.ink(.7f), 1.6f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 108f, Lettering(SceneFont(now.clockFamily), 34f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 148f, Lettering(SceneFont(now.titleFamily), 15f), now.ink(.5f), 160f, min = 12f)
        }
    }
}
