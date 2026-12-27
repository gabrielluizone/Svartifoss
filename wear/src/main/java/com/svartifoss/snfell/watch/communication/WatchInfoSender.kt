package com.svartifoss.snfell.watch.communication

import android.content.Context
import android.graphics.Point
import android.os.Build
import android.view.KeyEvent
import android.view.WindowManager
import androidx.wear.input.WearableButtons
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.wearable.input.WearableInputDevice
import com.matejdro.wearutils.miscutils.BitmapUtils
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.watch.input.PinchInputs
import com.svartifoss.snfell.watch.util.WatchLanguage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import timber.log.Timber

/** The player and the gesture service both update the same DataItem. */
internal class WatchInfoDelivery {
    private val lock = Mutex()

    suspend fun <T> send(prepare: suspend () -> T, put: suspend (T) -> Unit) {
        lock.withLock {
            val request = prepare()
            currentCoroutineContext().ensureActive()
            // Cancelling await cannot retract a submitted put. Keep its place until it finishes.
            withContext(NonCancellable) { put(request) }
        }
    }
}

class WatchInfoSender(private val context: Context, private val urgent: Boolean) {
    suspend fun sendWatchInfoToPhone() = delivery.send(::buildRequest) { request ->
        Wearable.getDataClient(context).putDataItem(request).await()
    }

    private suspend fun buildRequest(): PutDataRequest {
        val builder = WatchInfo.newBuilder()

        val putDataRequest = PutDataRequest.create(CommPaths.DATA_WATCH_INFO)

        val windowManager = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val display = windowManager.defaultDisplay
        val displaySize = Point()
        display.getSize(displaySize)

        builder.time = System.currentTimeMillis()
        builder.roundWatch = context.resources.configuration.isScreenRound
        builder.displayDensity = context.resources.displayMetrics.density
        builder.displayWidth = displaySize.x
        builder.displayHeight = displaySize.y
        builder.appVersionCode = BuildConfig.VERSION_CODE
        builder.appVersionName = BuildConfig.VERSION_NAME
        // The hand gesture is the one input on the Controls screen a watch can simply not have,
        // and all three of its failure states are silent from the wrist. Only the watch can tell
        // them apart, so it answers here and the phone renders the answer rather than offering
        // the assignment with the same confidence it offers a screen tap.
        builder.handGesture = PinchInputs.capability(context).availability.code
        // Which Wear OS this is. The phone cannot read it - the two devices run separate builds on
        // separate platforms - and it is what decides whether the always-on player can be held past
        // the system's watch-face timeout at all. See WearPlatform.
        builder.platformApiLevel = Build.VERSION.SDK_INT
        // PhoneConnection keeps media-action icons by key and MainActivity draws them from there,
        // so the phone can stop sending the bytes inside every state. See MediaAction.iconKey.
        builder.actionIconsByKey = true
        builder.compactPreferences = true

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            // These labels are rendered by the *phone*, in the Controls screen, so they have to be
            // captured in the shared app language rather than in the watch's own system locale -
            // otherwise a Portuguese phone lists its watch buttons in English. Kept separate from
            // `context` above, which is read for display metrics rather than for resources.
            val strings = WatchLanguage.localized(context)
            val buttons = getAvailableButtonsOnWatch(context)
                    .map { buttonCode ->
                        val supportsLongPress = when (buttonCode) {
                            KeyEvent.KEYCODE_BACK,
                            SpecialButtonCodes.TURN_ROTARY_CW,
                            SpecialButtonCodes.TURN_ROTARY_CCW -> false
                            else -> true
                        }

                        buttonIcon(buttonCode)?.let { imageBytes ->
                            putDataRequest.putAsset(
                                    CommPaths.ASSET_WATCH_INFO_BUTTON_PREFIX + "/" + buttonCode,
                                    Asset.createFromBytes(imageBytes)
                            )
                        }

                        WatchInfo.WatchButton
                                .newBuilder()
                                .setLabel(getButtonLabel(strings, buttonCode))
                                .setCode(buttonCode)
                                .setSupportsLongPress(supportsLongPress)
                                .build()
                    }

            builder.addAllButtons(buttons)
        }

        if (urgent) {
            putDataRequest.setUrgent()
        }

        putDataRequest.data = builder.build().toByteArray()
        return putDataRequest
    }

    private suspend fun buttonIcon(code: Int): ByteArray? {
        if (code !in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3) return null
        return withContext(Dispatchers.Default) {
            try {
                val image = WearableButtons.getButtonIcon(context, code)
                BitmapUtils.serialize(BitmapUtils.getBitmap(image))
            } catch (e: RuntimeException) {
                Timber.w(e, "Could not render watch button %d", code)
                null
            }
        }
    }

    companion object {
        private val delivery = WatchInfoDelivery()

        /** The name of a button on the case, in the language of [context]. */
        fun getButtonLabel(context: Context, buttonCode: Int): String = when (buttonCode) {
            in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3 ->
                WearableButtons.getButtonLabel(context, buttonCode)?.toString()
            KeyEvent.KEYCODE_BACK -> context.getString(R.string.back_button)
            SpecialButtonCodes.TURN_ROTARY_CW -> context.getString(R.string.turn_bezel_cw)
            SpecialButtonCodes.TURN_ROTARY_CCW -> context.getString(R.string.turn_bezel_ccw)
            else -> null
        } ?: context.getString(R.string.button)

        fun getAvailableButtonsOnWatch(context: Context): List<Int> {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
                return emptyList()
            }

            return buildList {
                addAll(
                        WearableInputDevice.getAvailableButtonKeyCodes(context)
                                .filter { it in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3 }
                )

                // Samsung watches have extra hardware back button
                if (Build.BRAND == "samsung") {
                    add(KeyEvent.KEYCODE_BACK)
                }

                if (hasDiscreteRotaryInput()) {
                    add(SpecialButtonCodes.TURN_ROTARY_CW)
                    add(SpecialButtonCodes.TURN_ROTARY_CCW)
                }
            }

        }

        /**
         * Returns *true* if device has a rotary input that moves in discrete steps (for example, notches on rotating bezel)
         *
         * this kind of input is treated like a button instead of as a rotary input, which allows for more customization
         */
        fun hasDiscreteRotaryInput(): Boolean {
            return Build.BRAND == "samsung" && Build.DEVICE.startsWith("wise")
        }
    }
}
