package com.svartifoss.snfell.common.scene

import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneColors.Companion.veil
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.sin

/**
 * The screen is the mouth of a guitar. The rosette around it fills with the song, and the text is
 * between the strings, which ring while it plays.
 */
internal object AcousticScene : Scene() {
    private const val MOUTH = 87f

    /** How dark the mouth is at the clock and the time, if the cover does not ask for more. */
    private const val DARK = .56f
    private const val AROUND = 2f * PI.toFloat()

    /** The rosette: [PIECES] diamonds between two circles, and a small triangle at each seam. */
    private const val PIECES = 60
    private const val INSIDE = 93.2f
    private const val OUTSIDE = 105.4f
    private const val MIDDLE = (INSIDE + OUTSIDE) / 2f
    private const val SEAM = .05f

    private class StringOf(val y: Float, val width: Float, val swing: Float)

    private val STRINGS = listOf(StringOf(50.5f, 2.5f, 2.6f), StringOf(75.5f, 2.05f, 2.3f), StringOf(100f, 1.65f, 2f),
            StringOf(125f, 1.25f, 1.7f), StringOf(149.5f, 1f, 1.4f), StringOf(174f, .8f, 1.1f))

    /**
     * How many steps of the rosette are lit. Each piece takes three: its diamond, then the triangle
     * above the seam that follows it, then the one below.
     */
    fun stepsAt(heard: Float): Int = floor(heard * PIECES * 3 + .5f).toInt().coerceIn(0, PIECES * 3)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Acoustic(song, pen)

    private class Acoustic(song: SceneSong, pen: ScenePen) : Prepared() {
        private val window = song.coverShape?.let { CoverWindow(it, CENTER, CENTER, MOUTH) }
        private val guitar = guitar(song, pen, window)
        private val lit = SceneCover(pen.paint(song.scale) { rosette(this, song.colors, lit = true) })
                .shader(0f, 0f, SceneMath.SIZE, SceneMath.SIZE)
        private val slice = Path()
        private var sliced = 0

        // The three thick ones are wound with bronze and the others are plain steel.
        private val bronze = mix(0xFFCFA66B.toInt(), song.colors.m[80], .35f)
        private val steel = mix(0xFFE9EBEE.toInt(), song.colors.m[80], .18f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            pen.picture(guitar)
            window?.night(pen.canvas, now.moonHeard)
            val steps = if (now.isMessage) 0 else stepsAt(now.heard)
            if (steps > 0) {
                if (steps != sliced) cut(steps)
                pen.canvas.drawPath(slice, pen.shade(lit))
            }
            if (!now.acousticStrings) return
            val ringing = if (now.isMessage || !now.decorated) 0f else now.flow
            for (index in STRINGS.indices) string(pen, now, index, ringing)
        }

        private fun string(pen: ScenePen, now: SceneMoment, index: Int, ringing: Float) {
            val string = STRINGS[index]
            val half = SceneMath.halfWidth(string.y)
            val color = if (index < 3) bronze else steel
            pen.canvas.drawLine(CENTER - half, string.y + 1.8f, CENTER + half, string.y + 1.8f,
                    pen.stroke(faded(BLACK, .55f), string.width + .8f))
            // It never rings quite as wide as a moment ago.
            val swing = ringing * string.swing * (.55f + .45f * sin(now.seconds * .8f + index * 1.9f))
            if (swing > .2f) {
                pen.canvas.drawPath(pen.shape {
                    for (part in BLUR) bow(string.y, half, swing * part)
                }, pen.stroke(faded(color, .3f), string.width * .75f))
            }
            val at = if (swing > .2f) swing * sin(now.seconds * 31f + index * 2f) else 0f
            pen.canvas.drawPath(pen.shape { bow(string.y, half, at) }, pen.stroke(faded(color, .95f), string.width))
        }

        /** Held at both ends and bent by [by] in the middle. */
        private fun Path.bow(y: Float, half: Float, by: Float) {
            moveTo(CENTER - half, y)
            cubicTo(CENTER - half / 3f, y + by * 4f / 3f, CENTER + half / 3f, y + by * 4f / 3f, CENTER + half, y)
        }

        /** The part of the rosette that is lit. Its ends run between the shapes and not through them. */
        private fun cut(steps: Int) {
            sliced = steps
            slice.rewind()
            if (steps == PIECES * 3) {
                slice.addCircle(CENTER, CENTER, SceneMath.RADIUS, Path.Direction.CW)
                return
            }
            val diamonds = (steps + 2) / 3
            val turn = diamonds * AROUND / PIECES
            val out = OUTSIDE + 1f
            val inside = INSIDE - 1f
            // The band over the lit diamonds, with the seams between them, and no triangle at either end.
            slice.moveTo(across(inside, SEAM), up(inside, SEAM))
            slice.lineTo(across(MIDDLE, 0f), up(MIDDLE, 0f))
            slice.lineTo(across(out, SEAM), up(out, SEAM))
            slice.arcTo(CENTER - out, CENTER - out, CENTER + out, CENTER + out, SEAM * DEGREES - 90f,
                    (turn - 2 * SEAM) * DEGREES, false)
            slice.lineTo(across(MIDDLE, turn), up(MIDDLE, turn))
            slice.lineTo(across(inside, turn - SEAM), up(inside, turn - SEAM))
            slice.arcTo(CENTER - inside, CENTER - inside, CENTER + inside, CENTER + inside,
                    (turn - SEAM) * DEGREES - 90f, -(turn - 2 * SEAM) * DEGREES, false)
            slice.close()
            // Then the two at the seam after the last diamond, the upper one first.
            if ((steps + 1) / 3 == diamonds) seam(turn, out)
            if (steps / 3 == diamonds) seam(turn, inside)
        }

        private fun seam(turn: Float, foot: Float) {
            slice.moveTo(across(foot, turn - SEAM), up(foot, turn - SEAM))
            slice.lineTo(across(foot, turn + SEAM), up(foot, turn + SEAM))
            slice.lineTo(across(MIDDLE, turn), up(MIDDLE, turn))
            slice.close()
        }
    }

    private const val DEGREES = 360f / AROUND

    /** Where a string is seen while it rings: at its ends, and nearly there. */
    private val BLUR = floatArrayOf(-1f, -.6f, .6f, 1f)

    /** A point at [radius], [turn] radians from the top. */
    private fun across(radius: Float, turn: Float) = CENTER + radius * sin(turn)
    private fun up(radius: Float, turn: Float) = CENTER - radius * cos(turn)

    /** The cover in the dark of the mouth, and the rosette before anything of it is lit. */
    private fun guitar(song: SceneSong, pen: ScenePen, window: CoverWindow?): Bitmap = pen.paint(song.scale) {
        val inside = song.cover ?: SceneCover(wood(song, pen))
        val outline = window?.path()
        fun mouth(paint: Paint) =
                if (outline == null) canvas.drawCircle(CENTER, CENTER, MOUTH, paint) else canvas.drawPath(outline, paint)
        val box = window?.box ?: RectF(CENTER - MOUTH, CENTER - MOUTH, CENTER + MOUTH, CENTER + MOUTH)
        mouth(shade(inside.shader(box.left, box.top, box.width(), box.height())))
        val dark = song.cover?.let { darkFor(it, song.colors) } ?: DARK
        mouth(shade(RadialGradient(CENTER, CENTER, MOUTH + 1f,
                intArrayOf(faded(BLACK, if (dark > DARK) dark else .5f), faded(BLACK, max(.6f, dark)), faded(BLACK, .93f)),
                floatArrayOf(.2f, .776f, 1f), Shader.TileMode.CLAMP)))
        val line = song.colors.m[80]
        canvas.drawCircle(CENTER, CENTER, 88.6f, stroke(faded(line, .5f), .8f))
        canvas.drawCircle(CENTER, CENTER, 91.2f, stroke(faded(line, .26f), .7f))
        canvas.drawCircle(CENTER, CENTER, 107.4f, stroke(faded(line, .26f), .7f))
        canvas.drawCircle(CENTER, CENTER, 110f, stroke(faded(line, .5f), .8f))
        rosette(this, song.colors, lit = false)
    }

    /** How dark the mouth has to be at the clock, the artist and the time, which are the small text in it. */
    private fun darkFor(cover: SceneCover, colors: SceneColors): Float = maxOf(
            veil(cover.lightest(.4f, .18f, .6f, .26f), DARK, faded(WHITE, .82f)),
            veil(cover.lightest(.3f, .59f, .7f, .67f), DARK, colors.m[80]),
            veil(cover.lightest(.4f, .74f, .6f, .82f), DARK, faded(WHITE, .7f)))

    private fun rosette(pen: ScenePen, colors: SceneColors, lit: Boolean) {
        for (piece in 0 until PIECES) {
            val from = piece * AROUND / PIECES
            val to = from + AROUND / PIECES
            val middle = (from + to) / 2f
            pen.canvas.drawPath(pen.shape {
                moveTo(across(INSIDE, middle), up(INSIDE, middle))
                lineTo(across(MIDDLE, to - .006f), up(MIDDLE, to - .006f))
                lineTo(across(OUTSIDE, middle), up(OUTSIDE, middle))
                lineTo(across(MIDDLE, from + .006f), up(MIDDLE, from + .006f))
                close()
            }, pen.fill(faded(if (piece % 2 == 1) colors.m[70] else colors.s[80], if (lit) 1f else .17f)))
            for (inner in 0..1) {
                val foot = if (inner == 0) INSIDE else OUTSIDE
                val tip = MIDDLE + if (inner == 0) -1.6f else 1.6f
                pen.canvas.drawPath(pen.shape {
                    moveTo(across(foot, to - SEAM), up(foot, to - SEAM))
                    lineTo(across(foot, to + SEAM), up(foot, to + SEAM))
                    lineTo(across(tip, to), up(tip, to))
                    close()
                }, pen.fill(faded(colors.t[70], if (lit) .8f else .11f)))
            }
        }
    }

    /** Without a cover one looks into the guitar itself: dark wood, its grain along the strings. */
    private fun wood(song: SceneSong, pen: ScenePen): Bitmap {
        val seed = SongRandom.seedOf(song.title, song.artist)
        val wide = SceneNoise(seed + 1, 7, 29)
        val fine = SceneNoise(seed + 2, 11, 97)
        return pen.dots(song.scale * .5f, 2f * MOUTH, 2f * MOUTH) { x, y ->
            val bend = 5f * wide.at(x / 60f, y / 40f)
            val grain = .6f * wide.at(x / 90f, (y + bend) / 9f) + .4f * fine.at(x / 34f, (y + bend) / 2.1f)
            mix(song.colors.m[20], song.colors.m[60], lerp(0f, .85f, smooth(.2f, .85f, grain)))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 68f, size = 13.5f, color = faded(WHITE, .82f), width = 110f, top = 53f),
            SceneLine(SceneLine.Part.TITLE, y = 119.5f, size = 21f, color = WHITE, width = 156f, top = 101f),
            SceneLine(SceneLine.Part.ARTIST, y = 142f, size = 14f, color = now.colors.m[80], width = 146f, top = 126.5f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 166.5f, size = 12f,
                    color = faded(WHITE, .7f), width = 110f, top = 151f, marksPause = true))

    /** The strings, and without them the rosette, one piece at a time. */
    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.acousticStrings && now.decorated -> 80f
        now.progress == null || now.durationMs <= 0L -> 0f
        else -> AROUND * OUTSIDE * 1000f / now.durationMs
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        if (now.acousticStrings) for (string in STRINGS) {
            val half = SceneMath.halfWidth(string.y, 24f)
            canvas.drawLine(CENTER - half, string.y, CENTER + half, string.y,
                    pen.stroke(now.ink(.4f), .4f + string.width * .48f))
        }
        val radius = SceneMath.RADIUS - 14f
        canvas.drawCircle(CENTER, CENTER, radius, pen.stroke(now.ink(.25f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawArc(CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius, -90f,
                    360f * now.heard, false, pen.stroke(now.ink(.7f), 1.3f))
        }
        now.clock?.let {
            pen.text(it, CENTER, 95f, Lettering(SceneFont(now.clockFamily), 23f), now.ink(.92f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 119f, Lettering(SceneFont(now.titleFamily, 500), 16f), now.ink(.7f), 150f)
        }
    }
}
