package com.svartifoss.snfell.watch.util

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.ExpressiveWindows
import com.svartifoss.snfell.watch.config.PreferencesBus

/**
 * Which parts of Material 3 Expressive the windows wear now, for the whole app.
 *
 * Snapshot state, like [WatchMotion]: the phone can change it while a window is open.
 */
object WindowPieces {

    var current: ExpressiveWindows by mutableStateOf(ExpressiveWindows.OFF)
        internal set

    /** Called once, from the application, when the preferences are there to read. */
    fun start() = PreferencesBus.observeForever { preferences ->
        current = ExpressiveWindows.read { Preferences.getBoolean(preferences, it) }
    }
}
