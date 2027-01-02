package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RectF
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.sin

/**
 * The cover chopped up to a fast break. On every eighth of the beat a few slices of it jump aside
 * and the colours of its lower edge run down, and a chopped waveform fills as the song goes on.
 * Which slices jump comes from the song, so the same song breaks the same way.
 */
internal object DatamoshScene : Scene() {
    private const val SIDE = 104f
    private const val COVER_Y = 82f
    private const val BARS = 36
    private const val BARS_Y = 192f
    private const val BARS_WIDE = 132f
    private const val DRIPS = 14

    /** The two inks of a split signal, pulled towards the cover's own colours. */
    fun cyanOf(colors: SceneColors): Int = mix(0xFF00F0FF.toInt(), colors.s[70], .25f)
    fun magentaOf(colors: SceneColors): Int = mix(0xFFFF28C8.toInt(), colors.m[60], .25f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Datamosh(song, pen)

    private class Datamosh(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val cover = CoverBox(song, pen, box, 0f)
        private val seed = SongRandom.seedOf(song.title, song.artist)
        private val tempo = tempoOf(song, 160f, 185f)
        private val cyan = cyanOf(song.colors)
        private val magenta = magentaOf(song.colors)
        private val heights = FloatArray(BARS)
        private val dripX = FloatArray(DRIPS)
        private val dripWide = FloatArray(DRIPS)
        private val dripLong = FloatArray(DRIPS)
        private val dripColor = IntArray(DRIPS)
        private val chop = SongRandom(0)

        init {
            val random = SongRandom(seed + 9)
            for (bar in 0 until BARS) heights[bar] = 3f + random.next() * 13f * if (bar % 4 == 0) 1f else .6f
            val edge = stillCover(song, pen).colors(24)
            val drips = SongRandom(seed)
            for (drip in 0 until DRIPS) {
                val along = drips.next()
                dripX[drip] = along
                dripWide[drip] = 2.2f + drips.next() * 2f
                dripLong[drip] = 4f + drips.next() * 9f
                dripColor[drip] = edge[23 * 24 + (along * 23).toInt().coerceIn(0, 23)]
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val b = cover.bounds
            cover.draw(pen, now)
            val step = stepOf(now, tempo)
            val chopped = now.details && now.decorated && now.playing && !now.isMessage
            if (chopped) {
                val random = chop.reset(seed + step * 31)
                canvas.save()
                cover.clip(pen)
                for (slice in 0 until 5) {
                    val top = b.top + random.next() * (b.height() - 12f)
                    val tall = 3f + random.next() * 11f
                    val aside = (random.next() - .5f) * 30f
                    canvas.save()
                    canvas.clipRect(b.left, top, b.right, top + tall)
                    canvas.translate(aside, 0f)
                    cover.draw(pen, now)
                    canvas.restore()
                    if (random.next() < .5f) {
                        canvas.drawRect(b.left + aside * .5f, top, b.right + aside * .5f, top + tall,
                                pen.fill(faded(if (random.next() < .5f) cyan else magenta, .28f)))
                    }
                }
                canvas.restore()
            }
            if (now.details) {
                for (drip in 0 until DRIPS) {
                    val long = dripLong[drip] * (.6f + .4f * sin(now.seconds * 2f + drip))
                    val x = b.left + dripX[drip] * b.width()
                    canvas.drawRect(x, b.bottom, x + dripWide[drip], b.bottom + long, pen.fill(dripColor[drip]))
                }
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
            if (now.isMessage) return
            val wide = BARS_WIDE / BARS
            val left = CENTER - BARS_WIDE / 2f
            val current = (now.heard.coerceIn(0f, 1f) * BARS).toInt()
            for (bar in 0 until BARS) {
                val color = when {
                    bar == current && now.playing && now.decorated && now.details -> if (step % 2 == 0) cyan else magenta
                    (bar + .5f) / BARS <= now.heard -> WHITE
                    else -> faded(WHITE, .18f)
                }
                canvas.drawRect(left + bar * wide + .4f, BARS_Y - heights[bar] / 2f, left + (bar + 1) * wide - .5f,
                        BARS_Y + heights[bar] / 2f, pen.fill(color))
            }
        }
    }

    /** Black, with the lines of an old screen. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFF050307.toInt(), song.colors.m[6], .3f)))
        var y = 0f
        val line = fill(faded(WHITE, .035f))
        while (y < SIZE) {
            canvas.drawRect(0f, y, SIZE, y + .6f, line)
            y += 2f
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 11f, color = faded(WHITE, .8f),
                    width = SceneMath.lineWidth(22f, 11f, 10f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 162f, size = 14f, color = WHITE,
                    width = SceneMath.lineWidth(162f, 14f, 20f), top = 148f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 176f, size = 10f, color = mix(magentaOf(now.colors), WHITE, .3f),
                    width = SceneMath.lineWidth(176f, 10f, 22f), top = 165f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 213f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(213f, 10f, 6f), top = 203f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 24f
        else -> now.pace(BARS_WIDE)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        now.clock?.let {
            pen.clock(it, CENTER, 100f, Lettering(SceneFont(now.clockFamily), 28f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 150f, Lettering(SceneFont(now.titleFamily), 12f), now.ink(.5f), 150f, min = 12f)
        }
        if (now.showProgress && !now.isMessage) {
            canvas.drawLine(CENTER - 60f, 170f, CENTER - 60f + 120f * now.heard.coerceIn(0f, 1f), 170f,
                    pen.stroke(now.ink(.6f), 1.6f, round = true))
        }
    }
}
