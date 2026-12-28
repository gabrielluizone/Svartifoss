package com.svartifoss.snfell.debug

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.ContextThemeWrapper
import android.view.View
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PlayerBackgroundStyle
import com.svartifoss.snfell.common.scene.SceneFaces
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import java.io.File
import timber.log.Timber

/**
 * One picture with every layout of `common/scene` in every state it has to look right in, to put
 * beside the approved drawings. Each cell is the miniature of the Watch tab, with the settings each
 * layout starts with.
 *
 * ```
 * adb push cover1.png cover2.png /data/local/tmp/
 * adb shell am broadcast -n com.svartifoss.snfell/.debug.SceneSheetReceiver \
 *     --es covers /data/local/tmp/cover1.png,/data/local/tmp/cover2.png [--es layouts basalt] [--ei size 300]
 * adb shell run-as com.svartifoss.snfell cat files/scene_sheet.png > scene_sheet.png
 * ```
 *
 * The log says when it is ready. Exists in debug builds only, and its manifest entry requires
 * `DUMP`.
 */
class SceneSheetReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val wanted = intent.getStringExtra("layouts")?.split(',')
        val layouts = SceneFaces.KEYS.filter { wanted == null || it in wanted }
        val covers = intent.getStringExtra("covers")?.split(',').orEmpty()
                .mapNotNull { BitmapFactory.decodeFile(it) }
        val size = intent.getIntExtra("size", 300)
        // Settings for every cell, "key=value,key=value", and the columns to draw.
        val set = intent.getStringExtra("set")?.split(',').orEmpty()
                .mapNotNull { it.split('=', limit = 2).takeIf { pair -> pair.size == 2 }?.let { pair -> pair[0] to pair[1] } }
        val columns = intent.getStringExtra("states")?.split(',')?.map { it.toInt() } ?: STATES.indices.toList()
        if (layouts.isEmpty() || covers.isEmpty()) {
            Timber.w("Scene sheet: %d layouts and %d covers", layouts.size, covers.size)
            return
        }

        val sheet = Bitmap.createBitmap(size * columns.size, size * layouts.size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(sheet).apply { drawColor(0xFF2A2A2E.toInt()) }
        val preview = WatchPreviewView(ContextThemeWrapper(app, R.style.AppTheme)).apply {
            setModerationPreviewMode(true)
            val exactly = View.MeasureSpec.makeMeasureSpec(size, View.MeasureSpec.EXACTLY)
            measure(exactly, exactly)
            layout(0, 0, size, size)
        }
        val cells = layouts.flatMapIndexed { row, layout ->
            columns.mapIndexed { column, index -> Cell(layout, STATES[index], row, column) }
        }.iterator()

        // One a message, so that the main thread is never held for long.
        val handler = Handler(Looper.getMainLooper())
        fun next() {
            if (!cells.hasNext()) {
                File(app.filesDir, "scene_sheet.png").outputStream().use {
                    sheet.compress(Bitmap.CompressFormat.PNG, 100, it)
                }
                Timber.i("Scene sheet ready: %d by %d", sheet.width, sheet.height)
                return
            }
            val cell = cells.next()
            val state = cell.state
            val started = SystemClock.elapsedRealtime()
            preview.setNowPlaying(covers[cell.row % covers.size].takeIf { state.cover }, state.title, state.artist)
            preview.setPlayback(state.playing, (state.heard * LENGTH_MS).toLong(), LENGTH_MS)
            val shown = if (state.alwaysOn) MiscPreferences.WEAR_AOD_STYLE.key to "follow"
                    else MiscPreferences.WEAR_SCREEN_FACE.key to cell.layout
            val settings = mutableMapOf(MiscPreferences.WEAR_SCREEN_FACE.key to cell.layout)
            settings.putAll(set)
            // The miniature has a cover of its own for a song without one, so a layout that lies on
            // the ordinary background only shows what it does without a cover when that one hides it.
            if (!state.cover && SceneFaces.of(cell.layout)?.drawsCover == false) {
                settings[MiscPreferences.ALBUM_ART_STYLE.key] = PlayerBackgroundStyle.HIDDEN.preferenceValue
            }
            preview.showPreference(shown.first, shown.second, settings)
            canvas.save()
            canvas.translate(cell.column * size.toFloat(), cell.row * size.toFloat())
            preview.draw(canvas)
            canvas.restore()
            Timber.d("Scene sheet: %s %d in %d ms", cell.layout, cell.column, SystemClock.elapsedRealtime() - started)
            handler.post(::next)
        }
        handler.post(::next)
    }

    private class Cell(val layout: String, val state: State, val row: Int, val column: Int)

    private class State(
            val heard: Float, val title: String = "Harbour Lights", val artist: String = "The Long Weekend",
            val playing: Boolean = true, val alwaysOn: Boolean = false, val cover: Boolean = true)

    private companion object {
        const val LENGTH_MS = 236_000L

        val STATES = listOf(
                State(.04f), State(.56f), State(.97f), State(.56f, playing = false),
                State(.56f, alwaysOn = true), State(.56f, cover = false),
                State(.3f, title = "7", artist = "X"),
                State(.3f, title = "The Day We Drove to the End of the Coast and Back Again, Pt. 2",
                        artist = "Somebody & The Long Weekend Orchestra"),
                State(.3f, title = "Группа крови", artist = "Кино"),
                State(.3f, title = "أغنية المطر الطويلة", artist = "فيروز"),
                State(.3f, title = "夜の音楽と雨の降る街", artist = "東京事変"),
                State(.3f, title = "Người ở đừng về", artist = "Sơn Tùng"))
    }
}
