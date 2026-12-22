package com.svartifoss.snfell.watch.util

import android.app.Activity
import android.app.Application
import android.os.Bundle
import java.lang.ref.WeakReference
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * The one of this app's screens the user is looking at, if any.
 *
 * For the few things that have to be shown from code with no screen of its own - a reply from the
 * phone arriving in a listener service, seconds after the screen that asked for it closed itself.
 * Starting an activity from the application context there would need a new task, which on a watch
 * means either a refusal (nothing of this app is visible) or, worse, the player's task being
 * brought forward over whatever the user had moved on to. Starting it from the screen that is
 * actually in front does neither: it lands in that screen's task, and when there is none, nothing
 * is shown.
 *
 * Process-wide and main-thread only, like the callbacks that feed it.
 */
object FrontActivity : Application.ActivityLifecycleCallbacks {
    private var resumed: WeakReference<Activity>? = null
    private var startedCount = 0
    private val _anyVisible = MutableStateFlow(false)

    /**
     * Whether any screen of this app is showing, the always-on display included: a started
     * activity, not a resumed one. A new screen starts before the one it covers stops, so moving
     * between two of them never reads as closed.
     */
    val anyVisible: StateFlow<Boolean> = _anyVisible

    /** Told when [current] changes. There is one listener, the double pinch. */
    var onChange: (() -> Unit)? = null

    fun register(application: Application) {
        application.registerActivityLifecycleCallbacks(this)
    }

    /** Null while none of this app's screens is in front, or the one that was is closing. */
    fun current(): Activity? = resumed?.get()?.takeIf { !it.isFinishing && !it.isDestroyed }

    override fun onActivityResumed(activity: Activity) {
        resumed = WeakReference(activity)
        onChange?.invoke()
    }

    override fun onActivityPaused(activity: Activity) {
        if (resumed?.get() !== activity) return
        resumed = null
        onChange?.invoke()
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

    override fun onActivityStarted(activity: Activity) {
        startedCount++
        _anyVisible.value = true
    }

    override fun onActivityStopped(activity: Activity) {
        startedCount = (startedCount - 1).coerceAtLeast(0)
        _anyVisible.value = startedCount > 0
    }

    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
