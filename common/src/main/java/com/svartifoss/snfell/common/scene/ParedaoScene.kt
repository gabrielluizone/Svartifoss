package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * A wall of sound at a street party. Six speaker cabinets stand in two rows, their rings of light
 * flash in the cover's three colours to the rhythm of the song, and the cover is the speaker in the
 * middle of the lower row. A meter of lights under them fills as the song goes on.
 */
internal object ParedaoScene : Scene() {
    private const val WIDE = 54f
    private const val TALL = 46f
    private const val TOP_ROW = 66f
    private const val LOW_ROW = 113f
    private const val CONE = 17f
    private const val COVER = 20f
    const val SEGMENTS = 22
    private const val METER_Y = 151f
    private const val ALONE = 44f
    private const val ALONE_Y = 88f

    /** The rhythm of the beat: which sixteenths are hit, the way the drums of this music go. */
    private val PATTERN = booleanArrayOf(true, false, false, true, false, false, true, false,
            true, false, false, true, false, true, false, false)

    private val ROWS = floatArrayOf(TOP_ROW, LOW_ROW)
    private val COLUMNS = floatArrayOf(CENTER - WIDE - 2f, CENTER, CENTER + WIDE + 2f)
    private val outline = RectF()

    private val meterLeft = CENTER - SceneMath.halfWidth(METER_Y, 24f)
    private val meterRight = CENTER + SceneMath.halfWidth(METER_Y, 24f)

    /** How many lights of the meter are on when [heard] of the song is. */
    fun litAt(heard: Float): Int = (heard.coerceIn(0f, 1f) * SEGMENTS + .001f).toInt().coerceAtMost(SEGMENTS)

    /** The colour of light [index] of the meter: from the cover's first colour to its third. */
    fun meterColor(colors: SceneColors, index: Int): Int {
        val along = index / (SEGMENTS - 1f)
        return if (along < .5f) mix(colors.m[65], colors.s[65], along * 2f)
        else mix(colors.s[65], colors.t[65], along * 2f - 1f)
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Paredao(song, pen)

    private class Paredao(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val alone = CoverDisc(ALONE, song.coverShape)
        private val tempo = tempoOf(song, 125f, 135f)
        private val lights = intArrayOf(song.colors.m[65], song.colors.s[65], song.colors.t[65])
        private val meter = IntArray(SEGMENTS) { meterColor(song.colors, it) }
        private val cone = RadialGradient(0f, -3f, CONE, intArrayOf(0xFF3A3A3E.toInt(), 0xFF0B0B0D.toInt()), null, Shader.TileMode.CLAMP)
        private val segment = RectF()
        private val centersX = COLUMNS

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            if (!now.ground && !now.details) {
                // With neither the wall nor its lights, the cover stands by itself over the meter.
                alone.draw(pen, cover, CENTER, ALONE_Y, heard = now.moonHeard)
                drawMeter(pen, now)
                if (!now.isMessage) pen.pausedMark(CENTER, ALONE_Y, 14f, shown = 1f - now.flow)
                return
            }
            val moving = now.details && now.decorated && now.flow > 0f
            val step = if (moving) stepOf(now, tempo * 2f) else 0
            val beat = if (now.details) beatOf(now, tempo * 2f, PATTERN, decay = 4f) else 0f
            for (row in 0..1) {
                val y = if (row == 0) TOP_ROW else LOW_ROW
                for (column in 0..2) {
                    val x = centersX[column]
                    val index = row * 3 + column
                    val light = lights[(index + step / 4) % lights.size]
                    val middle = row == 1 && column == 1
                    val radius = if (middle) COVER else CONE
                    if (now.details) {
                        val on = .25f + .75f * beat * if ((index + step) % 3 == 0 || middle) 1f else .55f
                        pen.glow(x, y, radius + 9f, light, .4f * on)
                        canvas.drawCircle(x, y, radius + 3f, pen.stroke(faded(light, .3f + .7f * on), 2.2f))
                    }
                    if (middle) {
                        canvas.save()
                        canvas.scale(1f + .05f * beat, 1f + .05f * beat, x, y)
                        disc.draw(pen, cover, x, y, heard = now.moonHeard)
                        canvas.restore()
                    } else if (now.details) {
                        canvas.save()
                        canvas.translate(x, y)
                        canvas.scale(1f + .06f * beat, 1f + .06f * beat)
                        canvas.drawCircle(0f, 0f, CONE, pen.shade(cone))
                        canvas.drawCircle(0f, 0f, 5f, pen.fill(0xFF1C1C20.toInt()))
                        canvas.drawCircle(-1.2f, -1.4f, 1.6f, pen.fill(faded(WHITE, .25f)))
                        canvas.restore()
                    }
                }
            }
            drawMeter(pen, now)
            if (!now.isMessage) pen.pausedMark(CENTER, LOW_ROW, 12f, shown = 1f - now.flow)
        }

        private fun drawMeter(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val lit = if (now.isMessage) 0 else litAt(now.heard)
            val gap = 1.2f
            val width = (meterRight - meterLeft - gap * (SEGMENTS - 1)) / SEGMENTS
            for (index in 0 until SEGMENTS) {
                val left = meterLeft + index * (width + gap)
                segment.set(left, METER_Y - 3f, left + width, METER_Y + 3f)
                val on = index < lit
                canvas.drawRoundRect(segment, 1f, 1f, pen.fill(if (on) meter[index] else faded(meter[index], .16f)))
            }
        }
    }

    /** A dark street at night and the six cabinets, in black wood with a lip of the cover's colour. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                mix(0xFF120C1C.toInt(), song.colors.t[10], .3f), mix(0xFF050407.toInt(), song.colors.m[4], .2f), Shader.TileMode.CLAMP)))
        val box = RectF()
        val trim = faded(mix(song.colors.m[60], WHITE, .1f), .5f)
        for (y in ROWS) {
            for (x in COLUMNS) {
                box.set(x - WIDE / 2f, y - TALL / 2f, x + WIDE / 2f, y + TALL / 2f)
                canvas.drawRoundRect(box, 3f, 3f, fill(0xFF141416.toInt()))
                canvas.drawRoundRect(box, 3f, 3f, stroke(trim, .8f))
                for (corner in 0..3) {
                    val cx = if (corner % 2 == 0) box.left + 4f else box.right - 4f
                    val cy = if (corner < 2) box.top + 4f else box.bottom - 4f
                    canvas.drawCircle(cx, cy, .9f, fill(faded(WHITE, .3f)))
                }
            }
        }
        grain(500, 17, faded(WHITE, .03f), faded(BLACK, .3f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 10f, color = faded(WHITE, .75f),
                    width = SceneMath.lineWidth(20f, 10f, 10f), top = 9f),
            SceneLine(SceneLine.Part.TITLE, y = 178f, size = 15f, color = WHITE,
                    width = SceneMath.lineWidth(178f, 15f, 14f), top = 164f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 193f, size = 11f, color = mix(now.colors.m[75], WHITE, .3f),
                    width = SceneMath.lineWidth(193f, 11f, 14f), top = 182f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 207f, size = 10f,
                    color = faded(WHITE, .5f), width = SceneMath.lineWidth(207f, 10f, 12f), top = 197f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 24f
        else -> now.pace(meterRight - meterLeft)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val box = outline
        for (y in ROWS) {
            for (x in COLUMNS) {
                box.set(x - WIDE / 2f, y - TALL / 2f, x + WIDE / 2f, y + TALL / 2f)
                canvas.drawRoundRect(box, 3f, 3f, pen.stroke(now.ink(.12f), .8f))
            }
        }
        if (now.showProgress && !now.isMessage) {
            canvas.drawLine(meterLeft, METER_Y, meterLeft + (meterRight - meterLeft) * now.heard.coerceIn(0f, 1f), METER_Y,
                    pen.stroke(now.ink(.5f), 3f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, LOW_ROW - 14f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 178f, Lettering(SceneFont(now.titleFamily), 12f), now.ink(.5f), 150f, min = 12f)
        }
    }
}
