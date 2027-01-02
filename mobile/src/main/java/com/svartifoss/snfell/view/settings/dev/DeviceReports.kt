package com.svartifoss.snfell.view.settings.dev

import android.app.ActivityManager
import android.content.Context
import android.os.Build
import android.os.PowerManager
import android.text.SpannableStringBuilder
import android.text.format.Formatter
import androidx.core.app.NotificationManagerCompat
import androidx.core.os.ConfigurationCompat
import androidx.core.text.color
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.music.OnlineArtworkCache
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.music.QueueArtworkResolver
import com.svartifoss.snfell.music.RemoteArtworkCache
import com.svartifoss.snfell.music.ShortcutArtworkStore
import com.svartifoss.snfell.music.ShortcutTrackCache
import com.svartifoss.snfell.music.StreamingShortcutLinks
import com.svartifoss.snfell.music.CompanionLink
import com.svartifoss.snfell.music.WatchAudioAccess
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsContrast
import com.svartifoss.snfell.view.settings.PhoneTheme
import java.io.File
import java.util.Locale

private fun Context.answer(value: Boolean) = getString(if (value) R.string.dev_yes else R.string.dev_no)
private fun Context.bytes(size: Long) = Formatter.formatShortFileSize(this, size)

internal fun buildPhoneReport(context: Context): String = with(context) {
    val manager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val power = getSystemService(Context.POWER_SERVICE) as PowerManager
    val memory = ActivityManager.MemoryInfo().also(manager::getMemoryInfo)
    val runtime = Runtime.getRuntime()
    val configuration = resources.configuration
    buildString {
        fun flag(label: Int, value: Boolean) = appendLine("${getString(label)} · ${answer(value)}")
        flag(R.string.dev_access_listener, NotificationService.isEnabled(context))
        flag(R.string.dev_access_notifications, NotificationManagerCompat.from(context).areNotificationsEnabled())
        flag(R.string.dev_access_media, QueueArtworkResolver.hasMediaPermission(context))
        if (CompanionLink.COMMANDS.offered(context)) {
            flag(R.string.dev_access_commands, CompanionLink.entries.any { it.exists(context) })
        }
        if (WatchAudioAccess.offered(context)) flag(R.string.dev_access_output, WatchAudioAccess.isOn(context))
        appendLine()
        flag(R.string.dev_power_saving, power.isPowerSaveMode)
        flag(R.string.dev_power_exempt, power.isIgnoringBatteryOptimizations(packageName))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            flag(R.string.dev_power_restricted, manager.isBackgroundRestricted)
        }
        appendLine()
        flag(R.string.dev_memory_low, memory.lowMemory)
        appendLine("${getString(R.string.dev_memory_available)} · ${bytes(memory.availMem)}")
        appendLine(getString(R.string.dev_memory_heap))
        appendLine("${bytes(runtime.totalMemory() - runtime.freeMemory())} / ${bytes(runtime.maxMemory())}")
        appendLine()
        appendLine("${configuration.screenWidthDp} × ${configuration.screenHeightDp} dp · ${configuration.densityDpi} dpi")
        appendLine("${getString(R.string.dev_display_font_scale)} · ${configuration.fontScale}×")
        appendLine("${getString(R.string.dev_display_language)} · ${ConfigurationCompat.getLocales(configuration).toLanguageTags()}")
        flag(R.string.dev_display_theme, PhoneTheme.isDark(context))
    }
}

/** Only totals leave this function. A playlist id or a user-chosen filename can be private. */
internal fun buildStorageReport(context: Context): String = with(context) {
    buildString {
        fun folder(label: Int, directory: File, indent: String = "") {
            var count = 0
            var size = 0L
            directory.walkTopDown().filter { it.isFile }.forEach {
                count++
                size += it.length()
            }
            appendLine(indent + getString(label))
            appendLine(indent + getString(R.string.dev_storage_line, count, bytes(size)))
        }
        folder(R.string.dev_storage_files, filesDir)
        folder(R.string.dev_storage_shortcuts, ShortcutArtworkStore.backupDirectory(context), "  ")
        appendLine()
        folder(R.string.dev_storage_cache, cacheDir)
        folder(R.string.dev_storage_queue, File(cacheDir, RemoteArtworkCache.FOLDER), "  ")
        folder(R.string.dev_storage_online, File(cacheDir, OnlineArtworkCache.FOLDER), "  ")
        folder(R.string.dev_storage_tracks, File(cacheDir, ShortcutTrackCache.FOLDER), "  ")
        appendLine()
        appendLine("${getString(R.string.dev_storage_free)} · ${bytes(filesDir.usableSpace)}")
    }
}

internal fun buildColorReport(context: Context, accent: Int): CharSequence = with(context) {
    val background = PhoneTheme.background(context)
    val prefs = PreferenceManager.getDefaultSharedPreferences(context)
    SpannableStringBuilder().apply {
        fun swatch(label: Int, argb: Int) {
            color(argb) { append("● ") }
            append(getString(label)).append(" ")
            appendLine(String.format(Locale.ROOT, "#%06X", argb and 0xFFFFFF))
            if (label != R.string.dev_color_page) {
                val ratio = SvtfsContrast.contrastRatio(argb, background)
                appendLine("  ${getString(R.string.dev_color_ratio)} ${"%.2f".format(ratio)}:1")
            }
        }
        swatch(R.string.dev_color_page, background)
        swatch(R.string.dev_color_current, accent)
        swatch(R.string.dev_color_fallback, SvtfsAccent.withoutCover(context))
        swatch(R.string.dev_color_text, SvtfsAccent.contrastSafe(accent, background))
        swatch(R.string.dev_color_glyph, SvtfsAccent.contrastSafe(context, accent))
        appendLine()
        val system = PhoneTheme.usesSystemColors(context)
        appendLine("${getString(R.string.dev_display_system)} · ${answer(system)}")
        if (!system) {
            val dynamic = prefs.getBoolean("dynamic_accent_color", true)
            appendLine("${getString(R.string.dev_display_dynamic)} · ${answer(dynamic)}")
            if (dynamic) {
                val follow = prefs.getBoolean(SvtfsAccent.FOLLOWS_WATCH_PREF, false)
                appendLine("${getString(R.string.dev_display_follow)} · ${answer(follow)}")
            }
        }
    }
}

/** Action types are enough to compare the assignments. Omit personal titles, links and task names. */
internal fun buildControlsReport(context: Context, config: ActionConfig): String = with(context) {
    buildString {
        appendLine(getString(R.string.dev_controls_key))
        for (playing in listOf(true, false)) {
            val actions = if (playing) config.getPlayingConfig() else config.getStoppedConfig()
            appendLine()
            appendLine(getString(if (playing) R.string.controls_state_playing else R.string.controls_state_stopped))
            for ((key, action) in actions.getAllActions().sortedBy { it.key.getKey() }) {
                val type = getString(if (key.physicalButton) R.string.dev_controls_physical else R.string.dev_controls_screen)
                appendLine("$type ${key.buttonCode} · ${key.gesture} → ${actionKeyOf(action).substringAfterLast('.')}")
            }
        }
        val menu = config.getActionList().actions
        appendLine()
        appendLine("${getString(R.string.dev_controls_menu)} · ${menu.size}")
        appendLine("${getString(R.string.dev_controls_favorite)} · ${menu.count { it.inQuickPanel }}")
        menu.forEachIndexed { index, action ->
            appendLine("${index + 1}. ${actionKeyOf(action).substringAfterLast('.')}${if (action.inQuickPanel) " ★" else ""}")
        }
    }
}

/** Keep the same positions as the library, even for malformed or repeated links. */
internal fun shortcutDiagnostics(shortcuts: List<PlaylistShortcut>): List<ShortcutDiagnostic> {
    val first = mutableMapOf<String, Int>()
    return shortcuts.mapIndexed { index, shortcut ->
        val info = StreamingShortcutLinks.inspect(shortcut.link)
        val duplicate = first.getOrPut(info.canonicalLink) { index + 1 }.takeIf { it != index + 1 }
        ShortcutDiagnostic(info.service.name, info.contentType.name, info.contentType.offersShuffle,
                shortcut.publicMetadata != null, StreamingShortcutLinks.isSafeLink(shortcut.link), duplicate)
    }
}

internal data class ShortcutDiagnostic(
        val service: String,
        val type: String,
        val shuffle: Boolean,
        val metadata: Boolean,
        val supported: Boolean,
        val duplicateOf: Int?
)

internal fun buildShortcutReport(context: Context): String = with(context) {
    val entries = shortcutDiagnostics(PlaylistShortcutStorage.load(context))
    buildString {
        appendLine("${getString(R.string.dev_shortcut_count)} · ${entries.size}")
        entries.forEachIndexed { index, entry ->
            appendLine()
            appendLine("#${index + 1} · ${entry.service} / ${entry.type}")
            if (!entry.supported) appendLine(getString(R.string.dev_shortcut_invalid))
            entry.duplicateOf?.let { appendLine(getString(R.string.dev_shortcut_duplicate, it)) }
            appendLine("${getString(R.string.dev_shortcut_shuffle)} · ${answer(entry.shuffle)}")
            appendLine("${getString(R.string.dev_shortcut_metadata)} · ${answer(entry.metadata)}")
        }
    }
}
