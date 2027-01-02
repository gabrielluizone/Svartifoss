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
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.sin

/**
 * Dusk over the sea off Cornwall, seen through a wet window: a nod to Thirteen Senses, a band from
 * Penzance, warm and sad at once. The cover stands over the horizon with its reflection in the
 * water, one star is out, rain runs down the glass, and thirteen marks around the edge light one by
 * one as the song goes on. Nothing of the band's own pictures or name is drawn.
 */
internal object PenzanceScene : Scene() {
    private const val HORIZON = 124f
    private const val SIDE = 72f
    private const val COVER_Y = 82f
    const val MARKS = 13
    private const val DROPS = 16
    private const val GLINTS = 22

    /** How many of the thirteen marks are lit, and how far the next one is, when [heard] of the song is. */
    fun litAt(heard: Float): Float = (heard.coerceIn(0f, 1f) * MARKS)

    /** The warm light of the marks: amber, pulled towards the cover. */
    fun amberOf(colors: SceneColors): Int = mix(0xFFF3C27A.toInt(), colors.m[80], .25f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Penzance(song, pen)

    private class Penzance(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val box = RectF(CENTER - SIDE / 2f, COVER_Y - SIDE / 2f, CENTER + SIDE / 2f, COVER_Y + SIDE / 2f)
        private val cover = CoverBox(song, pen, box, 3f)
        private val edge = cover.edge(0f)
        private val amber = amberOf(song.colors)
        private val rain = mix(song.colors.m[90], 0xFFDCEBF0.toInt(), .5f)
        private val warm = mix(0xFFFFD6A0.toInt(), song.colors.m[90], .25f)
        private val star = Path()
        private val starAt = floatArrayOf(CENTER + 78f * cos(-52f * PI.toFloat() / 180f), CENTER + 78f * sin(-52f * PI.toFloat() / 180f))
        private val dropX = FloatArray(DROPS)
        private val dropFall = FloatArray(DROPS)
        private val dropStart = FloatArray(DROPS)
        private val dropTrail = FloatArray(DROPS)
        private val dropSize = FloatArray(DROPS)
        private val glintX = FloatArray(GLINTS)
        private val glintY = FloatArray(GLINTS)
        private val glintWide = FloatArray(GLINTS)
        private val glintPace = FloatArray(GLINTS)
        // The rain falls as fast as the song goes.
        private val pace = tempoOf(song, .7f, 1.3f)

        init {
            val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 13)
            for (drop in 0 until DROPS) {
                dropX[drop] = 14f + random.next() * (SIZE - 28f)
                dropFall[drop] = 6f + random.next() * 14f
                dropStart[drop] = random.next() * 300f
                dropTrail[drop] = 8f + random.next() * 26f
                dropSize[drop] = 1.6f + random.next() * .8f
            }
            val sea = SongRandom(7)
            for (glint in 0 until GLINTS) {
                glintY[glint] = HORIZON + 4f + sea.next() * 60f
                glintX[glint] = sea.next() * SIZE
                glintWide[glint] = 4f + sea.next() * 14f
                glintPace[glint] = .5f + sea.next()
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(ground)
            if (now.details) {
                val twinkle = .55f + .45f * abs(sin(now.seconds * 1.1f))
                pen.glow(starAt[0], starAt[1], 10f, warm, .5f * twinkle)
                canvas.drawPath(sparklePath(star, starAt[0], starAt[1], 3.2f), pen.fill(faded(0xFFFFF8EA.toInt(), twinkle)))
                for (glint in 0 until GLINTS) {
                    val shimmer = .08f + .14f * abs(sin(now.seconds * glintPace[glint] + glint))
                    canvas.drawLine(glintX[glint], glintY[glint], glintX[glint] + glintWide[glint], glintY[glint],
                            pen.stroke(faded(warm, shimmer), .8f))
                }
                // The cover on the water, upside down and faint.
                canvas.save()
                canvas.clipRect(0f, HORIZON + 2f, SIZE, HORIZON + 30f)
                canvas.translate(0f, 2f * HORIZON + 4f)
                canvas.scale(1f, -1f)
                cover.draw(pen, now, .22f)
                canvas.restore()
            }
            cover.draw(pen, now)
            canvas.drawPath(edge, pen.stroke(faded(0xFFFFF0DC.toInt(), .25f), .8f))
            if (now.details) {
                canvas.drawRect(0f, 0f, SIZE, SIZE, pen.fill(faded(rain, .05f)))
                for (drop in 0 until DROPS) {
                    val y = (dropStart[drop] + now.seconds * pace * dropFall[drop]) % 260f - 20f
                    val x = dropX[drop]
                    canvas.drawLine(x, y - dropTrail[drop], x + sin(drop.toFloat()) * .6f, y, pen.stroke(faded(rain, .13f), 1.1f))
                    canvas.drawCircle(x, y, dropSize[drop], pen.fill(faded(rain, .38f)))
                    canvas.drawCircle(x - .5f, y - .5f, .6f, pen.fill(faded(WHITE, .7f)))
                }
            }
            val lit = if (now.isMessage) 0f else litAt(now.heard)
            val amber = now.lit(now.open(amber))
            val out = faded(now.open(WHITE), .16f)
            if (now.showHeard) for (mark in 0 until MARKS) {
                val angle = -PI.toFloat() / 2f + mark / MARKS.toFloat() * 2f * PI.toFloat()
                val color = when {
                    mark < lit.toInt() -> amber
                    mark == lit.toInt() -> faded(amber, .25f + .5f * (lit - mark))
                    else -> out
                }
                val x2 = CENTER + 108f * cos(angle)
                val y2 = CENTER + 108f * sin(angle)
                canvas.drawLine(CENTER + 100f * cos(angle), CENTER + 100f * sin(angle), x2, y2, pen.stroke(color, 2.4f, round = true))
                if (mark < lit.toInt() && now.details) pen.glow(x2, y2, 5f, amber, .3f)
            }
            if (!now.isMessage) pen.pausedMark(CENTER, COVER_Y, 14f, shown = 1f - now.flow)
        }
    }

    /** A sky of dusk in the cover's colours over the dark sea, and the low sun on the horizon. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, HORIZON, shade(LinearGradient(0f, 0f, 0f, HORIZON,
                intArrayOf(mix(0xFF0F2430.toInt(), song.colors.m[12], .3f), mix(0xFF5A5A62.toInt(), song.colors.m[40], .15f),
                        mix(0xFFD0905A.toInt(), song.colors.m[60], .15f)), floatArrayOf(0f, .65f, 1f), Shader.TileMode.CLAMP)))
        canvas.drawRect(0f, HORIZON, SIZE, SIZE, shade(LinearGradient(0f, HORIZON, 0f, SIZE,
                mix(0xFF1C3A42.toInt(), song.colors.s[30], .15f), mix(0xFF050F13.toInt(), song.colors.s[6], .15f), Shader.TileMode.CLAMP)))
        glow(CENTER + 26f, HORIZON, 90f, mix(0xFFF0B26A.toInt(), song.colors.m[70], .2f), .35f)
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 26f, size = 10.5f, color = faded(0xFFFFF0DC.toInt(), .75f),
                    width = SceneMath.lineWidth(26f, 10.5f, 16f), top = 15f),
            SceneLine(SceneLine.Part.TITLE, y = 172f, size = 14.5f, color = 0xFFF6EAD6.toInt(),
                    width = SceneMath.lineWidth(172f, 14.5f, 20f), top = 158f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 188f, size = 10.5f, color = mix(now.colors.m[80], 0xFFE2C9A6.toInt(), .55f),
                    width = SceneMath.lineWidth(188f, 10.5f, 20f), top = 177f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 202f, size = 10f,
                    color = faded(0xFFF6EAD6.toInt(), .5f), width = SceneMath.lineWidth(202f, 10f, 18f), top = 192f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 24f
        else -> now.pace(2f * PI.toFloat() * 104f)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val lit = if (now.isMessage || !now.showProgress) 0 else litAt(now.heard).toInt()
        for (mark in 0 until MARKS) {
            val angle = -PI.toFloat() / 2f + mark / MARKS.toFloat() * 2f * PI.toFloat()
            canvas.drawLine(CENTER + 100f * cos(angle), CENTER + 100f * sin(angle), CENTER + 108f * cos(angle),
                    CENTER + 108f * sin(angle), pen.stroke(now.ink(if (mark < lit) .55f else .16f), 2.2f, round = true))
        }
        val half = SceneMath.halfWidth(HORIZON, 30f)
        canvas.drawLine(CENTER - half, HORIZON, CENTER + half, HORIZON, pen.stroke(now.ink(.18f), .8f))
        now.clock?.let {
            pen.clock(it, CENTER, 102f, Lettering(SceneFont(now.clockFamily), 28f), now.ink(.85f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 160f, Lettering(SceneFont(now.titleFamily), 12f), now.titleInk, 140f, min = 12f)
        }
    }
}
