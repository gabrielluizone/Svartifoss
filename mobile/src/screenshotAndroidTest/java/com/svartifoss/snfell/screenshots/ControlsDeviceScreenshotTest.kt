package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.content.Intent
import android.os.SystemClock
import android.view.View
import android.widget.TextView
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.runner.lifecycle.ActivityLifecycleMonitorRegistry
import androidx.test.runner.lifecycle.Stage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.screenshots.DeviceScreenshots.context
import com.svartifoss.snfell.screenshots.DeviceScreenshots.intentFor
import com.svartifoss.snfell.screenshots.DeviceScreenshots.shell
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.settings.MiscSettingsFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import java.io.File
import org.junit.Test
import org.junit.runner.RunWith

/**
 * Controls: the watch its zones are set up on, the window of the centre, and the choice of what
 * holding it does, in every colouring of the app. Then the hold is given an action as a person
 * would, in Controls and in Settings, and what each place says afterwards is written down
 * (`controls_hold.txt`).
 */
@RunWith(AndroidJUnit4::class)
class ControlsDeviceScreenshotTest {

    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)
    private val report = mutableListOf<String>()

    @Test
    fun controls() {
        DeviceScreenshots.prepare()
        // The first opens of a new install hand over to the welcome screen and to its setup.
        repeat(2) { inMain("first") {} }
        look("light", dark = false)
        look("dark", dark = true)
        look("true_black", dark = true, "app_true_black" to true)
        look("wallpaper", dark = false, "app_system_colors" to true)
        look("wallpaper_dark", dark = true, "app_system_colors" to true)
        shell("cmd uimode night no")
        SystemClock.sleep(1_500)
        assign()
        val file = File(context.getExternalFilesDir(null), "controls_hold.txt")
        file.writeText(report.joinToString("\n", postfix = "\n"))
        shell("cp ${file.path} ${DeviceScreenshots.DIR}/controls_hold.txt")
        (report + DeviceScreenshots.failures).forEach { android.util.Log.w("Screenshots", it) }
    }

    private fun look(name: String, dark: Boolean, vararg settings: Pair<String, Boolean>) {
        prefs.edit().apply {
            listOf("app_true_black", "app_system_colors").forEach { remove(it) }
            settings.forEach { (key, on) -> putBoolean(key, on) }
        }.commit()
        shell("cmd uimode night ${if (dark) "yes" else "no"}")
        SystemClock.sleep(1_500)
        inControls("controls_$name") { scenario ->
            DeviceScreenshots.capture("controls_$name")
            openCentre(scenario)
            DeviceScreenshots.capture("controls_${name}_centre")
            scenario.press(R.id.long_press)
            SystemClock.sleep(3_000)
            DeviceScreenshots.capture("controls_${name}_hold_choices")
            onPicker { it.findViewById<RecyclerView>(R.id.recycler).scrollToPosition(0) }
            SystemClock.sleep(1_000)
            DeviceScreenshots.capture("controls_${name}_hold_choices_top")
        }
    }

    /** Gives the hold an action in the window, saves it, and looks at it again. */
    private fun assign() {
        inControls("controls_assign") { scenario ->
            openCentre(scenario)
            report += "At first: ${scenario.holdInWindow()}"
            scenario.press(R.id.long_press)
            SystemClock.sleep(3_000)
            if (!pick("Lyrics")) return@inControls
            DeviceScreenshots.capture("controls_hold_picked")
            report += "Picked: ${scenario.holdInWindow()}"
            scenario.press(R.id.ok_button)
            SystemClock.sleep(1_200)
            openCentre(scenario)
            report += "Opened again: ${scenario.holdInWindow()}"
        }
        inControls("controls_no_action") { scenario ->
            openCentre(scenario)
            scenario.press(R.id.long_press)
            SystemClock.sleep(3_000)
            if (!pick(context.getString(R.string.no_action))) return@inControls
            scenario.press(R.id.ok_button)
            SystemClock.sleep(1_200)
            openCentre(scenario)
            DeviceScreenshots.capture("controls_hold_no_action")
            report += "With no action: ${scenario.holdInWindow()}"
        }
        inSettings("settings_hold_each_state") { report += "In Settings: ${it.holdInSettings()}" }
        inSettings("settings_hold_both_states") { scenario ->
            scenario.onActivity { activity -> activity.holdRow()?.performClick() }
            SystemClock.sleep(3_000)
            DeviceScreenshots.capture("settings_hold_choices")
            if (!pick("Increase volume")) return@inSettings
            report += "Picked in Settings: ${scenario.holdInSettings()}"
            DeviceScreenshots.capture("settings_hold_both_states")
        }
        inControls("controls_after_settings") { scenario ->
            openCentre(scenario)
            report += "In Controls after Settings: ${scenario.holdInWindow()}"
        }
    }

    private fun openCentre(scenario: ActivityScenario<MainActivity>) {
        scenario.onActivity { it.findViewById<View>(R.id.icon_center).performClick() }
        SystemClock.sleep(1_500)
    }

    /** Finds an action in the list by typing its name, as a person would, and picks it. */
    private fun pick(name: String): Boolean {
        var found = false
        onPicker { it.findViewById<TextView>(R.id.action_search_input).text = name }
        SystemClock.sleep(1_500)
        onPicker { picker ->
            val list = picker.findViewById<RecyclerView>(R.id.recycler)
            val row = (0 until list.childCount).map(list::getChildAt).firstOrNull { it.says(name) }
            found = row?.performClick() == true
        }
        if (!found) {
            DeviceScreenshots.capture("pick__failed")
            report += "\"$name\" could not be picked"
        }
        SystemClock.sleep(1_500)
        return found
    }

    private fun onPicker(use: (Activity) -> Unit) =
            InstrumentationRegistry.getInstrumentation().runOnMainSync {
                ActivityLifecycleMonitorRegistry.getInstance().getActivitiesInStage(Stage.RESUMED)
                        .filterIsInstance<ActionPickerActivity>().firstOrNull()?.let(use)
            }

    private fun View.says(name: String): Boolean = when (this) {
        is TextView -> text.toString() == name
        is android.view.ViewGroup -> (0 until childCount).any { getChildAt(it).says(name) }
        else -> false
    }

    private fun ActivityScenario<MainActivity>.press(id: Int) =
            onActivity { it.window()?.findViewById<View>(id)?.performClick() }

    private fun ActivityScenario<MainActivity>.holdInWindow(): String {
        var title = "no window"
        onActivity { activity ->
            activity.window()?.findViewById<View>(R.id.long_press)
                    ?.findViewById<TextView>(R.id.action_title)?.let { title = it.text.toString() }
        }
        return title
    }

    private fun ActivityScenario<MainActivity>.holdInSettings(): String {
        var says = "no row"
        onActivity { activity ->
            activity.holdRow()?.findViewById<TextView>(android.R.id.summary)
                    ?.let { says = it.text.toString().replace("\n", " / ") }
        }
        return says
    }

    private fun MainActivity.window(): View? =
            supportFragmentManager.all().filterIsInstance<DialogFragment>().lastOrNull()?.view

    private fun MainActivity.holdRow(): View? {
        val title = getString(R.string.setting_wear_center_long_press)
        // The pages of Settings are in a list of their own, so the innermost list is the one.
        fun View.row(): View? {
            if (this !is android.view.ViewGroup) return null
            val children = (0 until childCount).map(::getChildAt)
            return children.firstNotNullOfOrNull { it.row() }
                    ?: if (this is RecyclerView) children.firstOrNull { it.says(title) } else null
        }
        return window.decorView.row()
    }

    private fun FragmentManager.all(): List<Fragment> =
            fragments.flatMap { listOf(it) + if (it.isAdded) it.childFragmentManager.all() else emptyList() }

    private fun inControls(name: String, use: (ActivityScenario<MainActivity>) -> Unit) = inMain(name) { scenario ->
        scenario.onActivity { it.openControls() }
        SystemClock.sleep(2_500)
        use(scenario)
    }

    /** Settings, on the page with the row of the hold, opened as the search would. */
    private fun inSettings(name: String, use: (ActivityScenario<MainActivity>) -> Unit) = inMain(name) { scenario ->
        scenario.onActivity { activity ->
            MainActivity::class.java.getDeclaredMethod("openSearchResult", Intent::class.java)
                    .apply { isAccessible = true }
                    .invoke(activity, Intent()
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_TAB, SettingsSearchActivity.TAB_SETTINGS)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION, MiscSettingsFragment.SECTION_WATCH)
                            .putExtra(SettingsSearchActivity.EXTRA_TARGET_KEY, "wear_center_long_press"))
        }
        SystemClock.sleep(4_000)
        use(scenario)
        DeviceScreenshots.capture(name)
    }

    private fun inMain(name: String, again: Boolean = true, use: (ActivityScenario<MainActivity>) -> Unit) {
        try {
            ActivityScenario.launch<MainActivity>(intentFor(MainActivity::class.java)).use { scenario ->
                SystemClock.sleep(2_500)
                use(scenario)
            }
        } catch (e: Throwable) {
            // Another screen can come over this one while the phone is still settling.
            if (again) return inMain(name, again = false, use = use)
            DeviceScreenshots.capture("${name}__failed")
            DeviceScreenshots.failures += "$name: ${e.javaClass.simpleName}: ${e.message}"
        }
    }
}
