package com.svartifoss.snfell.view.settings

import android.content.ComponentName
import android.content.Context
import android.media.session.MediaSessionManager
import androidx.appcompat.app.AlertDialog
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.config.InstalledPlayers
import com.svartifoss.snfell.music.TrackButtonChoices
import com.svartifoss.snfell.music.TrackButtonMode
import com.svartifoss.snfell.view.applySvtfsDialogStyling

/** Lets the user correct, app by app, what previous and next do on the watch. */
internal object TrackButtonsDialog {
    fun show(context: Context) {
        val choices = TrackButtonChoices.read(stored(context))
        val apps = InstalledPlayers.everyPlayer(context, also = choices.keys + playersOpenNow(context))
        AlertDialog.Builder(context)
                .setTitle(R.string.setting_track_buttons)
                .setItems(apps.map {
                    "${it.label} · ${context.getString(nameOf(choices[it.packageName]))}"
                }.toTypedArray()) { _, index ->
                    pick(context, apps[index], choices[apps[index].packageName])
                }
                .show()
    }

    private fun pick(context: Context, app: InstalledPlayers.App, current: TrackButtonMode?) {
        val modes = listOf(null) + TrackButtonMode.entries
        AlertDialog.Builder(context)
                .setTitle(app.label)
                .setSingleChoiceItems(
                        modes.map { context.getString(nameOf(it)) }.toTypedArray(),
                        modes.indexOf(current)) { dialog, index ->
                    PreferenceManager.getDefaultSharedPreferences(context).edit()
                            .putStringSet(TrackButtonChoices.PREFERENCE_KEY,
                                    TrackButtonChoices.with(stored(context), app.packageName, modes[index]))
                            .apply()
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
                .applySvtfsDialogStyling()
    }

    private fun stored(context: Context): Set<String> =
            PreferenceManager.getDefaultSharedPreferences(context)
                    .getStringSet(TrackButtonChoices.PREFERENCE_KEY, null).orEmpty()

    /** An app can play without announcing itself as a player in any way. */
    private fun playersOpenNow(context: Context): List<String> = try {
        context.getSystemService(MediaSessionManager::class.java)
                .getActiveSessions(ComponentName(context, NotificationService::class.java))
                .map { it.packageName }
    } catch (_: SecurityException) {
        emptyList()
    }

    private fun nameOf(mode: TrackButtonMode?): Int = when (mode) {
        null -> R.string.track_buttons_automatic
        TrackButtonMode.TRACKS -> R.string.track_buttons_tracks
        TrackButtonMode.SPEECH -> R.string.track_buttons_speech
        TrackButtonMode.VIDEO -> R.string.track_buttons_video
    }
}
