package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Every song has a constellation of its own, made from its name. A line goes from star to star as it
 * plays, and lights each one it reaches.
 */
internal object StarsScene : Scene() {
    private const val AROUND = 2f * PI.toFloat()

    class Star(val x: Float, val y: Float, val bright: Float) {
        val radius = 1.5f + bright * 2.2f

        fun to(other: Star): Float = hypot(x - other.x, y - other.y)
    }

    /** The stars in the order the line reaches them, and the dust between them as x, y, radius and alpha. */
    class Sky(val title: String, val artist: String, val stars: List<Star>, val dust: FloatArray) {
        val lengths = FloatArray(stars.size - 1) { stars[it].to(stars[it + 1]) }
        val length = lengths.sum()
    }

    // The always-on screen asks for it every minute.
    @Volatile
    private var last: Sky? = null

    fun skyOf(title: String, artist: String): Sky =
            last?.takeIf { it.title == title && it.artist == artist } ?: make(title, artist).also { last = it }

    private fun make(title: String, artist: String): Sky {
        val random = SongRandom.of(title, artist)
        val count = 8 + (random.next() * 3f).toInt()
        val stars = ArrayList<Star>(count)
        var tries = 0
        while (stars.size < count && tries++ < 4000) {
            val angle = random.next() * AROUND
            val away = sqrt(random.next()) * 76f
            val star = Star(CENTER + away * cos(angle) * 1.08f, 88f + away * sin(angle) * .72f, 0f)
            if (star.y !in 38f..146f || hypot(star.x - CENTER, star.y - CENTER) > 92f) continue
            if (stars.all { it.to(star) > 31f }) stars += Star(star.x, star.y, .45f + random.next() * .55f)
        }
        var route = shortest(stars)
        if (route.first().x > route.last().x) route = route.reversed()
        val dust = FloatArray(70 * 4)
        for (index in dust.indices step 4) {
            val angle = random.next() * AROUND
            val away = sqrt(random.next()) * 108f
            dust[index] = CENTER + away * cos(angle)
            dust[index + 1] = CENTER + away * sin(angle)
            dust[index + 2] = .25f + random.next() * .6f
            dust[index + 3] = .12f + random.next() * .45f
        }
        return Sky(title, artist, route, dust)
    }

    /**
     * The shortest way through all [stars], so that the line hardly ever crosses itself. From each
     * of them in turn: always on to the nearest one, and then any part of the way is turned round
     * for as long as that makes it shorter.
     */
    private fun shortest(stars: List<Star>): List<Star> = stars.map { start ->
        val left = stars.toMutableList().apply { remove(start) }
        var route = mutableListOf(start)
        while (left.isNotEmpty()) route += left.minBy { it.to(route.last()) }.also { left -= it }
        var shorter = true
        while (shorter) {
            shorter = false
            for (from in 0 until route.size - 1) {
                for (to in from + 1 until route.size) {
                    val turned = route.toMutableList().apply { subList(from, to + 1).reverse() }
                    if (lengthOf(turned) >= lengthOf(route) - .01f) continue
                    route = turned
                    shorter = true
                }
            }
        }
        route
    }.minBy { lengthOf(it) }

    private fun lengthOf(route: List<Star>): Float {
        var sum = 0f
        for (index in 1 until route.size) sum += route[index - 1].to(route[index])
        return sum
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Stars(song, pen)

    private class Stars(song: SceneSong, pen: ScenePen) : Prepared() {
        private val sky = skyOf(song.title, song.artist)
        private val chart = chart(sky, figure = song.title.isNotBlank(), song.scale, pen)
        private val line = song.colors.m[80]
        private val tones = intArrayOf(line, song.colors.s[80], song.colors.t[80])
        private val cores = IntArray(3) { mix(tones[it], WHITE, .72f) }
        private val rays = IntArray(3) { faded(mix(tones[it], WHITE, .5f), .7f) }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            pen.picture(chart)
            if (now.isMessage) return
            val canvas = pen.canvas
            val stars = sky.stars

            // How far the line has come: the last star it reached, and the part of the way to the next.
            var reached = 0
            var rest = sky.length * now.heard
            while (reached < sky.lengths.size && rest >= sky.lengths[reached]) rest -= sky.lengths[reached++]
            val arrived = reached == sky.lengths.size
            val from = stars[reached]
            val to = if (arrived) from else stars[reached + 1]
            val part = if (arrived) 0f else rest / sky.lengths[reached]
            val x = lerp(from.x, to.x, part)
            val y = lerp(from.y, to.y, part)
            canvas.drawPath(pen.shape {
                moveTo(stars[0].x, stars[0].y)
                for (index in 1..reached) lineTo(stars[index].x, stars[index].y)
                lineTo(x, y)
            }, pen.stroke(now.lit(now.open(line)), 1.5f, round = true))

            for (index in stars.indices) {
                val star = stars[index]
                if (index > reached) {
                    canvas.drawCircle(star.x, star.y, star.radius * .72f, pen.fill(faded(WHITE, .55f)))
                    continue
                }
                val tone = index % 3
                val twinkle = 1f + .12f * now.flow * sin(now.seconds * TWINKLE + index * 2f)
                pen.glow(star.x, star.y, star.radius * 5.4f * twinkle, tones[tone], .75f)
                canvas.drawCircle(star.x, star.y, star.radius, pen.fill(cores[tone]))
                if (star.bright > .7f) {
                    val ray = star.radius * 3.4f * twinkle
                    val paint = pen.stroke(rays[tone], .7f)
                    canvas.drawLine(star.x - ray, star.y, star.x + ray, star.y, paint)
                    canvas.drawLine(star.x, star.y - ray, star.x, star.y + ray, paint)
                }
            }
            // A stream has no point to be at.
            if (now.progress == null || !now.showHeard) return
            pen.glow(x, y, 9f, WHITE, .8f)
            canvas.drawCircle(x, y, 1.8f, pen.fill(WHITE))
        }
    }

    private const val TWINKLE = 2.3f

    /** The grid of a star chart with the dust on it, and the way of the line as dots. */
    private fun chart(sky: Sky, figure: Boolean, scale: Float, pen: ScenePen): Bitmap = pen.paint(scale) {
        for (radius in CIRCLES) canvas.drawCircle(CENTER, CENTER, radius, stroke(faded(WHITE, .07f), .7f))
        fun spoke(angle: Float, from: Float, to: Float, alpha: Float) = canvas.drawLine(
                CENTER + from * cos(angle), CENTER + from * sin(angle),
                CENTER + to * cos(angle), CENTER + to * sin(angle), stroke(faded(WHITE, alpha), .7f))
        for (index in 0 until 12) spoke(index * AROUND / 12f, 36f, 108f, .07f)
        canvas.drawCircle(CENTER, CENTER, 108f, stroke(faded(WHITE, .16f), .7f))
        for (index in 0 until 72) spoke(index * AROUND / 72f, 108f, if (index % 6 == 0) 103f else 105.6f, .16f)

        val dust = sky.dust
        for (index in dust.indices step 4) {
            // None behind the title.
            if (dust[index + 1] > 158f && abs(dust[index] - CENTER) < 80f) continue
            canvas.drawCircle(dust[index], dust[index + 1], dust[index + 2], fill(faded(WHITE, dust[index + 3])))
        }
        if (!figure) return@paint
        var along = 0f
        for (index in sky.lengths.indices) {
            val from = sky.stars[index]
            val to = sky.stars[index + 1]
            while (along < sky.lengths[index]) {
                val part = along / sky.lengths[index]
                canvas.drawCircle(lerp(from.x, to.x, part), lerp(from.y, to.y, part), .6f, fill(faded(WHITE, .36f)))
                along += 4.6f
            }
            along -= sky.lengths[index]
        }
    }

    private val CIRCLES = floatArrayOf(36f, 66f, 96f)

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 21f, size = 13f, color = faded(WHITE, .72f),
                    width = 2f * SceneMath.halfWidth(13f, 6f), top = 7f, marksPause = true),
            SceneLine(SceneLine.Part.TITLE, y = 178f, size = 21f, color = WHITE,
                    width = 2f * SceneMath.halfWidth(178f, 12f), top = 155f, min = 13f),
            SceneLine(SceneLine.Part.ARTIST, y = 195f, size = 13f, color = now.colors.m[80],
                    width = 2f * SceneMath.halfWidth(195f, 11f), top = 182f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated -> .12f * 5.4f * 3.7f * TWINKLE
        now.progress != null && now.durationMs > 0L -> skyOf(now.title, now.artist).length * 1000f / now.durationMs
        else -> 0f
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        if (!now.isMessage) {
            val stars = skyOf(now.title, now.artist).stars
            canvas.drawPath(pen.shape {
                stars.forEachIndexed { index, star -> if (index == 0) moveTo(star.x, star.y) else lineTo(star.x, star.y) }
            }, pen.stroke(now.ink(.3f), 1f))
            stars.forEachIndexed { index, star ->
                val lit = !now.showProgress || index.toFloat() / stars.size <= now.heard
                canvas.drawCircle(star.x, star.y, 1.4f + star.bright * 1.5f, pen.fill(now.ink(if (lit) 1f else .45f)))
            }
        }
        now.clock?.let {
            pen.clock(it, CENTER, 182f, Lettering(SceneFont(now.clockFamily), 29f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 200f, Lettering(SceneFont(now.titleFamily), 13f), now.titleInk, 118f)
        }
    }
}
