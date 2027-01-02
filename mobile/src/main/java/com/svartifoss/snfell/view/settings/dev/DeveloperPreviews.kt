package com.svartifoss.snfell.view.settings.dev

import android.app.Activity
import android.content.Context
import android.content.res.ColorStateList
import android.widget.CheckBox
import android.widget.SeekBar
import android.widget.TextView
import androidx.appcompat.app.AlertDialog
import com.google.android.gms.wearable.Wearable
import com.matejdro.wearutils.messages.sendMessageToNearestClient
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.watchface.WatchPreviewFullScreen
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

private fun Context.choose(title: Int, labels: List<Int>, select: (Int) -> Unit) {
    AlertDialog.Builder(this).setTitle(title)
            .setItems(labels.map { getString(it) }.toTypedArray()) { _, which -> select(labels[which]) }
            .setNegativeButton(android.R.string.cancel, null)
            .show().applySvtfsDialogStyling()
}

internal fun previewQuickStart(context: Context) {
    context.choose(R.string.dev_preview_guide, listOf(R.string.dev_guide_pending, R.string.dev_guide_ready)) {
        QuickStartActivity.preview(context, it == R.string.dev_guide_pending)
    }
}

internal fun previewNotices(context: Context) {
    val detail = context.getString(R.string.dev_notice_detail)
    context.choose(R.string.dev_preview_notices, listOf(R.string.dev_notice_success, R.string.dev_notice_info,
            R.string.dev_notice_error, R.string.dev_notice_action)) { choice ->
        val title = context.getString(choice)
        when (choice) {
            R.string.dev_notice_success -> Notice.done(context, title, detail)
            R.string.dev_notice_info -> Notice.info(context, title, detail = detail)
            R.string.dev_notice_error -> Notice.error(context, R.string.dev_notice_error_text)
            R.string.dev_notice_action -> Notice.info(context, title, detail = detail,
                    action = Notice.Action(R.string.dev_notice_retry) { Notice.done(it, R.string.dev_notice_success) })
        }
    }
}

internal fun openScreenOnWatch(context: Context, scope: CoroutineScope) {
    val screens = mapOf(R.string.community_theme_detail_surface_player to CommPaths.MESSAGE_OPEN_APP,
            R.string.action_open_lyrics to CommPaths.MESSAGE_OPEN_LYRICS,
            R.string.dev_watch_pinch to CommPaths.MESSAGE_OPEN_PINCH_CALIBRATION)
    context.choose(R.string.dev_open_on_watch, screens.keys.toList()) { target ->
        scope.launch {
            val sent = try {
                withTimeoutOrNull(8000L) {
                    Wearable.getMessageClient(context).sendMessageToNearestClient(
                            Wearable.getNodeClient(context), screens.getValue(target))
                } != null
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                false
            }
            if (sent) Notice.done(context, R.string.dev_watch_sent)
            else Notice.error(context, R.string.dev_watch_failed)
        }
    }
}

private data class Display(val name: String, val round: Boolean, val width: Int, val height: Int, val density: Float)

private val surfaceLabels = mapOf(
        PreviewSurface.PLAYER to R.string.community_theme_detail_surface_player,
        PreviewSurface.AOD to R.string.community_theme_detail_surface_aod,
        PreviewSurface.VOLUME to R.string.community_theme_detail_surface_volume,
        PreviewSurface.SEEK to R.string.community_theme_detail_surface_progress,
        PreviewSurface.QUICK_PANEL to R.string.community_theme_detail_surface_quick_panel,
        PreviewSurface.QUEUE to R.string.community_theme_detail_surface_queue,
        PreviewSurface.LYRICS to R.string.action_open_lyrics,
        PreviewSurface.MINI_BUTTONS to R.string.watch_section_mini_buttons)

/** Local preview only. Neither the device profile nor simulated playback is saved. */
internal fun previewWatch(activity: Activity, watch: WatchInfo?, accent: Int) = with(activity) {
    val displays = buildList {
        if (watch != null && watch.displayWidth > 0 && watch.displayHeight > 0 && watch.displayDensity > 0f) {
            add(Display(getString(R.string.dev_preview_current), watch.roundWatch,
                    watch.displayWidth, watch.displayHeight, watch.displayDensity))
        }
        for (dp in listOf(160, 192, 233)) {
            add(Display(getString(R.string.dev_preview_round, dp), true, dp * 2, dp * 2, 2f))
        }
        add(Display(getString(R.string.dev_preview_square, 192), false, 384, 384, 2f))
    }
    val view = layoutInflater.inflate(R.layout.dialog_dev_watch_preview, null)
    val preview = view.findViewById<WatchPreviewView>(R.id.dev_watch)
    val long = view.findViewById<CheckBox>(R.id.dev_long)
    val paused = view.findViewById<CheckBox>(R.id.dev_paused)
    val position = view.findViewById<SeekBar>(R.id.dev_position)
    val progress = view.findViewById<TextView>(R.id.dev_progress)
    var device = displays.first()
    var surface = PreviewSurface.PLAYER
    fun playback(target: WatchPreviewView) {
        target.setPlayback(!paused.isChecked, position.progress * 2400L, 240_000L)
    }
    fun render(target: WatchPreviewView) {
        target.setDeviceProfile(device.round, device.width, device.height, device.density)
        target.showPreviewSurface(surface)
        target.setNowPlaying(null, if (long.isChecked) getString(R.string.dev_preview_title) else null,
                if (long.isChecked) getString(R.string.dev_preview_artist) else null)
        playback(target)
    }
    fun selector(id: Int, label: Int, names: List<String>, select: (Int) -> Unit) {
        val button = view.findViewById<TextView>(id)
        var selected = 0
        fun update() { button.text = getString(label) + " · " + names[selected] }
        update()
        button.setOnClickListener {
            AlertDialog.Builder(activity).setTitle(label)
                    .setSingleChoiceItems(names.toTypedArray(), selected) { dialog, which ->
                        selected = which
                        select(which)
                        update()
                        render(preview)
                        dialog.dismiss()
                    }.setNegativeButton(android.R.string.cancel, null)
                    .show().applySvtfsDialogStyling(accent = accent)
        }
    }
    selector(R.id.dev_surface, R.string.dev_preview_surface, surfaceLabels.values.map { getString(it) }) {
        surface = surfaceLabels.keys.elementAt(it)
    }
    selector(R.id.dev_device, R.string.dev_preview_device, displays.map { it.name }) { device = displays[it] }
    preview.setOnClickListener { WatchPreviewFullScreen.show(activity, configure = ::render) }
    long.setOnCheckedChangeListener { _, _ -> render(preview) }
    paused.setOnCheckedChangeListener { _, _ -> playback(preview) }
    progress.text = getString(R.string.dev_preview_progress, position.progress)
    position.progressTintList = ColorStateList.valueOf(accent)
    position.thumbTintList = position.progressTintList
    position.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
        override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
            progress.text = getString(R.string.dev_preview_progress, value)
            playback(preview)
        }
        override fun onStartTrackingTouch(bar: SeekBar) = Unit
        override fun onStopTrackingTouch(bar: SeekBar) = Unit
    })
    render(preview)
    AlertDialog.Builder(activity).setTitle(R.string.dev_watch_preview).setView(view)
            .setPositiveButton(R.string.easter_egg_ok, null).show().applySvtfsDialogStyling(accent = accent)
}
