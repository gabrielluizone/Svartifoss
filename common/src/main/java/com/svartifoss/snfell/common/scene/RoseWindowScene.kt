package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * A gothic rose window. The cover is the glass in the middle, the petals around it take the cover's
 * three colours, and light comes through one more petal for each twelfth of the song.
 */
internal object RoseWindowScene : Scene() {
    private const val WINDOW_Y = 96f
    private const val WINDOW = 70f
    private const val PETAL_IN = 46f
    private const val PETAL_OUT = 68f
    private const val PETAL_HALF = .2f
    private const val ROUNDEL = 36f
    private const val ROUNDEL_SIZE = 8.5f
    private const val OCULUS = 24f
    const val PETALS = 12

    /** How many petals are lit at [heard], with a part of the last one. */
    fun litAt(heard: Float): Float = heard.coerceIn(0f, 1f) * PETALS

    private fun angleOf(petal: Int) = -PI.toFloat() / 2f + (petal + .5f) * 2f * PI.toFloat() / PETALS

    private fun x(radius: Float, angle: Float) = CENTER + radius * cos(angle)
    private fun y(radius: Float, angle: Float) = WINDOW_Y + radius * sin(angle)

    /** The pointed petals, made once. */
    private val petals: List<Path> by lazy { List(PETALS) { petal ->
        val a = angleOf(petal)
        val w = PETAL_HALF
        Path().apply {
            moveTo(x(PETAL_IN, a - w), y(PETAL_IN, a - w))
            quadTo(x(PETAL_OUT * .93f, a - w * 1.05f), y(PETAL_OUT * .93f, a - w * 1.05f), x(PETAL_OUT, a), y(PETAL_OUT, a))
            quadTo(x(PETAL_OUT * .93f, a + w * 1.05f), y(PETAL_OUT * .93f, a + w * 1.05f), x(PETAL_IN, a + w), y(PETAL_IN, a + w))
            arcTo(CENTER - PETAL_IN, WINDOW_Y - PETAL_IN, CENTER + PETAL_IN, WINDOW_Y + PETAL_IN,
                    (a + w) * 180f / PI.toFloat(), -2f * w * 180f / PI.toFloat(), false)
            close()
        }
    } }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = RoseWindow(song, pen)

    private class RoseWindow(song: SceneSong, pen: ScenePen) : Prepared() {
        private val tones = arrayOf(song.colors.m, song.colors.s, song.colors.t)
        private val stone = stone(song, pen)
        private val glass = glass(song, pen, tones)
        private val lead = lead(song, pen)
        private val oculus = CoverDisc(OCULUS, song.coverShape)
        private val cover = stillCover(song, pen)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(stone)
            pen.picture(glass, CENTER - WINDOW - 4f, WINDOW_Y - WINDOW - 4f, 2f * (WINDOW + 4f), 2f * (WINDOW + 4f))
            val lit = if (now.isMessage) 0f else litAt(now.heard)
            for (petal in 0 until PETALS) {
                val on = (lit - petal).coerceIn(0f, 1f)
                if (on <= 0f) break
                val tone = tones[petal % 3]
                val a = angleOf(petal)
                canvas.drawPath(petals[petal], pen.fill(mix(tone[20], now.lit(tone[60]), on)))
                val shimmer = if (now.decorated && now.details) .12f * sin(now.seconds * 1.6f + petal * 1.3f) else 0f
                canvas.save()
                canvas.clipPath(petals[petal])
                pen.glow(x(57f, a), y(57f, a), 22f, now.lit(tone[90]), (.45f + shimmer) * on)
                canvas.restore()
            }
            if (!now.isMessage) oculus.draw(pen, cover, CENTER, WINDOW_Y, heard = now.moonHeard)
            if (now.decorated && now.details) pen.glow(CENTER - 8f, WINDOW_Y - 10f, 30f, WHITE, .12f + .06f * sin(now.seconds * 1.6f) * now.flow)
            pen.picture(lead)
            if (!now.isMessage) pen.pausedMark(CENTER, WINDOW_Y, 15f, shown = 1f - now.flow)
        }
    }

    /** The stone around the window: its ground, which the person can switch off. */
    private fun stone(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, WINDOW_Y, RADIUS * 1.1f,
                intArrayOf(0xFF3B3630.toInt(), 0xFF14120F.toInt()), null, Shader.TileMode.CLAMP)))
        val random = SongRandom(7)
        repeat(260) {
            val x = random.next() * SIZE
            val y = random.next() * SIZE
            canvas.drawRect(x, y, x + 1.2f, y + 1.2f, fill(faded(WHITE, random.next() * .05f)))
        }
    }

    /** The dark behind the window and the glass where no light comes yet, kept without the stone. */
    private fun glass(song: SceneSong, pen: ScenePen, tones: Array<SceneTones>): Bitmap =
            pen.paint(song.scale, 2f * (WINDOW + 4f), 2f * (WINDOW + 4f)) {
        canvas.translate(WINDOW + 4f - CENTER, WINDOW + 4f - WINDOW_Y)
        canvas.drawCircle(CENTER, WINDOW_Y, WINDOW + 2f, fill(0xFF0A0A0A.toInt()))
        for (petal in 0 until PETALS) {
            canvas.drawPath(petals[petal], fill(tones[petal % 3][20]))
            val a = angleOf(petal) + PI.toFloat() / PETALS
            val roundel = tones[(petal + 1) % 3]
            canvas.drawCircle(x(ROUNDEL, a), y(ROUNDEL, a), ROUNDEL_SIZE, fill(mix(roundel[30], roundel[70], .45f)))
        }
    }

    /** The lead between the panes and the stone ring, which lie over the light. */
    private fun lead(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val leading = 0xFF0B0B0B.toInt()
        for (petal in 0 until PETALS) {
            canvas.drawPath(petals[petal], stroke(leading, 2f, round = true))
            val a = angleOf(petal) + PI.toFloat() / PETALS
            canvas.drawCircle(x(ROUNDEL, a), y(ROUNDEL, a), ROUNDEL_SIZE, stroke(leading, 1.8f))
        }
        canvas.drawCircle(CENTER, WINDOW_Y, PETAL_IN + 4f, stroke(leading, 2.4f))
        canvas.drawCircle(CENTER, WINDOW_Y, OCULUS, stroke(leading, 2.6f))
        canvas.drawCircle(CENTER, WINDOW_Y, WINDOW + 3f, stroke(0xFF57504A.toInt(), 3f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 11f, color = faded(0xFFFFF0DC.toInt(), .75f),
                    width = SceneMath.lineWidth(19f, 11f, 6f), top = 7f),
            SceneLine(SceneLine.Part.TITLE, y = 187f, size = 15f, color = 0xFFF6EADB.toInt(),
                    width = SceneMath.lineWidth(187f, 15f, 14f), top = 172f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 202f, size = 10.5f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(202f, 10.5f, 12f), top = 188f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> 6f
        else -> now.pace(PETALS * 2f * PETAL_HALF * PETAL_OUT)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val lit = if (now.showProgress && !now.isMessage) litAt(now.heard).toInt() else 0
        for (petal in 0 until PETALS) {
            canvas.drawPath(petals[petal], pen.stroke(now.ink(if (petal < lit) .6f else .22f), if (petal < lit) 1.2f else .9f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, WINDOW_Y + 8f, Lettering(SceneFont(now.clockFamily), 20f), now.ink(.88f), room = 74f)
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 190f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
