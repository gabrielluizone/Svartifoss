package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.sin

/**
 * A chrome lava lamp. Its wax has the colours of the cover and rises and falls in a way of each
 * song's own. A band of light on the base fills with the song.
 */
internal object LavaScene : Scene() {
    private const val TOP = 34f
    private const val FOOT = 150f
    private const val NARROW = 17f
    private const val WIDE = 34f
    private const val BAND_Y = 160f
    private const val BLOBS = 7

    /** How fast the wax moves, in dp a second. */
    private const val DRIFT = 10f

    val lamp: Path by lazy {
        Path().apply {
        moveTo(CENTER - NARROW, TOP)
        cubicTo(CENTER - NARROW - 4f, TOP + 50f, CENTER - WIDE - 4f, FOOT - 40f, CENTER - WIDE, FOOT)
        lineTo(CENTER + WIDE, FOOT)
        cubicTo(CENTER + WIDE + 4f, FOOT - 40f, CENTER + NARROW + 4f, TOP + 50f, CENTER + NARROW, TOP)
        close()
        }
    }

    /** The width of the band on the base. */
    private val band = 2f * (WIDE - 4f - (BAND_Y - FOOT) * .3f)

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Lava(song, pen)

    private class Lava(song: SceneSong, pen: ScenePen) : Prepared() {
        private val liquid = LinearGradient(0f, TOP, 0f, FOOT, mix(song.colors.s[20], 0xFF140612.toInt(), .4f),
                mix(song.colors.s[40], 0xFF3A0D1C.toInt(), .4f), Shader.TileMode.CLAMP)
        private val waxes = arrayOf(
                RadialGradient(0f, 0f, 1f, intArrayOf(song.colors.m[85], song.colors.m[70], faded(song.colors.m[60], 0f)),
                        floatArrayOf(0f, .82f, 1f), Shader.TileMode.CLAMP),
                RadialGradient(0f, 0f, 1f, intArrayOf(mix(song.colors.m[80], song.colors.t[70], .4f),
                        mix(song.colors.m[60], song.colors.t[60], .4f), faded(song.colors.t[50], 0f)),
                        floatArrayOf(0f, .82f, 1f), Shader.TileMode.CLAMP))
        private val place = Matrix()
        private val metal = metal(song, pen)
        private val glassLight = glassLight(song, pen)
        private val warmth = song.colors.m[40]
        private val lit = song.colors.m[80]
        private val bandBox = RectF()

        private val pace = FloatArray(BLOBS)
        private val phase = FloatArray(BLOBS)
        private val reach = FloatArray(BLOBS)
        private val across = FloatArray(BLOBS)
        private val size = FloatArray(BLOBS)

        init {
            val random = SongRandom.of(song.title, song.artist)
            for (blob in 0 until BLOBS) {
                pace[blob] = .4f + random.next() * .6f
                phase[blob] = random.next() * 2f * PI.toFloat()
                reach[blob] = .5f + random.next() * .5f
                across[blob] = (random.next() - .5f) * 30f
                size[blob] = 5f + random.next() * 6f
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            if (now.details) pen.glow(CENTER, 110f, 120f, warmth, .2f + .15f * now.flow)
            canvas.save()
            canvas.clipPath(lamp)
            canvas.drawRect(0f, TOP, SIZE, FOOT, pen.shade(liquid))
            val t = now.seconds * .35f
            for (index in 0 until BLOBS) {
                val rise = .5f + .5f * sin(t * pace[index] + phase[index])
                val x = CENTER + across[index] + sin(t * .7f + index) * 4f
                val y = lerp(FOOT - 14f, TOP + 22f, rise * reach[index] + (1f - reach[index]) * .2f)
                wax(pen, x, y, size[index], index % 2)
            }
            wax(pen, CENTER, FOOT + 2f, 26f, 0)
            pen.picture(glassLight)
            canvas.restore()
            pen.picture(metal)
            bandBox.set(CENTER - band / 2f, BAND_Y, CENTER + band / 2f, BAND_Y + 4f)
            if (now.showHeard) canvas.drawRoundRect(bandBox, 2f, 2f, pen.fill(faded(ScenePen.BLACK, .55f)))
            if (!now.isMessage) {
                if (now.showHeard) {
                    val lit = now.lit(lit)
                    val heard = now.heard.coerceIn(0f, 1f)
                    bandBox.right = bandBox.left + maxOf(4f, band * heard)
                    canvas.drawRoundRect(bandBox, 2f, 2f, pen.fill(lit))
                    pen.glow(CENTER - band / 2f + band * heard, BAND_Y + 2f, 8f, lit, .6f)
                }
                pen.pausedMark(CENTER, 98f, 13f, shown = 1f - now.flow)
            }
        }

        private fun wax(pen: ScenePen, x: Float, y: Float, radius: Float, tone: Int) {
            place.setScale(radius, radius)
            place.postTranslate(x, y)
            waxes[tone].setLocalMatrix(place)
            pen.canvas.drawCircle(x, y, radius, pen.shade(waxes[tone]))
        }
    }

    /** The cap and the base, in chrome, and the glass's own edge. */
    private fun metal(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        val chrome = LinearGradient(CENTER - 40f, 0f, CENTER + 40f, 0f,
                intArrayOf(0xFF3A3A40.toInt(), 0xFFD9DBE2.toInt(), 0xFF7C7F88.toInt(), 0xFF2A2A2F.toInt()),
                floatArrayOf(0f, .35f, .55f, 1f), Shader.TileMode.CLAMP)
        canvas.drawPath(lamp, stroke(faded(WHITE, .25f), 1f))
        canvas.drawPath(polygon(CENTER - 9f, 22f, CENTER + 9f, 22f, CENTER + NARROW + 1f, TOP + 1f, CENTER - NARROW - 1f, TOP + 1f),
                shade(chrome))
        canvas.drawPath(polygon(CENTER - WIDE - 1f, FOOT, CENTER + WIDE + 1f, FOOT, CENTER + 26f, 174f, CENTER - 26f, 174f),
                shade(chrome))
    }

    /** The light and the shade on the glass, over the wax. */
    private fun glassLight(song: SceneSong, pen: ScenePen): Bitmap = pen.paint(song.scale) {
        canvas.drawRect(0f, 0f, SIZE, SIZE, shade(LinearGradient(CENTER - WIDE, 0f, CENTER + WIDE, 0f,
                intArrayOf(faded(ScenePen.BLACK, .45f), faded(WHITE, .1f), faded(ScenePen.BLACK, 0f), faded(ScenePen.BLACK, .5f)),
                floatArrayOf(0f, .3f, .5f, 1f), Shader.TileMode.CLAMP)))
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 17f, size = 11.5f, color = faded(WHITE, .72f),
                    width = SceneMath.lineWidth(17f, 11.5f, 6f), top = 4f),
            SceneLine(SceneLine.Part.TITLE, y = 194f, size = 19f, color = mix(now.colors.m[90], 0xFFFFF4E8.toInt(), .5f),
                    width = SceneMath.lineWidth(194f, 19f, 12f), top = 177f, min = 12f),
            SceneLine(SceneLine.Part.ARTIST, y = 208f, size = 10.5f, color = now.colors.m[80],
                    width = SceneMath.lineWidth(208f, 10.5f, 8f), top = 195f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing || now.isMessage -> 0f
        now.decorated -> DRIFT
        else -> now.pace(band)
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        canvas.drawPath(lamp, pen.stroke(now.ink(.3f), 1f))
        if (now.showProgress && !now.isMessage) {
            pen.heardLine(CENTER - band / 2f, CENTER + band / 2f, BAND_Y + 2f, now.heard, now.ink(.7f), 1.4f)
        }
        now.clock?.let {
            val named = now.showTitle
            pen.clockAtTheFoot(it, CENTER, if (named) 191f else 198f,
                    Lettering(SceneFont(now.clockFamily), if (named) 18f else 26f), now.ink(.88f), top = 22f)
        }
        if (now.showTitle) {
            pen.line(now.title, CENTER, 205f, Lettering(SceneFont(now.titleFamily), 12.5f), now.titleInk, 110f, min = 12f)
        }
    }
}
