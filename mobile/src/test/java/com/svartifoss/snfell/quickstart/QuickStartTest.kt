package com.svartifoss.snfell.quickstart

import com.svartifoss.snfell.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuickStartTest {

    @Test
    fun `a new install sees the quick start once`() {
        assertEquals(QuickStartPolicy.Action.SHOW, QuickStartPolicy.decide(seen = false, isUpdateInstall = false))
        assertEquals(QuickStartPolicy.Action.NOTHING, QuickStartPolicy.decide(seen = true, isUpdateInstall = false))
    }

    @Test
    fun `an update is recorded and shown nothing`() {
        assertEquals(QuickStartPolicy.Action.REMEMBER, QuickStartPolicy.decide(seen = false, isUpdateInstall = true))
        assertEquals(QuickStartPolicy.Action.NOTHING, QuickStartPolicy.decide(seen = true, isUpdateInstall = true))
    }

    @Test
    fun `the guide stays short`() {
        val pages = QuickStartPages.pages(setupPending = true)
        assertTrue(pages.size in 3..6)
        assertEquals(pages.size, pages.map { it.title }.toSet().size)
    }

    @Test
    fun `the last page says what comes next`() {
        assertEquals(R.string.quick_start_ready_setup_desc,
                QuickStartPages.pages(setupPending = true).last().description)
        assertEquals(R.string.quick_start_ready_play_desc,
                QuickStartPages.pages(setupPending = false).last().description)
    }
}
