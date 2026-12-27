package com.svartifoss.snfell.common

/** Keep the two text fields separate. A vertical bar is valid in either one. */
data class LyricsLookupKey(val title: String, val artist: String, val durationSec: Long) {
    companion object {
        /** Both devices group small duration changes by the second used for the lookup. */
        fun fromMillis(title: String?, artist: String?, durationMs: Long) =
                LyricsLookupKey(title.orEmpty(), artist.orEmpty(), durationMs / 1000)
    }
}
