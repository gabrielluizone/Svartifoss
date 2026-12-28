package com.svartifoss.snfell.common.panel

import android.graphics.DashPathEffect
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Cut paper: torn strips and uneven circles, each with a second sheet behind it. */
object CutoutSkin : PanelSkin("cutout") {
    override fun fill(colors: PanelColors) = colors.lit
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .42f)

    /** The outline of a strip whose long edges were torn by hand. */
    private fun torn(pen: SkinPen, r: RectF, seed: Int): Path = pen.path.apply {
        val step = pen.dp(7f)
        val rough = pen.dp(2.2f)
        reset()
        var x = r.left
        var i = seed
        moveTo(r.left, r.top + rough * pen.noise(i))
        while (x < r.right - step) {
            x += step
            i++
            lineTo(x, r.top + rough * pen.noise(i))
        }
        lineTo(r.right, r.top + rough * pen.noise(i + 1))
        lineTo(r.right - rough * pen.noise(i + 2), r.bottom - rough * pen.noise(i + 3))
        x = r.right
        while (x > r.left + step) {
            x -= step
            i++
            lineTo(x, r.bottom - rough * pen.noise(i + 5))
        }
        lineTo(r.left, r.bottom - rough * pen.noise(i + 7))
        close()
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val front = RectF(r.left, r.top, r.right - pen.dp(3f), r.bottom - pen.dp(3f))
        val back = RectF(r.left + pen.dp(3f), r.top + pen.dp(3f), r.right, r.bottom)
        pen.fillPath(colors.litSecond, torn(pen, back, 40))
        pen.fillPath(fill(colors), torn(pen, front, 3))
        pen.clipped(torn(pen, front, 3)) {
            for (i in 0 until 40) {
                pen.disc(front.left + front.width() * pen.noise(i), front.top + front.height() * pen.noise(i + 80),
                        pen.dp(.7f), black(.13f))
            }
        }
    }

    private fun blob(pen: SkinPen, cx: Float, cy: Float, radius: Float, seed: Int): Path = pen.path.apply {
        val points = 20
        reset()
        for (i in 0 until points) {
            val a = 2 * PI * i / points
            val r = radius * (.9f + pen.noise(seed + i) * .1f)
            val x = cx + (r * cos(a)).toFloat()
            val y = cy + (r * sin(a)).toFloat()
            if (i == 0) moveTo(x, y) else lineTo(x, y)
        }
        close()
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) - pen.dp(2f)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.fillPath(if (on) colors.lit else colors.litSecond,
                blob(pen, cx + pen.dp(2f), cy + pen.dp(2f), radius, 70))
        pen.fillPath(if (on) onFill(colors) else fill(colors), blob(pen, cx - pen.dp(1f), cy - pen.dp(1f), radius, 9))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val pieces = 11
        val half = pen.piece(track, pieces) * .41f
        for (i in 0 until pieces) {
            val t = (i + .5f) / pieces
            val lit = i / pieces.toFloat() < level
            pen.at(track, t, towardX, towardY) {
                val top = -band * (.55f + pen.noise(i) * .2f)
                val bottom = band * (.6f + pen.noise(i + 30) * .5f)
                pen.path.reset()
                pen.path.moveTo(-half + pen.dp(pen.noise(i + 1) * 2f), top)
                pen.path.lineTo(half, top + pen.dp(pen.noise(i + 2) * 3f))
                pen.path.lineTo(half - pen.dp(pen.noise(i + 3) * 2f), bottom)
                pen.path.lineTo(-half, bottom - pen.dp(pen.noise(i + 4) * 3f))
                pen.path.close()
                pen.fillPath(if (lit) (if (i % 2 == 0) colors.lit else colors.litSecond) else white(.16f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A strip of tape holds the cover's corner down.
        val x = box.left + box.width() * .17f
        val y = box.top + box.height() * .17f
        val long = box.width() * .3f
        val wide = box.height() * .09f
        pen.canvas.save()
        pen.canvas.rotate(-45f, x, y)
        pen.rect(x - long, y - wide, x + long, y + wide,
                faded(if (playing) colors.lit else colors.litSecond, .9f))
        pen.canvas.restore()
    }
}

/** An admission ticket: a notched stub with its perforation, and a scalloped stamp. */
object TicketSkin : PanelSkin("ticket") {
    private const val PRINT = 0xFF2A141C.toInt()

    private fun paper(colors: PanelColors) = mix(colors.lit, WHITE, .66f)

    override fun fill(colors: PanelColors) = paper(colors)
    override fun ink(colors: PanelColors) = PRINT
    override fun onFill(colors: PanelColors) = colors.lit

    private fun stub(pen: SkinPen, r: RectF, notch: Float, corner: Float): Path {
        val shape = pen.roundPath(r, corner)
        val bites = Path()
        bites.addCircle(r.left, r.centerY(), notch, Path.Direction.CW)
        bites.addCircle(r.right, r.centerY(), notch, Path.Direction.CW)
        shape.op(bites, Path.Op.DIFFERENCE)
        return shape
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(9f), r.height() / 4f)
        val notch = min(pen.dp(8f), r.height() * .17f)
        pen.fillPath(paper(colors), stub(pen, r, notch, corner))
        pen.clipped(stub(pen, r, notch, corner)) {
            for (i in 0 until 50) {
                pen.disc(r.left + r.width() * pen.noise(i + 2), r.top + r.height() * pen.noise(i + 70),
                        pen.dp(.6f), faded(PRINT, .1f))
            }
            val tear = r.right - min(r.height() * .66f, r.width() * .22f)
            var y = r.top + pen.dp(3f)
            while (!quiet && y < r.bottom - pen.dp(3f)) {
                pen.line(tear, y, tear, y + pen.dp(3f), faded(PRINT, .4f), pen.dp(1.3f))
                y += pen.dp(7f)
            }
            pen.rect(r.left, r.bottom - pen.dp(3f), r.right, r.bottom, colors.lit)
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.fillPath(if (on) onFill(colors) else paper(colors), pen.scallop(cx, cy, radius, 18, .1f))
        pen.ring(cx, cy, radius * .73f, faded(if (on) onInk(colors) else PRINT, .45f), pen.dp(1.2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val stubs = 12
        val half = pen.piece(track, stubs) * .47f
        for (i in 0 until stubs) {
            val t = (i + .5f) / stubs
            val part = (level * stubs - i).coerceIn(0f, 1f)
            pen.at(track, t, towardX, towardY) {
                val box = RectF(-half, -band * .66f, half, band * .66f)
                val shape = stub(pen, box, band * .18f, pen.dp(2f))
                pen.fillPath(faded(paper(colors), .22f), shape)
                if (part > 0f) {
                    pen.clipped(stub(pen, box, band * .18f, pen.dp(2f))) {
                        pen.rect(box.left, box.top, box.left + box.width() * part, box.bottom, paper(colors))
                        pen.rect(box.left, box.bottom - band * .26f, box.left + box.width() * part, box.bottom, colors.lit)
                    }
                }
            }
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // Punched like the stub it is printed on.
        val notch = box.width() * .12f
        pen.clipped(outline) {
            var x = box.left + pen.dp(2f)
            while (x < box.right - pen.dp(2f)) {
                pen.line(x, box.top + pen.dp(2.4f), x + pen.dp(2.2f), box.top + pen.dp(2.4f), white(.85f), pen.dp(1f))
                pen.line(x, box.bottom - pen.dp(2.4f), x + pen.dp(2.2f), box.bottom - pen.dp(2.4f), white(.85f), pen.dp(1f))
                x += pen.dp(5.2f)
            }
        }
        pen.disc(box.left, box.centerY(), notch, surface)
        pen.disc(box.right, box.centerY(), notch, surface)
    }
}

/** A metro line: station signs, station markers and a train at the volume's level. */
object TransitSkin : PanelSkin("transit") {
    private const val SIGN = 0xFF161B20.toInt()

    override fun fill(colors: PanelColors) = SIGN
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(9f), r.height() / 3f)
        pen.rect(r, SIGN, corner)
        pen.clipped(pen.roundPath(r, corner)) {
            pen.rect(r.left, r.top, r.left + pen.dp(6f), r.bottom, colors.lit)
            val y = r.bottom - pen.dp(5f)
            pen.line(r.left + pen.dp(6f), y, r.right - pen.dp(14f), y, faded(colors.lit, .75f), pen.dp(2.4f))
            pen.disc(r.right - pen.dp(14f), y, pen.dp(4.2f), WHITE)
            pen.disc(r.right - pen.dp(14f), y, pen.dp(2f), SIGN)
        }
        pen.frame(r, white(.14f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val width = radius * .15f
        pen.disc(cx, cy, radius, if (on) onFill(colors) else SIGN)
        pen.ring(cx, cy, radius - width / 2f, WHITE, width)
        if (on) pen.ring(cx, cy, radius - width * 1.5f, SIGN, width * .5f)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.22f), band * .48f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(colors.lit, band * .48f,
                pen.trackLine(track, 0f, level, towardX, towardY))
        for (i in 0..5) {
            val t = i / 5f
            pen.at(track, t, towardX, towardY) {
                pen.disc(0f, 0f, band * .34f, WHITE)
                pen.disc(0f, 0f, band * .17f, if (t <= level) colors.lit else SIGN)
            }
        }
        pen.at(track, level, towardX, towardY) {
            val half = band * .68f
            pen.rect(-half, -half, half, half, WHITE, half * .42f)
            pen.frame(RectF(-half, -half, half, half), colors.lit, pen.dp(2.4f), half * .42f)
            pen.rect(-half * .48f, -half * .48f, half * .48f, -half * .02f, SIGN, pen.dp(1f))
            pen.disc(-half * .32f, half * .42f, pen.dp(1.1f), SIGN)
            pen.disc(half * .32f, half * .42f, pen.dp(1.1f), SIGN)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The cover as a station on the line.
        pen.strokePath(WHITE, pen.dp(2.2f), pen.inset(outline, box, pen.dp(1.1f)))
        pen.strokePath(colors.lit, pen.dp(1.4f), pen.inset(outline, box, pen.dp(3.4f)))
        if (playing) {
            val x = box.right - pen.dp(3f)
            val y = box.bottom - pen.dp(3f)
            pen.disc(x, y, pen.dp(5f), WHITE)
            pen.disc(x, y, pen.dp(3f), colors.lit)
        }
    }
}

/** A typographic poster: solid blocks with a printed rule, and bars like condensed strokes. */
object EncoreSkin : PanelSkin("encore") {
    private const val PRINT = 0xFF0E0C16.toInt()

    private fun sheet(colors: PanelColors) = mix(colors.lit, WHITE, .34f)

    override fun fill(colors: PanelColors) = sheet(colors)
    override fun ink(colors: PanelColors) = PRINT
    override fun onFill(colors: PanelColors) = PRINT
    override fun onInk(colors: PanelColors) = Legibility.on(sheet(colors), PRINT, Legibility.GLYPH)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(4f)
        pen.rect(r, sheet(colors), corner)
        pen.frame(RectF(r).apply { inset(pen.dp(3f), pen.dp(3f)) }, faded(PRINT, .75f), pen.dp(1.4f), pen.dp(1f))
        if (!quiet) pen.clipped(pen.roundPath(r, corner)) {
            for (i in 0 until 3) {
                val x = r.right - pen.dp(9f + i * 7f)
                pen.line(x, r.top + pen.dp(7f), x - pen.dp(8f), r.bottom - pen.dp(7f),
                        faded(PRINT, .14f + .1f * (2 - i)), pen.dp(3.4f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .9f
        val cx = r.centerX()
        val cy = r.centerY()
        val block = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        pen.rect(block, if (on) sheet(colors) else PRINT, pen.dp(5f))
        pen.rect(RectF(block).apply { inset(pen.dp(3f), pen.dp(3f)) },
                if (on) PRINT else sheet(colors), pen.dp(3f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val bars = 17
        val slot = pen.piece(track, bars)
        for (i in 0 until bars) {
            val t = (i + .5f) / bars
            val lit = i / bars.toFloat() < level
            val width = slot * (.28f + pen.noise(i + 5) * .5f)
            pen.at(track, t, towardX, towardY) {
                pen.rect(-width / 2f, -band * .75f, width / 2f, band * (.5f + pen.noise(i + 50) * .9f),
                        if (lit) sheet(colors) else white(.17f))
            }
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // Matted and framed like the bill it is on.
        pen.strokePath(sheet(colors), pen.dp(2.6f), pen.inset(outline, box, pen.dp(2f)))
        pen.strokePath(PRINT, pen.dp(1.8f), pen.inset(outline, box, pen.dp(.4f)))
        if (playing) {
            pen.disc(box.right - pen.dp(2f), box.top + pen.dp(2f), pen.dp(4.4f), PRINT)
            pen.disc(box.right - pen.dp(2f), box.top + pen.dp(2f), pen.dp(2.4f), colors.lit)
        }
    }
}
