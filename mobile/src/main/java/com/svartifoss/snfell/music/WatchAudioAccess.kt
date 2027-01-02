package com.svartifoss.snfell.music

import android.content.Context
import android.content.Intent
import android.net.Uri

/**
 * The access behind [PhoneAudioOutputs]. Android gives it to the app of a watch the person picked
 * in a window of the system ([CompanionLink.AUDIO_OUTPUT]), and takes it back when that link is
 * removed.
 */
internal object WatchAudioAccess {
    /** From Android 15 on, on a phone that has the window to pick a device in. */
    fun offered(context: Context): Boolean = CompanionLink.AUDIO_OUTPUT.offered(context)

    /** Where Android switches the access itself on and off. */
    fun settings(context: Context): Intent = Intent("android.settings.REQUEST_MEDIA_ROUTING_CONTROL")
            .setData(Uri.fromParts("package", context.packageName, null))

    /** Whether the person has it on. After the link is removed Android keeps the access itself
     *  until the app leaves the screen, so the link is what tells. */
    fun isOn(context: Context): Boolean =
            CompanionLink.AUDIO_OUTPUT.exists(context) && PhoneAudioOutputs.allowed(context)
}
