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
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * The printed programme of a concert. The cover is a cameo in a gold frame, a stave crosses the
 * page with a melody of each song's own, and a gold bar line moves along it as the song goes on,
 * leaving the notes it has passed in ink.
 */
internal object OvertureScene : Scene() {
    private const val COVER_Y = 70f
    private const val WIDE = 34f
    private const val TALL = 42f
    const val NOTES = 13
    private const val STAVE = 126f
    private const val SPACE = 4.6f

    /** The ink of the page, dark on the paper and light on whatever is behind it without the paper. */
    fun inkOn(ground: Boolean): Int = if (ground) 0xFF2A2016.toInt() else 0xFFF4EAD6.toInt()

    /** The height of each of the five lines of the stave. */
    fun lineY(line: Int): Float = STAVE + line * SPACE

    private val left = CENTER - SceneMath.halfWidth(lineY(2), 14f)
    private val right = CENTER + SceneMath.halfWidth(lineY(2), 14f)

    /** Where the bar line is when [heard] of the song is. */
    fun barAt(heard: Float): Float = lerp(left, right, heard.coerceIn(0f, 1f))

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Overture(song, pen)

    private class Overture(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val own = song.coverShape == null
        private val oval = RectF(CENTER - WIDE, COVER_Y - TALL, CENTER + WIDE, COVER_Y + TALL)
        private val cameo = if (!own) null else stillCover(song, pen)
                .small((2f * TALL * song.scale).toInt().coerceAtLeast(1)).shader(oval.left, oval.top, oval.width(), oval.height())
        private val window = if (own) null else CoverBox(song, pen, RectF(CENTER - 38f, COVER_Y - 38f, CENTER + 38f, COVER_Y + 38f), 0f)
        private val frame = window?.edge(2f) ?: Path().apply { addOval(RectF(oval).apply { inset(-2f, -2f) }, Path.Direction.CW) }
        private val beads = window?.edge(5.5f) ?: Path().apply { addOval(RectF(oval).apply { inset(-5.5f, -5.5f) }, Path.Direction.CW) }
        private val gilt = LinearGradient(0f, COVER_Y - TALL, 0f, COVER_Y + TALL,
                intArrayOf(mix(0xFFF3D98A.toInt(), song.colors.m[90], .15f), 0xFF9A7426.toInt(), 0xFFE6C66E.toInt()),
                null, Shader.TileMode.CLAMP)
        private val bar = mix(0xFFB8913F.toInt(), song.colors.m[60], .2f)
        private val noteX = FloatArray(NOTES)
        private val noteY = FloatArray(NOTES)
        private val head = RectF(-3f, -2.2f, 3f, 2.2f)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 77)
            for (note in 0 until NOTES) {
                noteX[note] = lerp(left + 8f, right - 4f, (note + .5f) / NOTES)
                noteY[note] = lineY(4) - (random.next() * 9f).toInt() * 2.3f
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val ink = now.open(inkOn(now.ground))
            if (cameo != null) canvas.drawOval(oval, pen.shade(cameo)) else window?.draw(pen, now)
            canvas.drawPath(frame, pen.stroke(BLACK, 3.2f).apply { shader = gilt })
            if (now.details) canvas.drawPath(beads, pen.stroke(faded(0xFF9A7426.toInt(), .6f), .8f))
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
            for (line in 0 until 5) canvas.drawLine(left, lineY(line), right, lineY(line), pen.stroke(faded(ink, .55f), .6f))
            val at = if (now.isMessage) left else barAt(now.heard)
            for (note in 0 until NOTES) {
                val color = if (noteX[note] <= at) ink else faded(ink, .25f)
                canvas.save()
                canvas.translate(noteX[note], noteY[note])
                canvas.rotate(-20f)
                canvas.drawOval(head, pen.fill(color))
                canvas.restore()
                canvas.drawLine(noteX[note] + 2.6f, noteY[note] - .5f, noteX[note] + 2.6f, noteY[note] - 14f, pen.stroke(color, .8f))
            }
            if (!now.isMessage && now.showHeard) canvas.drawLine(at, lineY(0) - 6f, at, lineY(4) + 4f, pen.stroke(now.lit(bar), 1.6f, round = true))
        }
    }

    /** Old paper, lighter in the middle. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 90f, RADIUS * 1.2f,
                intArrayOf(mix(0xFFF4EAD6.toInt(), song.colors.m[90], .1f), mix(0xFFCDB88F.toInt(), song.colors.m[60], .1f)),
                null, Shader.TileMode.CLAMP)))
        grain(1800, 31, faded(WHITE, .25f), faded(0xFF5A3C14.toInt(), .12f), 1f)
        vignette(.3f, .7f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> {
        val ink = inkOn(now.ground)
        return listOf(
                SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 10.5f, color = faded(ink, .7f),
                        width = SceneMath.lineWidth(19f, 10.5f, 8f), top = 8f),
                SceneLine(SceneLine.Part.TITLE, y = 176f, size = 17f, color = ink,
                        width = SceneMath.lineWidth(176f, 17f, 16f), top = 161f, min = 12f),
                SceneLine(SceneLine.Part.ARTIST, y = 192f, size = 10.5f, color = mix(ink, now.colors.m[40], .3f),
                        width = SceneMath.lineWidth(192f, 10.5f, 16f), top = 181f),
                SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 207f, size = 10f,
                        color = faded(ink, .8f), width = SceneMath.lineWidth(207f, 10f, 8f), top = 196f))
    }

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(right - left)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (line in 0 until 5) canvas.drawLine(left, lineY(line), right, lineY(line), pen.stroke(now.ink(.18f), .6f))
        if (now.showProgress && !now.isMessage) {
            val at = barAt(now.heard)
            canvas.drawLine(at, lineY(0) - 6f, at, lineY(4) + 4f, pen.stroke(now.ink(.6f), 1.2f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 90f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 176f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
