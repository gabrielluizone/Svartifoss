package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class FixedInkTest {

    @Test
    fun `every name is an opaque colour of its own`() {
        val colours = FixedInk.NAMES.map { requireNotNull(FixedInk.of(it)) }
        assertEquals(colours.size, colours.toSet().size)
        assertTrue(colours.all { (it ushr 24) == 0xFF })
    }

    @Test
    fun `the old modes are not inks, so each keeps its own meaning`() {
        listOf("white", "album", "custom", "dynamic", null, "").forEach { assertNull(FixedInk.of(it)) }
    }

    @Test
    fun `the always-on screen never paints black`() {
        assertNull(FixedInk.forAmbient(FixedInk.BLACK))
        assertEquals(FixedInk.of("gold"), FixedInk.forAmbient("gold"))
    }
}
