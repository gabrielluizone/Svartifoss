package com.svartifoss.snfell.common

/** The same revision accompanies both transports; receivers strip this from user preferences. */
object WatchPreferenceSyncProtocol {
    const val SEQUENCE_KEY = "__svartifoss_preferences_sequence"

    /**
     * The whole snapshot as one compressed [WatchPreferenceMessage], in place of one DataMap entry
     * per preference. Only sent once every watch heard from has said it reads it
     * (`WatchInfo.compactPreferences`). [SEQUENCE_KEY] stays beside it in the clear, so the item is
     * ordered like any other.
     */
    const val COMPACT_KEY = "__svartifoss_preferences_compact"
}
