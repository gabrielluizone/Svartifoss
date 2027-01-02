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
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Pressed flowers around a tall arch. The cover is in the arch, a sprig grows around it as the song
 * goes on, and five flowers in the cover's colours open on the way.
 */
internal object HerbariumScene : Scene() {
    private const val TOP = 32f
    private const val BOTTOM = 130f
    private const val WIDE = 74f
    private const val VINE = 9f
    private const val STEPS = 160
    private const val LEAF_EVERY = .035f
    private val BLOOMS = floatArrayOf(.1f, .28f, .5f, .72f, .9f)

    /** How far the vine reaches around the arch, in dp. */
    private val length: Float = 2f * (BOTTOM - TOP - WIDE / 2f) + PI.toFloat() * (WIDE / 2f + VINE)

    /** The arch [outset] dp wider all round. */
    fun arch(outset: Float): Path = Path().apply {
        val half = WIDE / 2f + outset
        val middle = TOP + WIDE / 2f
        moveTo(CENTER - half, BOTTOM + outset)
        lineTo(CENTER - half, middle)
        arcTo(RectF(CENTER - half, middle - half, CENTER + half, middle + half), 180f, 180f, false)
        lineTo(CENTER + half, BOTTOM + outset)
        close()
    }

    /**
     * The point [along] the way around the arch, [outset] dp outside it, from the foot on the left
     * over the top to the foot on the right, with the angle that points away from the arch there.
     */
    fun along(along: Float, outset: Float, into: FloatArray) {
        val half = WIDE / 2f + outset
        val middle = TOP + WIDE / 2f
        val side = BOTTOM - middle
        val curve = PI.toFloat() * half
        var d = along.coerceIn(0f, 1f) * (2f * side + curve)
        if (d < side) {
            into[0] = CENTER - half; into[1] = BOTTOM - d; into[2] = PI.toFloat()
            return
        }
        d -= side
        if (d < curve) {
            val angle = PI.toFloat() + d / half
            into[0] = CENTER + half * cos(angle); into[1] = middle + half * sin(angle); into[2] = angle
            return
        }
        d -= curve
        into[0] = CENTER + half; into[1] = middle + d; into[2] = 0f
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Herbarium(song, pen)

    private class Herbarium(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val own = song.coverShape == null
        private val outline = arch(0f)
        private val rim = arch(3f)
        private val cover = if (!own) null else stillCover(song, pen)
                .small(((BOTTOM - TOP) * song.scale).toInt().coerceAtLeast(1))
                .shader(CENTER - WIDE / 2f, TOP, WIDE, BOTTOM - TOP)
        private val window = if (own) null else CoverBox(song, pen, RectF(CENTER - 40f, 44f, CENTER + 40f, 124f), 0f)
        private val windowEdge = window?.edge(2f)
        private val shade = LinearGradient(0f, TOP, 0f, BOTTOM, faded(ScenePen.BLACK, 0f),
                faded(mix(song.colors.m[12], 0xFF28101E.toInt(), .5f), .35f), Shader.TileMode.CLAMP)
        private val gold = mix(0xFFE9CFA8.toInt(), song.colors.m[80], .25f)
        private val stem = mix(song.colors.m[60], 0xFF9FB68A.toInt(), .6f)
        private val leafColor = faded(mix(song.colors.m[50], 0xFF7F9A6C.toInt(), .65f), .9f)
        private val petals = intArrayOf(song.colors.m[80], song.colors.s[80], song.colors.t[80], song.colors.s[70],
                song.colors.m[70]).map { mix(it, 0xFFF6D8E0.toInt(), .4f) }.toIntArray()
        private val heart = mix(0xFFF4E3B8.toInt(), song.colors.t[90], .3f)
        private val vineX = FloatArray(STEPS + 1)
        private val vineY = FloatArray(STEPS + 1)
        private val vine = Path()
        private val leaf = Path().apply {
            moveTo(0f, 0f)
            quadTo(3.5f, -2.7f, 7f, 0f)
            quadTo(3.5f, 2.7f, 0f, 0f)
            close()
        }
        private val petal = RectF(-2.4f, -8f, 2.4f, 0f)
        private val at = FloatArray(3)

        init {
            for (step in 0..STEPS) {
                val u = step / STEPS.toFloat()
                along(u, VINE, at)
                val wobble = 1.6f * sin(u * 46f)
                vineX[step] = at[0] + cos(at[2]) * wobble
                vineY[step] = at[1] + sin(at[2]) * wobble
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val heard = if (now.isMessage) 0f else now.heard.coerceIn(.004f, 1f)
            val sway = now.seconds * 1.4f
            // The vine is how far the song is, and stays when the extras are off.
            vine.rewind()
            val last = (STEPS * heard).toInt().coerceAtLeast(1)
            for (step in 0..last) if (step == 0) vine.moveTo(vineX[0], vineY[0]) else vine.lineTo(vineX[step], vineY[step])
            canvas.drawPath(vine, pen.stroke(now.lit(stem), 1.2f, round = true))
            if (now.details) {
                var u = .03f
                var index = 0
                while (u < heard) {
                    along(u, VINE, at)
                    val tangent = at[2] + PI.toFloat() / 2f
                    val side = if (index % 2 == 0) -1f else 1f
                    canvas.save()
                    canvas.translate(at[0], at[1])
                    canvas.rotate(Math.toDegrees((tangent + side * .9f + sin(sway + index) * .12f).toDouble()).toFloat())
                    canvas.drawPath(leaf, pen.fill(leafColor))
                    canvas.restore()
                    u += LEAF_EVERY
                    index++
                }
                for (bloom in BLOOMS.indices) {
                    val open = smooth(BLOOMS[bloom] - .02f, BLOOMS[bloom] + .05f, heard)
                    if (open <= 0f) continue
                    along(BLOOMS[bloom], VINE + 2f, at)
                    flower(pen, at[0] + cos(at[2]) * 3f, at[1] + sin(at[2]) * 3f, open, petals[bloom], bloom + sway * .1f)
                }
            }
            if (cover != null) {
                canvas.drawPath(outline, pen.shade(cover))
                if (now.details) canvas.drawPath(outline, pen.shade(shade))
                canvas.drawPath(outline, pen.stroke(faded(gold, .75f), 1.2f))
                canvas.drawPath(rim, pen.stroke(faded(gold, .25f), .7f))
            } else if (window != null && windowEdge != null) {
                window.draw(pen, now)
                canvas.drawPath(windowEdge, pen.stroke(faded(gold, .7f), 1.2f))
            }
            if (!now.isMessage) pen.pausedMark(CENTER, 86f, 15f, shown = 1f - now.flow)
        }

        private fun flower(pen: ScenePen, x: Float, y: Float, open: Float, color: Int, turn: Float) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(x, y)
            canvas.scale(open, open)
            canvas.rotate(Math.toDegrees(turn.toDouble()).toFloat())
            for (one in 0 until 5) {
                canvas.drawOval(petal, pen.fill(color))
                canvas.rotate(72f)
            }
            canvas.drawCircle(0f, 0f, 1.8f, pen.fill(heart))
            canvas.restore()
        }
    }

    /** Plum paper with fibres in it. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 80f, RADIUS * 1.2f,
                intArrayOf(mix(song.colors.m[20], 0xFF3A2232.toInt(), .6f), mix(song.colors.m[6], 0xFF150B12.toInt(), .7f)),
                null, Shader.TileMode.CLAMP)))
        grain(900, 11, faded(0xFFFFE6F0.toInt(), .05f), faded(ScenePen.BLACK, .12f), .9f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 21f, size = 12f, color = faded(0xFFFAE8EE.toInt(), .75f),
                    width = SceneMath.lineWidth(21f, 12f, 6f), top = 9f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 18f, color = 0xFFF8E9EE.toInt(),
                    width = SceneMath.lineWidth(172f, 18f, 16f), top = 157f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 189f, size = 11.5f, color = mix(now.colors.m[80], 0xFFF2C9D4.toInt(), .5f),
                    width = SceneMath.lineWidth(189f, 11.5f, 14f), top = 176f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 204f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(204f, 10f, 8f), top = 193f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 6f
        else -> now.pace(length)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawPath(arch(VINE), pen.stroke(now.ink(.14f), 1f))
        if (now.showProgress && !now.isMessage) {
            val at = FloatArray(3)
            val line = Path()
            val heard = now.heard.coerceIn(.01f, 1f)
            for (step in 0..90) {
                along(step / 90f * heard, VINE, at)
                if (step == 0) line.moveTo(at[0], at[1]) else line.lineTo(at[0], at[1])
            }
            canvas.drawPath(line, pen.stroke(now.ink(.6f), 1.4f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 98f, Lettering(SceneFont(now.clockFamily), 34f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 176f, Lettering(SceneFont(now.titleFamily), 14f), now.titleInk, 150f, min = 12f)
        }
    }
}
