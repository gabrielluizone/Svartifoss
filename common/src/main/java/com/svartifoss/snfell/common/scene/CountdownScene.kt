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
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * The time that is left, as large as the glass allows. The cover drains out of it from the top, like
 * water out of a tank. The title and the artist run around its two sides.
 */
internal object CountdownScene : Scene() {
    private const val UPPER = 102f
    private const val LOWER = 186.5f

    /** The top of the upper digits and the foot of the lower ones, which is where the draining ends. */
    private const val FULL = 21f
    private const val EMPTY = 187f

    private const val AROUND = 95f

    /** 148 dp along that circle. */
    private const val SPAN = 89f
    private const val LEFT = 180f
    private const val RIGHT = 0f

    /** From this many minutes on, there are hours and minutes instead. */
    private const val LONG = 100

    private val DIGITS = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 900, 88f, 144f), 112f, -2.4f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Tank(song, pen)

    private class Tank(song: SceneSong, pen: ScenePen) : Prepared() {
        private val filled = filling(song, pen, paused = false)
        private val still = filling(song, pen, paused = true)
        private val dark = song.colors.m[16]
        private val title = ArcText(pen, song.title, Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 700), 17f, .3f),
                AROUND, LEFT, SPAN, SceneMath.LEAST_TITLE)
        private val artist = ArcText(pen, song.artist, Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 500), 15f, .3f),
                AROUND, RIGHT, SPAN)
        private val titleInk = song.titleInk ?: WHITE
        private val artistInk = song.artistInk ?: song.colors.m[80]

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
                pen.text(above, CENTER, UPPER, DIGITS, dark)
                pen.text(below, CENTER, LOWER, DIGITS, dark)
                return
            }
            val cover = if (now.flow < .5f) still else filled
            write(pen, cover, .27f)
            pen.canvas.save()
            pen.canvas.clipRect(0f, lerp(FULL, EMPTY, if (now.progress == null) 0f else now.heard), SIZE, SIZE)
            write(pen, cover, 1f)
            pen.canvas.restore()
            if (now.showTitle) title.draw(pen, titleInk)
            if (now.showArtist) artist.draw(pen, artistInk)
        }

        private fun write(pen: ScenePen, cover: Shader, alpha: Float) {
            pen.text(above, CENTER, UPPER, DIGITS, cover, alpha)
            pen.text(below, CENTER, LOWER, DIGITS, cover, alpha)
        }
    }

    /** What the digits are filled with. A paused song has no colours. */
    private fun filling(song: SceneSong, pen: ScenePen, paused: Boolean): Shader {
        val picture: Bitmap = pen.paint(song.scale) {
            val cover = song.cover?.shader(0f, 0f, SIZE, SIZE) ?: LinearGradient(0f, FULL, 0f, EMPTY,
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
                    width = 2f * halfWidth(209f, 6f), top = 194f, marksPause = true))

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 66f, bottom = 158f, width = 164f)

    /** The digits need four frames a second to change when they should. */
    override fun speed(now: SceneMoment): Float = if (now.playing) 2f else 0f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val foot = CENTER + 14f
        val top = foot - 57f
        val level = if (now.showProgress && !now.isMessage) lerp(top, foot, now.heard) else top
        now.clock?.let { clock ->
            val digits = Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 900, 50f, 144f), 80f, 3f)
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
            pen.line(now.title, CENTER, CENTER + 42f, Lettering(SceneFont(WatchTypography.FLEX_FONT_KEY, 500), 15f),
                    now.ink(.6f), 160f, SceneMath.LEAST_TITLE)
        }
    }
}
