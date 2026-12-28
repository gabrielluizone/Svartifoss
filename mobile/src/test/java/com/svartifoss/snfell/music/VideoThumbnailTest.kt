package com.svartifoss.snfell.music

import com.svartifoss.snfell.music.VideoThumbnail.Picture
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoThumbnailTest {
    private fun crop(width: Int, height: Int, pixel: (x: Int, y: Int) -> Int) =
            VideoThumbnail.picture(width, height) { column, at, pixels ->
                for (i in 0 until if (column) height else width) {
                    pixels[i] = if (column) pixel(at, i) else pixel(i, at)
                }
            }

    @Test
    fun `the measured YouTube thumbnail has two compressed black bars`() {
        assertEquals(Picture(0, 60, 640, 360), crop(640, 480) { x, y ->
            when (y) {
                59, 420 -> if (x % 10 == 0) 0xff0a0302.toInt() else 0xff030202.toInt()
                in 60..419 -> 0xff947962.toInt()
                else -> 0xff000000.toInt()
            }
        })
    }

    @Test
    fun `finds single and unequal borders on either axis at arbitrary sizes`() {
        for ((w, h) in listOf(123 to 123, 853 to 479, 317 to 511)) {
            for (p in listOf(Picture(0, 17, w, h - 17), Picture(0, 0, w, h - 9),
                    Picture(8, 0, w - 21, h), Picture(0, 9, w, h - 24), Picture(7, 4, w - 22, h - 19))) {
                assertEquals(p, crop(w, h) { x, y ->
                    if (x in p.left until p.left + p.width && y in p.top until p.top + p.height) -1
                    else 0xff000000.toInt()
                })
            }
        }
    }

    @Test
    fun `album apps and explicit audio metadata never enable trimming`() {
        assertTrue(VideoThumbnail.isVideo("com.google.android.youtube", 0))
        assertTrue(VideoThumbnail.isVideo("another.player", 6))
        assertFalse(VideoThumbnail.isVideo("com.google.android.apps.youtube.music", 0))
        assertFalse(VideoThumbnail.isVideo("com.google.android.youtube", 1))
        assertFalse(VideoThumbnail.isVideo("music.player", 0))
    }

    @Test
    fun `preserves textured margins fades transparency and entirely dark images`() {
        assertNull(crop(100, 100) { x, y -> if (y > 20) -1 else 0xff000000.toInt() + x % 10 })
        assertNull(crop(100, 100) { _, y -> 0xff000000.toInt() + 0x010101 * y })
        assertNull(crop(100, 100) { _, y -> if (y > 20) -1 else 0 })
        assertNull(crop(100, 100) { _, _ -> 0xff000000.toInt() })
    }
}
