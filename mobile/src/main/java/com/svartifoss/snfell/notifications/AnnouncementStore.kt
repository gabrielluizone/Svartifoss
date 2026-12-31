package com.svartifoss.snfell.notifications

import android.annotation.SuppressLint
import android.content.Context
import android.content.SharedPreferences
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The announcements this phone has received, for the bell in the toolbar and the window it opens.
 *
 * They stay on this phone. The file is private and separate from the default preferences, which are
 * mirrored to the watch, and no backup includes it.
 */
object AnnouncementStore {
    private const val PREFS = "announcement_history"
    private const val KEY = "announcements"

    private val state = MutableStateFlow<List<Announcement>>(emptyList())
    private var loaded = false

    /** The history, newest first, and every change to it while somebody is looking. */
    fun history(context: Context): StateFlow<List<Announcement>> {
        load(context)
        return state
    }

    fun find(context: Context, id: String): Announcement? =
            history(context).value.firstOrNull { it.id == id }

    /**
     * Keeps [announcement]. Written before this returns: a push starts the process only for itself,
     * and Android may end it as soon as the service is done.
     */
    @SuppressLint("ApplySharedPref")
    @Synchronized
    fun record(context: Context, announcement: Announcement) {
        load(context)
        val next = AnnouncementHistory.add(state.value, announcement)
        if (next === state.value) return
        prefs(context).edit().putString(KEY, AnnouncementHistory.encode(next)).commit()
        state.value = next
    }

    @Synchronized
    fun markAllRead(context: Context) {
        load(context)
        val next = AnnouncementHistory.markAllRead(state.value)
        if (next === state.value) return
        prefs(context).edit().putString(KEY, AnnouncementHistory.encode(next)).apply()
        state.value = next
    }

    @Synchronized
    private fun load(context: Context) {
        if (loaded) return
        state.value = AnnouncementHistory.decode(prefs(context).getString(KEY, null))
        loaded = true
    }

    private fun prefs(context: Context): SharedPreferences =
            context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
}
