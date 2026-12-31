package com.svartifoss.snfell.view.notifications

import org.junit.Assert.assertEquals
import org.junit.Test

class BellMarkTest {
    @Test
    fun `the bell is plain with nothing to say`() {
        assertEquals(BellMark.NONE, BellMark.of(accessGranted = true, hasUnread = false))
    }

    @Test
    fun `an unread announcement marks it`() {
        assertEquals(BellMark.NEW, BellMark.of(accessGranted = true, hasUnread = true))
    }

    /** Without the access nothing in the app works, and news must not hide that. */
    @Test
    fun `the missing access comes before the news`() {
        assertEquals(BellMark.NEEDS_YOU, BellMark.of(accessGranted = false, hasUnread = false))
        assertEquals(BellMark.NEEDS_YOU, BellMark.of(accessGranted = false, hasUnread = true))
    }
}
