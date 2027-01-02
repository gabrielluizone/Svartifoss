package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchTextSizeTest {

    @Test
    fun `a large line may lose a good part of its size before it wraps`() {
        assertEquals(22f * .62f, WatchTextSize.shrinkFloor(22f, WatchTextSize.MIN_TITLE_SP), 1e-4f)
    }

    @Test
    fun `a title never shrinks under the smallest title`() {
        // Studio's 15sp title used to go down to 9.3sp before it took a second line.
        assertEquals(12f, WatchTextSize.shrinkFloor(15f, WatchTextSize.MIN_TITLE_SP), 0f)
        assertEquals(12f, WatchTextSize.shrinkFloor(13f, WatchTextSize.MIN_TITLE_SP), 0f)
    }

    @Test
    fun `a caption at the smallest size does not shrink`() {
        assertEquals(10f, WatchTextSize.shrinkFloor(10f, WatchTextSize.MIN_SP), 0f)
        assertEquals(10f, WatchTextSize.shrinkFloor(13f, WatchTextSize.MIN_SP), 0f)
    }

    @Test
    fun `the floor is never above the size the line was designed with`() {
        for (designed in 6..60) {
            for (minimum in listOf(WatchTextSize.MIN_SP, WatchTextSize.MIN_TITLE_SP)) {
                assertTrue(WatchTextSize.shrinkFloor(designed.toFloat(), minimum) <= designed)
            }
        }
    }

    @Test
    fun `the unit does not matter`() {
        // The miniature works in pixels of its own scale.
        val scale = 2.7f
        assertEquals(
                WatchTextSize.shrinkFloor(15f, 12f) * scale,
                WatchTextSize.shrinkFloor(15f * scale, 12f * scale), 1e-3f)
    }

    @Test
    fun `slanted letters have a little room past their width`() {
        assertEquals(100f, WatchTextSize.room(100f, slanted = false), 0f)
        assertTrue(WatchTextSize.room(100f, slanted = true) in 90f..98f)
    }
}
