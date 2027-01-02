package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TextCase
import android.graphics.Bitmap
import android.graphics.Paint
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.ceil
import kotlin.math.min

/**
 * The title printed over and over on six bands that slide past each other. The ones that are over
 * are filled, and the band the song is at fills up with it.
 */
internal object EncoreScene : Scene() {
    private const val BANDS = 6
    private const val BAND = 26.8f
    private const val TOP = CENTER - BANDS * BAND / 2f - 1.5f

    /** The current band stands a little apart from the next one. */
    private const val SOLID = BAND - 1.4f
    private const val RULE = 1.2f

    /** Between two of the same title, and the longest one that is printed. */
    private const val GAP = 22f
    private const val LONGEST = 880f

    /** In dp a second. Every second band goes the other way. */
    private const val PACE = 7f

    /** How much further along each band is than the one above it, in titles. */
    private const val SHIFT = .37f

    private const val LARGEST = 29f
    private const val CAPITALS = .7f

    /** The least room a letter with an accent has on a band. */
    private const val ROOM = 23f

    private val WIDTHS = floatArrayOf(126f, 113f, 100f, 88f, 75f, 62f, 50f, 40f, 32f, 25f)
    private val DARK = 0xFF0B0B0C.toInt()
    private val PAUSED = 0xFFC9C9CD.toInt()

    private fun font(width: Float) = SceneFont(WatchTypography.FLEX_FONT_KEY, 900, width, 144f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Bill(song, pen)

    /** A title that stands on a line: how large, and how far under the middle of it. */
    private class Line(val text: String, val lettering: Lettering, val baseline: Float)

    /** [text] as large as [largest], or smaller where its letters are higher than capitals. */
    private fun lineOf(text: String, pen: ScenePen, width: Float, largest: Float, type: SceneType): Line {
        val face = type.font(font(width))
        val ink = pen.inkOf(text, face)
        val above = maxOf(CAPITALS, ink.above - .02f)
        val below = maxOf(0f, ink.below - .06f)
        // The letters are as high as a band lets them be, and a smaller size leaves room in it.
        val size = min(largest, ROOM / (above + below)) * type.part()
        return Line(text, Lettering(face, size, -.3f * size / LARGEST + type.trackingEm * size, type.effects),
                (above - below) / 2f * size)
    }

    private class Bill(song: SceneSong, pen: ScenePen) : Prepared() {
        private val type = song.type.title
        private val title = if (song.showTitle) type.said(song.title, TextCase.UPPERCASE) else ""
        private val solidInk = song.titleInk?.let { Legibility.on(it, BLACK) } ?: song.colors.m[80]
        private val ink = type.ink(solidInk)
        private val covered = type.ink(Legibility.on(DARK, solidInk))
        private val still = type.ink(Legibility.on(DARK, PAUSED))

        private var filled: Bitmap? = null
        private var outlined: Bitmap? = null

        /** From one title to the next, in whole pixels, so that the strips are not blurred. */
        private var period = 0f

        /** The title as each band has it when it is the current one. */
        private var solid: List<Line> = emptyList()

        init {
            if (title.isNotBlank()) {
                val wide = lineOf(title, pen, WIDTHS[0], LARGEST, type).let { Line(pen.cut(title, it.lettering, LONGEST), it.lettering, it.baseline) }
                period = ceil((pen.widthOf(wide.text, wide.lettering) + GAP) * song.scale) / song.scale
                val baseline = BAND / 2f + wide.baseline
                filled = pen.paint(song.scale, period, BAND) {
                    text(wide.text, GAP / 2f, baseline, wide.lettering, type.ink(faded(solidInk, .92f)), Paint.Align.LEFT)
                }
                outlined = pen.paint(song.scale, period, BAND) {
                    outline(wide.text, GAP / 2f, baseline, wide.lettering, type.ink(faded(solidInk, .42f)), .8f,
                            Paint.Align.LEFT)
                }
                solid = (0 until BANDS).map { fitted(it, pen) }
            }
        }

        /** The widest and largest letters that have room on [band]. */
        private fun fitted(band: Int, pen: ScenePen): Line {
            val room = 2f * min(halfWidth(TOP + band * BAND, 7f), halfWidth(TOP + (band + 1) * BAND, 7f))
            var largest = LARGEST
            while (largest >= 20f) {
                for (width in WIDTHS) {
                    val tried = lineOf(title, pen, width, largest, type)
                    if (pen.widthOf(title, tried.lettering) <= room) return tried
                }
                largest -= 1.5f
            }
            val narrow = lineOf(title, pen, WIDTHS.last(), 20f, type)
            val fitting = pen.fitted(title, narrow.lettering, room, SceneMath.LEAST_TITLE)
            return Line(pen.cut(title, fitting, room), fitting, narrow.baseline * fitting.size / narrow.lettering.size)
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val filled = filled ?: return
            val outlined = outlined ?: return
            val done = now.heard * BANDS
            val current = min(BANDS - 1, done.toInt())
            for (band in 0 until BANDS) {
                val y = TOP + band * BAND
                if (band == current) {
                    solid(pen, now, solid[band], y, (done - band).coerceIn(0f, 1f))
                    continue
                }
                if (band < current) pen.through(now.heardInk)
                val way = if (band % 2 == 1) PACE else -PACE
                var x = (now.seconds * way + band * period * SHIFT).mod(period) - period * 1.25f
                while (x < SIZE) {
                    if (x + period > 0f) pen.picture(if (band < current) filled else outlined, x, y, period, BAND)
                    x += period
                }
                pen.through(null)
            }
        }

        private fun solid(pen: ScenePen, now: SceneMoment, title: Line, y: Float, part: Float) {
            val canvas = pen.canvas
            val half = halfWidth(y + BAND / 2f)
            val end = lerp(CENTER - half, CENTER + half, part)
            val baseline = y + BAND / 2f + title.baseline
            val chosen = now.heardInk?.let(type::ink)
            val lit = chosen ?: ink
            pen.text(title.text, CENTER, baseline, title.lettering, ink)
            canvas.drawRect(0f, y, SIZE, y + RULE, pen.fill(lit))
            canvas.drawRect(0f, y + SOLID - RULE, SIZE, y + SOLID, pen.fill(lit))
            canvas.save()
            canvas.clipRect(0f, y, end, y + SOLID)
            canvas.drawRect(0f, y, SIZE, y + SOLID, pen.fill(mix(PAUSED, lit, now.flow)))
            pen.text(title.text, CENTER, baseline, title.lettering,
                    if (now.flow < .5f) still else chosen?.let { type.ink(Legibility.on(DARK, it)) } ?: covered)
            canvas.restore()
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> {
        val clock = SceneLine(SceneLine.Part.CLOCK, y = TOP - 8f, size = 13f, color = faded(WHITE, .75f),
                width = 2f * halfWidth(11f, 4f), top = 9f, marksPause = true)
        if (now.isMessage) return listOf(clock)
        return listOf(clock, SceneLine(SceneLine.Part.ARTIST, y = TOP + BANDS * BAND + 15f, size = 14.5f, color = WHITE,
                width = 2f * halfWidth(TOP + BANDS * BAND + 15f, 5f), top = TOP + BANDS * BAND))
    }

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 66f, bottom = 158f, width = 176f)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated && !now.isMessage -> PACE
        else -> now.pace(BANDS * SIZE)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        if (!now.showTitle || now.isMessage) {
            now.clock?.let { pen.clock(it, CENTER, CENTER + 18f, Lettering(SceneFont(now.clockFamily), 54f), now.ink(.9f)) }
            if (now.showTitle) {
                pen.line(now.title, CENTER, CENTER + 46f, Lettering(SceneFont(now.titleFamily), 16f), now.titleInk,
                        160f, SceneMath.LEAST_TITLE)
            }
            return
        }
        now.clock?.let {
            pen.clock(it, CENTER, 46f, Lettering(SceneFont(now.clockFamily), 27f), now.ink(.9f), place = ScenePen.Notes.BESIDE)
        }
        val title = now.title.uppercase()
        val wide = lineOf(title, pen, WIDTHS[0], LARGEST, SceneType(family = now.titleFamily))
        // What is longer runs out of the glass at both sides, and need not be drawn there.
        val shape = pen.shapeOf(pen.cut(title, wide.lettering, 2f * SIZE), CENTER, 0f, wide.lettering)
        val current = if (now.showProgress) min(LINES - 1, (now.heard * LINES).toInt()) else -1
        canvas.save()
        pen.clipToGlass()
        for (line in 0 until LINES) {
            canvas.save()
            canvas.translate(0f, 86f + line * 28f)
            canvas.drawPath(shape, pen.stroke(now.ink(if (line == current) .9f else .5f - .1f * line),
                    if (line == current) 1.2f else .8f, round = true))
            canvas.restore()
        }
        canvas.restore()
        pen.reaches(86f + (LINES - 1) * 28f)
    }

    private const val LINES = 4
}
