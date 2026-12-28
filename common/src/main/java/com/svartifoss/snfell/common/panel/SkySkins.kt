package com.svartifoss.snfell.common.panel

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Basalt columns under an aurora: hexagonal slabs, prisms and a lit cliff. */
object BasaltSkin : PanelSkin("basalt") {
    private const val ROCK = 0xFF18181E.toInt()
    private const val FACE = 0xFF2C2C37.toInt()

    override fun fill(colors: PanelColors) = ROCK
    override fun onFill(colors: PanelColors) = mix(colors.lit, colors.litSecond, .5f)

    private fun slab(pen: SkinPen, r: RectF): Path = pen.path.apply {
        val tip = min(r.height() * .34f, r.width() * .2f)
        reset()
        moveTo(r.left, r.centerY())
        lineTo(r.left + tip, r.top)
        lineTo(r.right - tip, r.top)
        lineTo(r.right, r.centerY())
        lineTo(r.right - tip, r.bottom)
        lineTo(r.left + tip, r.bottom)
        close()
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        pen.fillPath(ROCK, slab(pen, r))
        pen.clipped(slab(pen, r)) {
            pen.line(r.left, r.centerY(), r.left + r.height() * .55f, r.bottom, white(.1f), pen.dp(1f))
            pen.line(r.right, r.centerY(), r.right - r.height() * .55f, r.bottom, white(.1f), pen.dp(1f))
            pen.fillShader(pen.linear(r.left, 0f, r.right, 0f, intArrayOf(colors.lit, colors.litSecond)),
                    pen.roundPath(RectF(r.left, r.top, r.right, r.top + pen.dp(3f)), 0f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val hex = pen.polygon(cx, cy, radius, 6, -90f)
        if (on) pen.fillShader(pen.linear(cx - radius, cy - radius, cx + radius, cy + radius,
                intArrayOf(colors.lit, colors.litSecond)), hex)
        else pen.fillPath(ROCK, hex)
        // The top face of the column.
        val w = radius * .866f
        pen.path.reset()
        pen.path.moveTo(cx, cy - radius)
        pen.path.lineTo(cx + w, cy - radius * .5f)
        pen.path.lineTo(cx, cy - radius * .1f)
        pen.path.lineTo(cx - w, cy - radius * .5f)
        pen.path.close()
        pen.fillPath(if (on) white(.2f) else FACE)
        pen.strokePath(white(.16f), pen.dp(1f), pen.polygon(cx, cy, radius - pen.dp(.5f), 6, -90f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val count = 15
        val width = (pen.piece(track, count) * .8f).coerceAtMost(band * 1.1f)
        for (i in 0 until count) {
            val t = (i + .5f) / count
            val height = band * (.7f + pen.noise(i) * .9f)
            val lit = i / count.toFloat() < level
            val color = if (lit) mix(colors.lit, colors.litSecond, t) else FACE
            pen.at(track, t, towardX, towardY) {
                pen.rect(-width / 2f, -band * .45f, width / 2f, -band * .45f + height, faded(color, .72f))
                val cap = -band * .45f + height
                pen.polygon(0f, cap, width / 2f, 6, 0f)
                pen.fillPath(if (lit) mix(color, WHITE, .35f) else 0xFF44444F.toInt())
            }
        }
    }
}

/** A planet and its moon: capsules crossed by an orbit, and a ringed planet on an orbit line. */
object SatelliteSkin : PanelSkin("satellite") {
    private const val SPACE = 0xFF1A1521.toInt()

    override fun fill(colors: PanelColors) = SPACE
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, SPACE, corner)
        pen.clipped(pen.roundPath(r, corner)) {
            val cx = r.right - r.height() * .7f
            if (quiet) return@clipped
            pen.canvas.save()
            pen.canvas.rotate(-18f, cx, r.centerY())
            pen.oval(cx, r.centerY(), r.height() * 1.15f, r.height() * .3f, white(.16f), pen.dp(1.2f))
            pen.canvas.restore()
            pen.disc(r.right - r.height() * .3f, r.top + r.height() * .24f, r.height() * .06f, colors.lit)
            for (i in 0 until 7) {
                pen.disc(r.left + r.width() * pen.noise(i + 3), r.top + r.height() * pen.noise(i + 40),
                        pen.dp(.7f), white(.4f))
            }
        }
        pen.frame(r, white(.1f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val planet = radius * .78f
        val body = if (on) onFill(colors) else mix(colors.litSecond, SPACE, .62f)
        pen.disc(cx, cy, planet, body)
        pen.clipped(pen.circlePath(cx, cy, planet)) {
            pen.disc(cx + planet * .72f, cy + planet * .5f, planet, black(.26f))
        }
        pen.canvas.save()
        pen.canvas.rotate(-24f, cx, cy)
        pen.arc(cx, cy, radius * .99f, radius * .3f, -20f, 220f,
                if (on) white(.75f) else white(.42f), pen.dp(1.6f))
        pen.canvas.restore()
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.24f), pen.dp(1.4f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        val trail = 6
        for (i in 0 until trail) {
            val from = level * i / trail
            val to = level * (i + 1) / trail
            if (to - from > .002f) pen.strokePath(faded(colors.lit, .2f + .8f * (i + 1) / trail),
                    band * .22f * (.5f + .5f * (i + 1) / trail),
                    pen.trackLine(track, from, to, towardX, towardY))
        }
        pen.at(track, level, towardX, towardY) {
            pen.disc(0f, 0f, band * .66f, colors.lit)
            pen.clipped(pen.circlePath(0f, 0f, band * .66f)) {
                pen.disc(band * .42f, band * .3f, band * .66f, black(.28f))
            }
            pen.oval(0f, 0f, band * 1.12f, band * .34f, white(.8f), pen.dp(1.3f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The near half of an orbit around the cover, and its moon.
        val radius = box.width() / 2f
        val cx = box.centerX()
        val cy = box.centerY()
        val orbit = if (playing) colors.lit else white(.55f)
        pen.canvas.save()
        pen.canvas.rotate(-18f, cx, cy)
        pen.arc(cx, cy, radius + pen.dp(3f), radius * .36f, 0f, 180f, orbit, pen.dp(1.4f))
        pen.disc(cx - radius - pen.dp(3f), cy, pen.dp(2.4f), orbit)
        pen.canvas.restore()
    }
}

/** The sea at sunset: bands of water with a half sun, and two waves that fill up. */
object SwellSkin : PanelSkin("swell") {
    private fun sea(colors: PanelColors) = mix(colors.litSecond, 0xFF07121C.toInt(), .62f)

    override fun fill(colors: PanelColors) = sea(colors)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun wave(pen: SkinPen, r: RectF, y: Float, amplitude: Float, turn: Float, color: Int) {
        pen.path.reset()
        pen.path.moveTo(r.left, y)
        var x = r.left
        while (x < r.right) {
            x = minOf(r.right, x + pen.dp(3f))
            val taper = WavyProgress.envelope(x - r.left, r.width(), pen.dp(14f))
            pen.path.lineTo(x, y + amplitude * taper * sin(x / pen.dp(7f) + turn))
        }
        pen.strokePath(color, pen.dp(1.6f))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() * .42f
        pen.fillShader(pen.linear(0f, r.top, 0f, r.bottom,
                intArrayOf(mix(sea(colors), colors.lit, .22f), sea(colors))), pen.roundPath(r, corner))
        pen.clipped(pen.roundPath(r, corner)) {
            if (!quiet) pen.disc(r.right - r.height() * .55f, r.bottom, r.height() * .36f, faded(colors.lit, .7f))
            wave(pen, r, r.bottom - r.height() * .16f, pen.dp(1.8f), 0f, white(.22f))
            wave(pen, r, r.bottom - r.height() * .06f, pen.dp(1.8f), 2f, faded(colors.lit, .5f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) onFill(colors) else sea(colors))
        pen.clipped(pen.circlePath(cx, cy, radius)) {
            val box = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
            wave(pen, box, cy + radius * .5f, pen.dp(2f), 0f, if (on) faded(sea(colors), .6f) else white(.3f))
            wave(pen, box, cy + radius * .72f, pen.dp(2f), 2.4f,
                    if (on) faded(sea(colors), .8f) else faded(colors.lit, .55f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.22f), pen.dp(1.4f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level <= .005f) return
        val length = pen.dp(17f)
        pen.strokePath(faded(colors.litSecond, .7f), band * .2f, pen.trackLine(track, 0f, level,
                towardX, towardY, inward = band * .52f, amplitude = band * .18f, wavelength = length))
        pen.strokePath(colors.lit, band * .42f, pen.trackLine(track, 0f, level,
                towardX, towardY, inward = -band * .04f, amplitude = band * .24f, wavelength = length))
        pen.at(track, level, towardX, towardY) { pen.disc(0f, 0f, band * .42f, colors.lit) }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The cover stands in the water, higher for the song that plays.
        pen.clipped(outline) {
            val level = box.bottom - box.height() * if (playing) .28f else .18f
            val step = box.width() / 12f
            pen.path.reset()
            pen.path.moveTo(box.left, box.bottom)
            for (i in 0..12) {
                val taper = WavyProgress.envelope(i.toFloat(), 12f, 3f)
                pen.path.lineTo(box.left + step * i, level + taper * sin(i * PI / 3).toFloat() * pen.dp(1.8f))
            }
            pen.path.lineTo(box.right, box.bottom)
            pen.path.close()
            pen.fillPath(faded(colors.lit, .62f))
            pen.strokePath(white(.5f), pen.dp(1f))
        }
    }
}

/** The moon: its phases along the volume, craters on the buttons and stairs on the rows. */
object LunarSkin : PanelSkin("lunar") {
    private const val NIGHT = 0xFF121735.toInt()
    private const val MOON = 0xFFE3E8FF.toInt()

    override fun fill(colors: PanelColors) = NIGHT
    override fun ink(colors: PanelColors) = MOON
    override fun onFill(colors: PanelColors) = mix(MOON, colors.lit, .18f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(13f), r.height() / 2f)
        pen.rect(r, NIGHT, corner)
        pen.clipped(pen.roundPath(r, corner)) {
            val step = r.height() * .2f
            for (i in 0 until if (quiet) 0 else 5) {
                pen.rect(r.right - step * (i + 1) * 1.1f, r.top + step * i, r.right, r.top + step * (i + 1),
                        faded(mix(MOON, colors.lit, .45f), .07f + .025f * i))
            }
            for (i in 0 until 8) {
                pen.disc(r.left + r.width() * pen.noise(i + 7), r.top + r.height() * pen.noise(i + 60),
                        pen.dp(.7f), white(.45f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.disc(cx, cy, radius, onFill(colors))
            pen.disc(cx - radius * .42f, cy - radius * .38f, radius * .16f, faded(NIGHT, .13f))
            pen.disc(cx + radius * .48f, cy + radius * .22f, radius * .22f, faded(NIGHT, .13f))
            pen.disc(cx - radius * .1f, cy + radius * .58f, radius * .12f, faded(NIGHT, .13f))
        } else {
            pen.disc(cx, cy, radius, faded(MOON, .7f))
            pen.clipped(pen.circlePath(cx, cy, radius)) {
                pen.disc(cx + radius * .26f, cy - radius * .08f, radius * 1.02f, NIGHT)
            }
            pen.ring(cx, cy, radius - pen.dp(.5f), faded(MOON, .22f), pen.dp(1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val moons = 9
        val radius = min(band * .62f, pen.piece(track, moons) * .42f)
        for (i in 0 until moons) {
            val t = (i + .5f) / moons
            val part = (level * moons - i).coerceIn(0f, 1f)
            pen.at(track, t, towardX, towardY) {
                pen.disc(0f, 0f, radius, NIGHT)
                if (part > 0f) pen.clipped(pen.circlePath(0f, 0f, radius)) {
                    pen.disc(-radius * 2f * (1f - part), 0f, radius, mix(MOON, colors.lit, .3f))
                }
                pen.ring(0f, 0f, radius - pen.dp(.5f), faded(MOON, .45f), pen.dp(1f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The cover as a moon: a crescent of light while it waits, all of it lit while it plays.
        val rim = pen.inset(outline, box, pen.dp(1.1f))
        if (playing) {
            pen.strokePath(MOON, pen.dp(2.2f), rim)
        } else {
            val reach = pen.dp(3f)
            pen.canvas.save()
            pen.canvas.clipRect(box.left - reach, box.top - reach, box.centerX() - box.width() * .12f,
                    box.bottom + reach)
            pen.strokePath(MOON, pen.dp(2.2f), rim)
            pen.canvas.restore()
        }
    }
}

/** A constellation: stars joined by hairlines, lighting one after the other. */
object StarsSkin : PanelSkin("stars") {
    private const val SKY = 0xFF10111F.toInt()

    override fun fill(colors: PanelColors) = SKY
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .35f)

    private fun sparkle(pen: SkinPen, x: Float, y: Float, size: Float, color: Int) {
        val waist = size * .22f
        pen.path.reset()
        pen.path.moveTo(x, y - size)
        pen.path.lineTo(x + waist, y - waist)
        pen.path.lineTo(x + size, y)
        pen.path.lineTo(x + waist, y + waist)
        pen.path.lineTo(x, y + size)
        pen.path.lineTo(x - waist, y + waist)
        pen.path.lineTo(x - size, y)
        pen.path.lineTo(x - waist, y - waist)
        pen.path.close()
        pen.fillPath(color)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, SKY, corner)
        val h = r.height()
        val xs = floatArrayOf(r.right - h * 1.9f, r.right - h * 1.35f, r.right - h * .95f, r.right - h * .45f)
        val ys = floatArrayOf(r.top + h * .74f, r.top + h * .3f, r.top + h * .58f, r.top + h * .26f)
        pen.clipped(pen.roundPath(r, corner)) {
            for (i in 0 until 9) {
                pen.disc(r.left + r.width() * pen.noise(i + 11), r.top + r.height() * pen.noise(i + 50),
                        pen.dp(.7f), white(.32f))
            }
        }
        if (!quiet) pen.clipped(pen.roundPath(r, corner)) {
            for (i in 0 until 3) pen.line(xs[i], ys[i], xs[i + 1], ys[i + 1], white(.2f), pen.dp(.9f))
            for (i in 0 until 3) pen.disc(xs[i], ys[i], pen.dp(1.4f), white(.6f))
            sparkle(pen, xs[3], ys[3], pen.dp(5f), colors.lit)
        }
        pen.frame(r, white(.1f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .97f
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.fillShader(pen.radial(cx, cy, radius, onFill(colors), faded(onFill(colors), .75f)),
                    pen.circlePath(cx, cy, radius))
        } else {
            pen.disc(cx, cy, radius, SKY)
            pen.ring(cx, cy, radius * .8f, white(.18f), pen.dp(1f))
        }
        val color = if (on) faded(onInk(colors), .5f) else colors.lit
        for (i in 0 until 4) {
            val a = PI / 2 * i
            val x = cx + (radius * .8f * cos(a)).toFloat()
            val y = cy + (radius * .8f * sin(a)).toFloat()
            sparkle(pen, x, y, pen.dp(3.4f), color)
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val stars = 9
        var previousX = 0f
        var previousY = 0f
        val where = FloatArray(2)
        val normal = FloatArray(2)
        for (i in 0 until stars) {
            val t = i / (stars - 1f)
            track.pointAt(t, where)
            track.normalAt(t, normal)
            val toward = if ((towardX - where[0]) * normal[0] + (towardY - where[1]) * normal[1] >= 0f) 1f else -1f
            val shift = (pen.noise(i + 11) - .35f) * band * 1.5f * toward
            val x = where[0] + normal[0] * shift
            val y = where[1] + normal[1] * shift
            val lit = i / stars.toFloat() < level
            if (i > 0) pen.line(previousX, previousY, x, y, if (lit) white(.65f) else white(.16f), pen.dp(1f))
            if (lit) sparkle(pen, x, y, band * .62f, mix(colors.lit, WHITE, .3f))
            else pen.disc(x, y, band * .2f, white(.4f))
            previousX = x
            previousY = y
        }
    }

    // The constellation would run through a long title; the cover's star says it instead.
    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A star beside the cover, bright for the song that plays.
        pen.strokePath(white(.24f), pen.dp(1f), pen.inset(outline, box, 0f))
        sparkle(pen, box.right - pen.dp(3f), box.top + pen.dp(3f), pen.dp(if (playing) 7f else 4.5f),
                if (playing) colors.lit else white(.8f))
        pen.disc(box.left + pen.dp(2f), box.bottom - pen.dp(7f), pen.dp(1.2f), white(.85f))
        pen.disc(box.left + pen.dp(7f), box.bottom - pen.dp(2f), pen.dp(.8f), white(.65f))
    }
}
