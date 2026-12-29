package com.svartifoss.snfell.common.panel

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** A tape box: the J-card's stripes on the rows, deck keys for buttons, tape and a reel. */
object CassetteSkin : PanelSkin("cassette") {
    /** A deck's key is as wide as the panel lays the button out. */
    override val wideControl = true

    private const val PAPER = 0xFFEDE3CC.toInt()
    private const val PRINT = 0xFF2B2220.toInt()
    private const val TAPE = 0xFF5D3526.toInt()
    private const val KEY = 0xFFCFCABF.toInt()
    private const val LIP = 0xFF8E897F.toInt()

    override fun fill(colors: PanelColors) = PAPER
    override fun ink(colors: PanelColors) = PRINT
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .35f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(9f), r.height() / 4f)
        pen.rect(r, PAPER, corner)
        pen.clipped(pen.roundPath(r, corner)) {
            pen.rect(r.left, r.top, r.right, r.top + r.height() * .13f, colors.lit)
            pen.rect(r.left, r.top + r.height() * .16f, r.right, r.top + r.height() * .2f, colors.litSecond)
            val line = r.bottom - r.height() * .12f
            pen.line(r.left + r.height() * .35f, line, r.right - r.height() * .35f, line,
                    faded(PRINT, .18f), pen.dp(1f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .9f
        val face = if (on) onFill(colors) else KEY
        val body = body(pen, r, .9f)
        pen.rect(body, if (on) mix(colors.lit, BLACK, .35f) else LIP, radius * .26f)
        pen.rect(body.left, body.top, body.right, body.bottom - radius * .24f, face, radius * .26f)
        pen.line(body.left + radius * .3f, body.top + pen.dp(2f), body.right - radius * .3f,
                body.top + pen.dp(2f), white(.55f), pen.dp(1.2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val tape = band * .62f
        pen.strokePath(faded(TAPE, .55f), tape, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(mix(TAPE, WHITE, .12f), tape, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.strokePath(colors.lit, band * .14f, pen.trackLine(track, 0f, level, towardX, towardY))
        }
        pen.at(track, level, towardX, towardY) {
            val radius = band * .78f
            pen.disc(0f, 0f, radius, PAPER)
            pen.disc(0f, 0f, radius * .42f, PRINT)
            for (i in 0 until 3) {
                val a = PI * 2 * i / 3 + level * PI * 4
                pen.line(0f, 0f, (radius * .8f * cos(a)).toFloat(), (radius * .8f * sin(a)).toFloat(),
                        PRINT, radius * .16f)
            }
            pen.disc(0f, 0f, radius * .14f, PAPER)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The foot of the cover is a tape's window, with its two reels.
        pen.clipped(outline) {
            val top = box.bottom - box.height() * .32f
            pen.rect(box.left, top, box.right, box.bottom, PRINT)
            pen.rect(box.left, top, box.right, top + pen.dp(2f), colors.lit)
            val y = (top + box.bottom) / 2f + pen.dp(.8f)
            for (side in intArrayOf(-1, 1)) {
                val x = box.centerX() + side * box.width() * .19f
                pen.disc(x, y, box.width() * .095f, PAPER)
                pen.disc(x, y, box.width() * .04f, if (playing) colors.lit else PRINT)
            }
        }
    }
}

/** A radio set: brushed plates with a lamp, knurled knobs, a graduated dial and its needle. */
object TunerSkin : PanelSkin("tuner") {
    private const val PLATE = 0xFF1C1F22.toInt()
    private const val KNOB = 0xFF3A3F45.toInt()
    private const val BEZEL = 0xFF767C84.toInt()

    override fun fill(colors: PanelColors) = PLATE
    override fun ink(colors: PanelColors) = 0xFFECEFF1.toInt()
    override fun onFill(colors: PanelColors) = 0xFF262B30.toInt()
    override fun onInk(colors: PanelColors) =
            Legibility.on(colors.lit, onFill(colors), Legibility.GLYPH)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(10f), r.height() / 3f)
        pen.rect(r, PLATE, corner)
        pen.clipped(pen.roundPath(r, corner)) {
            var y = r.top + pen.dp(2f)
            while (y < r.bottom) {
                pen.line(r.left, y, r.right, y, white(.045f), pen.dp(.8f))
                y += pen.dp(3f)
            }
        }
        pen.frame(r, BEZEL, pen.dp(1.25f), corner)
        pen.disc(r.right - pen.dp(11f), r.top + pen.dp(9f), pen.dp(2.2f), colors.lit)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, KNOB)
        for (i in 0 until 36) {
            val a = PI * 2 * i / 36
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            pen.line(cx + c * radius * .82f, cy + s * radius * .82f,
                    cx + c * radius * .96f, cy + s * radius * .96f, white(.2f), pen.dp(1f))
        }
        pen.disc(cx, cy, radius * .76f, if (on) onFill(colors) else PLATE)
        val pointer = -PI / 3
        pen.line(cx + (radius * .6f * cos(pointer)).toFloat(), cy + (radius * .6f * sin(pointer)).toFloat(),
                cx + (radius * .76f * cos(pointer)).toFloat(), cy + (radius * .76f * sin(pointer)).toFloat(),
                if (on) colors.lit else WHITE, pen.dp(2f))
        if (on) pen.ring(cx, cy, radius - pen.dp(1f), colors.lit, pen.dp(2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        for (i in 0..40) {
            val t = i / 40f
            val long = i % 4 == 0
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .35f, 0f, if (long) band * .55f else band * .15f,
                        if (t <= level) WHITE else white(.32f), pen.dp(if (long) 1.8f else 1.1f))
            }
        }
        pen.at(track, level, towardX, towardY) {
            pen.line(0f, -band * .6f, 0f, band * 1.55f, colors.lit, pen.dp(2.2f))
            pen.disc(0f, band * 1.55f, pen.dp(2.6f), colors.lit)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A tuning dial over the top of the cover, its needle on the song that plays.
        val radius = box.width() / 2f
        val cx = box.centerX()
        val cy = box.centerY()
        pen.strokePath(BEZEL, pen.dp(1.6f), pen.inset(outline, box, 0f))
        for (i in 0..8) {
            val a = PI * (200 + i * 17.5) / 180
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            val inner = radius - pen.dp(if (i % 4 == 0) 5.6f else 4.2f)
            pen.line(cx + c * inner, cy + s * inner, cx + c * (radius - pen.dp(1.6f)),
                    cy + s * (radius - pen.dp(1.6f)), white(.75f), pen.dp(1f))
        }
        if (playing) {
            val a = PI * 291 / 180
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            pen.line(cx + c * radius * .3f, cy + s * radius * .3f, cx + c * (radius - pen.dp(1f)),
                    cy + s * (radius - pen.dp(1f)), colors.lit, pen.dp(2f))
        }
    }
}

/** A dress watch: sunburst plates with a polished rim, subdials and a dauphine hand. */
object MovementSkin : PanelSkin("movement") {
    private const val DIAL = 0xFF18224E.toInt()
    private const val DEEP = 0xFF0B1028.toInt()
    private const val STEEL = 0xFFC9CEDC.toInt()

    override fun fill(colors: PanelColors) = DIAL
    override fun ink(colors: PanelColors) = 0xFFF2F4FF.toInt()
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, DIAL, corner)
        // The sunburst turns about the right end, away from a row's glyph.
        val cx = r.right - corner
        val cy = r.centerY()
        pen.clipped(pen.roundPath(r, corner)) {
            for (i in 0 until 40) {
                val a = PI * 2 * i / 40
                pen.line(cx, cy, cx + (r.width() * cos(a)).toFloat(), cy + (r.width() * sin(a)).toFloat(),
                        white(if (i % 2 == 0) .055f else .025f), pen.dp(1.4f))
            }
        }
        pen.strokeShader(pen.linear(0f, r.top, 0f, r.bottom, intArrayOf(STEEL, 0xFF434A6C.toInt())),
                pen.dp(1.6f), pen.roundPath(RectF(r).apply { inset(pen.dp(.8f), pen.dp(.8f)) }, corner))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) onFill(colors) else DEEP)
        val tick = if (on) faded(onInk(colors), .55f) else faded(STEEL, .75f)
        for (i in 0 until 24) {
            val a = PI * 2 * i / 24
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            val long = i % 6 == 0
            val inner = radius * if (long) .76f else .84f
            pen.line(cx + c * inner, cy + s * inner, cx + c * radius * .92f, cy + s * radius * .92f,
                    tick, pen.dp(if (long) 1.6f else 1f))
        }
        pen.ring(cx, cy, radius - pen.dp(.6f), faded(STEEL, .6f), pen.dp(1.2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        for (i in 0..50) {
            val t = i / 50f
            val hour = i % 5 == 0
            val color = if (t <= level) STEEL else white(.22f)
            pen.at(track, t, towardX, towardY) {
                if (hour) pen.line(0f, -band * .4f, 0f, band * .4f, color, pen.dp(2.4f), Paint.Cap.BUTT)
                else pen.line(0f, -band * .4f, 0f, -band * .05f, color, pen.dp(1f))
            }
        }
        pen.at(track, level, towardX, towardY) {
            val w = band * .42f
            pen.path.reset()
            pen.path.moveTo(0f, -band * .35f)
            pen.path.lineTo(w, band * 1.25f)
            pen.path.lineTo(0f, band * 1.75f)
            pen.path.lineTo(-w, band * 1.25f)
            pen.path.close()
            pen.fillPath(colors.lit)
            pen.line(0f, -band * .2f, 0f, band * 1.55f, black(.35f), pen.dp(1f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A bezel with its hour marks.
        val radius = box.width() / 2f
        val cx = box.centerX()
        val cy = box.centerY()
        pen.strokePath(STEEL, pen.dp(1.8f), pen.inset(outline, box, 0f))
        for (i in 0 until 12) {
            val a = PI * 2 * i / 12
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            pen.line(cx + c * (radius - pen.dp(4.2f)), cy + s * (radius - pen.dp(4.2f)),
                    cx + c * (radius - pen.dp(2f)), cy + s * (radius - pen.dp(2f)), white(.8f), pen.dp(1f))
        }
        if (playing) {
            pen.line(cx, cy - radius + pen.dp(1.5f), cx, cy - radius + pen.dp(6.5f), colors.lit, pen.dp(2.6f))
        }
    }
}

/** A record: grooved sleeves, little discs with a coloured label and a tonearm's head. */
object SideASkin : PanelSkin("side_a") {
    private const val VINYL = 0xFF131214.toInt()

    private fun label(colors: PanelColors) = mix(colors.lit, VINYL, .45f)

    override fun fill(colors: PanelColors) = VINYL
    override fun ink(colors: PanelColors) = WHITE
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, VINYL, corner)
        val cx = r.right - corner * .4f
        val cy = r.centerY()
        pen.clipped(pen.roundPath(r, corner)) {
            var radius = r.height() * .55f
            while (radius < r.height() * 2.2f) {
                pen.ring(cx, cy, radius, white(.075f), pen.dp(1f))
                radius += pen.dp(4f)
            }
            if (!quiet) {
                pen.disc(cx, cy, r.height() * .3f, colors.lit)
                pen.disc(cx, cy, r.height() * .05f, VINYL)
            }
        }
        pen.frame(r, white(.14f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .97f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, VINYL)
        for (ring in floatArrayOf(.9f, .8f, .7f)) pen.ring(cx, cy, radius * ring, white(.09f), pen.dp(1f))
        pen.disc(cx, cy, radius * .6f, if (on) onFill(colors) else label(colors))
        pen.arc(cx, cy, radius * .82f, radius * .82f, 200f, 55f, white(.24f), pen.dp(2.4f))
    }

    /** The idle glyph lies on the label, not on the vinyl. */
    override fun buttonInk(colors: PanelColors): Int = Legibility.ink(label(colors))

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        for (i in -1..1) {
            val inward = i * band * .34f
            pen.strokePath(white(.18f), pen.dp(1.4f),
                    pen.trackLine(track, 0f, 1f, towardX, towardY, inward))
            if (level > .005f) pen.strokePath(colors.lit, pen.dp(1.8f),
                    pen.trackLine(track, 0f, level, towardX, towardY, inward))
        }
        pen.at(track, level, towardX, towardY) {
            pen.line(0f, band * .2f, band * .35f, band * 1.7f, 0xFFC7CBD3.toInt(), pen.dp(2f))
            pen.disc(band * .35f, band * 1.7f, pen.dp(3f), 0xFFC7CBD3.toInt())
            pen.rect(-band * .28f, -band * .62f, band * .28f, band * .55f, 0xFFE4E6EB.toInt(), pen.dp(2f))
            pen.line(0f, -band * .5f, 0f, -band * .1f, colors.lit, pen.dp(1.6f))
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A picture disc: the black rim and its grooves round the cover, its label.
        val rim = box.width() * .15f
        pen.strokePath(VINYL, rim, pen.inset(outline, box, rim / 2f))
        pen.strokePath(white(.22f), pen.dp(.7f), pen.inset(outline, box, rim * .34f))
        pen.strokePath(white(.16f), pen.dp(.7f), pen.inset(outline, box, rim * .68f))
        pen.strokePath(if (playing) colors.lit else white(.35f), pen.dp(1f), pen.inset(outline, box, rim))
        if (playing) {
            pen.disc(box.centerX(), box.centerY(), pen.dp(3.4f), VINYL)
            pen.disc(box.centerX(), box.centerY(), pen.dp(1.3f), colors.lit)
        }
    }
}

/** A click wheel: glossy plastic in the cover's colour and the wheel's ring in blocks. */
object WheelSkin : PanelSkin("wheel") {
    private fun plastic(colors: PanelColors) = mix(colors.lit, 0xFF101014.toInt(), .62f)

    override fun fill(colors: PanelColors) = plastic(colors)
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() * .36f
        pen.rect(r, plastic(colors), corner)
        pen.clipped(pen.roundPath(r, corner)) {
            pen.fillShader(pen.linear(0f, r.top, 0f, r.centerY(), intArrayOf(white(.18f), white(0f))),
                    pen.roundPath(RectF(r.left, r.top, r.right, r.centerY()), 0f))
        }
        pen.frame(r, white(.16f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .97f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) onFill(colors) else plastic(colors))
        pen.ring(cx, cy, radius * .66f, if (on) faded(onInk(colors), .3f) else white(.2f), pen.dp(1.4f))
        pen.arc(cx, cy, radius * .86f, radius * .86f, 205f, 130f, white(.22f), pen.dp(2.4f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val blocks = 14
        val gap = .22f / blocks
        for (i in 0 until blocks) {
            val from = i / blocks.toFloat() + gap / 2f
            val to = (i + 1) / blocks.toFloat() - gap / 2f
            val lit = level >= to - .001f
            val part = !lit && level > from
            val width = band * .92f
            val shape = pen.trackLine(track, from, to, towardX, towardY)
            pen.strokePathButt(if (lit) colors.lit else white(.16f), width, shape)
            if (part) pen.strokePathButt(colors.lit, width,
                    pen.trackLine(track, from, level, towardX, towardY))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A click wheel, the cover its middle button.
        val band = box.width() * .2f
        pen.strokePath(faded(plastic(colors), .93f), band, pen.inset(outline, box, band / 2f))
        val cx = box.centerX()
        val cy = box.centerY()
        val at = box.width() / 2f - band / 2f
        val mark = pen.dp(1.3f)
        pen.disc(cx, cy - at, mark, white(.9f))
        pen.disc(cx, cy + at, mark, white(.9f))
        pen.disc(cx - at, cy, mark, white(.9f))
        pen.disc(cx + at, cy, mark, white(.9f))
        pen.strokePath(if (playing) colors.lit else white(.3f), pen.dp(1.4f), pen.inset(outline, box, band))
    }
}

/** A guitar's soundhole: wood with an inlay, a rosette, frets and a mother-of-pearl dot. */
object AcousticSkin : PanelSkin("acoustic") {
    private const val WOOD = 0xFF5B3520.toInt()
    private const val WOOD_DEEP = 0xFF341D10.toInt()
    private const val INLAY = 0xFFEBD3AD.toInt()

    override fun fill(colors: PanelColors) = WOOD
    override fun ink(colors: PanelColors) = 0xFFFFF3E2.toInt()
    override fun onFill(colors: PanelColors) = mix(colors.lit, INLAY, .35f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(11f), r.height() / 3f)
        pen.fillShader(pen.linear(0f, r.top, 0f, r.bottom, intArrayOf(WOOD, WOOD_DEEP)),
                pen.roundPath(r, corner))
        pen.clipped(pen.roundPath(r, corner)) {
            for (grain in 0 until 6) {
                val y = r.top + r.height() * (grain + .5f) / 6f
                pen.path.reset()
                pen.path.moveTo(r.left, y)
                var x = r.left
                while (x < r.right) {
                    x += pen.dp(8f)
                    pen.path.lineTo(x, y + (sin(x / pen.dp(31f) + grain * 2.1f) * pen.dp(1.8f)))
                }
                pen.strokePath(black(.2f), pen.dp(1f))
            }
        }
        pen.frame(RectF(r).apply { inset(pen.dp(3f), pen.dp(3f)) }, faded(INLAY, .55f), pen.dp(1f), corner - pen.dp(3f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .97f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, WOOD)
        for (i in 0 until 16) {
            val a = PI * 2 * i / 16
            val px = cx + (radius * .83f * cos(a)).toFloat()
            val py = cy + (radius * .83f * sin(a)).toFloat()
            pen.polygon(px, py, radius * .09f, 4, 0f)
            pen.fillPath(if (i % 2 == 0) INLAY else colors.lit)
        }
        pen.ring(cx, cy, radius * .98f, faded(INLAY, .7f), pen.dp(1f))
        pen.disc(cx, cy, radius * .67f, if (on) onFill(colors) else WOOD_DEEP)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        for (i in 0..14) {
            val t = i / 14f
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .48f, 0f, band * .48f,
                        if (t <= level) colors.lit else faded(INLAY, .32f), pen.dp(1.8f))
            }
        }
        pen.strokePath(white(.28f), pen.dp(1.2f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(INLAY, pen.dp(2.2f),
                pen.trackLine(track, 0f, level, towardX, towardY))
        pen.at(track, level, towardX, towardY) {
            pen.disc(0f, 0f, band * .4f, 0xFFFFF6E8.toInt())
            pen.ring(0f, 0f, band * .4f, colors.lit, pen.dp(1.4f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A soundhole's rosette.
        pen.strokePath(INLAY, pen.dp(1.8f), pen.inset(outline, box, pen.dp(.9f)))
        pen.strokePath(if (playing) colors.lit else faded(INLAY, .6f), pen.dp(1f),
                pen.inset(outline, box, pen.dp(3.8f)))
    }
}
