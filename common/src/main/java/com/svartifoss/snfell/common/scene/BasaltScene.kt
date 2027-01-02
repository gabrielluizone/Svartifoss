package com.svartifoss.snfell.common.scene

import android.graphics.Bitmap
import android.graphics.LinearGradient
import android.graphics.Path
import android.graphics.Shader
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.scene.SceneColors.Companion.faded
import com.svartifoss.snfell.common.scene.SceneColors.Companion.mix
import com.svartifoss.snfell.common.scene.SceneMath.lerp
import com.svartifoss.snfell.common.scene.SceneMath.smooth
import com.svartifoss.snfell.common.scene.ScenePen.Companion.BLACK
import com.svartifoss.snfell.common.scene.ScenePen.Companion.WHITE
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * The columns of the place the app is named after. The waterfall stands where the song is, and the
 * rock it has passed is lit by the cover. Paused, the water is ice.
 */
internal object BasaltScene : Scene() {
    class Column(val x: Float, val width: Float, val top: Float, val bottom: Float) {
        /** The three faces of a column meet at these two edges. */
        val left = x + width * .27f
        val right = x + width * .73f
        val end = x + width
    }

    /**
     * The wall of one song. The ends of its columns rise and fall in a wave of the song's own, and
     * none of them is quite on it.
     */
    fun columnsOf(title: String, artist: String): List<Column> = buildList {
        val random = SongRandom.of(title, artist)
        val waves = lerp(.7f, 2.3f, random.next()) * 2f * PI.toFloat() / SceneMath.SIZE
        val start = random.next() * 2f * PI.toFloat()
        val high = lerp(5f, 10f, random.next())
        var x = -6f - random.next() * 8f
        while (x < 232f) {
            val width = 13f + random.next() * 4.5f
            val middle = x + width / 2f
            val bottom = 124f + high * WavyProgress.envelope(middle, SceneMath.SIZE, 30f) *
                    sin(start + middle * waves) + (random.next() - .5f) * 11f +
                    abs(middle - SceneMath.CENTER) * .04f
            add(Column(x, width, 33f + random.next() * 5f, bottom))
            x += width
        }
    }

    /** Half the height of the hexagon a column ends in. */
    private const val HEXAGON = 4.2f

    /** The band the rock is in, which is all its pictures hold. */
    private const val ROCK_TOP = 30f
    private const val ROCK_HEIGHT = 118f

    private const val POOL = 151f

    /** The water leaves both ends of the song a little inside the glass. */
    fun fallAt(heard: Float): Float = lerp(12f, 213f, heard)

    /** A stream has no length and a message no song, so the water is in the middle. */
    private fun fallAt(now: SceneMoment): Float =
            if (now.isMessage || !now.showHeard) SceneMath.CENTER
            else now.progress?.let(::fallAt) ?: SceneMath.CENTER

    /** How far the light of the cover reaches. */
    private fun litTo(now: SceneMoment): Float = when {
        now.isMessage -> 0f
        now.progress == null || !now.showHeard -> SceneMath.SIZE
        else -> fallAt(now)
    }

    override fun prepare(song: SceneSong, pen: ScenePen): Prepared = Basalt(song, pen)

    private class Basalt(song: SceneSong, pen: ScenePen) : Prepared() {
        private val dark = rock(song, pen, lit = false)
        private val lit = rock(song, pen, lit = true)
        private val water = water(song, pen)
        private val mist = mist(song, pen)
        private val shadow = LinearGradient(-16.6f, 0f, 16.6f, 0f,
                intArrayOf(faded(BLACK, 0f), faded(BLACK, .72f), faded(BLACK, .72f), faded(BLACK, 0f)),
                floatArrayOf(0f, .32f, .68f, 1f), Shader.TileMode.CLAMP)
        private val columns = columnsOf(song.title, song.artist)
        private val veil = LinearGradient(0f, 30f, 0f, POOL + 1f,
                intArrayOf(faded(tint(song), .5f), faded(tint(song), .26f), faded(tint(song), .1f)),
                floatArrayOf(0f, .35f, 1f), Shader.TileMode.CLAMP)
        private val lip = LinearGradient(0f, 0f, 0f, 3.4f, faded(BLACK, .8f), faded(BLACK, 0f), Shader.TileMode.CLAMP)
        private val frozen = mix(song.colors.m[80], WHITE, .3f)
        private val spray = mix(song.colors.m[80], WHITE, .5f)
        private val ripple = mix(song.colors.m[80], WHITE, .3f)
        private val mesh = FloatArray((ROWS + 1) * 4)

        override fun draw(pen: ScenePen, now: SceneMoment) {
            val x = fallAt(now)
            val lit = litTo(now)
            half(pen, dark, lit, SceneMath.SIZE)
            pen.through(now.heardInk)
            half(pen, this.lit, 0f, lit)
            pen.through(null)

            val canvas = pen.canvas
            val top = edgeAt(x)
            canvas.save()
            canvas.translate(x, 0f)
            canvas.drawRect(-16f, top, 16f, POOL - 6f, pen.shade(shadow))
            canvas.restore()

            fall(pen, x, top, now)
            if (now.flow > 0f) pool(pen, x, now)
        }

        /** The edge of the rock the water comes over, which may lie on two columns. */
        private fun edgeAt(x: Float): Float {
            var sum = 0f
            var wide = 0f
            for (column in columns) {
                val under = min(column.end, x + 4.4f) - max(column.x, x - 4.4f)
                if (under <= 0f) continue
                sum += under * column.top
                wide += under
            }
            return sum / wide - 1.5f
        }

        private fun half(pen: ScenePen, rock: Bitmap, from: Float, to: Float) {
            if (from >= to) return
            val canvas = pen.canvas
            canvas.save()
            canvas.clipRect(from, 0f, to, SceneMath.SIZE)
            pen.picture(rock, 0f, ROCK_TOP, SceneMath.SIZE, ROCK_HEIGHT)
            canvas.restore()
        }

        /**
         * Water does not fall as one piece. The same picture falls three times, slow and wide, then
         * faster and closer to the middle, and what is bright in one shows through the gaps of the
         * others. Ice is the slowest of them, standing still, and ends in points above the pool.
         */
        private fun fall(pen: ScenePen, x: Float, top: Float, now: SceneMoment) {
            val canvas = pen.canvas
            val spread = lerp(4f, 8.6f, now.flow)
            canvas.save()
            canvas.clipRect(x - 15f, top, x + 15f, POOL)
            if (now.flow < 1f) canvas.clipPath(icicles(pen, x, top, now.flow))
            val shape = pen.shape {
                val middle = lerp(4.4f, spread, .3f)
                moveTo(x - 4.4f, top)
                lineTo(x + 4.4f, top)
                lineTo(x + middle, 96f)
                lineTo(x + spread * .94f, POOL)
                lineTo(x - spread * .94f, POOL)
                lineTo(x - middle, 96f)
                close()
            }
            pen.through(now.heardInk)
            canvas.drawPath(shape, pen.shade(veil))
            // Ice has no gaps.
            if (now.flow < 1f) canvas.drawPath(shape, pen.fill(faded(frozen, .5f * (1f - now.flow))))
            layer(pen, x, top, now, spread, speed = .62f, start = .13f, alpha = lerp(.8f, .66f, now.flow))
            if (now.flow > 0f) {
                layer(pen, x, top, now, spread * .8f, speed = .95f, start = .57f, alpha = .56f * now.flow, turned = true)
                layer(pen, x, top, now, spread * 1.14f, speed = 1.3f, start = .31f, alpha = .32f * now.flow)
            }
            pen.through(null)
            canvas.translate(0f, top)
            canvas.drawRect(x - 5.4f, 0f, x + 5.4f, 3.4f, pen.shade(lip))
            canvas.restore()
        }

        /** The outline of the frozen fall. The points go below the pool as the water starts again. */
        private fun icicles(pen: ScenePen, x: Float, top: Float, flow: Float): Path {
            val down = flow * 90f
            val wide = 5.6f + flow * 10f
            return pen.shape {
                moveTo(x - wide, top)
                lineTo(x + wide, top)
                for (corner in ICE.indices step 2) lineTo(x + wide * ICE[corner], ICE[corner + 1] + down)
                close()
            }
        }

        /**
         * The picture is drawn twice so that it repeats downwards. It is laid on the shape of the
         * fall, which leaves the rock straight down and then spreads. Its rows are further apart the
         * lower they are, so the water gains speed as it falls, and its lower end sways a little.
         */
        private fun layer(
                pen: ScenePen, x: Float, top: Float, now: SceneMoment, spread: Float, speed: Float,
                start: Float, alpha: Float, turned: Boolean = false
        ) {
            val fallen = (now.seconds * speed + start) % 1f
            for (copy in -1..0) {
                for (row in 0..ROWS) {
                    val place = row.toFloat() / ROWS + copy + fallen
                    val along = place.coerceIn(0f, 1f)
                    val half = lerp(4.8f, spread, along * along) * if (turned) -1f else 1f
                    val sway = .55f * along * along * now.flow * WavyProgress.envelope(along, 1f, .2f) *
                            sin(now.seconds * WavyProgress.RADIANS_PER_SECOND + start * 9f - along * 2.4f)
                    // Straight down from the edge, then out to the pool.
                    val y = when {
                        place < 0f -> top + place * 62f
                        place > 1f -> POOL + (place - 1f) * 180f
                        else -> (1f - along) * (1f - along) * top +
                                2f * along * (1f - along) * (top + 31f) + along * along * POOL
                    }
                    mesh[row * 4] = x + sway - half
                    mesh[row * 4 + 1] = y
                    mesh[row * 4 + 2] = x + sway + half
                    mesh[row * 4 + 3] = y
                }
                pen.canvas.drawBitmapMesh(water, 1, ROWS, mesh, 0, null, 0, pen.fill(faded(BLACK, alpha)))
            }
        }

        /** Where the water lands: mist that drifts away from it, and rings that travel outwards. */
        private fun pool(pen: ScenePen, x: Float, now: SceneMoment) {
            val canvas = pen.canvas
            canvas.save()
            canvas.clipRect(0f, POOL - 4f, SceneMath.SIZE, POOL + 16f)
            val travelled = now.seconds * RINGS_PER_SECOND % 1f
            for (index in 0..RINGS) {
                val ring = index + travelled - 1f
                val y = POOL + 1f + ring * 3.1f
                val half = min(SceneMath.halfWidth(y, 8f), 16f + ring * 24f)
                // The first one appears out of the spray, and the last one fades out.
                val strength = (.55f - .12f * ring) * (ring + 1f).coerceIn(0f, 1f)
                if (half <= 0f || strength <= 0f) continue
                val flat = 1.2f + ring * .6f
                canvas.drawOval(x - half, y - flat, x + half, y + flat,
                        pen.stroke(faded(ripple, strength * now.flow), .8f))
            }
            canvas.restore()
            pen.glow(x, POOL - 1f, 25f, spray, .42f * now.flow)
            for (index in 0 until CLOUDS) {
                val age = (now.seconds * .15f + index / CLOUDS.toFloat()) % 1f
                val aside = if (index % 2 == 0) 1f else -1f
                val wide = lerp(22f, 50f, age)
                val high = wide * .46f
                pen.picture(mist, x + aside * age * 6f - wide / 2f, POOL + 4f - high * lerp(.66f, .8f, age),
                        wide, high, now.flow * smooth(0f, .3f, age) * (1f - age) * .8f)
            }
        }
    }

    /** The lower end of the ice, from right to left: how far to the side in parts of its width, and the height. */
    private val ICE = floatArrayOf(1f, 100f, .78f, 124f, .52f, 108f, .14f, 146f, -.2f, 116f, -.52f, 134f,
            -.74f, 104f, -1f, 115f)
    private const val ROWS = 12
    private const val RINGS = 4
    private const val RINGS_PER_SECOND = WavyProgress.CYCLES_PER_SECOND
    private const val CLOUDS = 4

    private fun tint(song: SceneSong) = mix(song.colors.m[80], WHITE, .7f)

    private fun rock(song: SceneSong, pen: ScenePen, lit: Boolean): Bitmap =
            pen.paint(song.scale, height = ROCK_HEIGHT) {
                canvas.translate(0f, -ROCK_TOP)
                val light = song.cover?.shader(0f, 24f, SceneMath.SIZE, 118f, focusY = .46f)
                        ?: LinearGradient(0f, 33f, 0f, 140f, song.colors.m[40], song.colors.m[20],
                                Shader.TileMode.CLAMP)
                val end = if (lit) mix(0xFF0A0A0C.toInt(), song.colors.m[30], .75f) else 0xFF111114.toInt()
                columnsOf(song.title, song.artist).forEach { column(this, it, light.takeIf { lit }, end) }
            }

    private fun column(pen: ScenePen, column: Column, light: Shader?, end: Int) {
        val c = column
        val low = c.bottom - HEXAGON
        val shape = if (light != null) null else LinearGradient(0f, c.top, 0f, c.bottom,
                intArrayOf(faded(BLACK, .45f), faded(BLACK, .1f), faded(BLACK, .35f)),
                floatArrayOf(0f, .6f, 1f), Shader.TileMode.CLAMP)
        fun face(dark: Float, shine: Float, vararg points: Float) {
            val path = pen.polygon(*points)
            if (light != null) {
                pen.canvas.drawPath(path, pen.shade(light))
                pen.canvas.drawPath(path, pen.fill(faded(BLACK, dark)))
                if (shine > 0f) pen.canvas.drawPath(path, pen.fill(faded(WHITE, shine)))
            } else {
                pen.canvas.drawPath(path, pen.fill(mix(BLACK, 0xFF54545C.toInt(), 1f - dark * 1.05f)))
                pen.canvas.drawPath(path, pen.shade(shape!!))
            }
        }
        face(.42f, 0f, c.x, c.top + 1.5f, c.left, c.top - 1.5f, c.left, low, c.x, c.bottom)
        face(.04f, .07f, c.left, c.top - 1.5f, c.right, c.top - 1.5f, c.right, low, c.left, low)
        face(.62f, 0f, c.right, c.top - 1.5f, c.end, c.top + 1.5f, c.end, c.bottom, c.right, low)
        val hexagon = hexagon(pen, c)
        pen.canvas.drawPath(hexagon, pen.fill(end))
        pen.canvas.drawPath(hexagon, pen.stroke(faded(BLACK, .75f), .6f))
    }

    private fun hexagon(pen: ScenePen, c: Column) = pen.polygon(
            c.x, c.bottom, c.left, c.bottom - HEXAGON, c.right, c.bottom - HEXAGON,
            c.end, c.bottom, c.right, c.bottom + HEXAGON, c.left, c.bottom + HEXAGON)

    private const val WATER_WIDTH = 19f
    private const val WATER_HEIGHT = 124f

    /**
     * Falling water: long streaks that are thick in some places and torn in others, with an edge
     * that frays. Its lower end goes on where its upper end starts.
     */
    private fun water(song: SceneSong, pen: ScenePen): Bitmap {
        val fine = SceneNoise(9, 34, 6)
        val streaks = SceneNoise(23, 17, 9)
        val clumps = SceneNoise(41, 7, 5)
        val edge = SceneNoise(57, 2, 11)
        val thin = mix(song.colors.m[80], WHITE, .5f)
        return pen.dots(song.scale * 1.5f, WATER_WIDTH, WATER_HEIGHT) { x, y ->
            val across = x / WATER_WIDTH
            val down = y / WATER_HEIGHT
            val aside = abs(across * 2f - 1f)
            val thick = .46f * fine.at(across * 34f, down * 6f) + .34f * streaks.at(across * 17f, down * 9f) +
                    .2f * clumps.at(across * 7f, down * 5f)
            val frayed = aside + (edge.at(if (across < .5f) 0f else 1f, down * 11f) - .5f) * .42f
            val here = (1f - smooth(.42f, .98f, frayed)) * smooth(.35f, .77f, thick)
            faded(mix(thin, WHITE, smooth(.46f, .76f, thick)), here)
        }
    }

    private const val MIST_WIDTH = 40f
    private const val MIST_HEIGHT = 20f

    /** A small cloud of spray. */
    private fun mist(song: SceneSong, pen: ScenePen): Bitmap {
        val large = SceneNoise(71, 6, 4)
        val small = SceneNoise(83, 13, 8)
        val color = mix(song.colors.m[80], WHITE, .6f)
        return pen.dots(song.scale, MIST_WIDTH, MIST_HEIGHT) { x, y ->
            val across = x / MIST_WIDTH * 2f - 1f
            val down = y / MIST_HEIGHT * 2f - 1f
            val away = across * across + down * down
            val thick = .7f * large.at((across + 1f) * 2.5f, (down + 1f) * 1.5f) +
                    .3f * small.at((across + 1f) * 5.5f, (down + 1f) * 3.5f)
            faded(color, (1f - smooth(0f, 1f, away)) * (.35f + .65f * smooth(.1f, .9f, thick)))
        }
    }

    override fun lines(now: SceneMoment): List<SceneLine> = listOf(
            SceneLine(SceneLine.Part.CLOCK, y = 20f, size = 12.5f, color = faded(WHITE, .72f),
                    width = 2f * SceneMath.halfWidth(12f, 6f), top = 6f, marksPause = true),
            SceneLine(SceneLine.Part.TITLE, y = 183f, size = 19f, color = WHITE,
                    width = 2f * SceneMath.halfWidth(183f, 10f), top = 163f),
            SceneLine(SceneLine.Part.ARTIST, y = 200f, size = 12.5f, color = now.colors.m[80],
                    width = 2f * SceneMath.halfWidth(200f, 9f), top = 187f))

    override fun speed(now: SceneMoment): Float = when {
        !now.playing -> 0f
        now.decorated -> 110f
        now.durationMs > 0L && now.progress != null -> 201_000f / now.durationMs
        else -> 0f
    }

    override fun drawAlwaysOn(pen: ScenePen, now: SceneMoment) {
        val canvas = pen.canvas
        for (column in columnsOf(now.title, now.artist)) {
            // One that the edge would cut through is left out.
            val low = column.bottom + HEXAGON
            if (column.x < SceneMath.CENTER - SceneMath.halfWidth(low, 7f) ||
                    column.end > SceneMath.CENTER + SceneMath.halfWidth(low, 7f)) continue
            canvas.drawPath(hexagon(pen, column), pen.stroke(now.ink(.34f), .9f))
            canvas.drawLine(column.x, column.bottom, column.x, column.bottom - 26f,
                    pen.stroke(now.ink(.34f), .9f))
        }
        if (now.showProgress) {
            val x = fallAt(now)
            for (across in WATER_LINES) {
                canvas.drawLine(x + across, 60f, x + across * 1.6f, POOL, pen.stroke(now.ink(.85f), .9f))
            }
        }
        now.clock?.let {
            pen.clock(it, SceneMath.CENTER, 56f, Lettering(SceneFont(now.clockFamily, 300), 32f), now.ink(.9f))
        }
        if (now.showTitle) {
            pen.line(now.title, SceneMath.CENTER, 183f, Lettering(SceneFont(now.titleFamily, 500), 15f),
                    now.titleInk, 160f, min = 12f)
        }
    }

    private val WATER_LINES = floatArrayOf(-3f, 0f, 3f)
}
