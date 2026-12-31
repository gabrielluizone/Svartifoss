package com.svartifoss.snfell.common

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import java.io.File
import timber.log.Timber

/** One launcher entry per device. A watch may receive the same preference over both transports. */
object LauncherIconController {
    /** Kept out of backups: a restored marker on a new device would describe aliases that the
     *  new install never had switched, and the icon would stay on the default. */
    private const val STATE_FILE = "launcher_icon_state"

    private var applied: AppIconStyle? = null

    @Synchronized
    fun apply(context: Context, value: String?, play: Boolean) {
        val selected = AppIconStyle.forBuild(value, play)
        if (selected == applied) return

        // Every process start calls this from Application.onCreate, and a watch is cold-started
        // constantly for Tiles, complications and Data Layer deliveries. The aliases keep their
        // state across processes, so the style written last time is remembered on disk and the
        // one binder write per alias is skipped when nothing changed.
        val marker = File(context.noBackupFilesDir, STATE_FILE)
        // The installed APK's time is part of the marker, so every update applies the aliases
        // once more in case a release added or renamed one.
        val apkTime = runCatching { File(context.applicationInfo.sourceDir).lastModified() }.getOrDefault(0L)
        val wanted = selected.preferenceValue + "|" + play + "|" + apkTime
        if (runCatching { marker.readText() }.getOrNull() == wanted) {
            applied = selected
            return
        }

        fun setEnabled(style: AppIconStyle, enabled: Boolean) {
            val component = ComponentName(context.packageName, context.packageName + style.aliasForBuild(play))
            val state = if (enabled) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
                    else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
            context.packageManager.setComponentEnabledSetting(component, state, PackageManager.DONT_KILL_APP)
        }

        try {
            // Enable first. If it is missing, leave the last working entry alone.
            setEnabled(selected, true)
            for (style in AppIconStyle.available(play)) {
                if (style != selected) setEnabled(style, false)
            }
            applied = selected
            runCatching { marker.writeText(wanted) }
        } catch (e: IllegalArgumentException) {
            applied = null
            Timber.w(e, "Could not switch launcher icon to %s", selected.preferenceValue)
        }
    }
}
