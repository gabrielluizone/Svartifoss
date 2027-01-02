package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import kotlin.math.roundToInt

/**
 * The screen of an old terminal. The cover is drawn in letters behind the text, the song is a bar
 * of hashes, and a cursor blinks while it plays.
 */
internal object ConsoleScene : Scene() {
    private const val BAR = 14
    private const val LEFT = 24f
    private const val PROMPT_Y = 62f
    private const val BAR_Y = 147f
    private const val CURSOR_Y = 190f
    private const val RAMP = " .:-=+*#%@"
    const val FAMILY = "vt323"

    /** The colour of the letters: amber, moved towards the cover's. */
    fun phosphor(colors: SceneColors): Int = mix(colors.m[80], 0xFFFFB347.toInt(), .35f)

    /** The bar of the song with [filled] of its [BAR] cells full, and the share in numbers. */
    fun bar(filled: Int): String {
        val full = filled.coerceIn(0, BAR)
        return "[" + "#".repeat(full) + "-".repeat(BAR - full) + "] " +
                (full * 100 / BAR).toString().padStart(3) + "%"
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Console(song, pen)

    private class Console(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ink = phosphor(song.colors)
        private val art = art(song, pen, ink)
        private val glass = glass(song, pen)
        private val letters = Lettering(SceneFont(FAMILY), 15f)
        private val prompt = "\$ now-playing --watch"
        private var filled = -1
        private var written = ""

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val ink = now.open(ink)
            if (now.ground) pen.canvas.drawColor(mix(0xFF050403.toInt(), song6, .4f))
            if (now.details) pen.picture(art, alpha = .2f)
            pen.text(prompt, LEFT - 4f, PROMPT_Y, letters, faded(ink, .7f), Paint.Align.LEFT)
            if (now.isMessage) return
            val cells = (now.heard.coerceIn(0f, 1f) * BAR).roundToInt()
            if (cells != filled) {
                filled = cells
                written = bar(cells)
            }
            if (now.showHeard) pen.text(written, LEFT - 2f, BAR_Y, letters.sized(16f), now.lit(ink), Paint.Align.LEFT)
            val shown = !now.playing || !now.decorated || (now.seconds * 2f).toInt() % 2 == 0
            pen.text(if (now.playing) "\$" else "\$ paused", LEFT + 26f, CURSOR_Y, letters, ink, Paint.Align.LEFT)
            if (shown) {
                val after = LEFT + 26f + pen.widthOf(if (now.playing) "\$ " else "\$ paused ", letters)
                pen.canvas.drawRect(after, CURSOR_Y - 11f, after + 7f, CURSOR_Y + 1f, pen.fill(ink))
            }
        }

        private val song6 = song.colors.m[6]

        override fun drawOver(pen: ScenePen, now: SceneMoment) {
            if (now.details) pen.picture(glass)
        }
    }

    override val drawsOver: Boolean get() = true

    /** The cover in letters, lighter letters where it is light. */
    private fun art(song: SceneSong, pen: ScenePen, ink: Int): Bitmap {
        val colors = stillCover(song, pen).colors(40)
        return pen.paint(song.scale) {
            val small = Lettering(SceneFont(FAMILY), 7f)
            for (row in 0 until 30) for (column in 0 until 40) {
                val light = lightOf(colors[(row * 40 / 30).coerceIn(0, 39) * 40 + column])
                val letter = RAMP[(light * 10f).toInt().coerceIn(0, 9)]
                if (letter != ' ') text(letter.toString(), 6f + column * 5.3f, 9f + row * 7.2f, small, ink)
            }
        }
    }

    /** Scan lines and the dark curve of the tube, over everything, the text too. */
    private fun glass(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        var y = 0f
        while (y < SIZE) {
            canvas.drawRect(0f, y, SIZE, y + .8f, fill(faded(BLACK, .22f)))
            y += 2f
        }
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, CENTER, RADIUS,
                intArrayOf(faded(BLACK, 0f), faded(BLACK, 0f), faded(BLACK, .65f)), floatArrayOf(0f, .55f, 1f),
                Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> {
        val ink = phosphor(now.colors)
        return listOf(
                SceneLine(SceneLine.Part.CLOCK, y = 40f, size = 14f, color = ink, width = 70f, top = 27f,
                        x = LEFT + 18f, side = SceneLine.Side.START),
                SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 168f, size = 15f,
                        color = faded(ink, .75f), width = 90f, top = 154f, x = LEFT + 10f, side = SceneLine.Side.START))
    }

    override fun block(now: SceneMoment) = SceneBlock(
            top = 70f, bottom = 130f, width = 150f, title = 25f, titleColor = 0xFFFFF6E8.toInt(), smallest = 16f,
            lines = 2, artist = 16f, artistColor = phosphor(now.colors), x = LEFT, side = SceneLine.Side.START)

    /** The cursor blinks twice a second, which a frame now and then shows. */
    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> 4f
        else -> now.pace(60f)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        now.clock?.let {
            pen.clock(it, CENTER, 118f, Lettering(SceneFont(now.clockFamily), 52f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line("> " + now.title, CENTER, 146f, Lettering(SceneFont(now.titleFamily), 16f), now.titleInk, 160f, min = 12f)
        }
        if (now.showProgress && !now.isMessage) {
            pen.text(bar((now.heard.coerceIn(0f, 1f) * BAR).roundToInt()), CENTER, 170f,
                    Lettering(SceneFont(FAMILY), 14f), now.ink(.55f))
        }
    }
}
