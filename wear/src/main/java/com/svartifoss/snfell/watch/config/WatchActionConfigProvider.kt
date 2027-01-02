package com.svartifoss.snfell.watch.config

import android.content.Context
import android.graphics.Bitmap
import android.graphics.drawable.BitmapDrawable
import android.view.KeyEvent
import androidx.appcompat.content.res.AppCompatResources
import androidx.collection.SimpleArrayMap
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.Observer
import com.google.android.gms.wearable.DataItem
import com.google.android.gms.wearable.Wearable
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.SeekGlyphs
import com.svartifoss.snfell.common.TrackButtonJump
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.proto.WatchActions
import com.svartifoss.snfell.watch.communication.getIcon
import com.svartifoss.snfell.watch.util.WatchLanguage
import kotlinx.coroutines.*
import kotlin.math.abs
import timber.log.Timber

/**
 * The player's drawings for the buttons in use while the music plays, or while it does not. The
 * phone sends one for play and one for pause, whatever the music does. All three play actions show
 * the one that says what a press does now.
 */
internal fun <T : Any> playerIconsWhile(playing: Boolean, icons: Map<String, T>): Map<String, T> {
    val play = StandardActions.ACTION_PLAY
    val pause = StandardActions.ACTION_PAUSE
    val now = icons[if (playing) pause else play]
    val others = icons - setOf(play, pause)
    return if (now == null) others
    else others + listOf(play, pause, StandardActions.ACTION_PLAY_PAUSE).associateWith { now }
}

class WatchActionConfigProvider(
        private val context: Context,
        scope: CoroutineScope,
        private val rawConfigData: LiveData<DataItem>
) {
    private val dataClient = Wearable.getDataClient(context)

    val updateListener = MutableLiveData<WatchActionConfigProvider>()

    private var configMap =
            SimpleArrayMap<ButtonInfo, ButtonAction>()

    var volumeStep = 0.1f
    private var decodeJob: Job? = null

    /** What previous and next do for what is playing now, or null while they change tracks. */
    var trackButtonJump: TrackButtonJump? = null
        set(value) {
            if (field == value) return
            field = value
            updateListener.value = this
        }

    internal var playerIcons: Map<String, Bitmap> = emptyMap()
        set(value) {
            if (field == value) return
            field = value
            updateListener.value = this
        }

    /** How a like button is drawn for the track that is playing now. */
    internal var like = LikeLook(LikeState.LIKE_UNKNOWN)
        set(value) {
            if (field == value) return
            field = value
            val shown = (0 until configMap.size()).any {
                configMap.valueAt(it).key == StandardActions.ACTION_LIKE
            }
            if (shown) updateListener.value = this
        }

    fun getAction(buttonInfo: ButtonInfo): ButtonAction? {
        val action = configMap.get(buttonInfo)
                ?: configMap.get(buttonInfo.getLegacyButtonInfo())
                ?: return null
        if (action.key == StandardActions.ACTION_LIKE) return action.asLike(context, like)
        val jump = trackButtonJump?.secondsFor(action.key)
        val resolved = if (!action.followsPlayer) action
                else jumpInstead(action.key)?.copy(iconInk = action.iconInk) ?: action
        // Do not put a seek arrow on a button that the user kept as a track change.
        if (!action.usePlayerIcon || (!action.followsPlayer && jump != null)) return resolved
        val bitmap = playerIcons[action.key] ?: return resolved
        return resolved.copy(icon = BitmapDrawable(context.resources, bitmap), iconTintable = true,
                overridesGlyph = true)
    }

    /**
     * The jump that stands in for an action with this key, or null when it stays what it is. A new
     * drawable each time, as every button tints and sizes its own.
     */
    fun jumpInstead(actionKey: String): ButtonAction? {
        val seconds = trackButtonJump?.secondsFor(actionKey) ?: return null
        val glyph = SeekGlyphs.forOffset(seconds) ?: return null
        val forward = seconds > 0
        return ButtonAction(
                key = if (forward) {
                    StandardActions.ACTION_SKIP_30_SECONDS
                } else {
                    StandardActions.ACTION_REVERSE_30_SECONDS
                },
                icon = AppCompatResources.getDrawable(context, glyph),
                title = WatchLanguage.localized(context).getString(
                        if (forward) {
                            R.string.quick_seek_forward_description
                        } else {
                            R.string.quick_seek_back_description
                        }, abs(seconds)),
                jumpSeconds = seconds)
    }

    fun isActionActive(buttonInfo: ButtonInfo): Boolean {
        if (buttonInfo.physicalButton &&
                buttonInfo.buttonCode == KeyEvent.KEYCODE_BACK &&
                buttonInfo.gesture == GESTURE_LONG_TAP) {
            return false
        }

        return configMap.containsKey(buttonInfo) || configMap.containsKey(buttonInfo.getLegacyButtonInfo())
    }

    /** Whether any gesture of the physical control [buttonCode] has an action. "None", chosen on
     *  the phone, is one: it is how somebody asks for the control to stay silent. */
    fun isPhysicalControlAssigned(buttonCode: Int): Boolean =
            listOf(GESTURE_SINGLE_TAP, GESTURE_DOUBLE_TAP, GESTURE_LONG_TAP)
                    .any { isActionActive(ButtonInfo(true, buttonCode, it)) }

    @Suppress("BlockingMethodInNonBlockingContext")
    private val rawConfigObserver = Observer<DataItem?> {
        decodeJob?.cancel()

        if (it == null) {
            return@Observer
        }

        val dataItem = it

        decodeJob = scope.launch {
            val newConfigMap =
                    SimpleArrayMap<ButtonInfo, ButtonAction>()

            val actions = try {
                WatchActions.parseFrom(it.data)
            } catch (e: Exception) {
                // A malformed payload keeps the assignments already in use instead of crashing
                // the ViewModel scope this runs in.
                Timber.w(e, "Could not read the button config")
                return@launch
            }

            for (action in actions.actionsList) {
                val buttonInfo = ButtonInfo(action)

                val iconKey = CommPaths.ASSET_BUTTON_ICON_PREFIX + buttonInfo.getKey()
                val key = action.actionKey

                val icon = dataClient.getIcon(
                        dataItem,
                        iconKey,
                        key
                )

                // Payloads written before iconTintable existed can still be classified reliably:
                // locally-resolved standard vectors have no asset; transferred bitmaps do.
                val usesLocalTemplate = icon !is BitmapDrawable
                val iconTintable = if (usesLocalTemplate) {
                    true
                } else if (action.hasIconTintable()) {
                    action.iconTintable
                } else {
                    false
                }
                val title = if (action.hasActionTitle()) {
                    action.actionTitle.takeIf { it.isNotBlank() }
                } else {
                    null
                }
                val remoteUri = action.remoteUri.takeIf { action.hasRemoteUri() && it.isNotBlank() }
                val seekOffsetMs = action.seekOffsetMs.takeIf { action.hasSeekOffsetMs() }
                newConfigMap.put(
                        buttonInfo,
                        ButtonAction(key, icon, title, iconTintable,
                                iconInk = if (action.hasIconColor()) {
                                    IconInk(action.iconColor, action.iconColorAdapts)
                                } else null,
                                remoteUri = remoteUri,
                                seekOffsetMs = seekOffsetMs,
                                followsPlayer = action.followsPlayer,
                                usePlayerIcon = action.usePlayerIcon,
                                overridesGlyph = !usesLocalTemplate)
                )
            }

            ensureActive()
            // Keep the working assignments available while replacement icons load, then swap
            // the map and its volume policy together.
            volumeStep = actions.volumeStep
            configMap = newConfigMap
            updateListener.value = this@WatchActionConfigProvider
        }
    }

    init {
        rawConfigData.observeForever(rawConfigObserver)
        updateListener.value = this
    }

    /** Stops observing the phone's config LiveData. The owning ViewModel must call this when it
     *  is cleared: [rawConfigData] lives in the @Singleton PhoneConnection, so an un-removed
     *  observeForever would keep this provider (and every decoded icon bitmap in [configMap])
     *  alive for the whole process, one leaked copy per ViewModel recreation. */
    fun destroy() {
        decodeJob?.cancel()
        rawConfigData.removeObserver(rawConfigObserver)
    }
}
