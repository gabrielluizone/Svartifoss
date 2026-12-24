package com.svartifoss.snfell.actions.appplay

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.drawable.Drawable
import android.os.PersistableBundle
import android.view.InputDevice
import android.view.KeyEvent
import androidx.appcompat.content.res.AppCompatResources
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.ActionHandler
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.SelectableAction
import com.svartifoss.snfell.music.MusicService
import com.svartifoss.snfell.notifications.AppGlyphStore
import com.svartifoss.snfell.music.isPlaying
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import javax.inject.Inject

class AppPlayAction : SelectableAction {
    companion object {
        const val KEY_PACKAGE_NAME = "PACKAGE_NAME"
        const val KEY_CLASS_NAME = "COMPONENT_NAME"

        private const val START_WAIT_MS = 2_500L
        private const val CHECK_EVERY_MS = 200L
    }

    private lateinit var receiverComponent: ComponentName

    constructor(context: Context, receiverComponent: ComponentName) : super(context) {
        this.receiverComponent = receiverComponent
    }

    constructor(context: Context, bundle: PersistableBundle) : super(context, bundle) {
        this.receiverComponent = ComponentName(
                bundle.getString(KEY_PACKAGE_NAME)!!,
                bundle.getString(KEY_CLASS_NAME)!!
        )
    }

    private val lazyName by lazy {
        val appName: String = try {
            val appInfo = context.packageManager.getApplicationInfo(receiverComponent.packageName, 0)
            context.packageManager.getApplicationLabel(appInfo).toString()
        } catch (ignored: PackageManager.NameNotFoundException) {
            AppCompatResources.getDrawable(context, android.R.drawable.sym_def_app_icon)
            context.getString(R.string.uninstalled_app)
        }

        context.getString(R.string.play_app, appName)
    }

    override fun writeToBundle(bundle: PersistableBundle) {
        super.writeToBundle(bundle)

        bundle.putString(KEY_PACKAGE_NAME, receiverComponent.packageName)
        bundle.putString(KEY_CLASS_NAME, receiverComponent.className)
    }

    override fun retrieveTitle(): String = lazyName

    /**
     * Tintable exactly when the icon below is the app's notification glyph.
     *
     * The two getters have to agree or the icon is wrong in both directions: a flat-white template
     * drawn untinted is invisible on a light surface, and a full-colour launcher icon run through a
     * tint is a solid blob. They are resolved from the same store rather than from two independent
     * conditions for that reason.
     */
    override val defaultIconTintable: Boolean
        get() = AppGlyphStore.glyph(context, receiverComponent.packageName) != null

    /**
     * The app's own notification glyph, falling back to its launcher icon.
     *
     * Preferring the glyph is what keeps this row speaking the same visual language as the rest of
     * the watch UI - the seam mark on Split and the badge beside the artist line are this same
     * image. The launcher icon remains for an app this phone has never seen post a media
     * notification, which is the only honest answer before it has played once.
     */
    override val defaultIcon: Drawable
        get() = AppGlyphStore.drawable(context, receiverComponent.packageName)
                ?: try {
                    context.packageManager.getApplicationIcon(receiverComponent.packageName)
                } catch (ignored: PackageManager.NameNotFoundException) {
                    AppCompatResources.getDrawable(context, android.R.drawable.sym_def_app_icon)!!
                }

    override fun isEqualToAction(other: PhoneAction): Boolean {
        other as AppPlayAction
        return super.isEqualToAction(other) && this.receiverComponent == other.receiverComponent
    }

    class Handler @Inject constructor(
            private val service: MusicService
    ) : ActionHandler<AppPlayAction> {
        override suspend fun handleAction(action: AppPlayAction) {
            val receiverComponent = action.receiverComponent
            // Asking for an app is a newer wish than a player picked from the list.
            service.mediaSessionProvider.forgetChoice()

            // Some apps (Spotify for example) seems to obey commands
            // sent from AVRCP device more than others. If there is AVRCP bluetooth device
            // available, use it
            var pickedDeviceID = -1
            for (deviceId in InputDevice.getDeviceIds()) {
                val device = InputDevice.getDevice(deviceId)

                if (device?.name == "AVRCP") {
                    pickedDeviceID = deviceId
                }
            }

            val androidContext = service

            // An app that was closed can take more than five seconds, and some answer only a later
            // press. Neither is a reason to open it on the phone. One that has a session by the
            // second press is alive and still loading, so it gets another turn.
            for (press in 1..3) {
                if (press == 3 && service.mediaSessionProvider
                                .controllerForPackage(receiverComponent.packageName) == null) break
                dispatchUpDownEvents(pickedDeviceID, receiverComponent)
                if (startsPlaying(receiverComponent.packageName, START_WAIT_MS)) return
            }

            // Media is still not playing.
            // Some players do not handle background starts very well. Start their UI activity first.
            val launcherActivity = androidContext.packageManager.getLaunchIntentForPackage(receiverComponent.packageName)
            if (launcherActivity != null) {
                // Starting another app's UI from this background service is subject to
                // background activity-launch limits (Android 10+, tightened on Android 14) and
                // usually just no-ops; some OEMs throw instead. Guard so a refusal doesn't crash
                // the action - the MediaBrowser/key-event path below is the reliable fallback.
                try {
                    androidContext.startActivity(launcherActivity)
                } catch (e: Exception) {
                    Timber.w(e, "Could not launch ${receiverComponent.packageName} UI from background")
                }
                // In the time it took for activity to launch, media may have started by itself.
                if (startsPlaying(receiverComponent.packageName, 500)) return
                dispatchUpDownEvents(pickedDeviceID, receiverComponent)
            }

            // Maybe UI activity took some time to restart?
            // Retry sending play command one last time after 3 second delay
            if (startsPlaying(receiverComponent.packageName, 3500)) return
            dispatchUpDownEvents(pickedDeviceID, receiverComponent)
        }

        /** Waits up to [timeoutMs] for [packageName] to play, and says whether it does. */
        private suspend fun startsPlaying(packageName: String, timeoutMs: Long): Boolean =
                withTimeoutOrNull(timeoutMs) {
                    while (!plays(packageName)) delay(CHECK_EVERY_MS)
                    true
                } ?: false

        private fun plays(packageName: String): Boolean =
                service.currentMediaController?.let { it.packageName == packageName && it.isPlaying() } == true

        private fun dispatchUpDownEvents(
                pickedDeviceID: Int,
                receiverComponent: ComponentName,
                eventTime: Long = System.currentTimeMillis()
        ) {
            dispatchKeyEvent(
                    KeyEvent(0, eventTime, KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_MEDIA_PLAY, 0, 0, pickedDeviceID, 0),
                    receiverComponent
            )
            dispatchKeyEvent(
                    KeyEvent(0, eventTime, KeyEvent.ACTION_UP, KeyEvent.KEYCODE_MEDIA_PLAY, 0, 0, pickedDeviceID, 0),
                    receiverComponent
            )
        }

        private fun dispatchKeyEvent(keyEvent: KeyEvent, receiverComponent: ComponentName) {
            val intent = Intent(Intent.ACTION_MEDIA_BUTTON)
            intent.putExtra(Intent.EXTRA_KEY_EVENT, keyEvent)
            intent.component = receiverComponent

            service.sendBroadcast(intent)
        }
    }
}
