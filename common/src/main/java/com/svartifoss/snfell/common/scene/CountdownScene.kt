package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.ColorMatrix
import android.graphics.ColorMatrixColorFilter
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Shader
import com.svartifoss.snfell.common.WatchTypography
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * The time that is left, as large as the glass allows. The cover drains out of it from the top, like
 * water out of a tank. The title and artist can follow the sides or sit above or below the digits.
 */
internal object CountdownScene : Scene() {
    private const val GAP = 4f
    private const val ROW_HEIGHT = 77f
    private const val ROW_WIDTH = 112f

    private const val AROUND = 95f

    /** 148 dp along that circle. */
    private const val SPAN = 89f
    private const val LEFT = 180f
    private const val RIGHT = 0f

    /** From this many minutes on, there are hours and minutes instead. */
    private const val LONG = 100

    private val DIGITS = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 900, 88f, 144f), 112f, -2.4f)

    /** What lies under the digits: they are made of the cover, and over the same cover nothing else
     *  would tell them from it. On the black they are drawn for, it is not to be seen. */
    private val UNDER = LetterEffects(shadow = BLACK, shadowBlur = 6f)
    private val TITLE = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 700), 17f, .3f)
    private val ARTIST = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 500), 15f, .3f)

    /**
     * [designed] digits in [font], at the size at which two of them take the room that the drawn ones
     * do. Without that, a wide family would run off the glass and a narrow one would leave it empty.
     */
    private fun digitsIn(pen: ScenePen, designed: Lettering, font: SceneFont): Lettering {
        val drawn = pen.inkOf("88", designed.font)
        val other = pen.inkOf("88", font)
        if (other.width <= 0f || other.above <= 0f) return designed
        return Lettering(font, designed.size * minOf(drawn.width / other.width, drawn.above / other.above),
                designed.tracking)
    }

    /** The sides are arcs. Top and bottom are horizontal, with room below for the clock. */
    internal class Layout(type: SceneTypes, private val showTitle: Boolean, private val showArtist: Boolean) {
        private fun position(value: String, fallback: String) = when (value) {
            "left", "right", "top", "bottom" -> value
            else -> fallback
        }

        val title = position(type.countdownTitlePosition, "left")
        val artist = position(type.countdownArtistPosition, "right")
        val together = showTitle && showArtist && title == artist
        private fun has(edge: String) = (showTitle && title == edge) || (showArtist && artist == edge)

        // When the two lines share a side, the title stays outside the artist. On a horizontal
        // edge the title is always read first, including at the bottom.
        val titleY = if (title == "top") 25f else if (together) 163f else 183f
        val artistY = if (artist == "bottom") 183f else if (together) 45f else 25f
        val rowWidth = if (together && (title == "left" || title == "right")) 84f else ROW_WIDTH
        val rowHeight = minOf(ROW_HEIGHT,
                if (has("top")) CENTER - GAP / 2f - (if (together) 45f else 25f) - 13f else ROW_HEIGHT,
                if (has("bottom")) (if (together) 163f else 183f) - 13f - CENTER - GAP / 2f else ROW_HEIGHT)
    }

    /** Fit the chosen font once per song. No measuring or shortening on animation frames. */
    private class Label(
            pen: ScenePen, text: String, letters: Lettering, place: String, y: Float,
            inner: Boolean, minimum: Float
    ) {
        private val curved = place == "left" || place == "right"
        private val arc = if (curved) ArcText(pen, text, letters,
                if (inner) 72f else AROUND, if (place == "left") LEFT else RIGHT, SPAN, minimum) else null
        private val room = if (y == 25f) 94f else if (y == 183f) 122f else 142f
        private val ink = if (curved) null else pen.inkOf(text, letters.font)
        private val fitting = if (ink == null) letters else pen.fitted(text,
                letters.sized(minOf(letters.size, 17f / (ink.above + ink.below).coerceAtLeast(.1f))), room, minimum)
        private val line = if (curved) "" else pen.cut(text, fitting, room)
        private val baseline = if (ink == null) y else y + (ink.above - ink.below) * fitting.size / 2f

        fun draw(pen: ScenePen, color: Int) {
            if (arc != null) arc.draw(pen, color) else pen.text(line, CENTER, baseline, fitting, color)
        }
    }

    /** A common size and baseline for every digit, including families with old-style figures. */
    internal class Rows(
            font: SceneFont, time: SceneType, width: Float, above: Float, below: Float, layout: Layout
    ) {
        private val tracking = DIGITS.tracking / DIGITS.size + time.trackingEm
        private val size = minOf(layout.rowHeight / (above + below), layout.rowWidth / (width + tracking.coerceAtLeast(0f))) *
                time.scale.coerceIn(.5f, 1f)
        val letters = Lettering(font, size, tracking * size)
        val top = CENTER - GAP / 2f - (above + below) * size
        val bottom = SIZE - top
        val upper = CENTER - GAP / 2f - below * size
        val lower = CENTER + GAP / 2f + above * size
    }

    private fun rows(pen: ScenePen, time: SceneType, layout: Layout): Rows {
        val font = time.font(DIGITS.font)
        val digits = (0..9).map { pen.inkOf(it.toString(), font) }
        val width = maxOf(digits.maxOf { it.width } * 2f, pen.inkOf("88", font).width, .1f)
        return Rows(font, time, width, digits.maxOf { it.above }.coerceAtLeast(.1f),
                digits.maxOf { it.below }.coerceAtLeast(0f), layout)
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Tank(song, pen)

    private class Tank(song: SceneSong, pen: ScenePen) : Prepared() {
        private val filled = filling(song, pen, paused = false)
        private val still = filling(song, pen, paused = true)
        private val dark = song.colors.m[16]
        private val time = song.type.time
        private val layout = Layout(song.type, song.showTitle, song.showArtist)
        private val rows = rows(pen, time, layout)
        private val digits = rows.letters
        private val under = Lettering(digits.font, digits.size, digits.tracking, UNDER)
        private val upper = rows.upper
        private val lower = rows.lower
        private val title = Label(pen, song.type.title.said(song.title),
                song.type.title.lettering(TITLE, most = 1.2f), layout.title, layout.titleY,
                inner = false, minimum = SceneMath.LEAST_TITLE)
        private val artist = Label(pen, song.type.artist.said(song.artist),
                song.type.artist.lettering(ARTIST, most = 1.2f), layout.artist, layout.artistY,
                inner = layout.together, minimum = SceneMath.LEAST_TEXT)
        private val titleInk = song.type.title.ink(song.titleInk ?: song.open(WHITE))
        private val artistInk = song.type.artist.ink(song.artistInk ?: song.open(song.colors.m[80]))

        // The digits change once a second, and a frame that shows the same ones makes no new text.
        private var number = -1
        private var above = ""
        private var below = ""

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val said = numberOf(now)
            if (said != number) {
                number = said
                above = digits(said / 100)
                below = digits(said % 100)
            }
            if (now.isMessage) {
                pen.text(above, CENTER, upper, digits, dark)
                pen.text(below, CENTER, lower, digits, dark)
                return
            }
            if (now.showTime) digits(pen, now)
            if (now.showTitle) title.draw(pen, titleInk)
            if (now.showArtist) artist.draw(pen, artistInk)
        }

        private fun digits(pen: ScenePen, now: SceneMoment) {
            pen.text(above, CENTER, upper, under, faded(BLACK, time.alpha))
            pen.text(below, CENTER, lower, under, faded(BLACK, time.alpha))
            if (now.countdownDrain && now.showHeard && now.progress != null) {
                val cover = if (now.flow < .5f) still else filled
                write(pen, cover, .27f * time.alpha)
                pen.canvas.save()
                pen.canvas.clipRect(0f, lerp(rows.top, rows.bottom, now.heard), SIZE, SIZE)
                pen.through(now.heardInk)
                write(pen, cover, time.alpha)
                pen.through(null)
                pen.canvas.restore()
            } else {
                write(pen, if (now.countdownDrain && now.flow < .5f) still else filled, time.alpha)
            }
        }

        private fun write(pen: ScenePen, cover: Shader, alpha: Float) {
            pen.text(above, CENTER, upper, digits, cover, alpha)
            pen.text(below, CENTER, lower, digits, cover, alpha)
        }
    }

    /** What the digits are filled with. A paused song has no colours. */
    private fun filling(song: SceneSong, pen: ScenePen, paused: Boolean): Shader {
        val picture: Bitmap = pen.paint(song.scale) {
            val cover = song.cover?.shader(0f, 0f, SIZE, SIZE) ?: LinearGradient(0f, CENTER - ROW_HEIGHT, 0f, CENTER + ROW_HEIGHT,
                    song.colors.m[70], song.colors.m[40], Shader.TileMode.CLAMP)
            val paint = shade(cover)
            if (paused) paint.colorFilter = GREY
            canvas.drawRect(0f, 0f, SIZE, SIZE, paint)
            paint.colorFilter = null
            canvas.drawRect(0f, 0f, SIZE, SIZE,
                    fill(if (paused) faded(WHITE, .18f) else faded(song.colors.m[80], .22f)))
        }
        return BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            setLocalMatrix(Matrix().apply { setScale(1f / song.scale, 1f / song.scale) })
        }
    }

    private val GREY by lazy {
        ColorMatrixColorFilter(ColorMatrix().apply {
            setSaturation(0f)
            postConcat(ColorMatrix().apply { setScale(.8f, .8f, .8f, 1f) })
        })
    }

    /**
     * The four digits as one number: minutes and seconds, or hours and minutes for something very
     * long. What has no end shows the time of day, or how long it has been playing.
     */
    internal fun numberOf(now: SceneMoment): Int {
        if (now.isMessage) return 0
        if (now.progress == null || now.durationMs <= 0L) {
            if (now.clock != null) return pair(now.minuteOfDay)
            return pair((now.positionMs / 1000L).toInt())
        }
        if (now.countsUp == true) return pair((now.positionMs / 1000L).toInt())
        // The last second is still one.
        return pair(((now.durationMs - now.positionMs).coerceAtLeast(0L) + 999L).div(1000L).toInt())
    }

    private fun pair(amount: Int): Int {
        val shown = if (amount >= LONG * 60) amount / 60 else amount
        return (shown / 60).coerceAtMost(99) * 100 + shown % 60
    }

    private fun digits(number: Int): String = if (number < 10) "0$number" else number.toString()

    /** Whether the digits are the time of day, which is not said twice then. */
    private fun showsClock(now: SceneMoment): Boolean =
            !now.isMessage && now.clock != null && (now.progress == null || now.durationMs <= 0L)

    override fun lines(now: SceneMoment): List<SceneLine> = if (showsClock(now)) emptyList() else listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 209f, size = 13f, color = faded(WHITE, .75f),
                    width = 2f * halfWidth(209f, 6f), top = 196f, marksPause = true))

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 66f, bottom = 158f, width = 164f)

    /** The digits need four frames a second to change when they should. */
    override fun speed(now: SceneMoment): Float = if (now.playing) 2f else 0f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val foot = CENTER + 14f
        val top = foot - 57f
        val level = if (now.showProgress && !now.isMessage) lerp(top, foot, now.heard) else top
        now.clock?.let { clock ->
            pen.notes(CENTER, top - 7f)
            val drawn = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 900, 50f, 144f), 80f, 3f)
            val digits = digitsIn(pen, drawn, drawn.font.copy(family = now.clockFamily))
            for (drained in listOf(true, false)) {
                canvas.save()
                if (drained) canvas.clipRect(0f, 0f, SIZE, level) else canvas.clipRect(0f, level, SIZE, SIZE)
                pen.outline(clock, CENTER, foot, digits, now.ink(if (drained) .34f else .8f), 1.3f)
                canvas.restore()
            }
        } ?: run {
            canvas.drawLine(CENTER - 80f, foot, CENTER + 80f, foot, pen.stroke(now.ink(.3f), 1.2f))
            if (now.showProgress && !now.isMessage) {
                canvas.drawLine(CENTER - 80f + 160f * now.heard, foot, CENTER + 80f, foot, pen.stroke(now.ink(.85f), 1.6f))
            }
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 42f, Lettering(SceneFont(now.titleFamily, 500), 15f),
                    now.titleInk, 160f, SceneMath.LEAST_TITLE)
        }
    }
}
