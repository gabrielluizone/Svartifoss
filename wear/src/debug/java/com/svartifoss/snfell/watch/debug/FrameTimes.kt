package com.svartifoss.snfell.watch.debug

import android.app.Activity
import android.app.Application
import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.FrameMetrics
import android.view.Window
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.watch.view.MainActivity
import java.io.File
import java.util.Collections
import java.util.TreeMap
import java.util.WeakHashMap

/**
 * Writes down how long the frames of each screen took while somebody used the watch.
 *
 * `dumpsys gfxinfo` counts all screens together. Here the player has a line of its own for each
 * layout and style of its playback buttons, so the cost of a style can be read off ordinary use.
 *
 * ```
 * adb shell run-as com.svartifoss.snfell sh -c 'tail -n +1 files/frame_times/<any>.tsv'
 * ```
 *
 * One file for each time the app started, written whenever a screen closes. A debug build is slower
 * than a release, so compare the lines with each other. It is a provider because those start with
 * the app. Exists in debug builds only (`src/debug`).
 */
class FrameTimes : ContentProvider() {
    override fun onCreate(): Boolean {
        val app = context?.applicationContext as? Application ?: return false
        app.registerActivityLifecycleCallbacks(FrameRecorder(app))
        return true
    }

    override fun query(
            uri: Uri, projection: Array<out String>?, selection: String?,
            selectionArgs: Array<out String>?, sortOrder: String?
    ): Cursor? = null

    override fun getType(uri: Uri): String? = null
    override fun insert(uri: Uri, values: ContentValues?): Uri? = null
    override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?) = 0
    override fun update(
            uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?
    ) = 0
}

private class FrameRecorder(private val app: Application) : Application.ActivityLifecycleCallbacks {
    /** How many frames took each number of milliseconds, in all and for the drawing alone, and how
     *  many came too late for the display. */
    private class Times {
        val whole = IntArray(LONGEST + 1)
        val drawing = IntArray(LONGEST + 1)
        var late = 0
    }

    private val started = System.currentTimeMillis()
    private val worker = Handler(HandlerThread("frame-times").apply { start() }.looper)
    private val watched = Collections.newSetFromMap(WeakHashMap<Activity, Boolean>())

    // Only touched on the worker.
    private val times = TreeMap<String, Times>()
    private var player = ""
    private var playerReadAt = 0L

    override fun onActivityStarted(activity: Activity) {
        if (!watched.add(activity)) return
        val screen = activity.javaClass.simpleName
        val isPlayer = activity is MainActivity
        activity.window.addOnFrameMetricsAvailableListener(
                Window.OnFrameMetricsAvailableListener { _, frame, _ ->
                    if (frame.getMetric(FrameMetrics.FIRST_DRAW_FRAME) != 1L) {
                        val line = times.getOrPut(if (isPlayer) playerNow() else screen, ::Times)
                        val whole = frame.getMetric(FrameMetrics.TOTAL_DURATION)
                        line.whole.count(whole)
                        line.drawing.count(frame.getMetric(FrameMetrics.DRAW_DURATION))
                        if (whole > allowedFor(frame)) line.late++
                    }
                }, worker)
    }

    override fun onActivityStopped(activity: Activity) {
        worker.post(::write)
    }

    private fun allowedFor(frame: FrameMetrics): Long =
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) frame.getMetric(FrameMetrics.DEADLINE)
            else 16_700_000L

    /** The layout and the style of the playback buttons, read once a second. */
    private fun playerNow(): String {
        val now = SystemClock.elapsedRealtime()
        if (player.isEmpty() || now - playerReadAt > 1_000L) {
            val settings = PreferenceManager.getDefaultSharedPreferences(app)
            val look = ThemeAppearance.resolve(settings)
            player = "player ${look.baseFace} " +
                    FaceScopedPreferences.getString(settings, MiscPreferences.WEAR_TRANSPORT_STYLE, look)
            playerReadAt = now
        }
        return player
    }

    private fun IntArray.count(nanos: Long) {
        this[(nanos / 1_000_000L).toInt().coerceIn(0, LONGEST)]++
    }

    /** The number of milliseconds that [share] of the frames stayed under. */
    private fun IntArray.within(share: Double): Int {
        var left = sum() * share
        return indices.firstOrNull { left -= this[it]; left <= 0.0 } ?: LONGEST
    }

    private fun write() {
        val folder = File(app.filesDir, "frame_times").apply { mkdirs() }
        folder.listFiles()?.sortedDescending()?.drop(KEPT)?.forEach { it.delete() }
        File(folder, "$started.tsv").writeText(buildString {
            appendLine("screen\tframes\tlate %\tms 50%\t90%\t99%\tdrawing 50%\t90%\t99%")
            for ((screen, line) in times) {
                val frames = line.whole.sum()
                appendLine((listOf(screen, frames, "%.1f".format(line.late * 100f / frames)) +
                        listOf(line.whole, line.drawing).flatMap { all ->
                            listOf(.5, .9, .99).map { all.within(it) }
                        }).joinToString("\t"))
            }
        })
    }

    override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
    override fun onActivityResumed(activity: Activity) = Unit
    override fun onActivityPaused(activity: Activity) = Unit
    override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
    override fun onActivityDestroyed(activity: Activity) = Unit

    private companion object {
        const val LONGEST = 200
        const val KEPT = 9
    }
}
