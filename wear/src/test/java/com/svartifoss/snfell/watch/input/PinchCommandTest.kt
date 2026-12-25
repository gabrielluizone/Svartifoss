package com.svartifoss.snfell.watch.input

import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.proto.WatchActions
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.assertFalse
import org.junit.Test

class PinchCommandTest {
    private fun assignment(key: String, uri: String? = null) = PinchAssignment(key, uri, null, .1f)

    private fun config(vararg entries: WatchActions.ProtoButtonInfo.Builder) = WatchActions.newBuilder()
            .setVolumeStep(.05f)
            .apply { entries.forEach { addActions(it) } }
            .build()

    private fun read(config: WatchActions) = PinchAssignment.from(config, DoublePinchGesture.buttonInfo())

    @Test
    fun `the pinch and the arm gesture each have their own action`() {
        val both = config(
                DoublePinchGesture.buttonInfo().buildProtoVersion().setActionKey(StandardActions.ACTION_PLAY_PAUSE),
                ArmGesture.buttonInfo().buildProtoVersion().setActionKey(StandardActions.ACTION_SKIP_TO_NEXT))
        assertEquals(StandardActions.ACTION_PLAY_PAUSE, read(both)?.actionKey)
        assertEquals(StandardActions.ACTION_SKIP_TO_NEXT,
                PinchAssignment.from(both, ArmGesture.buttonInfo())?.actionKey)
        assertNull(PinchAssignment.from(config(DoublePinchGesture.buttonInfo().buildProtoVersion()
                .setActionKey(StandardActions.ACTION_PLAY_PAUSE)), ArmGesture.buttonInfo()))
    }

    @Test
    fun `the assignment is read from the entry of the pinch alone`() {
        val swipe = ButtonInfo(false, SwipeGesture.UP, GESTURE_SINGLE_TAP).buildProtoVersion()
                .setActionKey(StandardActions.ACTION_SKIP_TO_NEXT)
        val pinch = DoublePinchGesture.buttonInfo().buildProtoVersion()

        assertNull(read(config()))
        assertNull(read(config(swipe)))
        assertNull(read(config(swipe, pinch.clone())))
        assertNull("None is stored like an action", read(
                config(pinch.clone().setActionKey("com.svartifoss.snfell.actions.NullAction"))))
        assertEquals(
                PinchAssignment(StandardActions.ACTION_PLAY_PAUSE, null, "Play", .05f),
                read(config(swipe, pinch.clone()
                        .setActionKey(StandardActions.ACTION_PLAY_PAUSE).setActionTitle("Play"))))
    }

    @Test
    fun `the watch does its own part where there is no player to do it`() {
        assertEquals(PinchCommand.ChangeVolume(.1f),
                PinchCommand.of(assignment(StandardActions.ACTION_VOLUME_UP)))
        assertEquals(PinchCommand.ChangeVolume(-.1f),
                PinchCommand.of(assignment(StandardActions.ACTION_VOLUME_DOWN)))
        assertEquals(PinchCommand.PlayShortcut("app|https://example.com", null),
                PinchCommand.of(assignment("any.Action", uri = "app|https://example.com")))
        assertEquals(PinchCommand.AskPhone, PinchCommand.of(assignment("com.example.SomePhoneAction")))
    }

    @Test
    fun `previous and next follow what the buttons do for what is playing`() {
        val podcast = TrackButtonJump(backSeconds = 10, forwardSeconds = 30)
        assertEquals(PinchCommand.Jump(30),
                PinchCommand.of(assignment(StandardActions.ACTION_SKIP_TO_NEXT), podcast))
        assertEquals(PinchCommand.Jump(-10),
                PinchCommand.of(assignment(StandardActions.ACTION_SKIP_TO_PREV), podcast))
        assertEquals(PinchCommand.AskPhone,
                PinchCommand.of(assignment(StandardActions.ACTION_SKIP_TO_NEXT)))
        assertEquals(PinchCommand.AskPhone,
                PinchCommand.of(assignment(StandardActions.ACTION_PLAY_PAUSE), podcast))
    }

    @Test
    fun `a pinch that must change track does so in a podcast too`() {
        val next = DoublePinchGesture.buttonInfo().buildProtoVersion()
                .setActionKey(StandardActions.ACTION_SKIP_TO_NEXT)
        val podcast = TrackButtonJump(backSeconds = 10, forwardSeconds = 30)
        // A phone that knows nothing of the choice does not send it.
        assertEquals(PinchCommand.Jump(30), PinchCommand.of(read(config(next.clone()))!!, podcast))
        assertEquals(PinchCommand.AskPhone,
                PinchCommand.of(read(config(next.clone().setFollowsPlayer(false)))!!, podcast))
    }

    /**
     * The player's view model keeps some actions on the watch. One it keeps and this does not
     * know would be sent to a phone that has nothing to run for it, and the pinch would vibrate
     * for nothing. The other way round, a pinch that could work would do nothing.
     */
    @Test
    fun `everything the player keeps on the watch is known here, and nothing else is`() {
        val relative = "src/main/java/com/svartifoss/snfell/watch/view/MusicViewModel.kt"
        val source = listOf(File(relative), File("wear/$relative")).first { it.isFile }.readText()
        val kept = Regex("""StandardActions\.(ACTION_\w+) ->""")
                .findAll(source.substringAfter("private fun executeActionOnWatch(").substringBefore("\n    }"))
                .map { it.groupValues[1] }.toSet() + "ACTION_OPEN_STREAMING_SHORTCUTS"
        assertTrue("Has the sweep gone stale? Found only $kept", kept.size > 8)

        StandardActions::class.java.fields.filter { it.name.startsWith("ACTION_") }.forEach { field ->
            val command = PinchCommand.of(assignment(field.get(null) as String))
            if (field.name in kept) {
                assertNotEquals("${field.name} stays on the watch", PinchCommand.AskPhone, command)
            } else {
                assertEquals("${field.name} runs on the phone", PinchCommand.AskPhone, command)
            }
        }
    }

    /** A stray movement after a pinch must never undo it. */
    @Test
    fun `only actions people run several times in a row are repeated`() {
        assertTrue(assignment(StandardActions.ACTION_SKIP_TO_NEXT).repeatable)
        assertTrue(assignment(StandardActions.ACTION_VOLUME_UP).repeatable)
        for (key in listOf(StandardActions.ACTION_PLAY_PAUSE, StandardActions.ACTION_LIKE,
                StandardActions.ACTION_MUTE, StandardActions.ACTION_SHUFFLE)) {
            assertFalse(key, assignment(key).repeatable)
        }
        assertFalse(assignment(StandardActions.ACTION_SKIP_TO_NEXT, "app|link").repeatable)
    }
}
