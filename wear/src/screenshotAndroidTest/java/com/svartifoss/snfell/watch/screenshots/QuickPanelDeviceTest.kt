package com.svartifoss.snfell.watch.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.watch.view.MainActivity
import android.content.Context
import android.content.Intent
import java.io.File
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The layouts that follow Google's media controls, in the real app and as a new install has them,
 * on a small watch, on the first size of a large one and on a larger one still. The emulator has one
 * screen, so its density makes the size.
 */
@RunWith(AndroidJUnit4::class)
class QuickPanelDeviceTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    private val covers by lazy {
        mapOf("dark" to cover("dark", 0xFF2B1B4A.toInt(), 0xFFC4566B.toInt(), 0xFFF2A65A.toInt()),
                "pale" to cover("pale", 0xFFF6F1E7.toInt(), 0xFFDCE7EE.toInt(), 0xFFF2C9A8.toInt()),
                "paper" to drawn("paper"), "sunset" to drawn("sunset"))
    }

    @Test
    fun quickPanel() = onWatches(192, 233) { dp ->
        val with = "1|header|buttons|output|upnext|actions"
        for ((look, cover) in listOf("glass" to "sunset", "material" to "dark", "neon" to "sunset", "light" to "paper")) {
            panel("panel_${look}_${dp}_before", look, cover, null, "Galaxy Buds3 Pro", "earbuds")
            panel("panel_${look}_${dp}_after", look, cover, with, "Galaxy Buds3 Pro", "earbuds")
        }
        panel("panel_long_${dp}", "glass", "sunset", with, "Living room sound system by the window", "headphones")
        panel("panel_phone_${dp}", "glass", "sunset", with, "Phone", "phone")
    }

    private fun panel(name: String, look: String, cover: String, blocks: String?, output: String?, kind: String?) =
            shoot(name) {
                wear("expressive")
                PreferenceManager.getDefaultSharedPreferences(context).edit().apply {
                    putString("wear_quick_panel_source", "manual")
                    putString("wear_quick_panel_style", look)
                    putString("wear_quick_panel_style@expressive", look)
                    blocks?.let { putString("wear_quick_panel_blocks", it) }
                }.commit()
                play(covers.getValue(cover), "Harbour Lights", output = output, kind = kind) {
                    val middle = context.resources.displayMetrics.widthPixels / 2
                    repeat(2) { touch(middle, middle, middle) }
                    SystemClock.sleep(900)
                    DeviceScreenshots.capture(name)
                    touch(middle, middle * 3 / 2, middle * 2 / 3)
                    SystemClock.sleep(900)
                    DeviceScreenshots.capture("${name}_scrolled")
                }
            }

    /** A tap, or a drag from [from] to [to]. */
    private fun touch(x: Int, from: Int, to: Int) {
        val down = SystemClock.uptimeMillis()
        val steps = if (from == to) 1 else 12
        fun send(action: Int, y: Int) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.injectInputEvent(
                    android.view.MotionEvent.obtain(down, SystemClock.uptimeMillis(), action, x.toFloat(), y.toFloat(), 0)
                            .apply { source = android.view.InputDevice.SOURCE_TOUCHSCREEN }, true)
        }
        send(android.view.MotionEvent.ACTION_DOWN, from)
        for (step in 1..steps) {
            SystemClock.sleep(if (steps == 1) 40 else 25)
            if (steps > 1) send(android.view.MotionEvent.ACTION_MOVE, from + (to - from) * step / steps)
        }
        // At rest before it lifts, so that the panel does not run on.
        if (steps > 1) { SystemClock.sleep(120); send(android.view.MotionEvent.ACTION_MOVE, to) }
        send(android.view.MotionEvent.ACTION_UP, to)
        SystemClock.sleep(40)
    }

    private fun onWatches(vararg sizes: Int, shoot: (dp: Int) -> Unit) {
        DeviceScreenshots.prepare()
        val pixels = context.resources.displayMetrics.widthPixels
        try {
            for (dp in sizes) {
                DeviceScreenshots.shell("wm density ${pixels * 160 / dp}")
                SystemClock.sleep(2_000)
                shoot(dp)
            }
        } finally {
            DeviceScreenshots.shell("wm density reset")
        }
    }

    private fun shoot(name: String, take: () -> Unit) = try {
        take()
    } catch (e: Throwable) {
        android.util.Log.w("Screenshots", name, e)
        DeviceScreenshots.capture("${name}__failed")
    }

    /** What the phone writes on a new install, with [face] chosen. */
    private fun wear(face: String, bare: Boolean = false, style: String? = null) {
        val shipped = InstrumentationRegistry.getInstrumentation().context.assets
                .open("default_config.json").bufferedReader().use { it.readText() }
        val settings = JSONObject(shipped).getJSONObject("preferences")
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().apply {
            for (key in settings.keys()) {
                when (val value = settings.getJSONObject(key).get("value")) {
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            putString("wear_screen_face", face)
            putBoolean("always_show_time@$face", true)
            style?.let { putString("album_art_style@$face", it) }
            if (bare) {
                putString("wear_background_layers@$face", "1")
                putInt("album_art_dim_strength", 0)
            }
        }.commit()
    }

    private fun play(cover: File?, title: String, zones: Boolean = false, output: String? = null,
                     kind: String? = null, playing: Boolean = true, artist: String = "The Long Weekend", shoot: () -> Unit) {
        context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE).edit()
                .putInt("gesture_guide_version", 99).commit()
        // A tip would lie over the controls.
        val local = context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE)
        com.svartifoss.snfell.watch.view.guide.GestureTip.entries.forEach {
            com.svartifoss.snfell.watch.view.guide.GestureTips.noteUsed(local, it)
        }
        InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, "android.permission.POST_NOTIFICATIONS")
        NoNotice.start(context.applicationContext as android.app.Application)
        ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SimulatedSongReceiver().onReceive(context, Intent()
                        .putExtra("title", title).putExtra("artist", artist)
                        .putExtra("position", 83_000L).putExtra("duration", 236_000L)
                        .putExtra("playing", playing).putExtra("buttons", !zones).putExtra("zones", zones)
                        .putExtra("output", output).putExtra("outputKind", kind)
                        .apply { cover?.let { file -> putExtra("cover", file.path) } })
            }
            SystemClock.sleep(2_200)
            shoot()
        }
    }

    private fun drawn(name: String): File = File(context.cacheDir, "drawn_$name.png").also { file ->
        InstrumentationRegistry.getInstrumentation().context.assets.open("$name.png").use { from ->
            file.outputStream().use { from.copyTo(it) }
        }
    }

    private fun cover(name: String, top: Int, bottom: Int, spot: Int): File {
        val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture)
        canvas.drawRect(0f, 0f, 400f, 400f, Paint().apply {
            shader = LinearGradient(0f, 0f, 0f, 400f, top, bottom, Shader.TileMode.CLAMP)
        })
        canvas.drawCircle(260f, 170f, 110f, Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = RadialGradient(260f, 170f, 110f, spot, spot and 0xFFFFFF, Shader.TileMode.CLAMP)
        })
        return File(context.cacheDir, "size_cover_$name.png").also { file ->
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }
}
