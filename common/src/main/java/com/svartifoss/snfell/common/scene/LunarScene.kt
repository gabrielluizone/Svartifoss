package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.Shader
import com.svartifoss.snfell.common.MoonPhase
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.sin
import kotlin.math.sqrt

/** The cover is a moon: new when the song starts, and full when it ends. */
internal object LunarScene : Scene() {
    private const val MOON = 62f
    private const val MOON_Y = 91f

    /** Where the shadow ends, as [MoonPhase.shadowAt] says. A message has the whole moon dark. */
    fun shadowAt(now: SceneMoment): Float = if (now.isMessage) 1.1f else MoonPhase.shadowAt(now.heard)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Lunar(song, pen)

    private class Lunar(song: SceneSong, pen: ScenePen) : Prepared() {
        /** Cut as a moon it is the moon it always was. */
        private val window = song.coverShape?.takeUnless { it.isMoon }?.let { CoverWindow(it, 0f, 0f, MOON) }
        private val shaded = window?.path(.4f)
        private val outline = window?.path(-.3f)
        private val moon = moon(song, pen, window)
        private val stars = starsOf(song.title, song.artist)
        private val light = song.colors.m[60]
        private val rim = faded(song.colors.m[80], .22f)

        private val shadow = IntArray(ACROSS * ACROSS)
        // Only the round one is shaded as a ball.
        private val depth = if (window == null) depth() else FloatArray(ACROSS * ACROSS) { 1f - MoonPhase.NIGHT }
        private var shader: Shader? = null
        private var madeAt = 0f

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            for (index in stars.indices step 4) {
                canvas.drawCircle(stars[index], stars[index + 1], stars[index + 2],
                        pen.fill(faded(WHITE, stars[index + 3])))
            }
            pen.glow(CENTER - MOON * .45f, MOON_Y, MOON * 1.75f, now.lit(light),
                    .1f + .22f * if (now.isMessage) 0f else now.heard)
            pen.through(now.heardInk)
            pen.picture(moon, CENTER - MOON, MOON_Y - MOON, 2f * MOON, 2f * MOON)
            pen.through(null)

            // The shadow is made again only when it has moved by a point of the screen.
            val edge = shadowAt(now)
            val made = shader?.takeIf { abs(edge - madeAt) * MOON * pen.scale < 1f }
                    ?: shadow(edge).also { shader = it; madeAt = edge }
            canvas.save()
            canvas.translate(CENTER, MOON_Y)
            if (shaded == null) canvas.drawCircle(0f, 0f, MOON + .4f, pen.shade(made))
            else canvas.drawPath(shaded, pen.shade(made))
            if (outline == null) canvas.drawCircle(0f, 0f, MOON - .3f, pen.stroke(rim, .6f))
            else canvas.drawPath(outline, pen.stroke(rim, .6f))
            canvas.restore()
            if (!now.isMessage) pen.pausedMark(CENTER, MOON_Y, 21f, shown = 1f - now.flow)
        }

        private fun shadow(edge: Float): Shader {
            MoonPhase.shadow(edge, ACROSS, depth, shadow)
            return SceneCover(Bitmap.createBitmap(shadow, ACROSS, ACROSS, Bitmap.Config.ARGB_8888))
                    .shader(-MOON, -MOON, 2f * MOON, 2f * MOON)
        }
    }

    /** The shadow has one point for each dp, which its soft edge does not show. */
    private const val ACROSS = 124

    /** How dark the ball is towards its edge, from 0 in the light to 1, at a point of it from -1 to 1. */
    fun roundness(x: Float, y: Float): Float {
        // The light comes from the upper left: circles that grow from there to the edge.
        val dx = x + .35f
        val dy = y + .35f
        val a = 2f * .35f * .35f - .81f
        val b = -2f * .35f * (dx + dy) - .18f
        val c = dx * dx + dy * dy - .01f
        return ((-b - sqrt(max(0f, b * b - 4f * a * c))) / (2f * a)).coerceIn(0f, 1f)
    }

    private fun dimmed(round: Float) = .55f * max(0f, (round - .55f) / .45f)

    /**
     * How black the shadow is at each point. The dark side has no shape of a ball any more, so it
     * takes less where that has already taken some.
     */
    private fun depth() = FloatArray(ACROSS * ACROSS) {
        val x = (it % ACROSS + .5f) / ACROSS * 2f - 1f
        val y = (it / ACROSS + .5f) / ACROSS * 2f - 1f
        1f - MoonPhase.NIGHT / (1f - dimmed(roundness(x, y)))
    }

    /** The whole moon in the light. */
    private fun moon(song: SceneSong, pen: ScenePen, window: CoverWindow?): Bitmap =
            pen.paint(song.scale, 2f * MOON, 2f * MOON) {
                val cover = song.cover ?: SceneCover(surface(song, pen))
                if (window != null) {
                    canvas.translate(MOON, MOON)
                    val box = window.box
                    canvas.drawPath(window.path(), shade(cover.shader(box.left, box.top, box.width(), box.height())))
                    return@paint
                }
                canvas.drawCircle(MOON, MOON, MOON, shade(cover.shader(0f, 0f, 2f * MOON, 2f * MOON)))
                val ball = dots(1f, 2f * MOON, 2f * MOON) { x, y ->
                    val round = roundness(x / MOON - 1f, y / MOON - 1f)
                    if (round < .55f) faded(WHITE, .12f * (1f - round / .55f)) else faded(BLACK, dimmed(round))
                }
                canvas.drawCircle(MOON, MOON, MOON, shade(SceneCover(ball).shader(0f, 0f, 2f * MOON, 2f * MOON)))
            }

    /** Without a cover it is the moon itself: dark seas, bright land and a few craters. */
    private fun surface(song: SceneSong, pen: ScenePen): Bitmap {
        val seed = SongRandom.seedOf(song.title, song.artist)
        val random = SongRandom(seed)
        val seas = SceneNoise(seed + 1, 9, 9)
        val land = SceneNoise(seed + 2, 31, 31)
        val craters = FloatArray(CRATERS * 3) {
            if (it % 3 == 2) 2f + 7f * random.next() * random.next() else random.next() * 2f * MOON
        }
        return pen.dots(song.scale * .6f, 2f * MOON, 2f * MOON) { x, y ->
            val sea = smooth(.42f, .62f, .75f * seas.at(x / 26f, y / 26f) + .25f * land.at(x / 9f, y / 9f))
            var bright = lerp(.72f, .3f, sea) + .16f * (land.at(x / 4.2f, y / 4.2f) - .5f)
            for (crater in 0 until CRATERS) {
                val dx = x - craters[crater * 3]
                val dy = y - craters[crater * 3 + 1]
                val away = hypot(dx, dy) / craters[crater * 3 + 2]
                if (away > 1.3f) continue
                // A floor in the shade of its wall, and the wall in the light.
                bright += .2f * (1f - smooth(.75f, 1.3f, abs(away - 1f) * 3f)) * -(dx + dy) /
                        craters[crater * 3 + 2] - .1f * (1f - smooth(.7f, 1f, away))
            }
            mix(song.colors.m[16], song.colors.m[80], bright.coerceIn(0f, 1f))
        }
    }

    private const val CRATERS = 16

    /** A few stars around the moon: x, y, their radius and how bright they are, in turn. */
    private fun starsOf(title: String, artist: String): FloatArray {
        val random = SongRandom.of(title, artist)
        val stars = ArrayList<Float>()
        repeat(26) {
            val angle = random.next() * 2f * PI.toFloat()
            val away = 70f + random.next() * 40f
            val x = CENTER + away * cos(angle)
            val y = CENTER + away * sin(angle)
            if (hypot(x - CENTER, y - MOON_Y) < MOON + 7f || y > 158f) return@repeat
            stars += listOf(x, y, .35f + random.next() * .55f, .18f + random.next() * .45f)
        }
        return stars.toFloatArray()
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 13f, color = faded(WHITE, .72f),
                    width = 2f * SceneMath.halfWidth(11f, 6f), top = 6f),
            SceneLine(SceneLine.Part.TITLE, y = 180f, size = 20f, color = WHITE,
                    width = 2f * SceneMath.halfWidth(180f, 11f), top = 157f, min = 13f),
            SceneLine(SceneLine.Part.ARTIST, y = 197f, size = 12.5f, color = now.colors.m[80],
                    width = 2f * SceneMath.halfWidth(197f, 10f), top = 184f))

    /** The shadow is slow: a point of the screen in about a second. */
    override fun speed(now: SceneMoment): Float =
            if (!now.playing || now.progress == null || now.durationMs <= 0L) 0f
            else 2.08f * MOON * 1000f / now.durationMs

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawCircle(CENTER, MOON_Y, MOON, pen.stroke(now.ink(.2f), 1f))
        if (now.showProgress && !now.isMessage) {
            val edge = lerp(.96f, -1f, now.heard)
            canvas.drawPath(pen.shape {
                addArc(CENTER - MOON, MOON_Y - MOON, CENTER + MOON, MOON_Y + MOON, 90f, 180f)
                // Back down along the end of the shadow, which bends to one side or the other.
                val half = MOON * abs(edge)
                arcTo(CENTER - half, MOON_Y - MOON, CENTER + half, MOON_Y + MOON, 270f,
                        if (edge > 0f) -180f else 180f, false)
                close()
            }, pen.stroke(now.ink(.75f), 1.3f))
        }
        now.clock?.let {
            pen.clock(it, CENTER, MOON_Y + 11f, Lettering(SceneFont(now.clockFamily), 32f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 180f, Lettering(SceneFont(now.titleFamily), 17f), now.titleInk, 156f,
                    min = 12f)
        }
    }
}
