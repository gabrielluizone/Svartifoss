package com.svartifoss.snfell.watch.view

/** A gesture that only asks when it is made once, and is meant when it is made again soon. */
internal class SecondPress {
    private var askedAt = Long.MIN_VALUE
    private var askedFor: String? = null

    /** True for the second press about [what]. [now] never goes back. */
    fun confirms(what: String?, now: Long): Boolean {
        val asked = askedAt != Long.MIN_VALUE && now - askedAt <= WINDOW_MS && askedFor == what
        askedAt = if (asked) Long.MIN_VALUE else now
        askedFor = what
        return asked
    }

    companion object {
        const val WINDOW_MS = 4_000L
    }
}

/**
 * Whether going back to the start may happen on the first press.
 *
 * In a song it may: nothing is lost by a slip of the finger. In an episode or an audiobook it would
 * lose the listener's place, an hour deep and written down nowhere, for a gesture that is meant to
 * be made without looking. There the first press only asks, and the second one does it.
 */
internal class RestartGuard {
    private val again = SecondPress()

    /**
     * True when this press restarts [track]. [long] is content whose previous button moves inside
     * it, which is how the phone says that it is not a song.
     */
    fun allows(long: Boolean, positionMs: Long, track: String?, now: Long): Boolean =
            !long || positionMs < NOTHING_TO_LOSE_MS || again.confirms(track, now)

    companion object {
        const val NOTHING_TO_LOSE_MS = 30_000L
    }
}
