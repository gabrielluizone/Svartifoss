package com.svartifoss.snfell.music

import android.graphics.Bitmap
import android.os.Build

/** Find the picture inside a video thumbnail without assuming a frame size or aspect ratio. */
internal object VideoThumbnail {
    // YouTube publishes even long videos as music on some phones. YouTube Music is a different app.
    fun isVideo(player: String?, declaredType: Long) =
            declaredType in ContentKind.VIDEO_TYPES ||
                    (declaredType == 0L && player == "com.google.android.youtube")

    internal data class Picture(val left: Int, val top: Int, val width: Int, val height: Int)

    fun unbox(source: Bitmap, video: Boolean): Bitmap {
        if (!video) return source
        return try {
            val readable = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
                    source.config == Bitmap.Config.HARDWARE) {
                source.copy(Bitmap.Config.ARGB_8888, false) ?: return source
            } else source
            val box = picture(readable.width, readable.height) { column, at, pixels ->
                if (column) readable.getPixels(pixels, 0, 1, at, 0, 1, readable.height)
                else readable.getPixels(pixels, 0, readable.width, 0, at, readable.width, 1)
            } ?: return source
            Bitmap.createBitmap(source, box.left, box.top, box.width, box.height)
        } catch (_: RuntimeException) {
            source
        }
    }

    /** Scan inwards from all four edges. A single bar is enough, but it must meet an abrupt
     * change to picture content. Preserve dark scenes, gradual fades and indistinct boundaries. */
    internal fun picture(
            width: Int, height: Int, read: (column: Boolean, at: Int, pixels: IntArray) -> Unit
    ): Picture? {
        if (minOf(width, height) < 16) return null
        val pixels = IntArray(maxOf(width, height))
        fun bar(column: Boolean, reverse: Boolean): Int {
            val depth = if (column) width else height
            val length = if (column) height else width
            for (offset in 0 until depth / 2) {
                read(column, if (reverse) depth - 1 - offset else offset, pixels)
                var peak = 0
                var total = 0L
                var lit = 0
                for (i in 0 until length) {
                    val pixel = pixels[i]
                    if (pixel ushr 24 != 255) return 0
                    val value = maxOf(pixel shr 16 and 255, pixel shr 8 and 255, pixel and 255)
                    if (value > 32) lit++
                    total += value
                    peak = maxOf(peak, value)
                }
                // Allow slight compression noise in black, especially where it meets the picture.
                if (offset == 0 && (peak > 4 || total > length)) return 0
                if (peak > 12 || total > length * 5L) {
                    return if (offset >= 2 && lit * 10 >= length) offset else 0
                }
            }
            return 0
        }
        val top = bar(column = false, reverse = false)
        val bottom = bar(column = false, reverse = true)
        val left = bar(column = true, reverse = false)
        val right = bar(column = true, reverse = true)
        if (left + right + top + bottom == 0) return null
        val w = width - left - right
        val h = height - top - bottom
        if (w < width / 3 || h < height / 3) return null
        return Picture(left, top, w, h)
    }
}
