package com.svartifoss.snfell.screenshots

import android.content.Intent
import android.content.pm.ActivityInfo
import android.os.SystemClock
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.preference.ListPreference
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.tabs.TabLayout
import com.svartifoss.snfell.R
import com.svartifoss.snfell.screenshots.DeviceScreenshots.context
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.settings.ConfigBackupSelectionActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.whatsnew.WhatsNewActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The same screens in each design of the phone app, in light and dark: Watch, Actions, Settings and
 * Pick action, with a choice window over Settings. The second design is also drawn in the colours of
 * other wallpapers.
 *
 * The arguments say what to draw: `designs` (material, expressive) and `palettes` (hex colours, which
 * only the second design follows). It names no class of either design, so it also draws a version of
 * the app that has only one.
 */
@RunWith(AndroidJUnit4::class)
class TwoDesignsDeviceScreenshotTest {

    private fun argument(name: String, default: String): List<String> =
            (InstrumentationRegistry.getArguments().getString(name) ?: default).split(',').filter { it.isNotBlank() }

    @Test
    fun designs() {
        DeviceScreenshots.prepare()
        shell("cmd notification allow_listener com.svartifoss.snfell/com.svartifoss.snfell.NotificationService")
        // The first open of a new install hands over to the welcome screen.
        inMain("first") {}
        val palettes = argument("palettes", "")
        for (design in argument("designs", "material")) {
            PreferenceManager.getDefaultSharedPreferences(context).edit().putString("app_design", design).commit()
            if (design == "material" || palettes.isEmpty()) {
                shoot(design, all = true)
            } else palettes.forEachIndexed { at, color ->
                paint(color)
                shoot("${design}_${at + 1}", all = at == 0)
            }
        }
        // Last, because it turns the phone and changes its density.
        if (palettes.isNotEmpty()) {
            paint(palettes.first())
            shootTight("expressive_1")
        }
        shell("cmd uimode night no")
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
    }

    /** What the system does when the person picks a colour in "Wallpaper and style". */
    private fun paint(color: String) {
        shell("settings put secure theme_customization_overlay_packages " +
                "{\"android.theme.customization.system_palette\":\"$color\"," +
                "\"android.theme.customization.accent_color\":\"$color\"," +
                "\"android.theme.customization.color_source\":\"preset\"," +
                "\"android.theme.customization.theme_style\":\"TONAL_SPOT\"}")
        SystemClock.sleep(6_000)
    }

    private fun shoot(name: String, all: Boolean) {
        for (dark in listOf(false, true)) {
            shell("cmd uimode night ${if (dark) "yes" else "no"}")
            SystemClock.sleep(1_500)
            val suffix = if (dark) "_dark" else ""
            shootWatch(name, suffix, all)
            shootSettings(name, suffix, all)
            if (!all) continue
            shootTab("${name}_actions$suffix", R.id.actions_menu)
            shootTab("${name}_controls$suffix", R.id.controls)
            shootActivity("${name}_picker$suffix", intentFor(ActionPickerActivity::class.java), settleMs = 3_500)
            // A box that is ticked, and the waterfall: neither can be drawn without a phone.
            shootActivity("${name}_backup$suffix", intentFor(ConfigBackupSelectionActivity::class.java), settleMs = 2_500)
            shootActivity("${name}_whats_new$suffix", intentFor(WhatsNewActivity::class.java), settleMs = 3_500)
            if (!dark) shootOnSide(name)
        }
    }

    /** Larger text on a narrower screen, and then a phone on its side. */
    private fun shootTight(name: String) {
        shell("cmd uimode night no")
        shell("settings put system font_scale 1.3")
        shell("wm density 480")
        SystemClock.sleep(3_000)
        shootActivity("${name}_watch_large", intentFor(MainActivity::class.java), settleMs = 6_500)
        shootSettings(name, "_large", all = false)
        shootTab("${name}_actions_large", R.id.actions_menu)
        shootActivity("${name}_picker_large", intentFor(ActionPickerActivity::class.java), settleMs = 3_500)
        shell("wm density reset")
        shell("settings put system font_scale 1.0")
        SystemClock.sleep(2_000)
    }

    /** A phone on its side. The activity asks for it itself: turning the emulator's screen from the
     *  shell leaves the app upright. */
    private fun shootOnSide(name: String) {
        for ((tab, id) in listOf("watch" to R.id.watch_face, "controls" to R.id.controls,
                "actions" to R.id.actions_menu, "settings" to R.id.settings)) {
            inMain("${name}_${tab}_land") { scenario ->
                scenario.onActivity { it.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_LANDSCAPE }
                SystemClock.sleep(4_000)
                scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = id }
                SystemClock.sleep(3_500)
                DeviceScreenshots.capture("${name}_${tab}_land")
            }
        }
    }

    private fun shootWatch(name: String, suffix: String, all: Boolean) = inMain("${name}_watch$suffix") { scenario ->
        SystemClock.sleep(4_500)
        DeviceScreenshots.capture("${name}_watch$suffix")
        if (!all) return@inMain
        scenario.onActivity { it.findViewById<TabLayout>(R.id.home_tabs)?.getTabAt(1)?.select() }
        SystemClock.sleep(1_500)
        DeviceScreenshots.capture("${name}_watch_quick$suffix")
    }

    private fun shootTab(name: String, tab: Int) = inMain(name) { scenario ->
        scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = tab }
        SystemClock.sleep(3_000)
        DeviceScreenshots.capture(name)
    }

    private fun shootSettings(name: String, suffix: String, all: Boolean) = inMain("${name}_settings$suffix") { scenario ->
        scenario.onActivity { activity ->
            val target = Intent()
                    .putExtra(SettingsSearchActivity.EXTRA_TARGET_TAB, SettingsSearchActivity.TAB_SETTINGS)
                    .putExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION, MiscSettingsFragment.SECTION_GENERAL)
                    .putExtra(SettingsSearchActivity.EXTRA_TARGET_KEY, "no_such_row")
            MainActivity::class.java.getDeclaredMethod("openSearchResult", Intent::class.java)
                    .apply { isAccessible = true }
                    .invoke(activity, target)
        }
        // Past the time the "no watch connected" banner takes to make up its mind.
        SystemClock.sleep(7_000)
        DeviceScreenshots.capture("${name}_settings$suffix")
        if (!all) return@inMain
        scenario.onActivity { it.supportFragmentManager.settingsPage()?.listView?.scrollBy(0, 900) }
        SystemClock.sleep(800)
        DeviceScreenshots.capture("${name}_settings_below$suffix")
        scenario.onActivity { activity ->
            activity.supportFragmentManager.settingsPage()?.let { page ->
                page.onDisplayPreferenceDialog(page.findPreference<ListPreference>("app_theme")!!)
            }
        }
        SystemClock.sleep(1_500)
        DeviceScreenshots.capture("${name}_choice$suffix")
    }

    private fun FragmentManager.settingsPage(): PreferenceFragmentCompat? {
        val inside = fragments.flatMap { it.withChildren() }
        return inside.filterIsInstance<PreferenceFragmentCompat>()
                .firstOrNull { it.isResumed && it.findPreference<ListPreference>("app_theme")?.isVisible == true }
    }

    private fun Fragment.withChildren(): List<Fragment> =
            listOf(this) + (if (isAdded) childFragmentManager.fragments.flatMap { it.withChildren() } else emptyList())

    private fun inMain(name: String, use: (ActivityScenario<MainActivity>) -> Unit) {
        // The workflow sets the clock back when it sees this, for the time on the watch.
        shell("touch /data/local/tmp/svtfs-clock")
        SystemClock.sleep(700)
        try {
            ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
                SystemClock.sleep(2_500)
                use(scenario)
            }
        } catch (e: Throwable) {
            DeviceScreenshots.capture("${name}__failed")
            DeviceScreenshots.failures += "$name: ${e.javaClass.simpleName}: ${e.message}"
        }
    }
}
