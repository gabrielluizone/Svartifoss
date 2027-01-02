package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A valve amplifier. The cover is the speaker behind the gold cloth and moves with the beat, and the
 * big knob on the panel turns from 0 to 10 as the song goes on, and past 10 to 11 at the end.
 */
internal object StackScene : Scene() {
    private const val CONE_Y = 72f
    private const val CONE = 46f
    private const val PLATE = 128f
    private const val KNOB_Y = 147f
    private const val KNOB = 14f
    private const val NUMBERS = 22f

    /** Where the pointer of the big knob is, in degrees from the right, for [heard] of the song. */
    fun pointerAt(heard: Float): Float = -225f + minOf(heard.coerceIn(0f, 1f) * 1.1f, 1.1f) * 270f

    /** The big knob points up while it does not follow the song. */
    override val rest: Float get() = .45f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Stack(song, pen)

    private class Stack(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val grille = grille(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(CONE, song.coverShape)
        private val coneShade = RadialGradient(CENTER, CONE_Y, CONE, intArrayOf(faded(BLACK, .05f), faded(BLACK, .7f)),
                null, Shader.TileMode.CLAMP)
        private val coneEdge = coverEdge(song, CENTER, CONE_Y, CONE, 0f)
        private val tempo = tempoOf(song, 104f, 140f)
        private val cream = mix(0xFFF2EAD6.toInt(), song.colors.m[90], .15f)
        private val bigKnob = RadialGradient(CENTER - 4f, KNOB_Y - 5f, KNOB,
                intArrayOf(mix(0xFFFBF1D8.toInt(), song.colors.m[95], .2f), mix(0xFFB8A16C.toInt(), song.colors.m[50], .2f)),
                null, Shader.TileMode.CLAMP)
        private val smallKnob = RadialGradient(0f, -2f, 7.5f, intArrayOf(cream, 0xFF9B927F.toInt()), null, Shader.TileMode.CLAMP)
        private val jewel = mix(0xFFFF3B3F.toInt(), song.colors.m[50], .25f)
        private val numberType = Lettering(SceneFont("oswald"), 6.5f)
        private val elevenType = Lettering(SceneFont("oswald", weight = 700), 7f)
        private val digits = Array(11) { it.toString() }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val beat = if (now.details) beatOf(now, tempo, decay = 6f) else 0f
            canvas.save()
            canvas.scale(1f + .03f * beat, 1f + .03f * beat, CENTER, CONE_Y)
            disc.draw(pen, cover, CENTER, CONE_Y, heard = now.moonHeard)
            if (now.details) {
                canvas.save()
                canvas.clipPath(coneEdge)
                canvas.drawCircle(CENTER, CONE_Y, CONE, pen.shade(coneShade))
                canvas.restore()
            }
            canvas.restore()
            if (now.ground) pen.picture(grille)
            if (!now.isMessage) pen.pausedMark(CENTER, CONE_Y, 15f, shown = 1f - now.flow)
            if (now.details) {
                knob(pen, 58f, KNOB_Y, -60f)
                knob(pen, 167f, KNOB_Y, -130f)
            }
            for (number in 0..10) {
                val angle = Math.toRadians(-225.0 + number / 10.0 * 270.0).toFloat()
                pen.text(digits[number], CENTER + NUMBERS * cos(angle), KNOB_Y + NUMBERS * sin(angle) + 2.5f, numberType,
                        if (number == 10) jewel else faded(cream, .6f))
            }
            val eleven = Math.toRadians(-225.0 + 1.1 * 270.0).toFloat()
            val heard = if (now.isMessage) 0f else now.heard
            pen.text("11", CENTER + NUMBERS * cos(eleven) + 1f, KNOB_Y + NUMBERS * sin(eleven) + 2.5f, elevenType,
                    faded(jewel, if (heard > .92f) 1f else .45f))
            canvas.drawCircle(CENTER, KNOB_Y + 1.2f, KNOB, pen.fill(faded(BLACK, .6f)))
            canvas.drawCircle(CENTER, KNOB_Y, KNOB, pen.shade(bigKnob))
            val pointer = Math.toRadians(pointerAt(heard).toDouble()).toFloat()
            canvas.drawLine(CENTER, KNOB_Y, CENTER + KNOB * .8f * cos(pointer), KNOB_Y + KNOB * .8f * sin(pointer),
                    pen.stroke(now.lit(0xFF1A1410.toInt()), 2f, round = true))
            if (now.details) {
                val x = CENTER - SceneMath.halfWidth(KNOB_Y, 18f) + 6f
                canvas.drawCircle(x, KNOB_Y, 3.6f, pen.fill(if (now.playing) jewel else mix(jewel, BLACK, .7f)))
                if (now.playing) pen.glow(x, KNOB_Y, 10f + 6f * beat, jewel, .5f + .4f * beat)
            }
        }

        private fun knob(pen: ScenePen, x: Float, y: Float, degrees: Float) {
            val canvas = pen.canvas
            canvas.drawCircle(x, y + 1.2f, 7.5f, pen.fill(faded(BLACK, .6f)))
            canvas.save()
            canvas.translate(x, y)
            canvas.drawCircle(0f, 0f, 7.5f, pen.shade(smallKnob))
            val angle = Math.toRadians(degrees.toDouble()).toFloat()
            canvas.drawLine(0f, 0f, 6f * cos(angle), 6f * sin(angle), pen.stroke(0xFF1A1410.toInt(), 1.4f, round = true))
            canvas.restore()
        }
    }

    /** Black tolex below the gold piping. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFF16120F.toInt(), song.colors.m[6], .3f)))
        grain(1400, 3, faded(WHITE, .04f), faded(BLACK, .3f), 1.1f)
    }

    /** The cloth over the speaker, woven in the gold of the cover, and the piping under it. */
    private fun grille(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.save()
        canvas.clipRect(0f, 0f, SIZE, PLATE)
        val gold = faded(mix(0xFFD2B478.toInt(), song.colors.m[70], .3f), .16f)
        var x = -SIZE
        var index = 0
        while (x < SIZE * 2f) {
            val color = if (index % 2 == 1) gold else faded(BLACK, .45f)
            canvas.drawLine(x, 0f, x + PLATE, PLATE, stroke(color, 1.1f))
            canvas.drawLine(x, PLATE, x + PLATE, 0f, stroke(color, 1.1f))
            x += 2.4f
            index++
        }
        canvas.restore()
        canvas.drawRect(0f, PLATE - 1.5f, SIZE, PLATE + 1.5f, shade(LinearGradient(0f, PLATE - 2f, 0f, PLATE + 2f,
                mix(0xFFF6DC94.toInt(), song.colors.m[90], .2f), 0xFF7C5A1C.toInt(), Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 21f, size = 12f, color = faded(0xFFF2EAD6.toInt(), .8f),
                    width = SceneMath.lineWidth(21f, 12f, 8f), top = 9f),
            SceneLine(SceneLine.Part.TITLE, y = 180f, size = 18f, color = 0xFFF3E6C8.toInt(),
                    width = SceneMath.lineWidth(180f, 18f, 16f), top = 166f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 195f, size = 11f, color = mix(0xFFD2B478.toInt(), now.colors.m[80], .3f),
                    width = SceneMath.lineWidth(195f, 11f, 14f), top = 183f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 209f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(209f, 10f, 8f), top = 198f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 12f
        else -> now.pace(2f * PI.toFloat() * KNOB * .8f * 270f / 360f)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CONE_Y, CONE, pen.stroke(now.ink(.2f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawCircle(CENTER, KNOB_Y, KNOB, pen.stroke(now.ink(.35f), 1f))
            val pointer = Math.toRadians(pointerAt(now.heard).toDouble()).toFloat()
            canvas.drawLine(CENTER, KNOB_Y, CENTER + 11f * cos(pointer), KNOB_Y + 11f * sin(pointer),
                    pen.stroke(now.ink(.7f), 1.6f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CONE_Y + 12f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 186f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
