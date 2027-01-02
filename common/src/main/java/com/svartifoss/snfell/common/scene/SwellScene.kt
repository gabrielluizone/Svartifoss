package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.common.color.Legibility
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.CENTER
import com.svartifoss.snfell.common.scene.SceneMath.SIZE
import com.svartifoss.snfell.common.scene.SceneMath.halfWidth
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.sin

/**
 * The cover is water. It rises as the song plays, and the sea goes flat while the song is paused.
 * The words change colour where the water reaches them.
 */
internal object SwellScene : Scene() {
    /** Where the water stands before the song and after it. */
    private const val EMPTY = 212f
    private const val FULL = 14f

    /** A wave is a line through points this far apart, from just outside the glass to the other side. */
    private const val STEP = 3f
    private const val POINTS = 78
    private const val FIRST = -2f

    /** The most lines of a title may take of the glass. */
    private const val ROOM = 150f

    /** The room the shadow of the words needs around them. */
    private const val SHADOW = 8f

    /** The cover is read so many points wide to tell how light the water is. */
    private const val SAMPLES = 8

    private val TITLE = Lettering(SceneFont("urbanist", 800), 35f)
    private val ARTIST = Lettering(SceneFont("urbanist", 600), 15f)

    override val writesOnHeard: Boolean get() = true

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Sea(song, pen)

    private class Sea(song: SceneSong, pen: ScenePen) : Prepared() {
        private val water = song.cover?.shader(0f, 0f, SIZE, SIZE) ?: LinearGradient(0f, 0f, 0f, SIZE,
                song.colors.m[50], song.colors.m[16], Shader.TileMode.CLAMP)

        /** It is darker the deeper it is. One dp high, and stretched to the depth of the water. */
        private val depth = LinearGradient(0f, 0f, 0f, 1f,
                intArrayOf(faded(BLACK, .1f), faded(BLACK, .34f), faded(BLACK, .62f)), null, Shader.TileMode.CLAMP)
        private val stretch = Matrix()
        private val behind = faded(song.colors.m[60], .34f)
        private val crest = mix(song.colors.m[80], WHITE, .55f)
        private val heights = FloatArray(POINTS)

        private val words = Words(song, pen).takeUnless { it.isEmpty }
        private val dry = words?.picture(song, pen,
                song.type.title.ink(song.titleInk ?: song.open(song.colors.m[80])),
                song.type.artist.ink(song.artistInk ?: faded(song.open(song.colors.m[80]), .72f)), wet = false)
        private val wet = words?.let {
            // Where a colour is chosen for the water, what is written in it has to read on that.
            val water = song.heardInk?.let { ink -> mix(BLACK, ink, leftOf(song.cover?.colors(SAMPLES))) }
            val title = if (water == null) song.titleInk ?: WHITE else song.titleOn(water) ?: Legibility.on(WHITE, water)
            val artist = if (water == null) song.artistInk ?: faded(WHITE, .86f)
                    else song.artistOn(water) ?: Legibility.on(WHITE, water)
            val picture = it.picture(song, pen, song.type.title.ink(title), song.type.artist.ink(artist),
                    wet = water == null || Legibility.luminance(if (song.showTitle) title else artist) > .2f)
            BitmapShader(picture, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
                setLocalMatrix(Matrix().apply {
                    setScale(1f / song.scale, 1f / song.scale)
                    postTranslate(0f, it.top)
                })
            }
        }

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val canvas = pen.canvas
            val level = if (now.isMessage) EMPTY else levelAt(now.heard)
            roll(level - 5.5f, 4.6f * now.flow, 2.1f, now.seconds)
            canvas.drawPath(sea(pen), pen.fill(now.heardInk?.let { faded(it, .34f) } ?: behind))
            if (dry != null && words != null) pen.picture(dry, 0f, words.top, SIZE, words.height)

            roll(level, 4.2f * now.flow, 0f, now.seconds)
            val sea = sea(pen)
            pen.through(now.heardInk)
            canvas.drawPath(sea, pen.shade(water))
            pen.through(null)
            stretch.setScale(1f, SIZE - level)
            stretch.postTranslate(0f, level)
            depth.setLocalMatrix(stretch)
            canvas.drawPath(sea, pen.shade(depth))
            if (wet != null) canvas.drawPath(sea, pen.shade(wet))
            canvas.drawPath(pen.shape { surface() }, pen.stroke(crest, 1.5f))
        }

        private fun roll(level: Float, height: Float, phase: Float, seconds: Float) {
            val half = halfWidth(level)
            val turn = seconds * WavyProgress.RADIANS_PER_SECOND
            for (point in 0 until POINTS) {
                val x = FIRST + point * STEP
                val taper = WavyProgress.envelope(x - CENTER + half, 2f * half, 30f)
                heights[point] = level + height * taper * (sin(x * .045f + turn + phase) +
                        .45f * sin(x * .097f - turn + phase * 1.7f))
            }
        }

        private fun Path.surface() {
            moveTo(FIRST, heights[0])
            for (point in 1 until POINTS) lineTo(FIRST + point * STEP, heights[point])
        }

        private fun sea(pen: ScenePen): Path = pen.shape {
            surface()
            lineTo(SIZE + 4f, SIZE + 2f)
            lineTo(FIRST, SIZE + 2f)
            close()
        }
    }

    /** The title over the artist, broken into lines once and drawn twice. */
    private class Words(song: SceneSong, pen: ScenePen) {
        private val heading = song.type.title.lettering(TITLE, most = 1.2f)
        private val under = song.type.artist.lettering(ARTIST, most = 1.2f)
        private val title = if (!song.showTitle || song.title.isBlank()) TextFit.Fitted(heading.size, emptyList())
                else TextFit.fit(song.type.title.said(song.title), heading.size,
                        song.type.title.least(19f, heading.size), song.type.title.lines(3), height = ROOM, leading = 1f,
                        width = { text, size -> pen.widthOf(text, heading.sized(size)) }) { line, size ->
                    2f * halfWidth(CENTER - 10f + (line - .5f) * size, 24f)
                }
        private val artist = song.type.artist.said(song.artist).takeIf { song.showArtist && it.isNotBlank() }
        private val first = if (title.lines.isEmpty()) CENTER + 5f
                else CENTER - (title.lines.size - 1) * title.size / 2f + title.size * .3f - 7f
        private val last = if (title.lines.isEmpty()) first else first + title.size * (title.lines.size - .16f)

        val isEmpty = title.lines.isEmpty() && artist == null
        val top = first - (if (title.lines.isEmpty()) under.size else title.size * 1.1f) - SHADOW
        val height = last + under.size * .4f + SHADOW - top

        /** In the water light letters have a shadow under them. */
        fun picture(song: SceneSong, pen: ScenePen, ink: Int, under: Int, wet: Boolean): Bitmap =
                pen.paint(song.scale, SIZE, height) {
                    canvas.translate(0f, -top)
                    if (wet) shadowed(7f, faded(BLACK, .45f)) { write(this, ink, under) } else write(this, ink, under)
                }

        private fun write(pen: ScenePen, ink: Int, under: Int) {
            val lettering = heading.sized(title.size)
            title.lines.forEachIndexed { line, text ->
                pen.text(text, CENTER, first + line * title.size, lettering, ink)
            }
            artist?.let { pen.line(it, CENTER, last, this.under, under, 150f, SceneMath.LEAST_TEXT) }
        }
    }

    /**
     * How much is left of a colour chosen for the water where the words are: the lights and darks
     * of [cover] as [ScenePen.through] draws them, under the depth of the water.
     */
    internal fun leftOf(cover: IntArray?): Float {
        val middle = cover?.let { it.slice(it.size * 3 / 8 until it.size * 6 / 8) } ?: return .5f
        val light = middle.map { (it shr 16 and 0xFF) * .31f + (it shr 8 and 0xFF) * .62f + (it and 0xFF) * .12f }
        return ((light.average().toFloat() + 82f) / 255f * .74f).coerceIn(0f, 1f)
    }

    internal fun levelAt(heard: Float): Float = lerp(EMPTY, FULL, heard)

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 19f, size = 13f, color = faded(WHITE, .72f),
                    width = 2f * halfWidth(10f, 6f), top = 7f),
            SceneLine(SceneLine.Part.TIME, now.time(drawnUp = true), y = 205f, size = 12f,
                    color = faded(WHITE, .9f), width = 2f * halfWidth(205f, 8f), top = 192f, marksPause = true))

    override fun block(now: SceneMoment): SceneBlock? = message(now, top = 66f, bottom = 158f, width = 164f)

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated -> WAVES
        else -> now.pace(EMPTY - FULL)
    }

    /** How fast the waves run along the water. */
    private const val WAVES = 35f

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val title = Lettering(SceneFont(now.titleFamily, 500), 14.5f)
        val clock = Lettering(SceneFont(now.clockFamily), 40f)
        if (now.showProgress && !now.isMessage) {
            val level = levelAt(now.heard)
            val half = halfWidth(level, 8f)
            // It opens around the text it would run through.
            val gap = when {
                now.clock != null && level > CENTER - 34f && level < CENTER + 5f ->
                    pen.widthOf(now.clock.orEmpty(), clock) / 2f + 9f
                now.showTitle && level >= CENTER + 5f && level < CENTER + 29f ->
                    minOf(75f, pen.widthOf(now.title, title) / 2f) + 8f
                else -> 0f
            }
            pen.canvas.drawLine(CENTER - half, level, CENTER - gap, level, pen.stroke(now.ink(.55f), 1.2f))
            pen.canvas.drawLine(CENTER + gap, level, CENTER + half, level, pen.stroke(now.ink(.55f), 1.2f))
        }
        now.clock?.let { pen.clock(it, CENTER, CENTER - 2f, clock, now.ink(.88f)) }
        if (now.showTitle) {
            pen.line(now.title, CENTER, CENTER + 22f, title, now.titleInk, 150f, SceneMath.LEAST_TITLE)
        }
    }
}
