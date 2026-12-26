package com.svartifoss.snfell.common.scene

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

    /**
     * The always-on version: outlines on black, in [SceneMoment.ink]. It draws its own text, and
     * shows no pictures.
     */
    abstract fun drawAlwaysOn(pen: ScenePen, now: SceneMoment)

    /**
     * How fast the drawing moves, in dp a second, which decides how often it is drawn. A song and a
     * still screen need one frame for each pixel of movement and no more.
     */
    abstract fun speed(now: SceneMoment): Float

    /** What was made for one song at one size. */
    abstract class Prepared {
        abstract fun draw(pen: ScenePen, now: SceneMoment)
    }
}

/** What [Scene.prepare] works from. Two that are equal give the same pictures. */
data class SceneSong(
        val title: String,
        val artist: String,
        val cover: SceneCover?,
        val colors: SceneColors,
        /** Pixels per dp of the drawing. */
        val scale: Float
)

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

    /** The time of day as text, or null when the clock is off. */
    var clock: String? = null
    var showTitle = true
    var showArtist = true
    var showTime = true

    /** The families of the title and the clock, for the always-on version. */
    var titleFamily = AppSceneFonts.GOOGLE_SANS
    var clockFamily = AppSceneFonts.GOOGLE_SANS

    lateinit var colors: SceneColors

    /** What the always-on version is drawn in, and how strong. */
    var ink = ScenePen.WHITE
    var brightness = 1f
    var showProgress = true

    fun ink(alpha: Float): Int = SceneColors.faded(ink, alpha * brightness)

    /** How much of the song has been heard, with a stream at the end of its road. */
    val heard: Float get() = progress ?: 1f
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

    companion object {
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
