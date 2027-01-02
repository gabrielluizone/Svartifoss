package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import android.util.SparseArray
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.floor
import kotlin.math.sin

/**
 * The scale of an old radio. It turns with the song under a needle that stands still, and the next
 * song is the next station on it.
 */
internal object TunerScene : Scene() {
    /** The scale is the rim of a wheel whose middle is below the screen. */
    private const val HUB_Y = 252f
    private const val OUTER = 214f
    private const val INNER = 151f

    /** How far the wheel turns in a second of the song, in radians, and how many seconds are seen of it. */
    private const val TURN = .0068f
    private const val SEEN = 92f

    private const val PRINT = 0xFFFFFAEE.toInt()

    /** The names of the stations stand on this circle, and are gone where the glass ends. */
    private const val NAMES = INNER + 7f
    private const val NAMES_END = .62f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Tuner(song, pen)

    private class Tuner(song: SceneSong, pen: ScenePen) : Prepared() {
        private val band = band(song, pen)
        private val rim = song.colors.m[80]
        private val needle = mix(song.colors.m[60], WHITE, .12f)
        private val light = pen.paint(song.scale, NEEDLE_ROOM * 2f, NEEDLE + NEEDLE_ROOM * 2f) {
            canvas.drawRoundRect(NEEDLE_ROOM - 1.3f, NEEDLE_ROOM, NEEDLE_ROOM + 1.3f, NEEDLE_ROOM + NEEDLE,
                    1.3f, 1.3f, soft(song.colors.m[60], 8f))
        }
        private val unlit = song.colors.m[40]

        private val here = song.title.uppercase()
        private val hereInk = fading(pen, WHITE, .75f)
        private val thereInk = fading(pen, song.colors.m[80], .95f)
        private var there = ""
        private var thereSaid = ""
        private val circle = Path().apply {
            addArc(CENTER - NAMES, HUB_Y - NAMES, CENTER + NAMES, HUB_Y + NAMES,
                    -90f - NAMES_END * DEGREES, 2f * NAMES_END * DEGREES)
        }
        private val times = SparseArray<String>()
        private val dialTimes = Lettering(song.type.time.face(TIMES.font), TIMES.size)
        private val stations = Lettering(song.type.title.face(STATIONS.font), STATIONS.size, STATIONS.tracking)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            pen.picture(band)
            val rest = if (now.isMessage) 0f else 1f - now.flow
            if (rest > 0f) {
                canvas.drawCircle(CENTER, HUB_Y, (OUTER + INNER) / 2f,
                        pen.stroke(faded(BLACK, .6f * rest), OUTER - INNER))
            }
            canvas.drawCircle(CENTER, HUB_Y, OUTER, pen.stroke(faded(rim, .55f), 1f))
            canvas.drawCircle(CENTER, HUB_Y, INNER, pen.stroke(faded(rim, .28f), 1f))

            // The dial stands at the start of the song while it does not follow it.
            val seconds = if (now.isMessage || !now.showHeard) 0f else now.positionMs / 1000f
            val end = if (now.isMessage || now.progress == null) Float.MAX_VALUE else now.durationMs / 1000f
            var mark = floor((seconds - SEEN) / STEP).toInt()
            while (mark * STEP < seconds + SEEN) {
                val at = mark * STEP
                if (now.isMessage || at >= 0f && at <= end) mark(pen, mark, at - seconds, now.isMessage)
                mark++
            }

            if (now.isMessage) {
                canvas.drawRoundRect(CENTER - 1.3f, NEEDLE_TOP, CENTER + 1.3f, NEEDLE_TOP + NEEDLE, 1.3f, 1.3f,
                        pen.fill(unlit))
                return
            }
            name(pen, here, -seconds, hereInk)
            if (now.nextTitle !== thereSaid) {
                thereSaid = now.nextTitle
                there = thereSaid.uppercase()
            }
            name(pen, there, end + 3f - seconds, thereInk)
            pen.picture(light, CENTER - NEEDLE_ROOM, NEEDLE_TOP - NEEDLE_ROOM, NEEDLE_ROOM * 2f,
                    NEEDLE + NEEDLE_ROOM * 2f)
            canvas.drawRoundRect(CENTER - 1.3f, NEEDLE_TOP, CENTER + 1.3f, NEEDLE_TOP + NEEDLE, 1.3f, 1.3f,
                    pen.fill(now.lit(needle)))
        }

        /** The [mark]th line of the scale, [away] seconds from the needle. */
        private fun mark(pen: ScenePen, mark: Int, away: Float, blank: Boolean) {
            val strength = 1f - smooth(52f, 88f, abs(away))
            if (strength <= 0f) return
            val across = sin(away * TURN)
            val up = -cos(away * TURN)
            val minute = mark % HALF_MINUTE == 0
            val ten = mark % TEN_SECONDS == 0
            val to = OUTER - if (minute) 17f else if (ten) 12f else 8.5f
            pen.canvas.drawLine(CENTER + (OUTER - 4f) * across, HUB_Y + (OUTER - 4f) * up,
                    CENTER + to * across, HUB_Y + to * up,
                    pen.stroke(faded(PRINT, strength * if (minute) 1f else if (ten) .8f else .55f),
                            if (minute) 1.6f else if (ten) 1.1f else .8f))
            if (!minute || blank) return
            // It gives way to the needle.
            val shown = .95f * strength * smooth(3f, 15f, abs(away))
            if (shown <= 0f) return
            val time = times[mark] ?: TrackTimeFormat.format((mark * STEP * 1000f).toLong()).also {
                if (times.size() > 40) times.clear()
                times.put(mark, it)
            }
            pen.canvas.save()
            pen.canvas.rotate(away * TURN * DEGREES, CENTER, HUB_Y)
            pen.text(time, CENTER, HUB_Y - OUTER + 33f, dialTimes, faded(PRINT, shown))
            pen.canvas.restore()
        }

        /** The name of a station that begins [away] seconds from the needle. */
        private fun name(pen: ScenePen, name: String, away: Float, ink: Shader) {
            val from = away * TURN
            if (name.isEmpty() || from > NAMES_END || from < -LONGEST) return
            pen.textAlong(name, circle, (from + NAMES_END) * NAMES, stations, ink)
        }
    }

    private const val DEGREES = 180f / PI.toFloat()

    /** Seconds between two lines, and how many lines are ten and thirty seconds. */
    private const val STEP = 2.5f
    private const val TEN_SECONDS = 4
    private const val HALF_MINUTE = 12

    private const val NEEDLE = 82f
    private const val NEEDLE_TOP = 30f
    private const val NEEDLE_ROOM = 13f

    /** After this much of a turn even a long name has passed. */
    private const val LONGEST = 6f

    private val TIMES = Lettering(SceneFont("saira", 600, width = 87.5f), 14f)
    private val STATIONS = Lettering(SceneFont("saira", 600, width = 87.5f), 12.5f, tracking = .7f)

    /** [color], which fades towards both sides of the screen. */
    private fun fading(pen: ScenePen, color: Int, strength: Float): Shader =
            BitmapShader(pen.dots(1f, SIZE, 1f) { x, _ ->
                faded(color, strength * (1f - smooth(56f, 89f, abs(x - CENTER))))
            }, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)

    /** The glass of the scale, lit from behind by the cover out of focus. */
    private fun band(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val light = song.cover?.soft(.041f) ?: SceneCover(lamps(song, pen))
        canvas.save()
        canvas.clipPath(Path().apply {
            fillType = Path.FillType.EVEN_ODD
            addCircle(CENTER, HUB_Y, OUTER, Path.Direction.CW)
            addCircle(CENTER, HUB_Y, INNER, Path.Direction.CW)
        })
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(light.shader(-22f, -56f, SIZE + 44f, SIZE + 44f)))
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 30f, 0f, 110f,
                intArrayOf(faded(BLACK, .34f), faded(BLACK, .5f), faded(BLACK, .8f)),
                floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)))
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(-1f, 0f, SIZE + 1f, 0f,
                intArrayOf(faded(BLACK, .94f), faded(BLACK, .12f), faded(BLACK, .12f), faded(BLACK, .94f)),
                floatArrayOf(0f, .3f, .7f, 1f), Shader.TileMode.CLAMP)))
        canvas.restore()
    }

    /** Without a cover there are two lamps behind the glass. */
    private fun lamps(song: SceneSong, pen: ScenePen): Bitmap = pen.dots(1f, 48f, 48f) { x, y ->
        fun lamp(at: Float): Float {
            val across = x / 48f - at
            val down = y / 48f - .42f
            return exp(-(across * across + down * down) / .045f)
        }
        mix(mix(song.colors.m[12], song.colors.m[50], lamp(.36f)), song.colors.s[50], .8f * lamp(.68f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 21f, size = 13f, color = faded(WHITE, .72f),
                    width = 2f * SceneMath.halfWidth(12f, 6f), top = 7f),
            SceneLine(SceneLine.Part.TITLE, y = 147f, size = 27f, color = WHITE,
                    width = 2f * SceneMath.halfWidth(147f, 13f), top = 112f, min = 15f),
            SceneLine(SceneLine.Part.ARTIST, y = 166f, size = 14.5f, color = now.colors.m[80], width = 180f, top = 151f),
            // The dial is drawn with both times, which is also what the length chosen gives.
            SceneLine(SceneLine.Part.TIME, if (now.countsUp == null || now.timeCount.withLength) {
                TrackTimeFormat.format(now.positionMs) + "  /  " + TrackTimeFormat.format(now.durationMs)
            } else now.time(drawnUp = true), y = 187f, size = 12.5f, color = faded(WHITE, .62f),
                    width = 2f * SceneMath.halfWidth(187f, 8f), top = 171f, marksPause = true))

    /** The rim of the wheel, which is slow. */
    override fun speed(now: SceneMoment): Float = if (now.playing) TURN * OUTER else 0f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        if (now.showProgress) {
            val seconds = if (now.isMessage) 0f else now.positionMs / 1000f
            val end = if (now.isMessage || now.progress == null) Float.MAX_VALUE else now.durationMs / 1000f
            var mark = floor((seconds - 90f) / 10f).toInt()
            while (mark * 10f < seconds + 90f) {
                val at = mark * 10f
                val minute = mark % 3 == 0
                mark++
                if (!now.isMessage && (at < 0f || at > end)) continue
                val across = sin((at - seconds) * TURN)
                val up = -cos((at - seconds) * TURN)
                val to = OUTER - if (minute) 16f else 9f
                canvas.drawLine(CENTER + (OUTER - 4f) * across, HUB_Y + (OUTER - 4f) * up, CENTER + to * across,
                        HUB_Y + to * up, pen.stroke(now.ink(if (minute) .7f else .4f), 1f))
            }
            canvas.drawRect(CENTER - .6f, 38f, CENTER + .6f, 72f, pen.fill(now.ink(.9f)))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 120f, Lettering(SceneFont(now.clockFamily, 300), 42f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 146f, Lettering(SceneFont(now.titleFamily, 500), 17f), now.titleInk, 180f,
                    min = 12f)
        }
    }
}
