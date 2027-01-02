package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.pow
import kotlin.math.sin

/**
 * Northern lights over a mountain lake. The curtains are the cover itself: each ray has the colours
 * of one column of it, drawn up into the sky, and they wave with the song. The ridge of the
 * mountains catches the light from one side to the other as the song goes on.
 */
internal object AuroraScene : Scene() {
    /** Where the lake begins. */
    private const val SHORE = 150f
    private const val PEAKS = 26
    private const val STARS = 46
    private const val LEFT = 4f
    private const val RIGHT = SIZE - 4f

    private const val RAYS = 150
    private const val TALL = 56
    private const val FOLDS = 30

    /** Where the light on the ridge has come to when [heard] of the song is. */
    fun litTo(heard: Float): Float = lerp(LEFT, RIGHT, heard.coerceIn(0f, 1f))

    /** How high the ridge is at each of its [PEAKS] points, the same for a song on both devices. */
    private fun ridgeOf(title: String, artist: String): FloatArray {
        val random = SongRandom(SongRandom.seedOf(title, artist) + 17)
        val summit = .28f + random.next() * .44f
        return FloatArray(PEAKS + 1) { point ->
            val along = point / PEAKS.toFloat()
            val rise = 1f - smooth(0f, .42f, kotlin.math.abs(along - summit))
            val crag = (random.next() - .5f) * (5f + 7f * rise) + if (point % 2 == 0) -2.4f else 2.4f
            SHORE - 7f - 19f * rise - 5f * sin(along * 9f + summit * 20f) + crag
        }
    }

    private fun ridgeLine(into: Path, ridge: FloatArray): Path = into.apply {
        rewind()
        for (point in 0..PEAKS) {
            val x = SIZE * point / PEAKS
            if (point == 0) moveTo(x, ridge[point]) else lineTo(x, ridge[point])
        }
    }

    /** The height of [ridge] at [x]. */
    private fun heightAt(ridge: FloatArray, x: Float): Float {
        val at = (x / SIZE * PEAKS).coerceIn(0f, PEAKS - .001f)
        return lerp(ridge[at.toInt()], ridge[at.toInt() + 1], at - at.toInt())
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Aurora(song, pen)

    private class Aurora(song: SceneSong, pen: ScenePen) : Prepared() {
        private val ridge = ridgeOf(song.title, song.artist)
        private val outline = ridgeLine(Path(), ridge)
        private val sky = sky(song, pen)
        private val land = land(song, pen, ridge)
        private val near = curtain(song, pen, 0)
        private val far = curtain(song, pen, 1)
        private val mesh = FloatArray((FOLDS + 1) * 4)
        private val light = song.colors.m[80]
        private val core = mix(song.colors.m[90], WHITE, .5f)
        private val tempo = tempoOf(song, 70f, 108f)
        private val pace = tempoOf(song, .8f, 1.25f)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.ground) pen.picture(sky)
            if (now.details) {
                for (star in 0 until STARS / 4) {
                    val shine = .5f + .5f * sin(now.seconds * (1f + scatter(star + 300) * 2f) + star * 2f)
                    canvas.drawCircle(scatter(star + 100) * SIZE, scatter(star + 200) * 96f, .7f + .5f * shine,
                            pen.fill(faded(core, .2f + .6f * shine)))
                }
            }
            val beat = if (now.details) beatOf(now, tempo, decay = 2.2f) else 0f
            // Paused, the lights sink back and stand still.
            val strength = (.5f + .42f * now.flow + .1f * beat) * if (now.isMessage) .6f else 1f
            val time = now.seconds * pace
            curtains(pen, now, time, strength)
            if (now.ground && now.details) {
                canvas.save()
                canvas.clipRect(0f, SHORE, SIZE, SIZE)
                canvas.translate(0f, SHORE)
                canvas.scale(1f, -.62f)
                canvas.translate(0f, -SHORE)
                curtains(pen, now, time, strength * .5f)
                canvas.restore()
            }
            if (now.ground) pen.picture(land)
            if (now.isMessage) return
            val end = litTo(now.heard)
            canvas.drawPath(outline, pen.stroke(faded(light, .28f), 1f))
            canvas.save()
            canvas.clipRect(0f, 0f, end, SIZE)
            canvas.drawPath(outline, pen.stroke(faded(light, .35f), 3.4f))
            canvas.drawPath(outline, pen.stroke(core, 1.5f))
            canvas.restore()
            val y = heightAt(ridge, end)
            if (now.details) pen.glow(end, y, 13f + 4f * beat, light, .75f)
            canvas.drawCircle(end, y, 2.4f, pen.fill(core))
        }

        private fun curtains(pen: ScenePen, now: SceneMoment, time: Float, strength: Float) {
            if (now.details) {
                hang(time * .8f + 9f, foot = 84f, tall = 74f, sway = 11f)
                pen.canvas.drawBitmapMesh(far, FOLDS, 1, mesh, 0, null, 0, pen.fill(faded(BLACK, strength * .5f)))
            }
            hang(time, foot = 116f, tall = 104f, sway = 15f)
            pen.canvas.drawBitmapMesh(near, FOLDS, 1, mesh, 0, null, 0, pen.fill(faded(BLACK, strength)))
        }

        /** Hangs a curtain in folds: its foot waves, and its rays lean and reach up unevenly. */
        private fun hang(time: Float, foot: Float, tall: Float, sway: Float) {
            for (fold in 0..FOLDS) {
                val along = fold / FOLDS.toFloat()
                val x = lerp(-24f, SIZE + 24f, along) + sin(along * 11f + time * .45f) * sway
                val low = foot + sin(along * 5.2f + time * .38f) * 15f + sin(along * 12.5f - time * .7f) * 4.5f
                val high = tall * (.78f + .22f * sin(along * 7f + time * .55f + 2f))
                mesh[fold * 2] = x + sin(along * 4f + time * .3f) * 9f
                mesh[fold * 2 + 1] = low - high
                mesh[(FOLDS + 1 + fold) * 2] = x
                mesh[(FOLDS + 1 + fold) * 2 + 1] = low
            }
        }
    }

    /**
     * One curtain hanging straight. A ray takes its colours from a column of the cover, the lower
     * part of the cover at its foot, and as much of the theme's own light as a dark cover needs.
     */
    private fun curtain(song: SceneSong, pen: ScenePen, which: Int): Bitmap {
        val across = 48
        val colors = stillCover(song, pen).soft(.05f).colors(across)
        val random = SongRandom(SongRandom.seedOf(song.title, song.artist) + 71 + which)
        // Fine rays within broad ones.
        val fine = FloatArray(RAYS + 1) { random.next() }
        val broad = FloatArray(14) { random.next() }
        val own = if (which == 0) song.colors.m else song.colors.t
        val foot = own[80]
        val top = if (which == 0) song.colors.s[50] else song.colors.m[50]
        val pixels = IntArray(RAYS * TALL)
        for (ray in 0 until RAYS) {
            val along = ray / (RAYS - 1f)
            val column = ((if (which == 0) along else 1f - along) * (across - 1)).toInt()
            val wide = along * (broad.size - 1)
            val body = lerp(broad[wide.toInt()], broad[minOf(wide.toInt() + 1, broad.size - 1)], smooth(0f, 1f, wide - wide.toInt()))
            val strong = (.35f + .65f * body) * (.62f + .38f * fine[ray])
            val reach = .55f + .45f * (.6f * body + .4f * fine[ray])
            for (row in 0 until TALL) {
                // 0 at the foot and 1 at the top.
                val up = 1f - row / (TALL - 1f)
                val from = colors[((.18f + .6f * (1f - up)) * (across - 1)).toInt() * across + column]
                val lack = smooth(.55f, .12f, lightOf(from))
                val drawn = mix(from, mix(foot, top, smooth(.15f, .8f, up)), .3f + .6f * lack)
                val fade = (1f - smooth(0f, reach, up)).pow(1.25f) * smooth(0f, .05f, up)
                pixels[row * RAYS + ray] = faded(mix(drawn, WHITE, .22f * smooth(.2f, .04f, up)), (strong * fade).coerceIn(0f, 1f))
            }
        }
        return Bitmap.createBitmap(pixels, RAYS, TALL, Bitmap.Config.ARGB_8888)
    }

    private fun sky(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(0f, 0f, 0f, SHORE,
                intArrayOf(mix(0xFF03060D.toInt(), song.colors.m[6], .3f), mix(0xFF0A1420.toInt(), song.colors.s[12], .4f),
                        mix(0xFF16283A.toInt(), song.colors.m[25], .45f)), floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)))
        val random = SongRandom(83)
        repeat(STARS) {
            canvas.drawCircle(random.next() * SIZE, random.next() * 120f, .35f + random.next() * .6f,
                    fill(faded(WHITE, .25f + random.next() * .5f)))
        }
        glow(CENTER, SHORE - 8f, 110f, song.colors.m[60], .2f)
    }

    /** The mountains, snow on the sides that face the light, and the lake, dark where the text lies. */
    private fun land(song: SceneSong, pen: ScenePen, ridge: FloatArray): Bitmap = pen.paint(song.scale) {
        val rock = mix(0xFF060A10.toInt(), song.colors.m[8], .4f)
        val snow = mix(0xFF31465A.toInt(), song.colors.m[50], .4f)
        for (point in 0 until PEAKS) {
            val x = SIZE * point / PEAKS
            val next = SIZE * (point + 1) / PEAKS
            val falls = ridge[point + 1] > ridge[point]
            canvas.drawPath(polygon(x - .2f, ridge[point], next + .2f, ridge[point + 1], next + .2f, SHORE + .5f, x - .2f, SHORE + .5f),
                    shade(LinearGradient(0f, minOf(ridge[point], ridge[point + 1]), 0f, SHORE,
                            if (falls) mix(rock, snow, .2f) else mix(rock, snow, .75f), rock, Shader.TileMode.CLAMP)))
        }
        canvas.drawRect(0f, SHORE, SIZE, SIZE, shade(LinearGradient(0f, SHORE, 0f, SIZE,
                intArrayOf(faded(rock, .35f), faded(rock, .74f), faded(rock, .94f)), floatArrayOf(0f, .24f, 1f), Shader.TileMode.CLAMP)))
        val random = SongRandom(89)
        repeat(15) {
            val y = SHORE + 1.5f + it * 1.5f + random.next() * 2f
            val x = random.next() * SIZE
            val long = 10f + random.next() * 34f
            canvas.drawLine(x - long, y, x + long, y, stroke(faded(mix(song.colors.m[80], WHITE, .3f), .16f - it * .008f), .7f, round = true))
        }
        canvas.drawLine(0f, SHORE, SIZE, SHORE, stroke(faded(song.colors.m[70], .25f), .7f))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 27f, size = 13f, color = faded(WHITE, .85f),
                    width = SceneMath.lineWidth(27f, 13f, 12f), top = 13f),
            SceneLine(SceneLine.Part.TITLE, y = 176f, size = 18f, color = WHITE,
                    width = SceneMath.lineWidth(176f, 18f, 16f), top = 160f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 191f, size = 12f, color = mix(now.colors.m[80], WHITE, .25f),
                    width = SceneMath.lineWidth(191f, 12f, 16f), top = 180f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = false), y = 205f, size = 10.5f,
                    color = faded(WHITE, .65f), width = SceneMath.lineWidth(205f, 10.5f, 12f), top = 194f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> 10f
        else -> now.pace(RIGHT - LEFT)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        // Two curtains as lines, each ray as long as the last one was not.
        for (ray in 0 until 23) {
            val along = ray / 22f
            val x = lerp(24f, SIZE - 24f, along)
            val low = 56f + sin(along * 5.2f) * 9f + sin(along * 12.5f) * 3f
            canvas.drawLine(x, low, x + 1.6f, low - 12f - 15f * scatter(ray + 7), pen.stroke(now.ink(.1f + .16f * scatter(ray + 31)), 1f, round = true))
        }
        val ridge = ridgeOf(now.title, now.artist)
        // The ends of the ridge stay off the edge of the glass.
        val edge = SceneMath.halfWidth(SHORE, 6f)
        canvas.save()
        canvas.clipRect(CENTER - edge, 0f, CENTER + edge, SIZE)
        canvas.drawPath(ridgeLine(pen.shape { }, ridge), pen.stroke(now.ink(.24f), 1f))
        if (now.showProgress && !now.isMessage) {
            val end = litTo(now.heard)
            canvas.clipRect(0f, 0f, end, SIZE)
            canvas.drawPath(ridgeLine(pen.shape { }, ridge), pen.stroke(now.ink(.7f), 1.5f))
        }
        canvas.restore()
        now.clock?.let {
            pen.text(it, CENTER, 104f, Lettering(SceneFont(now.clockFamily, 300), 40f), now.ink(.88f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 174f, Lettering(SceneFont(now.titleFamily), 13f), now.ink(.6f), 140f, min = 12f)
        }
    }
}
