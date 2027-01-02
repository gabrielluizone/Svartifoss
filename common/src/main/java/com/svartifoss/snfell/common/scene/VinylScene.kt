package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.SweepGradient
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.acos
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A turntable seen from above. The record is pressed in the cover's colour and the cover is its
 * label, turning at 33⅓. The arm rests on the groove the song has come to, so it crosses the record
 * once in a song, and the grooves already played shine in the cover's light.
 */
internal object VinylScene : Scene() {
    // Left of the middle, so that the whole arm is on the glass. The names are on the record's axis.
    private const val DISC_X = 104f
    private const val DISC_Y = 114f
    private const val PLATTER = 98.5f
    private const val DISC = 93f
    private const val LABEL = 37f
    private const val COVER = 32f

    /** The first and the last groove the needle is on. */
    private const val FIRST = 88f
    private const val LAST = 45f
    private const val GAPS = 5

    private const val PIVOT_X = 192f
    private const val PIVOT_Y = 48.5f
    private const val ARM = 110f
    private const val TURN = 33.333f / 60f * 360f

    private val reach = hypot(PIVOT_X - DISC_X, PIVOT_Y - DISC_Y)
    private val towardDisc = degrees(atan2(DISC_Y - PIVOT_Y, DISC_X - PIVOT_X))

    /** How far from the middle of the record the needle is when [heard] of the song is. */
    fun grooveAt(heard: Float): Float = lerp(FIRST, LAST, heard.coerceIn(0f, 1f))

    /** Which way the arm points, in degrees from three o'clock, for its needle to be on [groove]. */
    fun armAt(groove: Float): Float =
            towardDisc - degrees(acos((reach * reach + ARM * ARM - groove * groove) / (2f * reach * ARM)))

    /** Where the needle then is around the record, in degrees from three o'clock. */
    private fun needleAt(arm: Float): Float {
        val angle = arm / 180f * PI.toFloat()
        return degrees(atan2(PIVOT_Y + ARM * sin(angle) - DISC_Y, PIVOT_X + ARM * cos(angle) - DISC_X))
    }

    /** Beside the record, where the arm waits while there is no song. */
    private val REST = armAt(FIRST) - 12f

    private fun degrees(angle: Float): Float = angle * 180f / PI.toFloat()

    /** The needle stays in the middle of the record while it does not follow the song. */
    override val rest: Float get() = .5f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Vinyl(song, pen)

    private class Vinyl(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val record = record(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val paper = mix(song.colors.s[80], 0xFFEFE6D6.toInt(), .45f)
        private val mark = song.colors.m[30]
        private val shine = song.colors.m[70]
        private val groove = mix(song.colors.m[80], WHITE, .25f)
        private val steel = LinearGradient(0f, -2.6f, 0f, 2.6f,
                intArrayOf(mix(0xFFF4F5F7.toInt(), song.colors.m[90], .2f),
                        mix(0xFF8E939B.toInt(), song.colors.m[60], .15f)),
                null, Shader.TileMode.CLAMP)
        // The groove comes into light on its way to the needle, and is dark again behind it: a whole
        // ring would run through the clock and the names.
        private val coming = SweepGradient(0f, 0f, intArrayOf(groove, faded(groove, 0f), faded(groove, 0f), groove),
                floatArrayOf(0f, .03f, .72f, 1f))
        private val dark = mix(0xFF23252A.toInt(), song.colors.m[20], .2f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            pen.picture(record)
            val at = grooveAt(now.heard)
            val arm = if (now.isMessage) REST else armAt(at)
            if (!now.isMessage) {
                // What was played, from the edge to the needle, and the groove it is in.
                canvas.drawCircle(DISC_X, DISC_Y, (DISC + at) / 2f, pen.stroke(faded(shine, .2f), DISC - at))
                canvas.save()
                canvas.translate(DISC_X, DISC_Y)
                canvas.rotate(needleAt(arm))
                val line = pen.stroke(faded(WHITE, .6f + .4f * now.flow), 1.2f)
                val ink = now.heardInk
                if (ink == null) line.shader = coming else line.color = ink
                canvas.drawArc(-at, -at, at, at, -100f, 111f, false, line)
                line.shader = null
                canvas.restore()
            }
            canvas.save()
            canvas.translate(DISC_X, DISC_Y)
            canvas.rotate(if (now.decorated) now.seconds * TURN % 360f else 0f)
            canvas.drawCircle(0f, 0f, LABEL, pen.fill(paper))
            if (now.details) {
                canvas.drawCircle(0f, 0f, LABEL - 1.7f, pen.stroke(faded(mark, .55f), .6f))
                for (side in 0..1) {
                    canvas.drawRect(-3.5f, -LABEL + 2.4f, 3.5f, -LABEL + 3.8f, pen.fill(mark))
                    canvas.rotate(180f)
                }
            }
            disc.draw(pen, cover, 0f, 0f, heard = now.moonHeard)
            canvas.restore()
            pen.pausedMark(DISC_X, DISC_Y, 14f, shown = if (now.isMessage) 0f else 1f - now.flow)
            canvas.drawCircle(DISC_X, DISC_Y, 2.1f,
                    pen.fill(if (now.flow < .5f && !now.isMessage) 0 else 0xFFD9DCE0.toInt()))
            arm(pen, arm)
        }

        private fun arm(pen: ScenePen, angle: Float) {
            val canvas = pen.canvas
            // Its shadow falls the same way wherever it points.
            canvas.save()
            canvas.rotate(angle, PIVOT_X + 2.5f, PIVOT_Y + 3.5f)
            canvas.translate(PIVOT_X + 2.5f, PIVOT_Y + 3.5f)
            canvas.drawLine(0f, 0f, ARM - 12f, 0f, pen.stroke(faded(BLACK, .3f), 5f, round = true))
            canvas.drawRoundRect(ARM - 17f, -5f, ARM + 3f, 5f, 2f, 2f, pen.fill(faded(BLACK, .3f)))
            canvas.restore()
            canvas.save()
            canvas.translate(PIVOT_X, PIVOT_Y)
            canvas.drawCircle(0f, 0f, 11f, pen.fill(dark))
            canvas.drawCircle(0f, 0f, 11f, pen.stroke(faded(WHITE, .22f), .8f))
            canvas.rotate(angle)
            canvas.drawRoundRect(-27f, -6f, -13f, 6f, 2f, 2f, pen.fill(mix(dark, WHITE, .16f)))
            canvas.drawRect(-14f, -2.3f, ARM - 13f, 2.3f, pen.shade(steel))
            canvas.drawCircle(0f, 0f, 6.6f, pen.fill(mix(dark, WHITE, .3f)))
            canvas.drawCircle(0f, 0f, 6.6f, pen.stroke(faded(BLACK, .4f), .8f))
            canvas.drawCircle(0f, 0f, 2.4f, pen.fill(dark))
            // The head, turned a little inwards as real ones are, with the needle under its end.
            canvas.translate(ARM - 15f, 0f)
            canvas.rotate(9f)
            canvas.drawRoundRect(0f, -4.6f, 18f, 4.6f, 1.8f, 1.8f, pen.fill(dark))
            canvas.drawRoundRect(0f, -4.6f, 18f, 4.6f, 1.8f, 1.8f, pen.stroke(faded(WHITE, .3f), .7f))
            canvas.drawRect(11f, -4.6f, 14f, 4.6f, pen.fill(shine))
            canvas.restore()
        }
    }

    /** The plinth, and the platter with the dots a turntable shows its speed by. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, SIZE, SIZE,
                mix(0xFF34363C.toInt(), song.colors.m[30], .3f), mix(0xFF0E0F12.toInt(), song.colors.m[10], .3f),
                Shader.TileMode.CLAMP)))
        val random = SongRandom(33)
        repeat(260) {
            val y = random.next() * SIZE
            canvas.drawLine(0f, y, SIZE, y, stroke(faded(if (it % 2 == 0) WHITE else BLACK, .03f), .5f))
        }
        canvas.drawCircle(DISC_X + 2f, DISC_Y + 4f, PLATTER + 3f, soft(faded(BLACK, .6f), 12f))
        canvas.drawCircle(DISC_X, DISC_Y, PLATTER + 1f, shade(LinearGradient(0f, DISC_Y - PLATTER, 0f, DISC_Y + PLATTER,
                mix(0xFFB9BDC4.toInt(), song.colors.m[80], .2f), mix(0xFF4B4E55.toInt(), song.colors.m[40], .2f),
                Shader.TileMode.CLAMP)))
        canvas.drawCircle(DISC_X, DISC_Y, PLATTER - .4f, fill(0xFF121316.toInt()))
        for (dot in 0 until 90) {
            canvas.save()
            canvas.rotate(dot * 4f, DISC_X, DISC_Y)
            canvas.drawCircle(DISC_X, DISC_Y - PLATTER + 2.9f, 1.15f,
                    fill(mix(0xFFE4E6EA.toInt(), song.colors.m[90], .3f)))
            canvas.restore()
        }
    }

    /** The record: coloured where light falls through it, grooved, with the gaps between its songs. */
    private fun record(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawCircle(DISC_X, DISC_Y, DISC, shade(RadialGradient(DISC_X, DISC_Y, DISC,
                intArrayOf(song.colors.m[25], song.colors.m[14], mix(song.colors.m[12], BLACK, .25f),
                        song.colors.m[25]),
                floatArrayOf(.38f, .62f, .95f, 1f), Shader.TileMode.CLAMP)))
        val random = SongRandom.of(song.title, song.artist)
        var radius = LABEL + 7f
        while (radius < DISC - 3f) {
            canvas.drawCircle(DISC_X, DISC_Y, radius, stroke(faded(BLACK, .16f + random.next() * .2f), .55f))
            canvas.drawCircle(DISC_X, DISC_Y, radius + .55f,
                    stroke(faded(song.colors.m[60], .05f + random.next() * .09f), .45f))
            radius += 1.35f
        }
        for (gap in 1..GAPS) {
            val at = lerp(LABEL + 8f, DISC - 4f, (gap - .3f + random.next() * .6f) / (GAPS + 1f))
            canvas.drawCircle(DISC_X, DISC_Y, at, stroke(faded(song.colors.m[20], .9f), 1.5f))
            canvas.drawCircle(DISC_X, DISC_Y, at + .9f, stroke(faded(song.colors.m[80], .16f), .5f))
        }
        // Light from a window lies on the grooves as two blades, which stay where they are.
        val light = faded(mix(song.colors.m[90], WHITE, .5f), .26f)
        val none = faded(WHITE, 0f)
        canvas.drawCircle(DISC_X, DISC_Y, DISC - .5f, shade(SweepGradient(DISC_X, DISC_Y,
                intArrayOf(none, none, faded(light, .1f), none, none, light, none, none),
                floatArrayOf(0f, .03f, .1f, .17f, .52f, .61f, .7f, 1f))))
        canvas.drawCircle(DISC_X, DISC_Y, DISC - .4f, stroke(faded(song.colors.m[80], .3f), .8f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, x = DISC_X, y = 47f, size = 12.5f, color = faded(WHITE, .85f), width = 66f,
                    top = 33f),
            SceneLine(SceneLine.Part.TITLE, x = DISC_X, y = 174f, size = 17f, color = WHITE,
                    width = room(174f, 17f, 12f), top = 159f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, x = DISC_X, y = 188.5f, size = 11.5f,
                    color = mix(now.colors.m[80], WHITE, .25f),
                    width = room(188.5f, 11.5f, 13f), top = 178f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), x = DISC_X, y = 201.5f, size = 10.5f,
                    color = faded(WHITE, .72f), width = room(201.5f, 10.5f, 12f), top = 191f))

    /** The widest a line around the record's axis may be, as [SceneMath.lineWidth] is around the glass's. */
    private fun room(y: Float, size: Float, margin: Float) = SceneMath.lineWidth(y, size,
            margin) - 2f * (CENTER - DISC_X)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> 14f
        else -> now.pace(FIRST - LAST)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (ring in RINGS) canvas.drawCircle(DISC_X, DISC_Y, ring, pen.stroke(now.ink(.14f), .8f))
        canvas.drawCircle(DISC_X, DISC_Y, 46f, pen.stroke(now.ink(.3f), 1f))
        if (now.showProgress) {
            canvas.save()
            canvas.translate(PIVOT_X - 4f, PIVOT_Y + 4f)
            canvas.rotate(if (now.isMessage) REST else armAt(grooveAt(now.heard)))
            canvas.drawCircle(0f, 0f, 6f, pen.stroke(now.ink(.5f), 1.2f))
            canvas.drawLine(6f, 0f, ARM - 14f, 0f, pen.stroke(now.ink(.55f), 1.4f, round = true))
            canvas.drawRoundRect(ARM - 14f, -3.6f, ARM + 1f, 3.6f, 1.6f, 1.6f, pen.stroke(now.ink(.55f), 1.2f))
            canvas.restore()
        }
        now.clock?.let {
            pen.clock(it, DISC_X, DISC_Y + 10f, Lettering(SceneFont(now.clockFamily), 29f), now.ink(.88f), room = 74f)
        }
        if (now.showTitle) {
            pen.line(now.title, DISC_X, 180f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 128f, min = 12f)
        }
    }

    private val RINGS = floatArrayOf(62f, 78f, 92f)
}
