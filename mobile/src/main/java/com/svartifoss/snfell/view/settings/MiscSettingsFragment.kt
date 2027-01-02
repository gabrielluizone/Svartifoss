package com.svartifoss.snfell.view.settings

import androidx.activity.result.IntentSenderRequest
import android.Manifest
import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.text.format.Formatter
import android.os.Build
import android.os.Bundle
import android.os.PersistableBundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.ImageView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.RequiresApi
import androidx.annotation.StringRes
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.Observer
import androidx.lifecycle.lifecycleScope
import androidx.preference.TwoStatePreference
import androidx.preference.ListPreference
import androidx.preference.EditTextPreference
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import com.svartifoss.snfell.NotificationService
import android.content.pm.ApplicationInfo
import com.svartifoss.snfell.BuildConfig
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.NullAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.music.CompanionLink
import com.svartifoss.snfell.music.WatchAudioAccess
import com.svartifoss.snfell.setup.MusicAppsCheckActivity
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.RotaryAction
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.model.AutoStartMode
import com.svartifoss.snfell.config.ConfigBackup
import com.svartifoss.snfell.config.ConfigBackupSection
import com.svartifoss.snfell.config.ConfigImport
import com.svartifoss.snfell.config.DefaultConfigExport
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.buttons.CenterHold
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.review.ReviewPrompt
import com.svartifoss.snfell.update.UpdateGateway
import com.svartifoss.snfell.config.WatchInfoProvider
import com.svartifoss.snfell.config.WatchInfoWithIcons
import com.svartifoss.snfell.music.MusicService
import com.svartifoss.snfell.music.PlaybackNotificationPolicy
import com.svartifoss.snfell.music.PlaylistShortcutStorage
import com.svartifoss.snfell.music.QueueArtworkResolver
import com.svartifoss.snfell.music.StreamingService
import com.svartifoss.snfell.music.StreamingShortcutLinks
import com.svartifoss.snfell.music.StreamingShortcutRoutes
import com.svartifoss.snfell.music.TrackButtonChoices
import com.svartifoss.snfell.music.YouTubeThumbnailFetcher
import com.svartifoss.snfell.di.GlobalConfig
import com.svartifoss.snfell.util.WearableAvailability
import com.svartifoss.snfell.util.launchWithPlayServicesErrorHandling
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.buttonconfig.ActionPickerActivity
import com.svartifoss.snfell.view.credits.CreditsActivity
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.mainactivity.OpeningAnimation
import com.svartifoss.snfell.whatsnew.WhatsNewActivity
import com.svartifoss.snfell.view.settings.dev.buildColorReport
import com.svartifoss.snfell.view.settings.dev.buildControlsReport
import com.svartifoss.snfell.view.settings.dev.buildPhoneReport
import com.svartifoss.snfell.view.settings.dev.buildShortcutReport
import com.svartifoss.snfell.view.settings.dev.buildStorageReport
import com.svartifoss.snfell.view.settings.dev.openScreenOnWatch
import com.svartifoss.snfell.view.settings.dev.previewNotices
import com.svartifoss.snfell.view.settings.dev.previewQuickStart
import com.svartifoss.snfell.view.settings.dev.previewWatch
import com.svartifoss.snfell.view.settings.dev.buildAppearanceResolutionReport
import com.svartifoss.snfell.view.settings.dev.buildDataLayerReport
import com.svartifoss.snfell.view.settings.dev.buildMediaSessionsReport
import com.svartifoss.snfell.view.settings.dev.buildPhoneLogReport
import com.svartifoss.snfell.view.settings.dev.buildThemeSubmissionPreflightReport
import com.svartifoss.snfell.view.settings.dev.buildWatchSnapshotReport
import com.svartifoss.snfell.view.settings.dev.showDevReportDialog
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeAccountActivity
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeAccountRepository
import com.svartifoss.snfell.view.watchface.theme.CommunityThemeAccountState
import com.matejdro.wearutils.logging.LogRetrievalTask
import com.matejdro.wearutils.preferences.compat.PreferenceFragmentCompatEx
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.SvartifossApp
import dagger.android.support.AndroidSupportInjection
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import timber.log.Timber
import javax.inject.Inject


class MiscSettingsFragment : PreferenceFragmentCompatEx() {
    companion object {
        internal const val PREF_DEV_MODE = "developer_mode_enabled"
        internal const val SUPPORTS_RATING_CARD = ReviewPrompt.SUPPORTED
        private const val DEV_CLICKS_REQUIRED = 7

        /** The system hands the audio access over just after it says the watch is linked. */
        private const val ACCESS_SETTLE_MS = 600L

        const val SECTION_GENERAL = "general"
        const val SECTION_WATCH = "watch"
        const val SECTION_AUTOMATION = "automation"
        const val SECTION_APPS = "apps"
        const val SECTION_DATA = "data"
        private const val ARG_SECTION = "settingsSection"
        private const val ARG_HIGHLIGHT_KEY = "settingsHighlightKey"

        private const val DEVELOPER_GITHUB_URL = "https://github.com/gabrielluizone"
        private const val PRIVACY_POLICY_URL =
                "https://gabrielluizone.github.io/Svartifoss/privacy-policy.html"

        /** [highlightKey] scrolls the page to that preference once laid out - set only by the
         *  settings search, so a result lands on the row itself rather than at the top of a page
         *  the user then has to scan. */
        fun newInstance(section: String, highlightKey: String? = null) = MiscSettingsFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_SECTION, section)
                putString(ARG_HIGHLIGHT_KEY, highlightKey)
            }
        }
    }

    private var versionClickCount = 0
    private var devModeEnabled = false
    private var section = SECTION_GENERAL

    @Inject
    lateinit var watchInfoProvider: WatchInfoProvider

    @Inject
    @GlobalConfig
    lateinit var actionConfig: ActionConfig

    private val importConfigLauncher = registerForActivityResult(
            ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let { importConfigFrom(it) } }

    /** Developer-only: writes the document that ships as `res/raw/default_config.json`. Kept apart
     *  from the ordinary backup export, which lives on its own selection screen, because the two
     *  produce the same format and only this one is safe to put inside an APK - see
     *  [DefaultConfigExport]. */
    private val exportDefaultConfigLauncher = registerForActivityResult(
            ActivityResultContracts.CreateDocument("application/json")
    ) { uri -> uri?.let { exportDefaultConfigTo(it) } }

    /** Media access for local-library queue covers - see [QueueArtworkResolver]. Requested from
     *  its own preference row rather than at startup, so the grant dialog appears with the reason
     *  already on screen instead of unprompted on first launch. */
    private val mediaPermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()
    ) { granted ->
        refreshQueueArtworkSummary()
        val context = context ?: return@registerForActivityResult
        Notice.info(context, if (granted) R.string.setting_queue_local_artwork_granted
                else R.string.setting_queue_local_artwork_denied)
    }

    private val centerHoldPicker = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val data = result.data
        val context = context?.applicationContext
        if (result.resultCode != Activity.RESULT_OK || data == null || context == null) {
            return@registerForActivityResult
        }
        val picked = PhoneAction.deserialize<PhoneAction>(context,
                data.getParcelableExtra<PersistableBundle>(ActionPickerActivity.EXTRA_ACTION_BUNDLE))
        CenterHold(context, actionConfig).assign(picked ?: NullAction(context))
        refreshCenterHold()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        section = arguments?.getString(ARG_SECTION) ?: SECTION_GENERAL
        AndroidSupportInjection.inject(this)
        super.onCreate(savedInstanceState)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        watchInfoProvider.observe(viewLifecycleOwner, noWatchBannerObserver)
        consumeHighlightKey()
    }

    /**
     * Scrolls to the preference a search result pointed at, then clears the argument.
     *
     * Clearing matters: the argument would otherwise survive into every later recreation of this
     * page, so rotating the phone after scrolling elsewhere would yank the list back to a row the
     * user had already moved on from. Posted to the list because the categories are only made
     * visible in onCreatePreferences, and scrolling to a row that is still GONE does nothing.
     */
    private fun consumeHighlightKey() {
        val key = arguments?.getString(ARG_HIGHLIGHT_KEY) ?: return
        arguments?.remove(ARG_HIGHLIGHT_KEY)
        listView?.post {
            if (!isAdded) return@post
            findPreference<Preference>(key)?.let(::scrollToAndPulsePreference)
        }
    }

    private var pendingNoWatchBannerJob: Job? = null

    // Every setting on this screen still works and gets saved without a paired watch - it just
    // won't visibly apply on a watch until one connects. This banner only sets that expectation,
    // it never disables anything (see the discussion in MainActivity about not gating navigation
    // on watch presence).
    private val noWatchBannerObserver = Observer<WatchInfoWithIcons?> { info ->
        updateNoWatchBanner()
        findPreference<WatchListsPreviewPreference>("watch_lists_preview")?.watch = info?.watchInfo
    }

    override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
        addPreferencesFromResource(R.xml.settings)

        devModeEnabled = preferenceManager.sharedPreferences?.getBoolean(PREF_DEV_MODE, false) == true

        // Migrations must still run regardless of which settings tab opens first.
        migrateRotarySeekSetting()
        migrateStreamingOpenMode()
        migrateOldAutoStartSetting()
        prepareSection()
        applySectionVisibility()
    }

    private val preparedSections = mutableSetOf<String>()

    private fun prepareSection() {
        if (!preparedSections.add(section)) return
        when (section) {
            SECTION_WATCH -> initNavigationLinks()
            SECTION_APPS -> {
                initYouTubeApiKey()
                initAppsSection()
            }
            SECTION_AUTOMATION -> initAutomationSection()
            SECTION_DATA -> {
                initBackupSection()
                initAboutSection()
                initDevSection()
            }
            else -> {
                initAppearanceSection()
                initCommunityThemesSection()
            }
        }
    }

    /** Keeps the API credential usable without displaying the credential itself in the list. */
    private fun initYouTubeApiKey() {
        val preference = findPreference<EditTextPreference>(
                MiscPreferences.YOUTUBE_DATA_API_KEY.key) ?: return

        fun updateSummary(value: String?) {
            preference.summary = getString(
                    when {
                        !value.isNullOrBlank() -> R.string.setting_youtube_api_key_configured
                        YouTubeThumbnailFetcher.hasBundledKey() ->
                                R.string.setting_youtube_api_key_bundled
                        else -> R.string.setting_youtube_api_key_not_configured
                    })
        }

        updateSummary(preference.text)
        preference.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, value ->
            updateSummary(value?.toString())
            true
        }
    }

    private fun initNavigationLinks() {
        findPreference<Preference>(TrackButtonChoices.PREFERENCE_KEY)?.setOnPreferenceClickListener {
            TrackButtonsDialog.show(requireContext())
            true
        }

        findPreference<Preference>("swipe_gestures_hint")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)?.openControls()
                true
            }

        findPreference<Preference>(MiscPreferences.WEAR_CENTER_LONG_PRESS.key)
                ?.setOnPreferenceClickListener {
            val now = CenterHold(requireContext(), actionConfig).of(actionConfig.getPlayingConfig())
            centerHoldPicker.launch(Intent(requireContext(), ActionPickerActivity::class.java)
                    .putExtra(ActionPickerActivity.EXTRA_HEADING, getString(R.string.gesture_long_press))
                    .putExtra(ActionPickerActivity.EXTRA_INPUT_NAME, getString(R.string.touch_zone_center))
                    .putExtra(ActionPickerActivity.EXTRA_GESTURE, GESTURE_LONG_TAP)
                    .putExtra(ActionPickerActivity.EXTRA_CURRENT_ACTION, now.serialize()))
            true
        }
    }

    /** One action, or what each playback state has when Controls gave them different ones. */
    private fun refreshCenterHold() {
        val row = findPreference<Preference>(MiscPreferences.WEAR_CENTER_LONG_PRESS.key) ?: return
        val hold = CenterHold(requireContext(), actionConfig)
        val playing = hold.of(actionConfig.getPlayingConfig())
        val stopped = hold.of(actionConfig.getStoppedConfig())
        row.summary = if (playing == stopped) playing.title else listOf(
                R.string.controls_state_playing to playing, R.string.controls_state_stopped to stopped
        ).joinToString("\n") { (state, action) -> "${getString(state)}: ${action.title}" }
    }

    fun showSection(newSection: String) {
        section = newSection
        prepareSection()
        applySectionVisibility()
        if (isResumed) refreshSection()
        updateNoWatchBanner()
        listView?.scrollToPosition(0)
    }

    private fun applySectionVisibility() {
        if (preferenceScreen == null) return

        // Section -> categories and the full category list both live in SettingsCatalog, shared
        // with the settings search so a result can be navigated to the page it is actually on.
        val visibleCategories = SettingsCatalog.SETTINGS_SECTIONS[section]
            ?: SettingsCatalog.SETTINGS_SECTIONS.getValue(SECTION_GENERAL)

        SettingsCatalog.SETTINGS_CATEGORIES.forEach { key ->
            findPreference<PreferenceCategory>(key)?.isVisible = key in visibleCategories
        }
        if (!UpdateGateway.SUPPORTS_SELF_UPDATE) {
            // The Play build has no in-app self-updater - Play delivers updates itself - so the
            // whole Updates category is dead weight there (its search rows are dropped too, see
            // SettingsSearchIndex).
            findPreference<PreferenceCategory>("cat_updates")?.isVisible = false
        }
        updateDevModeVisibility()
    }

    private fun updateNoWatchBanner() {
        pendingNoWatchBannerJob?.cancel()
        val banner = findPreference<Preference>("no_watch_banner") ?: return
        if (!noWatchBannerApplies()) {
            banner.isVisible = false
            return
        }
        // The same answer again: taking the row down to put it back would make it blink.
        if (banner.isVisible) return
        // A watch that is just reporting in lands a moment after an answer without one.
        pendingNoWatchBannerJob = lifecycleScope.launch {
            delay(600)
            if (!noWatchBannerApplies()) return@launch
            // "No watch connected" is misleading on a device that has no Data Layer at all: no
            // amount of pairing will help, and the settings below genuinely will never apply. Say
            // which of the two situations it actually is.
            val hasDataLayer = WearableAvailability.isAvailable(requireContext())
            banner.setTitle(
                    if (hasDataLayer) R.string.setting_no_watch_banner
                    else R.string.setting_no_wearable_api_banner)
            banner.setSummary(
                    if (hasDataLayer) R.string.setting_no_watch_banner_description
                    else R.string.setting_no_wearable_api_banner_description)
            banner.isVisible = true
        }
    }

    private fun noWatchBannerApplies(): Boolean = watchInfoProvider.noWatchReported &&
            (section == SECTION_WATCH || section == SECTION_AUTOMATION)

    override fun onDisplayPreferenceDialog(preference: Preference) {
        super.onDisplayPreferenceDialog(preference)
        // Preference dialogs (Theme, ...) inflate with the static theme colors; once the
        // dialog is up, re-tint it with the accent currently on screen.
        view?.post { tintOpenSvtfsPreferenceDialog() }
    }

    private fun initAppearanceSection() {
        findPreference<Preference>("update_check_now")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                UpdateGateway.openUpdateScreen(requireContext())
                true
            }

        if (section == SECTION_GENERAL) {
            findPreference<DescribedListPreference>(PhoneTypeface.KEY)?.let(PhoneTypeface::configure)
        }
        findPreference<ListPreference>(PhoneTheme.KEY)?.let { theme ->
            theme.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, newValue ->
                PhoneTheme.change(newValue as String)
                true
            }
        }
        findPreference<TwoStatePreference>(PhoneTheme.TRUE_BLACK_KEY)?.let { trueBlack ->
            trueBlack.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, newValue ->
                // Stored first, because the new window reads it.
                trueBlack.isChecked = newValue as Boolean
                if (PhoneTheme.isDark(requireContext())) requireActivity().recreate()
                true
            }
        }

        findPreference<ListPreference>(PhoneTheme.DESIGN_KEY)?.let { design ->
            design.isVisible = PhoneTheme.offersSystemColors
            design.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, newValue ->
                // Stored first, as above.
                design.value = newValue as String
                requireActivity().recreate()
                true
            }
        }
        findPreference<TwoStatePreference>(PhoneTheme.SYSTEM_COLORS_KEY)?.let { systemColors ->
            // The second design has them anyway.
            systemColors.isVisible = PhoneTheme.offersSystemColors && !PhoneTheme.isExpressive(requireContext())
            systemColors.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, newValue ->
                // Stored first, as above.
                systemColors.isChecked = newValue as Boolean
                requireActivity().recreate()
                true
            }
            val ownAccent = !PhoneTheme.usesSystemColors(requireContext())
            SettingsSearchTargetResolver.OWN_ACCENT_ROWS.forEach {
                findPreference<Preference>(it)?.isVisible = ownAccent
            }
        }

        findPreference<ListPreference>("app_language")?.let { languagePref ->
            languagePref.summary = "%s"
            languagePref.onPreferenceChangeListener =
                Preference.OnPreferenceChangeListener { _, newValue ->
                    // The preference is written by the framework right after this returns true,
                    // and WatchPreferenceSyncCoordinator picks the change up from there and pushes
                    // it - nothing here needs to talk to the watch itself.
                    AppLanguage.apply(newValue as String)
                    Notice.info(requireContext(), R.string.language_change_watch_notice)
                    true
                }
        }

        val accentPref = findPreference<Preference>("custom_accent_color")
        updateAccentColorSummary(accentPref)
        accentPref?.onPreferenceClickListener = Preference.OnPreferenceClickListener {
            showAccentColorPicker(accentPref)
            true
        }

    }

    private fun updateAccentColorSummary(pref: Preference?) {
        pref ?: return
        val saved = preferenceManager.sharedPreferences?.getString("custom_accent_color", null)
        pref.summary = if (saved != null) {
            getString(R.string.color_picker_current, saved)
        } else {
            getString(R.string.setting_custom_accent_color_description)
        }
        (pref as? ColorDotPreference)?.refreshDot()
    }

    private fun showAccentColorPicker(pref: Preference?) {
        val prefs = preferenceManager.sharedPreferences ?: return

        showSvtfsColorPickerDialog(
                initialColor = parseHexOrDefault(prefs.getString("custom_accent_color", null)),
                onReset = {
                    prefs.edit().remove("custom_accent_color").apply()
                    updateAccentColorSummary(pref)
                    (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)
                        ?.onCustomAccentColorChanged(null)
                },
                onApply = { hex ->
                    prefs.edit().putString("custom_accent_color", hex).apply()
                    updateAccentColorSummary(pref)
                    (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)
                        ?.onCustomAccentColorChanged(hex)
                }
        )
    }

    /** Phone-side app capabilities live together here: streaming link routing, shortcut import,
     * notification-listener access and the per-music-app automatic-launch filter. */
    /** Reflects whether media access is currently granted, so the row states the actual situation
     *  instead of always inviting a grant that may already have happened. */
    private fun refreshQueueArtworkSummary() {
        val preference = findPreference<Preference>("queue_media_permission") ?: return
        val context = context ?: return
        preference.setSummary(
                if (QueueArtworkResolver.hasMediaPermission(context)) {
                    R.string.setting_queue_local_artwork_granted
                } else {
                    R.string.setting_queue_local_artwork_description
                })
    }

    private fun refreshWatchLinks() {
        val context = context ?: return
        findPreference<Preference>("watch_audio_output")?.setSummary(
                if (WatchAudioAccess.isOn(context)) R.string.setting_watch_audio_output_on
                else R.string.setting_watch_audio_output_off)
        findPreference<Preference>("watch_commands_link")?.apply {
            isVisible = CompanionLink.commandsNeedOne(context)
            setSummary(if (CompanionLink.COMMANDS.exists(context)) R.string.setting_watch_commands_link_on
                    else R.string.setting_watch_commands_link_off)
        }
    }

    /** Asks for one [CompanionLink]. Two of them, so an answer finds its question again after the
     *  page was recreated under the system's window. */
    private inner class LinkRequest(private val link: CompanionLink,
            @StringRes private val given: Int, @StringRes private val refused: Int) {
        private val window = registerForActivityResult(
                ActivityResultContracts.StartIntentSenderForResult()) {
            refreshWatchLinks()
            if (Build.VERSION.SDK_INT < 33) view?.postDelayed({
                context?.let { tell(link.exists(it)) }
            }, ACCESS_SETTLE_MS)
        }

        /** Without the permission Android's own window still finds a watch that is not paired yet. */
        private val permission = registerForActivityResult(
                ActivityResultContracts.RequestPermission()) {
            val activity = activity ?: return@registerForActivityResult
            val paired = CompanionLink.paired(activity)
            if (paired.size <= 1) {
                open(paired.firstOrNull()?.address)
            } else {
                AlertDialog.Builder(activity)
                        .setTitle(R.string.setting_watch_audio_output_which)
                        .setItems(paired.map { it.name }.toTypedArray()) { _, which ->
                            open(paired[which].address)
                        }
                        .setNegativeButton(android.R.string.cancel, null)
                        .show()
                        .applySvtfsDialogStyling()
            }
        }

        @RequiresApi(Build.VERSION_CODES.S)
        fun ask() = permission.launch(CompanionLink.PERMISSION)

        private fun open(address: String?) {
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
            link.ask(activity ?: return, address,
                    launch = { window.launch(IntentSenderRequest.Builder(it).build()) },
                    onDone = { linked -> view?.postDelayed({ tell(linked) }, ACCESS_SETTLE_MS) })
        }

        private fun tell(linked: Boolean) {
            val context = context ?: return
            refreshWatchLinks()
            if (linked) Notice.done(context, given) else Notice.info(context, refused)
        }
    }

    private val audioOutputLink = LinkRequest(CompanionLink.AUDIO_OUTPUT,
            R.string.setting_watch_audio_output_given, R.string.setting_watch_audio_output_refused)
    private val commandsLink = LinkRequest(CompanionLink.COMMANDS,
            R.string.setting_watch_commands_link_given, R.string.setting_watch_audio_output_refused)

    private fun changeWatchAudioOutput() {
        if (Build.VERSION.SDK_INT < 35) return
        val activity = activity ?: return
        when {
            WatchAudioAccess.isOn(activity) -> {
                CompanionLink.AUDIO_OUTPUT.remove(activity)
                Notice.info(activity, R.string.setting_watch_audio_output_removed)
                refreshWatchLinks()
            }
            // Linked, with the access itself switched off in the system's settings.
            CompanionLink.AUDIO_OUTPUT.exists(activity) -> try {
                startActivity(WatchAudioAccess.settings(activity))
            } catch (_: ActivityNotFoundException) {
                Notice.error(activity, R.string.setting_notification_access_unavailable)
            }
            else -> audioOutputLink.ask()
        }
    }

    private fun changeWatchCommandsLink() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) return
        val activity = activity ?: return
        if (CompanionLink.COMMANDS.exists(activity)) {
            CompanionLink.COMMANDS.remove(activity)
            Notice.info(activity, R.string.setting_watch_commands_link_removed)
            refreshWatchLinks()
        } else {
            commandsLink.ask()
        }
    }

    private fun openAppDetailsSettings() {
        try {
            startActivity(Intent(
                    Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                    Uri.fromParts("package", requireContext().packageName, null)))
        } catch (_: ActivityNotFoundException) {
            Notice.error(requireContext(), R.string.setting_notification_access_unavailable)
        }
    }

    private fun initAppsSection() {
        findPreference<Preference>("music_apps_check")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), MusicAppsCheckActivity::class.java))
            true
        }

        findPreference<Preference>("playlist_shortcuts")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)?.openSavedShortcuts()
                true
            }

        findPreference<Preference>("streaming_app_routes")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                showStreamingAppRoutes()
                true
            }

        findPreference<Preference>("queue_media_permission")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                if (QueueArtworkResolver.hasMediaPermission(requireContext())) {
                    // Already granted - the only way back from here is the system app settings,
                    // since a granted runtime permission cannot be revoked by the app itself.
                    openAppDetailsSettings()
                } else {
                    mediaPermissionLauncher.launch(QueueArtworkResolver.MEDIA_PERMISSION)
                }
                true
            }

        findPreference<Preference>("watch_audio_output")?.let { row ->
            row.isVisible = WatchAudioAccess.offered(requireContext())
            row.setOnPreferenceClickListener { changeWatchAudioOutput(); true }
        }

        findPreference<Preference>("watch_commands_link")?.setOnPreferenceClickListener {
            changeWatchCommandsLink()
            true
        }

        findPreference<Preference>("notification_access")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                try {
                    startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                } catch (_: ActivityNotFoundException) {
                    Notice.error(requireContext(), R.string.setting_notification_access_unavailable)
                } catch (_: SecurityException) {
                    Notice.error(requireContext(), R.string.setting_notification_access_unavailable)
                }
                true
            }

        findPreference<ListPreference>(PlaybackNotificationPolicy.DURATION_KEY)?.let { duration ->
            val close = findPreference<Preference>(PlaybackNotificationPolicy.CLOSE_KEY)
            val options = linkedMapOf(
                    "3" to getString(R.string.quick_summary_seek, "3"),
                    "10" to getString(R.string.quick_summary_seek, "10"),
                    "30" to getString(R.string.quick_summary_seek, "30"),
                    "60" to getString(R.string.quick_summary_seek, "60"),
                    "300" to getString(R.string.wear_paused_hold_5),
                    "900" to getString(R.string.wear_paused_hold_15),
                    "1800" to getString(R.string.wear_paused_hold_30),
                    "3600" to getString(R.string.wear_paused_hold_60),
                    PlaybackNotificationPolicy.ALWAYS to getString(R.string.quick_sheet_always))
            duration.entries = options.values.toTypedArray()
            duration.entryValues = options.keys.toTypedArray()
            close?.isEnabled = duration.value != PlaybackNotificationPolicy.ALWAYS
            duration.onPreferenceChangeListener = Preference.OnPreferenceChangeListener { _, value ->
                close?.isEnabled = value != PlaybackNotificationPolicy.ALWAYS
                true
            }
        }

        findPreference<Preference>("persistent_notification_settings")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    // The listener no longer starts the music service just to announce access.
                    // Settings can therefore be opened before the very first playback.
                    MusicService.ensurePlaybackChannel(requireContext())
                    Intent(Settings.ACTION_CHANNEL_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
                            .putExtra(Settings.EXTRA_CHANNEL_ID, MusicService.KEY_NOTIFICATION_CHANNEL)
                } else {
                    Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, requireContext().packageName)
                }
                try {
                    startActivity(intent)
                } catch (_: ActivityNotFoundException) {
                    Notice.error(requireContext(), R.string.setting_notification_access_unavailable)
                }
                true
            }
    }

    /** Converts the former boolean into the richer three-way routing preference once. */
    private fun migrateStreamingOpenMode() {
        val sharedPreferences = preferenceManager.sharedPreferences ?: return
        if (sharedPreferences.contains(StreamingShortcutLinks.OPEN_MODE_KEY)) return

        val mode = if (sharedPreferences.getBoolean(
                        StreamingShortcutLinks.PREFER_INSTALLED_APP_KEY,
                        true
                )) {
            StreamingShortcutLinks.OPEN_MODE_APP
        } else {
            StreamingShortcutLinks.OPEN_MODE_DEFAULT
        }
        findPreference<ListPreference>(StreamingShortcutLinks.OPEN_MODE_KEY)?.value = mode
        sharedPreferences.edit()
                .remove(StreamingShortcutLinks.PREFER_INSTALLED_APP_KEY)
                .apply()
    }

    private var appsSummaryJob: Job? = null

    /** Summaries are live because the user may install an app or grant notification access while
     * this fragment is in the background. Package visibility is covered by manifest queries for
     * every service listed in [StreamingService]. */
    private fun refreshAppsSection() {
        if (preferenceScreen == null || !isAdded || view == null || section != SECTION_APPS) return

        // The grant can also be changed from Android's own app settings, so re-read it on every
        // return to this screen rather than only after our own request completes.
        refreshQueueArtworkSummary()

        val app = requireContext().applicationContext
        appsSummaryJob?.cancel()
        appsSummaryJob = viewLifecycleOwner.lifecycleScope.launch {
            val supportedServices = StreamingService.values().filter { it.packageName != null }
            val (installedServices, shortcutCount) = withContext(Dispatchers.IO) {
                val installedServices = supportedServices.filter { service ->
                    val packageName = service.packageName ?: return@filter false
                    try {
                        app.packageManager.getPackageInfo(packageName, 0)
                        true
                    } catch (_: PackageManager.NameNotFoundException) {
                        false
                    } catch (_: SecurityException) {
                        false
                    }
                }
                installedServices to PlaylistShortcutStorage.load(app).size
            }
            findPreference<Preference>("apps_integrations_info")?.summary =
                    if (installedServices.isEmpty()) {
                        getString(R.string.setting_apps_integrations_none)
                    } else {
                        getString(
                                R.string.setting_apps_integrations_installed,
                                installedServices.size,
                                supportedServices.size,
                                installedServices.joinToString(", ") { streamingServiceName(it) }
                        )
                    }

            findPreference<Preference>("playlist_shortcuts")?.summary =
                    resources.getQuantityString(
                            R.plurals.setting_playlist_shortcuts_count,
                            shortcutCount,
                            shortcutCount
                    )
        }

        val selectedRouteCount = StreamingService.values().count { service ->
            service.packageName != null && StreamingShortcutRoutes.selectedPackage(
                    preferenceManager.sharedPreferences ?: return@count false,
                    service
            ) != null
        }
        findPreference<Preference>("streaming_app_routes")?.summary =
                if (selectedRouteCount == 0) {
                    getString(R.string.setting_streaming_app_routes_description)
                } else {
                    resources.getQuantityString(
                            R.plurals.setting_streaming_app_routes_selected,
                            selectedRouteCount,
                            selectedRouteCount
                    )
                }

        findPreference<Preference>("notification_access")?.setSummary(
                if (NotificationService.isEnabled(requireContext())) {
                    R.string.setting_notification_access_enabled
                } else {
                    R.string.setting_notification_access_disabled
                }
        )
    }

    /** Lets each known provider be routed to a compatible installed client independently. */
    private fun showStreamingAppRoutes() {
        val context = requireContext()
        val preferences = preferenceManager.sharedPreferences ?: return
        val services = StreamingService.values().filter { it.packageName != null }
        val labels = services.map { service ->
            val selection = StreamingShortcutRoutes.selectedPackage(preferences, service)
                    ?: getString(R.string.streaming_route_automatic)
            "${streamingServiceName(service)} · $selection"
        }.toTypedArray()
        AlertDialog.Builder(context)
                .setTitle(R.string.setting_streaming_app_routes)
                .setItems(labels) { _, index -> showStreamingAppRoutePicker(services[index]) }
                .show()
    }

    private fun showStreamingAppRoutePicker(service: StreamingService) {
        val context = requireContext()
        val preferences = preferenceManager.sharedPreferences ?: return
        val apps = StreamingShortcutRoutes.availableApps(context, service)
        val selectedPackage = StreamingShortcutRoutes.selectedPackage(preferences, service)
        val options = listOf(
                StreamingShortcutRoutes.App("", getString(R.string.streaming_route_automatic))
        ) + apps
        val checkedIndex = options.indexOfFirst { it.packageName == selectedPackage }
                .takeIf { it >= 0 } ?: 0

        AlertDialog.Builder(context)
                .setTitle(streamingServiceName(service))
                .setSingleChoiceItems(options.map { it.label }.toTypedArray(), checkedIndex) {
                        dialog, index ->
                    val packageName = options[index].packageName
                    preferences.edit().apply {
                        if (packageName.isEmpty()) remove(StreamingShortcutRoutes.preferenceKey(service))
                        else putString(StreamingShortcutRoutes.preferenceKey(service), packageName)
                    }.apply()
                    retransmitShortcutDestinations()
                    refreshAppsSection()
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
    }

    /** Remote URIs are cached in the watch's action and shortcut-list DataItems. */
    private fun retransmitShortcutDestinations(): Boolean {
        try {
            actionConfig.getActionList().retransmit()
            actionConfig.getPlayingConfig().retransmit()
            actionConfig.getStoppedConfig().retransmit()
            PlaylistShortcutStorage.syncToWatch(requireContext())
            return true
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not update shortcut destinations on watch")
            return false
        }
    }

    private fun streamingServiceName(service: StreamingService): String = getString(
            when (service) {
                StreamingService.YOUTUBE_MUSIC -> R.string.playlist_source_yt_music
                StreamingService.SPOTIFY -> R.string.playlist_source_spotify
                StreamingService.DEEZER -> R.string.playlist_source_deezer
                StreamingService.TIDAL -> R.string.playlist_source_tidal
                StreamingService.APPLE_MUSIC -> R.string.playlist_source_apple_music
                StreamingService.AMAZON_MUSIC -> R.string.playlist_source_amazon_music
                StreamingService.SOUNDCLOUD -> R.string.playlist_source_soundcloud
                StreamingService.QOBUZ -> R.string.playlist_source_qobuz
                StreamingService.BANDCAMP -> R.string.playlist_source_bandcamp
                StreamingService.AUDIOMACK -> R.string.playlist_source_audiomack
                StreamingService.MIXCLOUD -> R.string.playlist_source_mixcloud
                StreamingService.PANDORA -> R.string.playlist_source_pandora
                StreamingService.GENERIC -> R.string.playlist_source_link
            }
    )

    private fun initAutomationSection() {
        // AndroidX shows a dialog message in place of the single-choice list. Keep the
        // explanation beside the chosen value so all options remain reachable.
        fun describeList(key: String, description: Int) {
            findPreference<ListPreference>(key)?.summaryProvider =
                    Preference.SummaryProvider<ListPreference> { preference ->
                        listOfNotNull(preference.entry, preference.context.getString(description))
                                .joinToString("\n")
                    }
        }
        describeList(MiscPreferences.WEAR_PAUSED_HOLD.key, R.string.setting_wear_paused_hold_description)
        describeList(MiscPreferences.WEAR_IDLE_AUTO_OPEN.key, R.string.setting_wear_idle_auto_open_description)

        findPreference<Preference>("auto_start_apps_blacklist")?.isEnabled =
                Preferences.getEnum(preferenceManager.sharedPreferences, MiscPreferences.AUTO_START_MODE) != AutoStartMode.OFF

        findPreference<Preference>("auto_start_mode")!!.onPreferenceChangeListener =
                Preference.OnPreferenceChangeListener { _, newValue ->
                    newValue as String
                    val mode = enumValueOf<AutoStartMode>(newValue)
                    findPreference<Preference>("auto_start_apps_blacklist")?.isEnabled = mode != AutoStartMode.OFF

                    NotificationService.updateQuickActionsBinding(
                            requireContext().applicationContext,
                            autoStartEnabledOverride = mode != AutoStartMode.OFF
                    )
                    true
                }
    }

    /**
     * Seeds the three-way rotary preference from the legacy `rotary_seek` boolean the first time
     * this section is opened. [RotaryAction.resolve] already falls back to the boolean at read
     * time, so this is purely so the picker shows the behaviour actually in force instead of its
     * XML default. The legacy key is deliberately left in place: the watch resolves through the
     * same fallback, and deleting it would flip an out-of-date watch back to volume until the new
     * key synced across.
     */
    private fun migrateRotarySeekSetting() {
        val preferences = preferenceManager.sharedPreferences!!
        if (preferences.contains("wear_rotary_action")) {
            return
        }
        val resolved = RotaryAction.resolve(
                null, Preferences.getBoolean(preferences, MiscPreferences.ROTARY_SEEK))
        findPreference<ListPreference>("wear_rotary_action")?.value = resolved.preferenceValue
    }

    private fun migrateOldAutoStartSetting() {
        val preferences = preferenceManager.sharedPreferences!!
        if (preferences.contains("auto_start")) {
            val legacyAutoStart = Preferences.getBoolean(preferences, MiscPreferences.AUTO_START)
            val autoStartMode = if (legacyAutoStart) AutoStartMode.OPEN_APP else AutoStartMode.OFF
            findPreference<ListPreference>("auto_start_mode")?.value = autoStartMode.name
            preferences.edit().remove("auto_start").apply()
        }
    }

    private fun initBackupSection() {
        findPreference<Preference>("exportConfig")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                startActivity(Intent(requireContext(), ConfigBackupSelectionActivity::class.java))
                true
            }

        findPreference<Preference>("importConfig")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                importConfigLauncher.launch(arrayOf("application/json", "*/*"))
                true
            }
    }

    /** The General tab links to the phone-local community identity. */
    private fun initCommunityThemesSection() {
        findPreference<Preference>("community_theme_account")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                startActivity(Intent(requireContext(), CommunityThemeAccountActivity::class.java))
                true
            }
    }

    /** Reflects the Firebase session when returning from the Community account screen. */
    private fun refreshCommunityThemeAccountSummary() {
        val preference = findPreference<Preference>("community_theme_account") ?: return
        preference.setSummary(when (CommunityThemeAccountRepository().state()) {
            CommunityThemeAccountState.GOOGLE ->
                R.string.community_theme_account_settings_google
            CommunityThemeAccountState.ANONYMOUS_LIKES ->
                R.string.community_theme_account_settings_anonymous
            CommunityThemeAccountState.SIGNED_OUT ->
                R.string.community_theme_account_settings_signed_out
        })
    }

    private fun importConfigFrom(uri: Uri) {
        val importedSections: Set<ConfigBackupSection>
        try {
            importedSections = ConfigImport.importFrom(
                    requireContext(), preferenceManager.sharedPreferences!!, uri)
        } catch (e: Exception) {
            Timber.e(e, "Config import failed")
            Notice.error(requireContext(), R.string.import_config_failed)
            return
        }

        // The watch keeps the old buttons until their DataItems are cleared; that waits for the
        // clear before offering the restart (see ConfigImport.clearWatchConfigIfNeeded).
        val appContext = requireContext().applicationContext
        lifecycleScope.launch {
            ConfigImport.clearWatchConfigIfNeeded(appContext, importedSections)

            AlertDialog.Builder(requireContext())
                .setTitle(R.string.import_config_done_title)
                .setMessage(R.string.import_config_done_message)
                .setCancelable(false)
                .setPositiveButton(R.string.action_restart_now) { _, _ -> ConfigImport.restartApp(appContext) }
                .show()
                .applySvtfsDialogStyling(accent = svtfsRuntimeAccent())
        }
    }

    private fun initAboutSection() {
        findPreference<Preference>("privacy_policy")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(PRIVACY_POLICY_URL)))
                true
            }

        findPreference<Preference>("setup_check")?.setOnPreferenceClickListener {
            startActivity(Intent(requireContext(), SetupCheckActivity::class.java))
            true
        }

        findPreference<Preference>("supportButton")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                sendLogs()
                true
            }

        val versionPref = findPreference<Preference>("version")!!
        try {
            versionPref.summary =
                requireActivity().packageManager.getPackageInfo(requireActivity().packageName, 0).versionName
        } catch (ignored: PackageManager.NameNotFoundException) {}

        versionPref.onPreferenceClickListener = Preference.OnPreferenceClickListener {
            handleVersionClick()
            true
        }

        findPreference<Preference>("contactDeveloper")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                contactDeveloper()
                true
            }

        findPreference<Preference>("licenses")!!.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                OpenSourceLicenses.show(requireActivity())
                true
            }

        findPreference<Preference>("credits")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                startActivity(Intent(requireContext(), CreditsActivity::class.java))
                true
            }

        findPreference<Preference>("aboutDeveloper")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                // setCustomTitle rather than setTitle + setIcon: the platform's icon slot is a
                // fixed 32dp badge beside the text, and this is a portrait introducing a name.
                val builder = AlertDialog.Builder(requireContext())
                val titleView = LayoutInflater.from(builder.context)
                        .inflate(R.layout.dialog_title_developer, null)
                titleView.findViewById<ImageView>(R.id.developer_avatar)
                        .setImageDrawable(developerAvatar(builder.context))
                builder.setCustomTitle(titleView)
                        .setMessage(R.string.about_developer_dialog_message)
                        .setPositiveButton(android.R.string.ok, null)
                        .show()
                        .applySvtfsDialogStyling(accent = svtfsRuntimeAccent())
                true
            }

        findPreference<Preference>("developerGithub")?.onPreferenceClickListener =
            Preference.OnPreferenceClickListener {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(DEVELOPER_GITHUB_URL)))
                true
            }
    }

    /**
     * Opens the user's mail app pre-addressed to the developer, with the app version already in the
     * subject so a support mail arrives with the one fact that is always needed.
     *
     * ACTION_SENDTO + a `mailto:` URI rather than ACTION_SEND: it is the only form that resolves to
     * mail clients *only*, so the chooser can't offer to "share" the message to unrelated apps. On
     * a phone with no mail client at all the address is put on the clipboard instead, so the
     * preference is never a dead end.
     */
    private fun contactDeveloper() {
        val address = getString(R.string.contact_developer_email)
        val version = try {
            requireActivity().packageManager
                    .getPackageInfo(requireActivity().packageName, 0).versionName ?: ""
        } catch (ignored: PackageManager.NameNotFoundException) {
            ""
        }

        val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("mailto:$address")).apply {
            putExtra(Intent.EXTRA_SUBJECT, getString(R.string.contact_developer_subject, version))
        }

        try {
            startActivity(Intent.createChooser(intent, getString(R.string.contact_developer_chooser)))
        } catch (ignored: ActivityNotFoundException) {
            val clipboard = requireContext()
                    .getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            clipboard.setPrimaryClip(ClipData.newPlainText(address, address))
            Notice.info(requireContext(), R.string.contact_developer_no_client)
        }
    }

    private fun initDevSection() {
        fun action(key: String, perform: () -> Unit) {
            findPreference<Preference>(key)?.setOnPreferenceClickListener {
                perform()
                true
            }
        }
        findPreference<Preference>("dev_build_info")?.summary = buildShortBuildSummary()
        action("dev_build_info") { showEasterEgg() }
        action("dev_sync_watch") { forceSyncWatchSettings() }
        action("dev_copy_debug_info") { copyDebugInfoToClipboard() }
        action("dev_open_welcome_screen") { WelcomeActivity.preview(requireActivity()) }
        action("dev_preview_opening") { OpeningAnimation().preview(requireActivity(), svtfsRuntimeAccent()) }
        action("dev_preview_guide") { previewQuickStart(requireContext()) }
        action("dev_preview_notes") { startActivity(Intent(requireContext(), WhatsNewActivity::class.java)) }
        action("dev_preview_notices") { previewNotices(requireContext()) }
        action("dev_watch_preview") { previewWatch(requireActivity(), watchInfoProvider.value?.watchInfo, svtfsRuntimeAccent()) }
        action("dev_open_on_watch") { openScreenOnWatch(requireContext(), viewLifecycleOwner.lifecycleScope) }
        action("dev_resend_controls") {
            if (retransmitShortcutDestinations()) Notice.done(requireContext(), R.string.dev_resend_queued)
            else Notice.error(requireContext(), R.string.dev_watch_failed)
        }

        findPreference<Preference>("dev_open_update_screen")?.let { row ->
            // No in-app update screen on the Play build.
            row.isVisible = UpdateGateway.SUPPORTS_SELF_UPDATE
            row.onPreferenceClickListener = Preference.OnPreferenceClickListener {
                UpdateGateway.openUpdateScreen(requireContext())
                true
            }
        }

        findPreference<Preference>("dev_show_rating_card")?.let { row ->
            // The review card is Google Play's, so only the Play build has one to show.
            row.isVisible = ReviewPrompt.SUPPORTED
            row.onPreferenceClickListener = Preference.OnPreferenceClickListener {
                (activity as? AppCompatActivity)?.let(ReviewPrompt::showNow)
                true
            }
        }

        action("dev_export_defaults") { exportDefaultConfigLauncher.launch(DefaultConfigExport.FILE_NAME) }
        action("dev_disable_mode") { disableDevMode() }

        fun report(key: String, read: suspend (Context) -> CharSequence) {
            findPreference<Preference>(key)?.setOnPreferenceClickListener { row ->
                val context = requireContext()
                showDevReportDialog(context, viewLifecycleOwner, row.title ?: key) { read(context) }
                true
            }
        }
        fun diskReport(key: String, read: (Context) -> String) {
            report(key) { context -> withContext(Dispatchers.IO) { read(context) } }
        }
        diskReport("dev_watch_snapshot_inspector", ::buildWatchSnapshotReport)
        report("dev_data_layer_inspector") { buildDataLayerReport(it, watchInfoProvider.value) }
        report("dev_media_sessions_inspector", ::buildMediaSessionsReport)
        diskReport("dev_view_phone_log", ::buildPhoneLogReport)
        diskReport("dev_theme_submission_preflight", ::buildThemeSubmissionPreflightReport)
        diskReport("dev_appearance_resolution_inspector", ::buildAppearanceResolutionReport)
        report("dev_controls_report") { buildControlsReport(it, actionConfig) }
        report("dev_color_report") { buildColorReport(it, svtfsRuntimeAccent()) }
        diskReport("dev_phone_report", ::buildPhoneReport)
        diskReport("dev_storage_report", ::buildStorageReport)
        diskReport("dev_shortcut_report", ::buildShortcutReport)
    }

    /**
     * Writes the defaults snapshot and reports its size.
     *
     * The size is on screen because this file is compiled into the APK and read at every first
     * start, and nothing else would say it had grown until the build was measured.
     */
    private fun exportDefaultConfigTo(uri: Uri) {
        val context = context ?: return
        try {
            val preferences = preferenceManager.sharedPreferences
                    ?: throw IOException("No preference store")
            val json = DefaultConfigExport.build(context, preferences)
            val bytes = json.toString(2).toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(uri)?.use { it.write(bytes) }
                    ?: throw IOException("Could not open output stream")
            Notice.done(context, getString(
                            R.string.dev_export_defaults_done,
                            Formatter.formatShortFileSize(context, bytes.size.toLong())))
        } catch (e: Exception) {
            Timber.e(e, "Default config export failed")
            val reason = e.message
            Notice.error(context, if (reason.isNullOrBlank()) {
                        getString(R.string.export_config_failed)
                    } else {
                        getString(R.string.export_config_failed_detail, reason)
                    })
        }
    }

    private fun disableDevMode() {
        devModeEnabled = false
        versionClickCount = 0
        preferenceManager.sharedPreferences?.edit()?.putBoolean(PREF_DEV_MODE, false)?.apply()
        updateDevModeVisibility()
        Notice.done(requireContext(), R.string.dev_mode_disabled)
    }

    private fun buildShortBuildSummary(): String {
        val versionName = try {
            requireContext().packageManager
                .getPackageInfo(requireContext().packageName, 0).versionName
        } catch (_: PackageManager.NameNotFoundException) {
            "?"
        }
        val buildType = if (isDebugBuild()) "debug" else "release"
        return "v$versionName · ${BuildConfig.FLAVOR} · $buildType · API ${Build.VERSION.SDK_INT}"
    }

    private fun buildFullDebugInfo(): String = buildString {
        val packageInfo = try {
            requireContext().packageManager.getPackageInfo(requireContext().packageName, 0)
        } catch (_: PackageManager.NameNotFoundException) {
            null
        }
        appendLine("Svartifoss ${packageInfo?.versionName ?: "?"} (${formatVersionCode(packageInfo)})")
        appendLine("Flavor: ${BuildConfig.FLAVOR}")
        appendLine("Build type: ${if (isDebugBuild()) "debug" else "release"}")
        appendLine("Package: ${requireContext().packageName}")
        appendLine("Android SDK: ${Build.VERSION.SDK_INT} (${Build.VERSION.RELEASE})")
        appendLine("Device: ${Build.MANUFACTURER} ${Build.BRAND} ${Build.MODEL}")
        appendLine("Developer mode: $devModeEnabled")
    }

    private fun isDebugBuild(): Boolean {
        return (requireContext().applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    private fun formatVersionCode(packageInfo: android.content.pm.PackageInfo?): String {
        packageInfo ?: return "?"
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            packageInfo.longVersionCode.toString()
        } else {
            @Suppress("DEPRECATION")
            packageInfo.versionCode.toString()
        }
    }

    private fun copyDebugInfoToClipboard() {
        val clipboard = requireContext().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText("Svartifoss debug info", buildFullDebugInfo().trim()))
        Notice.done(requireContext(), R.string.dev_copy_debug_info_done)
    }

    private fun forceSyncWatchSettings() {
        lifecycleScope.launchWithPlayServicesErrorHandling(requireContext().applicationContext) {
            (requireContext().applicationContext as SvartifossApp).syncWatchPreferences()
            Notice.done(requireContext(), R.string.dev_sync_watch_done)
        }
    }

    private fun handleVersionClick() {
        if (devModeEnabled) {
            showEasterEgg()
            return
        }

        versionClickCount++
        val remaining = DEV_CLICKS_REQUIRED - versionClickCount

        when {
            versionClickCount >= DEV_CLICKS_REQUIRED -> {
                devModeEnabled = true
                preferenceManager.sharedPreferences?.edit()?.putBoolean(PREF_DEV_MODE, true)?.apply()
                updateDevModeVisibility()
                Notice.done(requireContext(), R.string.dev_mode_unlocked)
                versionClickCount = 0
            }
            remaining <= 3 -> {
                Notice.info(requireContext(), getString(R.string.dev_mode_clicks_remaining, remaining))
            }
        }
    }

    private fun updateDevModeVisibility() {
        findPreference<PreferenceCategory>("cat_developer")?.isVisible =
            devModeEnabled && section == SECTION_DATA
    }

    private fun showEasterEgg() {
        val view = layoutInflater.inflate(R.layout.dialog_svartifoss_easter_egg, null, false)
        AlertDialog.Builder(requireContext())
            .setTitle(R.string.easter_egg_title)
            .setView(view)
            .setPositiveButton(R.string.easter_egg_ok, null)
            .show()
    }

    private fun sendLogs() {
        LogRetrievalTask(activity,
                CommPaths.MESSAGE_SEND_LOGS,
                "gabrielsvafoss@gmail.com",
                "${com.svartifoss.snfell.BuildConfig.APPLICATION_ID}.logs").execute(null as Void?)
    }

    @Deprecated("Deprecated in Java")
    override fun onRequestPermissionsResult(requestCode: Int, permissions: Array<String>, grantResults: IntArray) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (permissions.isNotEmpty() &&
                permissions[0] == Manifest.permission.WRITE_EXTERNAL_STORAGE &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            sendLogs()
        }
    }

    override fun onStart() {
        super.onStart()
        if (parentFragmentManager.findFragmentById(R.id.fragment_container) === this) {
            (activity as? TitledActivity)?.updateActivityTitle(getString(R.string.action_settings))
        }
    }

    override fun onResume() {
        super.onResume()
        refreshSection()
    }

    private fun refreshSection() {
        appsSummaryJob?.cancel()
        when (section) {
            SECTION_APPS -> {
                refreshAppsSection()
                refreshWatchLinks()
            }
            SECTION_WATCH -> refreshCenterHold()
            SECTION_GENERAL -> refreshCommunityThemeAccountSummary()
        }
    }

    override fun onStop() {
        pendingNoWatchBannerJob?.cancel()
        appsSummaryJob?.cancel()
        super.onStop()
    }
}
