package com.svartifoss.snfell.screenshots

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.Bundle
import android.view.View
import android.widget.FrameLayout
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.github.takahirom.roborazzi.captureRoboImage
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.settings.SettingsCatalog
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import org.robolectric.shadows.ShadowLooper
import java.io.File
import java.time.Duration

/**
 * Settings → Behavior → Lists on the watch: the switches with the film over them, and the film by
 * itself as it moves, at its end and at rest.
 */
@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [35], application = Application::class, qualifiers = "w393dp-h852dp-xhdpi")
class WatchListsScreenshotTest {

    private val context: Context get() = ApplicationProvider.getApplicationContext()

    @Before
    fun startEmpty() {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().commit()
    }

    private fun set(vararg switches: Pair<String, Boolean>, style: String? = null) {
        PreferenceManager.getDefaultSharedPreferences(context).edit().clear().apply {
            switches.forEach { (key, on) -> putBoolean(key, on) }
            style?.let { putString("wear_queue_style", it) }
        }.commit()
    }

    @Test
    fun theSwitches() {
        shootPage("settings_lists_usual")
        set(EXPRESSIVE)
        shootPage("settings_lists_expressive")
    }

    @Test
    @Config(qualifiers = "+night")
    fun theSwitchesDark() {
        set(EXPRESSIVE)
        shootPage("settings_lists_expressive_dark")
    }

    @Test
    fun theFilm() {
        shootFilm("usual")
        set(EXPRESSIVE)
        shootFilm("expressive")
        set(EXPRESSIVE, "wear_windows_edge_button" to false)
        shootFilm("no_button")
        set(EXPRESSIVE, "wear_windows_back_to_top" to false, style = "outline")
        shootFilm("outline_no_arrow")
        set(EXPRESSIVE, style = "route")
        shootFilm("route")
    }

    private fun shootPage(name: String) = open { activity ->
        // At rest at its end, where the clock has come back.
        ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(4_400))
        activity.window.decorView.captureRoboImage(File(OUTPUT, "$name.png").path)
    }

    private fun shootFilm(name: String) = open(FilmActivity::class.java) { activity ->
        val film = activity.findViewById<View>(FilmActivity.FILM)
        var at = 0L
        for ((moment, ms) in listOf("moving" to 550L, "end" to 1_400L, "rest" to 4_400L)) {
            ShadowLooper.shadowMainLooper().idleFor(Duration.ofMillis(ms - at))
            at = ms
            film.invalidate()
            film.captureRoboImage(File(OUTPUT, "lists_film_${name}_$moment.png").path)
        }
    }

    private fun open(type: Class<out Activity> = PageActivity::class.java, use: (Activity) -> Unit) {
        val controller = Robolectric.buildActivity(type).setup()
        try {
            ShadowLooper.idleMainLooper()
            use(controller.get())
        } finally {
            controller.pause().stop().destroy()
        }
    }

    /** The one category of the page that Settings would show, without the app's own fragment. */
    class PageFragment : PreferenceFragmentCompat() {
        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            addPreferencesFromResource(R.xml.settings)
            (SettingsCatalog.SETTINGS_CATEGORIES + "cat_developer").filter { it != "cat_watch_windows" }
                    .forEach { findPreference<PreferenceCategory>(it)?.isVisible = false }
        }
    }

    class PageActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            setContentView(FrameLayout(this).apply { id = PAGE })
            supportFragmentManager.beginTransaction().replace(PAGE, PageFragment()).commitNow()
        }

        private companion object {
            const val PAGE = 0x5c2ef
        }
    }

    class FilmActivity : SvtfsActivity() {
        override fun onCreate(savedInstanceState: Bundle?) {
            setTheme(R.style.AppTheme_NoActionBar)
            super.onCreate(savedInstanceState)
            val side = (260 * resources.displayMetrics.density).toInt()
            setContentView(FrameLayout(this).apply {
                addView(WatchPreviewView(context).apply {
                    id = FILM
                    showListsDemo()
                }, side, side)
            })
        }

        companion object {
            const val FILM = 0x5c2f0
        }
    }

    private companion object {
        val OUTPUT = File(System.getProperty("screenshots.dir") ?: "build/screenshots/mobile")
        val EXPRESSIVE = "wear_windows_expressive" to true
    }
}
