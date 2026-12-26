package com.svartifoss.snfell.watch.util

import androidx.activity.ComponentActivity
import androidx.wear.ambient.AmbientLifecycleObserver
import com.svartifoss.snfell.watch.input.PinchGestures

/**
 * Closes a screen that was opened over the player once the watch goes to its always-on display.
 *
 * What belongs there is the song that is playing, not the menu or the queue somebody was in when
 * their wrist went down. Those screens have no always-on form, so Wear OS showed them blurred behind
 * a large clock for as long as the watch stayed dark, and the menu was still there when the wrist
 * came up again. With the screen gone the player below it is in front, and it draws the display the
 * user chose.
 *
 * It is not for the lyrics, which have an always-on form of their own, nor for a screen with work
 * under way, such as the pinch calibration.
 */
fun ComponentActivity.giveWayInAmbient(close: () -> Unit) {
    lifecycle.addObserver(AmbientLifecycleObserver(
            this, object : AmbientLifecycleObserver.AmbientLifecycleCallback {
                override fun onEnterAmbient(ambientDetails: AmbientLifecycleObserver.AmbientDetails) {
                    PinchGestures.refresh()
                    close()
                }
            }))
}
