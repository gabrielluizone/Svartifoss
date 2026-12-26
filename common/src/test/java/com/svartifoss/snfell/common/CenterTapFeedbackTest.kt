package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CenterTapFeedbackTest {

    private fun showsIcon(
            face: String, action: String? = null, markShown: Boolean = true, textShown: Boolean = true
    ) = CenterTapFeedback.showsIcon(face, action, markShown, textShown)

    @Test
    fun `a tap in the middle shows play or pause unless the layout's own mark is under it`() {
        val silent = ThemeAppearance.ALLOWED_BASE_FACES.filterNot { showsIcon(it) }.toSet()
        assertEquals(
                setOf("expressive", "material", "vinyl", "halo", "eclipse", "now_playing", "kitkat"),
                silent)
    }

    @Test
    fun `a hidden mark leaves the answer to the icon`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach { assertTrue(it, showsIcon(it, markShown = false)) }
    }

    @Test
    fun `Aurora's button is in the middle only without text beside it`() {
        assertTrue(showsIcon("aurora"))
        assertFalse(showsIcon("aurora", textShown = false))
    }

    /** The mark of the layout says nothing about an action that is not play or pause. */
    @Test
    fun `another action in the middle is named on every layout`() {
        ThemeAppearance.ALLOWED_BASE_FACES.forEach {
            assertTrue(it, showsIcon(it, StandardActions.ACTION_SKIP_TO_NEXT))
        }
    }

    @Test
    fun `the mark is what the tap does`() {
        listOf(null, StandardActions.ACTION_PLAY_PAUSE).forEach { action ->
            assertEquals(TransportMark.PAUSE, CenterTapFeedback.mark(action, playing = true))
            assertEquals(TransportMark.PLAY, CenterTapFeedback.mark(action, playing = false))
        }
        assertEquals(TransportMark.PLAY, CenterTapFeedback.mark(StandardActions.ACTION_PLAY, true))
        assertEquals(TransportMark.PAUSE, CenterTapFeedback.mark(StandardActions.ACTION_PAUSE, false))
        assertNull(CenterTapFeedback.mark(StandardActions.ACTION_STOP, true))
        assertNull(CenterTapFeedback.mark(StandardActions.ACTION_OPEN_MENU, false))
    }

    @Test
    fun `only a button that moves when pressed goes without the ring`() {
        assertEquals(
                setOf("expressive", "now_playing", "kitkat"),
                ThemeAppearance.ALLOWED_BASE_FACES.filterNot(CenterTapFeedback::drawsRing).toSet())
    }
}
