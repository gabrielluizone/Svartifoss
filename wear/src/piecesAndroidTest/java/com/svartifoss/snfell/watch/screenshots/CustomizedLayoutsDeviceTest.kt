package com.svartifoss.snfell.watch.screenshots

import android.app.Activity
import android.app.Instrumentation
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Shader
import android.os.Handler
import android.os.HandlerThread
import android.os.SystemClock
import android.view.PixelCopy
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.wear.ambient.AmbientLifecycleObserver
import com.matejdro.wearutils.companionnotice.PhoneAppNoticeActivity
import com.matejdro.wearutils.lifecycle.Resource
import com.svartifoss.snfell.common.CustomLists
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.pieces.LayoutKits
import com.svartifoss.snfell.common.pieces.LayoutPieces
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.proto.CustomList
import com.svartifoss.snfell.proto.MusicState
import com.svartifoss.snfell.watch.communication.CustomListItemWithIcon
import com.svartifoss.snfell.watch.communication.CustomListWithBitmaps
import com.svartifoss.snfell.watch.config.PreferencesBus
import com.svartifoss.snfell.watch.debug.SimulatedSongReceiver
import com.svartifoss.snfell.watch.view.MainActivity
import com.svartifoss.snfell.watch.view.guide.GestureTip
import com.svartifoss.snfell.watch.view.guide.GestureTips
import dagger.hilt.android.EntryPointAccessors
import java.io.File
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.math.abs
import kotlinx.coroutines.Job
import org.json.JSONObject
import org.junit.Test
import org.junit.runner.RunWith

/** Every layout with every one of [LayoutPieces] changed, in the real player on the watch. */
@RunWith(AndroidJUnit4::class)
class CustomizedLayoutsDeviceTest {

    private val instrumentation get() = InstrumentationRegistry.getInstrumentation()
    private val context: Context get() = instrumentation.targetContext
    private val prefs by lazy { PreferenceManager.getDefaultSharedPreferences(context) }

    /** The layouts that are not drawn by a scene, as [LayoutKits] have them. */
    @Test fun customized() = onDevice {
        LayoutPieces.facesOf(ThemeAppearance.ALLOWED_BASE_FACES).filterNot { it in SceneFaces.KEYS }.forEach { face ->
            runCatching {
                seen.clear()
                song = null
                wear(face, emptyMap())
                ActivityScenario.launch<MainActivity>(DeviceScreenshots.intentFor(MainActivity::class.java)).use { scenario ->
                    lateinit var player: MainActivity
                    scenario.onActivity {
                        player = it
                        it.lifecycleScope.coroutineContext[Job]!!.children.first().cancel()
                    }
                    play(long = false)
                    SystemClock.sleep(1_500)
                    val strip = Bitmap.createBitmap(SIZE * LayoutKits.ALL.size, SIZE, Bitmap.Config.ARGB_8888)
                    LayoutKits.ALL.forEachIndexed { at, (name, kit) ->
                        val picture = picture(player, face, kit, long = name == "largest", dim = false)
                        Canvas(strip).drawBitmap(picture, (at * SIZE).toFloat(), 0f, null)
                    }
                    keep("custom_$face.png") { file ->
                        file.outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                }
            }.onFailure { android.util.Log.w("Screenshots", "customized $face", it) }
        }
    }

    /** The published themes, in the player: with a short title, with a long one and dimmed. */
    @Test fun published() = onDevice {
        instrumentation.context.assets.list("")!!.filter { it.length == 41 && it.endsWith(".json") }.sorted().forEach { file ->
            withinAMinute("theme $file") {
                val theme = JSONObject(instrumentation.context.assets.open(file).bufferedReader().use { it.readText() })
                val settings = theme.getJSONObject("settings")
                seen.clear()
                song = null
                prefs.edit().apply {
                    prefs.all.keys.filter { it.endsWith("@custom_active") }.forEach { remove(it) }
                    for (key in settings.keys()) {
                        val value = settings.get(key).let { if (it is JSONObject) it.get("value") else it }
                        if (value is Boolean) putBoolean("$key@custom_active", value)
                        else putString("$key@custom_active", value.toString())
                    }
                    putString("wear_screen_face", theme.getString("baseFace"))
                    putString(MiscPreferences.WEAR_ACTIVE_CUSTOM_THEME_ID.key, theme.getString("id"))
                    putBoolean(MiscPreferences.WEAR_CUSTOM_THEME_COMPLETE.key, true)
                    putString(MiscPreferences.WEAR_CUSTOM_THEME_SCHEMA.key, ThemeAppearance.CURRENT_SCHEMA.toString())
                }.commit()
                ActivityScenario.launch<MainActivity>(DeviceScreenshots.intentFor(MainActivity::class.java)).use { scenario ->
                    lateinit var player: MainActivity
                    scenario.onActivity {
                        player = it
                        it.lifecycleScope.coroutineContext[Job]!!.children.first().cancel()
                    }
                    play(long = false)
                    SystemClock.sleep(1_500)
                    val strip = Bitmap.createBitmap(SIZE * 3, SIZE, Bitmap.Config.ARGB_8888)
                    for (at in 0..2) {
                        if (dimmed) ambient(player, false)
                        play(long = at == 1)
                        PreferencesBus.postValue(prefs)
                        SystemClock.sleep(700)
                        if (at == 2) ambient(player, true)
                        SystemClock.sleep(600)
                        Canvas(strip).drawBitmap(settled(player), (at * SIZE).toFloat(), 0f, null)
                    }
                    if (dimmed) ambient(player, false)
                    keep("theme_${file.take(8)}.png") { out ->
                        out.outputStream().use { strip.compress(Bitmap.CompressFormat.PNG, 100, it) }
                    }
                }
            }
        }
    }

    /** A theme that never stands still can keep the main thread from being idle, which tests wait for. */
    private fun withinAMinute(name: String, work: () -> Unit) {
        android.util.Log.w("Screenshots", "$name starts")
        val worker = Thread {
            runCatching(work).onFailure { android.util.Log.w("Screenshots", name, it) }
        }
        worker.start()
        worker.join(60_000)
        if (worker.isAlive) {
            android.util.Log.w("Screenshots", "$name is stuck: " + worker.stackTrace.take(12).joinToString(" < "))
            DeviceScreenshots.shell("input keyevent KEYCODE_HOME")
            worker.interrupt()
            worker.join(5_000)
        }
    }

    private fun onDevice(work: () -> Unit) {
        DeviceScreenshots.prepare()
        for (scale in listOf("animator_duration_scale", "transition_animation_scale", "window_animation_scale"))
            DeviceScreenshots.shell("settings put global $scale 0")
        DeviceScreenshots.shell("svc power stayon true")
        val local = context.getSharedPreferences("local_ui_state", Context.MODE_PRIVATE)
        local.edit().putInt("gesture_guide_version", 99).commit()
        GestureTip.entries.forEach { GestureTips.noteUsed(local, it) }
        runCatching {
            instrumentation.uiAutomation.grantRuntimePermission(
                    context.packageName, "android.permission.POST_NOTIFICATIONS")
        }
        val notice = instrumentation.addMonitor(PhoneAppNoticeActivity::class.java.name,
                Instrumentation.ActivityResult(Activity.RESULT_CANCELED, null), true)
        ship()
        try {
            work()
        } finally {
            instrumentation.removeMonitor(notice)
        }
    }

    private fun minute() = System.currentTimeMillis() / 60_000L

    private val seen = HashMap<String, Bitmap>()
    private var song: Boolean? = null
    private var dimmed = false

    private fun picture(
            player: MainActivity, face: String, settings: Map<String, Any>, long: Boolean, dim: Boolean
    ): Bitmap = seen.getOrPut("$long $dim ${settings.toSortedMap()} ${minute()}") {
        if (dimmed) ambient(player, false)
        play(long)
        wear(face, settings)
        PreferencesBus.postValue(prefs)
        instrumentation.waitForIdleSync()
        if (dim) {
            SystemClock.sleep(150)
            ambient(player, true)
        }
        SystemClock.sleep(if (dim) 500 else 300)
        settled(player)
    }

    /** The screen once it has stopped changing. */
    private fun settled(player: MainActivity): Bitmap {
        var last = screen(player)
        var same = 0
        repeat(14) {
            SystemClock.sleep(70)
            val now = screen(player)
            if (now.sameAs(last)) same++ else same = 0
            last = now
            if (same == 2) return last
        }
        return last
    }

    private val copies by lazy { Handler(HandlerThread("copies").apply { start() }.looper) }

    private fun screen(player: MainActivity): Bitmap {
        val picture = Bitmap.createBitmap(SIZE, SIZE, Bitmap.Config.ARGB_8888)
        val done = CountDownLatch(1)
        PixelCopy.request(player.window, picture, { done.countDown() }, copies)
        done.await(3, TimeUnit.SECONDS)
        return picture
    }

    private fun ambient(player: MainActivity, on: Boolean) {
        dimmed = on
        instrumentation.runOnMainSync {
            val callback = MainActivity::class.java.getDeclaredField("ambientCallback")
                    .apply { isAccessible = true }
                    .get(player) as AmbientLifecycleObserver.AmbientLifecycleCallback
            if (on) callback.onEnterAmbient(AmbientLifecycleObserver.AmbientDetails(false, false))
            else callback.onExitAmbient()
        }
    }

    private val connection by lazy {
        EntryPointAccessors.fromApplication(
                context.applicationContext, SimulatedSongReceiver.Access::class.java).phoneConnection()
    }

    /** A song that stands still, with an app's mark, three buttons and a queue. */
    private fun play(long: Boolean) {
        if (song == long) return
        val first = song == null
        song = long
        val title = if (long) LayoutPieces.LONG_TITLE else "Harbour Lights"
        val artist = if (long) LayoutPieces.LONG_ARTIST else "The Long Weekend"
        instrumentation.runOnMainSync {
            if (first) SimulatedSongReceiver().onReceive(context, android.content.Intent()
                    .putExtra("title", title).putExtra("artist", artist).putExtra("cover", cover.path)
                    .putExtra("position", 83_000L).putExtra("duration", 236_000L)
                    .putExtra("playing", true).putExtra("buttons", true))
            val state = MusicState.newBuilder().setTitle(title).setArtist(artist).setPlaying(true)
                    .setPositionMs(83_400L).setDurationMs(236_000L).setPositionAgeMs(0L)
                    .setPlaybackSpeed(.00001f).setSeekable(true).setVolume(.5f).build()
            connection.playbackClock.onMusicState(state, SystemClock.elapsedRealtime())
            connection.musicState.postValue(Resource.success(state))
            connection.sourceIcon.postValue(mark)
            fun entry(id: String, name: String, by: String) = CustomListItemWithIcon(
                    CustomList.ListEntry.newBuilder().setEntryId(id).setEntryTitle(name).setEntrySubtitle(by).build(), null)
            connection.customList.postValue(CustomListWithBitmaps(1L, CustomLists.PLAYLIST, listOf(
                    entry("1", title, artist), entry("2", "Citrus", "Tropical Static"),
                    entry("3", "Paper Garden", "Sol & Vera")), "1"))
        }
        SystemClock.sleep(700)
    }

    private val mark by lazy {
        Bitmap.createBitmap(48, 48, Bitmap.Config.ARGB_8888).apply {
            Canvas(this).drawCircle(24f, 24f, 20f, Paint(1).apply { color = 0xFFFFC800.toInt() })
        }
    }

    private val cover by lazy {
        File(context.cacheDir, "cover_pieces.png").also { file ->
            val picture = Bitmap.createBitmap(400, 400, Bitmap.Config.ARGB_8888)
            val ink = Paint(1)
            Canvas(picture).apply {
                ink.shader = LinearGradient(0f, 0f, 0f, 400f,
                        intArrayOf(0xFF2B1B6A.toInt(), 0xFFE0566B.toInt(), 0xFFFFB45A.toInt()), null, Shader.TileMode.CLAMP)
                drawRect(0f, 0f, 400f, 400f, ink)
                ink.shader = null
                ink.color = 0xFFFFE9A8.toInt()
                drawCircle(265f, 205f, 62f, ink)
                ink.color = 0xFF17305C.toInt()
                drawRect(0f, 285f, 400f, 400f, ink)
                ink.color = 0xFF2C8C8C.toInt()
                drawRect(40f, 315f, 250f, 327f, ink)
            }
            file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private lateinit var shipped: Map<String, Any?>
    private var worn: Set<String> = emptySet()

    /** What a new install has. */
    private fun ship() {
        val settings = JSONObject(instrumentation.context.assets.open("default_config.json")
                .bufferedReader().use { it.readText() }).getJSONObject("preferences")
        prefs.edit().clear().apply {
            for (key in settings.keys()) when (val value = settings.getJSONObject(key).get("value")) {
                is Boolean -> putBoolean(key, value)
                else -> putString(key, value.toString())
            }
            putBoolean("wear_album_art_fade", false)
            putBoolean("wear_album_color_fade", false)
        }.commit()
        shipped = HashMap(prefs.all)
    }

    private fun wear(face: String, settings: Map<String, Any>) {
        prefs.edit().apply {
            fun put(key: String, value: Any?) {
                when (value) {
                    null -> remove(key)
                    is Boolean -> putBoolean(key, value)
                    else -> putString(key, value.toString())
                }
            }
            worn.forEach { put(it, shipped[it]) }
            putString("wear_screen_face", face)
            val named = settings.mapKeys { (key, _) -> if (FaceScopedPreferences.isScoped(key)) "$key@$face" else key }
            named.forEach { (key, value) -> put(key, value) }
            worn = named.keys
        }.commit()
    }

    /** How many of the points a person would see a difference in. */
    private fun differs(one: Bitmap, other: Bitmap): Int {
        val first = IntArray(SIZE * SIZE).also { one.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }
        val second = IntArray(SIZE * SIZE).also { other.getPixels(it, 0, SIZE, 0, 0, SIZE, SIZE) }
        return first.indices.count { at ->
            val a = first[at]
            val b = second[at]
            abs(Color.red(a) - Color.red(b)) + abs(Color.green(a) - Color.green(b)) + abs(Color.blue(a) - Color.blue(b)) > 36
        }
    }

    private fun sheet(face: String, cells: List<Pair<String, List<Bitmap>>>) {
        val across = 10
        val cell = 104
        val sheet = Bitmap.createBitmap(across * (cell * 2 + 8), (cells.size + across - 1) / across * (cell + 16),
                Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF303036.toInt()) }
        val ink = Paint(Paint.ANTI_ALIAS_FLAG or Paint.FILTER_BITMAP_FLAG).apply { color = Color.WHITE; textSize = 12f }
        cells.forEachIndexed { index, (name, pictures) ->
            val x = (index % across * (cell * 2 + 8)).toFloat()
            val y = (index / across * (cell + 16)).toFloat()
            canvas.drawText(name, x + 2f, y + 12f, ink)
            pictures.forEachIndexed { at, picture ->
                val left = x + at * cell
                canvas.drawBitmap(picture, null, RectF(left, y + 15f, left + cell - 2, y + 13f + cell), ink)
            }
        }
        keep("pieces_watch_$face.png") { file ->
            file.outputStream().use { sheet.compress(Bitmap.CompressFormat.PNG, 100, it) }
        }
    }

    private fun keep(name: String, write: (File) -> Unit) {
        val file = File(context.getExternalFilesDir(null), name)
        write(file)
        DeviceScreenshots.shell("cp ${file.path} ${DeviceScreenshots.DIR}/$name")
    }

    private companion object {
        const val SIZE = 227
        const val PARTS = 10
    }
}
