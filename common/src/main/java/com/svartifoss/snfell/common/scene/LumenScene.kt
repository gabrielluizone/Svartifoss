package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.abs
import kotlin.math.sin

/**
 * A beam of light through the haze over a stage. The cover is in the beam, dust rises slowly in it,
 * and a line under the cover lights from the middle out to both sides as the song goes on.
 */
internal object LumenScene : Scene() {
    private const val SIDE = 80f
    private const val COVER_Y = 92f
    private const val LINE_Y = 144f
    private const val LINE = 74f
    private const val MOTES = 44

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Lumen(song, pen)

    private class Lumen(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val light = mix(0xFFFFF3DC.toInt(), song.colors.m[90], .35f)
        private val beam = LinearGradient(0f, 0f, 0f, SIZE + 20f,
                intArrayOf(faded(light, .26f), faded(light, .05f), faded(light, 0f)), floatArrayOf(0f, .7f, 1f),
                Shader.TileMode.CLAMP)
        private val shape = Path().apply {
            moveTo(-9f, 0f)
            lineTo(9f, 0f)
            lineTo(72f, SIZE + 20f)
            lineTo(-72f, SIZE + 20f)
            close()
        }
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val cover = CoverBox(song, pen, box, 6f)
        private val shine = LinearGradient(0f, cover.bounds.top, 0f, cover.bounds.bottom,
                intArrayOf(faded(WHITE, .22f), faded(WHITE, 0f)), floatArrayOf(0f, .5f), Shader.TileMode.CLAMP)
        private val halo = mix(song.colors.m[70], light, .4f)
        private val star = Path()
        private val moteY = FloatArray(MOTES)
        private val moteX = FloatArray(MOTES)
        private val moteRise = FloatArray(MOTES)
        private val moteSize = FloatArray(MOTES)
        // The dust rises as fast as the song goes.
        private val pace = tempoOf(song, .7f, 1.3f)

        init {
            val random = SongRandom.of(song.title, song.artist)
            for (mote in 0 until MOTES) {
                moteY[mote] = random.next() * (SIZE + 20f)
                moteX[mote] = random.next() - .5f
                moteRise[mote] = 3f + random.next() * 5f
                moteSize[mote] = .5f + random.next() * .7f
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            val strength = .45f + .55f * now.flow
            // The beam is one of the extras: without them the cover hangs on whatever is behind it.
            if (now.details) {
                canvas.save()
                canvas.translate(CENTER, -8f)
                canvas.rotate(sin(now.seconds * .25f) * 2.8f)
                canvas.drawPath(shape, pen.shade(beam, strength))
                val tall = SIZE + 20f
                for (mote in 0 until MOTES) {
                    val y = ((moteY[mote] - now.seconds * pace * moteRise[mote]) % tall + tall) % tall
                    val x = moteX[mote] * 2f * (9f + 63f * y / tall) * .9f
                    val shimmer = (.25f + .5f * abs(sin(now.seconds * .8f + mote))) * strength
                    canvas.drawCircle(x, y, moteSize[mote], pen.fill(faded(light, shimmer)))
                }
                canvas.restore()
            }
            if (now.details) pen.glow(CENTER, COVER_Y, 70f, halo, .35f)
            cover.draw(pen, now)
            if (now.details) {
                canvas.save()
                cover.clip(pen)
                canvas.drawRect(cover.bounds, pen.shade(shine))
                canvas.restore()
                canvas.drawPath(sparklePath(star, cover.bounds.right - 6f, cover.bounds.top + 7f, 7f),
                        pen.fill(faded(light, .55f + .3f * sin(now.seconds * 1.3f) * now.flow)))
            }
            if (!now.isMessage) {
                pen.pausedMark(CENTER, COVER_Y, 15f, shown = 1f - now.flow)
                if (!now.showHeard) return
                val reach = LINE * now.heard.coerceIn(.01f, 1f)
                canvas.drawLine(CENTER - LINE, LINE_Y, CENTER + LINE, LINE_Y, pen.stroke(faded(now.open(WHITE), .12f), 1f))
                canvas.drawLine(CENTER - reach, LINE_Y, CENTER + reach, LINE_Y,
                        pen.stroke(now.lit(faded(now.open(light), .85f)), 1.4f, round = true))
                if (now.details) {
                    pen.glow(CENTER - reach, LINE_Y, 7f, now.lit(light), .6f)
                    pen.glow(CENTER + reach, LINE_Y, 7f, now.lit(light), .6f)
                }
            }
        }
    }

    /** The dark of a stage, and the haze lit from above. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SIZE,
                mix(0xFF101830.toInt(), song.colors.m[12], .3f), mix(0xFF04050A.toInt(), song.colors.m[6], .2f), Shader.TileMode.CLAMP)))
        glow(CENTER, 10f, 130f, mix(song.colors.m[80], 0xFFFFF3DC.toInt(), .6f), .16f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 22f, size = 11f, color = faded(WHITE, .75f),
                    width = SceneMath.lineWidth(22f, 11f, 8f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 171f, size = 17f, color = 0xFFF7F3EA.toInt(),
                    width = SceneMath.lineWidth(171f, 17f, 14f), top = 156f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 187f, size = 10f, color = mix(now.colors.m[80], WHITE, .4f),
                    width = SceneMath.lineWidth(187f, 10f, 14f), top = 176f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 203f, size = 10f,
                    color = faded(WHITE, .55f), width = SceneMath.lineWidth(203f, 10f, 10f), top = 192f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 10f
        else -> now.pace(LINE)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawLine(CENTER - LINE, LINE_Y, CENTER + LINE, LINE_Y, pen.stroke(now.ink(.12f), 1f))
        if (now.showProgress && !now.isMessage) {
            val reach = LINE * now.heard.coerceIn(0f, 1f)
            canvas.drawLine(CENTER - reach, LINE_Y, CENTER + reach, LINE_Y, pen.stroke(now.ink(.6f), 1.2f, round = true))
        }
        now.clock?.let {
            pen.clock(it, CENTER, 104f, Lettering(SceneFont(now.clockFamily, weight = 300), 34f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 172f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 150f, min = 12f)
        }
    }
}
