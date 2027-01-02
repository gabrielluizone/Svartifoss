package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.RADIUS
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.sin

/**
 * A total eclipse. The cover is the sun behind a black moon: what is seen of it is the corona, whose
 * streamers have the colours the cover has on that side. The song is written on the moon, which
 * stays black whatever the cover is, and the last bright point of the sun goes round its edge once.
 */
internal object EclipseScene : Scene() {
    private const val MOON = 66f
    private const val AROUND = 2f * PI.toFloat()
    private const val STARS = 30

    /** Where the bright point is when [heard] of the song is, in degrees from the top. */
    fun beadAt(heard: Float): Float = 360f * heard.coerceIn(0f, 1f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Eclipse(song, pen)

    private class Eclipse(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ground = ground(song, pen)
        private val corona = corona(song, pen)
        private val rays = rays(song, pen)
        private val fire = mix(song.colors.m[70], WHITE, .15f)
        private val core = mix(song.colors.m[90], WHITE, .75f)
        private val flare = LinearGradient(-24f, 0f, 24f, 0f,
                intArrayOf(faded(core, 0f), faded(core, .85f), faded(core, 0f)),
                null, Shader.TileMode.CLAMP)
        private val spark = Path()
        private val tempo = tempoOf(song, 66f, 100f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val beat = if (now.details) beatOf(now, tempo, decay = 2.2f) else 0f
            if (now.ground) pen.picture(ground)
            // The corona breathes with the song and draws in while it is paused.
            val spread = .965f + .035f * now.flow + .022f * beat
            val strength = (.6f + .34f * now.flow + .06f * beat) * if (now.isMessage) .6f else 1f
            canvas.save()
            canvas.scale(spread, spread, CENTER, CENTER)
            pen.picture(corona, strength)
            if (now.details) {
                canvas.rotate(now.seconds * 1.6f % 360f, CENTER, CENTER)
                pen.picture(rays, strength * .9f)
            }
            canvas.restore()
            canvas.drawCircle(CENTER, CENTER, MOON, pen.fill(BLACK))
            canvas.drawCircle(CENTER, CENTER, MOON, pen.stroke(faded(fire, .3f), 1f))
            if (now.isMessage || !now.showHeard) return
            val at = beadAt(now.heard)
            canvas.drawArc(CENTER - MOON, CENTER - MOON, CENTER + MOON, CENTER + MOON, -90f, at, false,
                    pen.stroke(now.lit(mix(fire, WHITE, .5f)), 2.2f, round = true))
            diamond(pen, now, at, beat)
        }

        /** The last light of the sun between the mountains of the moon, with a few smaller ones behind it. */
        private fun diamond(pen: ScenePen, now: SceneMoment, at: Float, beat: Float) {
            val canvas = pen.canvas
            val fire = now.lit(fire)
            val core = now.heardInk?.let { mix(it, WHITE, .6f) } ?: core
            canvas.save()
            canvas.rotate(at, CENTER, CENTER)
            val y = CENTER - MOON
            pen.glow(CENTER, y, 24f + 5f * beat, fire, .7f + .2f * beat)
            pen.glow(CENTER, y, 11f + 2f * beat, core, .9f)
            if (now.details) {
                canvas.save()
                canvas.translate(CENTER, y)
                canvas.drawRect(-24f, -.8f, 24f, .8f, pen.shade(flare))
                canvas.restore()
                canvas.drawPath(sparklePath(spark, CENTER, y, 9.5f + 2.5f * beat), pen.fill(faded(core, .9f)))
                for (bead in 1..4) {
                    canvas.rotate(-4.4f + bead * .25f, CENTER, CENTER)
                    canvas.drawCircle(CENTER, y, 1.7f - bead * .28f, pen.fill(faded(core, .95f - bead * .15f)))
                }
            } else {
                canvas.drawCircle(CENTER, y, 3.6f, pen.fill(core))
            }
            canvas.restore()
        }
    }

    /** The colours the cover has around its middle, one for each direction. */
    private fun around(song: SceneSong, pen: ScenePen): IntArray {
        val across = 40
        val colors = stillCover(song, pen).soft(.07f).colors(across)
        return IntArray(120) { step ->
            val angle = step / 120f * AROUND
            val x = (.5f + .4f * cos(angle)) * (across - 1)
            val y = (.5f + .4f * sin(angle)) * (across - 1)
            val color = colors[y.toInt() * across + x.toInt()]
            // A dark side of the cover would leave no corona there, so it takes the theme's light.
            mix(color, song.colors.m[70], .2f + .6f * smooth(.5f, .1f, lightOf(color)))
        }
    }

    private fun colorAt(colors: IntArray, angle: Float): Int {
        val at = ((angle / AROUND) + 1f) % 1f * colors.size
        val from = at.toInt() % colors.size
        return mix(colors[from], colors[(from + 1) % colors.size], at - at.toInt())
    }

    /** The light around the moon: bright at its edge, and long where a streamer runs out. */
    private fun corona(song: SceneSong, pen: ScenePen): Bitmap {
        val random = SongRandom.of(song.title, song.artist)
        val turn = random.next() * AROUND
        val second = random.next() * AROUND
        val third = random.next() * AROUND
        val colors = around(song, pen)
        return pen.dots(song.scale * .6f, SIZE, SIZE) { x, y ->
            val dx = x - CENTER
            val dy = y - CENTER
            val from = hypot(dx, dy) - MOON
            if (from < -4f) 0 else {
                val angle = atan2(dy, dx)
                val out = maxOf(0f, from)
                val stream = .5f + .28f * sin(angle * 2f + turn) + .16f * sin(angle * 3f + second) +
                        .12f * sin(angle * 5f + third)
                val strength = .8f * exp(-out / 7f) + .62f * exp(-out / (7f + 24f * stream))
                faded(mix(colorAt(colors, angle), WHITE, .7f * exp(-out / 4.5f)), strength.coerceAtMost(1f))
            }
        }
    }

    /** Fine threads in the corona, which turn against it. */
    private fun rays(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale * .75f) {
        val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 43)
        val colors = around(song, pen)
        repeat(150) {
            val angle = random.next() * AROUND
            val long = 10f + random.next() * random.next() * 42f
            val bend = (random.next() - .5f) * .14f
            val color = mix(colorAt(colors, angle), WHITE, .45f)
            val x = CENTER + (MOON - 2f) * cos(angle)
            val y = CENTER + (MOON - 2f) * sin(angle)
            val toX = CENTER + (MOON + long) * cos(angle + bend)
            val toY = CENTER + (MOON + long) * sin(angle + bend)
            val line = stroke(color, .6f + random.next() * 1.1f)
            line.shader = LinearGradient(x, y, toX, toY, faded(color, .5f), faded(color, 0f), Shader.TileMode.CLAMP)
            canvas.drawLine(x, y, toX, toY, line)
            line.shader = null
        }
    }

    /** The sky of a day gone dark, with the sunset that lies all around the horizon then. */
    private fun ground(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(RadialGradient(CENTER, CENTER, RADIUS,
                intArrayOf(mix(0xFF05070D.toInt(), song.colors.s[8], .35f),
                        mix(0xFF0A0E18.toInt(), song.colors.s[14], .4f),
                        mix(0xFF2A2230.toInt(), song.colors.t[30], .55f)),
                        floatArrayOf(.55f, .8f, 1f), Shader.TileMode.CLAMP)))
        val random = SongRandom(97)
        repeat(STARS) {
            val angle = random.next() * AROUND
            val from = MOON + 14f + random.next() * 30f
            canvas.drawCircle(CENTER + from * cos(angle), CENTER + from * sin(angle), .4f + random.next() * .6f,
                    fill(faded(WHITE, .3f + random.next() * .5f)))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 72f, size = 12.5f, color = faded(WHITE, .74f), width = 66f, top = 58f,
                    marksPause = true),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 161f, size = 11f,
                    color = faded(WHITE, .62f), width = 70f, top = 149f))

    /** Narrow enough for the bead to pass beside the names without touching them. */
    override fun block(now: SceneMoment) = SceneBlock(
            top = 76f, bottom = 148f, width = 106f, title = 21f, titleColor = WHITE,
            smallest = 14f, lines = 3, artist = 12f, artistColor = now.colors.m[80])

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated && now.details -> 7f
        else -> now.pace(AROUND * MOON)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, CENTER, MOON + 12f, pen.stroke(now.ink(.24f), 1f))
        for (ray in 0 until 72) {
            canvas.save()
            canvas.rotate(ray * 5f, CENTER, CENTER)
            val long = 2.5f + 9f * scatter(ray + 11) * scatter(ray + 51)
            canvas.drawLine(CENTER, CENTER - MOON - 15f, CENTER, CENTER - MOON - 15f - long,
                    pen.stroke(now.ink(.22f), .9f, round = true))
            canvas.restore()
        }
        if (now.showProgress && !now.isMessage) {
            val radius = MOON + 12f
            canvas.drawArc(CENTER - radius, CENTER - radius, CENTER + radius, CENTER + radius, -90f, beadAt(now.heard),
                    false,
                    pen.stroke(now.ink(.66f), 1.8f, round = true))
            canvas.save()
            canvas.rotate(beadAt(now.heard), CENTER, CENTER)
            canvas.drawPath(sparklePath(pen.shape { }, CENTER, CENTER - radius, 8f), pen.fill(now.ink(.95f)))
            canvas.restore()
        }
        now.clock?.let {
            pen.clock(it, CENTER, CENTER + 8f, Lettering(SceneFont(now.clockFamily, 300), 42f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 33f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 118f,
                    min = 12f)
        }
    }
}
