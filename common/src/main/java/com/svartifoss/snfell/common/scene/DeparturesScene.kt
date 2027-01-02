package com.svartifoss.snfell.common.scene

import android.graphics.LinearGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.TextCase
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import kotlin.math.max
import kotlin.math.min

/**
 * The departure board of a station. The clock, the song, its times and the next one stand on flaps,
 * which turn for a moment when a song begins. A row that is switched off stays blank.
 */
internal object DeparturesScene : Scene() {
    private const val GAP = 1.5f
    private const val MARGIN = 6f
    private const val PINS = 3.2f

    /** How long it takes until the last flap has stopped, and how many letters pass in a second. */
    private const val TURNING_MS = 1300L
    private const val TURNS = 26f

    private val INK = 0xFFF3EFE2.toInt()
    private val FLAP = 0xFF232327.toInt()
    private val PIN = 0xFF48484E.toInt()
    private val PAUSED = 0xFF77777D.toInt()
    private val FONT = SceneFont("saira", 600, 75f)
    private val TURNED = "ABCDEFGHIKLMNOPRSTUVY0123456789".map { it.toString() }

    /** Stands for the triangle of a paused song. */
    private const val PLAY = "▶"

    /** Where a row of flaps is, and the size of its letters. */
    internal class Place(val y: Float, val height: Float, val size: Float) {
        private val room = 2f * min(halfWidth(y - 1f, MARGIN), halfWidth(y + height + 1f, MARGIN))

        /** How many flaps [cell] dp wide have room in it. */
        fun flaps(cell: Float): Int = ((room + GAP) / (cell + GAP)).toInt()

        /** The width of the flaps, from [widest] down to [narrowest], that has room for [letters]. */
        fun cellFor(letters: Int, widest: Float, narrowest: Float): Float {
            var cell = widest
            while (cell > narrowest && flaps(cell) < letters) cell = max(cell - .2f, narrowest)
            return cell
        }
    }

    private val CLOCK = Place(24f, 20f, 16.5f)
    internal val UPPER = Place(47f, 27f, 25f)
    internal val LOWER = Place(77f, 27f, 25f)
    private val ARTIST = Place(107f, 21f, 17.5f)
    private val PROGRESS = Place(131f, 13f, 0f)
    private val TIMES = Place(147f, 20f, 16.5f)
    private val NEXT = Place(171f, 18f, 13.5f)

    /** The usual width of a flap, and those a long title may bring its own down from and to. */
    private const val CELL = 12.2f
    private const val WIDE = 15.6f
    private const val NARROW = 11.5f

    /** A title on its two rows. */
    internal class Title(val cell: Float, val upper: String, val lower: String)

    /** [text] on two rows with flaps as wide as it allows. The last word always is on the second. */
    internal fun titleOf(text: String): Title {
        val pieces = TextFit.piecesOf(text)
        var cell = WIDE
        while (true) {
            val (upper, lower) = broken(text, pieces, UPPER.flaps(cell))
            if (lettersIn(upper) <= UPPER.flaps(cell) && lettersIn(lower) <= LOWER.flaps(cell)) return Title(cell, upper, lower)
            if (cell <= NARROW) return Title(cell, cut(upper, UPPER.flaps(cell)), cut(lower, LOWER.flaps(cell)))
            cell = max(cell - .3f, NARROW)
        }
    }

    private fun broken(text: String, pieces: List<String>, flaps: Int): Pair<String, String> {
        val oneWord = pieces.size == 1 || ' ' !in text
        if (oneWord && lettersIn(text) <= flaps) return text to ""
        var upper = ""
        for (index in 0 until pieces.lastIndex) {
            if (lettersIn((upper + pieces[index]).trim()) > flaps) break
            upper += pieces[index]
        }
        return upper.trim() to text.substring(upper.length).trim()
    }

    private fun lettersIn(text: String): Int = TextFit.lettersOf(text).size

    /** As much of [text] as [flaps] hold, to the end of a word if there is one near it. */
    internal fun cut(text: String, flaps: Int): String {
        val letters = TextFit.lettersOf(text)
        if (letters.size <= flaps) return text
        val space = letters.subList(0, flaps + 1).lastIndexOf(" ")
        return letters.subList(0, if (space > flaps * .45f) space else flaps).joinToString("")
    }

    /** A row and what it says, in the lettering that was chosen for it. */
    private class Row(
            private val place: Place, private val font: SceneFont = FONT, type: SceneType = SceneType(),
            private val effects: LetterEffects? = type.effects
    ) {
        /** The letters have the height of a flap, and a larger size reaches its edges. */
        private val scale = type.part(most = 1.12f)
        private val top = place.y
        private val height = place.height
        private val middle = top + height / 2f
        private val ground = LinearGradient(0f, top, 0f, top + height,
                intArrayOf(0xFF2C2C30.toInt(), FLAP, 0xFF19191C.toInt(), 0xFF1F1F22.toInt()),
                floatArrayOf(0f, .495f, .505f, 1f), Shader.TileMode.CLAMP)

        private var said: String? = null
        private var cell = 0f
        var flaps = 0
            private set
        private var start = 0f
        private var lettering = Lettering(font, place.size * scale)

        /** The letters from the first flap on, and how much narrower one has to be. */
        private var letters: List<String> = emptyList()
        private var narrower = FloatArray(0)

        /** A text whose letters cannot stand alone, in one piece. */
        private var whole = ""

        fun say(pen: ScenePen, text: String, cell: Float, drawn: Float = place.size, paused: Boolean = false) {
            val size = drawn * scale
            val saying = if (paused) "$PLAY $text" else text
            if (saying == said && cell == this.cell) return
            said = saying
            this.cell = cell
            flaps = place.flaps(cell)
            start = CENTER - (flaps * (cell + GAP) - GAP) / 2f
            // Every letter has a flap for its plate.
            lettering = Lettering(font, size, effects = effects?.copy(plate = 0))
            letters = emptyList()
            whole = ""
            if (text.isEmpty()) return
            if (joinsLetters(text) || readsFromRight(text)) {
                val room = flaps * (cell + GAP) - GAP
                lettering = pen.fitted(text, lettering, room, SceneMath.LEAST_TEXT)
                whole = pen.cut(text, lettering, room)
                return
            }
            val shown = TextFit.lettersOf(saying).take(flaps)
            // The widths are those of the font the whole text is written in, which has all its letters.
            whole = text
            val widths = shown.map { pen.widthOf(it, lettering, of = text) }
            val inside = cell - 1f
            if (widths.count { it > inside } * 3 > shown.size) lettering = lettering.sized(size * inside / widths.max())
            narrower = FloatArray(shown.size) { index ->
                min(1f, inside / (widths[index] * lettering.size / size).coerceAtLeast(.1f))
            }
            val before = (flaps - shown.size) / 2
            letters = List(before) { " " } + shown
            narrower = FloatArray(before) { 1f } + narrower
        }

        /** [since] is how many seconds ago the song began. [lit] flaps from the left are [light]. */
        fun draw(pen: ScenePen, color: Int, since: Float, lit: Float = 0f, light: Int = 0) {
            val canvas = pen.canvas
            for (flap in 0 until flaps) {
                val x = start + flap * (cell + GAP)
                canvas.drawRoundRect(x, top, x + cell, top + height, 1.7f, 1.7f, pen.shade(ground))
            }
            for (flap in 0 until flaps) {
                val part = lit - flap
                if (part <= 0f) break
                val x = start + flap * (cell + GAP) + 1.2f
                canvas.drawRoundRect(x, top + 1.2f, x + cell - 2.4f, top + height - 1.2f, 1f, 1f,
                        pen.fill(if (part >= 1f) light else mix(FLAP, light, .25f + .75f * part)))
            }
            effects?.plate?.takeIf { it != 0 }?.let { plate ->
                for (flap in 0 until flaps) {
                    if (whole.isEmpty() || letters.isNotEmpty() && letters.getOrElse(flap) { " " } == " ") continue
                    val x = start + flap * (cell + GAP)
                    canvas.drawRoundRect(x, top, x + cell, top + height, 1.7f, 1.7f, pen.fill(plate))
                }
            }
            val baseline = middle + lettering.size * .355f
            if (letters.isEmpty() && whole.isNotEmpty()) pen.text(whole, CENTER, baseline, lettering, color)
            for (flap in letters.indices) {
                val letter = letters[flap]
                if (letter == " ") continue
                val x = start + flap * (cell + GAP) + cell / 2f
                if (letter == PLAY) {
                    pen.playMark(x, middle, lettering.size * .42f, playing = false, color = color)
                    continue
                }
                if (since < .28f + flap * .028f + top * .0022f) {
                    val turned = TURNED[(flap * 7 + (top * 3f).toInt() + (since * TURNS).toInt()) % TURNED.size]
                    pen.text(turned, x, baseline, lettering, color, of = whole)
                    continue
                }
                val narrow = narrower[flap]
                if (narrow < 1f) {
                    canvas.save()
                    canvas.scale(narrow, 1f, x, baseline)
                }
                pen.text(letter, x, baseline, lettering, color, of = whole)
                if (narrow < 1f) canvas.restore()
            }
            // The axis they turn on, over the letters.
            if (flaps == 0) return
            canvas.drawRect(start - .2f, middle - .45f, start + flaps * (cell + GAP) - GAP + .2f, middle + .45f,
                    pen.fill(BLACK))
            for (flap in 0 until flaps) {
                val x = start + flap * (cell + GAP)
                canvas.drawRect(x, middle - PINS / 2f, x + 1f, middle + PINS / 2f, pen.fill(PIN))
                canvas.drawRect(x + cell - 1f, middle - PINS / 2f, x + cell, middle + PINS / 2f, pen.fill(PIN))
            }
        }
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Board(song, pen)

    private class Board(song: SceneSong, pen: ScenePen) : Prepared() {
        private val type = song.type
        private val clock = Row(CLOCK, type.clock.font(FONT), type.clock)
        private val upper = Row(UPPER, type.title.font(FONT), type.title)
        private val lower = Row(LOWER, type.title.font(FONT), type.title)
        private val artist = Row(ARTIST, type.artist.font(FONT), type.artist)
        private val progress = Row(PROGRESS)
        private val times = Row(TIMES, type.time.font(FONT), type.time)
        private val next = Row(NEXT, type.title.face(FONT))

        private val titleInk = type.title.ink(song.titleInk?.let { Legibility.on(it, FLAP) } ?: INK)
        private val artistInk = type.artist.ink(song.artistInk?.let { Legibility.on(it, FLAP) } ?: song.colors.m[80])
        private val light = song.colors.m[60]

        // A frame that says the same as the one before makes no new text.
        private var second = -1L
        private var length = -1L
        private var count: TrackTimeFormat.Count? = null
        private var time = ""
        private var following: String? = null
        private var follower = ""
        private var nextCell = 0f

        init {
            val title = titleOf(if (song.showTitle) type.title.said(song.title, TextCase.UPPERCASE) else "")
            upper.say(pen, title.upper, title.cell)
            lower.say(pen, title.lower, title.cell)
            val name = if (song.showArtist) type.artist.said(song.artist, TextCase.UPPERCASE) else ""
            val cell = ARTIST.cellFor(lettersIn(name), CELL, 10.6f)
            artist.say(pen, cut(name, ARTIST.flaps(cell)), cell, ARTIST.size * cell / CELL)
            progress.say(pen, "", CELL)
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val since = if (now.playing && now.decorated && now.positionMs < TURNING_MS) now.positionMs / 1000f
                    else Float.MAX_VALUE
            clock.say(pen, now.clock.orEmpty(), CELL)
            clock.draw(pen, now.clockInk, since)
            // What there is to say instead of a song stands where the title would be.
            if (!now.isMessage) {
                upper.draw(pen, titleInk, since)
                lower.draw(pen, titleInk, since)
            }
            artist.draw(pen, artistInk, since)
            if (now.showHeard) progress.draw(pen, INK, since, if (now.isMessage) 0f else now.heard * progress.flaps,
                    if (now.flow < .5f) PAUSED else now.lit(light))
            times.say(pen, if (now.showTime && !now.isMessage) timeOf(now) else "", CELL,
                    paused = !now.playing && now.showTime && !now.isMessage)
            times.draw(pen, type.time.ink(faded(INK, .72f)), since)
            if (now.nextTitle != following) {
                following = now.nextTitle
                val title = type.title.said(now.nextTitle, TextCase.UPPERCASE)
                nextCell = NEXT.cellFor(lettersIn(title), 10.3f, 8.6f)
                follower = cut(title, NEXT.flaps(nextCell))
            }
            next.say(pen, follower, nextCell, NEXT.size * max(.9f, nextCell / 10.3f))
            next.draw(pen, faded(INK, .5f), since)
        }

        private fun timeOf(now: SceneMoment): String {
            val at = now.positionMs / 1000L
            val ends = if (now.progress == null) 0L else now.durationMs
            if (at != second || ends != length || count != now.timeCount) {
                second = at
                length = ends
                count = now.timeCount
                // The board writes the length itself, on its own flaps.
                val position = now.time(drawnUp = true, withLength = false)
                val end = if (ends > 0L) TrackTimeFormat.format(ends) else now.live.uppercase()
                val both = "$position $end"
                // Two flaps are for the triangle of a paused song.
                time = if (both.length + 2 <= TIMES.flaps(CELL)) both else position
            }
            return time
        }
    }

    /** All of the text is on the flaps. */
    override fun lines(now: SceneMoment): List<SceneLine> = emptyList()

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 46f, bottom = 105f, width = 158f)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated && !now.isMessage && now.positionMs < TURNING_MS -> 15f
        // Two frames a second, so that the time is never half a second late.
        else -> 1f
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        now.clock?.let {
            val top = if (now.showTitle) 54f else 86f
            outlined(pen, it, top, 40f, 29f, now.clockFamily, now.ink(.9f), now)
            pen.notes(CENTER, top - 7f)
        }
        if (now.showTitle) {
            outlined(pen, cut(now.title.uppercase(), DASHES), 118f, 18f, 13f, now.titleFamily, now.titleInk, now)
        }
        if (now.showProgress && !now.isMessage) {
            for (dash in 0 until DASHES) {
                val x = CENTER + (dash - DASHES / 2f) * 9f
                val heard = dash < now.heard * DASHES
                pen.canvas.drawRect(x + 1.2f, 152f, x + 7.8f, if (heard) 153.6f else 152.8f,
                        pen.fill(now.ink(if (heard) .85f else .3f)))
            }
        }
    }

    private const val DASHES = 15

    private fun outlined(
            pen: ScenePen, text: String, y: Float, size: Float, widest: Float, family: String, color: Int, now: SceneMoment
    ) {
        val room = 2f * min(halfWidth(y, MARGIN), halfWidth(y + size * 1.12f, MARGIN))
        val font = SceneFont(family, 500, FONT.width)
        val baseline = y + size * .92f
        if (joinsLetters(text) || readsFromRight(text)) {
            pen.line(text, CENTER, baseline, Lettering(font, size), color, room, SceneMath.LEAST_TITLE)
            return
        }
        val letters = TextFit.lettersOf(text)
        val cell = min(widest, room / letters.size.coerceAtLeast(1))
        val widths = letters.maxOfOrNull { pen.widthOf(it, Lettering(font, size), of = text) } ?: 0f
        // Letters as wide as they are high need smaller ones.
        val lettering = Lettering(font, if (widths > cell * 1.25f) size * cell / widths else size)
        letters.forEachIndexed { index, letter ->
            if (letter == " ") return@forEachIndexed
            val x = CENTER + (index - letters.size / 2f) * cell
            pen.canvas.drawRoundRect(x + .8f, y, x + cell - .8f, y + size * 1.12f, 1.6f, 1.6f, pen.stroke(now.ink(.24f), .8f))
            pen.text(letter, x + cell / 2f, baseline, lettering, color, of = text)
        }
    }
}
