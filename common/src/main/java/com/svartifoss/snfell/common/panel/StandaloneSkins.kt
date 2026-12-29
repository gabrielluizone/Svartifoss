package com.svartifoss.snfell.common.panel

import android.graphics.DashPathEffect
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/*
 * Panel looks that belong to no layout. They are offered with the layouts' own looks wherever
 * those are - the volume, seek and quick panels, the Up Next pill and the queue - and are drawn by
 * the same code on the watch and in the phone's picture of it.
 */

/** A dashed stroke, for the outlines that are sewn or drafted rather than drawn. */
private fun SkinPen.dashed(color: Int, width: Float, on: Float, off: Float, shape: Path) {
    canvas.drawPath(shape, Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = width
        strokeCap = Paint.Cap.ROUND
        this.color = color
        pathEffect = DashPathEffect(floatArrayOf(on, off), 0f)
    })
}

/** Glass tubes lit from inside, with the cover's colour as the gas. */
object NeonTubeSkin : PanelSkin("neon_tube") {
    private const val GLASS = 0xFF0B0A12.toInt()

    override val label = R.string.panel_skin_neon_tube

    override fun fill(colors: PanelColors) = GLASS
    override fun onFill(colors: PanelColors) = colors.lit

    private fun tube(pen: SkinPen, shape: Path, color: Int, width: Float) {
        pen.strokePath(faded(color, .18f), width * 3.2f, shape)
        pen.strokePath(faded(color, .45f), width * 1.8f, shape)
        pen.strokePath(mix(color, WHITE, .35f), width * .7f, shape)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, GLASS, corner)
        val edge = pen.dp(1.4f)
        val gap = edge * 2.2f
        tube(pen, pen.roundPath(RectF(r).apply { inset(gap, gap) }, corner - gap),
                colors.lit, edge)
        if (!quiet) {
            val y = r.centerY()
            pen.line(r.right - r.height() * .62f, y, r.right - r.height() * .38f, y,
                    faded(colors.litSecond, .6f), pen.dp(1.6f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.disc(cx, cy, radius, faded(colors.lit, .25f))
            pen.disc(cx, cy, radius * .84f, colors.lit)
        } else {
            pen.disc(cx, cy, radius, GLASS)
            tube(pen, pen.circlePath(cx, cy, radius - pen.dp(3f)), colors.lit, pen.dp(1.3f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.1f), band * .32f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            val lit = pen.trackLine(track, 0f, level, towardX, towardY)
            pen.strokePath(faded(colors.lit, .22f), band * 1.1f, lit)
            pen.strokePath(faded(colors.lit, .55f), band * .55f, lit)
            pen.strokePath(mix(colors.lit, WHITE, .4f), band * .22f, lit)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        if (playing) tube(pen, pen.inset(outline, box, pen.dp(1f)), colors.lit, pen.dp(1.1f))
    }
}

/** Brushed steel with a bright bevel, lit by the cover's colour where it is switched on. */
object BrushedSkin : PanelSkin("brushed") {
    private const val STEEL_TOP = 0xFF4A4E56.toInt()
    private const val STEEL = 0xFF34373D.toInt()
    private const val STEEL_FOOT = 0xFF202226.toInt()

    override val label = R.string.panel_skin_brushed

    override fun fill(colors: PanelColors) = STEEL
    override fun onFill(colors: PanelColors) = colors.lit

    private fun brush(pen: SkinPen, r: RectF) {
        var y = r.top + pen.dp(1.5f)
        var i = 0
        while (y < r.bottom) {
            pen.line(r.left, y, r.right, y, white(if (i % 3 == 0) .06f else .03f), pen.dp(.6f))
            y += pen.dp(1.6f)
            i++
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(10f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom,
                intArrayOf(STEEL_TOP, STEEL, STEEL_FOOT)), shape)
        pen.clipped(shape) { brush(pen, r) }
        pen.frame(r, white(.16f), pen.dp(1f), corner)
        pen.line(r.left + corner, r.top + pen.dp(1f), r.right - corner, r.top + pen.dp(1f),
                white(.3f), pen.dp(1f))
        if (!quiet) {
            for (side in listOf(r.left + r.height() * .3f, r.right - r.height() * .3f)) {
                pen.disc(side, r.centerY(), pen.dp(2.2f), STEEL_FOOT)
                pen.ring(side, r.centerY(), pen.dp(2.2f), white(.22f), pen.dp(.8f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.fillShader(pen.linear(cx, cy - radius, cx, cy + radius,
                intArrayOf(STEEL_TOP, STEEL, STEEL_FOOT)), pen.circlePath(cx, cy, radius))
        var ring = radius * .95f
        while (ring > radius * .7f) {
            pen.ring(cx, cy, ring, white(.05f), pen.dp(.6f))
            ring -= pen.dp(1.6f)
        }
        pen.ring(cx, cy, radius - pen.dp(.6f), white(.24f), pen.dp(1.1f))
        pen.disc(cx, cy, radius * .66f, if (on) onFill(colors) else STEEL)
        pen.arc(cx, cy, radius * .66f, radius * .66f, 200f, 140f, white(.25f), pen.dp(1.2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val ticks = 24
        val half = pen.piece(track, ticks) * .28f
        for (i in 0 until ticks) {
            val t = (i + .5f) / ticks
            val lit = t <= level
            pen.at(track, t, towardX, towardY) {
                val tall = band * if (i % 4 == 0) .8f else .55f
                pen.rect(-half, -tall, half, tall, if (lit) colors.lit else white(.16f), pen.dp(.8f))
            }
        }
    }
}

/** Glossy jelly sweets in a light tone of the cover, with a shine across the top. */
object JellySkin : PanelSkin("jelly") {
    override val label = R.string.panel_skin_jelly

    private fun body(colors: PanelColors) = mix(colors.lit, WHITE, .5f)

    override fun fill(colors: PanelColors) = body(colors)
    override fun onFill(colors: PanelColors) = mix(colors.lit, BLACK, .25f)

    private fun shine(pen: SkinPen, r: RectF, corner: Float) {
        val top = RectF(r.left + r.height() * .18f, r.top + r.height() * .1f,
                r.right - r.height() * .18f, r.top + r.height() * .46f)
        pen.fillShader(pen.linear(top.left, top.top, top.left, top.bottom,
                intArrayOf(white(.55f), white(0f))), pen.roundPath(top, min(corner, top.height() / 2f)))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        pen.rect(r, mix(body(colors), BLACK, .18f), corner)
        val face = RectF(r.left, r.top, r.right, r.bottom - pen.dp(2.5f))
        pen.rect(face, body(colors), corner)
        shine(pen, face, corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        val color = if (on) onFill(colors) else body(colors)
        pen.disc(cx, cy + pen.dp(1.5f), radius, mix(color, BLACK, .22f))
        pen.disc(cx, cy, radius, color)
        pen.fillShader(pen.linear(cx, cy - radius, cx, cy,
                intArrayOf(white(.5f), white(0f))),
                Path().apply {
                    addOval(RectF(cx - radius * .62f, cy - radius * .86f,
                            cx + radius * .62f, cy - radius * .08f), Path.Direction.CW)
                })
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(body(colors), .35f), band * 1.1f,
                pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) {
            val lit = pen.trackLine(track, 0f, level, towardX, towardY)
            pen.strokePath(onFill(colors), band * 1.1f, lit)
            pen.strokePath(white(.35f), band * .28f,
                    pen.trackLine(track, 0f, level, towardX, towardY, band * .26f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(if (playing) onFill(colors) else white(.5f), pen.dp(if (playing) 2.6f else 1.4f),
                pen.inset(outline, box, pen.dp(1f)))
    }
}

/** A technical drawing: white dashed lines and a fine grid on drafting blue. */
object BlueprintSkin : PanelSkin("blueprint") {
    private const val BLUE = 0xFF123A63.toInt()
    private const val LINE = 0xFFE4EEFA.toInt()

    override val label = R.string.panel_skin_blueprint

    override fun fill(colors: PanelColors) = BLUE
    override fun onFill(colors: PanelColors) = LINE

    private fun grid(pen: SkinPen, r: RectF) {
        val step = pen.dp(6f)
        var x = r.left + step
        while (x < r.right) {
            pen.line(x, r.top, x, r.bottom, white(.07f), pen.dp(.6f))
            x += step
        }
        var y = r.top + step
        while (y < r.bottom) {
            pen.line(r.left, y, r.right, y, white(.07f), pen.dp(.6f))
            y += step
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(6f), r.height() / 3f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(BLUE, shape)
        pen.clipped(shape) { grid(pen, r) }
        val gap = pen.dp(3f)
        pen.dashed(faded(LINE, .8f), pen.dp(1.1f), pen.dp(5f), pen.dp(3f),
                pen.roundPath(RectF(r).apply { inset(gap, gap) }, corner, Path()))
        if (!quiet) {
            val x = r.right - r.height() * .5f
            pen.line(x - pen.dp(4f), r.centerY(), x + pen.dp(4f), r.centerY(), faded(LINE, .7f), pen.dp(1f))
            pen.line(x, r.centerY() - pen.dp(4f), x, r.centerY() + pen.dp(4f), faded(LINE, .7f), pen.dp(1f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .94f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) LINE else BLUE)
        val ink = if (on) BLUE else LINE
        pen.dashed(faded(ink, .85f), pen.dp(1.1f), pen.dp(4f), pen.dp(2.6f),
                Path().apply { addCircle(cx, cy, radius - pen.dp(2f), Path.Direction.CW) })
        for (i in 0 until 4) {
            val a = PI / 2 * i
            val c = cos(a).toFloat()
            val s = sin(a).toFloat()
            pen.line(cx + c * radius * .78f, cy + s * radius * .78f, cx + c * radius,
                    cy + s * radius, faded(ink, .7f), pen.dp(1f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val ticks = 20
        for (i in 0..ticks) {
            val t = i / ticks.toFloat()
            pen.at(track, t, towardX, towardY) {
                val tall = band * if (i % 5 == 0) .9f else .45f
                pen.line(0f, -tall, 0f, tall, faded(LINE, if (t <= level) .95f else .3f), pen.dp(1f))
            }
        }
        if (level > .005f) pen.strokePath(mix(colors.lit, LINE, .55f), band * .3f,
                pen.trackLine(track, 0f, level, towardX, towardY))
    }
}

/** A patch of cloth in a deep tone of the cover, sewn round with a running stitch. */
object StitchedSkin : PanelSkin("stitched") {
    override val label = R.string.panel_skin_stitched

    private fun cloth(colors: PanelColors) = mix(colors.lit, 0xFF141414.toInt(), .76f)
    private fun thread(colors: PanelColors) = mix(colors.litSecond, WHITE, .45f)

    override fun fill(colors: PanelColors) = cloth(colors)
    override fun onFill(colors: PanelColors) = mix(colors.lit, BLACK, .1f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(12f), r.height() / 2f)
        pen.rect(r, cloth(colors), corner)
        val gap = pen.dp(3.4f)
        pen.dashed(thread(colors), pen.dp(1.4f), pen.dp(3.6f), pen.dp(2.6f),
                pen.roundPath(RectF(r).apply { inset(gap, gap) }, corner - gap, Path()))
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, if (on) onFill(colors) else cloth(colors))
        pen.dashed(if (on) WHITE else thread(colors), pen.dp(1.4f), pen.dp(3.2f), pen.dp(2.4f),
                Path().apply { addCircle(cx, cy, radius - pen.dp(3f), Path.Direction.CW) })
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.dashed(white(.25f), band * .22f, band * .5f, band * .4f,
                pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level > .005f) pen.dashed(thread(colors), band * .5f, band * .9f, band * .3f,
                pen.trackLine(track, 0f, level, towardX, towardY))
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.dashed(if (playing) thread(colors) else white(.35f), pen.dp(1.2f), pen.dp(3f),
                pen.dp(2.2f), pen.inset(outline, box, pen.dp(1.8f)))
    }
}

/** The grey-green display of an old pager, its segments dark where they are on. */
object PagerSkin : PanelSkin("pager") {
    private const val LCD = 0xFF9DAA8B.toInt()
    private const val BEZEL = 0xFF2A2E27.toInt()
    private const val INK = 0xFF1C2219.toInt()

    override val label = R.string.panel_skin_pager

    override fun fill(colors: PanelColors) = LCD
    override fun onFill(colors: PanelColors) = INK

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(8f), r.height() / 3f)
        pen.rect(r, BEZEL, corner)
        val gap = pen.dp(2.6f)
        val glass = RectF(r).apply { inset(gap, gap) }
        pen.rect(glass, LCD, (corner - gap).coerceAtLeast(pen.dp(2f)))
        pen.line(glass.left + pen.dp(3f), glass.top + pen.dp(1.4f), glass.right - pen.dp(3f),
                glass.top + pen.dp(1.4f), black(.12f), pen.dp(1f))
        if (!quiet) {
            val x = glass.right - glass.height() * .5f
            val h = glass.height() * .18f
            for (i in 0 until 3) {
                val top = glass.centerY() + h * 1.5f - (i + 1) * h * 1.2f
                pen.rect(x - pen.dp(1.2f) - i * pen.dp(2.4f), top, x + pen.dp(1.2f) - i * pen.dp(2.4f),
                        glass.centerY() + h * 1.5f, faded(INK, .55f))
            }
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .96f
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, BEZEL)
        pen.disc(cx, cy, radius - pen.dp(2.6f), if (on) INK else LCD)
        pen.arc(cx, cy, radius - pen.dp(4.4f), radius - pen.dp(4.4f), 205f, 110f,
                if (on) faded(LCD, .35f) else black(.14f), pen.dp(1.2f))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val cells = 16
        val half = pen.piece(track, cells) * .38f
        for (i in 0 until cells) {
            val t = (i + .5f) / cells
            pen.at(track, t, towardX, towardY) {
                pen.rect(-half - pen.dp(1.4f), -band * .9f, half + pen.dp(1.4f), band * .9f, BEZEL)
                pen.rect(-half, -band * .7f, half, band * .7f, if (t <= level) INK else faded(INK, .12f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        pen.strokePath(if (playing) INK else BEZEL, pen.dp(if (playing) 2.4f else 1.4f),
                pen.inset(outline, box, pen.dp(1.2f)))
    }
}
