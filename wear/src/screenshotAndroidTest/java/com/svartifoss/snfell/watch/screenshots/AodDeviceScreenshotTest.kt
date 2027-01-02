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
import androidx.lifecycle.Lifecycle
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.ambient.AmbientLifecycleObserver
import com.matejdro.wearutils.companionnotice.PhoneAppNoticeActivity
import com.svartifoss.snfell.common.AodLayouts
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.view.MainActivity
import java.io.File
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

    /** The buttons and Up Next over the cover and over black, in white and in the cover's colour. */
    @Test
    fun outlines() {
        DeviceScreenshots.prepare()
        for (face in listOf("expressive", "classic", "material")) for (cover in listOf(true, false))
            for (tint in listOf("white", "album")) {
                val ground = if (cover) "cover" else "black"
                val seen = arrayOf("wear_aod_show_art" to cover, "wear_aod_color_mode" to tint)
                shootDimmed("aod_outline_${face}_${ground}_$tint", look(face, *seen))
                if (face != "classic") shootDimmed("aod_up_next_${face}_${ground}_$tint",
                        look(face, *seen, "wear_aod_show_mini_buttons" to false))
            }
        // On the sides the buttons are over the words and the lines of the layout.
        for (face in listOf("expressive", "classic", "material")) for (place in listOf("side_right", "side_split"))
            shootDimmed("aod_outline_${face}_$place", look(face, "screen_buttons_curve_style" to place))
        for (shape in listOf("cookie", "squircle", "circle"))
            shootDimmed("aod_outline_expressive_$shape", look("expressive", "screen_buttons_shape" to shape,
                    "wear_aod_color_mode" to "album"))
    }

    /** Every style with the playback buttons and with what stands by the time, and some while the song
     *  is paused, on the small round watch of the emulator. */
    @Test
    fun everythingShown() = everythingShown("192")

    /** The same as large as a TicWatch Pro 5, where Up Next is the larger one. */
    @Test
    fun everythingShownOnALargeWatch() {
        DeviceScreenshots.shell("wm size 466x466")
        try {
            everythingShown("233")
        } finally {
            DeviceScreenshots.shell("wm size reset")
        }
    }

    private fun everythingShown(watch: String) {
        DeviceScreenshots.prepare()
        fun of(style: String, vararg changes: Pair<String, Any>) = look("expressive", "wear_aod_style" to style,
                "wear_aod_show_mini_buttons" to false, "wear_aod_show_date" to true, "wear_aod_show_battery" to true,
                *changes)
        val styles = listOf("classic", "expressive", "material", "chrono", "minute_ring", "hex_frame", "poster",
                "studio", "immersive", "carousel", "chat", "split", "note", "verse", "artist", "ribbon", "frame",
                "eclipse", "halo") + AodLayouts.KEYS
        for (style in styles) shootDimmed("aod_all_${watch}_$style", of(style))
        for (style in listOf("classic", "chrono", "verse", "metadata", "basalt", "lunar", "cassette"))
            shootDimmed("aod_paused_${watch}_$style", of(style), playing = false)
        for (style in listOf("chrono", "minute_ring", "artist")) for (place in listOf("top", "bottom"))
            shootDimmed("aod_text_${watch}_${style}_$place", of(style, "wear_text_block_position" to place))
        for (style in listOf("poster", "studio", "immersive"))
            shootDimmed("aod_no_up_next_${watch}_$style", of(style, "wear_aod_show_pills" to false))
        for (style in listOf("classic", "chrono", "basalt"))
            shootDimmed("aod_tint_${watch}_$style", of(style, "wear_aod_color_mode" to "album",
                    "wear_aod_show_art" to false))
    }

    private fun shootDimmed(name: String, look: Look, playing: Boolean = true) {
        look.write()
        player(playing = playing) { activity ->
            dim(activity)
            SystemClock.sleep(900)
            DeviceScreenshots.capture(name)
            !activity.isFinishing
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
            player(settle = 700) { activity ->
                val was = activity.read("isMusicPlaying")
                DeviceScreenshots.shell("input keyevent KEYCODE_SLEEP")
                val late = SystemClock.uptimeMillis() + 2_000
                while (activity.read("inAmbient") != true && SystemClock.uptimeMillis() < late) {
                    SystemClock.sleep(50)
                }
                SystemClock.sleep(200)
                tapPlay(activity)
                // A player that has closed draws no answer any more.
                val open = activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)
                report[does] = "$does: playing $was, after a tap on ${activity.read("ambientTarget")} " +
                        "${activity.read("isMusicPlaying")}, dimmed ${activity.read("inAmbient")}, " +
                        "${wakefulness()}, open $open"
                DeviceScreenshots.capture("aod_touch_$does")
                DeviceScreenshots.shell("input keyevent KEYCODE_WAKEUP")
                SystemClock.sleep(400)
                open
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
    private fun player(settle: Long = 1_800, playing: Boolean = true, shoot: (MainActivity) -> Boolean) {
        repeat(TRIES) { if (shot(settle, playing, shoot)) return }
    }

    private fun shot(settle: Long, playing: Boolean, shoot: (MainActivity) -> Boolean): Boolean {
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
                            .putExtra("duration", 236_000L).putExtra("playing", playing)
                            .putExtra("buttons", true))
                }
                SystemClock.sleep(settle)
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
