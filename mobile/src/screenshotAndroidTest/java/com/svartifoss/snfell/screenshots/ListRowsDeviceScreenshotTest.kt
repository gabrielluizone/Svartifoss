package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.view.ViewGroup
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.svartifoss.snfell.R
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shootActivity
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.svartifoss.snfell.view.mainactivity.HelpActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.view.watchface.QuickPanelEditorActivity
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The phone's lists whose rows have an icon beside a title: each page of Settings, Controls,
 * Actions, the drawer, the help, the setup check, the action picker and the quick panel's editor.
 */
@RunWith(AndroidJUnit4::class)
class ListRowsDeviceScreenshotTest {

    @Test
    fun lists() {
        DeviceScreenshots.prepare()
        shell("cmd notification allow_listener com.svartifoss.snfell/com.svartifoss.snfell.NotificationService")
        // The first open of a new install hands over to the welcome screen.
        inMain("list_first") {}
        for (dark in listOf(false, true)) {
            shell("cmd uimode night ${if (dark) "yes" else "no"}")
            SystemClock.sleep(1_000)
            val suffix = if (dark) "_dark" else ""
            shootSettings(suffix)
            shootTabs(suffix)
            shootActivity("list_help$suffix", intentFor(HelpActivity::class.java))
            shootActivity("list_setup$suffix", intentFor(SetupCheckActivity::class.java))
            shootActivity("list_picker$suffix", intentFor(ActionPickerActivity::class.java))
            shootActivity("list_panel$suffix", intentFor(QuickPanelEditorActivity::class.java))
        }
        shell("cmd uimode night no")
        DeviceScreenshots.failures.forEach { android.util.Log.w("Screenshots", it) }
    }

    /** Each page of Settings from its top, then one screen further down. */
    private fun shootSettings(suffix: String) {
        for (section in SECTIONS) {
            inMain("list_settings_$section$suffix") { scenario ->
                scenario.onActivity { activity ->
                    val target = Intent()
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_TAB, SettingsSearchActivity.TAB_SETTINGS)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION, section)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_KEY, "no_such_row")
                    MainActivity::class.java.getDeclaredMethod("openSearchResult", Intent::class.java)
                            .apply { isAccessible = true }
                            .invoke(activity, target)
                }
                SystemClock.sleep(2_500)
                DeviceScreenshots.capture("list_settings_$section$suffix")
                scenario.onActivity { activity ->
                    activity.lists().forEach { it.scrollBy(0, (it.height * .8f).toInt()) }
                }
                SystemClock.sleep(600)
                DeviceScreenshots.capture("list_settings_${section}_2$suffix")
            }
        }
    }

    private fun shootTabs(suffix: String) {
        for ((name, tab) in listOf("controls" to R.id.controls, "actions" to R.id.actions_menu)) {
            inMain("list_$name$suffix") { scenario ->
                scenario.onActivity { it.findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = tab }
                SystemClock.sleep(2_500)
                DeviceScreenshots.capture("list_$name$suffix")
            }
        }
        inMain("list_drawer$suffix") { scenario ->
            scenario.onActivity { it.findViewById<DrawerLayout>(R.id.drawer_layout).openDrawer(GravityCompat.START, false) }
            SystemClock.sleep(1_000)
            DeviceScreenshots.capture("list_drawer$suffix")
        }
    }

    private fun inMain(name: String, use: (ActivityScenario<MainActivity>) -> Unit) {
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

    private fun Activity.lists(): List<RecyclerView> {
        val found = mutableListOf<RecyclerView>()
        fun visit(view: View) {
            if (view is RecyclerView && view.id == androidx.preference.R.id.recycler_view) found += view
            if (view is ViewGroup) for (i in 0 until view.childCount) visit(view.getChildAt(i))
        }
        visit(window.decorView)
        return found
    }

    private companion object {
        val SECTIONS = listOf(MiscSettingsFragment.SECTION_GENERAL, MiscSettingsFragment.SECTION_WATCH,
                MiscSettingsFragment.SECTION_AUTOMATION, MiscSettingsFragment.SECTION_APPS, MiscSettingsFragment.SECTION_DATA)
    }
}
