package com.svartifoss.snfell.watch.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import timber.log.Timber

/**
 * Opens a screen of the watch app from `adb`, for `tools/baseline-profile/record-watch.sh`.
 *
 * The queue, the menu, the lyrics, the volume, the progress and the layout picker are not
 * exported, so the shell cannot start them itself, and reaching them by touch would mean running
 * whatever the wearer has assigned.
 *
 * ```
 * adb shell am broadcast -n com.svartifoss.snfell/.watch.debug.OpenScreenReceiver \
 *     --es screen queue.QueueActivity
 * ```
 *
 * The screen is the class under `watch.view`. The app has to be in front, since Android does not
 * let it open a screen from the background. Exists in debug builds only (`src/debug`), and its
 * manifest entry requires `DUMP`.
 */
class OpenScreenReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val screen = intent.getStringExtra("screen") ?: return
        try {
            context.startActivity(Intent()
                    .setClassName(context, "com.svartifoss.snfell.watch.view.$screen")
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not open the screen %s", screen)
        }
    }
}
