package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.abs
import kotlin.math.sin

/**
 * A concert in an arena, and a collector's photocard. The cover is the card, with a white border and
 * a holographic shine that passes over it, the crowd below waves light sticks in the cover's colour
 * to the beat, and a bar with a heart fills as the song goes on.
 */
internal object PhotocardScene : Scene() {
    private const val CARD_Y = 82f
    private const val CARD_WIDE = 74f
    private const val CARD_TALL = 98f
    private const val BORDER = 4f
    private const val TILT = -3f
    private const val BAR_Y = 140f
    private const val STICKS = 46
    private const val SPARKLES = 5

    private val barLeft = CENTER - 46f
    private val barRight = CENTER + 46f

    /** The colour of the light sticks: the cover's own, made bright. */
    fun stickOf(colors: SceneColors): Int = mix(colors.m[70], WHITE, .15f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Photocard(song, pen)

    private class Photocard(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val card = RectF(CENTER - CARD_WIDE / 2f, CARD_Y - CARD_TALL / 2f, CENTER + CARD_WIDE / 2f, CARD_Y + CARD_TALL / 2f)
        private val cover = CoverBox(song, pen, RectF(card).apply { inset(BORDER, BORDER) }, 3f)
        private val tilted = cover.own
        private val edge = cover.edge(0f)
        private val tempo = tempoOf(song, 100f, 126f)
        private val stick = stickOf(song.colors)
        private val pink = mix(0xFFFF6FA8.toInt(), song.colors.s[65], .35f)
        private val holo = LinearGradient(-40f, -40f, 40f, 40f,
                intArrayOf(faded(WHITE, 0f), faded(song.colors.t[85], .35f), faded(WHITE, .45f), faded(song.colors.s[85], .35f), faded(WHITE, 0f)),
                floatArrayOf(.3f, .42f, .5f, .58f, .7f), Shader.TileMode.CLAMP)
        private val band = LinearGradient(0f, 144f, 0f, 216f, intArrayOf(faded(0xFF0C0814.toInt(), 0f), faded(0xFF0C0814.toInt(), .82f),
                faded(0xFF0C0814.toInt(), .82f)), floatArrayOf(0f, .25f, 1f), Shader.TileMode.CLAMP)
        private val stickX = FloatArray(STICKS)
        private val stickY = FloatArray(STICKS)
        private val stickPhase = FloatArray(STICKS)
        private val sparkleX = FloatArray(SPARKLES)
        private val sparkleY = FloatArray(SPARKLES)
        private val sparkle = Path()
        private val heart = Path()

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 71)
            for (one in 0 until STICKS) {
                stickY[one] = 150f + random.next() * 70f
                val half = SceneMath.halfWidth(stickY[one].coerceAtMost(SIZE - 4f), 2f)
                stickX[one] = CENTER + (random.next() * 2f - 1f) * half
                stickPhase[one] = random.next() * 6.3f
            }
            for (one in 0 until SPARKLES) {
                sparkleX[one] = card.left + random.next() * card.width()
                sparkleY[one] = card.top + random.next() * card.height()
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val beat = if (now.details) beatOf(now, tempo, decay = 4f) else 0f
            if (now.details) {
                for (one in 0 until STICKS) {
                    val wave = sin(now.seconds * tempo / 60f * Math.PI.toFloat() + stickPhase[one]) * 3f
                    val x = stickX[one] + wave
                    val y = stickY[one]
                    canvas.drawLine(x, y, x - wave * .4f, y + 6f, pen.stroke(faded(stick, .35f + .3f * beat), 1.8f, round = true))
                    canvas.drawCircle(x, y, 1.5f, pen.fill(faded(mix(stick, WHITE, .4f), .6f + .3f * beat)))
                }
                canvas.drawRect(0f, 144f, SIZE, SIZE, pen.shade(band))
            }
            canvas.save()
            if (tilted) canvas.rotate(TILT, CENTER, CARD_Y)
            if (tilted) {
                if (now.details) canvas.drawRoundRect(card.left + 1.5f, card.top + 2.5f, card.right + 1.5f, card.bottom + 2.5f,
                        6f, 6f, pen.fill(faded(BLACK, .4f)))
                canvas.drawRoundRect(card, 6f, 6f, pen.fill(0xFFFAF7F2.toInt()))
            }
            cover.draw(pen, now)
            if (now.details) {
                canvas.save()
                canvas.clipPath(edge)
                val pass = if (now.decorated) (now.seconds * .25f) % 1f else .5f
                canvas.translate(lerp(card.left - 40f, card.right + 40f, pass), lerp(card.top - 30f, card.bottom + 30f, pass))
                canvas.drawRect(-60f, -60f, 60f, 60f, pen.shade(holo))
                canvas.restore()
                for (one in 0 until SPARKLES) {
                    val shine = abs(sin(now.seconds * 1.7f + one * 1.3f))
                    canvas.drawPath(sparklePath(sparkle, sparkleX[one], sparkleY[one], 2f + 2f * shine),
                            pen.fill(faded(WHITE, .25f + .6f * shine)))
                }
            }
            canvas.restore()
            if (!now.isMessage) {
                if (now.showHeard) {
                    val end = lerp(barLeft, barRight, now.heard.coerceIn(0f, 1f))
                    canvas.drawLine(barLeft, BAR_Y, barRight, BAR_Y, pen.stroke(faded(WHITE, .22f), 5f, round = true))
                    canvas.drawLine(barLeft, BAR_Y, end, BAR_Y, pen.stroke(now.lit(pink), 5f, round = true))
                    val size = 4.6f * (1f + .2f * beat)
                    heart.rewind()
                    heart.moveTo(end, BAR_Y + size * .9f)
                    heart.cubicTo(end - size * 1.6f, BAR_Y - size * .1f, end - size * .7f, BAR_Y - size * 1.3f, end, BAR_Y - size * .4f)
                    heart.cubicTo(end + size * .7f, BAR_Y - size * 1.3f, end + size * 1.6f, BAR_Y - size * .1f, end, BAR_Y + size * .9f)
                    heart.close()
                    canvas.drawPath(heart, pen.fill(WHITE))
                }
                pen.pausedMark(CENTER, CARD_Y, 14f, shown = 1f - now.flow)
            }
        }
    }

    /** The dark arena with stage lights in the cover's colours over it. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                mix(0xFF1A1030.toInt(), song.colors.t[16], .3f), mix(0xFF07050C.toInt(), song.colors.m[5], .2f), Shader.TileMode.CLAMP)))
        glow(40f, 20f, 110f, song.colors.s[60], .22f)
        glow(SIZE - 40f, 20f, 110f, song.colors.t[60], .22f)
        glow(CENTER, CARD_Y, 80f, song.colors.m[70], .15f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 11f, color = faded(WHITE, .8f),
                    width = SceneMath.lineWidth(22f, 11f, 12f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 16f, color = WHITE,
                    width = SceneMath.lineWidth(172f, 16f, 16f), top = 157f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 188f, size = 11f, color = mix(stickOf(now.colors), WHITE, .45f),
                    width = SceneMath.lineWidth(188f, 11f, 16f), top = 176f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(203f, 10f, 16f), top = 192f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 40f
        else -> now.pace(barRight - barLeft)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawRoundRect(CENTER - CARD_WIDE / 2f, CARD_Y - CARD_TALL / 2f, CENTER + CARD_WIDE / 2f, CARD_Y + CARD_TALL / 2f,
                6f, 6f, pen.stroke(now.ink(.16f), 1f))
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(barLeft, barRight, BAR_Y, now.heard, now.ink(.5f), 2f)
        }
        now.clock?.let {
            pen.clock(it, CENTER, CARD_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 172f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 150f, min = 12f)
        }
    }
}
