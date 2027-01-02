package com.svartifoss.snfell.common.scene

import com.svartifoss.snfell.common.CoverShape
import com.svartifoss.snfell.common.CoverCut
import android.graphics.Matrix
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.Lobes
import com.svartifoss.snfell.common.glass.GlassShape
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

/**
 * After the widget of YouTube Music: a cover cut to a round shape with twelve soft points, with play
 * at its lower left and previous and next at its upper right. The shape turns slowly and the cover
 * stays upright.
 *
 * The cover is the background every other layout has, so all that can be chosen about it is seen
 * here. This only draws the frame around it, and the shade the text needs. A song without a cover
 * has the lines the widget has then, the same shape within itself again and again.
 */
internal object CookieScene : Scene() {
    private const val EDGE = 110f

    /** Degrees a second. A turn takes a minute. */
    private const val PACE = 6f

    /** How much darker the cover of a paused song is. */
    private const val PAUSED = .28f

    override val buttons = SceneButtons(
            play = GlassShape.circle(57.5f, 167.5f, 32f), steps = GlassShape(100f, 28.5f, 197f, 72.5f, 22f))

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Cookie(song, pen)

    private class Cookie(song: SceneSong, pen: ScenePen) : Prepared() {
        private val lined = song.cover == null
        /** Cut as Cookie, it is the shape it always had. */
        private val cut = song.coverShape?.takeUnless { it.isLobed }
        private val window = cut?.let { CoverWindow(it, CENTER, CENTER, EDGE) }
        private val frame = pen.paint(song.scale, FRAME, FRAME) {
            canvas.translate(FRAME / 2f - CENTER, FRAME / 2f - CENTER)
            if (lined) nested(this, song.colors, cut)
            val outside = if (window == null) shape {
                // Drawn the other way round than the edge, so that this is what is left outside it.
                addRect(CENTER - FRAME, CENTER - FRAME, CENTER + FRAME, CENTER + FRAME, Path.Direction.CCW)
                edge(CENTER, CENTER, EDGE)
            } else Path().apply {
                fillType = Path.FillType.EVEN_ODD
                addRect(CENTER - FRAME, CENTER - FRAME, CENTER + FRAME, CENTER + FRAME, Path.Direction.CW)
                addPath(window.path())
            }
            canvas.drawPath(outside, fill(BLACK))
            // On a dark cover this line is all there is to see of the shape.
            canvas.drawPath(window?.path(-.5f) ?: shape { edge(CENTER, CENTER, EDGE - .5f) },
                    stroke(faded(song.colors.m[80], .34f), 1f, round = true))
        }
        private val shade = shade(song)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            window?.night(canvas, now.moonHeard)
            if (!lined) shade(pen)
            if (now.flow < 1f) {
                canvas.drawRect(0f, 0f, SIZE, SIZE, pen.fill(faded(BLACK, PAUSED * (1f - now.flow))))
            }
            canvas.save()
            canvas.rotate(now.seconds * PACE % 360f, CENTER, CENTER)
            pen.picture(frame, CENTER - FRAME / 2f, CENTER - FRAME / 2f, FRAME, FRAME)
            canvas.restore()
            if (lined) shade(pen)
            // The corners of a square screen, which the turning frame does not always reach.
            canvas.drawCircle(CENTER, CENTER, SIZE * .61f, pen.stroke(BLACK, SIZE * .22f))
        }

        private fun shade(pen: ScenePen) {
            pen.canvas.drawRect(0f, 0f, SIZE, SIZE, pen.shade(shade))
        }
    }

    /** A little larger than the screen, or its corners would show while it turns. */
    private const val FRAME = 230f

    private const val AROUND = 2f * PI.toFloat()

    /** The shape around a middle, clockwise from the top. */
    private fun Path.edge(x: Float, y: Float, radius: Float, turned: Float = 0f) {
        for (step in 0 until Lobes.STEPS) {
            val angle = step * AROUND / Lobes.STEPS
            val reach = radius * Lobes.reach(angle, turned)
            if (step == 0) moveTo(x, y - reach) else lineTo(x + reach * sin(angle), y - reach * cos(angle))
        }
        close()
    }

    private const val LINES = 8

    /** From a small one at the upper left out to the edge, each turned a little further. */
    private fun nested(pen: ScenePen, colors: SceneColors, shape: CoverShape?) {
        for (line in 0 until LINES) {
            val out = (line.toFloat() / LINES).pow(1.1f)
            val x = lerp(80f, CENTER, out)
            val y = lerp(102f, CENTER, out)
            val radius = lerp(45f, EDGE, out)
            val turned = line * .17f
            val path = if (shape == null) pen.shape { edge(x, y, radius, turned) }
            else CoverCut.discPath(shape, x, y, radius).apply {
                transform(Matrix().apply { setRotate(turned * 360f / AROUND, x, y) })
            }
            pen.canvas.drawPath(path,
                    pen.stroke(mix(colors.t[60], colors.m[70], line.toFloat() / LINES), 1.5f, round = true))
        }
    }

    // ------------------------------------------------- the shade behind the text

    /**
     * From one corner with text to the other: dark behind the clock, clear between the two buttons
     * and dark again behind the title. One even fall, since round spots looked like stains.
     */
    private const val ALONG_X = 171f
    private const val ALONG_Y = 258.5f
    private val AT = floatArrayOf(0f, .30f, .42f, .455f, .51f, .62f, 1f)
    private val DARK = floatArrayOf(.74f, .68f, 0f, 0f, .5f, .74f, .9f)
    private const val UPPER = 3

    /** Where the clock and the other lines are, and what of the cover is behind them. */
    private val CLOCK = GlassShape(32f, 41f, 94f, 57f, 0f)
    private val SONG = GlassShape(99f, 122f, 203f, 190f, 0f)
    private const val ACROSS = 15
    private const val NEAR = SIZE / ACROSS / 2f

    private fun shade(song: SceneSong): Shader {
        // Nothing is known about what is behind the text when it is not the cover.
        val cover = song.cover?.colors(ACROSS)
        val upper = if (cover == null) 1f else strength(lightest(cover, CLOCK))
        val lower = if (cover == null) 1f else strength(lightest(cover, SONG))
        val color = if (cover == null) BLACK else song.colors.m[6]
        return LinearGradient(0f, 0f, ALONG_X, ALONG_Y, IntArray(AT.size) {
            faded(color, DARK[it] * if (it < UPPER) upper else lower)
        }, AT, Shader.TileMode.CLAMP)
    }

    /** The lightest of the [cover]'s colours behind [area], as a grey from 0 to 1. */
    internal fun lightest(cover: IntArray, area: GlassShape): Float {
        var most = 0f
        for (index in cover.indices) {
            val x = (index % ACROSS + .5f) * SIZE / ACROSS
            val y = (index / ACROSS + .5f) * SIZE / ACROSS
            if (area.distance(x, y) <= NEAR) most = maxOf(most, grey(cover[index]))
        }
        return most
    }

    /** The grey that is as light as [color] is to the eye. */
    private fun grey(color: Int): Float {
        fun light(shift: Int) = (color ushr shift and 0xFF) / 255f
        val seen = .2126f * light(16).pow(GAMMA) + .7152f * light(8).pow(GAMMA) + .0722f * light(0).pow(GAMMA)
        return seen.pow(1f / GAMMA)
    }

    private const val GAMMA = 2.2f

    /**
     * How much of the shade a cover this light needs, so that the faintest line can still be read on
     * it. A dark cover keeps a little, which calms what is behind the letters.
     */
    internal fun strength(grey: Float): Float {
        fun wanted(grey: Float) = (grey - READABLE) / (grey - .04f)
        return if (grey <= READABLE) LEAST else maxOf(LEAST, wanted(grey) / wanted(1f))
    }

    /** The lightest grey that the faintest of the lines reads on. */
    private const val READABLE = .355f
    private const val LEAST = .3f

    /** How dark the shade is at a point, before its [strength]. */
    internal fun darkness(x: Float, y: Float): Float {
        val along = (x * ALONG_X + y * ALONG_Y) / (ALONG_X * ALONG_X + ALONG_Y * ALONG_Y)
        val next = AT.indexOfFirst { it >= along }.coerceAtLeast(1)
        return lerp(DARK[next - 1], DARK[next], (along - AT[next - 1]) / (AT[next] - AT[next - 1]))
    }

    // ---------------------------------------------------------------- the text

    private const val TEXT = 99f

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 55f, size = 13.5f, color = faded(WHITE, .9f), width = 62f,
                    top = 41f, x = 63f),
            // Any higher, and a large title would reach into the clear part of the shade.
            SceneLine(SceneLine.Part.TITLE, y = 156f, size = 18f, color = WHITE, width = 104f, top = 112f,
                    x = TEXT, side = SceneLine.Side.START, lines = 2),
            SceneLine(SceneLine.Part.ARTIST, y = 172.5f, size = 12.5f, color = faded(WHITE, .88f), width = 98f,
                    top = 159.5f, x = TEXT, side = SceneLine.Side.START),
            // The host writes both times, unless one of the two was chosen.
            SceneLine(SceneLine.Part.TIME, now.countsUp?.let { now.time(drawnUp = true) }, y = 187.5f, size = 11f, color = faded(WHITE, .74f), width = 88f,
                    top = 176f, x = TEXT, side = SceneLine.Side.START,
                    // The play button says it, unless it is hidden.
                    marksPause = !now.showButtons))

    override fun speed(now: SceneMoment): Float =
            if (now.playing && now.decorated) PACE * AROUND / 360f * EDGE else 0f

    // --------------------------------------------------------------- always on

    private const val INNER_EDGE = 105.5f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        val edge = pen.shape { edge(CENTER, CENTER, INNER_EDGE) }
        canvas.drawPath(edge, pen.stroke(now.ink(.28f), 1f))
        if (now.showProgress && !now.isMessage) {
            canvas.save()
            canvas.clipPath(heard(now.heard))
            canvas.drawPath(edge, pen.stroke(now.ink(.95f), 1.8f))
            canvas.restore()
        }
        now.clock?.let {
            pen.clock(it, CENTER, 122f, Lettering(SceneFont(now.clockFamily, 300), 48f), now.ink(.92f))
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 148f, Lettering(SceneFont(now.titleFamily), 14f), now.ink(.66f), 150f)
        }
        if (now.showArtist && now.artist.isNotBlank()) {
            pen.line(now.artist, CENTER, 165f, Lettering(SceneFont(now.titleFamily), 11.5f), now.ink(.5f), 140f)
        }
    }

    /** The slice of the glass from the top to where the song is. */
    private fun heard(progress: Float): Path = Path().apply {
        moveTo(CENTER, CENTER)
        val steps = (progress.coerceIn(0f, 1f) * 90f).toInt() + 1
        for (step in 0..steps) {
            val angle = progress.coerceIn(0f, 1f) * AROUND * step / steps
            lineTo(CENTER + SIZE * sin(angle), CENTER - SIZE * cos(angle))
        }
        close()
    }
}
