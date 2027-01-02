package com.svartifoss.snfell.watch.screenshots

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import android.view.MotionEvent
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.ambient.AmbientLifecycleObserver
import com.matejdro.wearutils.companionnotice.PhoneAppNoticeActivity
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.view.MainActivity
import com.svartifoss.snfell.watch.view.face.NowPlayingFaceListener
import java.io.File
import java.lang.reflect.Proxy
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The always-on screen of the real player, which the JVM pictures cannot show whole: the clock and
 * the row of mini buttons are Views of the activity around the face.
 *
 * The first test tells the player that the watch has dimmed, as the system would. The second one has
 * the system dim the watch, taps play and writes down what came of it (`aod_touch.txt`). An emulator
 * turns its touch panel off while it is dimmed, whatever its version, so the finger goes to the
 * player itself there. That a watch hands it over from Wear OS 5 on can only be seen on a watch.
 */
@RunWith(AndroidJUnit4::class)
class AodDeviceScreenshotTest {

    private val context: Context
        get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val automation get() = InstrumentationRegistry.getInstrumentation().uiAutomation

    @Test
    fun miniButtons() {
        DeviceScreenshots.prepare()
        val looks = mapOf(
                "none" to look("expressive", "wear_aod_show_mini_buttons" to false),
                "expressive" to look("expressive"),
                "expressive_arc" to look("expressive", "screen_buttons_curve_style" to "curved"),
                "expressive_rail" to look("expressive", "screen_buttons_curve_style" to "side_right"),
                "expressive_cookies" to look("expressive", "screen_buttons_shape" to "cookie"),
                "expressive_bare" to look("expressive", "screen_buttons_bg_style" to "transparent"),
                "classic" to look("classic"),
                "material" to look("material"),
                "chat" to look("chat"),
                "basalt" to look("basalt"),
                "other_chat" to look("expressive", "wear_aod_style" to "chat")) +
                // Always-on screens that were drawn with nothing below them.
                listOf("cassette", "lunar", "side_a", "carousel", "split", "artist", "ribbon", "frame",
                        "chrono", "minute_ring").associate {
                    "other_$it" to look("expressive", "wear_aod_style" to it)
                }
        looks.forEach { (name, settings) ->
            settings.write()
            player { activity ->
                DeviceScreenshots.capture("aod_buttons_${name}_awake")
                dim(activity)
                SystemClock.sleep(900)
                DeviceScreenshots.capture("aod_buttons_$name")
                !activity.isFinishing
            }
        }
    }

    @Test
    fun touch() {
        DeviceScreenshots.prepare()
        DeviceScreenshots.shell("settings put secure doze_always_on 1")
        DeviceScreenshots.shell("settings put global ambient_enabled 1")
        DeviceScreenshots.shell("settings put global ambient_tilt_to_wake 0")
        val report = linkedMapOf("" to "Android ${android.os.Build.VERSION.SDK_INT}")
        for (does in listOf("auto", "wake", "buttons")) {
            look("expressive", "wear_aod_tap" to does).write()
            player { activity ->
                val done = activity.recordControls()
                DeviceScreenshots.shell("input keyevent KEYCODE_SLEEP")
                SystemClock.sleep(1_200)
                tapPlay(activity)
                SystemClock.sleep(300)
                val button = activity.read("ambientTarget")
                report[does] = "$does: a tap on $button did $done, " +
                        "dimmed ${activity.read("inAmbient")}, ${wakefulness()}"
                DeviceScreenshots.capture("aod_touch_$does")
                DeviceScreenshots.shell("input keyevent KEYCODE_WAKEUP")
                SystemClock.sleep(400)
                button != null
            }
        }
        val file = File(context.getExternalFilesDir(null), "aod_touch.txt")
        file.writeText(report.values.joinToString("\n", postfix = "\n"))
        DeviceScreenshots.shell("cp ${file.path} ${DeviceScreenshots.DIR}/aod_touch.txt")
        report.values.forEach { android.util.Log.w("Screenshots", it) }
    }

    private class Look(val face: String, val settings: Map<String, Any>)

    /** [face] with the three mini buttons, on the always-on screen too, and [changes]. */
    private fun look(face: String, vararg changes: Pair<String, Any>) = Look(face, mapOf(
            "wear_mini_buttons_mode" to "always",
            "wear_aod_show_mini_buttons" to true) + changes)

    private fun Look.write() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear()
                .putString("wear_screen_face", face)
                .apply {
                    settings.forEach { (key, value) ->
                        for (name in listOf(key, "$key@$face")) {
                            if (value is Boolean) putBoolean(name, value) else putString(name, "$value")
                        }
                    }
                }
                .commit()
    }

    private val cover by lazy {
        File(context.cacheDir, "cover_aod.png").also { file ->
            val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
            Canvas(picture).drawRect(0f, 0f, 400f, 400f, Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, 400f, 0xFF2B1B4A.toInt(), 0xFFC4566B.toInt(),
                        Shader.TileMode.CLAMP)
            })
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    /** The player with a song and three mini buttons. Without a phone it closes after some five
     *  seconds to show a notice, which is kept from opening. So each picture has a player of its own,
     *  and when [shoot] answers that it came too late, as on a slow emulator, it is taken again. */
    private fun player(shoot: (MainActivity) -> Boolean) {
        repeat(TRIES) { if (shot(shoot)) return }
    }

    private fun shot(shoot: (MainActivity) -> Boolean): Boolean {
        var inTime = false
        context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE).edit()
                .putInt("gesture_guide_version", 99).commit()
        runCatching {
            automation.grantRuntimePermission(
                    context.packageName, "android.permission.POST_NOTIFICATIONS")
        }
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val notice = instrumentation.addMonitor(PhoneAppNoticeActivity::class.java.name,
                Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true)
        try {
            ActivityScenario.launch<MainActivity>(
                    DeviceScreenshots.intentFor(MainActivity::class.java)).use { scenario ->
                var activity: MainActivity? = null
                scenario.onActivity { activity = it }
                onMain {
                    SimulatedSongReceiver().onReceive(context, Intent()
                            .putExtra("title", "Harbour Lights")
                            .putExtra("artist", "The Long Weekend")
                            .putExtra("cover", cover.path).putExtra("position", 83_000L)
                            .putExtra("duration", 236_000L).putExtra("playing", true)
                            .putExtra("buttons", true))
                }
                SystemClock.sleep(1_800)
                inTime = shoot(activity!!)
            }
        } catch (e: Throwable) {
            android.util.Log.w("Screenshots", "The always-on screen", e)
        } finally {
            instrumentation.removeMonitor(notice)
        }
        return inTime
    }

    /** What the system tells the player when the watch dims. */
    private fun dim(activity: MainActivity) = onMain {
        val callback = MainActivity::class.java.getDeclaredField("ambientCallback")
                .apply { isAccessible = true }
                .get(activity) as AmbientLifecycleObserver.AmbientLifecycleCallback
        callback.onEnterAmbient(AmbientLifecycleObserver.AmbientDetails(false, false))
    }

    private fun MainActivity.read(field: String): Any? =
            MainActivity::class.java.getDeclaredField(field).apply { isAccessible = true }.get(this)

    /** What the player is asked to do from here on. A command without a phone changes nothing that
     *  could be read off the screen in time. */
    private fun MainActivity.recordControls(): List<String> {
        val done = mutableListOf<String>()
        val listener = MainActivity::class.java.getDeclaredField("expressiveFaceListener")
                .apply { isAccessible = true }
        val real = listener.get(this)
        listener.set(this, Proxy.newProxyInstance(MainActivity::class.java.classLoader,
                arrayOf(NowPlayingFaceListener::class.java)) { _, method, arguments ->
            done += method.name
            method.invoke(real, *(arguments ?: emptyArray()))
        })
        return done
    }

    private fun onMain(block: () -> Unit) =
            InstrumentationRegistry.getInstrumentation().runOnMainSync(block)

    private fun wakefulness(): String = DeviceScreenshots.shell("dumpsys power").lineSequence()
            .firstOrNull { it.contains("mWakefulness=") }?.trim().orEmpty()

    private fun tapPlay(activity: MainActivity) {
        val middle = context.resources.displayMetrics.widthPixels / 2f
        val down = SystemClock.uptimeMillis()
        for (action in listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP)) {
            onMain {
                val event = MotionEvent.obtain(
                        down, SystemClock.uptimeMillis(), action, middle, middle, 0)
                activity.dispatchTouchEvent(event)
                event.recycle()
            }
            SystemClock.sleep(40)
        }
    }

    private companion object {
        const val TRIES = 3
    }
}
