package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.AodClockNotes
import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.TitleTextMode
import com.svartifoss.snfell.common.TransportMorph
import com.svartifoss.snfell.common.WatchTextSize
import com.svartifoss.snfell.common.color.Legibility

/**
 * One layout, drawn by the same code on the watch and in the phone's preview.
 *
 * It has three parts. [prepare] makes what stays the same while a song plays, away from the main
 * thread. [Prepared.draw] draws one frame from it and must be cheap: no pictures, blurs, shadows or
 * layers. [lines] says where the title, the artist, the clock and the time go, and each app writes
 * them there with its own helpers, so that every text setting reaches them.
 *
 * Everything is in dp of the approved drawings, see [SceneMath].
 */
abstract class Scene {
    abstract fun prepare(song: SceneSong, pen: ScenePen): Prepared

    /** The ordinary text. Called again whenever the song or its state changes. */
    abstract fun lines(now: SceneMoment): List<SceneLine>

    /** Whether a text of its pictures lies on what shows how far the song is, see [SceneSong.heardInk]. */
    open val writesOnHeard: Boolean get() = false

    /** The title and the artist, for a scene that has them as one block. They are not in [lines] then. */
    open fun block(now: SceneMoment): SceneBlock? = null

    /**
     * Whether the thing that [part] is written on lies askew, and how: then it is filled [into] a
     * pose, and each app turns and moves the line with it, at every frame. Text beside such a thing,
     * and not on it, stands straight. A [block] is asked about its title.
     */
    open fun lies(part: SceneLine.Part, now: SceneMoment, into: ScenePose): Boolean = false

    /**
     * The lines that are written on the card of the song, for a scene that deals its songs from a
     * pile, see [SceneDeal]. Empty for the others, whose songs take each other's place.
     */
    open val onCard: Set<SceneLine.Part> get() = emptySet()
    val deals: Boolean get() = onCard.isNotEmpty()

    /**
     * The always-on version: outlines on black, in [SceneMoment.ink]. It draws its own text, and
     * shows no pictures.
     */
    abstract fun drawAlwaysOn(pen: ScenePen, now: SceneMoment)

    /** The playback buttons in that drawing, for one that has its own. The others have them at the foot
     *  of the screen, see `AodTransportRow`. */
    open val alwaysOnButtons: List<SceneButton> get() = emptyList()

    /**
     * Where the song stands in a drawing that is itself how far it is, while that is switched off: at
     * its end, where everything is lit and filled, unless the drawing says otherwise.
     */
    open val rest: Float get() = 1f

    /**
     * How fast the drawing moves, in dp a second, which decides how often it is drawn. A song and a
     * still screen need one frame for each pixel of movement and no more.
     */
    abstract fun speed(now: SceneMoment): Float

    /** Whether [Prepared.drawOver] has anything to draw. */
    open val drawsOver: Boolean get() = false

    /** The playback buttons, for a scene that has some. They lie over everything else. */
    open val buttons: SceneButtons? get() = null

    /**
     * What the player says in the place of a song, such as "Nothing playing", for a scene that draws
     * the title and the artist by itself. That is ordinary text over the empty drawing.
     */
    protected fun message(now: SceneMoment, top: Float, bottom: Float, width: Float): SceneBlock? =
            if (!now.isMessage) null else SceneBlock(top, bottom, width, title = 24f, titleColor = ScenePen.WHITE,
                    smallest = 15f, lines = 3, artist = 14f, artistColor = now.colors.m[80])

    /** What was made for one song at one size. */
    abstract class Prepared {
        abstract fun draw(pen: ScenePen, now: SceneMoment)

        /**
         * The card of this song, [SceneMoment.card], where the scene [deals]. It lies over what [draw]
         * draws, with its text on it, and more than one is drawn while a song gives way to another.
         */
        open fun drawCard(pen: ScenePen, now: SceneMoment) = Unit

        /**
         * [Scene.lines] for a scene that puts them where the pictures of this song leave room, or null
         * for one that always has them in the same place.
         */
        open fun lines(now: SceneMoment): List<SceneLine>? = null

        /** What lies over the ordinary text, as the hands of a clock do. */
        open fun drawOver(pen: ScenePen, now: SceneMoment) = Unit
    }
}

/** What [Scene.prepare] works from. Two that are equal give the same pictures. */
data class SceneSong(
        val title: String,
        val artist: String,
        /** Null for a song without one, and where the background hides the one a scene lies on. */
        val cover: SceneCover?,
        val colors: SceneColors,
        /** Pixels per dp of the drawing. */
        val scale: Float,
        /**
         * The colours somebody chose for the two, or null for those of the drawing, and whether they
         * are to be seen. Only for a scene that draws them by itself, see [SceneFace.song].
         */
        val titleInk: Int? = null,
        val artistInk: Int? = null,
        val showTitle: Boolean = true,
        val showArtist: Boolean = true,
        /** The chosen lettering of the text the scene draws, and of the names around it. */
        val type: SceneTypes = SceneTypes(),
        /** Raised when a font arrives that was not on the device, to draw the pictures again. */
        val fontRevision: Int = 0,
        /** The chosen shape of the window a scene shows the cover in, or null for its own. */
        val coverShape: CoverShape? = null,
        /** Whether the two colours follow what they are written on, or stay as they were chosen. */
        val titleHeld: Boolean = true,
        val artistHeld: Boolean = true,
        /** The pale background somebody picked, where the drawing lies on it, see [SceneFace.pageOf]. */
        val page: Int? = null,
        /** The colour chosen for how far the song is, for a scene that writes on what shows it. */
        val heardInk: Int? = null
) {
    /** What is [drawn] on the open ground, as it is seen on [page]. */
    fun open(drawn: Int): Int = onPage(drawn, page)

    /** The colour chosen for the title on [ground], or null for the one of the drawing. */
    fun titleOn(ground: Int): Int? = titleInk?.let { if (titleHeld) Legibility.on(it, ground) else it }

    /** The same for the artist. */
    fun artistOn(ground: Int): Int? = artistInk?.let { if (artistHeld) Legibility.on(it, ground) else it }
}

/** A light colour of a drawing in a tone that is seen on a pale [page], and as it is without one. */
internal fun onPage(drawn: Int, page: Int?): Int = if (page == null) drawn else Legibility.on(drawn, page)

/** One of previous, play and next, by its place in `AodTransportRow`, [width] by [height] around [x], [y]. */
class SceneButton(val index: Int, val x: Float, val y: Float, val width: Float, val height: Float)

/**
 * What a frame shows. One object is used for all of them, so a frame makes no garbage.
 */
class SceneMoment {
    var title = ""
    var artist = ""
    /** The title is a message, such as "Nothing playing", and not a song. */
    var isMessage = false

    /** From 0 to 1, or null for a stream without a length. */
    var progress: Float? = 0f
    var positionMs = 0L
    var durationMs = 0L
    var playing = false

    /** 1 while the song plays and 0 while it is paused, eased from one to the other. */
    var flow = 1f

    /** Seconds the drawing has been moving, for what moves by itself. It stands still when paused. */
    var seconds = 0f

    /** Whether things may move only to look good. */
    var decorated = true

    /** How the time is written, where somebody chose. Each drawing has its own way otherwise. */
    var timeCount: TrackTimeFormat.Count = TrackTimeFormat.Count.DESIGN

    /** Whether the time counts up, where somebody chose. Each drawing has its own way otherwise. */
    val countsUp: Boolean? get() = timeCount.countsUp
    var acousticStrings = true
    /** Whether a layout of [SceneFaces.DRESSED] draws its own ground, and its extras. */
    var ground = true
    var details = true
    var countdownDrain = true

    /**
     * Whether the drawing shows how far the song is. Off, the line, the ring or the hand that says so
     * is left out, and a drawing that is that itself stands still at [Scene.rest].
     */
    var showHeard = true
    var rest = 1f

    /** The colour chosen for how far the song is, or null for the one of the drawing. */
    var heardInk: Int? = null

    /** The colour of what shows how far the song is, [drawn] in this one until another is chosen. */
    fun lit(drawn: Int): Int = heardInk ?: drawn

    /** The pale background somebody picked, where the drawing lies on it, see [SceneFace.pageOf]. */
    var page: Int? = null

    /** What is [drawn] on the open ground, as it is seen on [page]. */
    fun open(drawn: Int): Int = onPage(drawn, page)

    /** The song after this one, where it is known. */
    var next: SceneCover? = null
    var nextTitle = ""
    var previousTitle = ""

    /** The pile the songs are dealt from and the card that is being drawn, where [Scene.deals]. */
    var deal: SceneDeal? = null
    var card: SceneDeal.Card? = null

    /** The icons of the four touch zones, by [ScreenQuadrant]. One that does nothing has none. */
    val zones = arrayOfNulls<SceneIcon>(ScreenQuadrant.COUNT)

    /** The user's own drawings of play and pause, for a scene that shows them. */
    var marks: TransportMorph? = null

    /** What a stream says in the place of the time. */
    var live = "LIVE"

    /** The time of day as text, or null when the clock is off. */
    var clock: String? = null
        set(value) {
            if (value == field) return
            field = value
            minuteOfDay = value?.let(::minuteOfDay) ?: 0
        }

    /** The colour chosen for the clock, for a scene that draws it by itself. */
    var clockInk = ScenePen.WHITE

    /** [clock] as a number, for hands. A clock of twelve hours starts again at noon. */
    var minuteOfDay = 0
        private set
    var showTitle = true
    var showArtist = true
    var showTime = true

    /** Whether the [Scene.buttons] can be seen. */
    var showButtons = true

    /** The families of the title and the clock, for the always-on version. */
    var titleFamily = AppSceneFonts.GOOGLE_SANS
    var clockFamily = AppSceneFonts.GOOGLE_SANS

    lateinit var colors: SceneColors

    /** What the always-on version is drawn in, and how strong. */
    var ink = ScenePen.WHITE
    var brightness = 1f
    var showProgress = true

    fun ink(alpha: Float): Int = SceneColors.faded(ink, alpha * brightness)

    /** What the title is written in there. It was half as bright as it could be, which at a glance is
     *  not enough for the one thing somebody looks for. */
    val titleInk: Int get() = ink(TITLE)

    /** What stands by the time there. */
    var clockNotes = AodClockNotes.NONE

    /** Whether the playback buttons are wanted there, see [Scene.alwaysOnButtons]. */
    var showTransport = false

    /**
     * The time as written: how much was heard where [drawnUp] or the user says so, how much is left
     * otherwise, with the length after it or without the minus where the user chose that. A stream
     * has only the first.
     *
     * @param withLength false for a drawing that writes the length somewhere of its own, or has
     *   room for one number only: the position stands alone there.
     */
    fun time(drawnUp: Boolean, withLength: Boolean = true): String = TrackTimeFormat.readout(
            if (!withLength && timeCount.withLength) TrackTimeFormat.Count.ELAPSED else timeCount,
            positionMs, if (progress == null) 0L else durationMs,
            drawn = if (drawnUp) TrackTimeFormat.Count.ELAPSED else TrackTimeFormat.Count.REMAINING)

    /** How much of the song has been heard, with a stream at the end of its road. */
    val heard: Float get() = if (showHeard) progress ?: 1f else rest

    /** How much of a cover cut as a moon is lit. It stands still where nothing says how far the song is. */
    val moonHeard: Float get() = if (isMessage || !showHeard) MoonPhase.RESTING else progress ?: MoonPhase.RESTING

    /**
     * How fast something moves that covers [length] dp in the course of the song, for [Scene.speed].
     * A very short song has to do with a few frames a second.
     */
    fun pace(length: Float): Float =
            if (!playing || isMessage || progress == null || durationMs <= 0L) 0f
            else minOf(length * 1000f / durationMs, 4f)

    companion object {
        private const val TITLE = .7f

        /** Read from the text, so that hands and digits always agree, in any digits it is written in. */
        internal fun minuteOfDay(clock: String): Int {
            var hours = -1
            var number = -1
            for (index in 0..clock.length) {
                val digit = if (index < clock.length) Character.digit(clock[index], 10) else -1
                if (digit >= 0) {
                    number = maxOf(number, 0) * 10 + digit
                } else if (number >= 0) {
                    if (hours >= 0) return hours * 60 + number
                    hours = number
                    number = -1
                }
            }
            return 0
        }
    }
}

/**
 * A line of ordinary text and the room it has. The family and the weight are settings, and what a
 * scene was designed with is their default ([SceneFaces]).
 */
data class SceneLine(
        val part: Part,
        /** What it says where the scene decides that, as with the time. */
        val text: String? = null,
        /** The baseline of its last line. */
        val y: Float,
        val size: Float,
        val color: Int,
        /** The widest it may be. */
        val width: Float,
        /** The highest it may reach, which is what stops the size setting. */
        val top: Float,
        val x: Float = SceneMath.CENTER,
        val side: Side = Side.CENTER,
        val lines: Int = 1,
        /** Nothing is written smaller than this. */
        val min: Float = if (part == Part.TITLE) 12f else 10f,
        /** Whether a paused song shows a small triangle before this line. */
        val marksPause: Boolean = false
) {
    enum class Part { TITLE, ARTIST, CLOCK, TIME }

    /** Where [x] is on the line. */
    enum class Side { START, CENTER, END }

    /**
     * The size to write it in on a screen where one dp of the drawing is [scale] dp, before the
     * user's own [setting] is applied. That one stops where the letters would reach above [top].
     */
    fun sizeAt(scale: Float, setting: Float): Float {
        val tallest = (y - top) / (ABOVE_BASELINE + (lines - 1) * LINE_HEIGHT)
        return minOf(maxOf(size * scale, min), tallest * scale / setting)
    }

    /**
     * What is left of its size for a clock or a time that is [written] dp wide on the screen, which
     * has no other way to stay in the [width] of this line. The title and the artist have theirs.
     */
    fun fit(written: Float, scale: Float): Float = if (written <= width * scale) 1f else width * scale / written

    /**
     * This line with its time as [family], a key of the font picker, can write it. A line with a
     * letter its font lacks is drawn whole in Google Sans, so a family without a minus sign gets a
     * hyphen.
     */
    fun timedIn(family: String?): SceneLine =
            if (part != Part.TIME || text == null || family !in WITHOUT_MINUS) this
            else copy(text = text.replace('−', '-'))

    /**
     * The colour of the clock where the settings make it [chosen]. The white it starts with is lost
     * on a scene that brings light paper, and there it takes the ink this line is written in.
     */
    fun clockIn(chosen: Int): Int =
            if ((chosen or OPAQUE) != Legibility.WHITE || Legibility.prefersDarkInk(color or OPAQUE)) chosen
            else (color and 0x00FFFFFF) or (chosen and OPAQUE)

    companion object {
        private const val OPAQUE = 0xFF000000.toInt()
        private val WITHOUT_MINUS = setOf("acme", "press_start_2p", "russo_one", "silkscreen")

        /** How far capital letters rise above the baseline, with room for an accent. */
        private const val ABOVE_BASELINE = .8f
        private const val LINE_HEIGHT = 1.15f

        /**
         * The triangle before the line of a paused song, in parts of the size of its letters: the
         * middle of it, how far it is from the text and above the baseline, and how far both of
         * them move so that together they are where the text alone was.
         */
        const val MARK = .36f
        const val MARK_BEFORE = MARK * 1.65f
        const val MARK_ABOVE = .35f
        const val MARK_SHIFT = MARK * 1.1f
    }
}

/**
 * The title with the artist under it, both half way between [top] and [bottom] however many lines
 * the title takes. It breaks before it shrinks, so a short one stays large.
 */
data class SceneBlock(
        val top: Float,
        val bottom: Float,
        /** The widest a line of the title may be. The artist gets a little less, being lower. */
        val width: Float,
        val title: Float,
        val titleColor: Int,
        /** The size a long title stops shrinking at. */
        val smallest: Float,
        val lines: Int,
        val artist: Float,
        val artistColor: Int,
        val x: Float = SceneMath.CENTER,
        /** Where [x] is on both. */
        val side: SceneLine.Side = SceneLine.Side.CENTER,
        /** From one line of the title to the next, in parts of its size. */
        val leading: Float = LEADING
) {
    /** What is written, in dp of the drawing. A size of 0 is a line that is not there. */
    class Written(
            val title: Float, val lines: List<String>, val titleY: Float,
            val artist: Float, val artistY: Float
    )

    /**
     * Breaks and places [title] and an artist, or null for the ones that are off. [mode] is what
     * the user chose for a title that does not fit. [titleSetting] and [artistSetting] are their
     * sizes for the two, and [scale] is how large one dp of the drawing is. [width] measures the
     * title in dp of the drawing.
     */
    fun write(
            title: String?, hasArtist: Boolean, mode: String, scale: Float,
            titleSetting: Float, artistSetting: Float, width: (text: String, size: Float) -> Float
    ): Written {
        val least = maxOf(smallest, WatchTextSize.MIN_TITLE_SP / scale)
        val height = bottom - top
        // The artist may grow until one line of the title is left.
        val tallest = (height - if (title == null) 0f else least * leading) / UNDER
        val artistSize = if (!hasArtist) 0f
                else minOf(maxOf(artist, WatchTextSize.MIN_SP / scale) * artistSetting, tallest)
        val fitted = title?.let {
            val room = height - artistSize * UNDER
            val wanted = maxOf(this.title * titleSetting, least * minOf(titleSetting, 1f))
            val floor = minOf(wanted, least)
            val single = minOf(wanted, room / leading)
            when {
                TitleTextMode.isMarquee(mode) -> TextFit.Fitted(single, listOf(it))
                TitleTextMode.isShrink(mode) -> fit(it, single, floor, 1, room, width)
                else -> when (val wrapped = TitleTextMode.wrapLines(mode)) {
                    null -> fit(it, wanted, floor, lines, room, width)
                    else -> {
                        // It keeps its size, unless a word or one of its lines would have no room.
                        val most = minOf(wrapped, lines)
                        val size = TextFit.sizeForWords(it, minOf(wanted, maxOf(room / (leading * most), floor)),
                                floor, this.width, width = width)
                        fit(it, size, size, most, room, width)
                    }
                }
            }
        }
        val titleSize = fitted?.size ?: 0f
        val lines = fitted?.lines.orEmpty()
        // Half of what is added between the lines is above the first one and half below the last.
        val added = titleSize * (leading - LEADING) / 2f
        val start = (top + bottom - titleSize * leading * lines.size - artistSize * UNDER) / 2f
        val under = start + titleSize * leading * lines.size
        return Written(titleSize, lines, under - titleSize * (LEADING - ABOVE) - added, artistSize,
                under + artistSize * ARTIST_BELOW)
    }

    private fun fit(
            text: String, largest: Float, smallest: Float, most: Int, room: Float,
            width: (String, Float) -> Float
    ) = TextFit.fit(text, largest, smallest, most, room, leading, width = width) { _, _ -> this.width }

    companion object {
        /** What [leading] is where nothing else is said. */
        const val LEADING = 1.07f

        /** How much narrower than the title the artist has to be. */
        const val ARTIST_WIDTH = .94f
        private const val ABOVE = .8f
        private const val UNDER = 1.3f
        private const val ARTIST_BELOW = .98f
    }
}
