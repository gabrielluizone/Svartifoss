package com.svartifoss.snfell.common

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import timber.log.Timber

/** One launcher entry per device. A watch may receive the same preference over both transports. */
object LauncherIconController {
    private var applied: LauncherIcon? = null

    @Synchronized
    fun apply(context: Context, value: String?, play: Boolean) {
        val selected = LauncherIcon.forBuild(value, play)
        if (selected == applied) return

        fun setEnabled(style: LauncherIcon, enabled: Boolean) {
            val component = ComponentName(context.packageName, context.packageName + style.aliasForBuild(play))
            val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            context.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }

        try {
            // Enable first. If it is missing, leave the last working entry alone.
            setEnabled(selected, true)
            for (style in LauncherIcon.available(play)) {
                if (style != selected) setEnabled(style, false)
            }
            applied = selected
        } catch (e: IllegalArgumentException) {
            applied = null
            Timber.w(e, "Could not switch launcher icon to %s", selected.preferenceValue)
        }
    }
}
