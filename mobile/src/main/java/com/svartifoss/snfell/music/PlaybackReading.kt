package com.svartifoss.snfell.music

/** One reading of a session, with the position as it was at [atRealtimeMs]. */
data class PlaybackReading(
        /** Artist and title. */
        val trackKey: String,
        val positionMs: Long,
        /** 0 when it is not known. */
        val durationMs: Long,
        val playing: Boolean,
        val speed: Float,
        val atRealtimeMs: Long,
        /** Confirmed as a live stream, which has no end but a change (`MusicState.live`). */
        val live: Boolean = false
) {
    /** Where this reading says playback is at [nowRealtimeMs]. */
    fun positionAt(nowRealtimeMs: Long): Long {
        if (!playing) return positionMs
        val elapsed = (nowRealtimeMs - atRealtimeMs).coerceAtLeast(0L)
        return positionMs + (elapsed * effectiveSpeed()).toLong()
    }

    /** Real time until the track ends, from [nowRealtimeMs]; null when its length is unknown. */
    fun timeLeftMs(nowRealtimeMs: Long): Long? {
        if (durationMs <= 0L) return null
        val left = (durationMs - positionAt(nowRealtimeMs)).coerceAtLeast(0L)
        return (left / effectiveSpeed()).toLong()
    }

    private fun effectiveSpeed(): Float = if (speed > 0f) speed else 1f
}
