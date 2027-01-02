package com.svartifoss.snfell.watch.screenshots

import android.content.Context
import android.content.Intent
import android.os.SystemClock
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.watch.view.MainActivity
import java.io.File
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

/** Every layout in the real app on a TicWatch Pro 5's size, over the covers that text is lost on. */
@RunWith(AndroidJUnit4::class)
class ReadingSurveyDeviceTest {

    private val context: Context get() = InstrumentationRegistry.getInstrumentation().targetContext

    @Test fun bare() = survey("bare", FACES, listOf("white", "paper", "citrus", "sunset", "stairs"), bare = true)

    @Test fun shipped() = survey("own", FACES, listOf("white", "paper", "citrus", "sunset"), bare = false)

    @Test fun paused() = survey("paused", FACES, listOf("white", "sunset"), bare = true, playing = false)

    @Test fun washes() {
        for (wash in listOf("poster", "studio", "bloom", "vignette", "velvet", "noir", "mesh", "expressive")) {
            this.wash = wash
            survey("wash_$wash", listOf("poster"), listOf("white", "paper"), bare = false)
        }
    }

    @Test fun blurred() {
        survey("own", listOf("split", "expressive", "carousel", "chat"), listOf("white", "paper", "citrus", "sunset", "stairs"), bare = false)
    }

    @Test fun picked() {
        picked = true
        survey("picked", listOf("classic", "expressive", "material", "poster", "studio", "ribbon", "now_playing", "kitkat"),
                listOf("white", "paper", "citrus"), bare = true)
    }

    @Test fun lost() {
        survey("bare", listOf("classic", "matejdro", "poster", "studio", "split", "note", "verse", "metadata", "artist", "ribbon", "immersive"),
                listOf("stairs", "citrus", "sunset"), bare = true)
        survey("own", listOf("classic", "split", "poster", "matejdro"), listOf("white", "citrus"), bare = false)
    }

    @Test fun again() {
        survey("bare", listOf("classic"), listOf("sunset", "stairs", "citrus"), bare = true)
        survey("own", listOf("classic", "split"), listOf("citrus"), bare = false)
        survey("bare", listOf("poster", "note", "metadata", "matejdro", "studio"), listOf("stairs", "citrus"), bare = true)
    }

    @Test fun remade() {
        val six = listOf("vinyl", "halo", "aurora", "eclipse", "spectrum", "depth")
        overCover = true
        survey("cover", six, listOf("white", "citrus", "stairs", "sunset"), bare = true)
    }

    private var overCover = false
    private var picked = false
    private var wash: String? = null

    @Test fun scenes() = survey("scene", listOf("swell", "side_a", "cassette", "satellite"), listOf("white", "citrus", "stairs"), bare = true)

    private fun survey(name: String, faces: List<String>, covers: List<String>, bare: Boolean, playing: Boolean = true) {
        DeviceScreenshots.prepare()
        DeviceScreenshots.shell("wm density ${context.resources.displayMetrics.widthPixels * 160 / 233}")
        SystemClock.sleep(2_000)
        try {
            for (face in faces) for (cover in covers) {
                val picture = "survey_${name}_${face}_$cover"
                try {
                    wear(face, bare)
                    play(cover, playing, zones = face == "classic" || face == "matejdro") {
                        DeviceScreenshots.capture(picture)
                    }
                } catch (e: Throwable) {
                    android.util.Log.w("Screenshots", picture, e)
                    DeviceScreenshots.capture("${picture}__failed")
                }
            }
        } finally {
            DeviceScreenshots.shell("wm density reset")
        }
    }

    private fun wear(face: String, bare: Boolean) {
        val settings = JSONObject(InstrumentationRegistry.getInstrumentation().context.assets
                .open("default_config.json").bufferedReader().use { it.readText() }).getJSONObject("preferences")
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().apply {
            for (key in settings.keys()) {
                when (val value = settings.getJSONObject(key).get("value")) {
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            putString("wear_screen_face", face)
            putBoolean("always_show_time@$face", true)
            if (picked) for (at in listOf("", "@$face")) {
                putString("wear_progress_color_mode$at", "custom")
                putString("wear_progress_custom_color$at", "#FFC928")
                if (face == "kitkat") putString("wear_transport_style$at", "accent_outline")
            }
            wash?.let { putString("wear_background_layers@$face", "1|w.$it|f.bold.100.album") }
            if (bare) {
                if (overCover) putBoolean("wear_scene_ground@$face", false)
                putString("album_art_style@$face", "cover")
                putBoolean("dim_album_art@$face", false)
                putInt("album_art_dim_strength", 0)
                remove("album_art_dim_strength@$face")
                putInt("album_art_dim_strength@$face", 0)
                putString("wear_accent_floor@$face", "off")
                putString("wear_background_layers@$face", "1")
            }
        }.commit()
    }

    private fun play(cover: String, playing: Boolean, zones: Boolean, shoot: () -> Unit) {
        val local = context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE)
        local.edit().putInt("gesture_guide_version", 99).commit()
        com.svartifoss.snfell.watch.view.guide.GestureTip.entries.forEach {
            com.svartifoss.snfell.watch.view.guide.GestureTips.noteUsed(local, it)
        }
        InstrumentationRegistry.getInstrumentation().uiAutomation
                .grantRuntimePermission(context.packageName, "android.permission.POST_NOTIFICATIONS")
        val (title, artist) = SONGS.getValue(cover)
        val file = File(context.cacheDir, "survey_$cover.png")
        InstrumentationRegistry.getInstrumentation().context.assets.open("$cover.png").use { from ->
            file.outputStream().use { from.copyTo(it) }
        }
        NoNotice.start(context.applicationContext as android.app.Application)
        ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use {
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                SimulatedSongReceiver().onReceive(context, Intent()
                        .putExtra("title", title).putExtra("artist", artist)
                        .putExtra("position", 83_000L).putExtra("duration", 236_000L)
                        .putExtra("playing", playing).putExtra("buttons", !zones && !picked).putExtra("zones", zones)
                        .putExtra("cover", file.path))
            }
            SystemClock.sleep(2_000)
            shoot()
        }
    }

    private companion object {
        val FACES = listOf("classic", "matejdro", "expressive", "material", "poster", "studio", "immersive", "carousel",
                "chat", "split", "note", "verse", "metadata", "artist", "ribbon", "frame", "now_playing", "kitkat")
        val SONGS = mapOf("white" to ("Blank Page" to "Nobody Yet"), "paper" to ("Paper Garden" to "Sol & Vera"),
                "citrus" to ("Citrus" to "Tropical Static"), "sunset" to ("Harbour Lights" to "The Long Weekend"),
                "stairs" to ("Midnight Blueprint" to "Cobalt Room"))
    }
}
