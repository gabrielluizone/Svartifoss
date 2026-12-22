package com.svartifoss.snfell.config

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.os.Build
import com.svartifoss.snfell.music.MediaBrowserSearch
import timber.log.Timber

/** Asks the package manager for what [DefaultPlayers] decides on. */
object InstalledPlayers {
    /** The media button receiver of each player on this phone, best first. */
    fun list(context: Context): List<ComponentName> = try {
        val packageManager = context.packageManager
        val receivers = packageManager
                .queryBroadcastReceivers(Intent(Intent.ACTION_MEDIA_BUTTON), 0)
                .map { it.activityInfo }
                .distinctBy { it.packageName }
        val launchable = packageManager
                .queryIntentActivities(
                        Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER), 0)
                .mapTo(HashSet()) { it.activityInfo.packageName }
        val publishers = MediaBrowserSearch.browserServiceActions().flatMapTo(HashSet()) { action ->
            packageManager.queryIntentServices(Intent(action), 0).map { it.serviceInfo.packageName }
        }

        val receiverByPackage = receivers.associateBy { it.packageName }
        DefaultPlayers.rank(receivers.map { receiver ->
            PlayerCandidate(
                    packageName = receiver.packageName,
                    preinstalled = receiver.applicationInfo.flags and ApplicationInfo.FLAG_SYSTEM != 0,
                    launchable = receiver.packageName in launchable,
                    category = categoryOf(receiver.applicationInfo),
                    publishesLibrary = receiver.packageName in publishers)
        }).map { ComponentName(it.packageName, receiverByPackage.getValue(it.packageName).name) }
    } catch (e: RuntimeException) {
        // The package manager throws when a reply does not fit a binder transaction. A phone whose
        // players could not be read still gets everything else.
        Timber.w(e, "Could not list the music players")
        emptyList()
    }

    private fun categoryOf(app: ApplicationInfo): PlayerCategory {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return PlayerCategory.UNDECLARED
        return when (app.category) {
            ApplicationInfo.CATEGORY_AUDIO -> PlayerCategory.AUDIO
            ApplicationInfo.CATEGORY_UNDEFINED -> PlayerCategory.UNDECLARED
            else -> PlayerCategory.OTHER
        }
    }
}
