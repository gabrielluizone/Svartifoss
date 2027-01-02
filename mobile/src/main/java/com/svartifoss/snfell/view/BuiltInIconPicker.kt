package com.svartifoss.snfell.view

import android.app.Activity
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.appcompat.content.res.AppCompatResources
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.SkipGlyphs
import com.svartifoss.snfell.common.TransportGlyph
import com.svartifoss.snfell.common.TransportGlyphs
import com.svartifoss.snfell.common.TransportMark
import com.svartifoss.snfell.music.StreamingShortcutRoutes
import com.svartifoss.snfell.notifications.AppGlyphStore
import java.text.Normalizer
import java.util.concurrent.Executors
import timber.log.Timber

/**
 * What the icon window ([IconPickerWindow]) has to choose from: the marks of the music apps, the
 * app's own glyphs and the installed apps' icons, next to a picture from the gallery. A choice is
 * delivered as a stable [Uri] plus the rendered [Bitmap], so callers feed it through the exact same
 * customIconUri/CustomIconStorage pipeline a gallery image uses (the storage persists the bitmap
 * keyed by the uri, so nothing re-resolves it later).
 *
 * The set below is deliberately not limited to transport/action glyphs - callers already used
 * it for settings-style icons (dark mode, history, bug report) before this file existed, so it
 * stays a general "any icon this app ships" picker rather than narrowing to one category.
 */
object BuiltInIconPicker {

    /** Same drawings and ordering as Playback icons. Each direction is also available
     *  independently, including when an action is assigned to a different touch zone. */
    private val playbackIcons = buildMap {
        for (mark in TransportMark.entries) {
            val label = if (mark == TransportMark.PLAY) R.string.action_play else R.string.action_pause
            TransportGlyph.entries.forEach { put(TransportGlyphs.drawable(mark, it), label to it.preferenceValue) }
        }
        for (next in listOf(false, true)) {
            val label = if (next) R.string.action_skip_next else R.string.action_skip_prev
            SkipGlyphs.choices.filterNot { it == TransportGlyphs.FOLLOW }.forEach {
                put(SkipGlyphs.drawable(it, next), label to it)
            }
        }
    }

    internal val BUILT_IN_ICONS = intArrayOf(
            // The app's own mark, offered first - "use Svartifoss's icon" is one tap away rather
            // than being buried in a list of transport glyphs it has nothing to do with.
            R.drawable.ic_app_brand,
            *playbackIcons.keys.toIntArray(),

            com.svartifoss.snfell.common.R.drawable.action_play,
            com.svartifoss.snfell.common.R.drawable.action_pause,
            com.svartifoss.snfell.common.R.drawable.action_play_pause,
            com.svartifoss.snfell.common.R.drawable.action_play_filled,
            com.svartifoss.snfell.common.R.drawable.action_pause_filled,
            com.svartifoss.snfell.common.R.drawable.action_pause_expressive,
            com.svartifoss.snfell.common.R.drawable.action_stop,
            com.svartifoss.snfell.common.R.drawable.action_skip_next,
            com.svartifoss.snfell.common.R.drawable.action_skip_prev,
            com.svartifoss.snfell.common.R.drawable.action_forward_5,
            com.svartifoss.snfell.common.R.drawable.action_forward_10,
            com.svartifoss.snfell.common.R.drawable.action_forward_15,
            com.svartifoss.snfell.common.R.drawable.action_replay_5,
            com.svartifoss.snfell.common.R.drawable.action_replay_10,
            com.svartifoss.snfell.common.R.drawable.action_replay_15,
            com.svartifoss.snfell.common.R.drawable.action_skip_30_seconds,
            com.svartifoss.snfell.common.R.drawable.action_reverse_30_seconds,
            com.svartifoss.snfell.common.R.drawable.action_restart,
            com.svartifoss.snfell.common.R.drawable.action_like,
            com.svartifoss.snfell.common.R.drawable.action_liked_songs,
            com.svartifoss.snfell.common.R.drawable.action_shuffle,
            com.svartifoss.snfell.common.R.drawable.action_repeat,
            com.svartifoss.snfell.common.R.drawable.action_repeat_one,
            com.svartifoss.snfell.common.R.drawable.action_volume_up,
            com.svartifoss.snfell.common.R.drawable.action_volume_down,
            com.svartifoss.snfell.common.R.drawable.action_volume_off,
            com.svartifoss.snfell.common.R.drawable.action_open_menu,
            com.svartifoss.snfell.common.R.drawable.action_open_playlist,
            // These two ship on the watch already (see StandardIcons's own comment on why they're
            // registered there), but were never added to this picker - the reason "Lyrics" was
            // reported missing here despite the action existing for a full release.
            com.svartifoss.snfell.common.R.drawable.action_open_quick_panel,
            com.svartifoss.snfell.common.R.drawable.action_lyrics,
            com.svartifoss.snfell.common.R.drawable.action_progress,
            com.svartifoss.snfell.common.R.drawable.action_search,
            com.svartifoss.snfell.common.R.drawable.action_custom,
            // Mobile module drawables
            R.drawable.ic_actions_menu,
            R.drawable.ic_album,
            R.drawable.ic_apps,
            R.drawable.ic_arrow_down,
            R.drawable.ic_arrow_left,
            R.drawable.ic_arrow_up,
            R.drawable.ic_autorenew,
            R.drawable.ic_bell,
            R.drawable.ic_bolt,
            R.drawable.ic_bug_report,
            R.drawable.ic_category,
            R.drawable.ic_check_circle,
            R.drawable.ic_chevron_right,
            R.drawable.ic_colors,
            R.drawable.ic_cross_black,
            R.drawable.ic_dark_mode,
            R.drawable.ic_delete,
            R.drawable.ic_download,
            R.drawable.ic_drag_handle,
            R.drawable.ic_export,
            R.drawable.ic_format_paint,
            R.drawable.ic_gamepad,
            R.drawable.ic_help,
            R.drawable.ic_history,
            R.drawable.ic_import,
            R.drawable.ic_light_mode,
            R.drawable.ic_menu_camera,
            R.drawable.ic_menu_gallery,
            R.drawable.ic_menu_manage,
            R.drawable.ic_menu_send,
            R.drawable.ic_menu_share,
            R.drawable.ic_menu_slideshow,
            R.drawable.ic_mini_next,
            R.drawable.ic_mini_prev,
            R.drawable.ic_more_vert,
            R.drawable.ic_music_note,
            R.drawable.ic_music_off,
            R.drawable.ic_nav_actions,
            R.drawable.ic_nav_playing,
            R.drawable.ic_nav_settings,
            R.drawable.ic_nav_stopped,
            R.drawable.ic_nav_tutorial,
            R.drawable.ic_open_in_new,
            R.drawable.ic_paint_roller,
            R.drawable.ic_palette,
            R.drawable.ic_pause_black,
            R.drawable.ic_phone,
            R.drawable.ic_play_black,
            R.drawable.ic_plus,
            R.drawable.ic_send_to_mobile,
            R.drawable.ic_settings,
            R.drawable.ic_share,
            R.drawable.ic_update_available,
            R.drawable.ic_watch,
            R.drawable.ic_watch_off,
            R.drawable.ic_playlist_play,
            // Already shipping in the app (settings-row icons, mostly) but never reachable from
            // this picker - the rest of what prompted "I think more icons used in the app are
            // missing here". Brand-specific marks (YouTube Music, Buy Me a Coffee) are
            // deliberately left out: they identify one specific external service, and offering
            // them as a generic custom-action icon would misrepresent whatever the user assigns
            // them to.
            R.drawable.ic_always_on,
            R.drawable.ic_archived_options,
            R.drawable.ic_backdrop_style,
            R.drawable.ic_blur,
            R.drawable.ic_brightness_medium,
            R.drawable.ic_clock,
            R.drawable.ic_contrast,
            R.drawable.ic_devices_wearables,
            R.drawable.ic_dim_style,
            R.drawable.ic_email,
            R.drawable.ic_favorite,
            R.drawable.ic_gamepad_circle_down,
            R.drawable.ic_joystick,
            R.drawable.ic_language,
            R.drawable.ic_mini_buttons,
            R.drawable.ic_opacity,
            R.drawable.ic_person,
            R.drawable.ic_player_theme,
            R.drawable.ic_playlist_add,
            R.drawable.ic_progress_ring,
            R.drawable.ic_progress_style,
            R.drawable.ic_quick_actions,
            R.drawable.ic_rounded_corner,
            R.drawable.ic_swipe_directions,
            R.drawable.ic_sync_to_watch,
            R.drawable.ic_text_fields,
            R.drawable.ic_transport_controls,
            R.drawable.ic_tune,
            R.drawable.ic_watch_crossed_out,
            R.drawable.ic_watch_vibration,
            // Extended Material Symbols set (auto-converted from icons/icons_1 & icons_2).
            R.drawable.ic_add_circle_outline,
            R.drawable.ic_add_link,
            R.drawable.ic_alternate_email,
            R.drawable.ic_arrow_back,
            R.drawable.ic_arrow_downward,
            R.drawable.ic_arrow_forward,
            R.drawable.ic_arrow_insert,
            R.drawable.ic_arrow_outward,
            R.drawable.ic_arrow_upward,
            R.drawable.ic_asterisk,
            R.drawable.ic_attach_file,
            R.drawable.ic_autoplay,
            R.drawable.ic_backup,
            R.drawable.ic_border_color,
            R.drawable.ic_build,
            R.drawable.ic_coffee,
            R.drawable.ic_contrast_square,
            R.drawable.ic_deblur,
            R.drawable.ic_deployed_code,
            R.drawable.ic_developer_board,
            R.drawable.ic_edit,
            R.drawable.ic_edit_square,
            R.drawable.ic_fast_forward,
            R.drawable.ic_fast_rewind,
            R.drawable.ic_favorite_border,
            R.drawable.ic_folder_open,
            R.drawable.ic_forward_10,
            R.drawable.ic_forward_30,
            R.drawable.ic_forward_5,
            R.drawable.ic_gamepad_circle_left,
            R.drawable.ic_gamepad_circle_right,
            R.drawable.ic_gamepad_circle_up,
            R.drawable.ic_g_translate,
            R.drawable.ic_headphones,
            R.drawable.ic_hub,
            R.drawable.ic_imagesearch_roller,
            R.drawable.ic_link,
            R.drawable.ic_link_off,
            R.drawable.ic_mark_email_unread,
            R.drawable.ic_match_case,
            R.drawable.ic_mobile_arrow_down,
            R.drawable.ic_moon_stars,
            R.drawable.ic_music_note_2,
            R.drawable.ic_newsmode,
            R.drawable.ic_open_with,
            R.drawable.ic_play_arrow,
            R.drawable.ic_playlist_add_check,
            R.drawable.ic_playlist_remove,
            R.drawable.ic_queue_music,
            R.drawable.ic_repeat_one,
            R.drawable.ic_replay_10,
            R.drawable.ic_replay_30,
            R.drawable.ic_replay_5,
            R.drawable.ic_save,
            R.drawable.ic_shuffle,
            R.drawable.ic_shuffle_on,
            R.drawable.ic_signal_wifi_off,
            R.drawable.ic_skip_next,
            R.drawable.ic_skip_previous,
            R.drawable.ic_stop,
            R.drawable.ic_text_decrease,
            R.drawable.ic_text_increase,
            R.drawable.ic_texture_add,
            R.drawable.ic_thumb_down,
            R.drawable.ic_thumb_up,
            R.drawable.ic_timelapse,
            R.drawable.ic_toggle_off,
            R.drawable.ic_toggle_on,
            R.drawable.ic_tooltip,
            R.drawable.ic_unknown_2,
            R.drawable.ic_upload_file,
            R.drawable.ic_volume_down,
            R.drawable.ic_volume_off,
            R.drawable.ic_volume_up,
            R.drawable.ic_watch_arrow,
            R.drawable.ic_watch_arrow_down,
            R.drawable.ic_watch_screentime,
            R.drawable.ic_workspaces,
            R.drawable.ic_zoom_out_map,
            // Material Symbols set 3 (icons/icons_3). "backup", "language", "match_case" and
            // "save" were already shipped from an earlier set under the same name and are not
            // re-added here.
            R.drawable.ic_account_circle,
            R.drawable.ic_admin_panel_settings,
            R.drawable.ic_apparel,
            R.drawable.ic_bottom_panel_open,
            R.drawable.ic_cloud_download,
            R.drawable.ic_cloud_off,
            R.drawable.ic_dashboard_customize,
            R.drawable.ic_download_for_offline,
            R.drawable.ic_file_copy,
            R.drawable.ic_file_save,
            R.drawable.ic_folder_shared,
            R.drawable.ic_left_panel_open,
            R.drawable.ic_local_mall,
            R.drawable.ic_lowercase,
            R.drawable.ic_more_down,
            R.drawable.ic_play_pause,
            R.drawable.ic_save_as,
            R.drawable.ic_sd_card,
            R.drawable.ic_shop,
            R.drawable.ic_shopping_bag,
            R.drawable.ic_split_scene_left,
            R.drawable.ic_split_scene_right,
            R.drawable.ic_splitscreen_add,
            R.drawable.ic_splitscreen_bottom,
            R.drawable.ic_splitscreen_top,
            R.drawable.ic_store,
            R.drawable.ic_subtitles,
            R.drawable.ic_switches,
            R.drawable.ic_tactic,
            R.drawable.ic_tile_medium,
            R.drawable.ic_tile_small,
            R.drawable.ic_titlecase,
            R.drawable.ic_top_panel_open,
            R.drawable.ic_upload,
            R.drawable.ic_uppercase,
            R.drawable.ic_view_column,
            R.drawable.ic_view_column_2,
            R.drawable.ic_web_stories,
            R.drawable.ic_window,
    )

    /**
     * Icons the picker offers only while **Show archived options** is on.
     *
     * Kept as a second array rather than a flag on the first, because "archived" here does not
     * mean the same thing it does for a watch layout: nothing is wrong with these and nothing was
     * retired. They are simply marks that belong to something other than this app, so offering
     * them in the ordinary grid would put them beside the transport glyphs as though they meant
     * something to a media action. The developer switch is the existing way to say "show me the
     * things that are deliberately out of the way", so it is the one used here too.
     */
    internal val ARCHIVED_ICONS = intArrayOf(
            R.drawable.ic_haibane_renmei,
    )

    /** The icon as it is when the window opens. */
    class Now(
            val icon: Drawable?,
            /** A white template, which is drawn in any colour. A full-colour picture is not. */
            val tintable: Boolean,
            val ink: IconInk? = null,
            /** Puts back the icon it came with. Null where that is the one it has. */
            val restore: (() -> Unit)? = null,
            /** Whether the caller can keep a colour. */
            val colors: Boolean = true
    )

    /** [onChosen] gets a null icon when only the colour changed. */
    fun show(
            activity: Activity,
            accent: Int,
            now: Now,
            onChosen: (icon: Pair<Uri, Bitmap>?, ink: IconInk?) -> Unit,
            onGalleryRequested: () -> Unit
    ) {
        val names = activity.resources.getStringArray(R.array.wear_transport_icon_entries)
        fun entryOf(resId: Int): IconEntry {
            val (action, choice) = playbackIcons[resId]
                    ?: return ResourceIconEntry(resId, iconLabel(activity, resId))
            val style = names[TransportGlyphs.CHOICES.indexOf(choice)]
            val label = activity.getString(action) + " " + choice.uppercase()
            return ResourceIconEntry(resId, label, activity.getString(R.string.setting_playback_icons) + " " + style)
        }
        // The music apps' own white marks, learned from their notifications. They used to be an
        // icon's default and nowhere to be found once it had been changed.
        val apps = AppGlyphStore.packages(activity).mapNotNull { packageName ->
            val label = try {
                activity.packageManager.run { getApplicationLabel(getApplicationInfo(packageName, 0)) }
            } catch (_: PackageManager.NameNotFoundException) {
                return@mapNotNull null
            }
            AppGlyphStore.drawable(activity, packageName)?.let { GlyphEntry(packageName, label.toString(), it) }
        }.sortedBy { it.searchKey }
        // Read per call rather than cached: the switch lives in Settings, and this window is opened
        // long after the process started.
        val archived = if (PreferenceManager.getDefaultSharedPreferences(activity)
                        .getBoolean("dev_show_archived", false)) ARCHIVED_ICONS else intArrayOf()
        val (playback, more) = BUILT_IN_ICONS.drop(1).partition {
            it in playbackIcons || activity.resources.getResourceEntryName(it).startsWith("action_")
        }
        val window = IconPickerWindow(activity, accent, now, onChosen, onGalleryRequested)
        window.show(listOf(
                R.string.icon_section_apps to listOf(entryOf(BUILT_IN_ICONS.first())) + apps,
                R.string.icon_section_playback to playback.map(::entryOf),
                R.string.icon_section_more to (more + archived.toList()).map(::entryOf)))
        // Finding the installed streaming apps takes a second or more (see StreamingAppCatalog), so
        // the window does not wait for them.
        StreamingAppCatalog.load(activity) { window.append(R.string.icon_section_app_icons, it) }
    }

    /** Accent/case-insensitive comparison so "assao"/"ação" and "Colors"/"colors" match the same
     *  row - a label typed while searching is rarely spelled with the exact original casing or
     *  diacritics. */
    internal fun normalizeForSearch(text: String): String {
        val decomposed = Normalizer.normalize(text, Normalizer.Form.NFD)
        return decomposed.replace(COMBINING_MARKS, "").lowercase()
    }

    /** Built once: it used to be compiled again for every row on every keystroke. */
    private val COMBINING_MARKS = Regex("\\p{Mn}+")

    /**
     * Finds the installed streaming apps **off the main thread**, once in a while.
     *
     * Deciding which installed apps can open a streaming service's links is a package-targeted
     * query for every candidate against every service (`StreamingShortcutRoutes
     * .availableStreamingApps`) - a thousand binder calls on a phone with sixty launcher apps, far
     * more on a fuller one - and then a launcher icon has to be built for each app found. Done in
     * `show()` that held the main thread for seconds, so tapping "change icon" appeared to hang
     * before the dialog drew at all. Now the dialog opens with the built-in icons at once and the
     * apps are appended to the end of the grid when they are ready, which is also where they were
     * always listed, so nothing the user is looking at moves.
     *
     * The answer is kept for [FRESH_MS]: reopening the picker, which is how someone browses it,
     * is then immediate. A request made while one is running joins it instead of starting another.
     * Short, because installing an app and then looking for its icon is the one case where the
     * list must not be stale.
     */
    private object StreamingAppCatalog {
        private const val FRESH_MS = 60_000L

        private val mainThread = Handler(Looper.getMainLooper())
        private val worker = Executors.newSingleThreadExecutor { task ->
            Thread(task, "icon-picker-streaming-apps").apply {
                isDaemon = true
                priority = Thread.MIN_PRIORITY
            }
        }

        private var apps: List<AppIconEntry>? = null
        private var foundAt = 0L
        private var running = false
        private val waiting = ArrayList<(List<AppIconEntry>) -> Unit>()

        /** Calls [onReady] on the main thread - at once when the answer is still fresh. */
        fun load(context: Context, onReady: (List<AppIconEntry>) -> Unit) {
            val appContext = context.applicationContext
            val fresh = synchronized(this) {
                apps?.takeIf { SystemClock.elapsedRealtime() - foundAt < FRESH_MS }
                        ?: run {
                            waiting += onReady
                            if (running) return
                            running = true
                            null
                        }
            }
            if (fresh != null) {
                onReady(fresh)
                return
            }
            worker.execute {
                val startedAt = SystemClock.elapsedRealtime()
                val found = try {
                    discover(appContext)
                } catch (e: Exception) {
                    // The grid simply stays without them; nothing else depends on this.
                    Timber.w(e, "Could not list the installed streaming apps")
                    null
                }
                Timber.d("Icon picker: %d streaming apps found in %d ms",
                        found?.size ?: -1, SystemClock.elapsedRealtime() - startedAt)
                val callbacks = synchronized(this) {
                    if (found != null) {
                        apps = found
                        foundAt = SystemClock.elapsedRealtime()
                    }
                    running = false
                    waiting.toList().also { waiting.clear() }
                }
                mainThread.post { callbacks.forEach { it(found.orEmpty()) } }
            }
        }

        private fun discover(context: Context): List<AppIconEntry> =
                StreamingShortcutRoutes.availableStreamingApps(context).mapNotNull { app ->
                    try {
                        context.packageManager.getApplicationIcon(app.packageName)?.let { icon ->
                            AppIconEntry(app.packageName, app.label, icon)
                        }
                    } catch (_: PackageManager.NameNotFoundException) {
                        null
                    } catch (_: SecurityException) {
                        null
                    }
                }
    }

    internal sealed class IconEntry(
            val label: String,
            /** Launcher icons carry their own colours; packaged Material glyphs are templates. */
            val tintable: Boolean,
            private val keywords: String = ""
    ) {
        /** What a search is matched against, normalised once instead of on every keystroke. */
        val searchKey: String by lazy(LazyThreadSafetyMode.NONE) { normalizeForSearch("$label $keywords") }

        abstract fun drawable(context: Context): Drawable?
        abstract fun uri(context: Context): Uri
    }

    private class ResourceIconEntry(val resId: Int, label: String, keywords: String = "") :
            IconEntry(label, tintable = true, keywords = keywords) {
        override fun drawable(context: Context) =
                AppCompatResources.getDrawable(context, resId)

        override fun uri(context: Context): Uri = Uri.parse(
                "android.resource://${context.packageName}/drawable/" +
                        context.resources.getResourceEntryName(resId))
    }

    private class AppIconEntry(
            private val packageName: String,
            label: String,
            private val appIcon: Drawable
    ) : IconEntry(label, tintable = false) {
        // A fresh copy for each use: the entry outlives the dialog (the catalog keeps it), and one
        // Drawable instance cannot safely belong to two views or to a later dialog's cell.
        override fun drawable(context: Context): Drawable =
                appIcon.constantState?.newDrawable(context.resources) ?: appIcon

        // The bitmap is copied to CustomIconStorage when selected. Its package-based URI gives
        // reselections a stable key without attempting to dereference another app's resources
        // after an update or uninstall.
        override fun uri(context: Context): Uri = Uri.parse("app-icon://$packageName")
    }

    /** A music app's own mark, as [AppGlyphStore] keeps it. */
    private class GlyphEntry(private val packageName: String, label: String, private val glyph: Drawable) :
            IconEntry(label, tintable = true) {
        override fun drawable(context: Context): Drawable =
                glyph.constantState?.newDrawable(context.resources)?.mutate() ?: glyph

        override fun uri(context: Context): Uri = AppGlyphStore.uriFor(packageName)
    }

    /** Human labels for the transport family; remaining utility icons get a cleaned-up name
     * instead of TalkBack spelling technical resource ids such as `ic_nav_playing`. */
    private fun iconLabel(activity: Activity, resId: Int): String {
        val labelRes = when (resId) {
            R.drawable.ic_app_brand -> R.string.app_name
            com.svartifoss.snfell.common.R.drawable.action_play,
            com.svartifoss.snfell.common.R.drawable.action_play_filled,
            R.drawable.ic_play_black,
            R.drawable.ic_nav_playing -> R.string.action_play
            com.svartifoss.snfell.common.R.drawable.action_pause,
            com.svartifoss.snfell.common.R.drawable.action_pause_filled,
            com.svartifoss.snfell.common.R.drawable.action_pause_expressive,
            R.drawable.ic_pause_black,
            R.drawable.ic_nav_stopped -> R.string.action_pause
            com.svartifoss.snfell.common.R.drawable.action_play_pause -> R.string.action_play_pause
            com.svartifoss.snfell.common.R.drawable.action_skip_prev,
            R.drawable.ic_mini_prev -> R.string.action_skip_prev
            com.svartifoss.snfell.common.R.drawable.action_skip_next,
            R.drawable.ic_mini_next -> R.string.action_skip_next
            com.svartifoss.snfell.common.R.drawable.action_stop -> R.string.action_stop
            com.svartifoss.snfell.common.R.drawable.action_restart -> R.string.action_restart
            com.svartifoss.snfell.common.R.drawable.action_volume_up -> R.string.action_volume_up
            com.svartifoss.snfell.common.R.drawable.action_volume_down -> R.string.volume_down
            com.svartifoss.snfell.common.R.drawable.action_volume_off -> R.string.action_mute
            com.svartifoss.snfell.common.R.drawable.action_like,
            com.svartifoss.snfell.common.R.drawable.action_liked_songs -> R.string.action_like
            com.svartifoss.snfell.common.R.drawable.action_shuffle -> R.string.action_shuffle
            com.svartifoss.snfell.common.R.drawable.action_repeat -> R.string.action_repeat
            com.svartifoss.snfell.common.R.drawable.action_repeat_one -> R.string.action_repeat_one
            com.svartifoss.snfell.common.R.drawable.action_search -> R.string.action_search
            com.svartifoss.snfell.common.R.drawable.action_open_quick_panel ->
                R.string.open_quick_actions_panel
            com.svartifoss.snfell.common.R.drawable.action_lyrics -> R.string.action_open_lyrics
            R.drawable.ic_settings,
            R.drawable.ic_menu_manage -> R.string.action_settings
            else -> 0
        }
        if (labelRes != 0) return activity.getString(labelRes)

        return activity.resources.getResourceEntryName(resId)
                .removePrefix("action_")
                .removePrefix("ic_")
                .replace('_', ' ')
                .split(' ')
                .joinToString(" ") { it.replaceFirstChar { c -> c.titlecase() } }
    }
}
