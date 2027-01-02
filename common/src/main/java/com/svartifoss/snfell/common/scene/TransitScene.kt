package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * The queue as a line on the map of a metro. Each song is a station, and the train is where the song
 * is on its way to the next one. Where nobody knows what comes before or after, the line ends.
 */
internal object TransitScene : Scene() {
    private const val LINE = 56f
    private const val WIDE = 8f

    /** Where the song before, this one and the next have their stations. */
    private const val BEFORE = 47f
    private const val HERE = 94f
    private const val NEXT = 176f
    private const val COVER = 22f

    /** The train leaves from beside the cover and stops short of the next station. */
    private const val LEAVES = HERE + 24f
    private const val ARRIVES = NEXT - 13f

    /** The names of the other songs begin here, and those of this one further from its cover. */
    private const val NAMES = LINE + 15f
    private const val TEXT = LINE + COVER + 11f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Line(song, pen)

    private class Line(song: SceneSong, pen: ScenePen) : Prepared() {
        private val heard = song.colors.m[60]
        private val ahead = mix(BLACK, heard, .42f)
        private val cover = song.cover ?: SceneCover(sign(song, pen))
        private val disc = CoverDisc(COVER, song.coverShape)
        private val ring = song.coverShape?.let { CoverWindow(it, LINE, HERE, COVER).path(3.6f) }
        private val gap = song.coverShape?.let { CoverWindow(it, LINE, HERE, COVER).path(1f) }
        private val from = Path().apply {
            moveTo(LINE + 34f, -2f)
            lineTo(LINE + 34f, 2f)
            lineTo(LINE, 36f)
            lineTo(LINE, HERE)
        }
        private val on = Path().apply {
            moveTo(LINE, NEXT)
            lineTo(LINE, 192f)
            lineTo(LINE + 36f, 228f)
        }
        private val before = SceneLabel(Lettering(song.type.title.face(BEFORE_NAME.font), BEFORE_NAME.size), 118f)
        private val next = SceneLabel(Lettering(song.type.title.face(NEXT_NAME.font), NEXT_NAME.size), 112f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val hasBefore = now.isMessage || now.previousTitle.isNotEmpty()
            val hasNext = now.isMessage || now.nextTitle.isNotEmpty()
            if (hasBefore) canvas.drawPath(from, pen.stroke(ahead, WIDE))
            if (hasNext) canvas.drawPath(on, pen.stroke(ahead, WIDE))
            canvas.drawRect(LINE - WIDE / 2f, HERE, LINE + WIDE / 2f, NEXT, pen.fill(ahead))
            // A stream goes nowhere, so its train waits.
            val train = lerp(LEAVES, ARRIVES, if (now.isMessage) 0f else now.progress ?: 0f)
            val heard = now.lit(heard)
            if (!now.isMessage && now.showHeard) canvas.drawRect(LINE - WIDE / 2f, HERE, LINE + WIDE / 2f, train, pen.fill(heard))

            if (hasBefore) station(pen, BEFORE, 5f, faded(WHITE, .55f))
            if (hasNext) {
                station(pen, NEXT, 6.4f, WHITE)
            } else {
                canvas.drawRoundRect(LINE - 11f, NEXT - 2.6f, LINE + 11f, NEXT + 2.6f, 2.6f, 2.6f, pen.fill(WHITE))
            }
            if (ring == null || gap == null) {
                canvas.drawCircle(LINE, HERE, COVER + 3.6f, pen.fill(WHITE))
                canvas.drawCircle(LINE, HERE, COVER + 1f, pen.fill(BLACK))
            } else {
                canvas.drawPath(ring, pen.fill(WHITE))
                canvas.drawPath(gap, pen.fill(BLACK))
            }
            disc.draw(pen, cover, LINE, HERE, heard = now.moonHeard)
            if (now.isMessage) return

            pen.pausedMark(LINE, HERE, COVER, shown = 1f - now.flow)
            if (now.showHeard) {
                canvas.drawRoundRect(LINE - 6.6f, train - 10f, LINE + 6.6f, train + 10f, 4.4f, 4.4f, pen.fill(WHITE))
                canvas.drawRoundRect(LINE - 4.2f, train + 2.2f, LINE + 4.2f, train + 7f, 1.4f, 1.4f, pen.fill(heard))
                canvas.drawRoundRect(LINE - 4.2f, train - 7.2f, LINE + 4.2f, train - .2f, 1.4f, 1.4f,
                        pen.fill(faded(BLACK, .78f)))
            }
            val name = now.open(WHITE)
            before.draw(pen, now.previousTitle, NAMES, BEFORE + 4.4f, faded(name, .5f), Paint.Align.LEFT)
            next.draw(pen, now.nextTitle, NAMES, NEXT + 4.8f, faded(name, .86f), Paint.Align.LEFT)
        }

        private fun station(pen: ScenePen, y: Float, radius: Float, color: Int) {
            pen.canvas.drawCircle(LINE, y, radius, pen.fill(BLACK))
            pen.canvas.drawCircle(LINE, y, radius, pen.stroke(color, 2.4f))
        }
    }

    private val BEFORE_NAME = Lettering(SceneFont("inter", 500, opticalSize = 14f), 12f)
    private val NEXT_NAME = Lettering(SceneFont("inter", 600, opticalSize = 14f), 14f)

    /** Without a cover the station has a plain sign in the colours of its line. */
    private fun sign(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale, 2f * COVER, 2f * COVER) {
        canvas.drawRect(0f, 0f, 2f * COVER, 2f * COVER, shade(LinearGradient(0f, -1f, 0f, 2f * COVER + 1f,
                song.colors.m[35], song.colors.m[12], Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, x = CENTER + 18f, y = 22f, size = 12.5f, color = faded(WHITE, .72f),
                    width = 54f, top = 9f),
            // It stays beside the train, but between the names of the two songs.
            // It counts down without a sign, as the minutes to a station do, unless chosen otherwise.
            SceneLine(SceneLine.Part.TIME,
                    if (now.timeCount.withLength || now.timeCount == TrackTimeFormat.Count.REMAINING) {
                        now.time(drawnUp = false)
                    } else {
                        TrackTimeFormat.format(
                                if (now.countsUp == true) now.positionMs else now.durationMs - now.positionMs)
                    },
                    x = NAMES, side = SceneLine.Side.START,
                    y = (lerp(LEAVES, ARRIVES, if (now.showHeard) now.progress ?: 0f else .5f) + 4.4f).coerceIn(BLOCK_BOTTOM + 14f, NEXT - 11f),
                    size = 12f, color = faded(WHITE, .72f), width = 90f, top = BLOCK_BOTTOM))

    private const val BLOCK_BOTTOM = 128f

    override fun block(now: SceneMoment) = SceneBlock(
            top = 60f, bottom = BLOCK_BOTTOM, width = 116f, title = 21f, titleColor = WHITE, smallest = 14f,
            lines = 2, artist = 13f, artistColor = now.colors.m[80], x = TEXT, side = SceneLine.Side.START)

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.progress == null || now.durationMs <= 0L) 0f
            else (ARRIVES - LEAVES) * 1000f / now.durationMs

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawLine(LINE, 30f, LINE, 194f, pen.stroke(now.ink(.4f), 1.2f))
        for (y in floatArrayOf(HERE, NEXT)) {
            canvas.drawCircle(LINE, y, 7f, pen.fill(BLACK))
            canvas.drawCircle(LINE, y, 7f, pen.stroke(now.ink(.8f), 1.4f))
        }
        pen.reaches(NEXT + 8f)
        if (now.showProgress && !now.isMessage) {
            canvas.drawCircle(LINE, lerp(HERE + 12f, NEXT - 12f, now.progress ?: 0f), 3f, pen.fill(now.ink(1f)))
        }
        now.clock?.let {
            pen.clock(it, LINE + 18f, HERE - 16f, Lettering(SceneFont(now.clockFamily, 300), 32f), now.ink(.9f),
                    Paint.Align.LEFT)
        }
        if (!now.showTitle) return
        pen.line(now.title, LINE + 18f, HERE + 6f, Lettering(SceneFont(now.titleFamily, 600), 16f), now.ink(.75f),
                120f, min = SceneMath.LEAST_TITLE, align = Paint.Align.LEFT)
        if (now.nextTitle.isEmpty() || now.isMessage) return
        pen.line(now.nextTitle, LINE + 18f, NEXT + 5f, Lettering(SceneFont(now.titleFamily, 500), 13f),
                now.ink(.5f), 104f, min = SceneMath.LEAST_TEXT, align = Paint.Align.LEFT)
    }
}
