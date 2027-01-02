package com.svartifoss.snfell.watch.view

import com.svartifoss.snfell.common.MiscPreferences
import org.junit.Assert.*
import org.junit.Test

class PlayerExitEdgeTest {
    @Test fun staysOptInOnTheMainPlayer() {
        val preference = MiscPreferences.WEAR_EDGE_SWIPE_EXIT
        assertFalse(preference.defaultValue)
        assertTrue(preference in MiscPreferences.EXPORTABLE)
    }

    @Test fun reservesOnlyTheLeftmostTenthAcrossDisplaySizes() {
        for (width in listOf(320, 396, 466, 480)) {
            assertTrue(PlayerExitEdge.contains(0f, width))
            assertTrue(PlayerExitEdge.contains(width * 0.1f, width))
            assertFalse(PlayerExitEdge.contains(width * 0.1f + 1f, width))
            assertFalse(PlayerExitEdge.contains(width / 2f, width))
            assertFalse(PlayerExitEdge.contains(width - 1f, width))
        }
    }
}
