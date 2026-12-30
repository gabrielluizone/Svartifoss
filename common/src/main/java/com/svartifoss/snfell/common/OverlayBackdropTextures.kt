package com.svartifoss.snfell.common

import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.SweepGradient
import androidx.core.graphics.ColorUtils
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

/**
 * Seven [OverlayBackdrop] treatments that are a texture rather than a wash: a halftone, pinstripes,
 * a honeycomb, a checkerboard, an equalizer, a sunburst and the grooves of a record.
 *
 * Like [OverlayBackdropPatterns], each is drawn here once with plain [Canvas] calls, and the
 * watch's `OverlayBackdropDrawables` and the phone's `WatchPreviewView` both call [draw], so the
 * picture on the phone is the one on the wrist. Each draws its own base fill, keeps to dark album
 * tones so the panel's controls read on it, and depends on nothing but the colours it is given -
 * no clock and no random source - so it is the same every time it is drawn.
 */
object OverlayBackdropTextures {

    /** The backdrops [draw] paints whole, base fill included. */
    val ALL: Set<OverlayBackdrop> = setOf(
            OverlayBackdrop.HALFTONE, OverlayBackdrop.PINSTRIPE, OverlayBackdrop.HONEYCOMB,
            OverlayBackdrop.CHECKER, OverlayBackdrop.EQUALIZER, OverlayBackdrop.SUNBURST,
            OverlayBackdrop.GROOVES, OverlayBackdrop.BRICKS, OverlayBackdrop.STAINED_GLASS,
            OverlayBackdrop.RIPPLES, OverlayBackdrop.SAND, OverlayBackdrop.WAX)

    /** The colour under the middle of the panel, where its text sits. */
    fun centreTone(backdrop: OverlayBackdrop, accent: Int): Int = when (backdrop) {
        OverlayBackdrop.HALFTONE -> tone(accent, .09f)
        OverlayBackdrop.PINSTRIPE -> tone(accent, .10f)
        OverlayBackdrop.HONEYCOMB -> tone(accent, .08f)
        OverlayBackdrop.CHECKER -> tone(accent, .12f)
        OverlayBackdrop.EQUALIZER -> tone(accent, .08f)
        OverlayBackdrop.SUNBURST -> tone(accent, .12f)
        // The label in the middle of the record is what the text is over.
        OverlayBackdrop.GROOVES -> tone(accent, .30f)
        OverlayBackdrop.BRICKS -> tone(accent, .12f)
        OverlayBackdrop.STAINED_GLASS -> tone(accent, .24f)
        OverlayBackdrop.RIPPLES -> tone(accent, .10f)
        OverlayBackdrop.SAND -> tone(accent, .14f)
        OverlayBackdrop.WAX -> tone(accent, .14f)
        else -> Color.BLACK
    }

    /** Paints [backdrop] over [bounds]. Does nothing for a backdrop outside [ALL]. */
    fun draw(
            backdrop: OverlayBackdrop,
            canvas: Canvas,
            bounds: RectF,
            density: Float,
            accent: Int,
            secondary: Int,
            tertiary: Int
    ) {
        when (backdrop) {
            OverlayBackdrop.HALFTONE -> halftone(canvas, bounds, density, accent, secondary)
            OverlayBackdrop.PINSTRIPE -> pinstripe(canvas, bounds, density, accent, tertiary)
            OverlayBackdrop.HONEYCOMB -> honeycomb(canvas, bounds, density, accent, secondary)
            OverlayBackdrop.CHECKER -> checker(canvas, bounds, density, accent)
            OverlayBackdrop.EQUALIZER -> equalizer(canvas, bounds, density, accent, secondary)
            OverlayBackdrop.SUNBURST -> sunburst(canvas, bounds, accent, tertiary)
            OverlayBackdrop.GROOVES -> grooves(canvas, bounds, density, accent)
            OverlayBackdrop.BRICKS -> bricks(canvas, bounds, density, accent)
            OverlayBackdrop.STAINED_GLASS -> stainedGlass(canvas, bounds, density, accent, secondary, tertiary)
            OverlayBackdrop.RIPPLES -> ripples(canvas, bounds, density, accent, secondary)
            OverlayBackdrop.SAND -> sand(canvas, bounds, density, accent, secondary)
            OverlayBackdrop.WAX -> wax(canvas, bounds, accent, secondary, tertiary)
            else -> Unit
        }
    }

    /** Dots on a hex grid that grow from the top left to the bottom right, as in a print. */
    private fun halftone(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int) {
        fill(canvas, b, tone(accent, .09f))
        val pitch = 9f * density
        val dot = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(tone(secondary, .60f), 0x52)
        }
        val span = b.width() + b.height()
        var row = 0
        var y = b.top
        while (y <= b.bottom + pitch) {
            var x = b.left + if (row % 2 == 0) 0f else pitch / 2f
            while (x <= b.right + pitch) {
                val t = ((x - b.left) + (y - b.top)) / span
                canvas.drawCircle(x, y, (.3f + 3.1f * t.coerceIn(0f, 1f)) * density, dot)
                x += pitch
            }
            y += pitch * .87f
            row++
        }
    }

    /** Fine diagonal stripes, every fourth one brighter, like a tailored cloth. */
    private fun pinstripe(canvas: Canvas, b: RectF, density: Float, accent: Int, tertiary: Int) {
        fill(canvas, b, tone(accent, .10f))
        val ink = tone(tertiary, .55f)
        val fine = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
            color = ColorUtils.setAlphaComponent(ink, 0x3A)
        }
        val bold = Paint(fine).apply {
            strokeWidth = 1.5f * density
            color = ColorUtils.setAlphaComponent(ink, 0x6E)
        }
        val step = 7f * density
        var i = 0
        var x = b.left
        while (x <= b.right + b.height()) {
            canvas.drawLine(x, b.top, x - b.height(), b.bottom, if (i % 4 == 0) bold else fine)
            x += step
            i++
        }
    }

    /** Outlined hexagons whose lines fade toward the rim. */
    private fun honeycomb(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int) {
        fill(canvas, b, tone(accent, .08f))
        val size = 12f * density
        val ink = tone(secondary, .55f)
        val line = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = .9f * density
        }
        val path = Path()
        val cx = b.centerX()
        val cy = b.centerY()
        val reach = hypot(b.width(), b.height()) / 2f
        val dx = size * 1.5f
        val dy = size * SQRT3
        var column = 0
        var x = b.left - size
        while (x <= b.right + size) {
            var y = b.top - dy + if (column % 2 == 0) 0f else dy / 2f
            while (y <= b.bottom + dy) {
                val near = 1f - (hypot(x - cx, y - cy) / reach).coerceIn(0f, 1f)
                line.color = ColorUtils.setAlphaComponent(ink, (0x16 + 0x50 * near).toInt())
                path.rewind()
                for (corner in 0 until 6) {
                    val a = PI / 3 * corner
                    val px = x + (size * cos(a)).toFloat()
                    val py = y + (size * sin(a)).toFloat()
                    if (corner == 0) path.moveTo(px, py) else path.lineTo(px, py)
                }
                path.close()
                canvas.drawPath(path, line)
                y += dy
            }
            x += dx
            column++
        }
    }

    /** A quiet checkerboard of two dark album tones, darker toward the rim. */
    private fun checker(canvas: Canvas, b: RectF, density: Float, accent: Int) {
        fill(canvas, b, tone(accent, .10f))
        val cell = 14f * density
        val square = Paint().apply { color = tone(accent, .15f) }
        var row = 0
        var y = b.top
        while (y < b.bottom) {
            var column = row % 2
            var x = b.left + column * cell
            while (x < b.right) {
                canvas.drawRect(x, y, min(x + cell, b.right), min(y + cell, b.bottom), square)
                x += cell * 2
                column += 2
            }
            y += cell
            row++
        }
        vignette(canvas, b, 0xA0)
    }

    /** The bars of a level meter along the foot, their heights read from the album colour. */
    private fun equalizer(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int) {
        fill(canvas, b, tone(accent, .08f))
        val bar = 5f * density
        val gap = 4f * density
        val count = ((b.width() + gap) / (bar + gap)).toInt().coerceAtLeast(1)
        val start = b.left + (b.width() - (count * bar + (count - 1) * gap)) / 2f
        val seed = (hue(accent) / 360f) * PI.toFloat() * 2f
        val body = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(tone(secondary, .52f), 0x5A)
        }
        val cap = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = ColorUtils.setAlphaComponent(tone(secondary, .70f), 0x96)
        }
        val corner = 1.5f * density
        for (i in 0 until count) {
            val wave = abs(sin(i * .9f + seed)) * (.6f + .4f * abs(sin(i * .37f + seed * 2f)))
            val height = b.height() * (.10f + .30f * wave)
            val left = start + i * (bar + gap)
            val top = b.bottom - height
            canvas.drawRoundRect(left, top, left + bar, b.bottom + corner, corner, corner, body)
            canvas.drawRoundRect(left, top - 4f * density, left + bar, top - 2f * density,
                    corner, corner, cap)
        }
    }

    /** Wedges rising from below the foot, two dark tones taking turns, like an old poster. */
    private fun sunburst(canvas: Canvas, b: RectF, accent: Int, tertiary: Int) {
        fill(canvas, b, tone(accent, .10f))
        val ray = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tone(tertiary, .15f) }
        val cx = b.centerX()
        val cy = b.bottom + b.height() * .15f
        val reach = hypot(b.width(), b.height()) * 1.4f
        val path = Path()
        val wedges = 24
        for (i in 0 until wedges step 2) {
            val a0 = PI * 2 * i / wedges
            val a1 = PI * 2 * (i + 1) / wedges
            path.rewind()
            path.moveTo(cx, cy)
            path.lineTo(cx + (reach * cos(a0)).toFloat(), cy + (reach * sin(a0)).toFloat())
            path.lineTo(cx + (reach * cos(a1)).toFloat(), cy + (reach * sin(a1)).toFloat())
            path.close()
            canvas.drawPath(path, ray)
        }
        vignette(canvas, b, 0x70)
    }

    /** The fine grooves of a record with its sheen and an album-coloured label in the middle. */
    private fun grooves(canvas: Canvas, b: RectF, density: Float, accent: Int) {
        fill(canvas, b, tone(accent, .05f))
        val cx = b.centerX()
        val cy = b.centerY()
        val radius = hypot(b.width(), b.height()) / 2f
        val label = min(b.width(), b.height()) * .16f
        val groove = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = .7f * density
        }
        var i = 0
        var r = label * 1.25f
        while (r < radius) {
            groove.color = ColorUtils.setAlphaComponent(Color.WHITE, if (i % 3 == 0) 0x18 else 0x0C)
            canvas.drawCircle(cx, cy, r, groove)
            r += 2.2f * density
            i++
        }
        val sheen = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            val light = ColorUtils.setAlphaComponent(Color.WHITE, 0x1E)
            shader = SweepGradient(cx, cy,
                    intArrayOf(Color.TRANSPARENT, light, Color.TRANSPARENT, Color.TRANSPARENT,
                            light, Color.TRANSPARENT, Color.TRANSPARENT),
                    floatArrayOf(.04f, .10f, .17f, .54f, .60f, .67f, 1f))
        }
        canvas.drawCircle(cx, cy, radius, sheen)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = tone(accent, .30f) }
        canvas.drawCircle(cx, cy, label, paint)
        paint.color = ColorUtils.setAlphaComponent(Color.WHITE, 0x22)
        paint.style = Paint.Style.STROKE
        paint.strokeWidth = 1f * density
        canvas.drawCircle(cx, cy, label * .72f, paint)
        paint.style = Paint.Style.FILL
        paint.color = tone(accent, .04f)
        canvas.drawCircle(cx, cy, max(2.5f * density, label * .09f), paint)
    }

    /*
     * The grounds of the layouts chosen on 2026-12-30, offered here so that any panel can have them:
     * Neon Sign's wall, Rose Window's glass, Geysir's water, Hourglass's sand and Lava Lamp's wax.
     */

    /** A wall of dark bricks in courses, each a little lighter or darker than the next. */
    private fun bricks(canvas: Canvas, b: RectF, density: Float, accent: Int) {
        fill(canvas, b, tone(accent, .06f))
        val tall = 9f * density
        val long = 20f * density
        val gap = 1.2f * density
        val brick = Paint(Paint.ANTI_ALIAS_FLAG)
        var row = 0
        var y = b.top
        while (y < b.bottom) {
            var column = 0
            var x = b.left - if (row % 2 == 0) 0f else long / 2f
            while (x < b.right) {
                brick.color = tone(accent, .10f + .03f * scatter(row * 31 + column))
                canvas.drawRect(x + gap / 2f, y + gap / 2f, x + long - gap / 2f, y + tall - gap / 2f, brick)
                x += long
                column++
            }
            y += tall
            row++
        }
        vignette(canvas, b, 0x60)
    }

    /** Diamond panes of the three album colours, set in black lead. */
    private fun stainedGlass(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int, tertiary: Int) {
        fill(canvas, b, Color.rgb(11, 11, 11))
        val step = 18f * density
        val tones = intArrayOf(accent, secondary, tertiary)
        val pane = Paint(Paint.ANTI_ALIAS_FLAG)
        val lead = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.6f * density
            color = Color.rgb(11, 11, 11)
        }
        val path = Path()
        var row = 0
        var y = b.top - step
        while (y <= b.bottom + step) {
            var column = 0
            var x = b.left - step + if (row % 2 == 0) 0f else step / 2f
            while (x <= b.right + step) {
                path.rewind()
                path.moveTo(x, y - step / 2f)
                path.lineTo(x + step / 2f, y)
                path.lineTo(x, y + step / 2f)
                path.lineTo(x - step / 2f, y)
                path.close()
                pane.color = tone(tones[(row + column) % 3], .20f + .08f * scatter(row * 17 + column * 5))
                canvas.drawPath(path, pane)
                canvas.drawPath(path, lead)
                x += step
                column++
            }
            y += step / 2f
            row++
        }
        vignette(canvas, b, 0x70)
    }

    /** Rings spreading from the middle, as on still water where something has fallen in. */
    private fun ripples(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int) {
        fill(canvas, b, tone(accent, .10f))
        val ring = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1f * density
        }
        val ink = tone(secondary, .62f)
        val reach = hypot(b.width(), b.height()) / 2f
        var radius = 6f * density
        while (radius < reach) {
            val near = 1f - radius / reach
            ring.color = ColorUtils.setAlphaComponent(ink, (0x12 + 0x48 * near).toInt())
            canvas.drawCircle(b.centerX(), b.centerY(), radius, ring)
            radius += 9f * density * (1f + .25f * (1f - near))
        }
    }

    /** Fine grains of light and dark, with the soft lines of dunes across them. */
    private fun sand(canvas: Canvas, b: RectF, density: Float, accent: Int, secondary: Int) {
        fill(canvas, b, tone(accent, .14f))
        val dune = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            style = Paint.Style.STROKE
            strokeWidth = 1.2f * density
            color = ColorUtils.setAlphaComponent(tone(secondary, .55f), 0x30)
        }
        val path = Path()
        for (line in 0 until 5) {
            path.rewind()
            val base = b.top + b.height() * (line + .5f) / 5f
            var x = b.left
            while (x <= b.right) {
                val y = base + sin((x - b.left) / (26f * density) + line * 1.7f) * 5f * density
                if (x == b.left) path.moveTo(x, y) else path.lineTo(x, y)
                x += 3f * density
            }
            canvas.drawPath(path, dune)
        }
        val grain = Paint(Paint.ANTI_ALIAS_FLAG)
        val step = 3.2f * density
        var row = 0
        var y = b.top
        while (y < b.bottom) {
            var column = 0
            var x = b.left + if (row % 2 == 0) 0f else step / 2f
            while (x < b.right) {
                val pick = scatter(row * 131 + column)
                if (pick < .18f || pick > .82f) {
                    grain.color = if (pick > .5f) ColorUtils.setAlphaComponent(Color.WHITE, 0x22)
                            else ColorUtils.setAlphaComponent(Color.BLACK, 0x30)
                    canvas.drawCircle(x, y, .55f * density, grain)
                }
                x += step
                column++
            }
            y += step
            row++
        }
    }

    /** Soft drops of wax in the album colour, rising through a dark liquid. */
    private fun wax(canvas: Canvas, b: RectF, accent: Int, secondary: Int, tertiary: Int) {
        fill(canvas, b, tone(secondary, .08f))
        val blob = Paint(Paint.ANTI_ALIAS_FLAG)
        val size = min(b.width(), b.height())
        val drops = floatArrayOf(.18f, .78f, .26f, .62f, .30f, .20f, .82f, .70f, .22f, .48f, .52f, .16f, .9f, .34f, .12f)
        for (index in 0 until drops.size / 3) {
            val cx = b.left + b.width() * drops[index * 3]
            val cy = b.top + b.height() * drops[index * 3 + 1]
            val radius = size * drops[index * 3 + 2]
            val color = tone(if (index % 2 == 0) accent else tertiary, .34f)
            blob.shader = RadialGradient(cx, cy, radius,
                    intArrayOf(color, ColorUtils.setAlphaComponent(color, 0xB0), Color.TRANSPARENT),
                    floatArrayOf(0f, .7f, 1f), Shader.TileMode.CLAMP)
            canvas.drawCircle(cx, cy, radius, blob)
        }
        vignette(canvas, b, 0x50)
    }

    /** The same scatter for the same [seed], from 0 to 1, so a texture is the same every time. */
    private fun scatter(seed: Int): Float {
        var h = seed * -0x61c88647
        h = h xor (h ushr 15)
        h *= 0x2c1b3c6d
        h = h xor (h ushr 12)
        return (h ushr 8) / 16_777_216f
    }

    private fun fill(canvas: Canvas, b: RectF, color: Int) {
        canvas.drawRect(b, Paint().apply { this.color = color })
    }

    /** Darkens the rim so a pattern settles toward the bezel. */
    private fun vignette(canvas: Canvas, b: RectF, alpha: Int) {
        val radius = hypot(b.width(), b.height()) / 2f
        canvas.drawRect(b, Paint().apply {
            shader = RadialGradient(b.centerX(), b.centerY(), radius,
                    intArrayOf(Color.TRANSPARENT, Color.TRANSPARENT,
                            ColorUtils.setAlphaComponent(Color.BLACK, alpha)),
                    floatArrayOf(0f, .55f, 1f), Shader.TileMode.CLAMP)
        })
    }

    private fun tone(color: Int, lightness: Float): Int =
            PaletteTransforms.tonalSurface(color, lightness)

    private fun hue(color: Int): Float {
        val hsl = FloatArray(3)
        ColorUtils.colorToHSL(color, hsl)
        return hsl[0]
    }

    private const val SQRT3 = 1.7320508f
}
