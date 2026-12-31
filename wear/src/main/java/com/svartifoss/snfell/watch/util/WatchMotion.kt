package com.svartifoss.snfell.watch.util

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * What may move on the watch right now.
 *
 * Two different requests arrive here, and they ask for different things. "Remove animations" (the
 * accessibility setting, and the animator scale behind it) asks for no motion that is only there to
 * look good. A long title that scrolls is how the rest of it gets read, so that one stays - the
 * same line Compose's own marquee draws. **Battery saver** asks for as few frames as possible, so
 * there the titles stand still too and end in an ellipsis.
 *
 * Compose's own animations already follow the animator scale. The loops this app drives frame by
 * frame never did, and nothing followed battery saver at all: Android stopped switching animations
 * off in that mode, so an app has to ask.
 *
 * What says "loading" keeps moving either way: bars that stand still look like a screen that hung.
 *
 * Both values are snapshot state, so a composition that reads one is told when it changes. Views
 * read them while drawing: a loop that finds them false draws a still frame and asks for no more.
 */
object WatchMotion {

    /** The system's battery saver is on. */
    var batterySaver: Boolean by mutableStateOf(false)
        private set

    private var animationsRemoved: Boolean by mutableStateOf(false)

    /** Motion that says nothing: a wave travelling along a bar, a cookie turning, dancing bars. */
    val decoration: Boolean get() = !batterySaver && !animationsRemoved

    /**
     * A volume, seek or quick-panel overlay covers the player face, which is then GONE. Compose
     * keeps the frame clock running for a hidden view while its activity is started, so a face's
     * decoration loop would ask for every frame with nothing visible. Set by the player activity.
     */
    var faceObscured: Boolean by mutableStateOf(false)

    /** [decoration] for the player face itself: also off while an overlay covers it. */
    val faceDecoration: Boolean get() = decoration && !faceObscured

    /** Called once, from the application: both settings are followed for the process's life. */
    fun start(context: Context) {
        val app = context.applicationContext
        val power = app.getSystemService(Context.POWER_SERVICE) as? PowerManager
        fun readPower() {
            batterySaver = power?.isPowerSaveMode == true
        }
        fun readAnimations() {
            // Read from the setting, as Compose does. ValueAnimator keeps its own copy, which a
            // process only receives together with its first window.
            animationsRemoved = Settings.Global.getFloat(
                    app.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }
        readPower()
        readAnimations()
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = readPower()
        }, IntentFilter(PowerManager.ACTION_POWER_SAVE_MODE_CHANGED),
                ContextCompat.RECEIVER_NOT_EXPORTED)
        app.contentResolver.registerContentObserver(
                Settings.Global.getUriFor(Settings.Global.ANIMATOR_DURATION_SCALE), false,
                object : ContentObserver(Handler(Looper.getMainLooper())) {
                    override fun onChange(selfChange: Boolean) = readAnimations()
                })
    }
}
