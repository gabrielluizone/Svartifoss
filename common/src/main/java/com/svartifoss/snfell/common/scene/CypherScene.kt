package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/**
 * A concrete wall in the street. The cover is a sticker slapped on it crooked, with a corner coming
 * away, the title is sprayed under it in the cover's colour and runs, and a stroke of spray paint
 * crosses the wall as the song goes on.
 */
internal object CypherScene : Scene() {
    private const val SIDE = 84f
    private const val COVER_Y = 82f
    private const val TITLE_Y = 160f
    private const val LINE_Y = 193f
    private const val LINE = 62f
    private const val DRIPS = 7

    /** The colour of the spray: the cover's, bright enough for a dark wall. */
    fun sprayOf(colors: SceneColors): Int = mix(colors.m[70], WHITE, .08f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Cypher(song, pen)

    private class Cypher(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val random = SongRandom.of(song.title, song.artist)
        private val tilt = -6f + random.next() * 4f
        private val box = RectF(CENTER - SIDE / 2f + 4f, COVER_Y - SIDE / 2f + 4f, CENTER + SIDE / 2f - 4f, COVER_Y + SIDE / 2f - 4f)
        private val cover = CoverBox(song, pen, box, 3f)
        private val sticker = cover.edge(4f)
        private val spray = sprayOf(song.colors)
        private val wall = mix(0xFF3C3B38.toInt(), song.colors.m[20], .12f)
        private val peel = Path().apply {
            val e = SIDE / 2f
            moveTo(CENTER + e - 16f, COVER_Y + e)
            lineTo(CENTER + e, COVER_Y + e - 16f)
            lineTo(CENTER + e, COVER_Y + e)
            close()
        }
        private val flap = Path().apply {
            val e = SIDE / 2f
            moveTo(CENTER + e - 16f, COVER_Y + e)
            lineTo(CENTER + e, COVER_Y + e - 16f)
            lineTo(CENTER + e - 12f, COVER_Y + e - 12f)
            close()
        }
        private val dripX = FloatArray(DRIPS)
        private val dripLong = FloatArray(DRIPS)
        private val mist = FloatArray(90)

        init {
            val room = SceneMath.halfWidth(TITLE_Y, 30f)
            for (drip in 0 until DRIPS) {
                dripX[drip] = CENTER + (random.next() - .5f) * 2f * room * .7f
                dripLong[drip] = 3f + random.next() * 9f
            }
            for (index in mist.indices) mist[index] = random.next()
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val heard = if (now.isMessage) 0f else now.heard.coerceIn(.01f, 1f)
            if (now.details) {
                // The cloud of the spray around the title, and the paint that has run from it.
                pen.glow(CENTER, TITLE_Y - 8f, 46f, spray, .16f)
                for (drip in 0 until DRIPS) {
                    val long = dripLong[drip] * (.4f + .6f * heard)
                    canvas.drawLine(dripX[drip], TITLE_Y + 2f, dripX[drip], TITLE_Y + 2f + long, pen.stroke(faded(spray, .85f), 1.1f))
                    canvas.drawCircle(dripX[drip], TITLE_Y + 2f + long, 1f, pen.fill(spray))
                }
            }
            canvas.save()
            if (cover.own) canvas.rotate(tilt, CENTER, COVER_Y)
            if (now.details) {
                canvas.save()
                canvas.translate(2f, 3f)
                canvas.drawPath(sticker, pen.fill(faded(BLACK, .35f)))
                canvas.restore()
            }
            canvas.drawPath(sticker, pen.fill(0xFFF2EFE8.toInt()))
            cover.draw(pen, now)
            if (now.details && cover.own) {
                canvas.drawPath(peel, pen.fill(mix(wall, BLACK, .15f)))
                canvas.drawPath(flap, pen.fill(0xFFD9D4C8.toInt()))
            }
            canvas.restore()
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
            if (now.isMessage) return
            val start = CENTER - LINE
            val end = lerp(start, CENTER + LINE, heard)
            if (now.details) {
                var index = 0
                var x = start
                while (x < end) {
                    canvas.drawCircle(x + mist[index % mist.size] * 2f, LINE_Y + (mist[(index + 7) % mist.size] - .5f) * 6f, .45f,
                            pen.fill(faded(WHITE, .45f)))
                    x += .45f
                    index++
                }
            }
            canvas.drawLine(start, LINE_Y, end, LINE_Y, pen.stroke(faded(WHITE, .9f), 2f, round = true))
            canvas.drawCircle(end + 2f, LINE_Y, 3.2f, pen.fill(0xFFD8D8D8.toInt()))
        }
    }

    /** Concrete with cracks in it, darker at the edge. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, fill(mix(0xFF3C3B38.toInt(), song.colors.m[20], .12f)))
        grain(3200, 13, faded(WHITE, .07f), faded(BLACK, .25f), 1.2f)
        val cracks = SongRandom(8)
        repeat(4) {
            var x = cracks.next() * SIZE
            var y = cracks.next() * SIZE
            val crack = Path().apply { moveTo(x, y) }
            repeat(7) {
                x += (cracks.next() - .5f) * 18f
                y += 4f + cracks.next() * 8f
                crack.lineTo(x, y)
            }
            canvas.drawPath(crack, stroke(faded(BLACK, .35f), .6f))
        }
        vignette(.5f, .6f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 13f, color = faded(0xFFF2EFE8.toInt(), .8f),
                    width = SceneMath.lineWidth(22f, 13f, 10f), top = 9f),
            SceneLine(SceneLine.Part.TITLE, y = TITLE_Y, size = 22f, color = sprayOf(now.colors),
                    width = SceneMath.lineWidth(TITLE_Y, 22f, 18f), top = 141f, min = 13f),
            SceneLine(SceneLine.Part.ARTIST, y = 180f, size = 12f, color = 0xFFE9E5DC.toInt(),
                    width = SceneMath.lineWidth(180f, 12f, 20f), top = 166f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 209f, size = 10f,
                    color = faded(0xFFF2EFE8.toInt(), .6f), width = SceneMath.lineWidth(209f, 10f, 8f), top = 198f))

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.isMessage) 0f else now.pace(2f * LINE)

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        now.clock?.let {
            pen.clock(it, CENTER, 100f, Lettering(SceneFont(now.clockFamily), 34f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 150f, Lettering(SceneFont(now.titleFamily), 15f), now.ink(.5f), 150f, min = 12f)
        }
        if (now.showProgress && !now.isMessage) {
            canvas.drawLine(CENTER - LINE, 170f, CENTER - LINE + 2f * LINE * now.heard.coerceIn(0f, 1f), 170f,
                    pen.stroke(now.ink(.55f), 1.6f, round = true))
        }
    }
}
