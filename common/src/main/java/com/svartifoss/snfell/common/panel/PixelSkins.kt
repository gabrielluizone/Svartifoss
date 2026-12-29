package com.svartifoss.snfell.common.panel

import android.graphics.Path
import android.graphics.Paint
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import kotlin.math.floor
import kotlin.math.min

/** A role-playing game's boxes: stepped pixel corners and a bar of pixel blocks. */
object EightBitSkin : PanelSkin("eight_bit") {
    /** The pixel box is as wide as the panel lays the button out. */
    override val wideControl = true

    private const val NIGHT = 0xFF17153A.toInt()

    override fun fill(colors: PanelColors) = NIGHT
    override fun onFill(colors: PanelColors) = colors.lit

    /** A box with two pixel steps cut from each corner. */
    private fun box(pen: SkinPen, r: RectF, px: Float): Path = pen.path.apply {
        reset()
        moveTo(r.left + px * 2, r.top)
        lineTo(r.right - px * 2, r.top)
        lineTo(r.right - px * 2, r.top + px)
        lineTo(r.right - px, r.top + px)
        lineTo(r.right - px, r.top + px * 2)
        lineTo(r.right, r.top + px * 2)
        lineTo(r.right, r.bottom - px * 2)
        lineTo(r.right - px, r.bottom - px * 2)
        lineTo(r.right - px, r.bottom - px)
        lineTo(r.right - px * 2, r.bottom - px)
        lineTo(r.right - px * 2, r.bottom)
        lineTo(r.left + px * 2, r.bottom)
        lineTo(r.left + px * 2, r.bottom - px)
        lineTo(r.left + px, r.bottom - px)
        lineTo(r.left + px, r.bottom - px * 2)
        lineTo(r.left, r.bottom - px * 2)
        lineTo(r.left, r.top + px * 2)
        lineTo(r.left + px, r.top + px * 2)
        lineTo(r.left + px, r.top + px)
        lineTo(r.left + px * 2, r.top + px)
        close()
    }

    private fun framed(pen: SkinPen, r: RectF, inside: Int, border: Int, under: Int) {
        val px = floor(pen.dp(2.6f)).coerceAtLeast(2f)
        pen.fillPath(border, box(pen, r, px))
        val inner = RectF(r).apply { inset(px, px) }
        pen.fillPath(inside, box(pen, inner, px))
        pen.rect(inner.left + px * 2, inner.bottom - px, inner.right - px * 2, inner.bottom, under)
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) =
            framed(pen, r, NIGHT, WHITE, faded(colors.litSecond, .75f))

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .94f
        val body = body(pen, r, .94f)
        val px = floor(radius / 5f).coerceAtLeast(2f)
        pen.fillPath(WHITE, box(pen, body, px))
        val inner = RectF(body).apply { inset(px * .75f, px * .75f) }
        pen.fillPath(if (on) onFill(colors) else NIGHT, box(pen, inner, px))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val blocks = 14
        val half = min(pen.piece(track, blocks) * .4f, band * .75f)
        val tall = band * .72f
        for (i in 0 until blocks) {
            val t = (i + .5f) / blocks
            val lit = i / blocks.toFloat() < level
            pen.at(track, t, towardX, towardY) {
                pen.rect(-half, -tall, half, tall, if (lit) colors.lit else 0xFF3C3966.toInt())
                if (lit) {
                    pen.rect(-half, -tall, half, -tall + pen.dp(2f), white(.55f))
                    pen.rect(-half, -tall, -half + pen.dp(2f), tall, white(.3f))
                }
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // A border of pixels, its corners stepped.
        val px = (box.width() / 16f).coerceAtLeast(2f)
        val corners = box(pen, box, px)
        corners.addPath(outline)
        corners.fillType = Path.FillType.EVEN_ODD
        pen.fillPath(surface)
        corners.fillType = Path.FillType.WINDING
        val edge = RectF(box).apply { inset(px / 2f, px / 2f) }
        pen.clipped(outline) {
            pen.strokePath(if (playing) colors.lit else white(.82f), px, box(pen, edge, px))
        }
    }
}

/** A split-flap board: hinged cells at the ends of a row, square flaps and a row of them. */
object DeparturesSkin : PanelSkin("departures") {
    /** A split flap is as wide as the panel lays the button out. */
    override val wideControl = true

    private const val BOARD = 0xFF19191D.toInt()
    private const val FLAP = 0xFF2A2A30.toInt()
    private const val SEAM = 0xFF050506.toInt()

    override fun fill(colors: PanelColors) = BOARD
    override fun ink(colors: PanelColors) = 0xFFF0EDE0.toInt()
    override fun onFill(colors: PanelColors) = colors.lit

    private fun flap(pen: SkinPen, r: RectF, color: Int, seam: Float) {
        pen.rect(r, color, pen.dp(2f))
        pen.rect(r.left, r.centerY(), r.right, r.bottom, black(.14f))
        pen.line(r.left, r.centerY(), r.right, r.centerY(), faded(SEAM, seam), pen.dp(1.2f))
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = pen.dp(7f)
        pen.rect(r, BOARD, corner)
        // Cells at the far end only: a seam through the words, or behind the glyph, would cross them.
        val width = min(r.height() * .24f, r.width() * .07f)
        val gap = pen.dp(1.6f)
        for (i in 0 until if (quiet) 0 else 3) {
            val right = r.right - pen.dp(4f) - i * (width + gap)
            flap(pen, RectF(right - width, r.top + pen.dp(4f), right, r.bottom - pen.dp(4f)), FLAP, .75f)
        }
        pen.frame(r, white(.09f), pen.dp(1f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r) * .92f
        val body = body(pen, r, .92f)
        pen.rect(body, if (on) onFill(colors) else FLAP, radius * .3f)
        pen.rect(body.left, body.centerY(), body.right, body.bottom, black(.12f), 0f)
        pen.line(body.left, body.centerY(), body.right, body.centerY(), faded(SEAM, if (on) .25f else .55f), pen.dp(1.2f))
        pen.disc(body.left, body.centerY(), pen.dp(2.4f), SEAM)
        pen.disc(body.right, body.centerY(), pen.dp(2.4f), SEAM)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val cells = 13
        val half = pen.piece(track, cells) * .43f
        for (i in 0 until cells) {
            val t = (i + .5f) / cells
            val lit = i / cells.toFloat() < level
            pen.at(track, t, towardX, towardY) {
                flap(pen, RectF(-half, -band * .85f, half, band * .85f), if (lit) colors.lit else FLAP, .8f)
            }
        }
    }

    override val queueOrnaments = false

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors,
                            surface: Int, playing: Boolean) {
        // The cover on a split flap: the seam across it and the hinges at its ends.
        val y = box.centerY()
        pen.strokePath(FLAP, pen.dp(2f), pen.inset(outline, box, pen.dp(.5f)))
        pen.clipped(outline) { pen.line(box.left, y, box.right, y, black(.82f), pen.dp(1.4f), Paint.Cap.BUTT) }
        val pin = if (playing) colors.lit else 0xFF8A8A92.toInt()
        pen.rect(box.left - pen.dp(1.5f), y - pen.dp(3f), box.left + pen.dp(2f), y + pen.dp(3f), pin, pen.dp(1f))
        pen.rect(box.right - pen.dp(2f), y - pen.dp(3f), box.right + pen.dp(1.5f), y + pen.dp(3f), pin, pen.dp(1f))
    }
}
