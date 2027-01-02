package com.svartifoss.snfell.watch.screenshots

import android.app.Activity
import android.app.Application
import android.os.Bundle

/** The emulator has no phone, and the notice about it came over the pictures. */
internal object NoNotice : Application.ActivityLifecycleCallbacks {
    private var on = false
    fun start(app: Application) { if (!on) { on = true; app.registerActivityLifecycleCallbacks(this) } }
    override fun onActivityCreated(activity: Activity, state: Bundle?) {
        if (activity.javaClass.name.contains("PhoneAppNotice")) { activity.finish(); activity.overridePendingTransition(0, 0) }
    }
    override fun onActivityStarted(activity: Activity) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivityStopped(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, state: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit
}
