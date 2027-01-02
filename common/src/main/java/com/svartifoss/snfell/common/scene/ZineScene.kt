package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RectF
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * A photocopied fanzine. The cover is printed in halftone in two inks and taped down crooked, the
 * title is cut out of magazines letter by letter, and a pen line underlines the page as the song
 * goes on. The letters are another mix for every song, and the same mix for the same song.
 */
internal object ZineScene : Scene() {
    private const val SIDE = 92f
    private const val COVER_Y = 80f
    private const val TITLE_Y = 152f
    private const val LINE_Y = 187f
    private const val LINE = 62f
    private const val DOTS = 30

    /** The families of the cut-out letters, all in the watch app. */
    val CUTTINGS = arrayOf("archivo_black", "anton", "courier_prime", "dm_serif_display")

    /** The one of them that the font picker shows for the title. */
    private const val FAMILY = "courier_prime"

    /** The ink on the paper, and on whatever background is behind the page when the paper is off. */
    fun inkOn(ground: Boolean): Int = if (ground) 0xFF1A1A1A.toInt() else 0xFFF1ECE2.toInt()

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Zine(song, pen)

    private class Zine(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val random = SongRandom.of(song.title, song.artist)
        private val tilt = -4f + random.next() * 3f
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val plain = CoverBox(song, pen, box, 0f)
        private val printed = if (song.coverShape == null) halftone(song, pen) else null
        private val title = cutOut(song, pen)
        private val tape = faded(mix(0xFFF1DF9C.toInt(), song.colors.m[90], .15f), .72f)
        private val wobble = FloatArray(64) { index ->
            val x = CENTER - LINE + index * 2f * LINE / 63f
            sin(x * .21f) * .9f + sin(x * .07f + random.next()) * 1.1f
        }
        private val line = android.graphics.Path()

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            canvas.save()
            if (plain.own) canvas.rotate(tilt, CENTER, COVER_Y)
            if (plain.own) canvas.drawRect(box.left + 2f, box.top + 3f, box.right + 2f, box.bottom + 3f, pen.fill(faded(BLACK, .18f)))
            // The print is one of the extras: without it the cover is as the filter makes it.
            if (now.details && printed != null) pen.picture(printed, box.left, box.top, SIDE, SIDE) else plain.draw(pen, now)
            if (now.details && plain.own) {
                strip(pen, box.left + 6f, box.top - 2f, -34f)
                strip(pen, box.right - 6f, box.top - 2f, 34f)
            }
            canvas.restore()
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
            if (title != null && !now.isMessage) pen.picture(title, 0f, TITLE_Y - 18f, SIZE, 30f)
            if (now.isMessage || !now.showHeard) return
            val heard = now.heard.coerceIn(.01f, 1f)
            val end = (63 * heard).toInt().coerceAtLeast(1)
            line.rewind()
            for (index in 0..end) {
                val x = CENTER - LINE + index * 2f * LINE / 63f
                if (index == 0) line.moveTo(x, LINE_Y + wobble[0]) else line.lineTo(x, LINE_Y + wobble[index])
            }
            canvas.drawPath(line, pen.stroke(now.lit(inkOn(now.ground)), 2.4f, round = true))
        }

        private fun strip(pen: ScenePen, x: Float, y: Float, degrees: Float) {
            val canvas = pen.canvas
            canvas.save()
            canvas.rotate(degrees, x, y)
            canvas.drawRect(x - 12f, y - 4f, x + 12f, y + 4f, pen.fill(tape))
            canvas.restore()
        }
    }

    /** Off-white copier paper with toner specks and the streaks of a tired drum. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFFECE6DA.toInt(), song.colors.m[90], .08f)))
        grain(2200, 21, faded(WHITE, .4f), faded(BLACK, .28f), .9f)
        val streaks = SongRandom(4)
        repeat(9) {
            val y = streaks.next() * SIZE
            canvas.drawRect(0f, y, SIZE, y + .5f + streaks.next() * 1.5f, fill(faded(BLACK, .03f + streaks.next() * .05f)))
        }
        vignette(.42f, .65f)
    }

    /** The cover as dots of black on the cover's own colour, larger where it is darker. */
    private fun halftone(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, SIDE, SIDE) {
        canvas.drawRect(0f, 0f, SIDE, SIDE, fill(song.colors.m[60]))
        val points = stillCover(song, this).colors(DOTS)
        val cell = SIDE / DOTS
        val dot = fill(0xFF121212.toInt())
        for (row in 0 until DOTS) for (column in 0 until DOTS) {
            val radius = cell * .62f * sqrt(1f - lightOf(points[row * DOTS + column]))
            if (radius > .2f) canvas.drawCircle(column * cell + cell / 2f, row * cell + cell / 2f, radius, dot)
        }
    }

    /**
     * The title cut out of magazines: each letter on a scrap of its own colour, in one of four
     * families, a little crooked. Null where it is not to be seen.
     */
    private fun cutOut(song: SceneSong, pen: ScenePen): Bitmap? {
        if (!song.showTitle || song.title.isBlank()) return null
        val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 1)
        val room = 2f * SceneMath.halfWidth(TITLE_Y - 6f, 24f)
        val type = song.type.title
        // Cut from headlines, which are in capitals, until another case is chosen.
        val letters = if (type.case == null || type.case == TextCase.NORMAL) song.title.uppercase() else type.said(song.title)
        val between = type.trackingEm
        val plate = type.effects?.plate?.takeIf { it != 0 }
        // Its own family is the first of four it is cut from. Another one is used for all of it.
        val chosen = type.family?.takeIf { it != FAMILY }
        val scraps = intArrayOf(0xFF111111.toInt(), 0xFFFAFAFA.toInt(), song.colors.m[60], mix(0xFFF1DF9C.toInt(), song.colors.t[90], .2f),
                song.colors.s[70])
        fun widthAt(size: Float, count: Int): Float {
            var width = 0f
            var index = 0
            var seen = 0
            while (index < letters.length && seen < count) {
                width += if (letters[index] == ' ') size * .45f else size * (.72f + between) + 3f
                index++
                seen++
            }
            return width
        }
        var size = 15f * type.part(least = .6f, most = 1.2f)
        while (size > 9f && widthAt(size, letters.length) > room) size -= .5f
        var count = letters.length
        while (count > 3 && widthAt(size, count) + size * (.72f + between) + 3f > room && widthAt(size, letters.length) > room) count--
        val cut = count < letters.length
        val shown = if (cut) letters.substring(0, count).trimEnd() + "…" else letters
        val total = widthAt(size, shown.length)
        val ink = song.titleInk
        return pen.paint(song.scale, SIZE, 30f) {
            var x = CENTER - total / 2f
            for (letter in shown) {
                if (letter == ' ') {
                    x += size * .45f
                    continue
                }
                val family = CUTTINGS[(random.next() * CUTTINGS.size).toInt().coerceAtMost(CUTTINGS.size - 1)]
                val scrap = scraps[(random.next() * scraps.size).toInt().coerceAtMost(scraps.size - 1)]
                val wide = size * .72f + 2f
                val turn = (random.next() - .5f) * 17f
                val lift = (random.next() - .5f) * 3f
                canvas.save()
                canvas.translate(x + wide / 2f, 18f - size * .35f + lift)
                canvas.rotate(turn)
                canvas.drawRect(-wide / 2f, -size * .62f, wide / 2f, size * .54f, fill(plate ?: scrap))
                val under = plate?.let { it or BLACK } ?: scrap
                val color = ink?.let { Legibility.on(it, under) } ?: Legibility.ink(under)
                val cutting = if (chosen != null) type.font(SceneFont(chosen))
                        else SceneFont(family, weight = if (family == FAMILY) maxOf(700, type.weight ?: 0)
                                else type.weight ?: 400, italic = type.italic)
                text(letter.toString(), 0f, size * .36f,
                        Lettering(cutting, size, effects = type.effects?.copy(plate = 0)), type.ink(color))
                canvas.restore()
                x += wide + 1f + between * size
            }
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> {
        val ink = inkOn(now.ground)
        val clock = SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 12f, color = ink,
                width = SceneMath.lineWidth(22f, 12f, 10f), top = 10f)
        val time = SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                color = faded(ink, .75f), width = SceneMath.lineWidth(203f, 10f, 12f), top = 193f)
        // A message is written with its second line in the block, where the title would be cut out.
        if (now.isMessage) return listOf(clock, time)
        return listOf(clock,
                SceneLine(SceneLine.Part.ARTIST, y = 175f, size = 11.5f, color = mix(ink, now.colors.m[50], .15f),
                        width = SceneMath.lineWidth(175f, 11.5f, 22f), top = 163f),
                time)
    }

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 136f, bottom = 162f, width = 150f)

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(2f * LINE)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        now.clock?.let {
            pen.clock(it, CENTER, 98f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title.uppercase(), CENTER, 150f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 150f, min = 12f)
        }
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(CENTER - LINE, CENTER + LINE, 170f, now.heard, now.ink(.5f), 1.4f)
        }
    }
}
