package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.MediaActionIcons
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.music.PlayerButtons.Button
import com.svartifoss.snfell.music.PlayerButtons.Role

/** One drawing of a player: a flat white PNG, and the key it is sent under. */
class PlayerIcon(
        val png: ByteArray,
        /** It is from a button of the session. One from the notification is preferred. */
        val fromSession: Boolean = false
) {
    val key: String = MediaActionIcons.keyFor(png)
}

/**
 * What one player draws on its playback buttons. Each drawing is kept from the first time it is
 * seen, and only replaced when the player shows another one in its place.
 *
 * A player shows play or pause, never both, and its notification changes a moment after the music
 * does. Asked again at every pause, it had no drawing for the new state yet, and the watch showed
 * its own icon for about a second each time.
 */
class PlayerIconMemory(known: Map<Button, PlayerIcon> = emptyMap()) {
    private class Seen(val png: ByteArray, val playing: Boolean, val sinceMs: Long)

    private val icons = LinkedHashMap(known)
    private var seen: Seen? = null

    val known: Map<Button, PlayerIcon> get() = icons

    /**
     * Looks at one [row] of buttons and keeps what is new in it.
     *
     * @param playing null while the player is neither playing nor paused, for example loading
     * @param fromSession the row is made of the session's own buttons, which never replace a
     *   drawing from the notification
     * @param png the drawing of the button at this place in the row
     * @return whether anything has changed
     */
    fun learn(
            row: List<Button>,
            playing: Boolean?,
            nowMs: Long,
            fromSession: Boolean = false,
            png: (Int) -> ByteArray?
    ): Boolean {
        val both = PLAY in row && PAUSE in row
        if (!fromSession && PLAY !in row && PAUSE !in row) seen = null
        val done = HashSet<Button>()
        var changed = false
        PlayerButtons.placed(row).forEachIndexed { index, button ->
            val isPlay = button == PLAY || button == PAUSE
            if (button.role == Role.OTHER || button.role == Role.SECONDS) return@forEachIndexed
            if (isPlay && fromSession) return@forEachIndexed
            val drawing = png(index)?.takeIf { it.isNotEmpty() } ?: return@forEachIndexed
            val mark = if (isPlay && !both) playOrPause(button, drawing, playing, nowMs) else button
            if (mark != null && done.add(mark) && keep(mark, drawing, fromSession)) changed = true
        }
        return changed
    }

    /** How long until the same row says more than it does now, or null when it has said it all. */
    fun settlesInMs(nowMs: Long): Long? {
        val shown = seen ?: return null
        if (PLAY.isDrawnAs(shown.png) || PAUSE.isDrawnAs(shown.png)) return null
        return (shown.sinceMs + SETTLED_MS - nowMs).takeIf { it > 0 }
    }

    /**
     * The drawings for the buttons in [wanted], by the action they belong to. Play and pause come
     * together when any of the three play actions is wanted, so that a pause changes nothing here.
     */
    fun forActions(wanted: Set<String>, jump: TrackButtonJump?): Map<String, PlayerIcon> = buildMap {
        for ((action, marks) in marksOf(wanted, jump)) {
            marks.firstNotNullOfOrNull(icons::get)?.let { put(action, it) }
        }
    }

    /** Whether the notification has given all of them, so there is no need to look any further. */
    fun isComplete(wanted: Set<String>, jump: TrackButtonJump?): Boolean =
            marksOf(wanted, jump).values.all { marks -> marks.any { icons[it]?.fromSession == false } }

    /** A forced change of track never shows a jump, nor a jump of ten seconds one of thirty. */
    private fun marksOf(wanted: Set<String>, jump: TrackButtonJump?): Map<String, List<Button>> = buildMap {
        if (wanted.any { it in PLAY_ACTIONS }) {
            put(StandardActions.ACTION_PLAY, listOf(PLAY))
            put(StandardActions.ACTION_PAUSE, listOf(PAUSE))
        }
        if (StandardActions.ACTION_SKIP_TO_PREV in wanted) {
            put(StandardActions.ACTION_SKIP_TO_PREV, if (jump == null) listOf(Button(Role.PREVIOUS))
                    else listOf(Button(Role.BACK, jump.backSeconds), Button(Role.BACK)))
        }
        if (StandardActions.ACTION_SKIP_TO_NEXT in wanted) {
            put(StandardActions.ACTION_SKIP_TO_NEXT, if (jump == null) listOf(Button(Role.NEXT))
                    else listOf(Button(Role.FORWARD, jump.forwardSeconds), Button(Role.FORWARD)))
        }
    }

    /**
     * Whether [png] is the drawing of play or of pause, or null while nobody can tell.
     *
     * A label that goes with the state settles it at once. Many players have one label for both,
     * "Play/Pause", and there only the state tells. It is believed after the drawing has stayed the
     * same for a moment, since right after a change the notification still shows the one from before.
     */
    private fun playOrPause(label: Button, png: ByteArray, playing: Boolean?, nowMs: Long): Button? {
        if (playing == null) return null
        val shown = seen?.takeIf { it.playing == playing && it.png.contentEquals(png) }
                ?: Seen(png, playing, nowMs).also { seen = it }
        val stayedMs = nowMs - shown.sinceMs
        val due = if (playing) PAUSE else PLAY
        val other = if (playing) PLAY else PAUSE
        if (other.isDrawnAs(png)) {
            // The one from before. Unless it stays, against the label: then it was learned wrong.
            if (label != due || stayedMs < MISTAKEN_MS) return null
            icons.remove(other)
            return due
        }
        return due.takeIf { label == due || stayedMs >= SETTLED_MS }
    }

    private fun Button.isDrawnAs(png: ByteArray) = icons[this]?.png?.contentEquals(png) == true

    private fun keep(mark: Button, png: ByteArray, fromSession: Boolean): Boolean {
        val held = icons[mark]
        if (held != null) {
            if (fromSession && !held.fromSession) return false
            if (held.fromSession == fromSession && held.png.contentEquals(png)) return false
        }
        icons[mark] = PlayerIcon(png, fromSession)
        return true
    }

    companion object {
        private val PLAY = Button(Role.PLAY)
        private val PAUSE = Button(Role.PAUSE)

        private val PLAY_ACTIONS = setOf(StandardActions.ACTION_PLAY, StandardActions.ACTION_PAUSE,
                StandardActions.ACTION_PLAY_PAUSE)

        /** Every action that can show a drawing of the player's. */
        val ALL_ACTIONS = PLAY_ACTIONS +
                setOf(StandardActions.ACTION_SKIP_TO_PREV, StandardActions.ACTION_SKIP_TO_NEXT)

        const val SETTLED_MS = 2_000L
        const val MISTAKEN_MS = 10_000L
    }
}
