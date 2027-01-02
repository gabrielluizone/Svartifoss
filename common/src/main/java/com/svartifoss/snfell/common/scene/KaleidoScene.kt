package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RectF
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * The cover through a kaleidoscope: sixteen wedges, each a mirror of the one before. They light up
 * one by one as the song plays.
 */
internal object KaleidoScene : Scene() {
    private const val WEDGES = 16
    private const val WEDGE = 360f / WEDGES

    /** Each reaches a little into its neighbour, or black would show between them. */
    private const val OVERLAP = .25f

    /** How the cover lies behind the glass, and how fast it turns, in degrees. */
    private const val COVER_ANGLE = -31.5f
    private const val COVER_SPEED = 2.9f

    private const val HOLE = 62f

    /** The ring it is without its ground: how wide, and how far its middle is from the centre. */
    private const val BAND = 32f
    private const val BAND_RADIUS = HOLE + 1f + BAND / 2f

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Kaleido(song, pen)

    private class Kaleido(song: SceneSong, pen: ScenePen) : Prepared() {
        private val cover = (song.cover ?: SceneCover(shards(song, pen))).shader(-46f, -88f, SIDE, SIDE)
        private val around = RectF(-RADIUS - 3f, -RADIUS - 3f, RADIUS + 3f, RADIUS + 3f)
        private val band = RectF(-BAND_RADIUS, -BAND_RADIUS, BAND_RADIUS, BAND_RADIUS)
        private val ring = faded(song.colors.m[80], .4f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            canvas.save()
            canvas.translate(CENTER, CENTER)
            val turned = COVER_ANGLE + now.seconds * COVER_SPEED % 360f
            // Without its ground the glass is a ring, with the chosen background inside and around it.
            val glass = if (now.ground) around else band
            val lies = if (now.ground) pen.shade(cover) else pen.stroke(BLACK, BAND).apply { shader = cover }
            fun wedges() {
                for (wedge in 0 until WEDGES) {
                    canvas.save()
                    canvas.rotate(wedge * WEDGE - 90f)
                    if (wedge % 2 == 1) {
                        canvas.rotate(WEDGE)
                        canvas.scale(1f, -1f)
                    }
                    // The cover turns under a wedge that stays where it is.
                    canvas.rotate(turned)
                    canvas.drawArc(glass, -turned - OVERLAP, WEDGE + 2f * OVERLAP, now.ground, lies)
                    canvas.restore()
                }
            }
            val heard = if (now.isMessage) 0f else now.heard
            // What was heard is in the colour chosen for that, and the rest in the cover's own.
            if (now.heardInk == null || heard < 1f) wedges()
            now.heardInk?.takeIf { heard > 0f }?.let { ink ->
                canvas.save()
                if (heard < 1f) canvas.clipPath(pen.shape {
                    moveTo(0f, 0f)
                    arcTo(around, -90f, heard * 360f)
                    close()
                })
                pen.through(ink)
                wedges()
                pen.through(null)
                canvas.restore()
            }
            if (heard < 1f) {
                val dark = faded(BLACK, .72f)
                canvas.drawArc(glass, heard * 360f - 90f, 360f - heard * 360f, now.ground,
                        if (now.ground) pen.fill(dark) else pen.stroke(dark, BAND))
            }
            if (now.ground) canvas.drawCircle(0f, 0f, HOLE + 2.4f, pen.fill(BLACK))
            canvas.drawCircle(0f, 0f, HOLE, pen.stroke(ring, 1f))
            canvas.restore()
        }
    }

    private const val SIDE = 205f

    /** Without a cover it is a heap of coloured glass, in the dark tones of the colours. */
    private fun shards(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale * .7f, SIDE, SIDE) {
        val random = SongRandom.of(song.title, song.artist)
        val colors = song.colors
        val tones = intArrayOf(colors.m[30], colors.s[35], colors.m[45], colors.t[30], colors.m[20], colors.s[25],
                colors.m[55], colors.t[45])
        canvas.drawRect(0f, 0f, SIDE, SIDE, fill(colors.m[20]))
        for (piece in 0 until 42) {
            val x = random.next() * SIDE
            val y = random.next() * SIDE
            val size = 22f + random.next() * 34f
            val turned = random.next() * 2f * PI.toFloat()
            canvas.drawPath(shape {
                moveTo(x + size * cos(turned), y + size * sin(turned))
                lineTo(x + size * cos(turned + 2.3f), y + size * sin(turned + 2.3f))
                lineTo(x + size * cos(turned + 3.9f), y + size * sin(turned + 3.9f))
                close()
            }, fill(faded(tones[piece % tones.size], .86f)))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = CENTER - 39f, size = 13f, color = faded(WHITE, .7f),
                    width = 66f, top = CENTER - 53f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = CENTER + 50f, size = 11.5f,
                    color = faded(WHITE, .55f), width = 68f, top = CENTER + 38f, marksPause = true))

    override fun block(now: SceneMoment) = SceneBlock(
            top = CENTER - 35f, bottom = CENTER + 37f, width = 106f, title = 21f, titleColor = WHITE,
            smallest = 14f, lines = 3, artist = 13f, artistColor = now.colors.m[80])

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated -> COVER_SPEED * PI.toFloat() / 180f * RADIUS
        now.progress != null && now.durationMs > 0L -> 2f * PI.toFloat() * RADIUS * 1000f / now.durationMs
        else -> 0f
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (wedge in 0 until WEDGES) {
            val lit = now.showProgress && !now.isMessage && wedge.toFloat() / WEDGES <= now.heard
            canvas.save()
            canvas.rotate(wedge * WEDGE, CENTER, CENTER)
            val angle = WEDGE / 2f * PI.toFloat() / 180f
            canvas.drawPath(pen.shape {
                moveTo(CENTER, CENTER - 68f)
                lineTo(CENTER + 87f * sin(angle), CENTER - 87f * cos(angle))
                lineTo(CENTER, CENTER - 105.5f)
            }, pen.stroke(now.ink(if (lit) .6f else .2f), 1f))
            canvas.restore()
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 6f, Lettering(SceneFont(now.clockFamily, 300), 38f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 27f, Lettering(SceneFont(now.titleFamily), 13f),
                    now.titleInk, 108f)
        }
    }
}
