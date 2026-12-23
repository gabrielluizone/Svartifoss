package com.svartifoss.snfell.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.svartifoss.snfell.view.settings.dev.buildMediaSessionsReport

/**
 * Debug builds only. Writes the Developer report about the open media sessions to the log, so it
 * can be read without touching the phone.
 *
 *     adb shell am broadcast -n com.svartifoss.snfell/.debug.MediaSessionsReportReceiver
 *     adb logcat -d -s MediaSessions
 */
class MediaSessionsReportReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        buildMediaSessionsReport(context).lines().forEach { Log.i("MediaSessions", it) }
    }
}
