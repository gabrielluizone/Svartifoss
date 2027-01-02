package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class CenterLongPressActionTest {

    @Test
    fun `explicit values are honoured`() {
        assertEquals(CenterLongPressAction.QUEUE, CenterLongPressAction.resolve("queue"))
        assertEquals(CenterLongPressAction.FACES, CenterLongPressAction.resolve("faces"))
        assertEquals(CenterLongPressAction.RESTART, CenterLongPressAction.resolve("restart"))
        assertEquals(CenterLongPressAction.LIKE, CenterLongPressAction.resolve("like"))
        assertEquals(CenterLongPressAction.NONE, CenterLongPressAction.resolve("none"))
    }

    /**
     * The gesture was inert for almost everyone before this existed (its predecessor boolean was
     * off by default), so the picker is free to claim the unset state.
     */
    @Test
    fun `an unset value opens the face picker`() {
        assertEquals(CenterLongPressAction.FACES, CenterLongPressAction.resolve(null))
        assertEquals(CenterLongPressAction.FACES, CenterLongPressAction.resolve(""))
    }

    /**
     * A value from a newer build (or a corrupt one) must not disable the gesture - performing the
     * default action is recoverable, a dead gesture reads as a broken app.
     */
    @Test
    fun `an unparseable value falls back to the default action, not to none`() {
        assertEquals(CenterLongPressAction.FACES, CenterLongPressAction.resolve("something_new"))
    }

    @Test
    fun `values are case and whitespace tolerant, as an imported backup can carry either`() {
        assertEquals(CenterLongPressAction.QUEUE, CenterLongPressAction.resolve("  QUEUE "))
    }

    /** A watch app from before the hold took any action must go on doing what the phone shows. */
    @Test
    fun `an older watch is told the action both playback states have`() {
        val known = mapOf(
                StandardActions.ACTION_OPEN_FACE_PICKER to CenterLongPressAction.FACES,
                StandardActions.ACTION_OPEN_PLAYLIST_MENU to CenterLongPressAction.QUEUE,
                StandardActions.ACTION_RESTART to CenterLongPressAction.RESTART,
                StandardActions.ACTION_LIKE to CenterLongPressAction.LIKE,
                "com.svartifoss.snfell.actions.NullAction" to CenterLongPressAction.NONE)
        assertEquals(CenterLongPressAction.entries.toSet(), known.values.toSet())
        for ((key, action) in known) {
            assertEquals(action, CenterLongPressAction.resolve(CenterLongPressAction.settingFor(key, key)))
        }
    }

    @Test
    fun `an older watch keeps what it does when the setting cannot say it`() {
        assertNull(CenterLongPressAction.settingFor(
                StandardActions.ACTION_OPEN_LYRICS, StandardActions.ACTION_OPEN_LYRICS))
        assertNull(CenterLongPressAction.settingFor(
                StandardActions.ACTION_LIKE, StandardActions.ACTION_OPEN_FACE_PICKER))
        assertNull(CenterLongPressAction.settingFor(
                StandardActions.ACTION_LIKE, StandardActions.ACTION_OPEN_LYRICS))
    }
}
