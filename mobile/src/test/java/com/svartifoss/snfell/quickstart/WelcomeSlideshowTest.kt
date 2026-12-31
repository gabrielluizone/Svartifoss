package com.svartifoss.snfell.quickstart

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WelcomeSlideshowTest {

    @Test
    fun `the photos go round and start again`() {
        assertEquals(1, WelcomeSlideshow.next(0, 3))
        assertEquals(2, WelcomeSlideshow.next(1, 3))
        assertEquals(0, WelcomeSlideshow.next(2, 3))
        assertEquals(0, WelcomeSlideshow.next(0, 0))
    }

    @Test
    fun `the photos hold still with the animations off or with only one`() {
        assertTrue(WelcomeSlideshow.rotates(6, animationsEnabled = true))
        assertFalse(WelcomeSlideshow.rotates(6, animationsEnabled = false))
        assertFalse(WelcomeSlideshow.rotates(1, animationsEnabled = true))
    }

    @Test
    fun `a photo is divided only while it still covers the screen`() {
        // A phone of 1080 by 2400 needs more than the 1800 rows a photo has: never divided.
        assertEquals(1, WelcomeSlideshow.sampleSize(1200, 1800, 1080, 2400))
        // A small screen, 480 by 854, is still covered by half of the photo.
        assertEquals(2, WelcomeSlideshow.sampleSize(1200, 1800, 480, 854))
        // Half would leave 600 columns for 720: not divided.
        assertEquals(1, WelcomeSlideshow.sampleSize(1200, 1800, 720, 800))
        // A very small window can take a quarter.
        assertEquals(4, WelcomeSlideshow.sampleSize(1200, 1800, 300, 450))
        assertEquals(1, WelcomeSlideshow.sampleSize(0, 0, 1080, 2400))
        assertEquals(1, WelcomeSlideshow.sampleSize(1200, 1800, 0, 0))
    }

    @Test
    fun `the buttons stand side by side only while both labels fit in half`() {
        // 320 wide with a gap of 10 leaves 155 for each.
        assertTrue(WelcomeSlideshow.sideBySide(listOf(120f, 155f), available = 320, gap = 10))
        assertFalse(WelcomeSlideshow.sideBySide(listOf(120f, 156f), available = 320, gap = 10))
        assertTrue(WelcomeSlideshow.sideBySide(emptyList(), available = 320, gap = 10))
    }

    @Test
    fun `the peak opens and every photo is listed once`() {
        assertEquals("peak", WelcomeSlideshow.photos.first().key)
        assertEquals(WelcomeSlideshow.photos.size, WelcomeSlideshow.photos.map { it.key }.toSet().size)
    }
}
