package com.svartifoss.snfell.common.scene

import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.meter.Barcode
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * A ticket for the concert, with the cover on the part that is torn off. Its bar code gets its ink as
 * the song plays.
 */
internal object TicketScene : Scene() {
    private const val WIDTH = 198f
    private const val HEIGHT = 116f

    /** It lies askew, around a point a little under the middle of the screen. Everything below starts there. */
    private const val TILT = -6.016f
    private const val MIDDLE_Y = CENTER + 4f
    private const val LEFT = -WIDTH / 2f
    private const val TOP = -HEIGHT / 2f

    /** Where it is torn, and the size of the notch at both ends of that line. */
    private const val TEAR = LEFT + WIDTH * .735f
    private const val NOTCH = 8f
    private const val CORNER = 5f

    /** The room of the print. */
    internal const val PRINT = LEFT + 13f
    internal const val ROOM = TEAR - LEFT - 22f
    private const val BARS_TOP = TOP + HEIGHT - 27f
    private const val BARS = 17f

    private val SMALL = Lettering(SceneFont("bebas_neue"), 15f, .8f)
    private val LENGTH = Lettering(SceneFont("bebas_neue"), 15f, .4f)
    private val TITLE = Lettering(SceneFont("bebas_neue"), 42f, .2f)

    /** A title that would be smaller than this on one line gets two. */
    private const val ONE_LINE = 30.5f
    private const val LEAST = 17f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Ticket(song, pen)

    private class Ticket(private val song: SceneSong, pen: ScenePen) : Prepared() {
        private val shape = paper()
        private val stub = Path().apply {
            op(shape, Path().apply { addRect(TEAR, TOP - 1f, -LEFT + 1f, 1f - TOP, Path.Direction.CW) },
                    Path.Op.INTERSECT)
        }
        // A ticket that was not sold yet is grey.
        private val paper = song.colors.m[80]
        private val blank = song.colors.m[16]
        /** With another cover shape the stub is paper, and the cover a window in it. */
        private val window = song.coverShape?.let {
            CoverWindow(it, RectF(TEAR + 5f, TOP + 9f, -LEFT - 5f, -TOP - 9f))
        }
        private val outline = window?.path()
        private val picture = (song.cover ?: SceneCover(pen.paint(1f, 24f, 24f) {
            canvas.drawRect(0f, 0f, 24f, 24f, shade(LinearGradient(0f, 0f, 24f, 24f,
                    song.colors.m[50], song.colors.m[25], Shader.TileMode.CLAMP)))
        })).let {
            val box = window?.box
            if (box == null) it.shader(TEAR, TOP, -LEFT - TEAR, HEIGHT, zoom = 1.1f)
            else it.shader(box.left, box.top, box.width(), box.height())
        }

        private val ink = song.colors.m[12]
        private val heading = song.type.title.lettering(TITLE, most = 1.15f)
        private val small = Lettering(song.type.time.face(LENGTH.font), LENGTH.size, LENGTH.tracking)
        private val titleInk = song.type.title.ink(Legibility.on(song.titleInk ?: ink, paper))
        private val artistInk = song.type.artist.ink(
                song.artistInk?.let { Legibility.on(it, paper) } ?: faded(ink, .8f))
        private val title = if (song.title.isBlank()) TextFit.Fitted(heading.size, emptyList())
                else fitted(song.type.title.said(song.title, TextCase.UPPERCASE), pen)
        private val lettering = heading.sized(title.size)
        private val name = song.type.artist.said(song.artist, TextCase.UPPERCASE)
        private val artist = pen.fitted(name, song.type.artist.lettering(SMALL, most = 1.15f), ROOM - 34f,
                SceneMath.LEAST_TEXT)
        private val by = pen.cut(name, artist, ROOM - 34f)
        private val bars = Barcode.bars(song.title, song.artist, PRINT, ROOM)
        private var length = -1L
        private var says = ""

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(CENTER, MIDDLE_Y)
            canvas.rotate(TILT)
            canvas.drawPath(shape, pen.fill(if (now.isMessage) blank else paper))
            if (!now.isMessage) {
                canvas.drawPath(outline ?: stub, pen.shade(picture))
                window?.night(canvas, now.moonHeard)
            }
            var at = TOP + NOTCH + 2f
            while (at < -TOP - NOTCH - 2f) {
                canvas.drawLine(TEAR, at, TEAR, at + 2.6f, pen.stroke(BLACK, 1.6f))
                at += 5.6f
            }
            if (!now.isMessage) print(pen, now)
            canvas.restore()
        }

        private fun print(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.showArtist && by.isNotEmpty()) {
                pen.text(by, PRINT, TOP + 19f, artist, artistInk, Paint.Align.LEFT)
            }
            if (now.durationMs != length) {
                length = now.durationMs
                says = TrackTimeFormat.format(length)
            }
            if (now.progress == null) {
                pen.text(now.live.uppercase(), TEAR - 11f, TOP + 19f, small, faded(ink, .8f), Paint.Align.RIGHT)
            } else if (length > 0L) {
                pen.text(says, TEAR - 11f, TOP + 19f, small, faded(ink, .8f), Paint.Align.RIGHT)
            }
            canvas.drawRect(PRINT, TOP + 24.5f, PRINT + ROOM, TOP + 25.4f, pen.fill(faded(ink, .35f)))
            if (now.showTitle) {
                val leading = title.size * .86f
                val first = TOP + 26f + (53f - leading * title.lines.size) / 2f + title.size * .74f
                for (line in title.lines.indices) {
                    pen.text(title.lines[line], PRINT, first + line * leading, lettering, titleInk, Paint.Align.LEFT)
                }
            }
            Barcode.draw(canvas, pen.fill(ink), bars, PRINT, ROOM, BARS_TOP, BARS, now.lit(ink),
                    if (now.showHeard) now.progress else rest)
        }

        private fun fitted(title: String, pen: ScenePen): TextFit.Fitted {
            val width = { text: String, size: Float -> pen.widthOf(text, heading.sized(size)) }
            val type = song.type.title
            val lines = type.lines(0)
            if (lines == 1) return TextFit.fit(title, heading.size, type.least(17f, heading.size), 1, width = width) { _, _ -> ROOM }
            if (lines > 2) return TextFit.fit(title, minOf(31f, heading.size), 13f, lines, height = 52f, leading = .86f,
                    width = width) { _, _ -> ROOM }
            if (width(title, ONE_LINE) <= ROOM) return TextFit.fit(title, heading.size, minOf(ONE_LINE, heading.size), 1, width = width) { _, _ -> ROOM }
            // A wider font than the narrow one it is drawn in gets smaller before a word is cut.
            val least = if (heading.font == TITLE.font) LEAST
                    else TextFit.sizeForWords(title, LEAST, SceneMath.LEAST_TITLE, ROOM, width = width)
            return TextFit.fit(title, minOf(31f, heading.size), least, 2, width = width) { _, _ -> ROOM }
        }
    }

    private fun paper(): Path = Path().apply {
        val right = -LEFT
        val bottom = -TOP
        moveTo(LEFT + CORNER, TOP)
        lineTo(TEAR - NOTCH, TOP)
        arcTo(TEAR - NOTCH, TOP - NOTCH, TEAR + NOTCH, TOP + NOTCH, 180f, -180f, false)
        lineTo(right - CORNER, TOP)
        arcTo(right - 2f * CORNER, TOP, right, TOP + 2f * CORNER, -90f, 90f, false)
        lineTo(right, bottom - CORNER)
        arcTo(right - 2f * CORNER, bottom - 2f * CORNER, right, bottom, 0f, 90f, false)
        lineTo(TEAR + NOTCH, bottom)
        arcTo(TEAR - NOTCH, bottom - NOTCH, TEAR + NOTCH, bottom + NOTCH, 0f, -180f, false)
        lineTo(LEFT + CORNER, bottom)
        arcTo(LEFT, bottom - 2f * CORNER, LEFT + 2f * CORNER, bottom, 90f, 90f, false)
        lineTo(LEFT, TOP + CORNER)
        arcTo(LEFT, TOP, LEFT + 2f * CORNER, TOP + 2f * CORNER, 180f, 90f, false)
        close()
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 27f, size = 17f, color = WHITE, width = 2f * halfWidth(15f, 6f), top = 11f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true, withLength = false), y = 207f, size = 16f,
                    color = faded(WHITE, .7f), width = 2f * halfWidth(207f, 7f), top = 190f, marksPause = true))

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 80f, bottom = 152f, width = 156f)

    /** What there is to say is printed on the ticket, as the song is. */
    override fun lies(part: SceneLine.Part, now: SceneMoment, into: ScenePose): Boolean =
            now.isMessage && (part == SceneLine.Part.TITLE || part == SceneLine.Part.ARTIST) &&
                    into.lie(TILT, CENTER, MIDDLE_Y)

    override fun speed(now: SceneMoment): Float = now.pace(ROOM)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.save()
        canvas.translate(CENTER, CENTER + 20f)
        canvas.rotate(TILT)
        canvas.drawRoundRect(-88f, -34f, 88f, 34f, CORNER, CORNER, pen.stroke(now.ink(.5f), 1.2f))
        if (now.showProgress && !now.isMessage) {
            canvas.drawLine(-83f, 34f, -83f + 166f * now.heard, 34f, pen.stroke(now.ink(.95f), 2f))
        }
        if (now.showTitle) {
            pen.line(now.title.uppercase(), 0f, 10f, Lettering(SceneFont(now.titleFamily), 30f), now.ink(.7f), 160f,
                    SceneMath.LEAST_TITLE)
        }
        canvas.restore()
        pen.reaches(CENTER + 20f + 40f)
        now.clock?.let {
            pen.clock(it, CENTER, 66f, Lettering(SceneFont(now.clockFamily), 42f, 1f), now.ink(.9f))
        }
    }
}
