package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.hypot

class ChatThreadTest {

    private val screens = listOf(192f, 204f, 213f, 227f, 233f, 240f)
    private val chat = FaceGeometry.Chat

    private fun diameter(screen: Float, count: Int): Float = minOf(
            (screen * chat.ACTION_DIAMETER_FRACTION).coerceIn(
                    chat.ACTION_MIN_DESIGNED_DIAMETER_DP, chat.ACTION_MAX_DESIGNED_DIAMETER_DP),
            (screen * (1f - chat.SIDE_PADDING_FRACTION * 2f) -
                    screen * chat.ACTION_GAP_FRACTION * (count - 1)) / count
    ).coerceAtLeast(chat.ACTION_MIN_DIAMETER_DP)

    private fun circles(screen: Float, count: Int, round: Boolean = true) = ChatThread.circles(
            screen, count, diameter(screen, count), screen * chat.ACTION_GAP_FRACTION, round)

    /** As tall as the words are in the watch's own font. */
    private fun thread(
            screen: Float, count: Int, message: Float = 45f, time: Float = 13f, round: Boolean = true,
            clock: Boolean = true, position: TextBlockPosition = TextBlockPosition.FOLLOW
    ) = ChatThread.of(screen, circles(screen, count, round), 21f, message, time, clock, position)

    @Test
    fun `every circle is whole on the glass`() {
        for (screen in screens) for (count in 1..3) {
            val circles = circles(screen, count)
            for (index in 0 until count) {
                val reach = hypot(circles.offset(index), circles.centre(index) - screen / 2f) +
                        circles.diameter / 2f
                assertTrue("$index of $count on $screen dp reaches $reach",
                        reach <= screen / 2f - AmbientGeometry.EDGE_MARGIN_DP + .01f)
            }
        }
    }

    @Test
    fun `the circles keep their size and their distance`() {
        for (screen in screens) for (count in 2..3) {
            val circles = circles(screen, count)
            assertEquals(diameter(screen, count), circles.diameter, 0f)
            assertEquals(circles.diameter + screen * chat.ACTION_GAP_FRACTION,
                    circles.offset(1) - circles.offset(0), .01f)
            assertEquals(0f, circles.offset(0) + circles.offset(count - 1), .01f)
        }
    }

    @Test
    fun `nothing of the thread is on anything else`() {
        for (screen in screens) for (count in 1..3) for (time in listOf(0f, 13f, 17f))
            for (message in listOf(0f, 27f, 45f, 52f)) for (round in listOf(true, false)) {
                val circles = circles(screen, count, round)
                val thread = thread(screen, count, message, time, round)
                val what = "$count on $screen dp, round $round, message $message, time $time"
                thread.day?.let { assertTrue("$what: day", it + 21f <= thread.message) }
                assertTrue("$what: message", thread.message + message <= thread.voice)
                val voiceEnd = thread.voice + thread.voiceHeight
                val circlesTop = circles.centre(0) - circles.diameter / 2f
                assertTrue("$what: voice at $voiceEnd, circles at $circlesTop", voiceEnd < circlesTop)
                if (time > 0f) {
                    assertTrue("$what: time under the voice", thread.time >= voiceEnd)
                    val end = if (thread.timeInRow) circles.centre(1) - circles.diameter / 2f else circlesTop
                    assertTrue("$what: time at ${thread.time + time}, circles at $end",
                            thread.time + time <= end)
                }
            }
    }

    @Test
    fun `where there is room the thread stays as it was drawn`() {
        val screen = 240f
        val circles = circles(screen, 2)
        val thread = thread(screen, 2)
        val top = circles.centre(0) - circles.diameter / 2f
        assertEquals(chat.VOICE_BUBBLE_HEIGHT_DP, thread.voiceHeight, 0f)
        assertEquals(top - chat.VOICE_TO_ACTION_GAP_DP - 13f, thread.time, .01f)
        assertEquals(thread.time - chat.TIME_TOP_PADDING_DP - chat.VOICE_BUBBLE_HEIGHT_DP, thread.voice, .01f)
        assertEquals(thread.voice - chat.CURRENT_TO_VOICE_GAP_DP - 45f, thread.message, .01f)
        assertEquals(thread.message - chat.DAY_TO_MESSAGE_GAP_DP - 21f, thread.day!!, .01f)
    }

    /** On a watch of 233 dp a third circle costs the thread a few dp, and not the day. */
    @Test
    fun `the day leaves where there is no room for it`() {
        for (count in 1..3) {
            assertNull("$count", thread(192f, count).day)
            assertNotNull("$count", thread(233f, count).day)
            assertTrue("$count", thread(233f, count).voiceHeight > chat.VOICE_BUBBLE_HEIGHT_DP - 5f)
        }
        for (screen in screens) for (count in 1..3)
            thread(screen, count).day?.let {
                assertTrue("$count on $screen dp: $it", it >= screen * chat.TOP_PADDING_FRACTION - .01f)
            }
    }

    @Test
    fun `the voice message has room for the cover and the play mark`() {
        for (screen in screens) for (count in 1..3)
            assertTrue(thread(screen, count, message = 60f).voiceHeight >= chat.AVATAR_SIZE_DP + 12f)
    }

    @Test
    fun `the title stays on the glass of the smallest watch`() {
        for (screen in screens) for (count in 1..3) {
            val top = thread(screen, count).message
            assertTrue("$count on $screen dp: $top", top >= screen * .12f)
        }
    }

    @Test
    fun `the time goes between three circles and nowhere else`() {
        for (screen in screens) {
            assertTrue("$screen dp", thread(screen, 3).timeInRow)
            assertTrue("$screen dp", !thread(screen, 2).timeInRow)
            assertTrue("$screen dp", !thread(screen, 3, time = 0f).timeInRow)
            assertTrue("$screen dp", !thread(screen, 3, round = false).timeInRow)
        }
    }

    @Test
    fun `a thread moved up takes its circles along`() {
        for (screen in screens) for (count in 1..3) {
            val grounded = thread(screen, count)
            val middle = thread(screen, count, position = TextBlockPosition.MIDDLE)
            val raised = thread(screen, count, position = TextBlockPosition.TOP)
            assertEquals(0f, grounded.lift, 0f)
            assertEquals(grounded.lift, thread(screen, count, position = TextBlockPosition.BOTTOM).lift, 0f)
            assertEquals(raised.lift / 2f, middle.lift, .01f)
            assertEquals(grounded.message - raised.lift, raised.message, .01f)
            assertEquals(grounded.time - raised.lift, raised.time, .01f)
        }
    }
}
