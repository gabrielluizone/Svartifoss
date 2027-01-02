package com.svartifoss.snfell.view.watchface

import com.svartifoss.snfell.common.ExpressiveWindows
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The film over the switches of the watch's lists: the parts show when the watch shows them, and
 *  nothing lies on anything else. */
class ListsDemoTest {

    private val every = ExpressiveWindows(scrollBar = true, clock = true, edgeButton = true, backToTop = true)
    private val looks = listOf(ExpressiveWindows.OFF, every,
            every.copy(edgeButton = false), every.copy(backToTop = false))
    private val screens = listOf(192f, 213f, 233f, 240f)
    private val rows = listOf(34f, 42f, 52f, 90f)

    @Test
    fun `the clock is there while the list rests and the bar while it moves`() {
        var time = 0L
        while (time < 12_000L) {
            val now = ListsDemo.at(time)
            assertEquals("$time", 1f, now.bar + now.clock, 1e-3f)
            assertTrue("$time", now.scroll in 0f..1f)
            time += 40L
        }
        assertEquals("moving", 1f, ListsDemo.at(700L).bar, 0f)
        assertEquals("at rest", 1f, ListsDemo.at(4_500L).clock, 0f)
        assertEquals("at its end", 1f, ListsDemo.at(4_500L).scroll, 0f)
    }

    @Test
    fun `the picture is asked for again when it changes and not before`() {
        for (time in 0L until 11_000L step 50L) {
            val now = ListsDemo.at(time)
            if (now.restMs == 0L) continue
            val later = ListsDemo.at(time + now.restMs - 1L)
            assertEquals("$time", now.scroll, later.scroll, 0f)
            assertEquals("$time", now.bar, later.bar, 0f)
        }
    }

    @Test
    fun `at its end the list has everything on the screen, one thing under the other`() {
        for (look in looks) for (screen in screens) for (row in rows) {
            val name = "$look, $screen dp, rows of $row"
            val places = ListsDemo.place(row, 6f, screen, look, scroll = 1f)
            var last = places.rows.last() + row
            assertTrue("$name: no row in sight", last > 0f)
            places.arrow?.let {
                assertTrue("$name: the arrow", it >= last)
                last = it + ExpressiveWindows.BACK_TO_TOP_TARGET_DP
                assertTrue("$name: the arrow is cut", it > 0f && last <= screen)
            }
            places.loadMore?.let {
                assertTrue("$name: load more", it >= last && it + row <= screen)
            }
            if (look.edgeButton) {
                assertEquals("$name: the button is out", ListsPainter.BUTTON_DP, places.button, .01f)
                assertTrue("$name: the button lies on the list",
                        last <= screen - ListsPainter.BUTTON_DP - ListsPainter.BUTTON_MARGIN_DP)
                assertNull(places.loadMore)
            }
        }
    }

    @Test
    fun `the button grows as the last row leaves its place`() {
        var before = -1f
        for (step in 0..20) {
            val button = ListsDemo.place(42f, 6f, 233f, every, scroll = step / 20f).button
            assertTrue("$step", button >= before)
            before = button
        }
        assertTrue("not out from the start",
                ListsDemo.place(42f, 6f, 233f, every, scroll = 0f).button < ListsPainter.BUTTON_DP / 2f)
    }

    @Test
    fun `rows shrink towards both ends and stay whole in the middle`() {
        assertEquals(0f, ListsDemo.curve(90f, 52f, 233f), 1e-3f)
        assertTrue(ListsDemo.curve(-20f, 52f, 233f) > .5f)
        assertTrue(ListsDemo.curve(200f, 52f, 233f) > .5f)
    }
}
