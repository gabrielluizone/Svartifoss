package com.svartifoss.snfell.common.scene

import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.Matrix
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.asin
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Two spools. The tape leaves one and fills the other as it does in a cassette: by its length, so
 * the small spool changes faster than the large one.
 */
internal object CassetteScene : Scene() {
    private const val Y = 84f
    private const val LEFT = CENTER - 51f
    private const val RIGHT = CENTER + 51f
    private const val FULL = 54f
    private const val HUB = 20f

    /** How fast the tape runs, in dp a second. */
    private const val RUN = 130f

    /** The radius of a spool with [part] of the tape on it. */
    fun spool(part: Float): Float = sqrt(HUB * HUB + (FULL * FULL - HUB * HUB) * part)

    private const val PLASTIC = 0xFFEFECE4.toInt()
    private const val CELL = 9.6f
    private const val COUNTER = 144.5f

    /** How much of the tape has run. A stream is halfway for as long as it plays. */
    private fun runOf(now: SceneMoment): Float = when {
        now.isMessage -> 0f
        now.showHeard -> now.progress ?: .5f
        else -> .5f
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Cassette(song, pen)

    private class Cassette(song: SceneSong, pen: ScenePen) : Prepared() {
        private val played = tape(song, pen, grey = false)
        private val ahead = tape(song, pen, grey = true)
        private val line = faded(song.colors.m[70], .9f)

        // How far each hub has turned. It adds up, because a spool turns faster the less is on it.
        private var turnedLeft = 0f
        private var turnedRight = 0f
        private var drawnAt = 0f

        private var live = ""
        private var liveWidth = 0f

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val run = runOf(now)
            val left = spool(1f - run)
            val right = spool(run)
            val passed = now.seconds - drawnAt
            drawnAt = now.seconds
            turnedLeft = (turnedLeft + passed * RUN / left * DEGREES) % 360f
            turnedRight = (turnedRight + passed * RUN / right * DEGREES) % 360f

            val canvas = pen.canvas
            if (!now.isMessage) {
                straight(pen, 33f, LEFT, left, side = -1f)
                canvas.drawLine(33f, 154f, 192f, 154f, pen.stroke(line, 1.4f))
                straight(pen, 192f, RIGHT, right, side = 1f)
            }
            wound(pen, LEFT, left, ahead, turnedLeft)
            wound(pen, RIGHT, right, played, turnedRight, now.heardInk)
            for (x in ROLLERS) {
                canvas.drawCircle(x, 150f, 4.4f, pen.fill(PLASTIC))
                canvas.drawCircle(x, 150f, 1.6f, pen.fill(BLACK))
            }
            if (now.showTime) counter(pen, now)
        }

        /** The tape from the corner at [x] to where it touches a spool. */
        private fun straight(pen: ScenePen, x: Float, spoolX: Float, radius: Float, side: Float) {
            val across = spoolX - x
            val up = Y - 150f
            val away = hypot(across, up)
            val angle = atan2(up, across) + side * asin(min(1f, radius / away))
            val length = sqrt(max(0f, away * away - radius * radius))
            pen.canvas.drawLine(x, 150f, x + length * cos(angle), 150f + length * sin(angle), pen.stroke(line, 1.4f))
        }

        private fun wound(pen: ScenePen, x: Float, radius: Float, tape: Shader, turned: Float, ink: Int? = null) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(x, Y)
            pen.through(ink)
            canvas.drawCircle(0f, 0f, radius, pen.shade(tape))
            pen.through(null)
            canvas.drawCircle(0f, 0f, HUB, pen.fill(BLACK))
            canvas.drawCircle(0f, 0f, HUB - 3.2f, pen.stroke(PLASTIC, 2.6f))
            canvas.rotate(turned)
            repeat(6) {
                canvas.rotate(60f)
                canvas.drawRoundRect(-1.7f, 4f - HUB, 1.7f, 10.6f - HUB, 1f, 1f, pen.fill(PLASTIC))
            }
            canvas.restore()
        }

        /** The windows of the counter. The digits are ordinary text, each in the middle of its own. */
        private fun counter(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val stream = now.progress == null
            if (stream && now.live != live) {
                live = now.live
                liveWidth = pen.widthOf(live, LIVE) + 6f
            }
            val width = if (stream) liveWidth else cellsOf(now) * CELL
            val from = CENTER - width / 2f
            canvas.drawRoundRect(from - 3.5f, COUNTER, from + width + 3.5f, COUNTER + 18f, 3f, 3f, pen.fill(WINDOW))
            canvas.drawRoundRect(from - 3.5f, COUNTER, from + width + 3.5f, COUNTER + 18f, 3f, 3f, pen.stroke(BLACK, 2f))
            if (stream) return
            for (cell in 1 until cellsOf(now)) {
                val x = from + CELL * cell
                canvas.drawRect(x - .4f, COUNTER, x + .4f, COUNTER + 18f, pen.fill(BLACK))
            }
            if (!now.playing) pen.playMark(from + CELL / 2f, COUNTER + 9f, 4.6f, playing = false, color = PLASTIC)
        }
    }

    private val ROLLERS = floatArrayOf(35f, 190f)
    private const val WINDOW = 0xFF17171A.toInt()
    private val LIVE = Lettering(SceneFont("fira_code", 500), 12f)
    private const val DEGREES = 57.29578f

    /** How many characters a time has, counted because a frame may not write it. */
    fun lengthOf(positionMs: Long): Int {
        val seconds = max(0L, positionMs / 1000L)
        return when {
            seconds >= 360_000L -> 9
            seconds >= 36_000L -> 8
            seconds >= 3_600L -> 7
            seconds >= 600L -> 5
            else -> 4
        }
    }

    /** A paused song has one more, with the triangle in it. */
    private fun cellsOf(now: SceneMoment): Int {
        // Time left has a sign before it, unless the user chose it without.
        val left = now.countsUp == false && now.progress != null && now.durationMs > 0L
        val sign = if (now.timeCount.signed) 1 else 0
        val length = if (left) lengthOf(now.durationMs - now.positionMs) + sign else lengthOf(now.positionMs)
        return length + if (now.playing) 0 else 1
    }

    /** A full spool, of which each frame shows as much as is wound on it. */
    private fun tape(song: SceneSong, pen: ScenePen, grey: Boolean): Shader {
        val picture = pen.paint(song.scale, 2f * FULL, 2f * FULL) {
            val paint = song.cover?.let { shade(it.shader(0f, 0f, 2f * FULL, 2f * FULL)) }
            if (paint != null) {
                if (grey) paint.colorFilter = ColorMatrixColorFilter(ColorMatrix().apply {
                    setSaturation(0f)
                    postConcat(ColorMatrix().apply { setScale(.42f, .42f, .42f, 1f) })
                })
                canvas.drawCircle(FULL, FULL, FULL, paint)
                paint.colorFilter = null
            } else {
                // Without a cover it is plain tape, no two turns of it quite alike.
                val random = SongRandom.of(song.title, song.artist)
                var radius = FULL
                while (radius > HUB) {
                    val tone = song.colors.m[if (grey) 16 else 32]
                    canvas.drawCircle(FULL, FULL, radius, fill(mix(tone, BLACK, .3f * random.next())))
                    radius -= 1.9f
                }
            }
            var radius = HUB + 1.5f
            while (radius < FULL) {
                canvas.drawCircle(FULL, FULL, radius, stroke(faded(BLACK, .17f), .7f))
                radius += 1.9f
            }
            canvas.drawCircle(FULL, FULL, FULL, shade(SweepGradient(FULL, FULL,
                    intArrayOf(shine(0f), shine(.2f), shine(0f), shine(0f), shine(.16f), shine(0f), shine(0f)),
                    floatArrayOf(0f, .07f, .14f, .5f, .57f, .64f, 1f)).apply {
                setLocalMatrix(Matrix().apply { setRotate(28.6f, FULL, FULL) })
            }))
        }
        return SceneCover(picture).shader(-FULL, -FULL, 2f * FULL, 2f * FULL)
    }

    private fun shine(alpha: Float) = faded(WHITE, alpha)

    override fun lines(now: SceneMoment): List<SceneLine> = buildList {
        add(SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 12.5f, color = faded(WHITE, .72f),
                width = 2f * SceneMath.halfWidth(11f, 6f), top = 7f))
        if (now.progress == null) {
            add(digit(null, CENTER, 110f))
        } else {
            // A tape counter has one number: with the length chosen, it counts up.
            val time = now.time(drawnUp = true, withLength = false)
            val from = CENTER + CELL * (cellsOf(now) / 2f - time.length)
            time.forEachIndexed { index, letter -> add(digit(letter.toString(), from + CELL * (index + .5f), CELL)) }
        }
        add(SceneLine(SceneLine.Part.TITLE, y = 184f, size = 27f, color = WHITE,
                width = 2f * SceneMath.halfWidth(178f, 14f), top = 164f, min = 16f))
        add(SceneLine(SceneLine.Part.ARTIST, y = 201f, size = 17f, color = now.colors.m[80],
                width = 2f * SceneMath.halfWidth(196f, 14f), top = 188f, min = 13f))
    }

    private fun digit(text: String?, x: Float, width: Float) = SceneLine(SceneLine.Part.TIME, text, y = 157.9f,
            size = 12f, color = PLASTIC, width = width, top = COUNTER + 1f, x = x)

    /** The hubs turn, and without that only the edge of the tape moves. */
    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated -> RUN / min(spool(runOf(now)), spool(1f - runOf(now))) * (HUB - 4f)
        now.progress == null || now.durationMs <= 0L -> 0f
        else -> (FULL * FULL - HUB * HUB) / (2f * HUB) * 1000f / now.durationMs
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val run = if (now.showProgress) runOf(now) else .5f
        for (side in 0..1) {
            val x = if (side == 0) LEFT else RIGHT
            canvas.drawCircle(x, 92f, spool(lerp(1f - run, run, side.toFloat())), pen.stroke(now.ink(.55f), 1.1f))
            canvas.drawCircle(x, 92f, HUB - 4f, pen.stroke(now.ink(.55f), 1.1f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 178f, Lettering(SceneFont(now.clockFamily, 500), 32f), now.ink(.88f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 199f, Lettering(SceneFont(now.titleFamily, 500), 17f), now.titleInk, 130f,
                    min = 12f)
        }
    }
}
