package com.svartifoss.snfell.config

import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.net.Uri
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.common.CommPaths
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import timber.log.Timber

/**
 * Restoring a backup file, for the two places that offer it: Settings → Data & support and the
 * welcome screen of a new install. Each keeps its own messages; what a restore does is here.
 */
object ConfigImport {

    /** Reads [uri] and imports it into [preferences]. Throws when the file cannot be read or is
     *  not a backup this app can restore, and then nothing has been written. */
    fun importFrom(context: Context, preferences: SharedPreferences, uri: Uri): Set<ConfigBackupSection> {
        val text = context.contentResolver.openInputStream(uri)?.use {
            it.readBytes().toString(Charsets.UTF_8)
        } ?: throw java.io.IOException("Could not open input stream")
        return ConfigBackup.import(context, preferences, JSONObject(text))
    }

    /**
     * The button/action-list transmitters only push to the watch when their DataItem is missing
     * (ButtonConfigTransmitter/ActionListTransmitter.resendIfNeeded). If either of those sections
     * was imported, the items still hold the OLD config, so the watch would keep the old buttons
     * until each config was hand-edited and re-saved. This clears them so the transmitters re-send
     * the imported config after the restart. Call it, and wait for it, before [restartApp], so the
     * clear is not cut short by the process exit; a missing or disconnected watch no-ops.
     */
    suspend fun clearWatchConfigIfNeeded(context: Context, importedSections: Set<ConfigBackupSection>) {
        if (ConfigBackupSection.BUTTONS !in importedSections &&
                ConfigBackupSection.ACTIONS !in importedSections) return
        try {
            val dataClient = Wearable.getDataClient(context)
            for (path in listOf(
                    CommPaths.DATA_PLAYING_ACTION_CONFIG,
                    CommPaths.DATA_STOPPING_ACTION_CONFIG,
                    CommPaths.DATA_LIST_ITEMS
            )) {
                dataClient.deleteDataItems(Uri.parse("wear://*$path")).await()
            }
        } catch (e: Exception) {
            Timber.w(e, "Could not clear watch config DataItems after import")
        }
    }

    /** Starts the app again from its launcher screen, so every part reads the restored settings. */
    fun restartApp(context: Context) {
        val appContext = context.applicationContext
        val intent = appContext.packageManager.getLaunchIntentForPackage(appContext.packageName)
        intent?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
        appContext.startActivity(intent)
        Runtime.getRuntime().exit(0)
    }
}
