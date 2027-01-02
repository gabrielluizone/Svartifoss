package com.svartifoss.snfell.config.buttons

import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_PLAY_PAUSE
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_NEXT
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_SKIP_TO_PREV
import com.svartifoss.snfell.common.actions.StandardActions.ACTION_VOLUME_UP
import com.svartifoss.snfell.config.buttons.PlaybackIconChoice.Selection
import com.svartifoss.snfell.config.buttons.PlayerControls.Press
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackIconChoiceTest {
    private val left = PlaybackIconChoice(ACTION_SKIP_TO_PREV,
            listOf(Press(ACTION_SKIP_TO_PREV), Press(ACTION_VOLUME_UP), Press(ACTION_SKIP_TO_NEXT)), "mine")
    private val center = PlaybackIconChoice(ACTION_PLAY_PAUSE, listOf(Press(null), Press("quick")), null)
    private val right = PlaybackIconChoice(ACTION_SKIP_TO_NEXT,
            listOf(Press(ACTION_SKIP_TO_NEXT, followsPlayer = false, usePlayerIcon = true)), null)

    @Test
    fun bulkChangePreservesEachButtonsCommandsAndFollowSetting() {
        val before = listOf(left, center, right)
        assertEquals(Selection.UNAVAILABLE, PlaybackIconChoice.selection(emptyList()))
        assertEquals(Selection.SOME, PlaybackIconChoice.selection(before))
        val cleared = before.map { it.useAndroid(false) }
        assertEquals(Selection.NONE, PlaybackIconChoice.selection(cleared))
        assertFalse(cleared.last().presses.first().followsPlayer)
        assertEquals(right, cleared.last().useAndroid(true))
        assertEquals(Selection.SOME, PlaybackIconChoice.selection(listOf(left.useAndroid(true), center, right)))
        val after = before.map { it.useAndroid(true) }
        assertEquals(Selection.ALL, PlaybackIconChoice.selection(after))
        assertEquals(right, after.last())
        assertEquals(listOf(true, false, true), after.first().presses.map { it.usePlayerIcon })
        assertEquals(left, after.first().useAndroid(false))
        assertEquals("mine", after.first().customUri)
        assertEquals(Press("quick"), after[1].presses[1])
    }

    @Test
    fun topAndBottomOnlyAppearForPlaybackOnSinglePress() {
        fun zone(tap: String?) = PlaybackIconChoice(null, listOf(
                Press(tap), Press(ACTION_SKIP_TO_NEXT), Press(ACTION_SKIP_TO_PREV)), null)
        for (key in listOf(null, ACTION_VOLUME_UP, "queue", "lyrics")) {
            val extra = zone(key)
            assertFalse(extra.visible)
            assertEquals(extra, extra.useAndroid(true))
        }
        for (key in listOf(ACTION_SKIP_TO_NEXT, ACTION_SKIP_TO_PREV, ACTION_PLAY, ACTION_PAUSE, ACTION_PLAY_PAUSE)) {
            val extra = zone(key)
            assertTrue(extra.visible)
            assertTrue(extra.useAndroid(true).android)
        }
        assertFalse(left.copy(presses = listOf(Press(ACTION_VOLUME_UP))).visible)
        assertTrue(center.visible)
        assertTrue(center.copy(presses = listOf(Press(ACTION_PLAY_PAUSE))).visible)
        assertFalse(center.copy(presses = listOf(Press("queue"))).visible)
        assertTrue(right.visible)
        assertTrue(right.android)
    }

    @Test
    fun bottomPlayCanOptInEvenIfThePreviousAssignmentDisabledFollowing() {
        val other = Press("actions")
        val before = PlaybackIconChoice(null, listOf(Press(ACTION_PLAY, false), other), "mine")
        assertTrue(before.visible)
        assertFalse(before.android)
        val selected = before.useAndroid(true)
        assertTrue(selected.android)
        assertEquals(listOf(Press(ACTION_PLAY, false, true), other), selected.presses)
        assertEquals("mine", selected.customUri)
        assertEquals(before, selected.useAndroid(false))
    }

    @Test
    fun selectingManualIconsNeverChangesTheGesturePolicy() {
        val custom = left.useAndroid(true).manual("new")
        assertFalse(custom.android)
        assertTrue(custom.visible)
        assertEquals(left.presses, custom.presses)
        assertEquals("new", custom.customUri)
        assertNull(custom.manual(null).customUri)
        assertEquals(listOf(Press(ACTION_SKIP_TO_NEXT, false)), right.manual("static").presses)
        assertEquals(center, center.useAndroid(false))
        assertEquals(Press(ACTION_PLAY_PAUSE), center.manual("play").presses.first())
        assertEquals(center.presses[1], center.manual("play").presses[1])
    }

    @Test
    fun aColorStaysWithTheButtonWhateverItsIconComesFrom() {
        val red = IconInk(0xFFE5484D.toInt())
        val colored = left.withInk(red)
        assertEquals(red, colored.useAndroid(true).ink)
        assertEquals(red, colored.manual(null).ink)
        assertEquals(red, colored.manual("other").ink)
        assertEquals(left, colored.withInk(null))
        assertEquals("an empty button has to say what it is to keep a color",
                ACTION_PLAY_PAUSE, center.withInk(red).presses.first().actionKey)
        assertEquals(center, center.withInk(null))
    }
}
