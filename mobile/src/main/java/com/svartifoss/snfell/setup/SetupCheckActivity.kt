package com.svartifoss.snfell.setup

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.ColorStateList
import android.graphics.Color
import android.media.MediaMetadata
import android.media.session.MediaController
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.google.android.material.button.MaterialButton
import com.matejdro.wearutils.messages.sendMessageToNearestClient
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.music.ActiveMediaSessionProvider
import com.svartifoss.snfell.music.MusicService
import com.svartifoss.snfell.music.isPlaying
import com.svartifoss.snfell.setup.SetupCheck.Status
import com.svartifoss.snfell.setup.SetupCheck.Step
import com.svartifoss.snfell.update.UpdateGateway
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.mainactivity.WatchAppInstallRoute
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import timber.log.Timber

/**
 * Shows where the chain from the player on the phone to the screen of the watch stands, with the
 * button that fixes each link. Opened once on a new install, and any time from the guide, from
 * Settings and from the banner that says the access is missing. It checks; it does not teach.
 *
 * What it finds is decided by [SetupCheck]. This reads the inputs again every two seconds while the
 * screen is in front, because most of them change on another screen or on another device.
 */
class SetupCheckActivity : AppCompatActivity() {

    private lateinit var container: LinearLayout
    private lateinit var done: MaterialButton
    private lateinit var mediaSessions: ActiveMediaSessionProvider

    private var accent = 0
    private var controller: MediaController? = null
    private var accessTried = false
    private var hadRationale = false
    private var watch = WatchLink.LOOKING
    private var watchReadings = 0
    private var shown: Pair<List<Pair<Step, Status>>, String>? = null

    private val askNotifications =
            registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                // Android stops showing its dialog after the second refusal, and answers "no" at
                // once. The app's own notification settings are then the only way left. A refusal
                // given just now had a rationale before it, and is left alone.
                if (!granted && !hadRationale && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                        !shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)) {
                    open(Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, packageName))
                }
                render()
            }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_setup_check)
        applySystemBarInsets(findViewById(R.id.setup_root))
        accessTried = savedInstanceState?.getBoolean(STATE_ACCESS_TRIED) == true

        accent = LyraAccent.resolve(this)
        container = findViewById(R.id.setup_steps)
        done = findViewById(R.id.button_done)
        paintFilled(done)
        done.setOnClickListener { finish() }

        mediaSessions = ActiveMediaSessionProvider(this)
        mediaSessions.observe(this) { controller = it?.data }

        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.RESUMED) {
                while (true) {
                    readWatch()
                    render()
                    delay(REFRESH_MS)
                }
            }
        }
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putBoolean(STATE_ACCESS_TRIED, accessTried)
    }

    private suspend fun readWatch() {
        val found = try {
            val connected = Wearable.getNodeClient(this).connectedNodes.await().size
            val capabilities = Wearable.getCapabilityClient(this)
            val installed = capabilities.getCapability(
                    CommPaths.WATCH_APP_CAPABILITY, CapabilityClient.FILTER_ALL).await().nodes.size
            val reachable = capabilities.getCapability(
                    CommPaths.WATCH_APP_CAPABILITY, CapabilityClient.FILTER_REACHABLE).await().nodes.size
            WatchLink.of(connected, installed, reachable)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            // A phone without the Wearable API answers like one without a watch.
            Timber.i("Could not look for the watch: %s", e.message)
            WatchLink.NO_WATCH
        }
        watchReadings++
        // A watch waking up is missing from the first answers, so a "no" waits a few of them.
        watch = if (found != WatchLink.READY && watchReadings <= PATIENT_READINGS) {
            WatchLink.LOOKING
        } else {
            found
        }
    }

    private fun render() {
        val current = controller
        val steps = SetupCheck.steps(SetupCheck.Input(
                accessGranted = NotificationService.isEnabled(this),
                accessTried = accessTried,
                mayBeRestricted = UpdateGateway.SUPPORTS_SELF_UPDATE &&
                        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                watch = watch,
                notificationsAllowed = notificationsAllowed(),
                playing = current?.isPlaying() == true,
                watchScreenOpen = MusicService.watchScreenOpen))
        val song = current?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                ?.takeIf { it.isNotBlank() } ?: getString(R.string.setup_music_unnamed)

        // Rebuilding identical rows would move TalkBack's focus every two seconds.
        if (shown == steps to song) return
        shown = steps to song

        container.removeAllViews()
        steps.forEach { (step, status) -> addStep(step, status, song) }
        done.setText(if (SetupCheck.complete(steps)) R.string.setup_done else R.string.setup_later)
    }

    private fun addStep(step: Step, status: Status, song: String) {
        val row = LayoutInflater.from(this).inflate(R.layout.item_setup_step, container, false)
        row.findViewById<View>(R.id.step_badge).backgroundTintList =
                ColorStateList.valueOf((accent and 0x00FFFFFF) or (0x24 shl 24))
        row.findViewById<ImageView>(R.id.step_icon).apply {
            setImageResource(if (status.done) R.drawable.ic_check_circle else iconOf(step))
            imageTintList = ColorStateList.valueOf(accent)
        }
        row.findViewById<TextView>(R.id.step_title).setText(titleOf(step))
        row.findViewById<TextView>(R.id.step_text).text = textOf(status, song)
        row.findViewById<MaterialButton>(R.id.step_action).apply {
            val action = actionOf(status)
            visibility = if (action == null) View.GONE else View.VISIBLE
            if (action != null) {
                setText(action.first)
                paintFilled(this)
                setOnClickListener { action.second() }
            }
        }
        row.findViewById<MaterialButton>(R.id.step_second_action).apply {
            visibility = if (status == Status.ACCESS_RESTRICTED) View.VISIBLE else View.GONE
            setTextColor(accent)
            setOnClickListener {
                open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", packageName, null)))
            }
        }
        container.addView(row)
    }

    private fun iconOf(step: Step): Int = when (step) {
        Step.ACCESS -> R.drawable.ic_settings
        Step.WATCH -> R.drawable.ic_watch
        Step.NOTIFICATIONS -> R.drawable.ic_bell
        Step.MUSIC -> R.drawable.ic_music_note
    }

    private fun titleOf(step: Step): Int = when (step) {
        Step.ACCESS -> R.string.setup_access_title
        Step.WATCH -> R.string.setup_watch_title
        Step.NOTIFICATIONS -> R.string.setup_notifications_title
        Step.MUSIC -> R.string.setup_music_title
    }

    private fun textOf(status: Status, song: String): String = when (status) {
        Status.ACCESS_MISSING -> getString(R.string.error_service_not_enabled_description)
        Status.ACCESS_RESTRICTED -> getString(R.string.setup_access_restricted)
        Status.ACCESS_ON -> getString(R.string.setup_access_on)
        Status.WATCH_LOOKING -> getString(R.string.setup_watch_looking)
        Status.WATCH_NONE -> getString(R.string.setup_watch_none)
        // Says how the app gets there, which differs between the two builds.
        Status.WATCH_NO_APP -> getString(R.string.no_watch_app_description)
        Status.WATCH_AWAY -> getString(R.string.setup_watch_away)
        Status.WATCH_READY -> getString(R.string.setup_watch_ready)
        Status.NOTIFICATIONS_OFF -> getString(R.string.setup_notifications_off)
        Status.NOTIFICATIONS_ON -> getString(R.string.setup_notifications_on)
        Status.MUSIC_NOT_YET -> getString(R.string.setup_music_not_yet)
        Status.MUSIC_NOTHING_PLAYING -> getString(R.string.setup_music_nothing_playing)
        Status.MUSIC_PLAYING -> getString(R.string.setup_music_playing, song)
        Status.MUSIC_ON_WATCH -> getString(R.string.setup_music_on_watch, song)
    }

    private fun actionOf(status: Status): Pair<Int, () -> Unit>? = when (status) {
        Status.ACCESS_MISSING, Status.ACCESS_RESTRICTED -> R.string.action_open_settings to {
            accessTried = true
            open(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
        }
        Status.WATCH_NO_APP -> R.string.no_watch_app_button to { WatchAppInstallRoute.open(this) }
        Status.NOTIFICATIONS_OFF -> R.string.setup_notifications_allow to {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                hadRationale = shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS)
                askNotifications.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
        Status.MUSIC_PLAYING -> R.string.setup_music_open to { openOnWatch() }
        else -> null
    }

    private fun openOnWatch() {
        lifecycleScope.launch {
            try {
                Wearable.getMessageClient(this@SetupCheckActivity).sendMessageToNearestClient(
                        Wearable.getNodeClient(this@SetupCheckActivity), CommPaths.MESSAGE_OPEN_APP)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Timber.i("Could not open the watch app: %s", e.message)
            }
        }
    }

    private fun notificationsAllowed(): Boolean? =
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
                null
            } else {
                checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                        PackageManager.PERMISSION_GRANTED
            }

    private fun open(intent: Intent) {
        try {
            startActivity(intent)
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, R.string.error_no_notification_service_support, Toast.LENGTH_LONG).show()
        }
    }

    private fun paintFilled(button: MaterialButton) {
        button.backgroundTintList = ColorStateList.valueOf(accent)
        button.setTextColor(if (AdaptiveTextContrast.prefersDarkText(accent)) Color.BLACK else Color.WHITE)
    }

    companion object {
        private const val STATE_ACCESS_TRIED = "access_tried"
        private const val REFRESH_MS = 2_000L
        private const val PATIENT_READINGS = 3

        /** Shared with [MusicAppsCheckActivity], which uses the same layout. */
        internal fun applySystemBarInsets(root: View) {
            ViewCompat.setOnApplyWindowInsetsListener(root) { view, insets ->
                val bars = insets.getInsets(
                        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout())
                view.setPadding(bars.left, bars.top, bars.right, bars.bottom)
                insets
            }
        }
    }
}
