package com.svartifoss.snfell.config.buttons

import android.content.Context
import android.media.AudioManager
import android.net.Uri
import com.google.android.gms.wearable.Asset
import com.google.android.gms.wearable.PutDataRequest
import com.google.android.gms.wearable.Wearable
import com.google.auto.factory.AutoFactory
import com.google.auto.factory.Provided
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.PlayPlaylistShortcutAction
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.config.lacksSeekOffset
import com.svartifoss.snfell.config.needsTransmittedIcon
import com.svartifoss.snfell.config.WatchInfoProvider
import com.svartifoss.snfell.proto.WatchActions
import com.svartifoss.snfell.util.launchWithPlayServicesErrorHandling
import com.matejdro.wearutils.miscutils.BitmapUtils
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.tasks.await

@AutoFactory
class ButtonConfigTransmitter(buttonConfig: ButtonConfig,
                              @Provided private val context: Context,
                              @Provided private val watchInfoProvider: WatchInfoProvider,
                              @Provided private val customIconStorage: CustomIconStorage,
                              private val endpointPath: String) {

    private val dataClient = Wearable.getDataClient(context)

    init {
        resendIfNeeded(buttonConfig)
    }

    private fun resendIfNeeded(buttonConfig: ButtonConfig) {
        GlobalScope.launchWithPlayServicesErrorHandling(context) {
            // A copy taken on the main thread, which is the one that edits the live map: iterated
            // here on a background thread it could throw ConcurrentModificationException and skip
            // the check.
            val actions = withContext(Dispatchers.Main) {
                buttonConfig.getAllActions().map { it.key to it.value }
            }
            val dataOnWatch = dataClient.getDataItems(Uri.parse("wear://*$endpointPath")).await()
            try {
                // Exactly the assets this payload would put, so the check can never ask the watch
                // for one that was correctly skipped. Asking by action *key* fired on every launch
                // for the two repeat modes whose icon is the local vector and legitimately has no
                // asset.
                val expectedAssets = actions
                        .filterNot { it.first.physicalButton }
                        .filter { needsTransmittedIcon(it.second, actionKeyOf(it.second)) }
                        .mapTo(mutableSetOf()) {
                            CommPaths.ASSET_BUTTON_ICON_PREFIX + it.first.getKey()
                        }

                val missingMetadata = dataOnWatch.any { item ->
                    try {
                        val sent = WatchActions.parseFrom(item.data).actionsList
                        // Fewer than here: the storage fills in what was never assigned.
                        sent.size != actions.size || sent.any { action ->
                            (action.actionKey == PlayPlaylistShortcutAction::class.java.canonicalName &&
                                    !action.hasRemoteUri()) ||
                                    lacksSeekOffset(action.actionKey, action.hasSeekOffsetMs())
                        } || expectedAssets.any { !item.assets.containsKey(it) }
                    } catch (_: Exception) {
                        true
                    }
                }
                if (!dataOnWatch.any() || missingMetadata) {
                    withContext(Dispatchers.Main) { buttonConfig.retransmit() }
                }
            } finally {
                dataOnWatch.release()
            }
        }
    }

    suspend fun sendConfigToWatch(buttons: Collection<Map.Entry<ButtonInfo, PhoneAction>>) {
        val density = watchInfoProvider.value?.watchInfo?.displayDensity ?: 1f
        val targetIconSize = (ConfigConstants.BUTTON_ICON_SIZE_DP * density).toInt()

        val putDataRequest = PutDataRequest.create(endpointPath)
        val protoBuilder = WatchActions.newBuilder()
        protoBuilder.volumeStep = volumeStep

        for ((buttonInfo, action) in buttons) {
            val buttonInfoProto = buttonInfo.buildProtoVersion()
            val actionKey = actionKeyOf(action)
            buttonInfoProto.actionKey = actionKey
            buttonInfoProto.actionTitle = action.title
            buttonInfoProto.iconTintable = action.iconTintable
            action.remoteUri?.takeIf(String::isNotBlank)?.let { buttonInfoProto.remoteUri = it }
            action.seekOffsetMs?.let { buttonInfoProto.seekOffsetMs = it }
            if (!action.followsPlayer) buttonInfoProto.followsPlayer = false
            if (action.usePlayerIcon) buttonInfoProto.usePlayerIcon = true
            action.iconInk?.let {
                buttonInfoProto.iconColor = it.color
                if (!it.adapts) buttonInfoProto.iconColorAdapts = false
            }
            protoBuilder.addActions(buttonInfoProto.build())

            if (buttonInfo.physicalButton) {
                // No need to send action images for physical buttons
                continue
            }

            if (!needsTransmittedIcon(action, buttonInfoProto.actionKey)) {
                // The watch ships the same vector and resolves it from the action key, so sending
                // the bitmap would spend Bluetooth on a drawable it already has.
                continue
            }


            var icon = BitmapUtils.getBitmap(customIconStorage[action])
            icon = BitmapUtils.shrinkPreservingRatio(icon, targetIconSize, targetIconSize, true)

            val iconData = BitmapUtils.serialize(icon)
            val assetKey = CommPaths.ASSET_BUTTON_ICON_PREFIX + buttonInfo.getKey()
            if (iconData != null) {
                putDataRequest.putAsset(assetKey, Asset.createFromBytes(iconData))
            }
        }

        putDataRequest.data = protoBuilder.build().toByteArray()

        // Urgent: without it the Data Layer batches this DataItem for power reasons and can delay
        // the sync by minutes, so a button config edited on the phone appeared on the watch only
        // after some *other* urgent traffic (a control message from tapping/turning the watch)
        // flushed the pipe. Music state is already sent urgent; user-edited config must be too.
        putDataRequest.setUrgent()

        dataClient.putDataItem(putDataRequest).await()
    }

    private val volumeStep by lazy {
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager

        val volumeSteps = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        val volumeStep = 1f / volumeSteps

        volumeStep
    }
}
