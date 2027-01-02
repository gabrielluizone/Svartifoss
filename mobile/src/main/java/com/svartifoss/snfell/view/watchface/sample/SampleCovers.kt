package com.svartifoss.snfell.view.watchface.sample

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import androidx.core.graphics.ColorUtils
import com.svartifoss.snfell.view.watchface.SharedArtworkCache
import java.util.Random
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.sin

/**
 * The covers of the sample songs. They are drawn here, so they cost the APK a few kilobytes, are
 * sharp at any size and belong to nobody else. The first ideas were the covers of the theme
 * drawings (`tools/new-layouts/covers.js`).
 *
 * Every drawing is made on a square of [SIDE] and comes out the same each time.
 */
internal object SampleCovers {
    private const val SIDE = 640f

    /** No larger than this, which is about what a music service sends; a larger view scales it up. */
    const val MAX_PX = 720

    /** Side of a cover that is shown small: in a row of the queue, or on [SampleCoverButton]. */
    private const val SMALL_PX = 192

    private val smallCovers = SharedArtworkCache<SampleSong, Bitmap> { !it.isRecycled }

    /** [song]'s cover for a small place. It is shared, so nobody may recycle it. */
    fun small(song: SampleSong): Bitmap = smallCovers.obtain(song) { draw(song, SMALL_PX) }

    fun draw(song: SampleSong, sizePx: Int): Bitmap {
        val size = sizePx.coerceIn(1, MAX_PX)
        val picture = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.scale(size / SIDE, size / SIDE)
        with(Pen(canvas)) {
            when (song) {
                SampleSong.SUNSET -> sunset()
                SampleSong.SMOKE -> smoke()
                SampleSong.CITRUS -> citrus()
                SampleSong.STAIRS -> stairs()
                SampleSong.PAPER -> paper()
                SampleSong.FERN -> fern()
                SampleSong.CLAY -> clay()
                SampleSong.BLOOM -> bloom()
            }
        }
        return picture
    }

    private class Pen(val canvas: Canvas) {
        private val paint = Paint(Paint.ANTI_ALIAS_FLAG or Paint.DITHER_FLAG)
        private val path = Path()

        fun ink(color: Long): Pen = apply {
            paint.shader = null
            paint.color = color.toInt()
        }

        fun ink(shader: Shader): Pen = apply {
            paint.color = Color.BLACK
            paint.shader = shader
        }

        fun screened(on: Boolean) {
            paint.xfermode = if (on) PorterDuffXfermode(PorterDuff.Mode.SCREEN) else null
        }

        fun everywhere() = canvas.drawRect(0f, 0f, SIDE, SIDE, filled())
        fun box(left: Float, top: Float, right: Float, bottom: Float, corner: Float = 0f) =
                canvas.drawRoundRect(left, top, right, bottom, corner, corner, filled())
        fun disc(x: Float, y: Float, radius: Float) = canvas.drawCircle(x, y, radius, filled())
        fun oval(x: Float, y: Float, rx: Float, ry: Float) =
                canvas.drawOval(x - rx, y - ry, x + rx, y + ry, filled())

        inline fun shape(outline: Path.() -> Unit) {
            path.rewind()
            path.outline()
            canvas.drawPath(path, filled())
        }

        inline fun line(width: Float, outline: Path.() -> Unit) {
            path.rewind()
            path.outline()
            paint.style = Paint.Style.STROKE
            paint.strokeCap = Paint.Cap.ROUND
            paint.strokeJoin = Paint.Join.ROUND
            paint.strokeWidth = width
            canvas.drawPath(path, paint)
        }

        inline fun placed(x: Float, y: Float, degrees: Float = 0f, draw: () -> Unit) {
            canvas.save()
            canvas.translate(x, y)
            canvas.rotate(degrees)
            draw()
            canvas.restore()
        }

        private fun filled(): Paint = paint.apply { style = Paint.Style.FILL }
    }

    private fun down(top: Float, bottom: Float, vararg colors: Long) =
            LinearGradient(0f, top, 0f, bottom, colors.ints(), null, Shader.TileMode.CLAMP)

    private fun across(left: Float, right: Float, vararg colors: Long, stops: FloatArray? = null) =
            LinearGradient(left, 0f, right, 0f, colors.ints(), stops, Shader.TileMode.CLAMP)

    private fun glow(x: Float, y: Float, radius: Float, vararg colors: Long) =
            RadialGradient(x, y, radius, colors.ints(), null, Shader.TileMode.CLAMP)

    private fun LongArray.ints() = IntArray(size) { this[it].toInt() }

    private fun Long.faded(alpha: Float): Long =
            (this and 0xFFFFFF) or ((alpha * 255f).toLong().coerceIn(0, 255) shl 24)

    private fun hsl(hue: Float, saturation: Float, lightness: Float): Long =
            ColorUtils.HSLToColor(floatArrayOf(hue, saturation, lightness)).toLong() and 0xFFFFFFFF

    /** Dusk over the water, with a boat against the sun. */
    private fun Pen.sunset() {
        ink(down(0f, 420f, 0xFF1D0F4A, 0xFF5A1F72, 0xFFC2336B, 0xFFFF8A4F, 0xFFFFC983)).everywhere()
        val stars = Random(21)
        repeat(46) {
            val y = stars.nextFloat() * 170f
            ink(0xFFFFECD6.faded(.75f * (1f - y / 190f)))
                    .disc(stars.nextFloat() * SIDE, y, 1f + stars.nextFloat() * 1.5f)
        }
        ink(glow(320f, 344f, 320f, 0x9EFFD68C, 0x33FFAA5A, 0x00FF9650)).disc(320f, 344f, 320f)
        ink(down(220f, 420f, 0xFFFFF6D6, 0xFFFFD27A, 0xFFFF9A55)).disc(320f, 344f, 124f)
        ink(0xFF8D2C66).shape {
            moveTo(0f, 352f)
            cubicTo(60f, 330f, 92f, 300f, 140f, 322f)
            cubicTo(180f, 340f, 214f, 372f, 262f, 400f)
            lineTo(0f, 400f)
        }
        ink(0xFF6A2160).shape {
            moveTo(SIDE, 318f)
            cubicTo(590f, 300f, 548f, 306f, 512f, 338f)
            cubicTo(470f, 372f, 430f, 386f, 392f, 400f)
            lineTo(SIDE, 400f)
        }
        ink(down(400f, SIDE, 0xFF8F2A5E, 0xFF4A1550, 0xFF170A2C)).box(0f, 400f, SIDE, SIDE)
        val ripples = Random(5)
        for (i in 0 until 15) {
            val far = i / 14f
            val y = 408f + far * far * 190f + i * 2f
            val width = 236f * (1f - far * .72f) * (.72f + .28f * ripples.nextFloat())
            val left = 320f - width / 2f + (ripples.nextFloat() - .5f) * 40f * (1f + far)
            ink(ColorUtils.blendARGB(0xFFFFCE82.toInt(), 0xFFFF886E.toInt(), far).toLong().faded(.92f - .68f * far))
                    .box(left, y, left + width, y + 5f + far * 4f, 5f)
        }
        ink(0xFF1B0B30)
        shape {
            moveTo(420f, 432f)
            lineTo(512f, 432f)
            quadTo(504f, 452f, 486f, 452f)
            lineTo(440f, 452f)
            quadTo(426f, 450f, 420f, 432f)
        }
        shape {
            moveTo(463f, 340f)
            lineTo(463f, 426f)
            lineTo(508f, 426f)
            quadTo(496f, 372f, 463f, 340f)
        }
        shape {
            moveTo(457f, 356f)
            lineTo(457f, 426f)
            lineTo(426f, 426f)
            quadTo(446f, 396f, 457f, 356f)
        }
    }

    /** Two ribbons of white smoke on black: the one with no colour at all. */
    private fun Pen.smoke() {
        ink(glow(330f, 330f, 470f, 0xFF171717, 0xFF0B0B0B, 0xFF030303)).everywhere()
        fun ribbon(threads: Int, strength: Float, x: (down: Float, thread: Float) -> Float) {
            for (i in 0 until threads) {
                val thread = i / (threads - 1f)
                val middle = 1f - abs(thread - .5f) * 2f
                ink(0xFFFFFFFF.faded(strength * (.07f + .68f * middle.pow(3)))).line(2f) {
                    for (step in 0..54) {
                        val y = step * 12f - 4f
                        if (step == 0) moveTo(x(y / SIDE, thread), y) else lineTo(x(y / SIDE, thread), y)
                    }
                }
            }
        }
        ribbon(46, .5f) { down, thread ->
            250f + sin(down * 5.2f + 2.4f + thread * 1.5f) * 190f * (1.06f - down) +
                    (thread - .5f) * 150f * sin(down * PI.toFloat() + .7f)
        }
        ribbon(76, 1f) { down, thread ->
            330f + sin(down * 7f + thread * 2.2f) * 172f * (.25f + .8f * down) +
                    (thread - .5f) * 230f * sin(down * PI.toFloat() + .4f)
        }
    }

    /** Half an orange on printed dots, as loud as a cover gets. */
    private fun Pen.citrus() {
        ink(LinearGradient(0f, 0f, SIDE, SIDE, 0xFFFFE81A.toInt(), 0xFFFFD400.toInt(), Shader.TileMode.CLAMP))
                .everywhere()
        ink(0xFF151208)
        for (row in -1..17) for (column in -1..17) {
            val x = column * 38f + if (row % 2 == 0) 0f else 19f
            val y = row * 38f
            val radius = 15.5f * (1f - (x + y) / 980f)
            if (radius > 1f) disc(x, y, radius)
        }
        val x = 346f
        val y = 352f
        ink(0x0B965400)
        for (i in 8 downTo 1) disc(x + 10f, y + 14f, 214f + i * 5f)
        ink(glow(x - 70f, y - 80f, 320f, 0xFFFFB52E, 0xFFFF8A00, 0xFFE85F00)).disc(x, y, 216f)
        ink(0xFFFFF6D8).disc(x, y, 190f)
        val segment = down(-20f, -178f, 0xFFFFC23A, 0xFFFF9D14, 0xFFFF8200)
        for (i in 0 until 10) placed(x, y, i * 36f + 7f) {
            ink(segment).shape {
                moveTo(0f, -16f)
                lineTo(44f, -142f)
                quadTo(48f, -166f, 26f, -171f)
                quadTo(0f, -177f, -26f, -171f)
                quadTo(-48f, -166f, -44f, -142f)
            }
            ink(0x8CFFECAA)
            line(3f) {
                moveTo(-12f, -92f)
                lineTo(-15f, -124f)
                moveTo(7f, -66f)
                lineTo(9f, -98f)
                moveTo(16f, -120f)
                lineTo(20f, -148f)
                moveTo(-3f, -128f)
                lineTo(-4f, -154f)
            }
        }
        ink(0xFFFFF6D8).disc(x, y, 13f)
    }

    /** Steps up to a lit door, in one blue. */
    private fun Pen.stairs() {
        ink(down(0f, SIDE, 0xFF0A1763, 0xFF1638C8, 0xFF0B1F86)).everywhere()
        val x = 320f
        val landing = 268f
        ink(glow(x, 190f, 330f, 0xBFBED6FF, 0x476E96FF, 0x003C64FF)).disc(x, 190f, 330f)
        fun door(half: Float) = shape {
            moveTo(x - half, landing)
            lineTo(x - half, 148f)
            arcTo(RectF(x - half, 148f - half, x + half, 148f + half), 180f, 180f)
            lineTo(x + half, landing)
        }
        ink(0xFF0C1F95)
        door(86f)
        ink(0xFF9DB8FF)
        door(70f)
        ink(down(90f, landing, 0xFFFFFFFF, 0xFFE9F0FF))
        door(58f)
        var y = landing
        var half = 96f
        for (i in 0 until 10) {
            val near = i / 9f
            val tread = 9f + near * 21f
            val rise = 14f + near * 26f
            val wider = half + 12f + near * 32f
            ink(across(x - wider, x + wider, 0xFF5D83FF, 0xFFF2F6FF, 0xFF5D83FF)).shape {
                moveTo(x - half, y)
                lineTo(x + half, y)
                lineTo(x + wider, y + tread)
                lineTo(x - wider, y + tread)
            }
            ink(across(x - wider, x + wider, 0xFF0A1A80, 0xFF3C63F2, 0xFF0A1A80))
                    .box(x - wider, y + tread, x + wider, y + tread + rise + 1f)
            y += tread + rise
            half = wider
        }
    }

    /** Hills cut out of paper under a pale sun: light all over, and calm. */
    private fun Pen.paper() {
        ink(down(0f, SIDE, 0xFFFBF5EC, 0xFFF4E7EC)).everywhere()
        ink(glow(330f, 226f, 178f, 0xD9FFECBE, 0x59FFECC8, 0x00FFF0D6)).disc(330f, 226f, 178f)
        ink(down(130f, 322f, 0xFFFFFDF6, 0xFFFDE7BA)).disc(330f, 226f, 96f)
        val sheets = longArrayOf(0xFFECDCEE, 0xFFDCCBE8, 0xFFC8B6DE, 0xFFB2A5D4, 0xFF988FC6)
        val ridge = Path()
        fun sheet(index: Int) {
            fun hill(lift: Float) = shape {
                addPath(ridge, 0f, -lift)
            }
            ridge.rewind()
            ridge.moveTo(-20f, SIDE + 40f)
            for (step in 0..34) {
                val x = step * 20f - 20f
                ridge.lineTo(x, 330f + index * 64f +
                        (38f - index * 3f) * sin(x / (104f - index * 6f) + index * 2.1f))
            }
            ridge.lineTo(SIDE + 20f, SIDE + 40f)
            ridge.close()
            // The sheet's own shadow on the one behind it.
            ink(0x07604680)
            for (i in 6 downTo 1) hill(i * 2.5f)
            ink(sheets[index])
            hill(0f)
        }
        fun sprig(x: Float, y: Float, height: Float, lean: Float, color: Long) = placed(x, y, lean) {
            ink(color).line(4f) {
                moveTo(0f, 0f)
                lineTo(0f, -height)
            }
            for (i in 1..6) for (side in intArrayOf(-1, 1)) {
                val leaf = 34f - i * 2.6f
                placed(0f, -height * (i / 6.4f), side * 52f) {
                    shape {
                        moveTo(0f, 0f)
                        quadTo(-leaf * .34f, -leaf * .55f, 0f, -leaf)
                        quadTo(leaf * .34f, -leaf * .55f, 0f, 0f)
                    }
                }
            }
        }
        for (index in 0..3) sheet(index)
        sprig(104f, 640f, 262f, -6f, 0xFF8A80C0)
        sprig(172f, 640f, 196f, 8f, 0xFF7A70B4)
        sprig(516f, 660f, 290f, 4f, 0xFF8479BB)
        sprig(576f, 660f, 214f, 12.5f, 0xFF7368AE)
        sheet(4)
    }

    /** Ferns in the dark, leaf over leaf: the one with the most detail. */
    private fun Pen.fern() {
        ink(glow(330f, 250f, 520f, 0xFF0F5A4A, 0xFF073029, 0xFF021412)).everywhere()
        fun frond(x: Float, y: Float, length: Float, turn: Float, bend: Float, hue: Float, light: Float,
                  reach: Float) = placed(x, y, turn) {
            val leaves = 20
            ink(hsl(hue, .55f, light * .8f)).line(5f) {
                moveTo(0f, 0f)
                for (i in 1..leaves) {
                    val along = i / leaves.toFloat()
                    lineTo(bend * along * along, -length * along)
                }
            }
            for (i in 2..leaves) {
                val along = i / leaves.toFloat()
                val leaf = reach * sin(PI.toFloat() * min(1f, .16f + along * .84f)) + 8f
                val lean = Math.toDegrees(atan2(2.0 * bend * along, length.toDouble())).toFloat()
                ink(down(0f, -leaf, hsl(hue, .64f, light * .72f),
                        hsl(hue + 8f, .70f, light * (1.02f + .22f * along))))
                for (side in intArrayOf(-1, 1)) {
                    placed(bend * along * along, -length * along, lean + side * (67.6f - along * 28.6f)) {
                        shape {
                            moveTo(0f, 0f)
                            cubicTo(-leaf * .22f, -leaf * .3f, -leaf * .16f, -leaf * .8f, 0f, -leaf)
                            cubicTo(leaf * .16f, -leaf * .8f, leaf * .22f, -leaf * .3f, 0f, 0f)
                        }
                    }
                }
            }
        }
        frond(70f, 700f, 640f, 6f, -70f, 170f, .15f, 112f)
        frond(580f, 700f, 660f, -6f, 70f, 168f, .15f, 112f)
        frond(325f, 720f, 700f, 0f, 24f, 166f, .18f, 118f)
        frond(-30f, 690f, 600f, 22f, 150f, 162f, .25f, 104f)
        frond(672f, 690f, 600f, -23f, -150f, 160f, .25f, 104f)
        frond(215f, 710f, 520f, -11.5f, -130f, 154f, .36f, 92f)
        frond(440f, 710f, 540f, 11.5f, 140f, 158f, .38f, 92f)
        frond(-50f, 600f, 400f, 35.5f, 150f, 150f, .50f, 74f)
        frond(690f, 560f, 420f, -34f, -160f, 152f, .48f, 76f)
        frond(330f, 720f, 330f, 2f, 40f, 148f, .56f, 72f)
    }

    /** Pots on a table in the afternoon: every warm colour there is. */
    private fun Pen.clay() {
        ink(LinearGradient(0f, 0f, SIDE, SIDE * .8f, longArrayOf(0xFFE2894F, 0xFFC4572C, 0xFF8F3519).ints(),
                null, Shader.TileMode.CLAMP)).everywhere()
        fun niche(half: Float) = shape {
            moveTo(260f - half, SIDE)
            lineTo(260f - half, 330f)
            arcTo(RectF(260f - half, 330f - half, 260f + half, 330f + half), 180f, 180f)
            lineTo(260f + half, SIDE)
        }
        ink(0x4DFFD69E)
        niche(190f)
        ink(0x57FFE2B2)
        niche(148f)
        ink(down(480f, SIDE, 0xFF6D2513, 0xFF3D120B)).box(0f, 482f, SIDE, SIDE)
        ink(0xFF8C3419).box(0f, 474f, SIDE, 486f)
        fun shadow(x: Float, y: Float, width: Float) {
            ink(0x171E0602)
            for (i in 6 downTo 1) oval(x + width * .28f, y, width * .62f + i * 7f, 8f + i * 2f)
        }
        fun lit(left: Float, right: Float, light: Long, body: Long, shade: Long) =
                ink(across(left, right, light, body, shade, stops = floatArrayOf(0f, .38f, 1f)))

        shadow(232f, 520f, 130f)
        lit(166f, 298f, 0xFFF6C592, 0xFFD9713C, 0xFF6E210F).shape {
            moveTo(214f, 196f)
            lineTo(250f, 196f)
            lineTo(246f, 292f)
            cubicTo(250f, 340f, 298f, 352f, 298f, 420f)
            lineTo(292f, 512f)
            quadTo(232f, 528f, 172f, 512f)
            lineTo(166f, 420f)
            cubicTo(166f, 352f, 214f, 340f, 218f, 292f)
        }
        ink(0xFF5A1A0C).oval(232f, 196f, 18f, 5f)

        shadow(404f, 540f, 190f)
        lit(306f, 506f, 0xFFFFE3B8, 0xFFEDA35F, 0xFF8A2F14).shape {
            moveTo(366f, 318f)
            lineTo(446f, 318f)
            cubicTo(446f, 352f, 506f, 366f, 506f, 440f)
            cubicTo(506f, 506f, 458f, 536f, 406f, 536f)
            cubicTo(354f, 536f, 306f, 506f, 306f, 440f)
            cubicTo(306f, 366f, 366f, 352f, 366f, 318f)
        }
        ink(0xFF6B2110).oval(406f, 318f, 40f, 9f)
        ink(0xBF7A2610).line(7f) {
            moveTo(310f, 436f)
            for (x in 314..502 step 4) lineTo(x.toFloat(), 436f + 11f * sin((x - 310) / 9.4f))
        }

        shadow(160f, 566f, 150f)
        lit(72f, 252f, 0xFFFFF0D4, 0xFFF0B98A, 0xFFA4482A).shape {
            moveTo(72f, 498f)
            lineTo(252f, 498f)
            cubicTo(248f, 544f, 206f, 566f, 162f, 566f)
            cubicTo(118f, 566f, 76f, 544f, 72f, 498f)
        }
        ink(0xFF9C4527).oval(162f, 498f, 90f, 13f)
        ink(glow(534f, 520f, 56f, 0xFFFFB15E, 0xFFE2552A, 0xFF7F1C10)).disc(548f, 536f, 36f)
    }

    /** A flower made of light, violet to pink. */
    private fun Pen.bloom() {
        ink(glow(320f, 330f, 470f, 0xFF4A12A8, 0xFF260A6B, 0xFF0E0433)).everywhere()
        screened(true)
        fun petals(count: Int, length: Float, half: Float, turn: Float, inner: Long, outer: Long, strength: Float) {
            // The colours carry the strength, because a shader ignores the paint's own colour.
            val light = down(0f, -length, inner.faded(strength), outer.faded(strength),
                    0xFF14003C.faded(strength))
            for (i in 0 until count) placed(320f, 330f, turn + i * 360f / count) {
                ink(light).shape {
                    moveTo(0f, 0f)
                    cubicTo(-half, -length * .32f, -half * .8f, -length * .74f, 0f, -length)
                    cubicTo(half * .8f, -length * .74f, half, -length * .32f, 0f, 0f)
                }
            }
        }
        petals(12, 300f, 104f, 0f, 0xFF2A0A9C, 0xFF3D5BFF, .62f)
        petals(12, 238f, 84f, 15f, 0xFF8A12C8, 0xFFE02FC0, .6f)
        petals(12, 168f, 62f, 0f, 0xFFFF3D9A, 0xFFFF8AD4, .5f)
        petals(8, 96f, 38f, 15f, 0xFFFFE0A8, 0xFFFFB4C8, .55f)
        screened(false)
    }
}
