package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.FrameLayout
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesRepository
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import com.svartifoss.snfell.whatsnew.WhatsNewActivity
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File

/**
 * The phone's main screens, drawn on a 393x852dp phone (a Pixel 8's size) in light and dark.
 *
 * The app is started with a plain [Application] instead of `SvartifossApp`, because that one
 * builds the Dagger graph, Firebase and the watch sync on start. So screens that need the graph
 * (the main activity, the action editors) are not here; the emulator workflow opens those.
 * Settings pages are hosted on their own in [HostActivity].
 *
 * Community themes are read from the catalogue checked in under `docs/themes/`, put where the
 * app keeps its downloaded copy, so no network is involved. Its pictures of the themes are not
 * there, so cards show their placeholder.
 *
 * Pictures go to `build/screenshots/mobile/`. See `gradle/screenshots.gradle`.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class PhoneScreensScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun seedCommunityCatalogue() {
        val catalogue = File("../docs/themes/index.json")
        if (!catalogue.isFile) return
        val repository = OnlineThemesRepository(context)
        // The download path is private; this is the same write a successful fetch makes.
        OnlineThemesRepository::class.java.getDeclaredMethod("writeCache",
                String::class.java, String::class.java, String::class.java, String::class.java)
                .apply { isAccessible = true }
                .invoke(repository, "catalog.json", "catalog", catalogue.readText(), null)
    }

    @Test
    fun watchThemes() = shootActivity("themes", WatchThemesActivity::class.java)

    @Test
    @Config(qualifiers = "+night")
    fun watchThemesDark() = shootActivity("themes_dark", WatchThemesActivity::class.java)

    /** The whole list of built-in themes and layouts, on a phone tall enough to hold it. */
    @Test
    @Config(qualifiers = "w393dp-h4000dp-xhdpi")
    fun watchThemesWholeList() = shootActivity("themes_whole_list", WatchThemesActivity::class.java)

    @Test
    fun communityThemesGrid() = shootCommunity(CommunityGalleryView.GRID)

    @Test
    fun communityThemesList() = shootCommunity(CommunityGalleryView.LIST)

    @Test
    fun communityThemesShowcase() = shootCommunity(CommunityGalleryView.SHOWCASE)

    @Test
    fun communityThemesMosaic() = shootCommunity(CommunityGalleryView.MOSAIC)

    @Test
    @Config(qualifiers = "+night")
    fun communityThemesDark() = shootCommunity(CommunityGalleryView.GRID, suffix = "_dark")

    @Test
    fun welcome() = shootActivity("welcome", WelcomeActivity::class.java)

    @Test
    @Config(qualifiers = "+night")
    fun welcomeDark() = shootActivity("welcome_dark", WelcomeActivity::class.java)

    @Test
    fun credits() = shootActivity("credits", com.svartifoss.snfell.view.credits.CreditsActivity::class.java)

    @Test
    @Config(qualifiers = "+night")
    fun creditsDark() = shootActivity("credits_dark", com.svartifoss.snfell.view.credits.CreditsActivity::class.java)

    /** Data & support whole, on a phone tall enough for its last rows (About, Credits, licenses). */
    @Test
    @Config(qualifiers = "w393dp-h3200dp-xhdpi")
    fun settingsDataWhole() = shootFragment("settings_data_whole") {
        MiscSettingsFragment.newInstance(MiscSettingsFragment.SECTION_DATA)
    }

    @Test
    @Config(qualifiers = "w393dp-h3200dp-xhdpi-night")
    fun settingsDataWholeDark() = shootFragment("settings_data_whole_dark") {
        MiscSettingsFragment.newInstance(MiscSettingsFragment.SECTION_DATA)
    }

    @Test
    fun quickStart() = shootActivity("quick_start", QuickStartActivity::class.java)

    @Test
    @Config(qualifiers = "+night")
    fun quickStartDark() = shootActivity("quick_start_dark", QuickStartActivity::class.java)

    @Test
    fun whatsNew() = shootActivity("whats_new", WhatsNewActivity::class.java)

    @Test
    fun settingsSearch() = shootActivity("settings_search", SettingsSearchActivity::class.java)

    @Test
    fun settings() {
        for (section in SETTINGS_SECTIONS) {
            shootFragment("settings_$section") { MiscSettingsFragment.newInstance(section) }
        }
    }

    @Test
    @Config(qualifiers = "+night")
    fun settingsDark() = shootFragment("settings_general_dark") {
        MiscSettingsFragment.newInstance(MiscSettingsFragment.SECTION_GENERAL)
    }

    @Test
    fun watchAppearance() {
        for (section in APPEARANCE_SECTIONS) {
            shootFragment("watch_appearance_$section") { WatchFacePrefsFragment.newInstance(section) }
        }
    }

    @Test
    @Config(qualifiers = "+night")
    fun watchAppearanceDark() {
        for (section in listOf(WatchFacePrefsFragment.SECTION_HOME, WatchFacePrefsFragment.SECTION_TYPOGRAPHY)) {
            shootFragment("watch_appearance_${section}_dark") { WatchFacePrefsFragment.newInstance(section) }
        }
    }

    private fun shootCommunity(view: CommunityGalleryView, suffix: String = "") {
        PreferenceManager.getDefaultSharedPreferences(context).edit()
                .putString(CommunityGalleryView.PREFERENCE_KEY, view.preferenceValue)
                .commit()
        shootActivity("community_${view.preferenceValue}$suffix", OnlineThemesActivity::class.java)
    }

    private fun <A : Activity> shootActivity(name: String, type: Class<A>, intent: Intent? = null) {
        val controller = Robolectric.buildActivity(type, intent ?: Intent(context, type)).setup()
        try {
            settle()
            capture(controller.get(), name)
        } finally {
            controller.pause().stop().destroy()
        }
    }

    private fun shootFragment(name: String, fragment: () -> Fragment) {
        HostActivity.nextFragment = fragment
        shootActivity(name, HostActivity::class.java)
    }

    /** Lets the screen's loads finish: work on other threads, then what it posts back. */
    private fun settle() {
        repeat(6) {
            ShadowLooper.idleMainLooper()
            Thread.sleep(150)
        }
        ShadowLooper.idleMainLooper()
    }

    private fun capture(activity: Activity, name: String) {
        activity.window.decorView.captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    /** Hosts one settings page the way MainActivity's pager does, without MainActivity. */
    class HostActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val container = FrameLayout(this).apply { id = CONTAINER }
            setContentView(container)
            val make = nextFragment ?: return
            supportFragmentManager.beginTransaction().replace(CONTAINER, make()).commitNow()
        }

        companion object {
            var nextFragment: (() -> Fragment)? = null
            private const val CONTAINER = 0x5c2ee
        }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")

        val SETTINGS_SECTIONS = listOf(
                MiscSettingsFragment.SECTION_GENERAL,
                MiscSettingsFragment.SECTION_WATCH,
                MiscSettingsFragment.SECTION_AUTOMATION,
                MiscSettingsFragment.SECTION_APPS,
                MiscSettingsFragment.SECTION_DATA)

        val APPEARANCE_SECTIONS = listOf(
                WatchFacePrefsFragment.SECTION_HOME,
                WatchFacePrefsFragment.SECTION_STYLE,
                WatchFacePrefsFragment.SECTION_BACKGROUND,
                WatchFacePrefsFragment.SECTION_COLORS,
                WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                WatchFacePrefsFragment.SECTION_AOD,
                WatchFacePrefsFragment.SECTION_PANELS,
                WatchFacePrefsFragment.SECTION_MINI_BUTTONS)
    }
}
