package com.svartifoss.snfell.view.actionconfigs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** Erasing the seconds of an action and saving its window used to close the app. */
class SecondsFromTest {
    @Test
    fun `an amount is read as typed`() {
        assertEquals(15, secondsFrom("15"))
        assertEquals(90, secondsFrom(" 090 "))
    }

    @Test
    fun `a box without an amount changes nothing`() {
        assertNull(secondsFrom(""))
        assertNull(secondsFrom(" "))
        assertNull(secondsFrom("0"))
        assertNull("too long for a number", secondsFrom("99999999999"))
    }
}
