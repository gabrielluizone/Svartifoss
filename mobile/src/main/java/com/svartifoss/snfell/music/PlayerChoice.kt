package com.svartifoss.snfell.music

/**
 * The session the user picked on the watch's list of open players, and for how long the pick holds.
 *
 * Without a pick the watch follows whatever plays. A pick is usually a *paused* player, chosen
 * while another one is still playing, so "the playing session wins" would undo it at once. It holds
 * until something says the user has moved on:
 *
 * - the picked player is gone;
 * - another player **starts** after the pick. Those already playing at that moment ([tolerated]) do
 *   not count, or the pick would never survive the case it exists for. Once the picked player has
 *   played, none is tolerated any more: whatever plays instead of it was started since;
 * - nobody pressed play on it for [UNUSED_AFTER_MS] while another player went on. A pick that led
 *   nowhere must not leave the watch showing a paused track over the music for the rest of the day.
 *
 * Pausing the picked player does not end the pick. Pure, pinned by `PlayerChoiceTest`.
 */
internal data class PlayerChoice<T : Any>(
        val session: T,
        val madeAtMs: Long,
        val tolerated: Set<T>,
        val hasPlayed: Boolean = false
) {
    /** The pick after looking at the sessions again, or null when it no longer holds. */
    fun next(alive: Set<T>, playing: Set<T>, nowMs: Long): PlayerChoice<T>? {
        if (session !in alive) return null
        if (session in playing) return copy(tolerated = emptySet(), hasPlayed = true)
        val others = playing - session
        return when {
            others.isEmpty() -> this
            others.any { it !in tolerated } -> null
            nowMs - madeAtMs >= UNUSED_AFTER_MS -> null
            else -> this
        }
    }

    companion object {
        const val UNUSED_AFTER_MS = 10 * 60_000L
    }
}

/** One player on the watch's list. [T] is what identifies its session. */
internal data class OpenPlayer<T : Any>(
        val session: T,
        val packageName: String,
        val title: String,
        val playing: Boolean,
        /** Whether the watch is controlling this one now. */
        val controlled: Boolean
)

internal object OpenPlayers {
    /**
     * The sessions worth offering, in the order to offer them: the one being controlled, those
     * playing, then the rest as the system gave them, which is the most recently active first.
     *
     * A session with no track to name, not even in its queue, and that is not playing is left out:
     * browsers and players keep such sessions around, and picking one would show an empty player.
     * An app with two sessions on the same track (Retro Music publishes one for its library) is one
     * player to the user, so only the first of them in that order stays.
     */
    fun <T : Any> offer(sessions: List<OpenPlayer<T>>): List<OpenPlayer<T>> = sessions
            .filter { it.playing || it.title.isNotBlank() }
            .sortedBy { if (it.controlled) 0 else if (it.playing) 1 else 2 }
            .distinctBy { it.packageName to it.title }
}
