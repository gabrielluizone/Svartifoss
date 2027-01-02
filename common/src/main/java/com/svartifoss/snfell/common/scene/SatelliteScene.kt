package com.svartifoss.snfell.common.scene

import android.graphics.Path
import android.graphics.Bitmap
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * The cover goes round once in a song and trails a ribbon of its own colours. The next cover waits
 * at the top, where the round ends.
 */
internal object SatelliteScene : Scene() {
    private const val ORBIT = 87f
    private const val COVER = 22f
    private const val NEXT = 8.5f
    private const val AROUND = 2f * PI.toFloat()

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Satellite(song, pen)

    private class Satellite(song: SceneSong, pen: ScenePen) : Prepared() {
        private val cover = song.cover ?: SceneCover(planet(song, pen))
        private val disc = CoverDisc(COVER, song.coverShape)
        private val next = CoverDisc(NEXT, song.coverShape)
        private val ground = song.coverShape?.let { CoverWindow(it, 0f, 0f, COVER).path(2.2f) }
        private val nextGround = song.coverShape?.let { CoverWindow(it, 0f, 0f, NEXT).path(2f) }
        private val ribbon = ribbon(cover)
        private val bent = FloatArray((BENDS + 1) * 4)
        private var bentTo = 0f
        private val whole = faded(song.colors.m[80], .55f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val stream = (now.progress == null || !now.showHeard) && !now.isMessage
            canvas.drawCircle(CENTER, CENTER, ORBIT, pen.stroke(if (stream) whole else faded(WHITE, .16f), 1f))
            if (now.isMessage) return

            now.next?.let {
                under(pen, nextGround, CENTER, CENTER - ORBIT, NEXT + 2f)
                next.draw(pen, it, CENTER, CENTER - ORBIT)
            }
            // A stream has no end to go to, so its cover rests at the top.
            val angle = if (stream) 0f else AROUND * (now.progress ?: 0f)
            trail(pen, angle, now.heardInk)
            val x = CENTER + ORBIT * sin(angle)
            val y = CENTER - ORBIT * cos(angle)
            under(pen, ground, x, y, COVER + 2.2f)
            disc.draw(pen, cover, x, y, heard = now.moonHeard)
            pen.pausedMark(x, y, COVER, shown = 1f - now.flow)
        }

        /** The black under a cover, which parts it from the ribbon. */
        private fun under(pen: ScenePen, outline: Path?, x: Float, y: Float, radius: Float) {
            val canvas = pen.canvas
            if (outline == null) {
                canvas.drawCircle(x, y, radius, pen.fill(BLACK))
                return
            }
            canvas.save()
            canvas.translate(x, y)
            canvas.drawPath(outline, pen.fill(BLACK))
            canvas.restore()
        }

        /** The ribbon lies straight in its picture. It is bent once and then turns with the cover. */
        private fun trail(pen: ScenePen, angle: Float, ink: Int?) {
            val length = min(angle, LONGEST)
            if (length <= 0f) return
            val canvas = pen.canvas
            if (ink != null) {
                canvas.drawArc(CENTER - ORBIT, CENTER - ORBIT, CENTER + ORBIT, CENTER + ORBIT,
                        (angle - length) * DEGREES - 90f, length * DEGREES, false, pen.stroke(ink, 2f * HALF))
                return
            }
            if (length != bentTo) bend(length)
            canvas.save()
            canvas.rotate(angle * DEGREES, CENTER, CENTER)
            canvas.drawBitmapMesh(ribbon, BENDS, 1, bent, 0, null, 0, pen.fill(BLACK))
            canvas.restore()
        }

        private fun bend(length: Float) {
            for (step in 0..BENDS) {
                val angle = -length * (1f - step.toFloat() / BENDS)
                val outer = step * 2
                val inner = outer + (BENDS + 1) * 2
                bent[outer] = CENTER + (ORBIT + HALF) * sin(angle)
                bent[outer + 1] = CENTER - (ORBIT + HALF) * cos(angle)
                bent[inner] = CENTER + (ORBIT - HALF) * sin(angle)
                bent[inner + 1] = CENTER - (ORBIT - HALF) * cos(angle)
            }
            bentTo = length
        }
    }

    /** How far behind the cover the ribbon reaches. */
    private const val LONGEST = AROUND * 205f / 360f
    private const val DEGREES = 360f / AROUND
    private const val BENDS = 48

    private const val BANDS = 44
    private const val STEPS = 96

    /** The ribbon is a little narrower than the cover. An empty row at each side softens its edges. */
    private const val HALF = COVER * .97f * (BANDS + 2) / BANDS

    /** One band for each row of the cover, in the colours near its left edge. */
    private fun ribbon(cover: SceneCover): Bitmap {
        val colors = cover.colors(BANDS)
        val pixels = IntArray(STEPS * (BANDS + 2))
        for (band in 0 until BANDS) {
            val aside = (band + .5f) / BANDS * 2f - 1f
            // The outer bands are shorter, so that it ends in a point.
            val start = .5f - .5f * sqrt(1f - aside * aside)
            val color = mix(colors[band * BANDS + BANDS / 10], colors[band * BANDS + BANDS / 4], .5f)
            for (step in 0 until STEPS) {
                val along = max(0f, ((step + .5f) / STEPS - start) / (1f - start))
                val strength = if (along < .55f) lerp(0f, .34f, along / .55f)
                        else lerp(.34f, .96f, (along - .55f) / .45f)
                pixels[(band + 1) * STEPS + step] = faded(color, strength)
            }
        }
        return Bitmap.createBitmap(pixels, STEPS, BANDS + 2, Bitmap.Config.ARGB_8888)
    }

    /** Without a cover it is a planet, whose bands are the dark tones of the colours. */
    private fun planet(song: SceneSong, pen: ScenePen): Bitmap =
            pen.paint(song.scale, 2f * COVER, 2f * COVER) {
                val random = SongRandom.of(song.title, song.artist)
                val tones = intArrayOf(song.colors.m[50], song.colors.m[30], song.colors.s[45], song.colors.m[40],
                        song.colors.t[35], song.colors.m[25])
                var y = 0f
                var band = (random.next() * tones.size).toInt()
                while (y < 2f * COVER) {
                    val height = 3f + random.next() * 6f
                    canvas.drawRect(0f, y, 2f * COVER, y + height + .5f, fill(tones[band++ % tones.size]))
                    y += height
                }
            }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = CENTER - 39f, size = 13f, color = faded(WHITE, .66f),
                    width = 66f, top = CENTER - 53f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false),
                    y = CENTER + 50f, size = 11.5f, color = faded(WHITE, .55f), width = 70f, top = CENTER + 38f))

    override fun block(now: SceneMoment) = SceneBlock(
            top = CENTER - 35f, bottom = CENTER + 37f, width = 110f, title = 23f, titleColor = WHITE,
            smallest = 14f, lines = 3, artist = 13.5f, artistColor = now.colors.m[80])

    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.progress == null || now.durationMs <= 0L) 0f
            else AROUND * (ORBIT + COVER) * 1000f / now.durationMs

    /** Closer to the middle than while it is awake, which keeps the cover off the edge. */
    private const val INNER_ORBIT = 83.5f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CENTER, INNER_ORBIT, pen.stroke(now.ink(.22f), 1f))
        if (now.showProgress && !now.isMessage) {
            val angle = AROUND * (now.progress ?: 0f)
            val x = CENTER + INNER_ORBIT * sin(angle)
            val y = CENTER - INNER_ORBIT * cos(angle)
            canvas.drawCircle(x, y, COVER, pen.fill(BLACK))
            canvas.drawCircle(x, y, COVER, pen.stroke(now.ink(.7f), 1.3f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 4f, Lettering(SceneFont(now.clockFamily, 300), 38f), now.ink(.86f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 26f, Lettering(SceneFont(now.titleFamily), 12.5f),
                    now.titleInk, 112f)
        }
    }
}
