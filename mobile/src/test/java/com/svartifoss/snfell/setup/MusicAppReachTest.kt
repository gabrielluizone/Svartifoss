package com.svartifoss.snfell.setup

import org.junit.Assert.assertEquals
import org.junit.Test

class MusicAppReachTest {
    @Test
    fun `an app is promised to start only when its library accepted the connection`() {
        assertEquals(MusicAppReach.STARTS, MusicAppReach.of(services = 2, accepted = true))
        assertEquals(MusicAppReach.OPENS, MusicAppReach.of(services = 2, accepted = false))
        assertEquals(MusicAppReach.CONTROLS, MusicAppReach.of(services = 0, accepted = false))
    }
}
