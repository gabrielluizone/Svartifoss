package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.app.Dialog
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.os.Bundle
import android.os.Looper
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ScrollView
import androidx.core.view.GravityCompat
import androidx.drawerlayout.widget.DrawerLayout
import androidx.fragment.app.Fragment
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.google.android.material.bottomnavigation.BottomNavigationView
import com.google.android.material.tabs.TabLayout
import com.google.firebase.FirebaseApp
import com.google.firebase.FirebaseOptions
import com.svartifoss.snfell.R
import com.svartifoss.snfell.SvartifossApp
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.di.DaggerAppComponent
import com.svartifoss.snfell.music.PlaylistShortcut
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.quickstart.QuickStartActivity
import com.svartifoss.snfell.quickstart.QuickStartPrompt
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.setup.MusicAppsCheckActivity
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.view.BuiltInIconPicker
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.actionlist.StreamingLinkSheet
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.svartifoss.snfell.view.buttonconfig.ButtonConfigFragment
import com.svartifoss.snfell.view.buttonconfig.GesturePickerFragment
import com.svartifoss.snfell.view.buttonconfig.PinchSettingsDialog
import com.svartifoss.snfell.view.credits.CreditsActivity
import com.svartifoss.snfell.view.mainactivity.HelpActivity
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.notifications.NotificationsActivity
import com.svartifoss.snfell.view.queue.PlaybackQueueActivity
import com.svartifoss.snfell.view.settings.ConfigBackupSelectionActivity
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.settings.PlaylistShortcutsActivity
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import com.svartifoss.snfell.view.settings.TrackButtonsDialog
import com.svartifoss.snfell.view.settings.showSvtfsColorPickerDialog
import com.svartifoss.snfell.view.watchface.QuickPanelEditorActivity
import com.svartifoss.snfell.view.watchface.WatchFacePrefsFragment
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.theme.CommunityGalleryView
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeAccountActivity
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeDetailActivity
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeSubmissionsActivity
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesRepository
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import dagger.android.AndroidInjector
import dagger.android.HasAndroidInjector
import org.json.JSONObject
import org.junit.Assume.assumeTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowDialog
import org.robolectric.shadows.ShadowLooper
import org.robolectric.shadows.ShadowSystemClock
import java.io.File
import java.time.Duration
import java.util.concurrent.TimeUnit

/**
 * Every screen, editor and window of the phone app in both of its designs, to look at the whole app
 * at once and to compare the first design with an earlier version dot by dot.
 *
 * Drawing all of it takes minutes, so it waits to be asked: `SVTFS_DESIGNS=expressive,material` (or
 * one of them) in the environment of the command in gradle/screenshots.gradle. The pictures go to
 * `whole_app/<design>_<light, dark, land, large>/`. A screen that cannot be drawn here leaves a line
 * in `failures.txt` and the rest goes on.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [33], application = WholeAppScreenshotTest.GraphApplication::class, qualifiers = "w393dp-h1500dp-xhdpi")
class WholeAppScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(context)
    private lateinit var folder: File
    private lateinit var design: String
    private val failures = mutableListOf<String>()

    @Test
    fun light() = eachDesign("light", ::everything)

    @Test
    @Config(qualifiers = "+night")
    fun dark() = eachDesign("dark", ::everything)

    @Test
    @Config(qualifiers = "w852dp-h393dp-land-xhdpi")
    fun land() = eachDesign("land", ::everything)

    @Test
    @Config(qualifiers = "w360dp-h1700dp-xhdpi")
    fun large() {
        RuntimeEnvironment.setFontScale(1.5f)
        eachDesign("large", ::everything)
    }

    /** Each layout by itself, with the texts that it has: also the windows nothing here can open. */
    @Test
    fun layouts() = eachDesign("layouts") {
        val names = File("src/main/res/layout").list().orEmpty().map { it.removeSuffix(".xml") }.sorted() - FALLS
        for (name in names) {
            shoot(name, HostActivity::class.java) { activity ->
                val id = R.layout::class.java.getField(name).getInt(null)
                val scroll = ScrollView(activity)
                val column = LinearLayout(activity).apply { orientation = LinearLayout.VERTICAL }
                scroll.addView(column)
                activity.setContentView(scroll)
                activity.layoutInflater.inflate(id, column, true)
                null
            }
        }
    }

    private fun everything() {
        mainScreens()
        for (section in EDITORS) {
            shoot("editor_$section", HostActivity::class.java,
                    before = { HostActivity.next = { WatchFacePrefsFragment.newInstance(section) } })
        }
        for (view in CommunityGalleryView.values()) {
            shoot("themes_${view.preferenceValue}", WatchThemesActivity::class.java, before = {
                prefs.edit().putString(CommunityGalleryView.WATCH_THEMES_PREFERENCE_KEY, view.preferenceValue).commit()
            })
            shoot("community_${view.preferenceValue}", OnlineThemesActivity::class.java, before = {
                prefs.edit().putString(CommunityGalleryView.PREFERENCE_KEY, view.preferenceValue).commit()
            })
        }
        shoot("theme_detail", CommunityThemeDetailActivity::class.java, intent = ::themeDetail)
        shoot("theme_account", CommunityThemeAccountActivity::class.java)
        shoot("theme_submissions", CommunityThemeSubmissionsActivity::class.java)
        shoot("backup", ConfigBackupSelectionActivity::class.java)
        shoot("credits", CreditsActivity::class.java)
        shoot("help", HelpActivity::class.java)
        shoot("notifications", NotificationsActivity::class.java)
        shoot("quick_start", QuickStartActivity::class.java)
        shoot("welcome", WelcomeActivity::class.java) {
            ShadowLooper.idleMainLooper(5_000, TimeUnit.MILLISECONDS)
            null
        }
        shoot("search", SettingsSearchActivity::class.java) { activity ->
            activity.findViewById<android.widget.EditText>(R.id.search_input).setText("color")
            null
        }
        shoot("search_empty", SettingsSearchActivity::class.java)
        shoot("setup", SetupCheckActivity::class.java)
        shoot("music_apps", MusicAppsCheckActivity::class.java)
        shoot("shortcuts", PlaylistShortcutsActivity::class.java)
        shoot("quick_panel", QuickPanelEditorActivity::class.java)
        shoot("action_picker", ActionPickerActivity::class.java)
        shoot("queue", PlaybackQueueActivity::class.java)
        windows()
    }

    private fun mainScreens() {
        fun tab(name: String, id: Int, then: (MainActivity) -> Dialog? = { null }) =
                shoot("main_$name", MainActivity::class.java) { activity ->
                    activity.findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = id
                    settle()
                    then(activity)
                }
        tab("watch", R.id.watch_face)
        tab("watch_1", R.id.watch_face) { activity ->
            activity.findViewById<TabLayout>(R.id.home_tabs)?.getTabAt(1)?.select()
            null
        }
        tab("controls", R.id.controls)
        tab("actions", R.id.actions_menu)
        tab("settings", R.id.settings)
        for (page in 1..4) tab("settings_$page", R.id.settings) { activity ->
            activity.findViewById<TabLayout>(R.id.settings_tabs).getTabAt(page)?.select()
            null
        }
        shoot("main_shortcuts", MainActivity::class.java) { it.openSavedShortcuts(); null }
        shoot("main_drawer", MainActivity::class.java) {
            it.findViewById<DrawerLayout>(R.id.drawer_layout).openDrawer(GravityCompat.START, false)
            null
        }
        shoot("window_media", MainActivity::class.java) {
            MainActivity::class.java.getDeclaredMethod("showMediaDetailsDialog").apply { isAccessible = true }.invoke(it)
            latestDialog()
        }
        shoot("window_gestures", MainActivity::class.java) { activity ->
            activity.findViewById<BottomNavigationView>(R.id.bottom_nav).selectedItemId = R.id.controls
            settle()
            val page = activity.supportFragmentManager.everyFragment().filterIsInstance<ButtonConfigFragment>().first()
            GesturePickerFragment.newInstance(true, ButtonInfo(false, 0, 0), "Top button", true)
                    .show(page.requireFragmentManager(), "GesturePickerFragment")
            settle()
            latestDialog()
        }
    }

    private fun windows() {
        fun window(name: String, open: (HostActivity) -> Unit) = shoot("window_$name", HostActivity::class.java) {
            open(it)
            settle()
            latestDialog()
        }
        window("color") { showSvtfsColorPickerDialog(it, SvtfsAccent.resolve(it), Color.rgb(200, 90, 60), {}, {}) }
        window("pinch") { PinchSettingsDialog().show(it.supportFragmentManager, "pinch") }
        window("track_buttons") { TrackButtonsDialog.show(it) }
        window("link") {
            StreamingLinkSheet(it, onConfirmed = { _, _, _ -> }).show()
            settle()
            latestDialog()?.findViewById<android.widget.CheckBox>(R.id.sheet_place_in_menu)?.isChecked = true
        }
        window("link_edit") {
            StreamingLinkSheet(it, existing = SHORTCUTS[0], onConfirmed = { _, _, _ -> }).show()
        }
        window("icons") {
            BuiltInIconPicker.show(it, SvtfsAccent.resolve(it),
                    BuiltInIconPicker.Now(it.getDrawable(R.drawable.ic_check_circle), tintable = true), { _, _ -> }, {})
        }
        for (key in listOf("wear_cover_shape", "wear_title_font", "album_art_style", "wear_color_treatment",
                "wear_title_font_scale", "wear_aod_tap", "wear_aod_night_dim", "wear_center_touch_size")) {
            shoot("window_pref_$key", HostActivity::class.java,
                    before = { HostActivity.next = { WatchFacePrefsFragment.newInstance(EDITORS[0]) } }) { activity ->
                val page = activity.supportFragmentManager.everyFragment().filterIsInstance<WatchFacePrefsFragment>().first()
                page.openPreferenceDialog(key)
                settle()
                latestDialog()
            }
        }
        shoot("window_panel_part", QuickPanelEditorActivity::class.java) { activity ->
            activity.findViewById<RecyclerView>(R.id.recycler).getChildAt(0).performClick()
            settle()
            latestDialog()
        }
        shoot("window_panel_add", QuickPanelEditorActivity::class.java) { activity ->
            QuickPanelEditorActivity::class.java.getDeclaredMethod("showAddSheet").apply { isAccessible = true }.invoke(activity)
            settle()
            latestDialog()
        }
        shoot("window_report", CommunityThemeDetailActivity::class.java, intent = ::themeDetail) { activity ->
            CommunityThemeDetailActivity::class.java.getDeclaredMethod("openReportDialog")
                    .apply { isAccessible = true }.invoke(activity)
            settle()
            latestDialog()
        }
        shoot("window_compare", WatchThemesActivity::class.java) { activity ->
            WatchThemesActivity::class.java.getDeclaredMethod("openCompare", String::class.java, PreviewSurface::class.java)
                    .apply { isAccessible = true }.invoke(activity, "halo", PreviewSurface.PLAYER)
            settle()
            latestDialog()
        }
        shoot("window_new_theme", WatchThemesActivity::class.java) { activity ->
            WatchThemesActivity::class.java.getDeclaredMethod("showCreateDialog").apply { isAccessible = true }.invoke(activity)
            settle()
            latestDialog()
        }
        shoot("window_themes_view", WatchThemesActivity::class.java) { activity ->
            WatchThemesActivity::class.java.getDeclaredMethod("showViewDialog").apply { isAccessible = true }.invoke(activity)
            settle()
            latestDialog()
        }
    }

    private fun latestDialog(): Dialog =
            ShadowDialog.getShownDialogs().last { it.isShowing }

    private fun themeDetail(): Intent {
        val catalogue = JSONObject(File("../docs/themes/index.json").readText()).getJSONArray("themes")
        val theme = (0 until catalogue.length()).map(catalogue::getJSONObject).maxBy { it.optInt("likes") }
        val id = theme.getString("id")
        return CommunityThemeDetailActivity.newIntent(context, id, theme.getString("name"), theme.getString("author"),
                theme.getString("baseFace"), theme.getInt("revision"), theme.getString("minimumAppVersion"),
                theme.getString("publishedAt"), theme.optInt("likes"), theme.optInt("installs"), true,
                File("../docs/themes/$id.json").readText())
    }

    private fun androidx.fragment.app.FragmentManager.everyFragment(): List<Fragment> = fragments.flatMap {
        listOf(it) + if (it.isAdded) it.childFragmentManager.everyFragment() else emptyList()
    }

    private fun eachDesign(variant: String, draw: () -> Unit) {
        val designs = System.getenv("SVTFS_DESIGNS").orEmpty().split(',').filter { it.isNotBlank() }
        assumeTrue("Only when asked for", designs.isNotEmpty())
        val asked = System.getenv("SVTFS_VARIANTS").orEmpty().split(',').filter { it.isNotBlank() }
        assumeTrue("Not this one", asked.isEmpty() || variant in asked)
        for (design in designs) {
            prefs.edit().clear().commit()
            this.design = design
            QuickStartPrompt.markSeen(context)
            PlaylistShortcutStorage.save(context, SHORTCUTS)
            folder = File(OUTPUT, "${design}_$variant").apply { mkdirs() }
            failures.clear()
            draw()
            File(folder, "failures.txt").writeText(synchronized(failures) { failures.joinToString("\n") })
        }
    }

    private fun <A : Activity> shoot(
            name: String, type: Class<A>, intent: () -> Intent = { Intent(context, type) },
            before: () -> Unit = {}, then: (A) -> Dialog? = { null }) {
        HostActivity.next = null
        // Each time: the first screen that needs the controls brings in the settings of a new install.
        prefs.edit().putString("app_design", design).commit()
        File(folder, "progress.txt").appendText("$name ${System.currentTimeMillis() / 1000}\n")
        // Google Play services has no device here, and its thread gives up. Crashlytics, which the
        // first screen starts, would end the whole run for that.
        Thread.setDefaultUncaughtExceptionHandler { thread, e ->
            synchronized(failures) {
                failures += "$name, on ${thread.name}: ${e.toString().take(300)}\n    " +
                        e.stackTrace.take(25).joinToString("\n    ")
            }
        }
        try {
            before()
            val controller = Robolectric.buildActivity(type, intent()).setup()
            try {
                settle()
                val dialog = then(controller.get())
                settle()
                val file = File(folder, "$name.png")
                if (dialog == null) controller.get().window.decorView.captureRoboImage(file.path)
                else {
                    draw(dialog, file)
                    dialog.dismiss()
                }
            } finally {
                controller.pause().stop().destroy()
            }
        } catch (e: Throwable) {
            val cause = generateSequence(e) { it.cause }.last()
            synchronized(failures) {
                failures += "$name: ${cause.toString().take(300)}\n    " + cause.stackTrace.take(8).joinToString("\n    ")
            }
        }
    }

    /** Roborazzi looks for a view in the activity only, so a window is drawn here, on a plain ground. */
    private fun draw(dialog: Dialog, file: File) {
        val view = dialog.window!!.decorView
        check(view.width > 0 && view.height > 0) { "The window is ${view.width} x ${view.height}" }
        val picture = Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888)
        Canvas(picture).apply {
            drawColor(Color.GRAY)
            view.draw(this)
        }
        file.outputStream().use { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }
    }

    /** Lets the screen's loads finish: work on other threads, then what it posts back. */
    private fun settle() {
        val looper = shadowOf(Looper.getMainLooper())
        repeat(3) {
            // One at a time and not too many: an animation that never ends would hold this for ever.
            repeat(300) { if (!looper.isIdle) looper.runOneTask() }
            ShadowSystemClock.advanceBy(Duration.ofMillis(60))
            Thread.sleep(80)
        }
        repeat(300) { if (!looper.isIdle) looper.runOneTask() }
    }

    @Before
    fun seedCommunityCatalogue() {
        val catalogue = File("../docs/themes/index.json")
        OnlineThemesRepository::class.java.getDeclaredMethod("writeCache",
                String::class.java, String::class.java, String::class.java, String::class.java)
                .apply { isAccessible = true }
                .invoke(OnlineThemesRepository(context), "catalog.json", "catalog", catalogue.readText(), null)
    }

    /** What SvartifossApp does for the screens, without the sync with the watch and the reports. */
    class GraphApplication : Application(), HasAndroidInjector {
        private lateinit var injector: AndroidInjector<Any>

        override fun onCreate() {
            super.onCreate()
            if (FirebaseApp.getApps(this).isEmpty()) {
                FirebaseApp.initializeApp(this, FirebaseOptions.Builder()
                        .setApplicationId("1:000000000000:android:0000000000000000000000")
                        .setProjectId("placeholder-for-screenshots")
                        .setApiKey("A" + "0".repeat(38))
                        .build())
            }
            val app = SvartifossApp()
            DaggerAppComponent.builder().application(this).build().inject(app)
            injector = app.androidInjector
            PhoneTheme.install(this)
            SystemBars.install(this)
            Notice.install(this)
        }

        override fun androidInjector(): AndroidInjector<Any> = injector
    }

    /** Hosts one page of the Watch tab, or only a window. */
    class HostActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val container = FrameLayout(this).apply { id = CONTAINER }
            setContentView(container)
            val make = next ?: return
            supportFragmentManager.beginTransaction().replace(CONTAINER, make()).commitNow()
        }

        companion object {
            var next: (() -> Fragment)? = null
            private const val CONTAINER = 0x5c2ee
        }
    }

    private companion object {
        /** The waterfall in these never stops, and nothing here ends while something moves. The
         *  emulator has them. */
        val FALLS = setOf("activity_update", "activity_whats_new", "dialog_svartifoss_easter_egg")

        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile", "whole_app")

        val EDITORS = listOf(
                WatchFacePrefsFragment.SECTION_STYLE,
                WatchFacePrefsFragment.SECTION_BACKGROUND,
                WatchFacePrefsFragment.SECTION_COLORS,
                WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                WatchFacePrefsFragment.SECTION_AOD,
                WatchFacePrefsFragment.SECTION_PANELS,
                WatchFacePrefsFragment.SECTION_MINI_BUTTONS)

        val SHORTCUTS = listOf(
                PlaylistShortcut("Morning run", "spotify:playlist:37i9dQZF1DX0000000000a"),
                PlaylistShortcut("Late night piano and other quiet things", "spotify:playlist:37i9dQZF1DX0000000000b"),
                PlaylistShortcut("Discover", "https://music.youtube.com/playlist?list=PL0000000000000000"))
    }
}
