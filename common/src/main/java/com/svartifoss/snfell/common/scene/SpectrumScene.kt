package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.pow

/**
 * The spectrum analyzer of a hi-fi, with the cover behind its glass: the bars are the only windows
 * to it, so the music lets more or less of it be seen. Each bar has a cap that is thrown up and
 * falls back. The bars the song has passed show the cover in full light, the others in the dark.
 *
 * The watch does not hear the music. Each song moves the bars in a way of its own, at a tempo of its
 * own, the low ones on the beat and the high ones in between.
 */
internal object SpectrumScene : Scene() {
    const val BARS = 13
    private const val BAR = 10.4f
    private const val GAP = 2.8f
    private const val SEGMENTS = 19
    private const val PITCH = 4.5f
    private const val SEGMENT = 3.3f
    private const val TALL = SEGMENTS * PITCH
    private const val WIDE = BARS * BAR + (BARS - 1) * GAP
    private const val LEFT = CENTER - WIDE / 2f
    private const val TOP = 48f
    private const val FLOOR = TOP + TALL
    private const val MIRROR = .3f

    /** What a bar shows of itself when nothing sounds. */
    private const val QUIET = 1f / SEGMENTS

    /** How fast a cap falls, in heights of the field a second for each second. */
    private const val PULL = 1.15f

    /** Where the song is in the field when [heard] of it is. */
    fun playedTo(heard: Float): Float = LEFT + WIDE * heard.coerceIn(0f, 1f)

    /** How high bar [bar] of the song with this [seed] stands after [seconds], from 0 to 1. */
    fun levelAt(seed: Int, bar: Int, seconds: Float, tempo: Float): Float {
        val eighths = seconds * tempo / 30f
        val step = floor(eighths).toInt()
        val part = eighths - step
        val high = bar / (BARS - 1f)
        val fall = lerp(.95f, 1.9f, high)
        fun hit(at: Int): Float {
            // Low tones on the beat, the snare's on the second and the fourth, high ones anywhere.
            val beat = Math.floorMod(at, 8)
            val low = if (beat % 2 == 0) 1f else .5f
            val middle = if (beat == 2 || beat == 6) 1f else .58f
            val own = if (high < .5f) lerp(low, middle, high * 2f) else lerp(middle, .8f, high * 2f - 1f)
            return own * (.5f + .5f * scatter(seed + bar * 977 + at * 31))
        }
        val rising = smooth(0f, .16f, part)
        val level = maxOf(hit(step) * rising * exp(-part * fall), hit(step - 1) * exp(-(part + 1f) * fall))
        // A meter shows loudness, which rises much faster than the sound does.
        return (level * lerp(1f, .8f, high)).coerceIn(0f, 1f).pow(.58f)
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Spectrum(song, pen)

    private class Spectrum(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val lit = field(song, pen)
        private val unlit = pen.paint(song.scale, WIDE, TALL) {
            eachSegment { x, y -> canvas.drawRoundRect(x, y, x + BAR, y + SEGMENT, .9f, .9f,
                    fill(faded(song.colors.m[80], .09f))) }
        }
        private val cap = mix(song.colors.m[90], WHITE, .45f)
        private val line = song.colors.m[80]
        private val seed = SongRandom.seedOf(song.title, song.artist)
        private val tempo = tempoOf(song, 92f, 128f)
        private val levels = FloatArray(BARS)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            pen.picture(unlit, LEFT, TOP, WIDE, TALL)
            val end = if (now.isMessage) LEFT else playedTo(now.heard)
            for (bar in 0 until BARS) {
                val sound = if (now.isMessage) 0f else levelAt(seed, bar, now.seconds, tempo) * now.flow
                levels[bar] = SceneMath.lerp(QUIET, 1f, sound)
            }
            for (bar in 0 until BARS) {
                val x = LEFT + bar * (BAR + GAP)
                val high = Math.round(levels[bar] * SEGMENTS) * PITCH
                val split = end.coerceIn(x, x + BAR)
                show(pen, x, split, high, 1f)
                show(pen, split, x + BAR, high, .3f)
            }
            if (now.details) {
                for (bar in 0 until BARS) {
                    val x = LEFT + bar * (BAR + GAP)
                    val y = FLOOR - maxOf(peakOf(bar, now), levels[bar]) * TALL - PITCH
                    val played = x + BAR / 2f <= end
                    canvas.drawRoundRect(x, y, x + BAR, y + 2f, .9f, .9f, pen.fill(faded(cap, if (played) 1f else .5f)))
                }
                canvas.save()
                canvas.clipRect(0f, FLOOR + 2f, SIZE, SIZE)
                canvas.translate(0f, FLOOR + 2f)
                canvas.scale(1f, -MIRROR)
                canvas.translate(0f, -FLOOR)
                for (bar in 0 until BARS) {
                    val x = LEFT + bar * (BAR + GAP)
                    show(pen, x, x + BAR, levels[bar] * TALL, if (x + BAR / 2f <= end) .34f else .1f)
                }
                canvas.restore()
            }
            if (now.isMessage || !now.showHeard) return
            val line = now.lit(line)
            canvas.drawLine(LEFT, FLOOR + .6f, LEFT + WIDE, FLOOR + .6f,
                    pen.stroke(faded(line, .25f), .9f, round = true))
            canvas.drawLine(LEFT, FLOOR + .6f, end, FLOOR + .6f, pen.stroke(line, 1.3f, round = true))
            if (now.details) pen.glow(end, FLOOR + .6f, 8f, line, .7f)
            canvas.drawCircle(end, FLOOR + .6f, 2.1f, pen.fill(cap))
        }

        /** The cover through a bar that is [high], between [from] and [to]. */
        private fun show(pen: ScenePen, from: Float, to: Float, high: Float, alpha: Float) {
            if (to - from < .05f) return
            val canvas = pen.canvas
            canvas.save()
            canvas.clipRect(from, FLOOR - high, to, FLOOR)
            pen.picture(lit, LEFT, TOP, WIDE, TALL, alpha)
            canvas.restore()
        }

        /** Where the cap of a bar is: the highest throw of the last second that has not yet fallen below another. */
        private fun peakOf(bar: Int, now: SceneMoment): Float {
            if (now.isMessage) return QUIET
            var peak = 0f
            for (back in 0..PAST) {
                val ago = back * .07f
                peak = maxOf(peak, levelAt(seed, bar, now.seconds - ago, tempo) - PULL * ago * ago)
            }
            return lerp(QUIET, 1f, peak * now.flow)
        }
    }

    private const val PAST = 12

    private inline fun eachSegment(draw: (x: Float, y: Float) -> Unit) {
        for (bar in 0 until BARS) {
            for (segment in 0 until SEGMENTS) draw(bar * (BAR + GAP), segment * PITCH + PITCH - SEGMENT)
        }
    }

    /** The cover cut into the segments of the field, lit from behind as much as it needs. */
    private fun field(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, WIDE, TALL) {
        val cover = stillCover(song, pen)
        val behind = cover.shader(0f, 0f, WIDE, TALL)
        val points = cover.colors(12)
        val light = points.map(::lightOf).average().toFloat()
        val lamp = LinearGradient(0f, 0f, 0f, TALL, song.colors.m[80], song.colors.m[60], Shader.TileMode.CLAMP)
        val help = lerp(.62f, .14f, smooth(.12f, .55f, light))
        eachSegment { x, y ->
            canvas.drawRoundRect(x, y, x + BAR, y + SEGMENT, .9f, .9f, shade(behind))
            canvas.drawRoundRect(x, y, x + BAR, y + SEGMENT, .9f, .9f, shade(lamp, help))
        }
    }

    /** The smoked glass of the front panel, with its lines and a light along the floor. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                intArrayOf(mix(0xFF15171C.toInt(), song.colors.m[20], .4f),
                        mix(0xFF08090C.toInt(), song.colors.m[8], .4f),
                        mix(0xFF0B0C10.toInt(), song.colors.m[14], .4f)),
                        floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)))
        for (row in 0..SEGMENTS step 4) {
            val y = FLOOR - row * PITCH + .6f
            val half = SceneMath.halfWidth(y, 7f)
            canvas.drawLine(CENTER - half, y, CENTER + half, y,
                    stroke(faded(song.colors.m[80], if (row == 0) .2f else .08f), .6f))
        }
        glow(CENTER, FLOOR + 6f, 104f, song.colors.m[60], .2f)
        canvas.drawPath(polygon(0f, 0f, 118f, 0f, 40f, SIZE, 0f, SIZE),
                shade(LinearGradient(0f, 0f, SIZE * .5f, SIZE * .6f,
                faded(WHITE, .06f), faded(WHITE, 0f), Shader.TileMode.CLAMP)))
        canvas.drawRect(0f, FLOOR + 27f, SIZE, SIZE, fill(faded(BLACK, .18f)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 31f, size = 13f, color = faded(WHITE, .8f),
                    width = SceneMath.lineWidth(31f, 13f, 12f), top = 17f, marksPause = true),
            SceneLine(SceneLine.Part.TITLE, y = 174f, size = 17f, color = WHITE,
                    width = SceneMath.lineWidth(174f, 17f, 16f), top = 159f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 189f, size = 12f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(189f, 12f, 16f), top = 178f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10.5f,
                    color = faded(WHITE, .62f), width = SceneMath.lineWidth(203f, 10.5f, 12f), top = 192f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> 11f
        else -> now.pace(WIDE)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val seed = SongRandom.seedOf(now.title, now.artist)
        val end = if (now.isMessage || !now.showProgress) LEFT else playedTo(now.heard)
        for (bar in 0 until BARS) {
            val x = LEFT + bar * (BAR + GAP)
            val high = PITCH + 26f * levelAt(seed, bar, 1.9f, 110f)
            canvas.drawRoundRect(x + 1f, 142f - high, x + BAR - 1f, 142f, 2f, 2f,
                    pen.stroke(now.ink(if (x + BAR / 2f <= end) .7f else .2f), 1f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 96f, Lettering(SceneFont(now.clockFamily, 400), 42f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 170f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 148f,
                    min = 12f)
        }
    }
}
