package com.svartifoss.snfell.music

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class WatchScreensTest {
    private val screens = WatchScreens()

    @Test
    fun `a watch that never reported counts as looking`() {
        assertTrue(screens.visible)
    }

    @Test
    fun `only the change from nobody to somebody asks for a refresh`() {
        assertFalse(screens.report("a", true))
        assertFalse(screens.report("a", false))
        assertFalse(screens.visible)
        assertFalse(screens.report("a", false))
        assertTrue(screens.report("a", true))
        assertFalse(screens.report("a", true))
    }

    @Test
    fun `one open screen is enough with two watches`() {
        screens.report("a", false)
        assertTrue(screens.report("b", true))
        assertTrue(screens.visible)
        assertFalse(screens.report("a", true))
    }

    /** The next session announces itself, and until then an old answer must not hold data back. */
    @Test
    fun `a closed watch leaves no answer behind`() {
        screens.report("a", false)
        screens.forget("a")
        assertTrue(screens.visible)
    }
}
