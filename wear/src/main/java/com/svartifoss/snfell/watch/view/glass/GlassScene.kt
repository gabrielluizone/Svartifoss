package com.svartifoss.snfell.watch.view.glass

import com.svartifoss.snfell.common.CoverShape
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Rect
import com.svartifoss.snfell.common.AlbumArtFilter
import com.svartifoss.snfell.common.ResolvedBackgroundLayer
import com.svartifoss.snfell.common.glass.GlassBehind
import com.svartifoss.snfell.watch.view.PlayerBackgroundDrawable
import com.svartifoss.snfell.watch.view.panel.PlayerBackdropRenderer
import kotlin.math.max
import kotlin.math.roundToInt

/**
 * What the player shows behind its controls: everything that decides how that looks, so that two
 * equal scenes look the same and the picture of one is made only once.
 */
internal sealed interface GlassScene {

    /** The picture itself. It takes a watch tens of milliseconds, so never on the main thread. */
    fun picture(): GlassBehind

    /** One colour, for a layout that paints a ground of its own over the player's background. */
    data class Plain(val color: Int) : GlassScene {
        override fun picture() = GlassBehind.plain(color)
    }

    /** The cover as [PlayerBackdropRenderer] shows it, under the layers of the background. */
    data class Cover(
            val art: Bitmap?,
            val filter: AlbumArtFilter,
            /** How far the cover is blurred, in pixels of the screen, or 0 when it is not. */
            val blurPx: Float,
            /** The corner of the sharp picture that a Square style lays over the blurred one, as a
             *  part of its side. Null for every other style. */
            val squareCorner: Float?,
            val layers: List<ResolvedBackgroundLayer>,
            /** The cover shape the background is cut to, see PlayerBackgroundDrawable. */
            val frame: CoverShape?,
            val primary: Int,
            val secondary: Int,
            val tertiary: Int,
            val softened: Boolean,
            val widthPx: Int,
            val heightPx: Int,
            val density: Float
    ) : GlassScene {

        override fun picture(): GlassBehind {
            val width = GlassBehind.widthFor(widthPx / density)
            val scale = width / widthPx.toFloat()
            val height = max(2, (heightPx * scale).roundToInt())
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)
            canvas.drawColor(Color.BLACK)
            if (art != null && !art.isRecycled) drawCover(canvas, bitmap, art, scale)
            PlayerBackgroundDrawable(
                    layers = layers, primary = primary, secondary = secondary, tertiary = tertiary,
                    materialSurface = primary, materialSurfaceSoftened = softened,
                    density = density * scale, frame = frame).apply { setBounds(0, 0, width, height) }.draw(canvas)
            return read(bitmap, scale).also { bitmap.recycle() }
        }

        private fun drawCover(canvas: Canvas, into: Bitmap, art: Bitmap, scale: Float) {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG).apply {
                colorFilter = filter.androidColorFilter
            }
            canvas.drawBitmap(art, cropped(art, into), Rect(0, 0, into.width, into.height), paint)
            if (blurPx > 0f) {
                // How Android turns the radius of a blur into the reach of its bell curve.
                val reach = (blurPx * .57735f + .5f) / density
                into.setPixels(read(into, scale).softened(reach).pixels, 0, into.width, 0, 0,
                        into.width, into.height)
            }
            if (squareCorner == null) return
            val square = PlayerBackdropRenderer.squareInsetBounds(into.width, into.height)
            canvas.save()
            canvas.clipPath(Path().apply {
                val corner = square.width() * squareCorner
                addRoundRect(square, corner, corner, Path.Direction.CW)
            })
            canvas.drawBitmap(art, PlayerBackdropRenderer.squareInsetFitMatrix(square, art), paint)
            canvas.restore()
        }

        /** The middle of [art], in the proportions of the screen: what centerCrop shows. */
        private fun cropped(art: Bitmap, screen: Bitmap): Rect {
            val zoom = max(screen.width / art.width.toFloat(), screen.height / art.height.toFloat())
            val width = (screen.width / zoom).roundToInt().coerceIn(1, art.width)
            val height = (screen.height / zoom).roundToInt().coerceIn(1, art.height)
            val left = (art.width - width) / 2
            val top = (art.height - height) / 2
            return Rect(left, top, left + width, top + height)
        }

        private fun read(bitmap: Bitmap, scale: Float): GlassBehind {
            val pixels = IntArray(bitmap.width * bitmap.height)
            bitmap.getPixels(pixels, 0, bitmap.width, 0, 0, bitmap.width, bitmap.height)
            return GlassBehind(pixels, bitmap.width, bitmap.height, density * scale)
        }
    }
}
