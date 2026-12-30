package com.svartifoss.snfell.common.panel

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.max
import kotlin.math.min

/*
 * The panels of the ten layouts the owner chose on 2026-12-30. Each is named after its layout and is
 * offered, like the other layouts' looks, in every volume, seek, quick panel, Up Next and queue
 * picker, so any theme can take the buttons of one layout and the background of another.
 *
 * Their buttons are as wide as the panel lays them out ([wideControl]), and a button that is on is
 * the layout's own lit state, which is also what a pressed button shows.
 */

/** A stroke with gaps, for traced routes and the dashed boxes of a text screen. */
private fun SkinPen.gapped(color: Int, width: Float, on: Float, off: Float, shape: Path) {
    canvas.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        this.color = color
        pathEffect = DashPathEffect(floatArrayOf(on, off), 0f)
    })
}

/** Water seen from above: shallow pills with rings in them, lit with the cover where they are on. */
object GeysirSkin : PanelSkin("geysir") {
    private const val POOL = 0xFF0A2A2E.toInt()
    private const val CRUST = 0xFFE7DCC0.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(POOL, colors.accent, .12f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, 0xFFBFF8FF.toInt(), .25f)

    private fun rings(pen: SkinPen, r: RectF, color: Int, count: Int, grow: Float) {
        for (i in 1..count) {
            val share = i / (count + .4f)
            pen.oval(r.centerX(), r.centerY(), r.width() / 2f * share + grow, r.height() / 2f * share + grow / 2f,
                    color, pen.dp(1f))
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) {
            val cx = r.left + r.height() / 2f
            for (i in 1..3) pen.ring(cx, r.centerY(), r.height() * .36f + pen.dp(7f) * i, faded(colors.lit, .16f), pen.dp(1f))
        }
        pen.frame(r, faded(mix(CRUST, colors.lit, .5f), .35f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(r.width(), r.height()) / 2f
        val shape = pen.roundPath(r, corner, Path())
        if (on) {
            pen.fillShader(pen.radial(r.centerX(), r.centerY(), max(r.width(), r.height()) / 2f,
                    mix(colors.lit, WHITE, .35f), mix(colors.lit, POOL, .35f)), shape)
        } else pen.fillPath(fill(colors), shape)
        pen.clipped(shape) {
            rings(pen, r, if (on) white(.35f) else faded(colors.lit, .22f), if (on) 3 else 2, if (on) pen.dp(3f) else 0f)
        }
        pen.frame(r, if (on) white(.75f) else faded(mix(CRUST, colors.lit, .5f), .35f), pen.dp(if (on) 1.5f else 1f), corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(mix(0xFF6B6253.toInt(), colors.accent, .4f), .55f), band * .5f,
                pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(mix(colors.lit, CRUST, .5f), band * .5f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) { pen.disc(0f, 0f, band * .42f, white(.9f)) }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(faded(mix(CRUST, colors.lit, .4f), .8f), pen.dp(1.6f),
                pen.inset(outline, box, -pen.dp(1.5f)))
    }
}

/** Glass plates in brass frames that fill with sand from the bottom when they are on. */
object HourglassSkin : PanelSkin("hourglass") {
    private const val GLASS = 0xFF15110C.toInt()
    private const val BRASS = 0xFFC9A35A.toInt()
    private const val BRASS_DARK = 0xFF6B4C1F.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = GLASS
    override fun onFill(colors: PanelColors) = mix(colors.accent, 0xFFE8D2A0.toInt(), .3f)

    private fun brass(colors: PanelColors) = mix(BRASS, colors.lit, .2f)

    private fun frame(pen: SkinPen, r: RectF, colors: PanelColors, corner: Float, heavy: Boolean) {
        val inset = RectF(r).apply { inset(pen.dp(.8f), pen.dp(.8f)) }
        pen.strokeShader(pen.linear(r.left, r.top, r.right, r.bottom, intArrayOf(brass(colors), BRASS_DARK)),
                pen.dp(if (heavy) 2.4f else 1.6f), pen.roundPath(inset, corner))
        val rivet = pen.dp(1.1f)
        val edge = pen.dp(3.2f)
        for ((x, y) in listOf(r.left + edge to r.top + edge, r.right - edge to r.top + edge,
                r.left + edge to r.bottom - edge, r.right - edge to r.bottom - edge)) {
            pen.disc(x, y, rivet, brass(colors))
        }
    }

    /** Grains in the colours of the cover, up to [level] of the height of [r]. */
    private fun sand(pen: SkinPen, r: RectF, colors: PanelColors, level: Float, shape: Path) {
        pen.clipped(shape) {
            val top = r.bottom - r.height() * level
            pen.rect(r.left, top, r.right, r.bottom, onFill(colors))
            val step = pen.dp(2.2f)
            var y = top + step / 2f
            var row = 0
            while (y < r.bottom) {
                var x = r.left + (row % 2) * step / 2f
                while (x < r.right) {
                    val grain = pen.noise((x * 7f + y * 13f).toInt())
                    pen.disc(x, y, pen.dp(.45f), if (grain > .5f) white(.22f) else black(.18f))
                    x += step
                }
                y += step
                row++
            }
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(10f), r.height() / 2f)
        pen.rect(r, GLASS, corner)
        pen.rect(r, white(.06f), corner)
        frame(pen, r, colors, corner, heavy = false)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(pen.dp(7f), min(r.width(), r.height()) / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(GLASS, shape)
        pen.fillPath(white(.06f), shape)
        if (on) sand(pen, r, colors, 1f, shape)
        frame(pen, r, colors, corner, heavy = on)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.08f), band * .7f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(onFill(colors), band * .7f, pen.trackLine(track, 0f, level, towardX, towardY))
        pen.strokePath(faded(brass(colors), .7f), pen.dp(1f), pen.trackLine(track, 0f, 1f, towardX, towardY))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(brass(colors), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** The plates of a radar screen: phosphor lines on dark green, all lit where they are on. */
object SonarSkin : PanelSkin("sonar") {
    private const val SCREEN = 0xFF0A2818.toInt()

    override val wideControl: Boolean get() = true

    fun phosphor(colors: PanelColors) = mix(colors.lit, 0xFF59FFB4.toInt(), .6f)

    override fun fill(colors: PanelColors) = SCREEN
    override fun onFill(colors: PanelColors) = phosphor(colors)

    private fun scan(pen: SkinPen, r: RectF, color: Int) {
        var y = r.top + pen.dp(1f)
        while (y < r.bottom) {
            pen.line(r.left, y, r.right, y, color, pen.dp(.6f), Paint.Cap.BUTT)
            y += pen.dp(2.2f)
        }
    }

    private fun corners(pen: SkinPen, r: RectF, color: Int) {
        val long = pen.dp(4f)
        val inset = pen.dp(2.5f)
        pen.line(r.left + inset, r.top + inset, r.left + inset + long, r.top + inset, color, pen.dp(1f))
        pen.line(r.right - inset, r.top + inset, r.right - inset - long, r.top + inset, color, pen.dp(1f))
        pen.line(r.left + inset, r.bottom - inset, r.left + inset + long, r.bottom - inset, color, pen.dp(1f))
        pen.line(r.right - inset, r.bottom - inset, r.right - inset - long, r.bottom - inset, color, pen.dp(1f))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(5f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(SCREEN, shape)
        pen.clipped(shape) { scan(pen, r, faded(phosphor(colors), .06f)) }
        pen.frame(r, faded(phosphor(colors), .5f), pen.dp(1f), corner)
        if (!quiet) corners(pen, r, faded(phosphor(colors), .7f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(pen.dp(4f), min(r.width(), r.height()) / 2f)
        val shape = pen.roundPath(r, corner, Path())
        val lit = phosphor(colors)
        if (on) pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(lit, mix(lit, SCREEN, .35f))), shape)
        else pen.fillPath(SCREEN, shape)
        pen.clipped(shape) {
            scan(pen, r, if (on) black(.14f) else faded(lit, .06f))
            if (on) pen.line(r.left + r.width() * .7f, r.top, r.left + r.width() * .7f, r.bottom, white(.45f), pen.dp(1.4f))
        }
        pen.frame(r, faded(lit, if (on) 1f else .45f), pen.dp(if (on) 1.6f else 1f), corner)
        if (!on) corners(pen, r, faded(lit, .6f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val ticks = 24
        for (i in 0 until ticks) {
            val t = (i + .5f) / ticks
            val lit = t <= level
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .5f, 0f, band * .5f, faded(phosphor(colors), if (lit) 1f else .2f),
                        pen.dp(if (i % 6 == 0) 1.6f else 1f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(phosphor(colors), pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.2f)))
    }
}

/** Small instant photos: a white frame thicker at the foot, whose picture develops when it is on. */
object InstantSkin : PanelSkin("instant") {
    private const val PAPER = 0xFFF3EFE6.toInt()
    private const val BLANK = 0xFFE4DDD0.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = PAPER
    override fun onFill(colors: PanelColors) = mix(colors.accent, BLACK, .1f)

    private fun photo(pen: SkinPen, r: RectF, color: Int, corner: Float) {
        pen.rect(r.left + pen.dp(.5f), r.top + pen.dp(1.5f), r.right + pen.dp(.5f), r.bottom + pen.dp(1.5f), black(.35f), corner)
        pen.rect(r, PAPER, corner)
        val side = min(r.width(), r.height()) * .1f
        pen.rect(r.left + side, r.top + side, r.right - side, r.bottom - side * 2.2f, color)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        pen.rect(r.left + pen.dp(.5f), r.top + pen.dp(1.5f), r.right + pen.dp(.5f), r.bottom + pen.dp(1.5f), black(.35f),
                pen.dp(2f))
        pen.rect(r, PAPER, pen.dp(2f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) =
            photo(pen, r, if (on) onFill(colors) else BLANK, pen.dp(2f))

    override fun ink(colors: PanelColors) = 0xFF3B352D.toInt()

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val frames = 8
        val size = min(band * 1.1f, pen.piece(track, frames) * .7f)
        for (i in 0 until frames) {
            val t = (i + .5f) / frames
            val part = (level * frames - i).coerceIn(0f, 1f)
            pen.at(track, t, towardX, towardY) {
                pen.rect(-size / 2f, -size / 2f, size / 2f, size / 2f, PAPER, pen.dp(1f))
                val inner = size * .36f
                pen.rect(-inner, -inner, inner, inner * .6f, mix(BLANK, onFill(colors), part))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(PAPER, pen.dp(if (playing) 2.4f else 1.4f), pen.inset(outline, box, -pen.dp(1f)))
    }
}

/** Arched windows of three panes in lead, lit from behind with the cover's three colours. */
object RoseWindowSkin : PanelSkin("rose_window") {
    private const val STONE = 0xFF5D554D.toInt()
    private const val LEAD = 0xFF0B0B0B.toInt()
    private const val DARK = 0xFF1B1714.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(DARK, colors.accent, .18f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun arch(pen: SkinPen, r: RectF): Path {
        val top = min(r.height() / 2f, r.width() / 2f)
        val foot = pen.dp(4f)
        return Path().apply {
            addRoundRect(r, floatArrayOf(top, top, top, top, foot, foot, foot, foot), Path.Direction.CW)
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val shape = arch(pen, r)
        pen.fillPath(fill(colors), shape)
        pen.strokePath(STONE, pen.dp(2.4f), shape)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val shape = arch(pen, r)
        val tones = intArrayOf(colors.lit, colors.litSecond, colors.litThird)
        pen.clipped(shape) {
            for (pane in 0 until 3) {
                val left = r.left + r.width() * pane / 3f
                val right = r.left + r.width() * (pane + 1) / 3f
                val tone = tones[pane]
                pen.rect(left, r.top, right, r.bottom, if (on) tone else mix(DARK, tone, .25f))
                if (on) pen.fillShader(pen.radial((left + right) / 2f, r.top + r.height() * .35f, r.height(),
                        white(.4f), white(0f)), pen.roundPath(RectF(left, r.top, right, r.bottom), 0f))
            }
            for (pane in 1 until 3) {
                val x = r.left + r.width() * pane / 3f
                pen.line(x, r.top, x, r.bottom, LEAD, pen.dp(1.6f), Paint.Cap.BUTT)
            }
        }
        pen.strokePath(if (on) mix(STONE, WHITE, .5f) else STONE, pen.dp(2.4f), shape)
    }

    /** The ink on a lit window: the middle pane, which has the second colour, decides. */
    override fun onInk(colors: PanelColors): Int = if (Legibility.meets(WHITE, onFill(colors), Legibility.GLYPH)) WHITE else BLACK

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val panes = 12
        val size = min(band * .9f, pen.piece(track, panes) * .38f)
        val tones = intArrayOf(colors.lit, colors.litSecond, colors.litThird)
        for (i in 0 until panes) {
            val t = (i + .5f) / panes
            val on = t <= level
            pen.at(track, t, towardX, towardY) {
                pen.disc(0f, 0f, size, if (on) tones[i % 3] else mix(DARK, tones[i % 3], .25f))
                pen.ring(0f, 0f, size, LEAD, pen.dp(1.2f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(LEAD, pen.dp(2f), pen.inset(outline, box, -pen.dp(1f)))
        if (playing) pen.strokePath(STONE, pen.dp(1.4f), pen.inset(outline, box, -pen.dp(2.6f)))
    }
}

/** Glass capsules with wax in them, which melts and fills the capsule when it is on. */
object LavaSkin : PanelSkin("lava") {
    private const val LIQUID = 0xFF1A0712.toInt()
    private const val CHROME = 0xFF8A8D96.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(LIQUID, colors.secondary, .2f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun shine(pen: SkinPen, r: RectF, shape: Path) {
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(white(.18f), white(0f), black(.3f))), shape)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) {
            pen.disc(r.right - r.height() * .5f, r.bottom, r.height() * .6f, faded(colors.lit, .45f))
        }
        shine(pen, r, shape)
        pen.frame(r, CHROME, pen.dp(1.4f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(r.width(), r.height()) / 2f
        val shape = pen.roundPath(r, corner, Path())
        if (on) {
            pen.fillShader(pen.linear(r.left, r.top, r.right, r.bottom, intArrayOf(colors.lit, mix(colors.lit, colors.litThird, .5f))), shape)
            pen.disc(r.left + r.width() * .28f, r.top + r.height() * .3f, r.height() * .14f, white(.25f))
        } else {
            pen.fillPath(fill(colors), shape)
            pen.clipped(shape) {
                for (i in 0 until 3) {
                    pen.disc(r.left + r.width() * (.2f + .3f * i), r.top + r.height() * (.3f + .4f * pen.noise(i + 3)),
                            r.height() * (.1f + .08f * pen.noise(i + 11)), faded(colors.lit, .75f))
                }
            }
        }
        shine(pen, r, shape)
        pen.frame(r, if (on) 0xFFD9DBE2.toInt() else CHROME, pen.dp(1.4f), corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(fill(colors), band * .8f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(colors.lit, band * .55f, pen.trackLine(track, 0f, level, towardX, towardY))
        pen.strokePath(faded(CHROME, .6f), pen.dp(1f), pen.trackLine(track, 0f, 1f, towardX, towardY))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(CHROME, pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.3f)))
    }
}

/** Tubes on a brick wall: dark glass that lights up in the cover's colour when it is on. */
object NeonSignSkin : PanelSkin("neon_sign") {
    private const val WALL = 0xFF1A1412.toInt()
    private const val COLD = 0xFF4A4140.toInt()

    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(WALL, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = mix(WALL, colors.lit, .3f)
    override fun onInk(colors: PanelColors): Int = WHITE

    private fun bricks(pen: SkinPen, r: RectF, colors: PanelColors) {
        val tall = pen.dp(6f)
        val long = pen.dp(13f)
        var y = r.top
        var row = 0
        while (y < r.bottom) {
            var x = r.left - (row % 2) * long / 2f
            while (x < r.right) {
                pen.rect(x + pen.dp(.5f), y + pen.dp(.5f), x + long - pen.dp(.5f), y + tall - pen.dp(.5f),
                        mix(0xFF231915.toInt(), colors.accent, .05f + .03f * pen.noise((x + y * 3f).toInt())))
                x += long
            }
            y += tall
            row++
        }
    }

    private fun tube(pen: SkinPen, shape: Path, color: Int, lit: Boolean) {
        if (lit) {
            pen.strokePath(faded(color, .2f), pen.dp(5f), shape)
            pen.strokePath(faded(color, .5f), pen.dp(2.8f), shape)
            pen.strokePath(mix(color, WHITE, .55f), pen.dp(1.2f), shape)
        } else pen.strokePath(mix(color, COLD, .75f), pen.dp(1.6f), shape)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(14f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(WALL, shape)
        pen.clipped(shape) { bricks(pen, r, colors) }
        pen.fillPath(black(.45f), shape)
        val gap = pen.dp(2.5f)
        tube(pen, pen.roundPath(RectF(r).apply { inset(gap, gap) }, corner - gap), colors.litSecond, true)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(pen.dp(10f), min(r.width(), r.height()) / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(if (on) onFill(colors) else black(.6f), shape)
        val gap = pen.dp(2.5f)
        tube(pen, pen.roundPath(RectF(r).apply { inset(gap, gap) }, max(0f, corner - gap)), colors.lit, on)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        tube(pen, pen.trackLine(track, 0f, 1f, towardX, towardY), colors.lit, false)
        if (level > .005f) tube(pen, Path(pen.trackLine(track, 0f, level, towardX, towardY)), colors.lit, true)
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) tube(pen, pen.inset(outline, box, -pen.dp(1.5f)), colors.lit, true)
    }
}

/** A text screen: dashed boxes in brackets, and reverse video where they are on. */
object ConsoleSkin : PanelSkin("console") {
    private const val SCREEN = 0xFF050403.toInt()
    private const val AMBER = 0xFFFFB347.toInt()

    override val wideControl: Boolean get() = true

    fun phosphor(colors: PanelColors) = mix(colors.lit, AMBER, .35f)

    override fun fill(colors: PanelColors) = SCREEN
    override fun onFill(colors: PanelColors) = phosphor(colors)

    private fun brackets(pen: SkinPen, r: RectF, color: Int) {
        val inset = pen.dp(4f)
        val arm = pen.dp(2.5f)
        val top = r.top + r.height() * .28f
        val bottom = r.bottom - r.height() * .28f
        pen.line(r.left + inset, top, r.left + inset, bottom, color, pen.dp(1.4f), Paint.Cap.BUTT)
        pen.line(r.left + inset, top, r.left + inset + arm, top, color, pen.dp(1.4f), Paint.Cap.BUTT)
        pen.line(r.left + inset, bottom, r.left + inset + arm, bottom, color, pen.dp(1.4f), Paint.Cap.BUTT)
        pen.line(r.right - inset, top, r.right - inset, bottom, color, pen.dp(1.4f), Paint.Cap.BUTT)
        pen.line(r.right - inset, top, r.right - inset - arm, top, color, pen.dp(1.4f), Paint.Cap.BUTT)
        pen.line(r.right - inset, bottom, r.right - inset - arm, bottom, color, pen.dp(1.4f), Paint.Cap.BUTT)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        pen.rect(r, SCREEN)
        val lit = phosphor(colors)
        pen.frame(RectF(r).apply { inset(pen.dp(1.5f), pen.dp(1.5f)) }, lit, pen.dp(1.1f), 0f)
        if (!quiet) pen.frame(RectF(r).apply { inset(pen.dp(4f), pen.dp(4f)) }, faded(lit, .6f), pen.dp(1f), 0f)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val lit = phosphor(colors)
        if (on) {
            pen.rect(r, lit)
            brackets(pen, r, SCREEN)
        } else {
            pen.rect(r, SCREEN)
            pen.gapped(lit, pen.dp(1.1f), pen.dp(3f), pen.dp(2f),
                    pen.roundPath(RectF(r).apply { inset(pen.dp(.6f), pen.dp(.6f)) }, 0f))
            brackets(pen, r, lit)
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val cells = 16
        val size = min(band * .8f, pen.piece(track, cells) * .62f)
        for (i in 0 until cells) {
            val t = (i + .5f) / cells
            pen.at(track, t, towardX, towardY) {
                if (t <= level) pen.rect(-size / 2f, -size / 2f, size / 2f, size / 2f, phosphor(colors))
                else pen.rect(-size / 8f, -size / 8f, size / 8f, size / 8f, faded(phosphor(colors), .5f))
            }
        }
    }

    override val queueOrnaments: Boolean get() = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(phosphor(colors), pen.dp(1.2f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** Plates of a map with contour lines in them, tinted like high ground where they are on. */
object ContourSkin : PanelSkin("contour") {
    private const val MAP = 0xFF080C0A.toInt()
    private const val LINE = 0xFFE8DCC0.toInt()

    override val wideControl: Boolean get() = true

    private fun lines(colors: PanelColors) = mix(colors.lit, LINE, .3f)

    override fun fill(colors: PanelColors) = mix(MAP, colors.accent, .06f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, 0xFF1C2A20.toInt(), .2f)

    private fun contours(pen: SkinPen, r: RectF, color: Int, seed: Int) {
        val path = Path()
        for (j in 0 until 5) {
            path.rewind()
            var u = 0f
            while (u <= r.width()) {
                val y = r.top + r.height() * (j + .5f) / 5f +
                        kotlin.math.sin(u / pen.dp(9f) + seed * 2f + j) * pen.dp(3f)
                if (u == 0f) path.moveTo(r.left + u, y) else path.lineTo(r.left + u, y)
                u += pen.dp(4f)
            }
            pen.strokePath(color, pen.dp(.7f), path)
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(6f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        if (!quiet) pen.clipped(shape) { contours(pen, r, faded(lines(colors), .18f), 1) }
        pen.frame(r, faded(lines(colors), .6f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val corner = min(pen.dp(5f), min(r.width(), r.height()) / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(if (on) onFill(colors) else fill(colors), shape)
        pen.clipped(shape) {
            contours(pen, r, if (on) black(.25f) else faded(lines(colors), .3f), (r.left / pen.dp(10f)).toInt())
        }
        if (on) pen.gapped(colors.litThird, pen.dp(1.6f), pen.dp(3f), pen.dp(2f), shape)
        else pen.frame(r, faded(lines(colors), .6f), pen.dp(1f), corner)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.gapped(faded(colors.litThird, .5f), band * .32f, band * .5f, band * .5f,
                pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            pen.strokePath(colors.litThird, band * .4f, pen.trackLine(track, 0f, level, towardX, towardY))
            pen.at(track, level, towardX, towardY) {
                pen.disc(0f, 0f, band * .5f, WHITE)
                pen.ring(0f, 0f, band * .5f, colors.litThird, pen.dp(1.4f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.gapped(colors.litThird, pen.dp(1.4f), pen.dp(3f), pen.dp(2f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}

/** No frames at all: a stroke of a dry brush under each button, and ink over the whole when it is on. */
object EnsoSkin : PanelSkin("enso") {
    private const val PAPER = 0xFF0D0C0B.toInt()
    private const val INK = 0xFFEFE6D6.toInt()

    override val wideControl: Boolean get() = true

    private fun brush(colors: PanelColors) = mix(INK, colors.lit, .3f)

    override fun fill(colors: PanelColors) = PAPER
    override fun onFill(colors: PanelColors) = brush(colors)

    private fun stroke(pen: SkinPen, x0: Float, x1: Float, y: Float, width: Float, color: Int, seed: Int) {
        val path = Path().apply {
            moveTo(x0, y)
            quadTo((x0 + x1) / 2f, y + (pen.noise(seed) - .5f) * width, x1, y + (pen.noise(seed + 1) - .5f) * width * .6f)
        }
        pen.strokePath(color, width, path)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        pen.rect(r, PAPER, r.height() / 2f)
        stroke(pen, r.left + pen.dp(6f), r.right - pen.dp(8f), r.bottom - pen.dp(2f), pen.dp(1.8f), faded(brush(colors), .5f), 4)
        if (!quiet) stroke(pen, r.left + pen.dp(8f), r.right - pen.dp(12f), r.top + pen.dp(2f), pen.dp(1.2f),
                faded(brush(colors), .25f), 9)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val color = brush(colors)
        if (on) {
            val strokes = 7
            val width = (r.height() - pen.dp(6f)) / strokes * 1.6f
            for (i in 0 until strokes) {
                val y = r.top + pen.dp(3f) + (r.height() - pen.dp(6f)) * (i + .5f) / strokes
                stroke(pen, r.left + pen.dp(2f) + pen.dp(4f) * pen.noise(i),
                        r.right - pen.dp(2f) - pen.dp(5f) * pen.noise(i + 20), y, width,
                        faded(color, .75f + .25f * pen.noise(i + 40)), i * 3)
            }
            // Where the strokes leave paper, the glyph would sit on black: fill under it.
            pen.rect(r.left + r.width() * .2f, r.top + r.height() * .2f, r.right - r.width() * .2f,
                    r.bottom - r.height() * .2f, color, r.height() * .3f)
        }
        stroke(pen, r.left + pen.dp(6f), r.right - pen.dp(4f), r.bottom - pen.dp(2.5f), pen.dp(2f), faded(color, .55f), 2)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(brush(colors), .12f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.strokePath(brush(colors), band * .6f, pen.trackLine(track, 0f, level, towardX, towardY))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) pen.strokePath(0xFFB8342A.toInt(), pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.4f)))
    }
}
