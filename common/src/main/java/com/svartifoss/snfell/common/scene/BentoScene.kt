package com.svartifoss.snfell.common.scene

import android.graphics.RectF
import android.graphics.LinearGradient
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

/**
 * Everything at a glance, each on a tile of its own: the cover, the clock, the play button and the
 * song. The playback tile also shows progress. Taps belong to the ordinary side and centre zones.
 */
internal object BentoScene : Scene() {
    private const val CORNER = 5f
    /** A veil and not a gray: on black it looks solid, and a chosen background shows through it. */
    private const val TILE = 0x1CFFFFFF

    /** The tiles reach past the glass, so that only the corners between them can be seen. */
    private const val OUTSIDE = -6f

    /** The two on the right begin here, and the play button is as high as this, under the clock. */
    private const val RIGHT = 129f
    private const val CLOCK_BOTTOM = 77f
    private const val PLAY_TOP = 81f
    private const val PLAY_BOTTOM = 148f

    /** The glass ends about here at the height of the play button, and so does the progress. */
    private const val END = SIZE - 2f

    private const val MARK = 47f
    private const val MARK_X = 174f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Tiles(song)

    private class Tiles(song: SceneSong) : Prepared() {
        /** Another cover shape stands where the tile shows of the glass. */
        private val window = song.coverShape?.let { CoverWindow(it, RectF(10f, 24f, 122f, 136f)) }
        private val outline = window?.path()
        private val cover = song.cover?.let {
            val box = window?.box
            if (box == null) it.shader(-4f, -4f, 131f, 154f) else it.shader(box.left, box.top, box.width(), box.height())
        } ?: LinearGradient(0f, 0f, 100f, 150f, song.colors.m[40], song.colors.m[12], Shader.TileMode.CLAMP)
        private val ahead = mix(BLACK, song.colors.m[40], .55f)
        private val heard = song.colors.m[80]
        private val markAhead = song.colors.m[90]
        private val markHeard = song.colors.m[12]

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (outline == null) {
                canvas.drawRoundRect(-4f, -4f, 125f, PLAY_BOTTOM, CORNER, CORNER, pen.shade(cover))
            } else {
                canvas.drawPath(outline, pen.shade(cover))
                window?.night(canvas, now.moonHeard)
            }
            canvas.drawRoundRect(OUTSIDE, 152f, SIZE - OUTSIDE, 242f, CORNER, CORNER, pen.fill(TILE))
            if (now.clock != null) {
                canvas.drawRoundRect(RIGHT, OUTSIDE, SIZE - OUTSIDE, CLOCK_BOTTOM, CORNER, CORNER, pen.fill(TILE))
            }
            val top = playTop(now)
            canvas.drawRoundRect(RIGHT, top, SIZE - OUTSIDE, PLAY_BOTTOM, CORNER, CORNER, pen.fill(ahead))
            mark(pen, now, markAhead)
            if (now.isMessage || !now.showHeard) return
            canvas.save()
            canvas.clipRect(RIGHT, top, RIGHT + (END - RIGHT) * now.heard, PLAY_BOTTOM)
            canvas.drawRoundRect(RIGHT, top, SIZE - OUTSIDE, PLAY_BOTTOM, CORNER, CORNER, pen.fill(now.lit(heard)))
            mark(pen, now, now.heardInk?.let(Legibility::ink) ?: markHeard)
            canvas.restore()
        }

        private fun mark(pen: ScenePen, now: SceneMoment, color: Int) {
            val marks = now.marks ?: return
            // The glass leaves less of the tile the higher it reaches.
            val middle = (maxOf(playTop(now), 18f) + PLAY_BOTTOM) / 2f
            pen.marks(marks, MARK_X, middle, MARK, now.flow, color)
        }
    }

    internal fun playTop(now: SceneMoment): Float = if (now.clock != null) PLAY_TOP else OUTSIDE

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, x = 163.5f, y = 59f, size = 24f, color = WHITE, width = 65f, top = 35f),
            SceneLine(SceneLine.Part.TITLE, y = 175f, size = 19f, color = WHITE, width = 2f * halfWidth(176f, 16f),
                    top = 155f),
            SceneLine(SceneLine.Part.ARTIST, y = 192f, size = 13.5f, color = now.colors.m[80],
                    width = 2f * halfWidth(193f, 16f), top = 178f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 208f,
                    size = 11.5f, color = faded(WHITE, .6f), width = 2f * halfWidth(208f, 3f), top = 195f))

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.progress == null || now.durationMs <= 0L) 0f
            else (END - RIGHT) * 1000f / now.durationMs

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        // The one edge all the tiles share, and how far the song is along it.
        val half = halfWidth(151f, 7f)
        pen.canvas.drawLine(CENTER - half, 151f, CENTER + half, 151f, pen.stroke(now.ink(.36f), 1.2f))
        if (now.showProgress && !now.isMessage) {
            pen.canvas.drawLine(CENTER - half, 151f, CENTER - half + 2f * half * now.heard, 151f,
                    pen.stroke(now.ink(.9f), 1.6f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 8f, Lettering(SceneFont(now.clockFamily), 54f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 176f, Lettering(SceneFont(now.titleFamily), 16f), now.titleInk, 160f,
                    min = SceneMath.LEAST_TITLE)
        }
    }
}
