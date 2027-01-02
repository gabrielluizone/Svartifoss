package com.svartifoss.snfell.common.panel

import android.graphics.Path
import android.graphics.RectF
import com.svartifoss.snfell.common.MeterTrack
import com.svartifoss.snfell.common.R
import kotlin.math.max
import kotlin.math.min

/*
 * The panels of the six layouts that came back from the archive: Vinyl, Halo, Aurora, Eclipse,
 * Spectrum and Depth. Like all the others they are offered in every volume, seek, quick panel, Up
 * Next and queue picker. Two volume styles are older than them and already called Aurora and
 * Spectrum, so the panels of those two layouts have keys and names of their own.
 */

/** Black lacquer with grooves. A button is a small record, and one that is on is pressed in colour. */
object VinylSkin : PanelSkin("vinyl") {
    private const val LACQUER = 0xFF121214.toInt()

    override fun fill(colors: PanelColors) = mix(LACQUER, colors.accent, .1f)
    override fun onFill(colors: PanelColors) = colors.lit

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        val grooves = if (quiet) 2 else 3
        for (i in 1..grooves) {
            val inset = pen.dp(2.4f * i)
            if (inset >= corner) break
            val groove = RectF(r).apply { inset(inset, inset) }
            pen.frame(groove, white(.07f), pen.dp(.7f), groove.height() / 2f)
        }
        // The light a record throws back, in two wedges.
        pen.clipped(shape) {
            pen.fillShader(pen.linear(r.left, r.top, r.right, r.bottom,
                    intArrayOf(white(0f), white(0f), white(.1f), white(0f),
                    white(0f), white(.06f), white(0f))), shape)
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val record = if (on) onFill(colors) else fill(colors)
        pen.disc(cx, cy, radius, record)
        for (i in 1..3) {
            pen.ring(cx, cy, radius * (1f - .11f * i), if (on) black(.16f) else white(.09f), pen.dp(.7f))
        }
        pen.fillShader(pen.sweep(cx, cy, intArrayOf(white(.18f), white(0f), white(0f), white(.1f), white(.18f),
                white(0f),
                white(0f), white(.1f), white(.18f))), pen.circlePath(cx, cy, radius))
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(fill(colors), band * .8f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        for (groove in -1..1) {
            val inward = groove * band * .22f
            pen.strokePath(white(.1f), pen.dp(.8f), pen.trackLine(track, 0f, 1f, towardX, towardY, inward))
            // The sound is a wave in the groove.
            if (level > .005f) pen.strokePath(if (groove == 0) colors.lit else faded(colors.lit, .5f), pen.dp(1.2f),
                    pen.trackLine(track, 0f, level, towardX, towardY, inward, amplitude = band * .06f,
                            wavelength = pen.dp(6f + 2f * groove)))
        }
        if (level > .005f) pen.at(track, level, towardX, towardY) {
            val half = band * .2f
            pen.rect(-half, -band * .5f, half, band * .5f, 0xFFE9E6DF.toInt(), half * .6f)
            pen.disc(0f, band * .22f, half * .45f, black(.6f))
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        val ring = if (playing) colors.lit else white(.16f)
        pen.strokePath(ring, pen.dp(1f), pen.inset(outline, box, -pen.dp(1.6f)))
        if (playing) pen.strokePath(faded(ring, .45f), pen.dp(.8f), pen.inset(outline, box, -pen.dp(3.2f)))
    }
}

/** A cold sky over snow, and the sun with its ring of light where a button is on. */
object HaloSkin : PanelSkin("halo") {
    private const val SKY = 0xFF16202E.toInt()

    override fun fill(colors: PanelColors) = mix(SKY, colors.accent, .18f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, 0xFFFFF4DC.toInt(), .55f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        val low = mix(fill(colors), colors.litSecond, .2f)
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.bottom, intArrayOf(mix(fill(colors), BLACK, .25f), low)),
                shape)
        if (!quiet) pen.clipped(shape) {
            // The ring comes up over the lower edge, with a sun dog at each side.
            val reach = r.height() * 1.25f
            pen.ring(r.centerX(), r.bottom + reach * .42f, reach, faded(onFill(colors), .2f), pen.dp(1.6f))
        }
        pen.frame(r, faded(onFill(colors), .16f), pen.dp(.9f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        pen.disc(cx, cy, radius, fill(colors))
        if (on) {
            pen.fillShader(pen.radial(cx, cy, radius * .84f, mix(onFill(colors), WHITE, .5f), onFill(colors)),
                    pen.circlePath(cx, cy, radius * .8f))
        }
        val halo = if (on) onFill(colors) else faded(onFill(colors), .42f)
        pen.ring(cx, cy, radius - pen.dp(1f), halo, pen.dp(1f))
        pen.disc(cx - radius + pen.dp(1f), cy, pen.dp(1.7f), halo)
        pen.disc(cx + radius - pen.dp(1f), cy, pen.dp(1.7f), halo)
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(faded(onFill(colors), .16f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level <= .005f) return
        // Red at the inner edge and blue at the outer one, as in the sky, in the cover's colours.
        pen.strokePath(faded(colors.litSecond, .75f), band * .22f,
                pen.trackLine(track, 0f, level, towardX, towardY, band * .2f))
        pen.strokePath(faded(colors.litThird, .6f), band * .2f,
                pen.trackLine(track, 0f, level, towardX, towardY, -band * .18f))
        pen.strokePath(onFill(colors), band * .24f, pen.trackLine(track, 0f, level, towardX, towardY))
        pen.at(track, level, towardX, towardY) {
            pen.fillShader(pen.radial(0f, 0f, band * .75f, faded(WHITE, .7f), faded(onFill(colors), 0f)),
                    pen.circlePath(0f, 0f, band * .75f))
            pen.disc(0f, 0f, band * .3f, WHITE)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        if (!playing) return
        val halo = onFill(colors)
        pen.strokePath(faded(halo, .8f), pen.dp(1f), pen.inset(outline, box, -pen.dp(2.4f)))
        pen.disc(box.left - pen.dp(2.4f), box.centerY(), pen.dp(1.7f), halo)
        pen.disc(box.right + pen.dp(2.4f), box.centerY(), pen.dp(1.7f), halo)
    }
}

/** Curtains of light along the foot of a night sky, in the three colours of the cover. */
object NorthernLightsSkin : PanelSkin("northern_lights") {
    private const val NIGHT = 0xFF0A1018.toInt()

    override val label: Int get() = R.string.panel_skin_northern_lights

    override fun fill(colors: PanelColors) = mix(NIGHT, colors.accent, .12f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, colors.litSecond, .3f)

    /** One fold of the curtain at [x] from 0 to 1: how tall it stands. */
    private fun fold(pen: SkinPen, index: Int) = .45f + .55f * pen.noise(index * 7 + 3)

    private fun hue(colors: PanelColors, x: Float): Int =
            if (x < .5f) mix(colors.lit, colors.litSecond, x * 2f) else mix(colors.litSecond, colors.litThird,
                    x * 2f - 1f)

    private fun curtain(pen: SkinPen, r: RectF, shape: Path, colors: PanelColors, strength: Float) {
        val step = pen.dp(2.2f)
        val folds = max(1, (r.width() / step).toInt())
        pen.clipped(shape) {
            for (i in 0 until folds) {
                val x = r.left + (i + .5f) * r.width() / folds
                val tall = r.height() * .62f * fold(pen, i)
                val color = hue(colors, (i + .5f) / folds)
                pen.fillShader(pen.linear(x, r.bottom - tall, x, r.bottom,
                        intArrayOf(faded(color, 0f), faded(color, strength))),
                        Path().apply { addRect(x - step * .42f, r.bottom - tall, x + step * .42f, r.bottom,
                                Path.Direction.CW) })
            }
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(14f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        curtain(pen, r, shape, colors, if (quiet) .22f else .34f)
        pen.frame(r, white(.08f), pen.dp(.8f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val circle = Path(pen.circlePath(cx, cy, radius))
        if (on) {
            pen.fillShader(pen.linear(cx - radius, cy, cx + radius, cy,
                    intArrayOf(colors.lit, onFill(colors), mix(onFill(colors), colors.litThird, .35f))), circle)
            pen.fillShader(pen.linear(cx, cy - radius, cx, cy + radius, intArrayOf(white(.25f), white(0f))), circle)
        } else {
            pen.fillPath(fill(colors), circle)
            curtain(pen, RectF(cx - radius, cy - radius, cx + radius, cy + radius), circle, colors, .4f)
            pen.ring(cx, cy, radius - pen.dp(.5f), white(.1f), pen.dp(.9f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val rays = max(18, (track.length / pen.dp(4f)).toInt())
        for (i in 0 until rays) {
            val t = (i + .5f) / rays
            val tall = band * (.35f + .65f * fold(pen, i))
            val lit = t <= level
            val color = hue(colors, t)
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, -band * .4f, 0f, -band * .4f + tall, faded(color, if (lit) 1f else .18f),
                        pen.piece(track, rays) * .55f)
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        if (playing) pen.strokeShader(pen.linear(box.left, box.top, box.right, box.bottom,
                intArrayOf(colors.lit, colors.litSecond, colors.litThird)),
                pen.dp(1.6f), pen.inset(outline, box, -pen.dp(1.5f)))
    }
}

/** Black, with light only round the edge of it. A button that is on has the sun out. */
object EclipseSkin : PanelSkin("eclipse") {
    private const val MOON = 0xFF050507.toInt()

    override fun fill(colors: PanelColors) = mix(MOON, colors.accent, .04f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, WHITE, .45f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = r.height() / 2f
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        // The corona is bright at one end and dies away to the other.
        val rim = RectF(r).apply { inset(pen.dp(.9f), pen.dp(.9f)) }
        pen.strokeShader(pen.linear(r.left, r.bottom, r.right, r.top,
                intArrayOf(faded(colors.litSecond, .12f), faded(colors.lit, .3f), onFill(colors))), pen.dp(1.2f),
                pen.roundPath(rim, rim.height() / 2f, Path()))
        if (!quiet) pen.disc(r.right - corner * .62f, r.top + corner * .36f, pen.dp(1.4f), WHITE)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        if (on) {
            pen.fillShader(pen.radial(cx, cy, radius, mix(onFill(colors), WHITE, .35f), onFill(colors)),
                    pen.circlePath(cx, cy, radius))
            pen.ring(cx, cy, radius - pen.dp(.6f), WHITE, pen.dp(1.2f))
        } else {
            pen.disc(cx, cy, radius, fill(colors))
            pen.strokeShader(pen.linear(cx - radius, cy + radius, cx + radius, cy - radius,
                    intArrayOf(faded(colors.litSecond, .15f), faded(colors.lit, .5f), onFill(colors))), pen.dp(1.3f),
                    pen.circlePath(cx, cy, radius - pen.dp(.9f)))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        pen.strokePath(white(.12f), pen.dp(1f), pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level <= .005f) return
        val rays = max(20, (track.length / pen.dp(3.4f)).toInt())
        for (i in 0 until rays) {
            val t = (i + .5f) / rays
            if (t > level) break
            val tall = band * (.2f + .32f * pen.noise(i * 5 + 1))
            pen.at(track, t, towardX, towardY) {
                pen.line(0f, 0f, 0f, tall, faded(mix(colors.lit, colors.litSecond, pen.noise(i)), .5f), pen.dp(1f))
            }
        }
        pen.strokePath(faded(colors.lit, .35f), pen.dp(4f), pen.trackLine(track, 0f, level, towardX, towardY))
        pen.strokePath(onFill(colors), pen.dp(1.8f), pen.trackLine(track, 0f, level, towardX, towardY))
        pen.at(track, level, towardX, towardY) {
            pen.fillShader(pen.radial(0f, 0f, band * .8f, faded(WHITE, .8f), faded(colors.lit, 0f)),
                    pen.circlePath(0f, 0f, band * .8f))
            pen.disc(0f, 0f, band * .24f, WHITE)
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        if (!playing) return
        pen.strokeShader(pen.linear(box.left, box.bottom, box.right, box.top,
                intArrayOf(faded(colors.lit, .2f), onFill(colors))),
                pen.dp(1.4f), pen.inset(outline, box, -pen.dp(1.6f)))
    }
}

/** The smoked front of a hi-fi, and segments that light up in the cover's colours. */
object AnalyzerSkin : PanelSkin("analyzer") {
    private const val GLASS = 0xFF111317.toInt()

    override val label: Int get() = R.string.panel_skin_analyzer
    override val wideControl: Boolean get() = true

    override fun fill(colors: PanelColors) = mix(GLASS, colors.accent, .08f)
    override fun onFill(colors: PanelColors) = colors.lit

    private fun hue(colors: PanelColors, t: Float): Int =
            if (t < .6f) mix(colors.lit, colors.litSecond, t / .6f) else mix(colors.litSecond, colors.litThird,
                    (t - .6f) / .4f)

    /** A few bars of segments standing on [floor] between [left] and [right]. */
    private fun bars(pen: SkinPen, left: Float, right: Float, floor: Float, tall: Float, colors: PanelColors,
            alpha: Float) {
        val wide = pen.dp(3f)
        val gap = pen.dp(1.2f)
        val pitch = pen.dp(2.4f)
        val count = max(1, ((right - left + gap) / (wide + gap)).toInt())
        for (bar in 0 until count) {
            val segments = (1 + pen.noise(bar * 3 + 2) * (tall / pitch - 1f)).toInt()
            for (segment in 0 until segments) {
                val x = left + bar * (wide + gap)
                val y = floor - (segment + 1) * pitch
                pen.rect(x, y, x + wide, y + pen.dp(1.6f), faded(hue(colors, segment * pitch / tall), alpha),
                        pen.dp(.4f))
            }
        }
    }

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val corner = min(pen.dp(6f), r.height() / 2f)
        val shape = pen.roundPath(r, corner, Path())
        pen.fillPath(fill(colors), shape)
        pen.fillShader(pen.linear(r.left, r.top, r.left, r.centerY(), intArrayOf(white(.07f), white(0f))), shape)
        if (!quiet) pen.clipped(shape) {
            val wide = min(pen.dp(15f), r.width() * .16f)
            bars(pen, r.right - wide - pen.dp(6f), r.right - pen.dp(5f), r.bottom - pen.dp(4f), r.height() * .55f,
                    colors, .5f)
        }
        pen.frame(r, white(.1f), pen.dp(.9f), corner)
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val box = body(pen, r, .92f)
        val corner = min(pen.dp(6f), box.height() / 2f)
        pen.rect(box, if (on) onFill(colors) else fill(colors), corner)
        if (on) {
            pen.fillShader(pen.linear(box.left, box.top, box.left, box.bottom, intArrayOf(white(.22f), white(0f))),
                    pen.roundPath(box, corner, Path()))
        } else {
            pen.frame(box, white(.14f), pen.dp(.9f), corner)
        }
        // The lamp of a key: three segments at its foot.
        val piece = pen.dp(3.4f)
        for (i in -1..1) {
            val x = box.centerX() + i * (piece + pen.dp(1.2f))
            pen.rect(x - piece / 2f, box.bottom - pen.dp(4f), x + piece / 2f, box.bottom - pen.dp(2.6f),
                    if (on) faded(onInk(colors), .7f) else faded(colors.lit, .4f), pen.dp(.4f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val segments = max(12, (track.length / pen.dp(5.2f)).toInt())
        val piece = pen.piece(track, segments)
        val cap = (level * segments).toInt().coerceIn(0, segments - 1)
        for (i in 0 until segments) {
            val t = (i + .5f) / segments
            val color = hue(colors, t)
            pen.at(track, t, towardX, towardY) {
                pen.rect(-piece * .36f, -band * .42f, piece * .36f, band * .42f,
                        if (i == cap && level > .005f) mix(color, WHITE, .65f) else faded(color,
                                if (t <= level) 1f else .16f), pen.dp(.8f))
            }
        }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        if (!playing) return
        // Beside the cover, where a meter of one channel stands.
        val pitch = box.height() / 7f
        for (i in 0 until 7) {
            val y = box.bottom - (i + .84f) * pitch
            pen.rect(box.left - pen.dp(4f), y, box.left - pen.dp(1.8f), y + pitch * .68f, hue(colors, i / 6f),
                    pen.dp(.4f))
        }
    }
}

/** Sheets of cut paper, one on the other. A button is cut out, and lit from below where it is on. */
object DepthSkin : PanelSkin("depth") {
    private const val CARD = 0xFF1C1F2A.toInt()

    override fun fill(colors: PanelColors) = mix(CARD, colors.accent, .3f)
    override fun onFill(colors: PanelColors) = mix(colors.lit, 0xFFFFF3DA.toInt(), .3f)

    override fun row(pen: SkinPen, r: RectF, colors: PanelColors, quiet: Boolean) {
        val card = fill(colors)
        // Two sheets show under the top one, each in a lighter tone and a little lower.
        val step = min(pen.dp(1.8f), r.height() * .07f)
        for (sheet in 2 downTo 0) {
            val inset = sheet * step
            val box = RectF(r.left + inset, r.top + inset * .2f, r.right - inset, r.bottom - (2 - sheet) * step)
            val corner = min(pen.dp(12f), box.height() / 2f)
            if (sheet < 2) pen.rect(RectF(box).apply { offset(0f, pen.dp(.9f)) }, black(.4f), corner)
            pen.rect(box, mix(card, mix(colors.lit, colors.litSecond, .5f), sheet * .22f), corner)
        }
        if (!quiet) {
            val top = RectF(r.left, r.top, r.right, r.bottom - 2 * step)
            pen.frame(top, white(.1f), pen.dp(.8f), min(pen.dp(12f), top.height() / 2f))
        }
    }

    override fun button(pen: SkinPen, r: RectF, on: Boolean, colors: PanelColors) {
        val radius = pen.radius(r)
        val cx = r.centerX()
        val cy = r.centerY()
        val card = fill(colors)
        if (on) {
            pen.disc(cx, cy, radius, mix(card, colors.lit, .3f))
            pen.disc(cx, cy, radius * .9f, mix(card, colors.lit, .6f))
            pen.fillShader(pen.radial(cx, cy, radius * .8f, mix(onFill(colors), WHITE, .35f), onFill(colors)),
                    pen.circlePath(cx, cy, radius * .8f))
        } else {
            // A hole: its shadow falls in from above.
            pen.disc(cx, cy, radius, card)
            pen.fillShader(pen.linear(cx, cy - radius, cx, cy + radius,
                    intArrayOf(black(.45f), black(.1f), black(0f))), pen.circlePath(cx, cy, radius * .9f))
            pen.ring(cx, cy, radius * .9f, black(.25f), pen.dp(.8f))
            pen.arc(cx, cy, radius * .93f, radius * .93f, 20f, 140f, white(.22f), pen.dp(.9f))
        }
    }

    override fun meter(pen: SkinPen, track: MeterTrack, level: Float, band: Float,
                       towardX: Float, towardY: Float, colors: PanelColors) {
        val card = fill(colors)
        pen.strokePath(mix(card, WHITE, .1f), band * .95f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        pen.strokePath(mix(card, BLACK, .55f), band * .5f, pen.trackLine(track, 0f, 1f, towardX, towardY))
        if (level <= .005f) return
        pen.strokePath(faded(colors.lit, .35f), band * .5f, pen.trackLine(track, 0f, level, towardX, towardY))
        pen.strokePath(onFill(colors), band * .26f, pen.trackLine(track, 0f, level, towardX, towardY))
        pen.at(track, level, towardX, towardY) { pen.disc(0f, 0f, band * .3f, mix(onFill(colors), WHITE, .6f)) }
    }

    override fun coverFrame(pen: SkinPen, box: RectF, outline: Path, colors: PanelColors, surface: Int,
            playing: Boolean) {
        pen.strokePath(black(.3f), pen.dp(1.6f), pen.inset(outline, box, -pen.dp(.8f)))
        if (playing) pen.strokePath(onFill(colors), pen.dp(1.4f), pen.inset(outline, box, -pen.dp(2.2f)))
    }
}
