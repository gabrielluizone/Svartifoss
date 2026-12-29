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
            OverlayBackdrop.GROOVES)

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
