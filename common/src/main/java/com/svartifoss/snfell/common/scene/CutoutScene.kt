package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.max
import kotlin.math.min

/**
 * The title is a window to the cover. The font is made wider or narrower for each of its lines, so
 * that all of them reach the glass, and the letters light up in the order they are read in.
 */
internal object CutoutScene : Scene() {
    private const val TOP = 27f
    private const val BOTTOM = 193f
    private const val MARGIN = 8f
    private const val GAP = 4.2f

    /** The lowest all lines together may be, and how high they are when nothing else fits. */
    private const val LOWEST = 26f
    private const val SQUEEZED = 110f

    private const val MOST_LINES = 5

    /** Each more of them doubles the ways to break a title. */
    private const val MOST_PIECES = 10
    private const val LONGEST_WORD = 20
    private const val LONGEST_TITLE = 90

    /** How far a letter may be pulled out of shape after the font has done what it can. */
    private const val NARROWEST = .8f
    private const val WIDEST = 1.22f

    /** The widths the letters are tried in, in percent. */
    private val WIDTHS = floatArrayOf(25f, 32f, 40f, 50f, 62f, 75f, 88f, 100f, 113f, 126f, 151f)
    private val FONTS = WIDTHS.map { SceneFont(WatchTypography.FLEX_FONT_KEY, 900, it, 144f) }

    /** A line of the title: the letters in the font [font] of [FONTS], [stretch]ed to its [room]. */
    internal class Row(
            val text: String, val font: Int, val size: Float, val stretch: Float,
            val top: Float, val bottom: Float, val room: Float, val baseline: Float, val ink: Ink
    ) {
        val covers: Float get() = ink.width * size * stretch * (bottom - top)

        /** The same line where the whole title is only a [part] of what fills the glass. */
        fun scaled(part: Float) = Row(text, font, size * part, stretch, CENTER + (top - CENTER) * part,
                CENTER + (bottom - CENTER) * part, room * part, CENTER + (baseline - CENTER) * part, ink)
    }

    /** A title as it is broken and placed, with the shapes of its lines. */
    private class Lockup(val title: String, val type: SceneType, val rows: List<Row>, val shapes: List<Path>) {
        val length = rows.sumOf { it.room.toDouble() }.toFloat()
        val backwards = readsFromRight(title)

        /** Draws once for each line that has been read, clipped to as much of it as [heard] says. */
        inline fun lit(pen: ScenePen, heard: Float, draw: () -> Unit) {
            var left = length * heard
            for (index in rows.indices) {
                val row = rows[index]
                val width = (row.room + 2f) * min(left / row.room, 1f)
                left -= row.room
                val from = CENTER - row.room / 2f - 1f
                val start = if (backwards) from + row.room + 2f - width else from
                pen.canvas.save()
                pen.canvas.clipRect(start, row.top - GAP / 2f, start + width, row.bottom + GAP / 2f)
                draw()
                pen.canvas.restore()
                if (left <= 0f) return
            }
        }
    }

    // Finding the lines takes too long for the always-on screen, which mostly shows the same song.
    @Volatile
    private var last: Lockup? = null

    private fun lockupOf(title: String, pen: ScenePen, type: SceneType): Lockup =
            last?.takeIf { it.title == title && it.type == type } ?: run {
                val fonts = FONTS.map(type::font)
                val rows = arrange(type.said(title, TextCase.UPPERCASE), type.lines(MOST_LINES),
                        cuts = !TitleTextMode.isShrink(type.mode)) { text, font ->
                    pen.inkOf(text, fonts[font], type.trackingEm)
                }.map { it.scaled(type.part()) }
                Lockup(title, type, rows, rows.map { shapeOf(it, pen, fonts, type) }).also { last = it }
            }

    private fun shapeOf(row: Row, pen: ScenePen, fonts: List<SceneFont>, type: SceneType): Path =
            pen.shapeOf(row.text, 0f, 0f,
                    Lettering(fonts[row.font], row.size, row.size * type.trackingEm), Paint.Align.LEFT).apply {
                transform(Matrix().apply {
                    setTranslate(-(row.ink.left + row.ink.width / 2f) * row.size, 0f)
                    postScale(row.stretch, 1f)
                    postTranslate(CENTER, row.baseline)
                })
            }

    /**
     * Breaks [title] into the lines that cover the most of the glass. [ink] measures a text in one of
     * the [WIDTHS].
     */
    internal fun arrange(
            title: String, most: Int = MOST_LINES, cuts: Boolean = true, ink: (text: String, width: Int) -> Ink
    ): List<Row> {
        val pieces = piecesOf(shortened(title))
        if (pieces.isEmpty()) return emptyList()
        // Fewer lines than a long title needs cut it off, unless it is to become as narrow as it has to be.
        if (most < MOST_LINES && cuts) {
            val letters = TextFit.lettersOf(pieces.joinToString(""))
            for (kept in letters.size downTo 2) {
                val said = if (kept == letters.size) pieces else piecesOf(letters.take(kept).joinToString("").trimEnd() + "…")
                broken(said, most, strict = true, ink)?.let { return it }
            }
        }
        return broken(pieces, most.coerceAtMost(MOST_LINES), strict = false, ink)!!
    }

    private fun broken(
            pieces: List<String>, most: Int, strict: Boolean, ink: (text: String, width: Int) -> Ink
    ): List<Row>? {
        val known = HashMap<String, List<Ink>>()
        val ways = waysToBreak(pieces, most).map { lines ->
            lines.map { line -> line to known.getOrPut(line) { WIDTHS.indices.map { ink(line, it) } } }
        }
        var best: List<Row>? = null
        var covered = 0f
        val widest = 2f * halfWidth(CENTER, MARGIN)
        for (lines in ways) {
            var height = BOTTOM - TOP
            while (height >= LOWEST && height * widest > covered) {
                place(lines, height, strict = true)?.let { rows ->
                    val covers = rows.sumOf { it.covers.toDouble() }.toFloat()
                    if (covers > covered) {
                        covered = covers
                        best = rows
                    }
                }
                height -= 3f
            }
        }
        // Letters no width of the font is right for. The least distorted ones are the best of them.
        return best ?: if (strict) null else ways.map { place(it, SQUEEZED, strict = false)!! }.maxBy { rows -> rows.minOf { it.stretch } }
    }

    private fun place(lines: List<Pair<String, List<Ink>>>, height: Float, strict: Boolean): List<Row>? {
        val high = (height - GAP * (lines.size - 1)) / lines.size
        val first = (TOP + BOTTOM - height) / 2f
        return lines.mapIndexed { index, (text, inks) ->
            val top = first + index * (high + GAP)
            val room = 2f * min(halfWidth(top, MARGIN), halfWidth(top + high, MARGIN))
            // Capitals fill the line. What stands above or below them needs smaller letters, and a
            // round letter may reach over a little.
            val above = max(CAPITALS, inks.maxOf { it.above } - .04f)
            val below = max(0f, inks.maxOf { it.below } - .06f)
            val size = high / (above + below)
            var font = 0
            var stretch = 0f
            for (width in inks.indices) {
                val needed = room / (inks[width].width * size)
                if (stretch == 0f || off(needed) < off(stretch)) {
                    font = width
                    stretch = needed
                }
            }
            if (strict && (stretch < NARROWEST || size < SceneMath.LEAST_TITLE)) return null
            Row(text, font, size, min(stretch, WIDEST), top, top + high, room, top + high - below * size, inks[font])
        }
    }

    /** How far from its own shape a letter is that is pulled to [stretch] times its width. */
    private fun off(stretch: Float): Float = if (stretch < 1f) 1f / stretch else stretch

    /** Every way to have [pieces] in one to [most] lines. */
    private fun waysToBreak(pieces: List<String>, most: Int): List<List<String>> {
        val gaps = pieces.size - 1
        return (0 until (1 shl gaps)).filter { Integer.bitCount(it) < most }.map { breaks ->
            val lines = ArrayList<String>()
            var line = ""
            pieces.forEachIndexed { index, piece ->
                line += piece
                if (index == gaps || breaks shr index and 1 == 1) {
                    lines += line.trim()
                    line = ""
                }
            }
            lines
        }
    }

    /** The parts of [title] a line may end between. */
    internal fun piecesOf(title: String): List<String> {
        val words = TextFit.piecesOf(title).filter { it.isNotBlank() }.flatMap { word ->
            val letters = TextFit.lettersOf(word)
            if (letters.size <= LONGEST_WORD || joinsLetters(word)) listOf(word)
            else evenly(letters, (letters.size + LONGEST_WORD / 2 - 1) / (LONGEST_WORD / 2))
        }
        return if (words.size <= MOST_PIECES) words else evenly(words, MOST_PIECES)
    }

    private fun evenly(parts: List<String>, count: Int): List<String> = (0 until count).map {
        parts.subList(it * parts.size / count, (it + 1) * parts.size / count).joinToString("")
    }

    private fun shortened(title: String): String {
        if (title.length <= LONGEST_TITLE) return title
        val space = title.lastIndexOf(' ', LONGEST_TITLE)
        val end = when {
            space > LONGEST_TITLE / 2 -> space
            Character.isLowSurrogate(title[LONGEST_TITLE]) -> LONGEST_TITLE - 1
            else -> LONGEST_TITLE
        }
        return title.substring(0, end).trimEnd() + "…"
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Window(song, pen)

    private class Window(song: SceneSong, pen: ScenePen) : Prepared() {
        private val lockup = lockupOf(if (song.showTitle) song.title else "", pen, song.type.title)
        private val top = (lockup.rows.firstOrNull()?.top ?: TOP) - GAP / 2f
        private val bottom = (lockup.rows.lastOrNull()?.bottom ?: BOTTOM)
        private val height = bottom + GAP / 2f - top
        private val colored = letters(song, pen, paused = false)
        private val grey = letters(song, pen, paused = true)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            if (lockup.rows.isEmpty()) return
            pen.picture(grey, 0f, top, SIZE, height, UNREAD * (1f - now.flow))
            pen.picture(colored, 0f, top, SIZE, height, UNREAD * now.flow)
            lockup.lit(pen, now.heard) {
                if (now.flow < 1f) pen.picture(grey, 0f, top, SIZE, height)
                pen.through(now.heardInk)
                if (now.flow > 0f) pen.picture(colored, 0f, top, SIZE, height, now.flow)
                pen.through(null)
            }
        }

        override fun lines(now: SceneMoment): List<SceneLine> = linesUnder(now, bottom)

        private fun letters(song: SceneSong, pen: ScenePen, paused: Boolean): Bitmap =
                pen.paint(song.scale, SIZE, height) {
                    canvas.translate(0f, -top)
                    song.type.title.effects?.let { around(it, song.type.title.alpha) }
                    val paint = when {
                        song.titleInk != null -> fill(Legibility.on(song.titleInk, BLACK))
                        song.cover != null -> shade(song.cover.shader(0f, 0f, SIZE, SIZE))
                        else -> shade(LinearGradient(0f, TOP, 0f, BOTTOM, song.colors.m[80], song.colors.m[50],
                                Shader.TileMode.CLAMP))
                    }
                    paint.colorFilter = when {
                        paused -> GREY
                        song.titleInk != null -> null
                        else -> washed(song.colors.m[80])
                    }
                    paint.alpha = (paint.alpha * song.type.title.alpha).toInt()
                    lockup.shapes.forEach { canvas.drawPath(it, paint) }
                    paint.colorFilter = null
                }

        /**
         * What was chosen to lie around the letters, which are cut out of the cover and not written:
         * the plate of each line, the shadow and the outline, in the order every other text has them.
         */
        private fun ScenePen.around(effects: LetterEffects, alpha: Float) {
            fun under(color: Int) = faded(color, (color ushr 24) / 255f * alpha)
            if (effects.plate != 0) lockup.rows.forEach {
                canvas.drawRect(CENTER - it.room / 2f, it.top - GAP / 2f, CENTER + it.room / 2f, it.bottom + GAP / 2f,
                        fill(under(effects.plate)))
            }
            val width = max(LINE_OF_OUTLINE * effects.outlineWidth, effects.outlineLeast)
            if (effects.shadow != 0) {
                val shadow = soft(under(effects.shadow), effects.shadowBlur * 2f)
                if (effects.outline != 0) {
                    shadow.style = Paint.Style.FILL_AND_STROKE
                    shadow.strokeWidth = width
                }
                canvas.translate(0f, effects.shadowDrop)
                lockup.shapes.forEach { canvas.drawPath(it, shadow) }
                canvas.translate(0f, -effects.shadowDrop)
            }
            if (effects.outline != 0) {
                val line = stroke(under(effects.outline), width, round = true)
                lockup.shapes.forEach { canvas.drawPath(it, line) }
            }
        }
    }

    /** The cover a fifth of the way to [color] and a little lighter, so that dark ones can be read. */
    private fun washed(color: Int): ColorMatrixColorFilter {
        fun row(shift: Int) = (color shr shift and 0xFF) * .2f * .95f + 255f * .05f
        val kept = .8f * .95f
        return ColorMatrixColorFilter(floatArrayOf(
                kept, 0f, 0f, 0f, row(16),
                0f, kept, 0f, 0f, row(8),
                0f, 0f, kept, 0f, row(0),
                0f, 0f, 0f, 1f, 0f))
    }

    private val GREY by lazy {
        ColorMatrixColorFilter(ColorMatrix().apply {
            setSaturation(0f)
            postConcat(ColorMatrix(floatArrayOf(
                    .64f, 0f, 0f, 0f, 51f,
                    0f, .64f, 0f, 0f, 51f,
                    0f, 0f, .64f, 0f, 51f,
                    0f, 0f, 0f, 1f, 0f)))
        })
    }

    /** The artist stays close to a title that does not fill the glass. */
    internal fun linesUnder(now: SceneMoment, bottom: Float): List<SceneLine> {
        val clock = SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 12.5f, color = faded(WHITE, .72f),
                width = 2f * halfWidth(10f, 4f), top = 7f, marksPause = true)
        if (now.isMessage) return listOf(clock)
        val y = min(209f, bottom + 16f)
        return listOf(clock, SceneLine(SceneLine.Part.ARTIST, y = y, size = 14f, color = now.colors.m[80],
                width = 2f * min(halfWidth(y, 10f), halfWidth(y - 12f, 10f)), top = y - 14.5f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = linesUnder(now, BOTTOM)

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 70f, bottom = 155f, width = 176f)

    /** Along the longest title there can be, five lines of it. */
    override fun speed(now: SceneMoment): Float = now.pace(900f)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val face = SceneFont(now.clockFamily, 500)
        if (!now.showTitle || now.isMessage) {
            now.clock?.let { pen.clock(it, CENTER, CENTER + 18f, Lettering(face, 54f), now.ink(.88f)) }
            if (now.showTitle) {
                pen.line(now.title, CENTER, CENTER + 46f, Lettering(SceneFont(now.titleFamily), 16f), now.titleInk,
                        160f, SceneMath.LEAST_TITLE)
            }
            return
        }
        val lockup = lockupOf(now.title, pen, SceneType(family = now.titleFamily))
        for (shape in lockup.shapes) pen.canvas.drawPath(shape, pen.stroke(now.ink(.45f), 1f, round = true))
        if (now.showProgress) {
            lockup.lit(pen, now.heard) {
                for (shape in lockup.shapes) pen.canvas.drawPath(shape, pen.stroke(now.ink(.9f), 1.2f, round = true))
            }
        }
        now.clock?.let {
            pen.clock(it, CENTER, 22f, Lettering(face, 16f), now.ink(.88f), place = ScenePen.Notes.ALONG_GLASS)
        }
    }

    /** How high capital letters are, in parts of their size. */
    private const val CAPITALS = .7f

    /** The size an outline is measured by. Each line has its own, and one outline suits them all. */
    private const val LINE_OF_OUTLINE = 40f

    /** How much is left of the letters that have not been read yet. */
    private const val UNREAD = .36f
}
