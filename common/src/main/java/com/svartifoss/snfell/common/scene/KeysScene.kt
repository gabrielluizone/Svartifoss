package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.exp

/**
 * A keyboard bent around the lower edge of the glass. The cover is above it, and the keys play by
 * themselves with the music, at a tempo and in an order of each song's own: one, two or three of
 * them go down in the cover's colour on every eighth. A line runs over the keys as the song goes on.
 */
internal object KeysScene : Scene() {
    const val KEYS = 21
    private const val FROM = 152f
    private const val TO = 28f
    private const val INNER = 86f
    private const val OUTER = 110f
    private const val COVER_Y = 66f
    private const val COVER = 40f

    /** The angle, in degrees, at the left side of white key [key], which runs from left to right. */
    fun angleOf(key: Int): Float = FROM + (TO - FROM) * key / KEYS

    /** Whether there is a black key on the left side of white key [key], as on a piano. */
    fun blackBefore(key: Int): Boolean = key > 0 && booleanArrayOf(true, true, false, true, true, true, false)[(key - 1) % 7]

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Keys(song, pen)

    private class Keys(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val cover = stillCover(song, pen)
        private val disc = CoverDisc(COVER, song.coverShape)
        private val edge = coverEdge(song, CENTER, COVER_Y, COVER, 0f)
        private val shadow = coverEdge(song, CENTER, COVER_Y + 3f, COVER, 2f)
        private val seed = SongRandom.seedOf(song.title, song.artist)
        private val tempo = tempoOf(song, 72f, 104f)
        private val ivory = mix(0xFFE9E4DA.toInt(), song.colors.m[95], .1f)
        private val ebony = mix(0xFF121113.toInt(), song.colors.m[10], .2f)
        private val played = song.colors.m[70]
        private val deep = mix(played, BLACK, .2f)
        private val line = mix(song.colors.m[80], WHITE, .3f)
        private val whites = Array(KEYS) { key -> keyPath(angleOf(key), angleOf(key + 1), INNER, OUTER, .25f) }
        private val shades = Array(KEYS) { key -> keyPath(angleOf(key), angleOf(key + 1), INNER, INNER + 3f, .25f) }
        private val blacks = Array(KEYS) { key ->
            if (!blackBefore(key)) null else {
                val spread = (FROM - TO) / KEYS * .32f
                keyPath(angleOf(key) + spread, angleOf(key) - spread, INNER + 10f, OUTER, 0f)
            }
        }
        private val down = FloatArray(KEYS * 2)
        private val struck = SongRandom(0)
        private val arc = RectF(CENTER - INNER + 4f, CENTER - INNER + 4f, CENTER + INNER - 4f, CENTER + INNER - 4f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            down.fill(0f)
            if (now.details && now.decorated && now.playing && !now.isMessage) {
                val step = stepOf(now, tempo)
                val since = (now.seconds * tempo / 30f) % 1f
                for (back in 0..1) {
                    val random = struck.reset(seed + (step - back) * 13)
                    val strength = exp(-(since + back) * 2.2f) * now.flow
                    val count = 1 + (random.next() * 3f).toInt()
                    repeat(count) {
                        val key = if (random.next() < .75f) (random.next() * KEYS).toInt().coerceIn(0, KEYS - 1)
                                else KEYS + 1 + (random.next() * (KEYS - 1)).toInt().coerceIn(0, KEYS - 2)
                        if (strength > down[key]) down[key] = strength
                    }
                }
            }
            for (key in 0 until KEYS) {
                canvas.drawPath(whites[key], pen.fill(if (down[key] > 0f) mix(ivory, played, .75f * down[key]) else ivory))
                canvas.drawPath(shades[key], pen.fill(faded(BLACK, .18f)))
            }
            for (key in 0 until KEYS) {
                val path = blacks[key] ?: continue
                val pressed = down[(KEYS + key).coerceAtMost(down.size - 1)]
                canvas.drawPath(path, pen.fill(if (pressed > 0f) mix(ebony, deep, .8f * pressed) else ebony))
            }
            canvas.drawArc(arc, TO, FROM - TO, false, pen.stroke(faded(WHITE, .12f), 1.2f))
            if (!now.isMessage) {
                val at = FROM + (TO - FROM) * now.heard.coerceIn(.004f, 1f)
                canvas.drawArc(arc, at, FROM - at, false, pen.stroke(line, 1.6f))
            }
            if (now.details) canvas.drawPath(shadow, pen.fill(faded(BLACK, .45f)))
            disc.draw(pen, cover, CENTER, COVER_Y, heard = now.moonHeard)
            canvas.drawPath(edge, pen.stroke(faded(WHITE, .14f), .8f))
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
        }

    }

    /** A key between two angles and two distances from the middle, with a little room on each side. */
    private fun keyPath(from: Float, to: Float, inner: Float, outer: Float, gap: Float): Path = Path().apply {
        val start = minOf(from, to) + gap
        val sweep = kotlin.math.abs(to - from) - 2f * gap
        arcTo(RectF(CENTER - outer, CENTER - outer, CENTER + outer, CENTER + outer), start, sweep, true)
        arcTo(RectF(CENTER - inner, CENTER - inner, CENTER + inner, CENTER + inner), start + sweep, -sweep, false)
        close()
    }

    /** Charcoal, lighter where the cover is. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 70f, RADIUS * 1.2f,
                intArrayOf(mix(0xFF242226.toInt(), song.colors.m[20], .25f), mix(0xFF09090A.toInt(), song.colors.m[6], .2f)),
                null, Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 11f, color = faded(WHITE, .7f),
                    width = SceneMath.lineWidth(20f, 11f, 8f), top = 8f),
            SceneLine(SceneLine.Part.TITLE, y = 130f, size = 16f, color = 0xFFF3EFE6.toInt(),
                    width = SceneMath.lineWidth(130f, 16f, 30f), top = 115f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 145f, size = 11f, color = mix(now.colors.m[80], 0xFFE8E2D6.toInt(), .5f),
                    width = SceneMath.lineWidth(145f, 11f, 34f), top = 133f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 160f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(160f, 10f, 44f), top = 149f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 10f
        else -> now.pace(2f * Math.PI.toFloat() * INNER * (FROM - TO) / 360f)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (key in 0..KEYS) {
            val angle = Math.toRadians(angleOf(key).toDouble())
            canvas.drawLine(CENTER + INNER * kotlin.math.cos(angle).toFloat(), CENTER + INNER * kotlin.math.sin(angle).toFloat(),
                    CENTER + OUTER * kotlin.math.cos(angle).toFloat(), CENTER + OUTER * kotlin.math.sin(angle).toFloat(),
                    pen.stroke(now.ink(.18f), .6f))
        }
        if (now.showProgress && !now.isMessage) {
            val at = FROM + (TO - FROM) * now.heard.coerceIn(.01f, 1f)
            canvas.drawArc(CENTER - INNER + 4f, CENTER - INNER + 4f, CENTER + INNER - 4f, CENTER + INNER - 4f, at, FROM - at,
                    false, pen.stroke(now.ink(.55f), 1.2f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 84f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 130f, Lettering(SceneFont(now.titleFamily), 13f), now.ink(.5f), 140f, min = 12f)
        }
    }
}
