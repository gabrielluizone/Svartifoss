package com.svartifoss.snfell.watch.communication

import android.content.Context
import android.graphics.Point
import android.os.Build
import androidx.wear.input.WearableButtons
import android.view.KeyEvent
import android.view.WindowManager
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.android.wearable.input.WearableInputDevice
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.buttonconfig.SpecialButtonCodes
import com.svartifoss.snfell.watch.input.PinchInputs
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.watch.util.WatchLanguage
import com.matejdro.wearutils.miscutils.BitmapUtils
import kotlinx.coroutines.tasks.await

class WatchInfoSender(private val context: Context, private val urgent: Boolean) {
    suspend fun sendWatchInfoToPhone() {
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
            // Button count includes non-customizable primary button. Subtract one.
            val buttons = getAvailableButtonsOnWatch(context)
                    .map { buttonCode ->
                        val imageBytes: ByteArray?
                        var supportsLongPress = true

                        when (buttonCode) {
                            in KeyEvent.KEYCODE_STEM_1..KeyEvent.KEYCODE_STEM_3 -> {
                                val buttonImage = WearableButtons.getButtonIcon(context, buttonCode)
                                imageBytes = BitmapUtils.serialize(BitmapUtils.getBitmap(buttonImage))
                            }
                            KeyEvent.KEYCODE_BACK -> {
                                imageBytes = null
                                supportsLongPress = false
                            }
                            SpecialButtonCodes.TURN_ROTARY_CW -> {
                                imageBytes = null
                                supportsLongPress = false
                            }
                            SpecialButtonCodes.TURN_ROTARY_CCW -> {
                                imageBytes = null
                                supportsLongPress = false
                            }
                            else -> imageBytes = null
                        }

                        if (imageBytes != null) {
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
        val client = Wearable.getDataClient(context)

        client.putDataItem(putDataRequest).await()
    }

    companion object {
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
