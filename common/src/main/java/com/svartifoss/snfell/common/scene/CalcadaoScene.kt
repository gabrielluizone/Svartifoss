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
import kotlin.math.PI
import kotlin.math.sin

/**
 * The seaside promenade of Rio, its pavement of waves in two stones. The waves drift slowly along
 * while the song plays, their dark stone takes the cover's darkest colour, and a line the colour of
 * the sea under the title fills as the song goes on.
 */
internal object CalcadaoScene : Scene() {
    private const val COVER_Y = 80f
    private const val COVER = 42f
    const val PERIOD = 46f
    private const val BAND = 15f
    private const val PLATE = 140f
    private const val LINE_Y = 188f
    private const val DRIFT = 5f

    private val lineLeft = CENTER - SceneMath.halfWidth(LINE_Y, 34f)
    private val lineRight = CENTER + SceneMath.halfWidth(LINE_Y, 34f)

    /** How far the waves have drifted after [seconds], within one wave. */
    fun driftAt(seconds: Float): Float = (seconds * DRIFT) % PERIOD

    /** The colour of the sea, from the cover. */
    fun seaOf(colors: SceneColors): Int = mix(0xFF35B6C8.toInt(), colors.s[60], .35f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Calcadao(song, pen)

    private class Calcadao(song: SceneSong, pen: ScenePen) : Prepared() {
        private val waves = waves(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val ring = coverEdge(song, CENTER, COVER_Y, COVER, 3f)
        private val sea = seaOf(song.colors)
        private val plate = Path().apply {
            addRect(0f, PLATE, SIZE, SIZE, Path.Direction.CW)
        }
        private val plateShade = LinearGradient(0f, PLATE - 14f, 0f, PLATE + 18f, faded(0xFF0E1214.toInt(), 0f),
                faded(0xFF0E1214.toInt(), .86f), Shader.TileMode.CLAMP)
        private val pill = RectF(CENTER - 26f, 12f, CENTER + 26f, 29f)
        // The waves drift as fast as the song goes.
        private val pace = tempoOf(song, .7f, 1.3f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) {
                val drift = if (now.details) driftAt(now.seconds * pace) else 0f
                pen.picture(waves, -drift, 0f, SIZE + PERIOD, SIZE)
                canvas.drawPath(plate, pen.shade(plateShade))
                // The plate is the clock's, and a bare one is a stain on the pavement.
                if (now.clock != null) canvas.drawRoundRect(pill, 8.5f, 8.5f, pen.fill(faded(0xFF0E1214.toInt(), .78f)))
            }
            if (now.details) canvas.drawPath(ring, pen.fill(faded(BLACK, .35f)))
            canvas.drawPath(ring, pen.fill(0xFFF8F4EA.toInt()))
            disc.draw(pen, cover, CENTER, COVER_Y, heard = now.moonHeard)
            if (!now.isMessage) {
                if (now.showHeard) {
                    val sea = now.lit(sea)
                    val end = lerp(lineLeft, lineRight, now.heard.coerceIn(0f, 1f))
                    canvas.drawLine(lineLeft, LINE_Y, lineRight, LINE_Y, pen.stroke(faded(sea, .25f), 2f, round = true))
                    canvas.drawLine(lineLeft, LINE_Y, end, LINE_Y, pen.stroke(sea, 2f, round = true))
                    canvas.drawCircle(end, LINE_Y, 2.6f, pen.fill(mix(sea, WHITE, .5f)))
                }
                pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
            }
        }
    }

    /**
     * The pavement, a little wider than the glass so that it can drift by one wave: bands of light
     * and dark stone that run across and swell, as on the promenade.
     */
    private fun waves(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, SIZE + PERIOD, SIZE) {
        val light = mix(0xFFF2ECE0.toInt(), song.colors.m[95], .12f)
        val dark = mix(0xFF1A1A1C.toInt(), song.colors.m[10], .35f)
        canvas.drawRect(0f, 0f, SIZE + PERIOD, SIZE, fill(light))
        val band = Path()
        var y = -BAND
        while (y < SIZE + BAND) {
            band.rewind()
            band.moveTo(0f, y)
            var x = 0f
            while (x <= SIZE + PERIOD) {
                band.lineTo(x, y + sin(x / PERIOD * 2f * PI.toFloat()) * 7f)
                x += 2f
            }
            x = SIZE + PERIOD
            while (x >= 0f) {
                band.lineTo(x, y + BAND / 2f + sin(x / PERIOD * 2f * PI.toFloat()) * 7f)
                x -= 2f
            }
            band.close()
            canvas.drawPath(band, fill(dark))
            y += BAND
        }
        grain(2400, 61, faded(WHITE, .1f), faded(BLACK, .14f), 1.2f, SIZE + PERIOD, SIZE)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 10.5f, color = 0xFFF8F4EA.toInt(),
                    width = minOf(48f, SceneMath.lineWidth(24f, 10.5f, 12f)), top = 13f),
            SceneLine(SceneLine.Part.TITLE, y = 162f, size = 15f, color = 0xFFF8F4EA.toInt(),
                    width = SceneMath.lineWidth(162f, 15f, 16f), top = 148f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 177f, size = 11f, color = mix(seaOf(now.colors), WHITE, .35f),
                    width = SceneMath.lineWidth(177f, 11f, 16f), top = 166f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                    color = faded(0xFFF8F4EA.toInt(), .55f), width = SceneMath.lineWidth(203f, 10f, 16f), top = 193f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> DRIFT * 1.3f
        else -> now.pace(lineRight - lineLeft)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, COVER_Y, COVER + 3f, pen.stroke(now.ink(.2f), 1f))
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(lineLeft, lineRight, LINE_Y, now.heard, now.ink(.5f), 1.4f)
        }
        now.clock?.let {
            pen.clock(it, CENTER, COVER_Y + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 162f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 150f, min = 12f)
        }
    }
}
