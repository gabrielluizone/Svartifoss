package com.svartifoss.snfell.setup

import android.content.ClipData
import android.content.ClipboardManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.Drawable
import android.os.Build
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.config.InstalledPlayers
import com.svartifoss.snfell.music.MediaBrowserSearch
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.Notice
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

/** What the watch can do with a music app on this phone. */
internal enum class MusicAppReach {
    /** Its library accepts Svartifoss, so it can be started with nothing on the phone's screen. */
    STARTS,

    /** It has one and turned Svartifoss away, or did not answer. A press of play reaches it all the
     *  same, because every app listed here takes media buttons, and then it goes on with what it had. */
    OPENS,

    /** It publishes none, which leaves the press of play. */
    CONTROLS;

    companion object {
        fun of(services: Int, accepted: Boolean): MusicAppReach = when {
            services == 0 -> CONTROLS
            accepted -> STARTS
            else -> OPENS
        }
    }
}

/**
 * Says, for each music app on the phone, whether the watch can play anything in it by itself, or only
 * continue what was on last and need the phone's screen for the rest. Which one it is depends on the app and changes with its
 * updates (`docs/streaming-app-interop.md`), and from the watch all three look like a shortcut that
 * works or does not.
 *
 * It asks each app the question the playback ladder asks, a connection to its library, under
 * Svartifoss's own name, and plays nothing. Being asked starts the app's process, so this runs only
 * when somebody opens the screen.
 */
class MusicAppsCheckActivity : AppCompatActivity() {

    private class App(val packageName: String, val label: String, val version: String, val icon: Drawable)

    private val report = LinkedHashMap<String, String>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup_check)
        SetupCheckActivity.applySystemBarInsets(findViewById(R.id.setup_root))
        findViewById<TextView>(R.id.setup_title).setText(R.string.music_apps_check)
        findViewById<TextView>(R.id.setup_intro).setText(R.string.music_apps_check_intro)

        val accent = LyraAccent.resolve(this)
        findViewById<MaterialButton>(R.id.button_done).apply {
            setText(R.string.setup_done)
            backgroundTintList = ColorStateList.valueOf(accent)
            setTextColor(if (AdaptiveTextContrast.prefersDarkText(accent)) Color.BLACK else Color.WHITE)
            setOnClickListener { finish() }
        }
        val copy = findViewById<MaterialButton>(R.id.button_copy)
        copy.setOnClickListener { copyReport() }

        lifecycleScope.launch {
            val apps = withContext(Dispatchers.IO) { installedApps() }
            if (apps.isEmpty()) {
                findViewById<TextView>(R.id.setup_intro).setText(R.string.music_apps_check_none)
                return@launch
            }
            copy.visibility = View.VISIBLE
            val turns = Semaphore(MAX_AT_ONCE)
            apps.map { app ->
                val text = addRow(app)
                launch {
                    turns.withPermit { show(app, text, reachOf(app.packageName)) }
                }
            }.joinAll()
            copy.isEnabled = true
        }
    }

    private fun installedApps(): List<App> = InstalledPlayers.list(this).mapNotNull {
        try {
            val info = packageManager.getApplicationInfo(it.packageName, 0)
            App(it.packageName,
                    packageManager.getApplicationLabel(info).toString(),
                    packageManager.getPackageInfo(it.packageName, 0).versionName.orEmpty(),
                    packageManager.getApplicationIcon(info))
        } catch (_: android.content.pm.PackageManager.NameNotFoundException) {
            null
        }
    }

    private suspend fun reachOf(packageName: String): MusicAppReach {
        val services = withContext(Dispatchers.IO) {
            MediaBrowserSearch.findBrowserServices(this@MusicAppsCheckActivity, packageName)
        }
        val browser = MediaBrowserSearch.connectFirst(this, services)
        browser?.disconnect()
        return MusicAppReach.of(services.size, browser != null)
    }

    private fun addRow(app: App): TextView {
        val container = findViewById<LinearLayout>(R.id.setup_steps)
        val row = LayoutInflater.from(this).inflate(R.layout.item_setup_step, container, false)
        row.findViewById<View>(R.id.step_badge).background = null
        row.findViewById<ImageView>(R.id.step_icon).apply {
            layoutParams = layoutParams.apply {
                width = android.view.ViewGroup.LayoutParams.MATCH_PARENT
                height = android.view.ViewGroup.LayoutParams.MATCH_PARENT
            }
            setImageDrawable(app.icon)
        }
        row.findViewById<TextView>(R.id.step_title).text = app.label
        row.findViewById<View>(R.id.step_action).visibility = View.GONE
        row.findViewById<View>(R.id.step_second_action).visibility = View.GONE
        container.addView(row)
        return row.findViewById<TextView>(R.id.step_text).apply {
            setText(R.string.music_apps_checking)
        }
    }

    private fun show(app: App, text: TextView, reach: MusicAppReach) {
        report[app.packageName] = "${app.label} ${app.version} (${app.packageName}): $reach"
        text.setText(when (reach) {
            MusicAppReach.STARTS -> R.string.music_apps_starts
            MusicAppReach.OPENS -> R.string.music_apps_opens
            MusicAppReach.CONTROLS -> R.string.music_apps_controls
        })
    }

    private fun copyReport() {
        val text = report.values.joinToString("\n", prefix = "Android ${Build.VERSION.SDK_INT}\n")
        getSystemService(ClipboardManager::class.java)
                ?.setPrimaryClip(ClipData.newPlainText(getString(R.string.music_apps_check), text))
        // Android 13 and later say so themselves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
            Notice.done(this, R.string.music_apps_copied)
        }
    }

    private companion object {
        /** Each question may start an app. */
        const val MAX_AT_ONCE = 2
    }
}
