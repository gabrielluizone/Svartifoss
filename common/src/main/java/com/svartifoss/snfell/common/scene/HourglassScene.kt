package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE

/** An hourglass in a brass frame. Its sand is the cover, and it runs down over the song. */
internal object HourglassScene : Scene() {
    private const val TOP = 40f
    private const val NECK = 101f
    private const val FOOT = 160f
    private const val HALF = 34f
    private const val PILE = 44f

    /** How fast the grains in the stream move, in dp a second. */
    private const val GRAINS = 8f

    /** The outline of the glass, which every part of the sand is cut to. */
    val glass: Path by lazy {
        Path().apply {
        moveTo(CENTER - HALF, TOP)
        cubicTo(CENTER - HALF, TOP + 38f, CENTER - 4f, NECK - 14f, CENTER - 3f, NECK)
        cubicTo(CENTER - 4f, NECK + 14f, CENTER - HALF, FOOT - 38f, CENTER - HALF, FOOT)
        lineTo(CENTER + HALF, FOOT)
        cubicTo(CENTER + HALF, FOOT - 38f, CENTER + 4f, NECK + 14f, CENTER + 3f, NECK)
        cubicTo(CENTER + 4f, NECK - 14f, CENTER + HALF, TOP + 38f, CENTER + HALF, TOP)
        close()
        }
    }

    /** Where the sand above is, from its top at the start to the neck at the end. */
    fun surfaceAt(heard: Float): Float = lerp(TOP + 6f, NECK - 2f, smooth(0f, 1f, heard))

    /** How high the pile below is. */
    fun pileAt(heard: Float): Float = heard.coerceIn(0f, 1f) * PILE

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Hourglass(song, pen)

    private class Hourglass(song: SceneSong, pen: ScenePen) : Prepared() {
        private val sand = sand(song, pen)
        private val frame = frame(song, pen)
        private val upper = Path()
        private val lower = Path()
        private val stream = mix(song.colors.m[80], 0xFFF4E6C8.toInt(), .4f)
        private val light = song.colors.m[30]

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            pen.glow(CENTER, 100f, 110f, light, .35f)
            val heard = if (now.isMessage) 0f else now.heard
            val surface = surfaceAt(heard)
            upper.rewind()
            upper.moveTo(CENTER - HALF, surface)
            upper.quadTo(CENTER, surface + 7f * (1f - heard), CENTER + HALF, surface)
            upper.lineTo(CENTER + HALF, NECK)
            upper.lineTo(CENTER - HALF, NECK)
            upper.close()
            canvas.save()
            canvas.clipPath(glass)
            canvas.clipPath(upper)
            pen.picture(sand, CENTER - 40f, TOP - 4f, 80f, 130f)
            canvas.restore()

            val high = pileAt(heard)
            val side = high * 26f / PILE
            lower.rewind()
            lower.moveTo(CENTER - HALF, FOOT)
            lower.lineTo(CENTER - HALF, FOOT - side * .5f)
            lower.quadTo(CENTER - HALF * .5f, FOOT - side, CENTER, FOOT - high - 1f)
            lower.quadTo(CENTER + HALF * .5f, FOOT - side, CENTER + HALF, FOOT - side * .5f)
            lower.lineTo(CENTER + HALF, FOOT)
            lower.close()
            canvas.save()
            canvas.clipPath(glass)
            canvas.clipPath(lower)
            pen.picture(sand, CENTER - 40f, FOOT - 130f, 80f, 130f)
            canvas.restore()

            if (!now.isMessage && heard < .999f && now.flow > .01f) {
                canvas.drawRect(CENTER - .7f, NECK, CENTER + .7f, FOOT - high, pen.fill(faded(stream, now.flow)))
                if (now.decorated) {
                    val tick = (now.seconds * 8f).toInt()
                    for (grain in 0 until 10) {
                        val x = CENTER - 2f + scatter(tick * 31 + grain) * 4f
                        val y = NECK + scatter(tick * 17 + grain + 400) * (FOOT - high - NECK)
                        canvas.drawRect(x, y, x + .9f, y + .9f, pen.fill(faded(stream, now.flow)))
                    }
                }
            }
            pen.picture(frame)
            if (!now.isMessage) pen.pausedMark(CENTER, NECK, 11f, shown = 1f - now.flow)
        }
    }

    /** The cover in grains: a coarse copy of it with a little light and dark scattered over it. */
    private fun sand(song: SceneSong, pen: ScenePen): Bitmap {
        val colors = stillCover(song, pen).colors(22)
        val random = SongRandom.of(song.title, song.artist)
        val specks = FloatArray(700 * 3) { random.next() }
        return pen.dots(song.scale.coerceAtMost(2f), 80f, 130f) { x, y ->
            val column = ((x / 5f).toInt() + 3).coerceIn(0, 21)
            val row = ((y / 5f).toInt() % 22).coerceIn(0, 21)
            val base = colors[row * 22 + column]
            val index = ((x * 3.1f + y * 7.7f).toInt() % 700) * 3
            when {
                specks[index] < .04f -> mix(base, WHITE, .18f)
                specks[index] > .96f -> mix(base, ScenePen.BLACK, .22f)
                else -> base
            }
        }
    }

    /** The glass, its light, and the brass around it, which lie over the sand. */
    private fun frame(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawPath(glass, stroke(faded(WHITE, .42f), 1.1f))
        canvas.drawPath(Path().apply {
            moveTo(CENTER - HALF + 6f, TOP + 6f)
            cubicTo(CENTER - HALF + 6f, TOP + 30f, CENTER - 12f, NECK - 18f, CENTER - 8f, NECK - 8f)
        }, stroke(faded(WHITE, .22f), 1.6f, round = true))
        val post = mix(0xFF7A5A2A.toInt(), song.colors.m[40], .3f)
        canvas.drawRect(CENTER - HALF - 9f, TOP - 2f, CENTER - HALF - 6.6f, FOOT + 2f, fill(post))
        canvas.drawRect(CENTER + HALF + 6.6f, TOP - 2f, CENTER + HALF + 9f, FOOT + 2f, fill(post))
        for (y in floatArrayOf(TOP - 8f, FOOT + 1f)) {
            val brass = LinearGradient(0f, y, 0f, y + 7f, intArrayOf(mix(0xFFE9C97A.toInt(), song.colors.m[80], .25f),
                    mix(0xFF9A7434.toInt(), song.colors.m[40], .25f), 0xFF4A3416.toInt()), null, Shader.TileMode.CLAMP)
            canvas.drawRoundRect(CENTER - HALF - 12f, y, CENTER + HALF + 12f, y + 7f, 2.5f, 2.5f, shade(brass))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 24f, size = 14f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(24f, 14f, 5f), top = 10f),
            SceneLine(SceneLine.Part.TITLE, y = 188f, size = 21f, color = WHITE,
                    width = SceneMath.lineWidth(188f, 21f, 14f), top = 171f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 203f, size = 14f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(203f, 14f, 10f), top = 189f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> GRAINS
        else -> now.pace(PILE + NECK - TOP)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawPath(glass, pen.stroke(now.ink(.28f), 1f))
        if (now.showProgress && !now.isMessage) {
            val surface = surfaceAt(now.heard)
            val across = HALF * (1f - (surface - TOP) / (NECK - TOP)) * .95f
            canvas.drawLine(CENTER - across, surface, CENTER + across, surface, pen.stroke(now.ink(.75f), 1.3f))
            val high = pileAt(now.heard)
            canvas.drawPath(pen.shape {
                moveTo(CENTER - HALF + 2f, FOOT - high * .3f)
                quadTo(CENTER, FOOT - high - 1f, CENTER + HALF - 2f, FOOT - high * .3f)
            }, pen.stroke(now.ink(.75f), 1.3f))
        }
        now.clock?.let {
            pen.text(it, CENTER, 200f, Lettering(SceneFont(now.clockFamily), 30f), now.ink(.9f))
        }
    }
}
