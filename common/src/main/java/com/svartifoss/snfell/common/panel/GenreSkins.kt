package com.svartifoss.snfell.common.panel

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import kotlin.math.max
import kotlin.math.min

/*
 * The panels of the twenty layouts the owner chose on 2026-12-31, one for each kind of music. Like
 * the panels before them, each is named after its layout and offered in every volume, seek, quick
 * panel, Up Next and queue picker, so any theme can take the buttons of one layout and the
 * background of another. None of them has a colour of its own where the theme can give one: their
 * light, their ink and what is on take the theme's colours, which follow the cover.
 */

/** Pressed paper in plum, with a sprig at each end, and flowers that open where a button is on. */
object HerbariumSkin : PanelSkin("herbarium") {
    private const val PAPER = 0xFF2A1A26.toInt()

    override fun fill(colors: PanelColors) = mix(PAPER, colors.accent, .14f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, 0xFFF6D6E4.toInt(), .2f)

    private fun leaf(colors: PanelColors) = mix(0xFF8DB38A.toInt(), colors.litSecond, .35f)

    private fun sprig(pen: SkinPen, x: Float, y: Float, side: Float, colors: PanelColors) {
        val color = faded(leaf(colors), .7f)
        pen.line(x, y, x + side * pen.dp(7f), y, color, pen.dp(.8f))
        for (i in 0..1) {
            val lx = x + side * pen.dp(2.5f + i * 3f)
            pen.oval(lx, y - pen.dp(1.6f), pen.dp(1.4f), pen.dp(.8f), color, pen.dp(.9f))
            pen.oval(lx, y + pen.dp(1.6f), pen.dp(1.4f), pen.dp(.8f), color, pen.dp(.9f))
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, fill(colors), corner)
        pen.frame(r, faded(onFill(colors), .3f), pen.dp(1f), corner)
        if (!quiet) {
            sprig(pen, r.left + corner * .55f, r.centerY(), 1f, colors)
            sprig(pen, r.right - corner * .55f, r.centerY(), -1f, colors)
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.fillPath(onFill(colors), pen.scallop(cx, cy, radius, 6, .22f))
            pen.disc(cx, cy, radius * .22f, mix(onFill(colors), 0xFFFFE08A.toInt(), .6f))
        } else {
            pen.disc(cx, cy, radius, fill(colors))
            pen.ring(cx, cy, radius - pen.dp(1.5f), faded(leaf(colors), .55f), pen.dp(1f))
            pen.dashed(faded(leaf(colors), .4f), pen.dp(1f), pen.dp(1f), pen.dp(3f), pen.circlePath(cx, cy, radius - pen.dp(4f)))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(leaf(colors), .25f), pen.dp(1.4f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(leaf(colors), pen.dp(1.6f), pen.trackLine(track, 0f, level, towardX, towardY,
                    amplitude = band * .12f, wavelength = pen.dp(14f)))
        }
        val leaves = 10
        for (i in 0 until leaves) {
            val t = (i + .5f) / leaves
            if (t > level) break
            pen.at(track, t, towardX, towardY) {
                pen.oval(0f, if (i % 2 == 0) -band * .22f else band * .22f, band * .16f, band * .09f, leaf(colors), band * .14f)
            }
        }
        if (level > .005f) pen.at(track, level, towardX, towardY) {
            pen.fillPath(onFill(colors), pen.scallop(0f, 0f, band * .4f, 5, .3f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(leaf(colors), pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** Saddle leather sewn round the edge, with brass where a button is on. */
object SaddleSkin : PanelSkin("saddle") {
    private const val LEATHER = 0xFF4A2C1A.toInt()
    private const val BRASS = 0xFFD2A85A.toInt()

    override fun fill(colors: PanelColors) = mix(LEATHER, colors.accent, .12f)
    override fun onFill(colors: PanelColors) = mix(BRASS, colors.lit, .25f)

    private fun thread(colors: PanelColors) = mix(0xFFEAD8B4.toInt(), colors.lit, .25f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(8f), r.height() / 2f)
        pen.rect(r, fill(colors), corner)
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(white(.08f), black(.2f))), pen.roundPath(r, corner, Path()))
        val seam = RectF(r).apply { inset(pen.dp(2.6f), pen.dp(2.6f)) }
        pen.dashed(faded(thread(colors), .75f), pen.dp(1f), pen.dp(2.4f), pen.dp(1.8f), pen.roundPath(seam, max(0f, corner - pen.dp(2.6f)), Path()))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.fillShader(pen.radial(cx - radius * .3f, cy - radius * .3f, radius * 1.3f, mix(onFill(colors), WHITE, .4f),
                    mix(onFill(colors), BLACK, .35f)), pen.circlePath(cx, cy, radius))
            pen.ring(cx, cy, radius * .78f, black(.25f), pen.dp(1f))
        } else {
            pen.disc(cx, cy, radius, fill(colors))
            pen.dashed(faded(thread(colors), .7f), pen.dp(1f), pen.dp(2f), pen.dp(1.6f), pen.circlePath(cx, cy, radius - pen.dp(2.6f)))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(fill(colors), band * .7f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.dashed(thread(colors), pen.dp(1.4f), pen.dp(3f), pen.dp(2f), pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) { pen.disc(0f, 0f, band * .36f, onFill(colors)) }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.dashed(thread(colors), pen.dp(1f), pen.dp(2f), pen.dp(1.5f), pen.inset(outline, box, -pen.dp(1.6f)))
    }
}

/** Black tolex with gold piping, cream knobs, and the red jewel of the amplifier where it is on. */
object StackSkin : PanelSkin("stack") {
    private const val TOLEX = 0xFF17130F.toInt()
    private const val GOLD = 0xFFD2B478.toInt()

    override fun fill(colors: PanelColors) = mix(TOLEX, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = mix(0xFFFF3B3F.toInt(), colors.lit, .3f)

    private fun gold(colors: PanelColors) = mix(GOLD, colors.lit, .25f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(4f), r.height() / 2f)
        pen.rect(r, fill(colors), corner)
        pen.frame(r, gold(colors), pen.dp(1.4f), corner)
        if (!quiet) {
            pen.disc(r.left + r.height() / 2f, r.centerY(), pen.dp(1.6f), faded(gold(colors), .7f))
            pen.disc(r.right - r.height() / 2f, r.centerY(), pen.dp(1.6f), faded(gold(colors), .7f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy + pen.dp(1f), radius, black(.5f))
        if (on) {
            pen.fillShader(pen.radial(cx - radius * .25f, cy - radius * .3f, radius, mix(onFill(colors), WHITE, .45f),
                    mix(onFill(colors), BLACK, .4f)), pen.circlePath(cx, cy, radius))
        } else {
            pen.fillShader(pen.radial(cx - radius * .25f, cy - radius * .3f, radius, 0xFFF6EEDA.toInt(), 0xFF9B927F.toInt()),
                    pen.circlePath(cx, cy, radius))
            pen.ring(cx, cy, radius * .72f, black(.12f), pen.dp(1f))
        }
    }

    override fun buttonInk(colors: PanelColors): Int = 0xFF1A1410.toInt()

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val ticks = 11
        for (i in 0 until ticks) {
            val t = i / (ticks - 1f)
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .4f, 0f, band * .4f, faded(gold(colors), if (t <= level) 1f else .3f),
                        pen.dp(if (i == ticks - 1) 1.8f else 1.1f))
            }
        }
        if (level > .005f) pen.at(track, level, towardX, towardY) {
            pen.disc(0f, 0f, band * .34f, onFill(colors))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(gold(colors), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Photocopied paper held with tape, written over in marker, and blacked in where it is on. */
object ZineSkin : PanelSkin("zine") {
    private const val PAPER = 0xFFEDE8DC.toInt()
    private const val INK = 0xFF161616.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(PAPER, colors.accent, .06f)
    override fun onFill(colors: PanelColors) = mix(INK, colors.accent, .15f)
    override fun ink(colors: PanelColors) = INK

    private fun sheet(pen: SkinPen, r: RectF, color: Int, lean: Float): Path {
        val shift = lean * r.height() * .06f
        return Path().apply {
            moveTo(r.left + shift, r.top)
            lineTo(r.right, r.top + shift)
            lineTo(r.right - shift, r.bottom)
            lineTo(r.left, r.bottom - shift)
            close()
        }.also { pen.fillPath(color, it) }
    }

    private fun tape(pen: SkinPen, x: Float, y: Float, colors: PanelColors) {
        pen.rect(x - pen.dp(5f), y - pen.dp(2f), x + pen.dp(5f), y + pen.dp(2f), faded(mix(0xFFF4E7B0.toInt(), colors.lit, .2f), .7f))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        sheet(pen, r, fill(colors), 1f)
        if (!quiet) {
            tape(pen, r.left + pen.dp(6f), r.top + pen.dp(1f), colors)
            tape(pen, r.right - pen.dp(6f), r.bottom - pen.dp(1f), colors)
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val shape = sheet(pen, r, if (on) onFill(colors) else fill(colors), if (on) -1f else 1f)
        pen.strokePath(INK, pen.dp(1.2f), shape)
        if (!on) pen.clipped(shape) {
            var x = r.left - r.height()
            while (x < r.right) {
                pen.line(x, r.bottom, x + r.height(), r.top, black(.06f), pen.dp(1f))
                x += pen.dp(3f)
            }
        }
    }

    override val meterOnPlate: Boolean get() = true

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        // Ink needs its paper: on the dark panels it was black on black.
        pen.strokePath(fill(colors), band * 1.15f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        pen.dashed(faded(INK, .35f), pen.dp(1f), pen.dp(3f), pen.dp(2.5f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(mix(INK, colors.accent, .25f), band * .45f,
                pen.trackLine(track, 0f, level, towardX, towardY, amplitude = band * .1f, wavelength = pen.dp(9f)))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) tape(pen, box.centerX(), box.top, colors)
    }
}

/** Velvet of the choir in the cover's colour, in a gold frame, and gold where it is on. */
object ChoirSkin : PanelSkin("choir") {
    private const val VELVET = 0xFF3A0E18.toInt()
    private const val GOLD = 0xFFE3C377.toInt()

    override fun fill(colors: PanelColors) = mix(VELVET, colors.accent, .2f)
    override fun onFill(colors: PanelColors) = mix(GOLD, colors.lit, .2f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(mix(fill(colors), WHITE, .08f),
                mix(fill(colors), BLACK, .3f))), shape)
        pen.frame(r, onFill(colors), pen.dp(1.2f), corner)
        if (!quiet) {
            pen.ring(r.left + corner, r.centerY(), corner * .35f, faded(onFill(colors), .6f), pen.dp(.8f))
            pen.ring(r.right - corner, r.centerY(), corner * .35f, faded(onFill(colors), .6f), pen.dp(.8f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.fillShader(pen.linear(cx, cy - radius, cx, cy + radius, intArrayOf(mix(onFill(colors), WHITE, .45f),
                    onFill(colors), mix(onFill(colors), BLACK, .3f))), pen.circlePath(cx, cy, radius))
        } else {
            pen.disc(cx, cy, radius, fill(colors))
            pen.ring(cx, cy, radius - pen.dp(1.4f), onFill(colors), pen.dp(1.2f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val pipes = 15
        for (i in 0 until pipes) {
            val t = (i + .5f) / pipes
            val tall = band * (.35f + .3f * (1f - kotlin.math.abs(t - .5f) * 2f))
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -tall, 0f, tall, if (t <= level) onFill(colors) else faded(onFill(colors), .22f),
                        pen.piece(track, pipes) * .5f, Paint.Cap.ROUND)
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(onFill(colors), pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** Frosted glass in the haze of a stage, and a soft light that comes on in it. */
object LumenSkin : PanelSkin("lumen") {
    private const val HAZE = 0xFF141A24.toInt()

    override fun fill(colors: PanelColors) = mix(HAZE, colors.accent, .14f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .35f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) {
            pen.fillShader(pen.radial(r.centerX(), r.top, r.width() * .5f, faded(onFill(colors), .2f), faded(onFill(colors), 0f)), shape)
        }
        pen.frame(r, white(.12f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, fill(colors))
        if (on) {
            pen.fillShader(pen.radial(cx, cy, radius, onFill(colors), mix(onFill(colors), fill(colors), .6f)), pen.circlePath(cx, cy, radius))
            pen.ring(cx, cy, radius - pen.dp(.8f), white(.7f), pen.dp(1f))
        } else {
            pen.ring(cx, cy, radius - pen.dp(.8f), faded(onFill(colors), .3f), pen.dp(1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.1f), band * .3f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(faded(onFill(colors), .35f), band * .8f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.strokePath(onFill(colors), band * .25f, pen.trackLine(track, 0f, level, towardX, towardY))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(faded(onFill(colors), .7f), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Broken video: blocks whose edges slip into two colours of the cover, lit where they are on. */
object DatamoshSkin : PanelSkin("datamosh") {
    private const val SCREEN = 0xFF07070A.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(SCREEN, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun slip(pen: SkinPen, r: RectF, colors: PanelColors, corner: Float) {
        val shift = pen.dp(1.4f)
        pen.frame(RectF(r).apply { offset(-shift, 0f) }, faded(mix(0xFF00F0FF.toInt(), colors.litSecond, .4f), .7f), pen.dp(1f), corner)
        pen.frame(RectF(r).apply { offset(shift, 0f) }, faded(mix(0xFFFF2BD6.toInt(), colors.litThird, .4f), .7f), pen.dp(1f), corner)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(2f)
        pen.rect(r, fill(colors), corner)
        if (!quiet) slip(pen, r, colors, corner)
        else pen.frame(r, white(.15f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = pen.dp(2f)
        pen.rect(r, if (on) onFill(colors) else fill(colors), corner)
        if (on) {
            val band = r.height() / 5f
            pen.rect(r.left + pen.dp(3f), r.top + band, r.right, r.top + band * 1.6f, faded(colors.litSecond, .6f))
            pen.rect(r.left, r.bottom - band * 1.8f, r.right - pen.dp(4f), r.bottom - band * 1.2f, faded(colors.litThird, .6f))
        }
        slip(pen, r, colors, corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val blocks = 18
        val size = pen.piece(track, blocks) * .7f
        for (i in 0 until blocks) {
            val t = (i + .5f) / blocks
            val shift = (pen.noise(i * 7) - .5f) * band * .3f
            pen.at(track, t, towardX, towardY) {
                pen.rect(-size / 2f, -band * .3f + shift, size / 2f, band * .3f + shift,
                        if (t <= level) (if (i % 4 == 3) colors.litSecond else onFill(colors)) else white(.1f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (!playing) return
        val edge = pen.inset(outline, box, -pen.dp(1.4f))
        pen.strokePath(faded(colors.litSecond, .8f), pen.dp(1f), edge)
    }
}

/** Concrete with a sticker on it, sprayed in the cover's colour where it is on. */
object CypherSkin : PanelSkin("cypher") {
    private const val CONCRETE = 0xFF3A3A3A.toInt()

    override fun fill(colors: PanelColors) = mix(CONCRETE, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun speckle(pen: SkinPen, r: RectF) {
        val count = (r.width() * r.height() / (pen.dp(4f) * pen.dp(4f))).toInt().coerceAtMost(160)
        for (i in 0 until count) {
            pen.disc(r.left + pen.noise(i * 3) * r.width(), r.top + pen.noise(i * 3 + 1) * r.height(), pen.dp(.4f),
                    if (pen.noise(i * 3 + 2) > .5f) white(.08f) else black(.2f))
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(3f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        pen.clipped(shape) { speckle(pen, r) }
        if (!quiet) pen.line(r.left + pen.dp(6f), r.bottom - pen.dp(3f), r.left + pen.dp(6f), r.bottom + pen.dp(2f),
                faded(onFill(colors), .7f), pen.dp(1.4f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, white(.92f))
        pen.disc(cx, cy, radius - pen.dp(2f), if (on) onFill(colors) else fill(colors))
        if (on) pen.disc(cx + radius * .3f, cy - radius * .3f, radius * .5f, white(.12f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.1f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(faded(onFill(colors), .3f), band, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.strokePath(onFill(colors), band * .45f, pen.trackLine(track, 0f, level, towardX, towardY))
            val drips = 6
            for (i in 0 until drips) {
                val t = (i + .5f) / drips
                if (t > level) break
                pen.at(track, t, towardX, towardY) {
                    pen.line(0f, 0f, 0f, band * (.4f + pen.noise(i) * .5f), onFill(colors), pen.dp(1f))
                }
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(white(.9f), pen.dp(if (playing) 2.4f else 1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Speaker cones in a dark box, ringed in red light that takes the cover's colour where it is on. */
object EightOhEightSkin : PanelSkin("eight_oh_eight") {
    private const val BOX = 0xFF0B0B0D.toInt()

    override fun fill(colors: PanelColors) = mix(BOX, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = mix(0xFFFF2A3A.toInt(), colors.lit, .35f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, fill(colors), corner)
        pen.frame(r, white(.1f), pen.dp(1f), corner)
        if (!quiet) {
            pen.ring(r.left + corner, r.centerY(), corner * .5f, faded(onFill(colors), .45f), pen.dp(1.2f))
            pen.ring(r.right - corner, r.centerY(), corner * .5f, faded(onFill(colors), .45f), pen.dp(1.2f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.fillShader(pen.radial(cx, cy - radius * .2f, radius, 0xFF3A3A3E.toInt(), 0xFF09090B.toInt()), pen.circlePath(cx, cy, radius))
        pen.ring(cx, cy, radius * .62f, white(.08f), pen.dp(1f))
        pen.ring(cx, cy, radius - pen.dp(1.2f), if (on) onFill(colors) else faded(onFill(colors), .3f), pen.dp(if (on) 2f else 1f))
        if (on) pen.disc(cx, cy, radius * .2f, faded(onFill(colors), .6f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.08f), band * .45f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(faded(onFill(colors), .3f), band * .9f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.strokePath(onFill(colors), band * .35f, pen.trackLine(track, 0f, level, towardX, towardY))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(onFill(colors), pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** Parchment in a gilt frame, a cameo where a button is, gilded where it is on. */
object OvertureSkin : PanelSkin("overture") {
    private const val PARCHMENT = 0xFFEFE3C6.toInt()
    private const val GILT = 0xFFC9A04E.toInt()

    override fun fill(colors: PanelColors) = mix(PARCHMENT, colors.accent, .06f)
    override fun onFill(colors: PanelColors) = mix(GILT, colors.lit, .2f)
    override fun ink(colors: PanelColors) = 0xFF2A2016.toInt()

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(6f), r.height() / 2f)
        pen.rect(r, fill(colors), corner)
        pen.frame(r, onFill(colors), pen.dp(1.6f), corner)
        if (!quiet) {
            val y = r.centerY()
            for (i in -2..2) {
                val ly = y + i * pen.dp(1.6f)
                pen.line(r.left + pen.dp(4f), ly, r.left + corner + pen.dp(4f), ly, faded(ink(colors), .18f), pen.dp(.5f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val cx = r.centerX()
        val cy = r.centerY()
        val rx = r.width() / 2f * .86f
        val ry = r.height() / 2f
        val shape = Path().apply { addOval(cx - rx, cy - ry, cx + rx, cy + ry, Path.Direction.CW) }
        if (on) pen.fillShader(pen.linear(cx - rx, cy - ry, cx + rx, cy + ry,
                intArrayOf(mix(onFill(colors), WHITE, .45f), onFill(colors), mix(onFill(colors), BLACK, .3f))), shape)
        else pen.fillPath(fill(colors), shape)
        pen.strokePath(onFill(colors), pen.dp(1.6f), shape)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        for (line in -2..2) {
            pen.strokePath(faded(onFill(colors), .35f), pen.dp(.6f),
                    pen.trackLine(track, 0f, 1f, towardX, towardY, inward = line * band * .14f))
        }
        if (level > .005f) {
            pen.strokePath(onFill(colors), pen.dp(1.4f), pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) {
                pen.fillPath(onFill(colors), Path().apply {
                    addOval(-band * .26f, -band * .18f, band * .26f, band * .18f, Path.Direction.CW)
                })
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(onFill(colors), pen.dp(if (playing) 2f else 1f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Piano keys: ivory rows, keys for buttons, pressed down and lit where they are on. */
object KeysSkin : PanelSkin("keys") {
    private const val IVORY = 0xFFF4EFE4.toInt()
    private const val EBONY = 0xFF141312.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(EBONY, colors.accent, .1f)
    override fun onFill(colors: PanelColors) = mix(IVORY, colors.lit, .45f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(4f), r.height() / 2f)
        pen.rect(r, fill(colors), corner)
        pen.rect(r.left, r.bottom - pen.dp(2f), r.right, r.bottom, faded(mix(0xFFB01E2A.toInt(), colors.lit, .4f), .8f))
        if (!quiet) {
            var x = r.left + pen.dp(6f)
            var i = 0
            while (x < r.left + r.height()) {
                pen.line(x, r.top + pen.dp(3f), x, r.centerY(), white(.18f), pen.dp(1.4f), Paint.Cap.BUTT)
                x += pen.dp(if (i++ % 2 == 0) 3f else 4.5f)
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = pen.dp(3f)
        val key = RectF(r).apply { if (on) top += pen.dp(1f) }
        pen.rect(r.left, r.top + pen.dp(1.5f), r.right, r.bottom + pen.dp(1.5f), black(.5f), corner)
        pen.rect(key, if (on) onFill(colors) else IVORY, corner)
        pen.rect(key.left, key.bottom - pen.dp(3f), key.right, key.bottom, black(.12f), corner)
    }

    override fun buttonInk(colors: PanelColors): Int = EBONY

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val keys = 14
        val size = pen.piece(track, keys) * .86f
        for (i in 0 until keys) {
            val t = (i + .5f) / keys
            val sharp = i % 7 == 1 || i % 7 == 2 || i % 7 == 4 || i % 7 == 5 || i % 7 == 6
            pen.at(track, t, towardX, towardY) {
                val color = if (t <= level) onFill(colors) else if (sharp && i % 2 == 0) EBONY else faded(IVORY, .7f)
                pen.rect(-size / 2f, -band * .35f, size / 2f, band * .35f, color, pen.dp(1f))
            }
        }
    }
}

/** Frosted dark glass with rime on its edge, white with snow where it is on. */
object HoarfrostSkin : PanelSkin("hoarfrost") {
    private const val ICE = 0xFF121A20.toInt()

    override fun fill(colors: PanelColors) = mix(ICE, colors.accent, .1f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .55f)

    private fun crystal(pen: SkinPen, x: Float, y: Float, size: Float, color: Int) {
        for (arm in 0 until 3) {
            val a = Math.toRadians(arm * 60.0)
            val dx = (kotlin.math.cos(a) * size).toFloat()
            val dy = (kotlin.math.sin(a) * size).toFloat()
            pen.line(x - dx, y - dy, x + dx, y + dy, color, pen.dp(.7f))
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, fill(colors), corner)
        pen.frame(r, faded(onFill(colors), .35f), pen.dp(1f), corner)
        if (!quiet) {
            crystal(pen, r.left + corner, r.centerY(), corner * .4f, faded(onFill(colors), .6f))
            crystal(pen, r.right - corner, r.centerY(), corner * .4f, faded(onFill(colors), .6f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) onFill(colors) else fill(colors))
        pen.ring(cx, cy, radius - pen.dp(.8f), faded(onFill(colors), if (on) 1f else .45f), pen.dp(1f))
        val spikes = 12
        for (i in 0 until spikes) {
            val a = Math.toRadians(i * 360.0 / spikes)
            val inner = radius - pen.dp(1.5f)
            val outer = radius - pen.dp(1.5f) - pen.dp(2f + 2f * pen.noise(i))
            pen.line(cx + (kotlin.math.cos(a) * inner).toFloat(), cy + (kotlin.math.sin(a) * inner).toFloat(),
                    cx + (kotlin.math.cos(a) * outer).toFloat(), cy + (kotlin.math.sin(a) * outer).toFloat(),
                    if (on) black(.15f) else faded(onFill(colors), .4f), pen.dp(.7f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(onFill(colors), .15f), pen.dp(1f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(onFill(colors), pen.dp(1.4f), pen.trackLine(track, 0f, level, towardX, towardY))
        val crystals = 10
        for (i in 0 until crystals) {
            val t = (i + .5f) / crystals
            if (t > level) break
            pen.at(track, t, towardX, towardY) { crystal(pen, 0f, 0f, band * .3f, faded(onFill(colors), .8f)) }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(faded(onFill(colors), .8f), pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Dusk over the sea, an amber light, and thirteen marks round a button. */
object PenzanceSkin : PanelSkin("penzance") {
    private const val DUSK = 0xFF16242C.toInt()
    private const val AMBER = 0xFFF3C27A.toInt()

    override fun fill(colors: PanelColors) = mix(DUSK, colors.accent, .14f)
    override fun onFill(colors: PanelColors) = mix(AMBER, colors.lit, .25f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(mix(fill(colors), onFill(colors), .12f),
                fill(colors), mix(fill(colors), BLACK, .3f))), shape)
        pen.frame(r, faded(onFill(colors), .3f), pen.dp(1f), corner)
        if (!quiet) pen.line(r.left + corner, r.centerY() + r.height() * .22f, r.right - corner, r.centerY() + r.height() * .22f,
                faded(onFill(colors), .15f), pen.dp(.6f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) mix(fill(colors), onFill(colors), .75f) else fill(colors))
        val marks = 13
        for (i in 0 until marks) {
            val a = Math.toRadians(-90.0 + i * 360.0 / marks)
            val inner = radius - pen.dp(3.5f)
            val outer = radius - pen.dp(1.2f)
            pen.line(cx + (kotlin.math.cos(a) * inner).toFloat(), cy + (kotlin.math.sin(a) * inner).toFloat(),
                    cx + (kotlin.math.cos(a) * outer).toFloat(), cy + (kotlin.math.sin(a) * outer).toFloat(),
                    if (on) white(.85f) else faded(onFill(colors), .5f), pen.dp(1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val marks = 13
        for (i in 0 until marks) {
            val t = (i + .5f) / marks
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .35f, 0f, band * .35f, if (t <= level) onFill(colors) else white(.16f), pen.dp(2f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(faded(onFill(colors), .85f), pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Brushed steel with bolts, and hot iron where it is on. */
object AnvilSkin : PanelSkin("anvil") {
    private const val STEEL = 0xFF3A3F45.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(STEEL, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = mix(0xFFFF7A26.toInt(), colors.lit, .3f)

    private fun steel(pen: SkinPen, r: RectF, corner: Float, colors: PanelColors) {
        val shape = pen.roundPath(r, corner, Path())
        pen.fillShader(pen.linear(r.left, r.top, r.right, r.bottom, intArrayOf(mix(fill(colors), WHITE, .2f),
                fill(colors), mix(fill(colors), BLACK, .35f))), shape)
        pen.clipped(shape) {
            var y = r.top
            while (y < r.bottom) {
                pen.line(r.left, y, r.right, y, if (pen.noise(y.toInt()) > .5f) white(.05f) else black(.08f), pen.dp(.5f), Paint.Cap.BUTT)
                y += pen.dp(1f)
            }
        }
        pen.frame(r, black(.6f), pen.dp(1.2f), corner)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(3f)
        steel(pen, r, corner, colors)
        if (!quiet) {
            pen.disc(r.left + pen.dp(5f), r.centerY(), pen.dp(1.6f), white(.35f))
            pen.disc(r.right - pen.dp(5f), r.centerY(), pen.dp(1.6f), white(.35f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = pen.dp(3f)
        steel(pen, r, corner, colors)
        if (on) {
            val shape = pen.roundPath(r, corner, Path())
            pen.fillShader(pen.radial(r.centerX(), r.centerY(), max(r.width(), r.height()) * .6f, faded(onFill(colors), .85f),
                    faded(onFill(colors), .15f)), shape)
            pen.frame(r, mix(onFill(colors), WHITE, .4f), pen.dp(1.2f), corner)
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(black(.5f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        pen.strokePath(white(.12f), pen.dp(.6f), pen.trackLine(track, 0f, 1f, towardX, towardY, inward = band * .3f))
        if (level > .005f) {
            pen.strokePath(onFill(colors), band * .3f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) {
                pen.disc(0f, 0f, band * .5f, faded(onFill(colors), .3f))
                pen.disc(0f, 0f, band * .22f, mix(onFill(colors), WHITE, .55f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(if (playing) onFill(colors) else white(.35f), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** The planks of a farm gate, and a low sun where a button is on. */
object PorteiraSkin : PanelSkin("porteira") {
    private const val WOOD = 0xFF4A3220.toInt()

    override fun fill(colors: PanelColors) = mix(WOOD, colors.accent, .1f)
    override fun onFill(colors: PanelColors) = mix(0xFFFF9A4A.toInt(), colors.lit, .35f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(4f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        pen.clipped(shape) {
            val plank = r.height() / 3f
            for (i in 1..2) pen.line(r.left, r.top + plank * i, r.right, r.top + plank * i, black(.3f), pen.dp(.8f), Paint.Cap.BUTT)
            if (!quiet) pen.line(r.left, r.bottom, r.left + r.height() * 1.4f, r.top, black(.35f), pen.dp(2f), Paint.Cap.BUTT)
        }
        pen.frame(r, black(.4f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.disc(cx, cy, radius, faded(onFill(colors), .3f))
            pen.fillShader(pen.radial(cx, cy - radius * .2f, radius, mix(onFill(colors), 0xFFFFE6A0.toInt(), .5f), onFill(colors)),
                    pen.circlePath(cx, cy, radius * .84f))
        } else {
            pen.disc(cx, cy, radius, fill(colors))
            pen.ring(cx, cy, radius - pen.dp(1f), black(.4f), pen.dp(1f))
            pen.line(cx - radius * .7f, cy + radius * .25f, cx + radius * .7f, cy + radius * .25f, faded(onFill(colors), .35f), pen.dp(1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(fill(colors), .9f), pen.dp(1.2f), pen.trackLine(track, 0f, 1f, towardX, towardY, inward = -band * .15f))
        pen.strokePath(faded(fill(colors), .9f), pen.dp(1.2f), pen.trackLine(track, 0f, 1f, towardX, towardY, inward = band * .15f))
        val posts = 9
        for (i in 0 until posts) {
            val t = i / (posts - 1f)
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .4f, 0f, band * .4f, if (t <= level) onFill(colors) else fill(colors), pen.dp(2.2f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(onFill(colors), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Black speaker boxes with rings of light in the cover's three colours. */
object ParedaoSkin : PanelSkin("paredao") {
    private const val BOX = 0xFF121214.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(BOX, colors.accent, .06f)
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(3f)
        pen.rect(r, fill(colors), corner)
        pen.frame(r, faded(colors.lit, .45f), pen.dp(1f), corner)
        if (!quiet) {
            val radius = r.height() * .28f
            pen.ring(r.left + r.height() / 2f, r.centerY(), radius, colors.litSecond, pen.dp(1.4f))
            pen.ring(r.right - r.height() / 2f, r.centerY(), radius, colors.litThird, pen.dp(1.4f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = pen.dp(3f)
        pen.rect(r, fill(colors), corner)
        val radius = min(r.width(), r.height()) * .36f
        if (on) pen.disc(r.centerX(), r.centerY(), radius + pen.dp(3f), faded(onFill(colors), .3f))
        pen.disc(r.centerX(), r.centerY(), radius, 0xFF1E1E22.toInt())
        pen.ring(r.centerX(), r.centerY(), radius + pen.dp(1f), if (on) onFill(colors) else faded(colors.lit, .3f),
                pen.dp(if (on) 2f else 1f))
        pen.frame(r, faded(colors.lit, if (on) .9f else .3f), pen.dp(1f), corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val segments = 22
        val size = pen.piece(track, segments) * .72f
        val tones = intArrayOf(colors.lit, colors.litSecond, colors.litThird)
        for (i in 0 until segments) {
            val t = (i + .5f) / segments
            val tone = tones[i * 3 / segments]
            pen.at(track, t, towardX, towardY) {
                pen.rect(-size / 2f, -band * .3f, size / 2f, band * .3f, if (t <= level) tone else faded(tone, .16f), pen.dp(1f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(colors.lit, pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** The promenade's waves of two stones, under a dark plate, and the sea where it is on. */
object CalcadaoSkin : PanelSkin("calcadao") {
    private const val PLATE = 0xFF141819.toInt()
    private const val STONE = 0xFFF2ECE0.toInt()

    override fun fill(colors: PanelColors) = mix(PLATE, colors.accent, .1f)
    override fun onFill(colors: PanelColors) = mix(0xFF35B6C8.toInt(), colors.litSecond, .35f)

    private fun waves(pen: SkinPen, r: RectF, color: Int) {
        val wave = pen.dp(12f)
        var y = r.top - wave
        while (y < r.bottom + wave) {
            val line = Path()
            var x = r.left
            line.moveTo(x, y)
            while (x <= r.right) {
                line.lineTo(x, y + kotlin.math.sin((x - r.left) / wave * 2.0 * Math.PI).toFloat() * pen.dp(2f))
                x += pen.dp(1.5f)
            }
            pen.strokePath(color, pen.dp(1.6f), line)
            y += pen.dp(4.5f)
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) { waves(pen, r, faded(STONE, .06f)) }
        pen.frame(r, faded(STONE, .25f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, STONE)
        pen.disc(cx, cy, radius - pen.dp(2f), if (on) onFill(colors) else fill(colors))
        if (!on) pen.clipped(Path().apply { addCircle(cx, cy, radius - pen.dp(2f), Path.Direction.CW) }) {
            waves(pen, r, faded(STONE, .1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(STONE, .18f), pen.dp(1.4f), pen.trackLine(track, 0f, 1f, towardX, towardY,
                amplitude = band * .15f, wavelength = pen.dp(12f)))
        if (level > .005f) pen.strokePath(onFill(colors), pen.dp(2f), pen.trackLine(track, 0f, level, towardX, towardY,
                amplitude = band * .15f, wavelength = pen.dp(12f)))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(STONE, pen.dp(if (playing) 2.2f else 1.2f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** A dark screen of lights in rows, lit in the cover's colour where it is on. */
object LaserSkin : PanelSkin("laser") {
    private const val SCREEN = 0xFF07060C.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(SCREEN, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun dots(pen: SkinPen, r: RectF, color: Int) {
        val step = pen.dp(3f)
        var y = r.top + step / 2f
        while (y < r.bottom) {
            var x = r.left + step / 2f
            while (x < r.right) {
                pen.disc(x, y, pen.dp(.6f), color)
                x += step
            }
            y += step
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) { dots(pen, r, faded(colors.lit, .08f)) }
        pen.frame(r, faded(colors.lit, .4f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = pen.dp(2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        pen.clipped(shape) { dots(pen, r, if (on) onFill(colors) else faded(colors.lit, .14f)) }
        pen.frame(r, faded(colors.lit, if (on) 1f else .35f), pen.dp(1f), corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val lights = 24
        for (i in 0 until lights) {
            val t = (i + .5f) / lights
            pen.at(track, t, towardX, towardY) {
                pen.disc(0f, 0f, band * .2f, if (t <= level) mix(colors.lit, colors.litThird, t) else white(.1f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(colors.lit, pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Collector's cards: a white border and a holographic shine, pink with a heart where it is on. */
object PhotocardSkin : PanelSkin("photocard") {
    private const val CARD = 0xFF1C1428.toInt()
    private const val BORDER = 0xFFFAF7F2.toInt()

    override fun fill(colors: PanelColors) = mix(CARD, colors.accent, .14f)
    override fun onFill(colors: PanelColors) = mix(0xFFFF6FA8.toInt(), colors.litSecond, .35f)

    private fun sheen(pen: SkinPen, r: RectF, colors: PanelColors, shape: Path) {
        pen.fillShader(pen.linear(r.left, r.top, r.right, r.bottom, intArrayOf(white(0f), faded(colors.litThird, .22f),
                white(.25f), faded(colors.litSecond, .22f), white(0f))), shape)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(8f), r.height() / 2f)
        pen.rect(r, BORDER, corner)
        val inner = RectF(r).apply { inset(pen.dp(2f), pen.dp(2f)) }
        val shape = pen.roundPath(inner, max(0f, corner - pen.dp(2f)), Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) sheen(pen, inner, colors, shape)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, BORDER)
        val shape = Path().apply { addCircle(cx, cy, radius - pen.dp(2f), Path.Direction.CW) }
        pen.fillPath(if (on) onFill(colors) else fill(colors), shape)
        sheen(pen, r, colors, shape)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.2f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(onFill(colors), band * .5f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) {
                val size = band * .4f
                pen.fillPath(WHITE, Path().apply {
                    moveTo(0f, size * .9f)
                    cubicTo(-size * 1.6f, -size * .1f, -size * .7f, -size * 1.3f, 0f, -size * .4f)
                    cubicTo(size * .7f, -size * 1.3f, size * 1.6f, -size * .1f, 0f, size * .9f)
                    close()
                })
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(BORDER, pen.dp(if (playing) 2.6f else 1.6f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Sticky notes on a desk at night, tinted with the cover, and warm lamplight where it is on. */
object LamplightSkin : PanelSkin("lamplight") {
    private const val NOTE = 0xFFFFE58A.toInt()
    private const val INK = 0xFF2E2A24.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(NOTE, colors.lit, .3f)
    override fun onFill(colors: PanelColors) = mix(0xFFFFB45A.toInt(), colors.lit, .25f)
    override fun ink(colors: PanelColors) = INK

    private fun note(pen: SkinPen, r: RectF, color: Int) {
        pen.rect(r.left + pen.dp(1f), r.top + pen.dp(1.5f), r.right + pen.dp(1f), r.bottom + pen.dp(1.5f), black(.3f), pen.dp(1f))
        pen.rect(r, color, pen.dp(1f))
        pen.rect(r.left, r.top, r.right, r.top + min(pen.dp(4f), r.height() * .2f), faded(mix(color, BLACK, .2f), .4f), pen.dp(1f))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) = note(pen, r, fill(colors))

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        note(pen, r, if (on) onFill(colors) else fill(colors))
        if (on) pen.frame(r, faded(INK, .5f), pen.dp(1f), pen.dp(1f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.12f), pen.dp(1f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(mix(0xFF8A857A.toInt(), WHITE, .3f), pen.dp(1.4f), pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) {
                pen.line(0f, 0f, band * .25f, -band * .5f, mix(0xFFF2B84A.toInt(), colors.lit, .2f), band * .25f, Paint.Cap.BUTT)
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(onFill(colors), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}
