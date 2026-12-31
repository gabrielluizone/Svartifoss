package com.svartifoss.snfell.view.mainactivity

import org.junit.Assert.assertEquals
import org.junit.Test

/**
 * The finished mark has to cover the loop exactly. The loop on Android 12+ is the system splash's
 * icon, drawn like an adaptive foreground over 1.5 times its icon view; an ImageView the size of
 * that view drew the fill at two thirds of the loop (seen on a Poco X7 Pro).
 */
class OpeningAnimationSizeTest {
    @Test
    fun theSystemIconIsDrawnOverOneAndAHalfTimesItsView() {
        // AdaptiveIconDrawable.DEFAULT_VIEW_PORT_SCALE = 1 / (1 + 2 * 1/4): the view shows 72 of 108.
        assertEquals(108f / 72f, SYSTEM_ICON_DRAWN_SCALE, 0f)
        assertEquals(576, drawnSize(384, SYSTEM_ICON_DRAWN_SCALE))
        assertEquals(435, drawnSize(290, SYSTEM_ICON_DRAWN_SCALE))
    }

    @Test
    fun ourOwnOverlayKeepsItsSize() {
        assertEquals(756, drawnSize(756, 1f))
    }

    @Test
    fun layoutConstantsArePassedThrough() {
        assertEquals(-2, drawnSize(-2, SYSTEM_ICON_DRAWN_SCALE))
        assertEquals(0, drawnSize(0, SYSTEM_ICON_DRAWN_SCALE))
    }
}
