package com.svartifoss.snfell.screenshots

import android.os.SystemClock
import androidx.preference.PreferenceManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.notifications.Announcement
import com.svartifoss.snfell.notifications.AnnouncementStore
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.screenshots.DeviceScreenshots.context
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.view.credits.CreditsActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.notifications.NotificationsActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import com.svartifoss.snfell.whatsnew.WhatsNewActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The real phone app on an emulator, `SvartifossApp` and all: the opening and main screen, the
 * theme library, Community themes in each of its four views (live catalogue from GitHub Pages),
 * the welcome screen with each of its photos, the quick guide, What's new, Settings search, Settings'
 * Data & support, the bell's window and Credits, in light and then dark, and the welcome screen once more with large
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

            shootActivity("themes$suffix", intentFor(WatchThemesActivity::class.java), settleMs = 4_000)
            for (view in CommunityGalleryView.values()) {
                PreferenceManager.getDefaultSharedPreferences(context).edit()
                        .putString(CommunityGalleryView.PREFERENCE_KEY, view.preferenceValue)
                        .commit()
                shootActivity("community_${view.preferenceValue}$suffix",
                        intentFor(OnlineThemesActivity::class.java), settleMs = 9_000)
            }
            shootSettingsData(suffix)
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
        shell("wm density reset")
        shell("settings put system font_scale 1.0")
        shell("cmd uimode night no")
        // No check on DeviceScreenshots.failures: a first-run redirect is a picture worth having,
        // not a broken build. The `__failed` pictures show what was on screen instead.
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
    }

    /** Settings, Data & support, opened as a search result for its About rows, so the rows with
     *  and without a description show together. */
    private fun shootSettingsData(suffix: String) {
        try {
            androidx.test.core.app.ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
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
            androidx.test.core.app.ActivityScenario.launch<WelcomeActivity>(
                    intentFor(WelcomeActivity::class.java)).use { scenario ->
                val index = WelcomeActivity::class.java.getDeclaredField("index").apply { isAccessible = true }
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
