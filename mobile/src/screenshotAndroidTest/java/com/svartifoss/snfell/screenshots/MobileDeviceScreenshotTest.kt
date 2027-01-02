package com.svartifoss.snfell.screenshots

import android.graphics.Rect
import android.os.SystemClock
import android.view.View
import androidx.appcompat.content.res.AppCompatResources
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.playback.ShuffleAction
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.notifications.Announcement
import com.svartifoss.snfell.notifications.AnnouncementStore
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.screenshots.DeviceScreenshots.context
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.view.BuiltInIconPicker
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.actionlist.ActionEditorActivity
import com.svartifoss.snfell.view.credits.CreditsActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.notifications.NotificationsActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import com.svartifoss.snfell.whatsnew.WhatsNewActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real phone app on an emulator, `SvartifossApp` and all: the opening and main screen, the
 * theme library in each of its four views and a theme of it opened large, Community themes in each
 * of its four views (live catalogue from GitHub Pages), the welcome screen with each of its photos, the quick guide, What's new, Settings search, Settings'
 * Data & support, the icon window, a menu action's window, the bell's window and Credits, in light and then dark, and the welcome screen once more with large
 * text on a narrow screen. Run by the emulator
 * workflow; pictures are pulled from [DeviceScreenshots.DIR].
 */
@RunWith(AndroidJUnit4::class)
class MobileDeviceScreenshotTest {

    @Test
    fun screens() {
        DeviceScreenshots.prepare()
        // With notification access the main screen shows what a set-up phone shows, not the
        // banner asking for it.
        shell("cmd notification allow_listener com.svartifoss.snfell/com.svartifoss.snfell.NotificationService")
        for (dark in listOf(false, true)) {
            shell("cmd uimode night ${if (dark) "yes" else "no"}")
            SystemClock.sleep(1_000)
            val suffix = if (dark) "_dark" else ""

            // The first open plays the opening animation; the later picture is the main screen.
            val main = intentFor(MainActivity::class.java)
            shootActivity("main_opening$suffix", main, settleMs = 600)
            shootActivity("main$suffix", main, settleMs = 5_000)

            shootCovers(suffix, covers = if (dark) 2 else SampleSong.entries.size)
            for (view in CommunityGalleryView.values()) {
                PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putString(CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY, view.preferenceValue)
                        .commit()
                shootActivity("themes_${view.preferenceValue}$suffix",
                        intentFor(WatchThemesActivity::class.java), settleMs = 5_000)
            }
            shootLargeTheme(suffix)
            for (view in CommunityGalleryView.values()) {
                PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putString(CommunityGalleryView.PREFERENCE_KEY, view.preferenceValue)
                        .commit()
                shootActivity("community_${view.preferenceValue}$suffix",
                        intentFor(OnlineThemesActivity::class.java), settleMs = 9_000)
            }
            shootSettingsData(suffix)
            shootIconWindows(suffix)
            shootBell(suffix)
            shootWelcome(suffix, photos = WELCOME_PHOTOS)
            shootActivity("quick_start$suffix", intentFor(QuickStartActivity::class.java))
            shootActivity("whats_new$suffix", intentFor(WhatsNewActivity::class.java))
            shootActivity("settings_search$suffix", intentFor(SettingsSearchActivity::class.java))
            shootActivity("credits$suffix", intentFor(CreditsActivity::class.java))
        }
        // Large text on a narrow screen: a third more text, and a denser screen, which leaves
        // fewer dp across. The words must still fit and stay clear of the buttons.
        shell("cmd uimode night yes")
        shell("settings put system font_scale 1.3")
        shell("wm density 520")
        SystemClock.sleep(2_000)
        shootWelcome("_large", photos = 2)
        shootActivity("credits_large", intentFor(CreditsActivity::class.java))
        shootActivity("themes_large", intentFor(WatchThemesActivity::class.java), settleMs = 5_000)
        shootLargeTheme("_large")
        shell("wm density reset")
        shell("settings put system font_scale 1.0")
        shell("cmd uimode night no")
        // No check on DeviceScreenshots.failures: a first-run redirect is a picture worth having,
        // not a broken build. The `__failed` pictures show what was on screen instead.
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
    }

    /** The Watch tab on the first [covers] sample covers, turned with the button beside the watch,
     *  and the enlarged preview with that button under it. */
    private fun shootCovers(suffix: String, covers: Int) {
        try {
            SampleSongChoice.choose(context, SampleSong.FIRST)
            ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
                SystemClock.sleep(4_000)
                repeat(covers) { turn ->
                    // The strip draws its pictures one after another.
                    SystemClock.sleep(3_500)
                    DeviceScreenshots.capture("cover_${turn + 1}$suffix")
                    scenario.onActivity { it.findViewById<View>(R.id.watch_preview_cover).performClick() }
                }
                scenario.onActivity { it.findViewById<View>(R.id.watch_preview).performClick() }
                SystemClock.sleep(2_000)
                DeviceScreenshots.capture("cover_large$suffix")
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("cover${suffix}__failed")
            DeviceScreenshots.failures += "cover$suffix: ${e.javaClass.simpleName}: ${e.message}"
        }
        SampleSongChoice.choose(context, SampleSong.FIRST)
    }

    /** Watch themes by touch, in its first view: a tap opens a theme large, the quick panel and the
     *  always-on screen of the same theme, a swipe to the next one and another cover for them all. */
    private fun shootLargeTheme(suffix: String) {
        val name = "theme_open$suffix"
        try {
            PreferenceManager.getDefaultSharedPreferences(context).edit()
                    .putString(CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY,
                            CommunityGalleryView.DEFAULT.preferenceValue)
                    .commit()
            ActivityScenario.launch<WatchThemesActivity>(intentFor(WatchThemesActivity::class.java)).use { scenario ->
                SystemClock.sleep(4_000)
                var card = Rect()
                var screen = Rect()
                scenario.onActivity { activity ->
                    val list = activity.findViewById<RecyclerView>(R.id.theme_list)
                    card = (0 until list.childCount).firstNotNullOf {
                        list.getChildAt(it).findViewById<View>(R.id.theme_card)?.onScreen()
                    }
                    screen = activity.window.decorView.onScreen()
                }
                shell("input tap ${card.centerX()} ${card.centerY()}")
                SystemClock.sleep(3_000)
                DeviceScreenshots.capture(name)
                for ((button, picture) in listOf(R.id.compare_surface_aod to "aod",
                        R.id.compare_surface_quick_panel to "quick_panel",
                        R.id.compare_surface_player to null)) {
                    var at: Rect? = null
                    scenario.onActivity { at = compareWindow(it)?.findViewById<View>(button)?.onScreen() }
                    shell("input tap ${at!!.centerX()} ${at!!.centerY()}")
                    SystemClock.sleep(1_500)
                    picture?.let { DeviceScreenshots.capture("theme_open_$it$suffix") }
                }
                val y = screen.height() * 2 / 5
                val right = screen.width() * 4 / 5
                val left = screen.width() / 5
                shell("input swipe $right $y $left $y 900")
                SystemClock.sleep(2_000)
                DeviceScreenshots.capture("theme_open_next$suffix")
                scenario.onActivity { compareWindow(it)?.findViewById<View>(R.id.compare_cover)?.performClick() }
                SystemClock.sleep(2_000)
                DeviceScreenshots.capture("theme_open_cover$suffix")
                shell("input keyevent BACK")
                SystemClock.sleep(3_000)
                DeviceScreenshots.capture("themes_cover$suffix")
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("${name}__failed")
            DeviceScreenshots.failures += "$name: ${e.javaClass.simpleName}: ${e.message}"
        }
        SampleSongChoice.choose(context, SampleSong.FIRST)
    }

    /** The content of the large preview, which is a window of its own. */
    private fun compareWindow(activity: WatchThemesActivity): View? {
        val dialog = WatchThemesActivity::class.java.getDeclaredField("compare")
                .apply { isAccessible = true }.get(activity) ?: return null
        return dialog.javaClass.getDeclaredField("root").apply { isAccessible = true }.get(dialog) as View
    }

    private fun View.onScreen(): Rect {
        val at = IntArray(2).also { getLocationOnScreen(it) }
        return Rect(at[0], at[1], at[0] + width, at[1] + height)
    }

    /** Settings, Data & support, opened as a search result for its About rows, so the rows with
     *  and without a description show together. */
    private fun shootSettingsData(suffix: String) {
        try {
            ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
                SystemClock.sleep(4_000)
                scenario.onActivity { activity ->
                    val target = android.content.Intent()
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_TAB, SettingsSearchActivity.TAB_SETTINGS)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION, MiscSettingsFragment.SECTION_DATA)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_KEY, "licenses")
                    MainActivity::class.java.getDeclaredMethod("openSearchResult", android.content.Intent::class.java)
                            .apply { isAccessible = true }
                            .invoke(activity, target)
                }
                SystemClock.sleep(4_000)
                DeviceScreenshots.capture("settings_data$suffix")
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("settings_data${suffix}__failed")
            DeviceScreenshots.failures += "settings_data$suffix: ${e.javaClass.simpleName}: ${e.message}"
        }
    }

    /** The window where an icon and its colour are picked, as it opens, then with a colour and a
     *  search, and the window of one action of the watch's menu. */
    private fun shootIconWindows(suffix: String) {
        val accent = SvtfsAccent.resolve(context)
        val red = IconInk(0xFFE5484D.toInt())
        try {
            for ((name, ink) in listOf("icons" to null, "icons_red" to red)) {
                ActivityScenario.launch<WatchThemesActivity>(intentFor(WatchThemesActivity::class.java)).use { scenario ->
                    SystemClock.sleep(1_500)
                    scenario.onActivity { activity ->
                        BuiltInIconPicker.show(activity, accent, BuiltInIconPicker.Now(
                                AppCompatResources.getDrawable(activity, com.svartifoss.snfell.common.R.drawable.action_like),
                                tintable = true, ink = ink, restore = if (ink == null) null else ({})),
                                onChosen = { _, _ -> }, onGalleryRequested = {})
                    }
                    SystemClock.sleep(3_000)
                    DeviceScreenshots.capture("$name$suffix")
                }
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("icons${suffix}__failed")
            DeviceScreenshots.failures += "icons$suffix: ${e.javaClass.simpleName}: ${e.message}"
        }
        val action = ShuffleAction(context).apply { iconInk = red }
        shootActivity("menu_action$suffix", intentFor(ActionEditorActivity::class.java)
                .putExtra(ActionEditorActivity.EXTRA_ACTION, action.serialize())
                .putExtra(ActionEditorActivity.EXTRA_ACCENT, accent))
    }

    /** The bell: its window with nothing in it, then two announcements (the main screen showing
     *  the unread mark, and the window listing them). Ids carry [suffix], so the dark pass gets
     *  unread ones of its own. */
    private fun shootBell(suffix: String) {
        if (suffix.isEmpty()) shootActivity("bell_empty", intentFor(NotificationsActivity::class.java))
        val now = System.currentTimeMillis()
        AnnouncementStore.record(context, Announcement(id = "older$suffix", title = "Svartifoss 4.4.4",
                body = "Glance and KitKat are new player layouts, and the centre touch area can now be made smaller.",
                url = "https://github.com/gabrielluizone/Svartifoss/releases", sentAt = now - 3 * 86_400_000L))
        AnnouncementStore.record(context, Announcement(id = "newer$suffix", title = "Happy new year",
                body = "Svartifoss 5 is on its way, with twenty new layouts drawn for the watch.", sentAt = now - 3_600_000L))
        shootActivity("main_bell_unread$suffix", intentFor(MainActivity::class.java), settleMs = 4_000)
        shootActivity("bell$suffix", intentFor(NotificationsActivity::class.java))
    }

    /** The welcome screen moves to its next photo every six seconds or so (a 6 s hold, plus the
     *  time to decode the next one) and fades for 1.4 s. One picture of each of the first [photos]:
     *  the test waits until the screen shows that photo, read from the activity itself, then lets
     *  the fade finish, so neither a slow decode nor the time a picture takes skips one. */
    private fun shootWelcome(suffix: String, photos: Int) {
        try {
            ActivityScenario.launch<WelcomeActivity>(
                    intentFor(WelcomeActivity::class.java)).use { scenario ->
                val index = WelcomeActivity::class.java.getDeclaredField("index").apply { isAccessible = true }
                // The introduction comes first, and the photos only start to change after it.
                val intro = WelcomeActivity::class.java.getDeclaredField("intro").apply { isAccessible = true }
                val ready = SystemClock.uptimeMillis() + 20_000L
                var introducing = true
                while (introducing && SystemClock.uptimeMillis() < ready) {
                    SystemClock.sleep(200)
                    scenario.onActivity { introducing = intro.get(it) != null }
                }
                for (photo in 1..photos) {
                    val deadline = SystemClock.uptimeMillis() + 15_000L
                    var showing = -1
                    while (SystemClock.uptimeMillis() < deadline) {
                        scenario.onActivity { showing = index.getInt(it) }
                        if (showing == photo - 1) break
                        SystemClock.sleep(200)
                    }
                    SystemClock.sleep(2_500)
                    DeviceScreenshots.capture("welcome_photo$photo$suffix")
                }
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("welcome${suffix}__failed")
            DeviceScreenshots.failures += "welcome$suffix: ${e.javaClass.simpleName}"
        }
    }

    private companion object {
        const val WELCOME_PHOTOS = 6
    }
}
