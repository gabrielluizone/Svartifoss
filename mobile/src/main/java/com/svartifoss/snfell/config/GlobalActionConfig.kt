package com.svartifoss.snfell.config

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.preference.PreferenceManager
import androidx.lifecycle.Observer
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.config.actionlist.ActionList
import com.svartifoss.snfell.config.actionlist.DiskActionListStorage
import com.svartifoss.snfell.config.actionlist.GlobalActionList
import com.svartifoss.snfell.config.buttons.ButtonConfig
import com.svartifoss.snfell.config.buttons.DiskButtonConfigStorage
import com.svartifoss.snfell.config.buttons.GlobalButtonConfigFactory
import com.svartifoss.snfell.config.buttons.SharedControls
import com.svartifoss.snfell.proto.WatchInfo
import dagger.Lazy
import org.json.JSONObject
import timber.log.Timber
import java.io.File

/**
 * The one copy of the controls and the actions menu, and what fills them the first time.
 *
 * A new install starts from two places. The settings and the look of every layout are the shipped
 * [R.raw.default_config]. The controls and the menu are generated for this phone and this watch
 * ([DefaultConfigGenerator]), because the shipped file is the same for everyone and cannot know
 * which players are installed or which buttons a watch has.
 */
class GlobalActionConfig(private val context: Context,
                         private val watchInfoProvider: WatchInfoProvider,
                         private val defaultConfigGenerator: DefaultConfigGenerator,
                         actionListConfigLazy: Lazy<GlobalActionList>,
                         globalButtonConfigFactory: GlobalButtonConfigFactory) : ActionConfig {

    private val playingConfig by lazy { globalButtonConfigFactory.create(true) }
    private val stoppedConfig by lazy { globalButtonConfigFactory.create(false) }
    private val actionListConfig by lazy { actionListConfigLazy.get() }

    override fun getPlayingConfig(): ButtonConfig = playingConfig
    override fun getStoppedConfig(): ButtonConfig = stoppedConfig
    override fun getActionList(): ActionList = actionListConfig

    private val preferences = PreferenceManager.getDefaultSharedPreferences(context)

    /**
     * Writes whatever is missing straight to disk, before [playingConfig], [stoppedConfig] and
     * [actionListConfig] are first created: each loads its own file as it is built.
     *
     * Only what is missing. One of the three can disappear on its own, since a file this phone can
     * no longer decode is set aside (`BundleFileSerialization`), and an Android upgrade can do that
     * to all of them at once. Neither may cost the person the rest of their setup, so the shipped
     * settings are imported on a phone that has none, never because a button file is gone.
     */
    private fun writeMissingDefaults() {
        val playingMissing = !File(context.filesDir, PLAYING_FILE).exists()
        val stoppedMissing = !File(context.filesDir, STOPPED_FILE).exists()
        val menuMissing = !File(context.filesDir, MENU_FILE).exists()
        if (!playingMissing && !stoppedMissing && !menuMissing) return

        if (!preferences.contains(MiscPreferences.WEAR_SCREEN_FACE.key)) importShippedSettings()

        if (playingMissing) writeScreenButtons(playing = true)
        if (stoppedMissing) writeScreenButtons(playing = false)
        if (menuMissing) {
            DiskActionListStorage(context).saveActions(defaultConfigGenerator.actionMenu())
        }

        // The watch can still hold the assignments a lost file described, and the transmitters
        // send on their own only when it holds none.
        onMainThread {
            if (playingMissing) playingConfig.retransmit()
            if (stoppedMissing) stoppedConfig.retransmit()
            if (menuMissing) actionListConfig.retransmit()
        }
    }

    private fun writeScreenButtons(playing: Boolean) {
        DiskButtonConfigStorage(context, if (playing) PLAYING_SUFFIX else STOPPED_SUFFIX)
                .saveButtons(defaultConfigGenerator.screenButtons(playing).entries)
        preferences.edit().putBoolean(hardwarePendingKey(playing), true).apply()
    }

    private fun importShippedSettings() {
        try {
            val json = context.resources.openRawResource(R.raw.default_config).use {
                JSONObject(it.readBytes().decodeToString())
            }
            ConfigBackup.import(context, preferences, json)
        } catch (e: Exception) {
            // The app still works on the defaults its code declares, so this is a wrong first look
            // rather than a broken install.
            Timber.e(e, "Could not import the shipped settings")
        }
    }

    /**
     * Finishes the defaults the first time a watch says what it has.
     *
     * The buttons cannot be assigned before that, and the icons sent so far were drawn without
     * knowing the watch's density, so all three are sent again.
     */
    private val hardwareDefaultsObserver = object : Observer<WatchInfoWithIcons?> {
        override fun onChanged(value: WatchInfoWithIcons?) {
            val watch = value?.watchInfo ?: return
            watchInfoProvider.removeObserver(this)
            addHardwareDefaults(playingConfig, true, watch)
            addHardwareDefaults(stoppedConfig, false, watch)
            SharedControls(context, this@GlobalActionConfig).follow(playingConfig)
            actionListConfig.retransmit()
        }
    }

    private fun addHardwareDefaults(config: ButtonConfig, playing: Boolean, watch: WatchInfo) {
        val pendingKey = hardwarePendingKey(playing)
        if (!preferences.getBoolean(pendingKey, false)) return
        preferences.edit().remove(pendingKey).apply()
        // Somebody who got to the Controls screen first has already decided.
        if (config.getAllActions().none { it.key.physicalButton }) {
            defaultConfigGenerator.hardwareButtons(playing, watch).forEach { (button, action) ->
                config.saveButtonAction(button, action)
            }
        }
        config.commit()
    }

    private fun onMainThread(work: () -> Unit) {
        Handler(Looper.getMainLooper()).post(work)
    }

    init {
        writeMissingDefaults()
        if (hardwareDefaultsPending(context)) {
            onMainThread { watchInfoProvider.observeForever(hardwareDefaultsObserver) }
        }
    }

    companion object {
        private const val PLAYING_SUFFIX = "_playing"
        private const val STOPPED_SUFFIX = "_stopped"
        private const val PLAYING_FILE = "action_config$PLAYING_SUFFIX"
        private const val STOPPED_FILE = "action_config$STOPPED_SUFFIX"
        private const val MENU_FILE = "actions_list"

        /** Set while a generated set of controls still lacks this watch's own buttons. */
        internal fun hardwarePendingKey(playing: Boolean): String =
                if (playing) "default_hardware_pending_playing" else "default_hardware_pending_stopped"

        private fun hardwareDefaultsPending(context: Context): Boolean {
            val preferences = PreferenceManager.getDefaultSharedPreferences(context)
            return preferences.getBoolean(hardwarePendingKey(true), false) ||
                    preferences.getBoolean(hardwarePendingKey(false), false)
        }

        /**
         * Whether this process has defaults to write or to finish, and so has to build the
         * configuration at start instead of the first time a screen or the service asks for it.
         */
        fun hasPendingDefaults(context: Context): Boolean =
                listOf(PLAYING_FILE, STOPPED_FILE, MENU_FILE)
                        .any { !File(context.filesDir, it).exists() } ||
                        hardwareDefaultsPending(context)
    }
}
