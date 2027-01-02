package com.svartifoss.snfell.common.scene

import android.graphics.RectF
import android.graphics.Bitmap
import android.graphics.Matrix
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin

/**
 * A real dial, whose coloured hand goes round once in a song. The two small dials count its seconds
 * and its minutes, and the white hands tell the time of day.
 */
internal object MovementScene : Scene() {
    private const val AROUND = 2f * PI.toFloat()

    /** The small dials are at 9 and 3 o'clock, and the cover is where the third one would be. */
    private const val SMALL = 23f

    /** Half of the height their picture has: they, and their rims. */
    private const val SMALL_ROOM = SMALL + 1f
    private const val SECONDS_X = CENTER - 56f
    private const val MINUTES_X = CENTER + 56f
    private const val COVER = 27f
    private const val COVER_Y = CENTER + 55f

    private const val HAND = 0xFFF6F6F6.toInt()
    private const val HAND_SHADE = 0xFFC3C6CC.toInt()

    override val drawsOver: Boolean get() = true

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Movement(song, pen)

    private class Movement(song: SceneSong, pen: ScenePen) : Prepared() {
        private val window = song.coverShape?.let { CoverWindow(it, CENTER, COVER_Y, COVER) }
        private val metal = metal(song, pen)
        private val smallDials = pen.paint(song.scale, height = 2f * SMALL_ROOM) {
            canvas.translate(0f, SMALL_ROOM - CENTER)
            smallDial(this, SECONDS_X, marks = 12, large = 3)
            smallDial(this, MINUTES_X, marks = 10, large = 1)
        }
        private val dial = dial(song, pen, window)
        private val hours = Hand(pen, song.scale, length = 54f, half = 3.4f, tail = 9f)
        private val minutes = Hand(pen, song.scale, length = 83f, half = 2.7f, tail = 10f)
        private val song = SongHand(pen, song.scale, song.colors.m[60])

        override fun draw(pen: ScenePen, now: SceneMoment) {
            if (now.ground) pen.picture(metal)
            pen.picture(dial)
            window?.night(pen.canvas, now.moonHeard)
            if (now.details) {
                pen.picture(smallDials, 0f, CENTER - SMALL_ROOM, SIZE, 2f * SMALL_ROOM)
                val seconds = if (now.isMessage) 0f else now.positionMs / 1000f
                smallHand(pen, SECONDS_X, seconds % 60f / 60f)
                smallHand(pen, MINUTES_X, seconds / 600f % 1f)
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, COVER, shown = 1f - now.flow)
        }

        private fun smallHand(pen: ScenePen, x: Float, turn: Float) {
            val across = sin(turn * AROUND)
            val up = -cos(turn * AROUND)
            pen.canvas.drawLine(x - 4f * across, CENTER - 4f * up, x + (SMALL - 4.5f) * across,
                    CENTER + (SMALL - 4.5f) * up, pen.stroke(WHITE, 1.3f, round = true))
            pen.canvas.drawCircle(x, CENTER, 1.8f, pen.fill(WHITE))
        }

        override fun drawOver(pen: ScenePen, now: SceneMoment) {
            if (now.clock != null) {
                // White is what the clock has until a colour is chosen, and the hands are as drawn then.
                val ink = (now.clockInk or BLACK).takeIf { it != WHITE }
                hours.draw(pen, now.minuteOfDay / 720f, ink)
                minutes.draw(pen, now.minuteOfDay / 60f, ink)
            }
            // A stream has no end to point at.
            if (!now.isMessage && now.showHeard) now.progress?.let { song.draw(pen, it, now.lit(song.color)) }
            pen.canvas.drawCircle(CENTER, CENTER, 4.6f, pen.fill(now.lit(song.color)))
            pen.canvas.drawCircle(CENTER, CENTER, 1.7f, pen.fill(PIN))
        }
    }

    /** A hand with two faces and the shadow it casts, which always falls down whatever it points at. */
    private class Hand(pen: ScenePen, scale: Float, private val length: Float, private val half: Float, private val tail: Float) {
        private val shadow = pen.paint(scale, 2f * (half + SOFT), length + tail + 2f * SOFT) {
            canvas.translate(half + SOFT, length + SOFT)
            canvas.drawPath(outline(this), soft(faded(BLACK, .6f), 3f))
        }

        fun draw(pen: ScenePen, turn: Float, ink: Int?) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(CENTER, CENTER + 1.2f)
            canvas.rotate(turn * 360f)
            pen.picture(shadow, -half - SOFT, -length - SOFT, 2f * (half + SOFT), length + tail + 2f * SOFT)
            canvas.restore()
            canvas.save()
            canvas.rotate(turn * 360f, CENTER, CENTER)
            canvas.translate(CENTER, CENTER)
            canvas.drawPath(outline(pen), pen.fill(ink ?: HAND))
            canvas.drawPath(pen.shape {
                moveTo(0f, tail)
                lineTo(0f, -length)
                lineTo(half * .72f, 5f - length)
                lineTo(half, tail)
                close()
            }, pen.fill(ink?.let { mix(it, BLACK, .22f) } ?: HAND_SHADE))
            canvas.restore()
        }

        private fun outline(pen: ScenePen) = pen.shape {
            moveTo(-half, tail)
            lineTo(-half * .72f, 5f - length)
            lineTo(0f, -length)
            lineTo(half * .72f, 5f - length)
            lineTo(half, tail)
            close()
        }
    }

    /** The thin hand of the song, with its weight behind the middle. */
    private class SongHand(pen: ScenePen, scale: Float, val color: Int) {
        private val shadow = pen.paint(scale, 2f * (WEIGHT + SOFT), REACH + TAIL + WEIGHT + 2f * SOFT) {
            canvas.translate(WEIGHT + SOFT, REACH + SOFT)
            val paint = soft(faded(BLACK, .6f), 2.5f)
            canvas.drawRect(-.75f, -REACH, .75f, TAIL, paint)
            canvas.drawCircle(0f, TAIL, WEIGHT, paint)
        }

        fun draw(pen: ScenePen, turn: Float, color: Int) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(CENTER, CENTER + 1.4f)
            canvas.rotate(turn * 360f)
            pen.picture(shadow, -WEIGHT - SOFT, -REACH - SOFT, 2f * (WEIGHT + SOFT),
                    REACH + TAIL + WEIGHT + 2f * SOFT)
            canvas.restore()
            canvas.save()
            canvas.rotate(turn * 360f, CENTER, CENTER)
            canvas.drawLine(CENTER, CENTER + TAIL, CENTER, CENTER - REACH, pen.stroke(color, 1.5f))
            canvas.drawCircle(CENTER, CENTER + TAIL, WEIGHT, pen.fill(color))
            canvas.restore()
        }
    }

    private const val REACH = 103f
    private const val TAIL = 20f
    private const val WEIGHT = 3.2f

    /** The room a soft shadow needs around its shape. */
    private const val SOFT = 5f
    private const val PIN = 0xFF111111.toInt()

    /** The metal of the dial, which is its ground: without it the marks lie on the chosen background. */
    private fun metal(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val bright = mix(BLACK, song.colors.m[30], .78f)
        val dark = mix(BLACK, song.colors.m[20], .42f)
        canvas.drawCircle(CENTER, CENTER, RADIUS, shade(brushed(CENTER, CENTER, bright, dark, 28.6f - 90f)))
        // Darker towards the edge, as if the glass were a dome.
        canvas.drawCircle(CENTER, CENTER, RADIUS, shade(RadialGradient(CENTER, CENTER, RADIUS + 1f,
                intArrayOf(faded(BLACK, 0f), faded(BLACK, .16f), faded(BLACK, .72f)),
                floatArrayOf(.267f, .795f, 1f), Shader.TileMode.CLAMP)))
    }

    /** What lies on the metal and never moves, the cover included. */
    private fun dial(song: SceneSong, pen: ScenePen, window: CoverWindow?): Bitmap = pen.paint(song.scale) {
        val print = song.open(WHITE)
        for (minute in 0 until 60) {
            val five = minute % 5 == 0
            mark(this, minute / 60f, CENTER, CENTER, 109f, if (five) 103.5f else 105.5f,
                    faded(print, if (five) .85f else .4f), if (five) 1.2f else .7f)
        }
        for (hour in 0 until 12) {
            if (hour == 3 || hour == 6 || hour == 9) continue
            canvas.save()
            canvas.translate(CENTER, CENTER)
            canvas.rotate(hour * 30f)
            if (hour == 0) {
                baton(this, -3.4f)
                baton(this, 3.4f)
            } else {
                baton(this, 0f)
            }
            canvas.restore()
        }

        val box = window?.box ?: RectF(CENTER - COVER, COVER_Y - COVER, CENTER + COVER, COVER_Y + COVER)
        val cover = song.cover?.shader(box.left, box.top, box.width(), box.height())
        // Without a cover it is one more plate of the same metal.
                ?: brushed(CENTER, COVER_Y, song.colors.m[40], song.colors.m[20], 20f)
        if (window == null) {
            canvas.drawCircle(CENTER, COVER_Y, COVER + 1.6f, fill(faded(BLACK, .6f)))
            canvas.drawCircle(CENTER, COVER_Y, COVER, shade(cover))
            if (song.cover == null) grooves(this, CENTER, COVER_Y, COVER, faded(BLACK, .16f))
            canvas.drawCircle(CENTER, COVER_Y, COVER + .6f, stroke(faded(WHITE, .5f), 1f))
        } else {
            canvas.drawPath(window.path(1.6f), fill(faded(BLACK, .6f)))
            val outline = window.path()
            canvas.drawPath(outline, shade(cover))
            if (song.cover == null) {
                canvas.save()
                canvas.clipPath(outline)
                grooves(this, CENTER, COVER_Y, COVER, faded(BLACK, .16f))
                canvas.restore()
            }
            canvas.drawPath(window.path(.6f), stroke(faded(WHITE, .5f), 1f))
        }
    }

    /** Metal brushed around a point, which catches the light four times. */
    private fun brushed(x: Float, y: Float, bright: Int, dark: Int, turned: Float): Shader =
            SweepGradient(x, y, IntArray(BRUSHED.size) { if (it % 2 == 0) bright else dark }, BRUSHED).apply {
                setLocalMatrix(Matrix().apply { setRotate(turned, x, y) })
            }

    private val BRUSHED = floatArrayOf(0f, .13f, .25f, .38f, .5f, .63f, .75f, .88f, 1f)

    /** A line at [turn] of the way round, from one distance of the middle to another. */
    private fun mark(
            pen: ScenePen, turn: Float, x: Float, y: Float, from: Float, to: Float, color: Int, width: Float
    ) {
        val across = sin(turn * AROUND)
        val up = -cos(turn * AROUND)
        pen.canvas.drawLine(x + from * across, y + from * up, x + to * across, y + to * up, pen.stroke(color, width))
    }

    /** The mark of an hour, with a lit and a dark half, on a canvas turned to that hour. */
    private fun baton(pen: ScenePen, aside: Float) {
        pen.canvas.drawRect(aside - 2.1f, -99.4f, aside + 2.5f, -85.8f, pen.fill(faded(BLACK, .45f)))
        pen.canvas.drawRect(aside - 2f, -100f, aside, -87f, pen.fill(0xFFF4F4F4.toInt()))
        pen.canvas.drawRect(aside, -100f, aside + 2f, -87f, pen.fill(0xFFB9BCC2.toInt()))
    }

    private fun smallDial(pen: ScenePen, x: Float, marks: Int, large: Int) {
        pen.canvas.drawCircle(x, CENTER, SMALL, pen.fill(faded(BLACK, .46f)))
        grooves(pen, x, CENTER, SMALL, faded(WHITE, .035f))
        pen.canvas.drawCircle(x, CENTER, SMALL, pen.stroke(faded(WHITE, .3f), .8f))
        for (index in 0 until marks) {
            val main = index % large == 0
            mark(pen, index.toFloat() / marks, x, CENTER, SMALL - 1.6f, SMALL - if (main) 5f else 3.2f,
                    faded(WHITE, if (main) .85f else .38f), if (main) 1f else .6f)
        }
    }

    private fun grooves(pen: ScenePen, x: Float, y: Float, radius: Float, color: Int) {
        var at = radius - 1f
        while (at > 3f) {
            pen.canvas.drawCircle(x, y, at, pen.stroke(color, .6f))
            at -= 1.7f
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.TITLE, y = 56f, size = 17f, color = WHITE, width = 104f, top = 30f),
            SceneLine(SceneLine.Part.ARTIST, y = 69.5f, size = 11.5f, color = now.colors.m[80], width = 84f,
                    top = 58f))

    /** The hand of the seconds, or that of the song where it is faster. */
    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.progress == null || now.durationMs <= 0L -> AROUND * (SMALL - 4.5f) / 60f
        else -> AROUND * max((SMALL - 4.5f) / 60f, REACH * 1000f / now.durationMs)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (hour in 0 until 12) {
            mark(pen, hour / 12f, CENTER, CENTER, 103f, if (hour % 3 == 0) 88f else 95f, now.ink(.55f), 1.2f)
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 60f, Lettering(SceneFont(now.titleFamily), 16f), now.titleInk, 110f)
        }
        if (now.clock != null) {
            // Under the hands, as the date window of a watch is.
            pen.notes(CENTER, 168f)
            quietHand(pen, now, now.minuteOfDay / 720f, 54f, 2.8f)
            quietHand(pen, now, now.minuteOfDay / 60f, 83f, 2.2f)
        }
        val progress = now.progress
        if (now.showProgress && !now.isMessage && progress != null) {
            canvas.save()
            canvas.rotate(progress * 360f, CENTER, CENTER)
            canvas.drawLine(CENTER, CENTER + 16f, CENTER, CENTER - 101f, pen.stroke(now.ink(.6f), 1f))
            canvas.restore()
        }
        canvas.drawCircle(CENTER, CENTER, 3f, pen.fill(now.ink(1f)))
        // The hands are the time, and nothing may stand on them.
        pen.reaches(CENTER + 103f)
    }

    private fun quietHand(pen: ScenePen, now: SceneMoment, turn: Float, length: Float, half: Float) {
        val canvas = pen.canvas
        canvas.save()
        canvas.rotate(turn * 360f, CENTER, CENTER)
        canvas.drawRoundRect(CENTER - half, CENTER - length, CENTER + half, CENTER + 8f, half, half, pen.fill(BLACK))
        canvas.drawRoundRect(CENTER - half, CENTER - length, CENTER + half, CENTER + 8f, half, half,
                pen.stroke(now.ink(.9f), 1.2f))
        canvas.restore()
    }
}
