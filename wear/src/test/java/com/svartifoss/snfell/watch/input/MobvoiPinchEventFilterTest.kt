package com.svartifoss.snfell.watch.input

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MobvoiPinchEventFilterTest {
    @Test
    fun `value two is already one complete double pinch`() {
        val filter = MobvoiPinchEventFilter()

        assertTrue(filter.accept(1L, floatArrayOf(2f)))
    }

    @Test
    fun `single pinches and unknown values never become a double pinch`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.accept(1L, floatArrayOf(1f)))
        assertFalse(filter.accept(2L, floatArrayOf(1f)))
        assertFalse(filter.accept(3L, floatArrayOf(0f)))
        assertFalse(filter.accept(4L, floatArrayOf(3f)))
        assertFalse(filter.accept(5L, floatArrayOf(-2f)))
        assertFalse(filter.accept(6L, floatArrayOf(1.999999f)))
        assertFalse(filter.accept(7L, floatArrayOf(2.000001f)))
    }

    @Test
    fun `empty and non finite values are ignored`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.accept(1L, floatArrayOf()))
        assertFalse(filter.accept(2L, floatArrayOf(Float.NaN)))
        assertFalse(filter.accept(3L, floatArrayOf(Float.POSITIVE_INFINITY)))
        assertFalse(filter.accept(4L, floatArrayOf(Float.NEGATIVE_INFINITY)))
    }

    @Test
    fun `only the first value contains the gesture code`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.accept(1L, floatArrayOf(0f, 2f)))
        assertTrue(filter.accept(2L, floatArrayOf(2f, 0f, Float.NaN)))
    }

    @Test
    fun `timestamps must be positive`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.accept(0L, floatArrayOf(2f)))
        assertFalse(filter.accept(-1L, floatArrayOf(2f)))
        assertFalse(filter.accept(Long.MIN_VALUE, floatArrayOf(2f)))
        assertTrue(filter.accept(1L, floatArrayOf(2f)))
    }

    @Test
    fun `duplicate and out of order detections do not repeat an action`() {
        val filter = MobvoiPinchEventFilter()

        assertTrue(filter.accept(100L, floatArrayOf(2f)))
        assertFalse(filter.accept(100L, floatArrayOf(2f)))
        assertFalse(filter.accept(99L, floatArrayOf(2f)))
        assertTrue(filter.accept(101L, floatArrayOf(2f)))
    }

    @Test
    fun `two distinct detections are accepted even less than 100 milliseconds apart`() {
        val filter = MobvoiPinchEventFilter()

        assertTrue(filter.accept(1_000_000_000L, floatArrayOf(2f)))
        assertTrue(filter.accept(1_050_000_000L, floatArrayOf(2f)))
    }

    @Test
    fun `reusing the filter on resubscription suppresses the on change replay`() {
        val filter = MobvoiPinchEventFilter()
        val firstSubscription = { timestamp: Long -> filter.accept(timestamp, floatArrayOf(2f)) }
        assertTrue(firstSubscription(1_000L))

        val resumedSubscription = { timestamp: Long -> filter.accept(timestamp, floatArrayOf(2f)) }
        assertFalse(resumedSubscription(1_000L))
        assertTrue(resumedSubscription(2_000L))
        assertFalse(resumedSubscription(1_000L))
    }

    @Test
    fun `unrecognized values do not consume a valid detection timestamp`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.accept(1_000L, floatArrayOf(0f)))
        assertTrue(filter.accept(1_000L, floatArrayOf(2f)))
        assertFalse(filter.accept(3_000L, floatArrayOf(Float.NaN)))
        assertTrue(filter.accept(2_000L, floatArrayOf(2f)))
    }

    private val switchedOn = 2_000_000L * MS

    /** An event of a subscription, in milliseconds since the sensor was switched on. */
    private fun MobvoiPinchEventFilter.live(happened: Long, arrived: Long, value: Float = 2f) =
            acceptLive(switchedOn + happened * MS, floatArrayOf(value), switchedOn, switchedOn + arrived * MS)

    @Test
    fun `the value a sensor repeats when it is switched on is not a pinch`() {
        assertFalse("with its original time", MobvoiPinchEventFilter().live(happened = -5_000, arrived = 20))
        assertFalse("with a new time", MobvoiPinchEventFilter().live(happened = 15, arrived = 20))
        assertFalse("delivered late", MobvoiPinchEventFilter().live(happened = -5_000, arrived = 1_500))
    }

    @Test
    fun `a pinch made after the sensor was switched on counts, delivered late or not`() {
        assertTrue(MobvoiPinchEventFilter().live(happened = 300, arrived = 305))
        assertTrue(MobvoiPinchEventFilter().live(happened = 700, arrived = 1_900))
        assertFalse(MobvoiPinchEventFilter().live(happened = 700, arrived = 1_900, value = 1f))
    }

    @Test
    fun `a refused repetition cannot come back as a new pinch`() {
        val filter = MobvoiPinchEventFilter()

        assertFalse(filter.live(happened = -5_000, arrived = 20))
        assertFalse(filter.live(happened = -5_000, arrived = 60_000))
        assertTrue(filter.live(happened = 60_500, arrived = 60_510))
    }

    @Test
    fun `a sensor that counts time in its own way is judged by the arrival`() {
        assertFalse("ahead", MobvoiPinchEventFilter().live(happened = 900_000, arrived = 100))
        assertTrue("ahead", MobvoiPinchEventFilter().live(happened = 900_000, arrived = 400))
        assertFalse("behind", MobvoiPinchEventFilter().live(happened = -900_000, arrived = 1_900))
        assertTrue("behind", MobvoiPinchEventFilter().live(happened = -900_000, arrived = 2_000))
    }

    private companion object {
        const val MS = 1_000_000L
    }
}
