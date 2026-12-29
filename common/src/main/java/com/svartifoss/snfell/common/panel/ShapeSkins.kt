package com.svartifoss.snfell.common.panel

import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.WavyProgress
import com.svartifoss.snfell.common.color.Legibility
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/** Huge iridescent digits: dark glass with a shifting rim, and blocks that change hue. */
object CountdownSkin : PanelSkin("countdown") {
    private const val GLASS = 0xFF16141E.toInt()

    private fun hues(colors: PanelColors) = intArrayOf(colors.lit, colors.litSecond, colors.litThird)

    private fun hueAt(colors: PanelColors, t: Float) = if (t < .5f) {
        mix(colors.lit, colors.litSecond, t * 2f)
    } else {
        mix(colors.litSecond, colors.litThird, (t - .5f) * 2f)
    }

    override fun fill(colors: PanelColors) = GLASS
    override fun onFill(colors: PanelColors) = colors.litSecond

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, GLASS, corner)
        val edge = pen.dp(1.8f)
        pen.strokeShader(pen.linear(r.left, r.top, r.right, r.bottom, hues(colors)), edge,
                pen.roundPath(RectF(r).apply { inset(edge / 2f, edge / 2f) }, corner))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val round = intArrayOf(colors.lit, colors.litSecond, colors.litThird, colors.lit)
        if (on) {
            pen.fillShader(pen.sweep(cx, cy, round), pen.circlePath(cx, cy, radius))
        } else {
            pen.disc(cx, cy, radius, GLASS)
            pen.strokeShader(pen.sweep(cx, cy, round), pen.dp(2.6f),
                    pen.circlePath(cx, cy, radius - pen.dp(1.3f)))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val blocks = 10
        val half = pen.piece(track, blocks) * .4f
        for (i in 0 until blocks) {
            val t = (i + .5f) / blocks
            val part = (level * blocks - i).coerceIn(0f, 1f)
            pen.at(track, t, towardX, towardY) {
                pen.rect(-half, -band * .7f, half, band * .7f, white(.13f), pen.dp(1.6f))
                if (part > 0f) pen.rect(-half, -band * .7f, -half + 2f * half * part, band * .7f,
                        hueAt(colors, t), pen.dp(1.6f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The countdown's ring of colour, heavier for the song that plays.
        pen.strokeShader(pen.sweep(box.centerX(), box.centerY(), hues(colors) + colors.lit),
                pen.dp(if (playing) 2.8f else 1.6f), pen.inset(outline, box, pen.dp(1.3f)))
    }
}

/** A lunch box of tiles in the cover's three colours, with a halftone corner. */
object BentoSkin : PanelSkin("bento") {
    /** A tile is as wide as the panel lays the button out. */
    override val wideControl = true

    private const val TRAY = 0xFF1A1A1F.toInt()

    override fun fill(colors: PanelColors) = TRAY
    override fun onFill(colors: PanelColors) = colors.lit
    override fun buttonInk(colors: PanelColors) = Legibility.ink(tile(colors))

    private fun tile(colors: PanelColors) = mix(colors.litSecond, TRAY, .5f)

    private fun halftone(pen: SkinPen, r: RectF, color: Int) {
        val step = pen.dp(5.5f)
        var y = r.top + step / 2f
        var row = 0
        while (y < r.bottom) {
            var x = r.left + step / 2f + if (row % 2 == 0) 0f else step / 2f
            while (x < r.right) {
                val size = pen.dp(.5f) + pen.dp(1.3f) * ((x - r.left) / r.width())
                pen.disc(x, y, size, color)
                x += step
            }
            y += step * .85f
            row++
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(17f), r.height() / 2.4f)
        pen.rect(r, TRAY, corner)
        if (quiet) return
        val side = r.height() - pen.dp(10f)
        val block = RectF(r.right - side - pen.dp(5f), r.top + pen.dp(5f), r.right - pen.dp(5f), r.bottom - pen.dp(5f))
        pen.rect(block, tile(colors), corner * .6f)
        pen.clipped(pen.roundPath(block, corner * .6f)) { halftone(pen, block, faded(colors.lit, .8f)) }
        pen.rect(r.left + pen.dp(5f), r.bottom - pen.dp(6f), r.left + r.height(), r.bottom - pen.dp(3f),
                colors.litThird, pen.dp(1.5f))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .94f
        val body = body(pen, r, .94f)
        val corner = radius * .46f
        pen.rect(body, if (on) onFill(colors) else tile(colors), corner)
        pen.clipped(pen.roundPath(body, corner)) {
            halftone(pen, RectF(body.right - radius * .9f, body.top, body.right, body.top + radius * .9f),
                    white(if (on) .5f else .28f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val tiles = 11
        val half = min(pen.piece(track, tiles) * .43f, band * .85f)
        for (i in 0 until tiles) {
            val t = (i + .5f) / tiles
            val lit = i / tiles.toFloat() < level
            val color = when {
                !lit -> 0xFF303038.toInt()
                i % 3 == 0 -> colors.lit
                i % 3 == 1 -> colors.litSecond
                else -> colors.litThird
            }
            pen.at(track, t, towardX, towardY) { pen.rect(-half, -half, half, half, color, half * .5f) }
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // Cut into the compartments of a box.
        pen.clipped(outline) {
            val x = box.left + box.width() * .64f
            val y = box.top + box.height() * .5f
            pen.line(x, box.top, x, box.bottom, TRAY, pen.dp(2f), Paint.Cap.BUTT)
            pen.line(x, y, box.right, y, TRAY, pen.dp(2f), Paint.Cap.BUTT)
        }
        if (playing) pen.disc(box.right - pen.dp(5f), box.top + pen.dp(5f), pen.dp(2.8f), colors.lit)
    }
}

/** A kaleidoscope: mirrored facets at the ends of a row, an eight-petal button and a mosaic. */
object KaleidoSkin : PanelSkin("kaleido") {
    private fun ground(colors: PanelColors) = mix(colors.lit, 0xFF0C0A14.toInt(), .78f)

    override fun fill(colors: PanelColors) = ground(colors)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun facet(pen: SkinPen, x0: Float, y0: Float, x1: Float, y1: Float, x2: Float, y2: Float, color: Int) {
        pen.path.reset()
        pen.path.moveTo(x0, y0)
        pen.path.lineTo(x1, y1)
        pen.path.lineTo(x2, y2)
        pen.path.close()
        pen.fillPath(color)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(12f), r.height() / 3f)
        pen.rect(r, ground(colors), corner)
        val h = r.height()
        if (!quiet) pen.clipped(pen.roundPath(r, corner)) {
            for (side in intArrayOf(1, -1)) {
                val x = if (side > 0) r.left else r.right
                // Smaller and fainter at the left, where a row has its glyph.
                val reach = h * (if (side > 0) .36f else .62f) * side
                facet(pen, x, r.top, x + reach, r.top, x, r.centerY(), faded(colors.litSecond, .55f))
                facet(pen, x, r.centerY(), x + reach, r.top, x + reach * .55f, r.centerY(), faded(colors.lit, .35f))
                facet(pen, x, r.centerY(), x + reach * .55f, r.centerY(), x + reach, r.bottom, faded(colors.litThird, .4f))
                facet(pen, x, r.centerY(), x + reach, r.bottom, x, r.bottom, faded(colors.lit, .5f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        for (i in 0 until 8) {
            val a = PI / 4 * i - PI / 8
            val b = a + PI / 4
            val color = if (on) {
                if (i % 2 == 0) colors.lit else mix(colors.lit, colors.litSecond, .55f)
            } else {
                mix(if (i % 2 == 0) colors.lit else colors.litSecond, 0xFF0C0A14.toInt(), .68f)
            }
            facet(pen, cx, cy, cx + (radius * cos(a)).toFloat(), cy + (radius * sin(a)).toFloat(),
                    cx + (radius * cos(b)).toFloat(), cy + (radius * sin(b)).toFloat(), color)
        }
        pen.disc(cx, cy, radius * .6f, if (on) onFill(colors) else ground(colors))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val facets = 21
        val half = pen.piece(track, facets) * .72f
        for (i in 0 until facets) {
            val t = (i + .5f) / facets
            val lit = i / facets.toFloat() < level
            val color = if (lit) {
                if (i % 3 == 0) colors.lit else if (i % 3 == 1) colors.litSecond else colors.litThird
            } else {
                white(if (i % 2 == 0) .16f else .1f)
            }
            val up = i % 2 == 0
            pen.at(track, t, towardX, towardY) {
                val tip = if (up) band * .75f else -band * .75f
                facet(pen, -half, -tip, half, -tip, 0f, tip, color)
            }
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // Facets of the kaleidoscope at the corners.
        pen.strokePath(faded(colors.litThird, .9f), pen.dp(1.6f), pen.inset(outline, box, pen.dp(.8f)))
        pen.clipped(outline) {
            val leg = box.width() * if (playing) .36f else .27f
            val first = faded(colors.lit, .85f)
            val second = faded(colors.litSecond, .85f)
            facet(pen, box.left, box.top, box.left + leg, box.top, box.left, box.top + leg, first)
            facet(pen, box.right, box.top, box.right - leg, box.top, box.right, box.top + leg, second)
            facet(pen, box.left, box.bottom, box.left + leg, box.bottom, box.left, box.bottom - leg, second)
            facet(pen, box.right, box.bottom, box.right - leg, box.bottom, box.right, box.bottom - leg, first)
        }
    }
}

/** A cookie from the Material shapes: scalloped buttons and the thick travelling wave. */
object CookieSkin : PanelSkin("cookie") {
    private fun dough(colors: PanelColors) = mix(colors.lit, 0xFF141116.toInt(), .7f)

    override fun fill(colors: PanelColors) = dough(colors)
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, dough(colors), corner)
        if (!quiet) pen.clipped(pen.roundPath(r, corner)) {
            pen.fillPath(faded(colors.lit, .28f),
                    pen.scallop(r.right - corner * .55f, r.centerY(), r.height() * .62f, 10, .16f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        pen.fillPath(if (on) onFill(colors) else dough(colors),
                pen.scallop(r.centerX(), r.centerY(), radius, 12, .12f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val wave = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG)
        WavyProgress.draw(pen.canvas, track, level, band * .78f, pen.density,
                white(.22f), colors.lit, wave, pen.path, 1f, 0f)
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // Cut out like a cookie.
        val radius = box.width() / 2f
        val crumbs = pen.scallop(box.centerX(), box.centerY(), radius + pen.dp(.4f), 12, .13f)
        crumbs.addPath(outline)
        crumbs.fillType = Path.FillType.EVEN_ODD
        pen.fillPath(surface)
        crumbs.fillType = Path.FillType.WINDING
        pen.strokePath(faded(colors.lit, if (playing) 1f else .55f), pen.dp(1.4f),
                pen.scallop(box.centerX(), box.centerY(), radius, 12, .13f))
    }
}
