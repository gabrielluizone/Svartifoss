package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.TextCase
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.roundToInt

/**
 * A level of an old console. The cover is where it takes place, the song speaks in the dialogue box,
 * and what is left of it is how much life there is.
 */
internal object EightBitScene : Scene() {
    /** How many points wide and high the cover is, and how far apart the shades of a colour are. */
    private const val DOTS = 54
    private const val SHADE = 51

    /** The order in which the points of a small square take the next shade. */
    private val PATTERN = intArrayOf(0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5)

    private val LETTERS = Lettering(SceneFont("press_start_2p"), SceneMath.LEAST_TEXT)
    private val PAUSE = LETTERS.sized(17f)
    private val INSIDE = 0xFF0A0A12.toInt()

    private const val LEFT = 22f
    private const val TOP = 121f
    private const val WIDTH = 181f
    private const val HEIGHT = 54f

    /** The corners of a box are cut by one point, which is also how thick its line is. */
    private const val POINT = 2.1f
    private const val TAG = 18.5f

    private const val LIFE = 65.5f
    private const val LIFE_TOP = 33f
    private const val LIFE_WIDTH = 108f
    private const val LIVES = 14
    private val GOOD = 0xFF58D854.toInt()
    private val FAIR = 0xFFF8B800.toInt()
    private val BAD = 0xFFF83800.toInt()

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Level(song, pen)

    private class Level(song: SceneSong, pen: ScenePen) : Prepared() {
        private val picture = pen.paint(song.scale) { level(song) }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            pen.picture(picture)
            val left = lifeOf(now)
            for (life in 0 until livesOf(left)) {
                val x = LIFE + 1f + life * STEP
                canvas.drawRect(x, LIFE_TOP + 1.2f, x + STEP - 1.4f, LIFE_TOP + 6.8f, pen.fill(when {
                    left > .5f -> GOOD
                    left > .2f -> FAIR
                    else -> BAD
                }))
            }
            // It waits for a button, as it always did.
            if (!now.playing || !now.decorated || (now.seconds * 2f).toInt() % 2 == 0) {
                for (row in 0 until 3) {
                    val half = 4f - row * 1.4f
                    canvas.drawRect(ARROW - half, 165.5f + row * 2f, ARROW + half, 167.5f + row * 2f, pen.fill(WHITE))
                }
            }
            if (now.flow < .5f && !now.isMessage) {
                pen.text("PAUSE", CENTER + 1.6f, 93.6f, PAUSE, BLACK)
                pen.text("PAUSE", CENTER, 92f, PAUSE, WHITE)
            }
        }
    }

    private const val STEP = (LIFE_WIDTH - 2f) / LIVES

    /** Beside the longest line there can be. */
    private const val ARROW = LEFT + WIDTH - 9.5f

    /** How much of the song is left. A stream has all its life before it. */
    internal fun lifeOf(now: SceneMoment): Float = when {
        now.isMessage -> 0f
        now.progress == null -> 1f
        else -> 1f - now.heard
    }

    /** How many pieces of the bar are there. The last one goes with the song. */
    internal fun livesOf(left: Float): Int = kotlin.math.ceil(left * LIVES - .001f).toInt().coerceIn(0, LIVES)

    private fun ScenePen.level(song: SceneSong) {
        val cover = song.cover ?: SceneCover(paint(1f, DOTS.toFloat(), DOTS.toFloat()) {
            canvas.drawRect(0f, 0f, DOTS.toFloat(), DOTS.toFloat(), shade(LinearGradient(0f, 0f, 0f, DOTS.toFloat(),
                    song.colors.m[12], song.colors.m[35], Shader.TileMode.CLAMP)))
        })
        val points = cover.colors(DOTS)
        for (index in points.indices) points[index] = dithered(points[index], index % DOTS, index / DOTS)
        // Without a filter, so that every point stays a square.
        canvas.drawBitmap(Bitmap.createBitmap(points, DOTS, DOTS, Bitmap.Config.ARGB_8888), null,
                RectF(0f, 0f, SIZE, SIZE), Paint())
        canvas.drawRect(0f, 0f, SIZE, 62f, shade(LinearGradient(0f, 0f, 0f, 62f,
                faded(BLACK, .82f), faded(BLACK, 0f), Shader.TileMode.CLAMP)))
        canvas.drawRect(0f, 186f, SIZE, SIZE, fill(faded(BLACK, .55f)))

        text("HP", 51.2f, 43.6f, LETTERS, BLACK)
        text("HP", 50f, 42.4f, LETTERS, song.colors.m[80])
        canvas.drawRect(LIFE - 1.5f, LIFE_TOP - 1.5f, LIFE + LIFE_WIDTH + 1.5f, LIFE_TOP + 9.5f, fill(WHITE))
        canvas.drawRect(LIFE, LIFE_TOP, LIFE + LIFE_WIDTH, LIFE_TOP + 8f, fill(BLACK))

        box(canvas, LEFT, TOP, WIDTH, HEIGHT, INSIDE)
        if (!song.showArtist || song.artist.isBlank()) return
        val name = song.type.artist.said(song.artist, TextCase.UPPERCASE)
        val letters = song.type.artist.lettering(LETTERS, most = 1.2f)
        val said = cut(name, letters, 150f)
        val width = widthOf(said, letters) + 13f
        val ground = mix(INSIDE, song.colors.m[40], .75f)
        box(canvas, LEFT + 9f, TOP - 11f, width, TAG, ground)
        text(said, LEFT + 9f + width / 2f, TOP + 4.2f, letters,
                song.type.artist.ink(Legibility.on(song.artistInk ?: WHITE, ground)))
    }

    /** A white box with cut corners, [color] inside. */
    private fun ScenePen.box(canvas: Canvas, x: Float, y: Float, width: Float, height: Float, color: Int) {
        fun cut(x: Float, y: Float, width: Float, height: Float, color: Int) {
            canvas.drawRect(x + POINT, y, x + width - POINT, y + height, fill(color))
            canvas.drawRect(x, y + POINT, x + width, y + height - POINT, fill(color))
        }
        cut(x, y, width, height, WHITE)
        cut(x + POINT, y + POINT, width - 2f * POINT, height - 2f * POINT, color)
    }

    /** [color] in the few shades of an old screen. Its neighbours make up for what is lost. */
    internal fun dithered(color: Int, x: Int, y: Int): Int {
        val lift = (PATTERN[(y and 3) * 4 + (x and 3)] / 16f - .47f) * 46f
        fun shade(shift: Int): Int =
                (((color shr shift and 0xFF) + lift) / SHADE).roundToInt().coerceIn(0, 255 / SHADE) * SHADE shl shift
        return 0xFF shl 24 or shade(16) or shade(8) or shade(0)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 10.5f, color = WHITE, width = 2f * halfWidth(13f, 4f),
                    top = 10f),
            SceneLine(SceneLine.Part.TIME, if (now.progress == null) now.live else now.time(drawnUp = true),
                    y = 203f, size = 10.5f, color = WHITE, width = 2f * halfWidth(203f, 6f), top = 188f))

    /** A message has nobody's name above it, so it takes the whole height of the box. */
    override fun block(now: SceneMoment): SceneBlock =
            if (now.isMessage) spoken(TOP + 5.5f, TOP + 55.5f, leading = 1.2f)
            else spoken(TOP + 13.5f, TOP + 56f, leading = 1.5f)

    private fun spoken(top: Float, bottom: Float, leading: Float) = SceneBlock(top, bottom, width = WIDTH - 26f,
            title = 12.5f, titleColor = WHITE, smallest = 11f, lines = 2, artist = 11f, artistColor = WHITE,
            x = LEFT + 13f, side = SceneLine.Side.START, leading = leading)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        // The arrow, twice a second.
        now.decorated -> 2f
        else -> now.pace(LIFE_WIDTH)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        now.clock?.let {
            pen.line(it, CENTER, 98f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.9f), 180f, 18f)
        }
        if (now.showProgress && !now.isMessage) {
            canvas.drawRect(LIFE, LIFE_TOP, LIFE + LIFE_WIDTH, LIFE_TOP + 8f, pen.stroke(now.ink(.5f), 1f))
            canvas.drawRect(LIFE + 2f, LIFE_TOP + 3f, LIFE + 2f + (LIFE_WIDTH - 4f) * lifeOf(now), LIFE_TOP + 5f,
                    pen.fill(now.ink(.9f)))
        }
        if (!now.showTitle) return
        canvas.drawRect(26f, 128f, 199f, 178f, pen.stroke(now.ink(.55f), 1.6f))
        val letters = Lettering(SceneFont(now.titleFamily), SceneMath.LEAST_TITLE)
        val said = TextFit.fit(now.title.uppercase(), letters.size, letters.size, 2,
                width = { text, size -> pen.widthOf(text, letters.sized(size)) }) { _, _ -> 160f }
        said.lines.forEachIndexed { index, line ->
            pen.text(line, CENTER, 159f + (index - (said.lines.size - 1) / 2f) * 19f, letters, now.ink(.7f))
        }
    }
}
