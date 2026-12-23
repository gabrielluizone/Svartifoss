package com.svartifoss.snfell.music

/**
 * Lowers the volume over the last minute of the sleep timer, so the music does not stop all at
 * once, and puts it back afterwards, so the next song is not silent.
 *
 * Whoever turns the volume meanwhile is awake: from then on it is theirs, and this timer does not
 * touch it again.
 */
class SleepFade(
        /** The volume step the phone is at. */
        private val volume: () -> Int,
        private val setVolume: (Int) -> Unit
) {
    private var from = 0

    /** The step last asked for, or null while nothing has been lowered. */
    private var asked: Int? = null

    /** Whether somebody turned the volume since the fade began. */
    var takenOver = false
        private set

    /** To be called now and then during the last [LENGTH_MS], with the time that is left. */
    fun step(leftMs: Long) {
        if (takenOver) return
        val now = volume()
        val expected = asked
        if (expected == null) {
            from = now
        } else if (now != expected) {
            asked = null
            takenOver = true
            return
        }
        val level = levelAt(leftMs, from)
        if (level != now) setVolume(level)
        asked = level
    }

    /** The timer is over, or was changed: gives back what it took and is ready for the next. */
    fun finish() {
        val expected = asked
        asked = null
        takenOver = false
        if (expected != null && expected != from && volume() == expected) setVolume(from)
    }

    companion object {
        const val LENGTH_MS = 60_000L

        /** How often [step] is due. A phone has some fifteen steps, so more often is no smoother. */
        const val STEP_MS = 1_000L

        /** The step for [leftMs] to go. It ends on the lowest one that can still be heard: the
         *  silence after it is the pause. */
        fun levelAt(leftMs: Long, from: Int): Int {
            if (from <= 1 || leftMs >= LENGTH_MS) return from
            val level = (from * leftMs.coerceAtLeast(0L) + LENGTH_MS - 1) / LENGTH_MS
            return level.toInt().coerceIn(1, from)
        }
    }
}
