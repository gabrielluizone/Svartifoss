package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.sin

/**
 * An instant photo lying on a table, with the next song's under it. The photo develops in the first
 * seconds of the song, and the title is written by hand on its margin.
 */
internal object InstantScene : Scene() {
    private const val CARD_Y = 104f
    private const val WIDE = 124f
    private const val TALL = 152f
    private const val PHOTO = 108f
    private const val EDGE = 8f
    private const val SHADOW = 10f
    private const val TILT = -4f
    private const val UNDER_TILT = 9f

    /** The paper, which does not follow the cover: the text written on it is always dark. */
    const val PAPER = 0xFFF3EFE6.toInt()
    const val PEN = 0xFF26221D.toInt()

    /** How long a photo takes to develop, in milliseconds of the song. */
    const val DEVELOPING_MS = 8_000L

    /**
     * How far the photo has developed after [positionMs] of the song. It used to take half the song,
     * which left the cover in the dark for minutes: nobody could see what was playing.
     */
    fun developed(positionMs: Long): Float = smooth(0f, 1f, positionMs / DEVELOPING_MS.toFloat())

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Instant(song, pen)

    private class Instant(song: SceneSong, pen: ScenePen) : Prepared() {
        private val table = table(song, pen)
        private val blank = card(song, pen, null)
        private val photo = card(song, pen, stillCover(song, pen))

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(table)
            val next = now.next
            if (next != null && !now.isMessage && now.details) {
                canvas.save()
                canvas.rotate(UNDER_TILT, CENTER, CENTER_Y)
                pen.picture(blank, CENTER - WIDE / 2f - SHADOW, CENTER_Y - TALL / 2f - SHADOW, WIDE + 2f * SHADOW, TALL + 2f * SHADOW)
                pen.picture(next.bitmap, CENTER - PHOTO / 2f, CENTER_Y - TALL / 2f + EDGE, PHOTO, PHOTO)
                canvas.restore()
            }
            val sway = if (now.decorated && now.details) sin(now.seconds * .9f) * .7f * now.flow else 0f
            canvas.save()
            canvas.rotate(TILT + sway, CENTER, CENTER_Y)
            pen.picture(if (now.isMessage) blank else photo, CENTER - WIDE / 2f - SHADOW, CENTER_Y - TALL / 2f - SHADOW,
                    WIDE + 2f * SHADOW, TALL + 2f * SHADOW)
            val left = CENTER - PHOTO / 2f
            val top = CENTER_Y - TALL / 2f + EDGE
            // A stream has no start to count from, so its photo is there at once.
            val dark = 1f - if (now.isMessage || now.progress == null) 1f else developed(now.positionMs)
            if (dark > 0f) {
                canvas.drawRect(left, top, left + PHOTO, top + PHOTO, pen.fill(faded(0xFF26241E.toInt(), dark * .92f)))
                canvas.drawRect(left, top, left + PHOTO, top + PHOTO, pen.fill(faded(0xFF5A786E.toInt(), dark * .25f)))
            }
            if (!now.isMessage) pen.pausedMark(CENTER, top + PHOTO / 2f, 15f, shown = 1f - now.flow)
            canvas.restore()
        }
    }

    private const val CENTER_Y = CARD_Y

    /** A wooden table, dark, with a little of the cover's colour in its light. */
    private fun table(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, 70f, RADIUS * 1.2f,
                intArrayOf(mix(0xFF2A221C.toInt(), song.colors.m[20], .25f), 0xFF0C0907.toInt()), null,
                Shader.TileMode.CLAMP)))
        val grain = SceneNoise(SongRandom.seedOf(song.title, song.artist) + 5, 7, 40)
        var y = 0f
        while (y < SIZE) {
            canvas.drawLine(0f, y, SIZE, y + 3f, stroke(faded(WHITE, .012f + .02f * grain.at(y / 9f, 0f)), .6f))
            y += 2.4f
        }
    }

    /** The paper, its shadow and, when [cover] is given, the photo on it. */
    private fun card(song: SceneSong, pen: ScenePen, cover: SceneCover?): Bitmap =
            pen.paint(song.scale, WIDE + 2f * SHADOW, TALL + 2f * SHADOW) {
                canvas.drawRect(SHADOW, SHADOW + 4f, SHADOW + WIDE, SHADOW + TALL + 4f, soft(faded(ScenePen.BLACK, .55f), 10f))
                canvas.drawRect(SHADOW, SHADOW, SHADOW + WIDE, SHADOW + TALL, fill(PAPER))
                val left = SHADOW + (WIDE - PHOTO) / 2f
                val top = SHADOW + EDGE
                if (cover != null) {
                    canvas.drawRect(left, top, left + PHOTO, top + PHOTO, shade(cover.shader(left, top, PHOTO, PHOTO)))
                } else {
                    canvas.drawRect(left, top, left + PHOTO, top + PHOTO, fill(0xFFE4DDD0.toInt()))
                }
                canvas.drawRect(left, top, left + PHOTO, top + PHOTO, stroke(faded(ScenePen.BLACK, .08f), 1f))
            }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 11.5f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(20f, 11.5f, 6f), top = 7f),
            SceneLine(SceneLine.Part.TITLE, y = 165f, size = 18f, color = PEN, width = WIDE - 16f, top = 147f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 177f, size = 10f, color = 0xFF6D655B.toInt(), width = WIDE - 26f, top = 166f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 205f, size = 13f,
                    color = mix(now.colors.m[80], 0xFFF1E7D6.toInt(), .5f), width = SceneMath.lineWidth(205f, 13f, 8f),
                    top = 189f, marksPause = true))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        // Fast while the photo develops, then as slow as the sway needs.
        now.positionMs < DEVELOPING_MS -> if (now.decorated) 12f else 4f
        now.decorated -> maxOf(1f, now.pace(PHOTO))
        else -> now.pace(PHOTO)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.save()
        canvas.rotate(TILT, CENTER, CENTER_Y)
        canvas.drawRect(CENTER - WIDE / 2f, CENTER_Y - TALL / 2f, CENTER + WIDE / 2f, CENTER_Y + TALL / 2f,
                pen.stroke(now.ink(.45f), 1f))
        val top = CENTER_Y - TALL / 2f + EDGE
        canvas.drawRect(CENTER - PHOTO / 2f, top, CENTER + PHOTO / 2f, top + PHOTO, pen.stroke(now.ink(.2f), 1f))
        now.clock?.let {
            pen.clock(it, CENTER, top + PHOTO / 2f + 11f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.88f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, top + PHOTO + 22f, Lettering(SceneFont(now.titleFamily), 15f), now.ink(.6f),
                    WIDE - 14f, min = 12f)
        }
        canvas.restore()
    }
}
