package com.svartifoss.snfell.config.buttons

import com.svartifoss.snfell.common.actions.StandardActions
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SharedControlsTest {

    @Test
    fun `a play or a pause alone is not enough for both states`() {
        assertTrue(SharedControls.coversOneState(StandardActions.ACTION_PLAY))
        assertTrue(SharedControls.coversOneState(StandardActions.ACTION_PAUSE))
    }

    @Test
    fun `every other action stays as it was assigned`() {
        listOf(StandardActions.ACTION_PLAY_PAUSE, StandardActions.ACTION_SKIP_TO_NEXT,
                StandardActions.ACTION_VOLUME_UP, StandardActions.ACTION_OPEN_MENU).forEach {
            assertFalse(it, SharedControls.coversOneState(it))
        }
    }
}
