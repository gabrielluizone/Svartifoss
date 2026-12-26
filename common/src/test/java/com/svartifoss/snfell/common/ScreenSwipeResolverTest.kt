package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ScreenSwipeResolverTest {

    @Test
    fun `the three swipes the player takes`() {
        assertEquals(ScreenSwipeDirection.UP, ScreenSwipeResolver.resolve(5f, -60f, 10f, -350f))
        assertEquals(ScreenSwipeDirection.DOWN, ScreenSwipeResolver.resolve(-5f, 60f, -15f, 350f))
        assertEquals(ScreenSwipeDirection.LEFT, ScreenSwipeResolver.resolve(-60f, 5f, -350f, 10f))
    }

    @Test
    fun `a swipe to the right is left to the system`() {
        assertNull(ScreenSwipeResolver.resolve(90f, 5f, 700f, 10f))
    }

    @Test
    fun `a slow drag is not a swipe`() {
        assertNull(ScreenSwipeResolver.resolve(-90f, 0f, -150f, 50f))
        assertNull(ScreenSwipeResolver.resolve(0f, 90f, 50f, 150f))
    }

    /** The speed of a quick tap that slips is that of a swipe. Its length is not. */
    @Test
    fun `a tap that slipped does not change the track`() {
        assertNull(ScreenSwipeResolver.resolve(-14f, 3f, -600f, 90f))
        assertNull(ScreenSwipeResolver.resolve(2f, 18f, 40f, 500f))
    }

    /** A finger that goes up and is flicked back down has made neither gesture. */
    @Test
    fun `the movement and the speed have to agree`() {
        assertNull(ScreenSwipeResolver.resolve(0f, -50f, 0f, 400f))
        assertNull(ScreenSwipeResolver.resolve(40f, 0f, -400f, 0f))
    }

    @Test
    fun `without a start the speed decides`() {
        assertEquals(ScreenSwipeDirection.UP, ScreenSwipeResolver.resolve(null, null, 0f, -400f))
        assertNull(ScreenSwipeResolver.resolve(null, null, 400f, 0f))
    }
}
