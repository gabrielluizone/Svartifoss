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
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.sin

/**
 * A desk late at night under a lamp, for music to study and rest to. The cover is a record sleeve
 * with the record peeking out and turning, a mug steams beside it, the title is written on a sticky
 * note in the cover's colour, and a pencil line under it grows as the song goes on.
 */
internal object LamplightScene : Scene() {
    private const val SLEEVE_X = CENTER - 10f
    private const val SLEEVE_Y = 78f
    private const val SLEEVE = 74f
    private const val TILT = -6f
    private const val RECORD = 33f

    /** The sticky note, and how it lies. */
    private const val NOTE_TOP = 139f
    private const val NOTE_BOTTOM = 181f
    private const val NOTE_TILT = 1.5f
    private const val LINE_Y = 190f
    private const val TURN = 33.3f / 60f * 360f

    private val lineLeft = CENTER - SceneMath.halfWidth(LINE_Y, 22f)
    private val lineRight = CENTER + SceneMath.halfWidth(LINE_Y, 22f)

    /** The ink of the title and the artist: dark on the note, light on anything else. */
    fun inkOn(note: Boolean): Int = if (note) 0xFF2E2A24.toInt() else 0xFFF3E9D8.toInt()

    /** The colour of the sticky note: yellow paper, tinted with the cover's light colour. */
    fun noteOf(colors: SceneColors): Int = mix(0xFFFFE58A.toInt(), colors.m[90], .35f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Lamplight(song, pen)

    private class Lamplight(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val sleeve = RectF(SLEEVE_X - SLEEVE / 2f, SLEEVE_Y - SLEEVE / 2f, SLEEVE_X + SLEEVE / 2f, SLEEVE_Y + SLEEVE / 2f)
        private val cover = CoverBox(song, pen, sleeve, 2f)
        private val tilted = cover.own
        private val record = RadialGradient(0f, 0f, RECORD, intArrayOf(0xFF1C1B1A.toInt(), 0xFF2A2826.toInt(), 0xFF111010.toInt()),
                floatArrayOf(.4f, .8f, 1f), Shader.TileMode.CLAMP)
        private val label = mix(song.colors.s[55], 0xFFD8C8A8.toInt(), .2f)
        private val note = noteOf(song.colors)
        private val noteBox = RectF(CENTER - 66f, NOTE_TOP, CENTER + 66f, NOTE_BOTTOM)
        private val pose = ScenePose()
        private val mug = mix(0xFFE9DFD0.toInt(), song.colors.t[80], .3f)
        private val steam = Path()
        private val graphite = 0xFF4A4740.toInt()
        private val pencil = mix(0xFFF2B84A.toInt(), song.colors.m[70], .2f)
        private val tip = Path()

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            canvas.save()
            if (tilted) canvas.rotate(TILT, SLEEVE_X, SLEEVE_Y)
            if (now.details) {
                val x = cover.bounds.right - 6f
                canvas.save()
                canvas.translate(x, SLEEVE_Y)
                canvas.rotate(if (now.decorated) now.seconds * TURN else 0f)
                canvas.drawCircle(0f, 0f, RECORD, pen.shade(record))
                for (groove in 1..3) canvas.drawCircle(0f, 0f, RECORD - groove * 5f, pen.stroke(faded(WHITE, .05f), .5f))
                canvas.drawCircle(0f, 0f, 11f, pen.fill(label))
                canvas.drawRect(-1f, -10f, 1f, -5f, pen.fill(faded(BLACK, .35f)))
                canvas.drawCircle(0f, 0f, 1.4f, pen.fill(0xFF0E0D0C.toInt()))
                canvas.restore()
                if (tilted) canvas.drawRect(sleeve.left + 2f, sleeve.top + 3f, sleeve.right + 2f, sleeve.bottom + 3f, pen.fill(faded(BLACK, .35f)))
            }
            cover.draw(pen, now)
            canvas.restore()
            if (now.details) {
                val mx = CENTER + 66f
                val my = 108f
                canvas.drawRoundRect(mx - 9f, my - 11f, mx + 9f, my + 11f, 3f, 3f, pen.fill(mug))
                canvas.drawArc(mx + 6f, my - 6f, mx + 15f, my + 5f, -90f, 180f, false, pen.stroke(mug, 2.2f))
                canvas.drawOval(mx - 9f, my - 13f, mx + 9f, my - 9f, pen.fill(mix(0xFF3B2414.toInt(), mug, .2f)))
                if (now.decorated && now.flow > 0f) {
                    for (wisp in 0..1) {
                        steam.rewind()
                        val rise = (now.seconds * 6f + wisp * 9f) % 18f
                        val sx = mx - 3f + wisp * 6f
                        steam.moveTo(sx, my - 14f - rise * .2f)
                        steam.cubicTo(sx - 4f, my - 20f - rise * .5f, sx + 4f, my - 26f - rise * .7f, sx + sin(now.seconds + wisp) * 2f, my - 32f - rise)
                        canvas.drawPath(steam, pen.stroke(faded(WHITE, .22f * (1f - rise / 18f) * now.flow), 1.4f, round = true))
                    }
                }
                canvas.save()
                lies(SceneLine.Part.TITLE, now, pose)
                pose.onto(canvas)
                canvas.drawRect(noteBox.left + 1.5f, noteBox.top + 2f, noteBox.right + 1.5f, noteBox.bottom + 2f, pen.fill(faded(BLACK, .3f)))
                canvas.drawRect(noteBox, pen.fill(note))
                canvas.drawRect(noteBox.left, noteBox.top, noteBox.right, noteBox.top + 5f, pen.fill(faded(mix(note, BLACK, .2f), .4f)))
                canvas.restore()
            }
            if (!now.isMessage) {
                if (now.showHeard) {
                    val end = lerp(lineLeft, lineRight, now.heard.coerceIn(0f, 1f))
                    val ink = now.lit(if (now.ground) mix(graphite, WHITE, .55f) else faded(now.open(WHITE), .7f))
                    canvas.drawLine(lineLeft, LINE_Y, end, LINE_Y + sin(end * .2f) * .5f, pen.stroke(ink, 1.2f, round = true))
                    canvas.save()
                    canvas.rotate(-35f, end, LINE_Y)
                    canvas.drawRect(end + 4f, LINE_Y - 1.8f, end + 26f, LINE_Y + 1.8f, pen.fill(pencil))
                    tip.rewind()
                    tip.moveTo(end, LINE_Y)
                    tip.lineTo(end + 4f, LINE_Y - 1.8f)
                    tip.lineTo(end + 4f, LINE_Y + 1.8f)
                    tip.close()
                    canvas.drawPath(tip, pen.fill(0xFFE8CFA0.toInt()))
                    canvas.drawRect(end + 26f, LINE_Y - 1.8f, end + 29f, LINE_Y + 1.8f, pen.fill(0xFFE59AA0.toInt()))
                    canvas.restore()
                }
                pen.pausedMark(SLEEVE_X, SLEEVE_Y, 13f, shown = 1f - now.flow)
            }
        }
    }

    /** A wooden desk in the warm pool of a lamp, and a plant at the edge of the light. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, SIZE, SIZE,
                mix(0xFF3A2618.toInt(), song.colors.m[20], .15f), mix(0xFF1C120C.toInt(), song.colors.m[8], .15f), Shader.TileMode.CLAMP)))
        val random = SongRandom(29)
        var y = 0f
        while (y < SIZE) {
            canvas.drawLine(0f, y, SIZE, y + (random.next() - .5f) * 4f, stroke(faded(BLACK, .08f + random.next() * .08f), .7f))
            y += 3f + random.next() * 4f
        }
        glow(CENTER - 30f, 60f, 150f, mix(0xFFFFC77A.toInt(), song.colors.m[80], .25f), .3f)
        val leaf = mix(0xFF2F5A34.toInt(), song.colors.s[35], .2f)
        for (index in 0 until 7) {
            val angle = -2.6f + index * .35f
            val x = 30f
            val y0 = 120f
            canvas.save()
            canvas.rotate(Math.toDegrees(angle.toDouble()).toFloat(), x, y0)
            canvas.drawOval(x, y0 - 4f, x + 30f, y0 + 4f, fill(leaf))
            canvas.restore()
        }
        canvas.drawRoundRect(20f, 118f, 42f, 138f, 3f, 3f, fill(mix(0xFFB0603C.toInt(), song.colors.t[50], .2f)))
        vignette(.5f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 11f, color = faded(0xFFF3E9D8.toInt(), .75f),
                    width = SceneMath.lineWidth(22f, 11f, 12f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 160f, size = 17f, color = inkOn(now.details),
                    width = 124f, top = 146f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 174f, size = 10f, color = faded(inkOn(now.details), .75f),
                    width = 120f, top = 164f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 205f, size = 10f,
                    color = faded(0xFFF3E9D8.toInt(), .55f), width = SceneMath.lineWidth(205f, 10f, 14f), top = 195f))

    /** The names are written on the note. Without it they stand on the desk, or on the background. */
    override fun lies(part: SceneLine.Part, now: SceneMoment, into: ScenePose): Boolean =
            now.details && (part == SceneLine.Part.TITLE || part == SceneLine.Part.ARTIST) &&
                    into.lie(NOTE_TILT, CENTER, (NOTE_TOP + NOTE_BOTTOM) / 2f)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 20f
        else -> now.pace(lineRight - lineLeft)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.save()
        canvas.rotate(TILT, SLEEVE_X, SLEEVE_Y)
        canvas.drawRect(SLEEVE_X - SLEEVE / 2f, SLEEVE_Y - SLEEVE / 2f, SLEEVE_X + SLEEVE / 2f, SLEEVE_Y + SLEEVE / 2f,
                pen.stroke(now.ink(.16f), 1f))
        canvas.restore()
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(lineLeft, lineRight, LINE_Y, now.heard, now.ink(.5f), 1.2f)
        }
        // The clock is written on the sleeve, and the title under it on nothing.
        now.clock?.let {
            pen.turned(TILT, SLEEVE_X, SLEEVE_Y) {
                pen.clock(it, SLEEVE_X, SLEEVE_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
            }
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 160f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 124f, min = 12f)
        }
    }
}
