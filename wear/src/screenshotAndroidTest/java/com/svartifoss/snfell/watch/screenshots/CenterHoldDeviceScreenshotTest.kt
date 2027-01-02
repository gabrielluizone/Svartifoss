package com.svartifoss.snfell.watch.screenshots

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.matejdro.wearutils.companionnotice.PhoneAppNoticeActivity
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.watch.view.MainActivity
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

/**
 * A finger held in the middle of the real player, on a layout of each kind: the View one and the
 * Compose ones. With an action of its own, the hold runs that. Without one, as with the phone app
 * of before or for somebody who never touched it, it does what the old setting says. What came of
 * each is written down (`center_hold.txt`).
 */
@RunWith(AndroidJUnit4::class)
class CenterHoldDeviceScreenshotTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext

    private class Case(val name: String, val setting: String?, val action: String?, val expected: String,
            val face: String = "classic", val double: Boolean = false)

    private val cases = listOf(
            Case("unset", null, null, "FacePickerActivity"),
            Case("old_setting_queue", "queue", null, "QueueActivity"),
            Case("old_setting_none", "none", null, PLAYER),
            Case("lyrics", "queue", StandardActions.ACTION_OPEN_LYRICS, "LyricsActivity"),
            Case("lyrics_expressive", null, StandardActions.ACTION_OPEN_LYRICS, "LyricsActivity", "expressive"),
            Case("progress", null, StandardActions.ACTION_OPEN_PROGRESS_SCREEN, "ProgressActivity"),
            Case("volume_screen_material", null, StandardActions.ACTION_OPEN_VOLUME_SCREEN, "VolumeActivity", "material"),
            Case("actions_menu", "none", StandardActions.ACTION_OPEN_MENU, "MenuActivity"),
            Case("quick_panel", null, StandardActions.ACTION_OPEN_QUICK_ACTIONS_PANEL, PANEL),
            Case("volume_up", null, StandardActions.ACTION_VOLUME_UP, PLAYER),
            Case("no_action", null, "com.svartifoss.snfell.actions.NullAction", PLAYER),
            Case("double_tap", null, StandardActions.ACTION_OPEN_LYRICS, PANEL, double = true),
            Case("double_tap_expressive", null, StandardActions.ACTION_OPEN_LYRICS, PANEL, "expressive", double = true))

    @Test
    fun holds() {
        DeviceScreenshots.prepare()
        val came = cases.associateWith { case ->
            // Without a phone the player closes after some five seconds, which a slow emulator can
            // take to get there, so a case that came too late is played again.
            (1..TRIES).firstNotNullOfOrNull { time -> play(case).takeIf { it == case.expected || time == TRIES } }
        }
        val report = came.map { (case, seen) ->
            "${case.name} (${case.face}): ${if (case.double) "double tap" else "hold"} of " +
                    "${case.action?.substringAfterLast('.') ?: "nothing"}, setting ${case.setting}, opened $seen"
        }
        val file = File(context.getExternalFilesDir(null), "center_hold.txt")
        file.writeText(report.joinToString("\n", postfix = "\n"))
        DeviceScreenshots.shell("cp ${file.path} ${DeviceScreenshots.DIR}/center_hold.txt")
        report.forEach { android.util.Log.w("Screenshots", it) }
        assertEquals(cases.associate { it.name to it.expected }, came.mapKeys { it.key.name })
    }

    private fun play(case: Case): String {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear()
                .putString("wear_screen_face", case.face)
                .apply { case.setting?.let { putString("wear_center_long_press", it) } }.commit()
        // The lesson of a new install would lie over the player.
        context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE).edit()
                .putInt("gesture_guide_version", 99).commit()
        runCatching {
            instrumentation.uiAutomation.grantRuntimePermission(
                    context.packageName, "android.permission.POST_NOTIFICATIONS")
        }
        val notice = instrumentation.addMonitor(PhoneAppNoticeActivity::class.java.name,
                Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true)
        var seen = "nothing"
        try {
            ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use {
                instrumentation.runOnMainSync {
                    SimulatedSongReceiver().onReceive(context, Intent()
                            .putExtra("title", "Harbour Lights").putExtra("artist", "The Long Weekend")
                            .putExtra("position", 83_000L).putExtra("duration", 236_000L)
                            .putExtra("playing", true).putExtra("hold", case.action))
                }
                SystemClock.sleep(1_500)
                if (case.double) repeat(2) { press(40) } else press(900)
                SystemClock.sleep(900)
                seen = onScreen()
                DeviceScreenshots.capture("center_hold_${case.name}")
                // What the hold opened is left open by the scenario, which knows only the player.
                instrumentation.runOnMainSync { resumed().filter { it !is MainActivity }.forEach(Activity::finish) }
                SystemClock.sleep(300)
            }
        } catch (e: Throwable) {
            android.util.Log.w("Screenshots", "Holding the centre: ${case.name}", e)
        } finally {
            instrumentation.removeMonitor(notice)
        }
        return seen
    }

    private fun resumed(): Collection<Activity> =
            ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)

    private fun onScreen(): String {
        var name = "nothing"
        instrumentation.runOnMainSync {
            resumed().firstOrNull()?.let { activity ->
                val panel = activity is MainActivity && MainActivity::class.java
                        .getDeclaredMethod("isQuickActionsPanelShowing").apply { isAccessible = true }
                        .invoke(activity) == true
                name = if (panel) PANEL else activity.javaClass.simpleName
            }
        }
        return name
    }

    private fun press(heldMs: Long) {
        val down = SystemClock.uptimeMillis()
        val middle = context.resources.displayMetrics.widthPixels / 2f
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            instrumentation.uiAutomation.injectInputEvent(
                    MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, middle, middle, 0)
                            .apply { source = InputDevice.SOURCE_TOUCHSCREEN }, true)
            SystemClock.sleep(if (action == MotionEvent.ACTION_DOWN) heldMs else 40)
        }
    }

    private companion object {
        const val TRIES = 3
        const val PLAYER = "MainActivity"
        const val PANEL = "the quick panel"
    }
}
