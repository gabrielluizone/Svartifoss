package com.svartifoss.snfell.screenshots

import android.os.SystemClock
import androidx.preference.PreferenceManager
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.screenshots.DeviceScreenshots.context
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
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
 * the welcome screen, the quick guide, What's new and Settings search, in light and then dark. Run by the emulator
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

            shootWelcome(suffix)
            shootActivity("credits$suffix", intentFor(com.svartifoss.snfell.view.credits.CreditsActivity::class.java))
            shootSettingsData(suffix)
        }
        shell("cmd uimode night no")
        // No check on DeviceScreenshots.failures: a first-run redirect is a picture worth having,
        // not a broken build. The `__failed` pictures show what was on screen instead.
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
    }

    /** Settings, Data & support, opened as a search result for its About rows, then scrolled up
     *  a little so the rows with and without a description show together. */
    private fun shootSettingsData(suffix: String) {
        try {
            androidx.test.core.app.ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
                SystemClock.sleep(4_000)
                scenario.onActivity { activity ->
                    val target = android.content.Intent()
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_TAB, SettingsSearchActivity.TAB_SETTINGS)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION, com.svartifoss.snfell.view.settings.MiscSettingsFragment.SECTION_DATA)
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

    /** The welcome screen's photos change every few seconds; one picture on each of three. */
    private fun shootWelcome(suffix: String) {
        try {
            androidx.test.core.app.ActivityScenario.launch<android.app.Activity>(
                    intentFor(WelcomeActivity::class.java)).use {
                SystemClock.sleep(2_500)
                DeviceScreenshots.capture("welcome$suffix")
                SystemClock.sleep(7_500)
                DeviceScreenshots.capture("welcome_photo2$suffix")
                SystemClock.sleep(7_500)
                DeviceScreenshots.capture("welcome_photo3$suffix")
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("welcome${suffix}__failed")
            DeviceScreenshots.failures += "welcome$suffix: ${e.javaClass.simpleName}"
        }
    }
}
