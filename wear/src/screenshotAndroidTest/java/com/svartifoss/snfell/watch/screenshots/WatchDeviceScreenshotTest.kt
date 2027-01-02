package com.svartifoss.snfell.watch.screenshots

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.os.SystemClock
import android.view.InputDevice
import android.view.MotionEvent
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.watch.view.MainActivity
import com.svartifoss.snfell.watch.view.facepicker.FacePickerActivity
import com.svartifoss.snfell.watch.view.guide.GestureHelpActivity
import com.svartifoss.snfell.watch.view.menu.MenuActivity
import com.svartifoss.snfell.watch.view.queue.QueueActivity
import com.svartifoss.snfell.watch.view.volume.VolumeActivity
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real watch app on a small round Wear OS emulator (192dp). There is no phone, so the main
 * screen shows its no-phone state and, after a few seconds, the phone-app notice; both are what
 * Google's review sees first. Run by the emulator workflow; pictures are pulled from
 * [DeviceScreenshots.DIR].
 */
@RunWith(AndroidJUnit4::class)
class WatchDeviceScreenshotTest {

    @Test
    fun screens() {
        DeviceScreenshots.prepare()
        shootActivity("main_start", intentFor(MainActivity::class.java), settleMs = 1_500)
        shootActivity("main_after_wait", intentFor(MainActivity::class.java), settleMs = 8_000)
        shootActivity("face_picker", intentFor(FacePickerActivity::class.java))
        shootActivity("gesture_help", intentFor(GestureHelpActivity::class.java))
        shootActivity("menu", intentFor(MenuActivity::class.java))
        shootActivity("volume", intentFor(VolumeActivity::class.java))
        shootActivity("queue", intentFor(QueueActivity::class.java))
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
        // No check on DeviceScreenshots.failures: with no phone several of these screens close
        // themselves by design. The `__failed` pictures show what was on screen instead.
    }

    /**
     * The panels that open over the player, with a song: the crown's volume and the quick panel.
     * They read the ground they lie on, so they are taken over a dark cover and over a pale one that
     * nothing darkens, where white on white would show.
     */
    @Test
    fun panelsOverASong() {
        DeviceScreenshots.prepare()
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val looks = mapOf(
                "dark" to Triple(0xFF2B1B4A.toInt(), 0xFFC4566B.toInt(), "follow"),
                "pale" to Triple(0xFFF6F1E7.toInt(), 0xFFDCE7EE.toInt(), "transparent"),
                "leather" to Triple(0xFF7A4A2A.toInt(), 0xFFF2A65A.toInt(), "leather"))
        looks.forEach { (name, look) ->
            val (top, bottom, background) = look
            PreferenceManager.getDefaultSharedPreferences(context).edit().clear()
                    .putString("wear_overlay_backdrop_style", background)
                    .putInt("album_art_dim_strength", if (name == "pale") 0 else 50).commit()
            val cover = File(context.cacheDir, "cover_$name.png")
            val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
            Canvas(picture).drawRect(0f, 0f, 400f, 400f, Paint().apply {
                shader = LinearGradient(0f, 0f, 0f, 400f, top, bottom, Shader.TileMode.CLAMP)
            })
            cover.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
            try {
                // The notice about the missing phone closes the player after some five seconds, so
                // each panel has a player of its own.
                overASong(cover) {
                    DeviceScreenshots.capture("song_${name}_player")
                    turnCrown()
                    SystemClock.sleep(400)
                    DeviceScreenshots.capture("song_${name}_volume")
                }
                overASong(cover) {
                    tap()
                    tap()
                    SystemClock.sleep(900)
                    DeviceScreenshots.capture("song_${name}_quick_panel")
                }
            } catch (e: Throwable) {
                android.util.Log.w("Screenshots", "The panels over the $name cover", e)
                DeviceScreenshots.capture("song_${name}__failed")
            }
        }
    }

    private fun overASong(cover: File, shoot: () -> Unit) {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        // The lesson of a new install would lie over the player.
        context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE).edit()
                .putInt("gesture_guide_version", 99).commit()
        InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, "android.permission.POST_NOTIFICATIONS")
        ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SimulatedSongReceiver().onReceive(context, Intent()
                        .putExtra("title", "Harbour Lights").putExtra("artist", "The Long Weekend")
                        .putExtra("cover", cover.path).putExtra("position", 83_000L)
                        .putExtra("duration", 236_000L).putExtra("playing", true)
                        // One button of the quick panel is on, next to others that are not.
                        .putExtra("shuffled", true))
            }
            SystemClock.sleep(2_200)
            shoot()
        }
    }

    private fun turnCrown() = repeat(3) {
        val now = SystemClock.uptimeMillis()
        val pointer = MotionEvent.PointerProperties().apply { id = 0 }
        val turned = MotionEvent.PointerCoords().apply { setAxisValue(MotionEvent.AXIS_SCROLL, 1f) }
        inject(MotionEvent.obtain(now, now, MotionEvent.ACTION_SCROLL, 1, arrayOf(pointer),
                arrayOf(turned), 0, 0, 1f, 1f, 0, 0, InputDevice.SOURCE_ROTARY_ENCODER, 0))
        SystemClock.sleep(60)
    }

    private fun tap() {
        val down = SystemClock.uptimeMillis()
        val middle = InstrumentationRegistry.getInstrumentation().targetContext
                .resources.displayMetrics.widthPixels / 2f
        listOf(MotionEvent.ACTION_DOWN, MotionEvent.ACTION_UP).forEach { action ->
            inject(MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, middle, middle, 0)
                    .apply { source = InputDevice.SOURCE_TOUCHSCREEN })
            SystemClock.sleep(40)
        }
    }

    private fun inject(event: MotionEvent) {
        InstrumentationRegistry.getInstrumentation().uiAutomation.injectInputEvent(event, true)
    }
}
