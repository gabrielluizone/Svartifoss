package com.svartifoss.snfell.view.watchface

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.content.res.ColorStateList
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Drawable
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.Parcelable
import android.os.SystemClock
import android.text.SpannableString
import android.text.Spanned
import android.text.style.ForegroundColorSpan
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import androidx.activity.OnBackPressedCallback
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.attachPagerTabs
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat.AccessibilityActionCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.common.AlbumArtSource
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.ArchivedFaces
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.SampledBitmaps
import com.svartifoss.snfell.music.CustomArtworkSource
import com.svartifoss.snfell.music.OnlineArtworkFetcher
import com.svartifoss.snfell.common.FaceScopedPreferences
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.TrackMetadataFields
import com.svartifoss.snfell.databinding.FragmentWatchFaceBinding
import com.svartifoss.snfell.config.WatchInfoProvider
import com.svartifoss.snfell.config.buttons.GlobalButtonConfig
import com.svartifoss.snfell.music.isPlaying
import com.svartifoss.snfell.notifications.AppGlyphStore
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.lookup.OnlineLookup
import com.svartifoss.snfell.view.lookup.OnlineLookupOffer
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import com.svartifoss.snfell.view.settings.SectionNavigationItem
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.sample.SampleCoverButton
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSong
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import com.svartifoss.snfell.view.watchface.sample.nextSample
import com.svartifoss.snfell.view.watchface.home.PreviewCaption
import com.svartifoss.snfell.view.watchface.home.WatchLook
import com.svartifoss.snfell.view.watchface.home.WatchLookThumbnailer
import com.svartifoss.snfell.view.watchface.home.WatchLookTile
import com.svartifoss.snfell.view.watchface.home.WatchLooks
import com.svartifoss.snfell.view.watchface.home.WatchLooksAdapter
import com.svartifoss.snfell.view.watchface.home.WatchTabNavigation
import com.svartifoss.snfell.view.watchface.home.WatchTabPlace
import com.svartifoss.snfell.view.watchface.theme.QuickThemeSwitch
import com.svartifoss.snfell.view.watchface.theme.ThemeFavorites
import com.svartifoss.snfell.view.watchface.theme.ThemeRecency
import com.svartifoss.snfell.view.watchface.theme.WatchThemeProfile
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository
import com.svartifoss.snfell.view.watchface.theme.WatchThemesActivity
import com.svartifoss.snfell.view.watchface.theme.activeQuickThemeKey
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.roundToInt
import timber.log.Timber
import com.svartifoss.snfell.view.NEUTRAL_WATCH_ACCENT
import com.svartifoss.snfell.util.WearableAvailability

private const val PLAYBACK_TICK_INTERVAL_MS = 500L

/** Long enough for a look at another app and back. */
private const val THUMBNAIL_TRIM_DELAY_MS = 4_000L

/** Every face-scoped appearance value can affect the preview. Deriving this listener inventory
 *  from the same registry used by themes/backups prevents a newly added editor from rendering only
 *  after the fragment is reopened. The small suffix contains deliberate global appearance keys. */
private val WATCH_APPEARANCE_PREF_KEYS = FaceScopedPreferences.SCOPED_KEYS + setOf(
    "wear_screen_face",
    "wear_active_custom_theme_id",
    "wear_custom_theme_schema",
    "wear_custom_theme_complete",
    "wear_custom_theme_revision",
    "wear_quick_panel_source",
    "queue_remote_artwork"
)

/**
 * "Watch" tab (the slot the Guide used to occupy - the guide now opens from the toolbar's
 * help button): visual customization of the watch's now-playing screen. A live miniature
 * ([WatchPreviewView]) is docked on top and re-renders on every preference change; below it the
 * tab shows one of two things.
 *
 * **Home** comes first: the themes drawn as pictures by the real preview, and the seven areas with
 * what each one holds. A person who has just installed the app sees what their watch looks like,
 * changes the look by pointing at another one, and sees where everything else lives, without a
 * tutorial and without meeting an editor first. **An area** is one of the existing editor pages,
 * opened from Home in one tap, with the rail of the seven kept for moving sideways and Back (or the
 * arrow before the rail) returning Home. The application-level preference sync coordinator pushes
 * committed changes, so delivery survives this Fragment's lifecycle while the real screen follows
 * the preview.
 *
 * When music is playing on the phone, the miniature shows the *actual* current track - album
 * art, title and artist from the active media session (the same one the mini player uses),
 * plus live playback state: a 500ms ticker (the watch's own position cadence) advances the
 * progress ring and track time, and pausing morphs the preview just like the real face. When
 * nothing is playing it shows one of the sample songs, and the covers by the watch's corner go
 * through them - over a song that plays too, which comes back at the end of a round. The theme
 * strip's pictures are drawn on the same cover.
 */
class WatchFaceFragment : Fragment() {

    companion object {
        private const val STATE_PLACE = "watchTabPlace"
        private const val STATE_HOME_SURFACE = "watchHomeSurface"
        private const val STATE_PREVIEW_PREFERENCE = "selectedWatchPreviewPreference"
        private const val STATE_PAGER_ATTACHED = "watchTabPagerAttached"
        private const val ARG_SECTION = "initialWatchSection"
        private const val ARG_HIGHLIGHT_KEY = "initialWatchHighlightKey"
        private const val HOME_FRAGMENT_TAG = "watchTabHome"
        private const val NEUTRAL_ACCENT = NEUTRAL_WATCH_ACCENT

        /** How long a run of edits is left to settle before the applied theme's picture is redrawn. */
        private const val THUMBNAIL_REFRESH_DELAY_MS = 600L

        /** As long as the Settings tab waits before saying no watch is connected. */
        private const val NO_WATCH_NOTE_DELAY_MS = 600L

        /**
         * Where this process last left the tab. Switching to Controls and back reopens the page
         * someone was on; a new process opens Home. Never persisted: a restart is a fresh start.
         */
        private var lastShownPlace: WatchTabPlace? = null

        /** The seven areas, in the order of the rail and of Home's list. */
        internal val SECTIONS = listOf(
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_STYLE,
                R.string.watch_section_style,
                R.string.watch_section_style_description,
                R.drawable.ic_watch_player
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_BACKGROUND,
                R.string.watch_section_background,
                R.string.watch_section_background_description,
                R.drawable.ic_album
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_COLORS,
                R.string.watch_section_colors,
                R.string.watch_section_colors_description,
                R.drawable.ic_palette
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_TYPOGRAPHY,
                R.string.watch_section_typography,
                R.string.watch_section_typography_description,
                R.drawable.ic_text_fields
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_AOD,
                R.string.watch_section_aod,
                R.string.watch_section_aod_description,
                R.drawable.ic_always_on
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_PANELS,
                R.string.watch_section_panels,
                R.string.watch_section_panels_description,
                R.drawable.ic_quick_actions
            ),
            SectionNavigationItem(
                WatchFacePrefsFragment.SECTION_MINI_BUTTONS,
                R.string.watch_section_mini_buttons,
                R.string.watch_section_mini_buttons_description,
                R.drawable.ic_mini_buttons
            )
        )

        /** Opens straight at [section], scrolled to [highlightKey]. Used by the settings search;
         *  with both null this is the same as the plain constructor. */
        fun newInstance(section: String?, highlightKey: String?) = WatchFaceFragment().apply {
            arguments = Bundle().apply {
                putString(ARG_SECTION, section)
                putString(ARG_HIGHLIGHT_KEY, highlightKey)
            }
        }
    }

    private var _binding: FragmentWatchFaceBinding? = null
    private val binding get() = _binding!!
    private var preview: WatchPreviewView? = null

    /**
     * The enlarged copy, while the full-screen dialog is open.
     *
     * Held so the live feed keeps reaching it: the docked miniature is driven by a media callback
     * and a 500ms ticker, and a full-screen copy that only received a snapshot at open time would
     * freeze its progress ring and stop following the track -- on the screen a person opened
     * precisely to look at it closely.
     */
    private var fullScreenPreview: WatchPreviewView? = null

    /** The large previews of the picture picker, while it is open. */
    private val pickerPreviews = LinkedHashSet<WatchPreviewView>()

    /** Whether something is playing that the previews can show. */
    private var songPlaying = false

    /** Whether a sample song is on show although [songPlaying]. */
    private var sampleOverSong = false

    /** The cover of the song that plays, also while a sample is shown over it. */
    private var songCover: Bitmap? = null

    /** The sample the strip's pictures were last asked for on. */
    private var stripSample: SampleSong? = null

    /** The pile of covers under the enlarged copy, while that is open. */
    private var fullScreenCovers: SampleCoverButton? = null

    /** Every preview currently on screen. Content and surface changes must reach all of them. */
    private fun previews(action: (WatchPreviewView) -> Unit) {
        preview?.let(action)
        fullScreenPreview?.let(action)
    }

    /**
     * Every preview that shows what is playing. The picker's take the same song, icons and watch as
     * the others, but never their screen or value changes: each holds one choice of its own.
     */
    private fun contentPreviews(action: (WatchPreviewView) -> Unit) {
        previews(action)
        pickerPreviews.forEach(action)
    }

    /** How the picture picker keeps its large previews showing what the docked one shows. */
    internal val livePreviews = object : VisualChoiceDialog.LivePreviews {
        override fun attach(preview: WatchPreviewView) {
            this@WatchFaceFragment.preview?.let(preview::copyLiveContentFrom)
            pickerPreviews.add(preview)
        }

        override fun detach(preview: WatchPreviewView) {
            pickerPreviews.remove(preview)
        }
    }
    private var mediaController: MediaController? = null

    /** What the session last said, from its callbacks and [readSession], so a tick asks it nothing. */
    private var playbackState: PlaybackState? = null
    private var trackDurationMs = -1L
    private var mediaCallbackRegistered = false
    private var previewPlayingConfig = true

    /** What is below the preview: Home, or one area. */
    private var place: WatchTabPlace = WatchTabPlace.Home

    /** The area the pager is on, kept while Home hides it so it reopens where it was. */
    private var pagerSection = SECTIONS.first().key

    /** Whether the pager has its pages yet. They are created the first time an area opens, so
     *  opening the tab on Home builds one preference page, not two. */
    private var pagerAttached = false

    /** The section whose page is on screen: the Home page or the open area's. */
    private val activeSection: String
        get() = when (val current = place) {
            WatchTabPlace.Home -> WatchFacePrefsFragment.SECTION_HOME
            is WatchTabPlace.Area -> current.section
        }

    private var selectedPreviewPreference: String? = null
    private var homeSurface = PreviewSurface.PLAYER
    private var pendingHighlightKey: String? = null
    private var requestedSection: String? = null
    private var restoredFromState = false
    private var miniButtonsLoadJob: Job? = null
    private var tabMediator: TabLayoutMediator? = null
    private val themeRepository by lazy(LazyThreadSafetyMode.NONE) {
        WatchThemeRepository(requireContext())
    }
    private val defaultPrefs: SharedPreferences
        get() = PreferenceManager.getDefaultSharedPreferences(requireContext())
    private val themeManagerLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == Activity.RESULT_OK) onThemeLibraryChanged()
    }

    /** Back in an area returns Home; on Home it does what Back did before this tab had levels. */
    private val backToHome = object : OnBackPressedCallback(false) {
        override fun handleOnBackPressed() {
            showHome()
        }
    }

    // --- The theme strip on Home ---
    private var thumbnailer: WatchLookThumbnailer? = null
    private var looksAdapter: WatchLooksAdapter? = null
    /** The strip's list as Home last bound it; the adapter moves with it if the row is rebuilt. */
    private var looksList: RecyclerView? = null
    private var looksListState: Parcelable? = null
    private var looksScrolledToApplied = false
    /** When each theme was last worn, as it stood when the strip came into view. */
    private var themesLastUsed: Map<String, Long> = emptyMap()
    private var thumbnailArtwork: Bitmap? = null
    private var artworkReleased = false
    private val activeThumbnailRefresh = Runnable { redrawActiveThumbnail() }

    /** The wait before [updateNoWatchNote] shows its line. */
    private var noWatchNoteJob: Job? = null

    /** The theme's name under the preview, read when the theme changes rather than per touch. */
    private var captionThemeName: String = ""

    /** The question [offerTrackDetailsLookup] asks, while it is on screen. */
    private var trackDetailsQuestion: AlertDialog? = null

    /**
     * Re-reads the active theme after something outside this tab changed it.
     *
     * This tab's own preference listener is unregistered while another Activity is in front, so a
     * theme applied from the themes screen - or from the toolbar's community-gallery shortcut,
     * which opens the same gallery without going through this tab at all - lands while nothing
     * here is listening. Without this the caption, the strip and the miniature keep showing the
     * previous theme until the user happens to touch a setting.
     */
    internal fun onThemeLibraryChanged() {
        if (_binding == null) return
        refreshCaptionName()
        previews { it.refresh() }
        // A saved theme can have been edited, renamed or deleted there, so every picture is
        // suspect, not only the applied one.
        thumbnailer?.invalidateAll()
        refreshLooks()
        looksAdapter?.redrawAll()
    }

    private val pageCallback = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            val nextSection = SECTIONS[position].key
            val sectionChanged = pagerSection != nextSection
            pagerSection = nextSection
            // The pager also reports a position when its pages are attached behind Home, after a
            // rotation; that must not open an area by itself.
            if (place !is WatchTabPlace.Area) return
            place = WatchTabPlace.Area(nextSection)
            lastShownPlace = place
            if (sectionChanged) selectedPreviewPreference = null
            previews { it.showSection(nextSection) }
            if (!sectionChanged) {
                selectedPreviewPreference?.let { key -> previews { it.showPreference(key) } }
            }
        }
    }

    private val previewLayoutListener = View.OnLayoutChangeListener {
            _, left, top, right, bottom, _, _, _, _ ->
        resizePreview(right - left, bottom - top)
    }

    private val tickHandler = Handler(Looper.getMainLooper())
    private val playbackTick = object : Runnable {
        override fun run() {
            pushPlayback()
            if (playbackState?.isPlaying() == true) {
                tickHandler.postDelayed(this, PLAYBACK_TICK_INTERVAL_MS)
            }
        }
    }

    /** The process lives on with the music, so the theme strip must not keep all its pictures. */
    private val trimThumbnails = Runnable {
        thumbnailer?.trim()
        artworkReleased = thumbnailArtwork != null
        thumbnailArtwork = null
        songCover = null
        customBackdrop = null
        customBackdropKey = null
        contentPreviews { it.releaseArtwork() }
        _binding?.watchPreviewCover?.show(null, null, "")
    }

    private val prefListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == QuickThemeSwitch.SHOW_ARCHIVED_PREF || key == MiscPreferences.WEAR_FAVORITE_THEMES.key ||
                key == MiscPreferences.WEAR_FAVORITE_THEMES_ORDER.key) {
            refreshLooks()
            return@OnSharedPreferenceChangeListener
        }
        // Appearance keys are stored scoped per face ("<baseKey>@<face>"); map back to the base
        // key so the preview surface routing and the appearance filter still match.
        val baseKey = key?.substringBefore(FaceScopedPreferences.SCOPE_SEPARATOR)
        if (baseKey != null && baseKey in WATCH_APPEARANCE_PREF_KEYS) {
            if (baseKey == "wear_quick_panel_source") {
                context?.applicationContext?.let { appContext ->
                    NotificationService.updateQuickActionsBinding(appContext)
                }
            }
            if (changedAppearance.add(baseKey)) tickHandler.post(showAppearanceChanges)
        }
    }

    /** What the edit being told has changed so far. Android names its settings one by one, and a
     *  theme or a reset changes hundreds. */
    private val changedAppearance = PendingAppearanceChanges()

    /** Shows a whole edit at once, right after its last setting has been named. */
    private val showAppearanceChanges = Runnable {
        val changed = changedAppearance.take()
        if (_binding == null) return@Runnable
        // Switching the face changes every scoped value at once - refresh the whole preview so
        // it re-reads the new face's configuration, not just the one key that changed.
        val (theme, settings) = changed.partition {
            it == "wear_screen_face" || it.startsWith("wear_custom_theme_") ||
                    it == "wear_active_custom_theme_id"
        }
        if (theme.isNotEmpty()) {
            preview?.refresh()
            refreshCaptionName()
            refreshLooks()
        } else {
            preview?.refreshAfter(settings)
        }
        if (settings.isNotEmpty()) {
            // The applied theme's picture shows these values. Redrawn once the edits settle
            // rather than on each one, since a slider can write many in a second.
            tickHandler.removeCallbacks(activeThumbnailRefresh)
            tickHandler.postDelayed(activeThumbnailRefresh, THUMBNAIL_REFRESH_DELAY_MS)
        }
    }

    /** Loads the user's configured mini buttons (their real icons) off the main thread and
     *  hands them to the preview. Re-run on start so a change made in the Playing-controls tab
     *  is reflected when the user comes back here. */
    private fun loadMiniButtons() {
        val context = context?.applicationContext ?: return
        val playing = previewPlayingConfig
        miniButtonsLoadJob?.cancel()
        miniButtonsLoadJob = viewLifecycleOwner.lifecycleScope.launch {
            val icons = withContext(Dispatchers.IO) {
                MiniButtonIconLoader.loadConfiguredIcons(context, playing)
            }
            // A media-state callback may have switched configs while this disk read was running.
            if (playing == previewPlayingConfig) {
                contentPreviews { it.setButtonIcons(icons) }
                // The pictures in the theme strip and the pickers are the same watch.
                if (thumbnailer?.setButtonIcons(icons) == true) looksAdapter?.redrawAll()
            }
        }
    }

    private val mediaCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            pushNowPlaying(metadata)
            pushPlayback()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            playbackState = state
            restartPlaybackTicker()
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentWatchFaceBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        preview = binding.watchPreview
        preview?.onSurfaceChanged = { renderCaption() }
        restoredFromState = savedInstanceState != null

        val rawRequestedSection = arguments?.getString(ARG_SECTION)
            ?.takeIf { requested -> SECTIONS.any { it.key == requested } }
        val rawHighlightKey = arguments?.getString(ARG_HIGHLIGHT_KEY)
        val searchTarget = if (savedInstanceState == null &&
                rawRequestedSection != null && rawHighlightKey != null) {
            resolveSearchTarget(rawRequestedSection, rawHighlightKey)
        } else {
            SearchTarget(rawRequestedSection, rawHighlightKey, redirected = false)
        }
        requestedSection = searchTarget.section
        pendingHighlightKey = searchTarget.key
        selectedPreviewPreference = savedInstanceState?.getString(STATE_PREVIEW_PREFERENCE)
        val savedScreen = savedInstanceState?.getString(STATE_HOME_SURFACE)
        homeSurface = PreviewSurface.entries.firstOrNull { it.name == savedScreen }
                ?: PreviewSurface.PLAYER

        place = WatchTabNavigation.resolve(
                restored = WatchTabNavigation.decode(savedInstanceState?.getString(STATE_PLACE)),
                searchSection = requestedSection.takeIf { savedInstanceState == null },
                lastShown = lastShownPlace,
                sections = SECTIONS.map { it.key })

        binding.watchPager.registerOnPageChangeCallback(pageCallback)
        binding.watchEditorHome.setOnClickListener { showHome() }
        requireActivity().onBackPressedDispatcher.addCallback(viewLifecycleOwner, backToHome)
        setUpThemeStrip()
        FaceResetMigrationPrompt.attach(this)

        if (searchTarget.redirected) {
            Notice.info(requireContext(), R.string.settings_search_prerequisite)
        }
        binding.root.addOnLayoutChangeListener(previewLayoutListener)
        binding.watchPreviewPrevious.setOnClickListener { stepHomePreview(-1) }
        binding.watchPreviewNext.setOnClickListener { stepHomePreview(1) }
        bindPreviewSwipe()
        // The horizontal drag over the preview already switches sections, so this is a click
        // rather than any other gesture: the two do not compete, and a tap on something that
        // looks like a watch reads as "show me this properly".
        binding.watchPreview.isClickable = true
        binding.watchPreview.isFocusable = true
        binding.watchPreview.setOnClickListener { openFullScreenPreview() }
        ViewCompat.replaceAccessibilityAction(
                binding.watchPreview,
                AccessibilityActionCompat.ACTION_CLICK,
                getString(R.string.watch_preview_expand),
                null)
        bindCovers(binding.watchPreviewCover)
        tintNavigation()
        refreshCaptionName()

        // The pages a rotation restored have to be handed back to their adapter even when Home is
        // in front, or they would sit in the fragment manager with nowhere to go.
        if (savedInstanceState?.getBoolean(STATE_PAGER_ATTACHED) == true) attachPager()
        when (val opening = place) {
            WatchTabPlace.Home -> showHome(opening = true)
            is WatchTabPlace.Area -> openArea(opening.section, opening = true)
        }

        (activity as? MainActivity)?.activeMediaSession()?.observe(viewLifecycleOwner) { resource ->
            bindMediaController(resource?.data)
        }
        (activity as? MainActivity)?.connectedWatchInfo()?.observe(viewLifecycleOwner) { info ->
            val watch = info?.watchInfo
            val round = watch?.roundWatch
            val width = watch?.displayWidth ?: 0
            val height = watch?.displayHeight ?: 0
            val density = watch?.displayDensity ?: 1f
            contentPreviews { it.setDeviceProfile(round, width, height, density) }
            if (thumbnailer?.setDeviceProfile(round, width, height, density) == true) {
                looksAdapter?.redrawAll()
            }
            updateNoWatchNote()
        }
        GlobalButtonConfig.playingConfigSaved.observe(viewLifecycleOwner) {
            if (previewPlayingConfig) loadMiniButtons()
        }
        GlobalButtonConfig.stoppedConfigSaved.observe(viewLifecycleOwner) {
            if (!previewPlayingConfig) loadMiniButtons()
        }
    }

    // ------------------------------------------------------------------ Home and the areas

    /**
     * Shows Home below the preview.
     *
     * On a return from an editor, keep the screen the user was browsing on Home.
     * A restored preference takes precedence while the tab is being built.
     */
    private fun showHome(opening: Boolean = false) {
        if (_binding == null) return
        place = WatchTabPlace.Home
        lastShownPlace = place
        ensureHomePage()
        binding.watchEditorContainer.isVisible = false
        binding.watchHomeContainer.isVisible = true
        setPreviewNavigationVisible(true)
        (activity as? MainActivity)?.showTabs(true, animate = !opening)
        backToHome.isEnabled = false
        if (!opening) selectedPreviewPreference = null
        previews { it.showPreviewSurface(homeSurface) }
        selectedPreviewPreference?.let { key -> previews { it.showPreference(key) } }
        renderCaption()
    }

    /** Opens the area [section], from Home's list, a search result or a restored state. */
    internal fun openArea(section: String, opening: Boolean = false) {
        if (_binding == null) return
        val index = SECTIONS.indexOfFirst { it.key == section }
        if (index < 0) return
        place = WatchTabPlace.Area(section)
        lastShownPlace = place
        attachPager()
        pagerSection = section
        binding.watchPager.setCurrentItem(index, false)
        binding.watchHomeContainer.isVisible = false
        binding.watchEditorContainer.isVisible = true
        setPreviewNavigationVisible(false)
        (activity as? MainActivity)?.showTabs(false, animate = !opening)
        backToHome.isEnabled = true
        if (!opening) selectedPreviewPreference = null
        previews { it.showSection(section) }
        selectedPreviewPreference?.let { key -> previews { it.showPreference(key) } }
        renderCaption()
    }

    /**
     * Says so under the preview while no watch has reported in. Every change still shows on the
     * phone, and without this nothing explained why the wrist never followed.
     *
     * After the same short wait as the Settings tab's banner: the provider publishes nothing until
     * its first Data Layer read, and a connected watch's info can land a moment after that. A line
     * that is already up stays up, or it would blink at every answer that says the same.
     */
    private fun updateNoWatchNote() {
        noWatchNoteJob?.cancel()
        val note = _binding?.watchNoWatchNote ?: return
        val provider = (activity as? MainActivity)?.connectedWatchInfo() as? WatchInfoProvider
        if (provider?.noWatchReported != true) {
            note.isVisible = false
            return
        }
        if (note.isVisible) return
        noWatchNoteJob = viewLifecycleOwner.lifecycleScope.launch {
            delay(NO_WATCH_NOTE_DELAY_MS)
            if (!provider.noWatchReported) return@launch
            val shown = _binding?.watchNoWatchNote ?: return@launch
            // On a phone with no Data Layer at all, pairing would never help: say which it is.
            shown.setText(if (WearableAvailability.isAvailable(shown.context)) {
                R.string.setting_no_watch_banner
            } else {
                R.string.setting_no_wearable_api_banner
            })
            shown.isVisible = true
        }
    }

    /** Creates Home's preference page the first time Home is shown; a rotation restores it. */
    private fun ensureHomePage() {
        if (childFragmentManager.findFragmentByTag(HOME_FRAGMENT_TAG) != null) return
        childFragmentManager.beginTransaction()
                .setReorderingAllowed(true)
                .replace(
                        R.id.watch_home_container,
                        WatchFacePrefsFragment.newInstance(WatchFacePrefsFragment.SECTION_HOME),
                        HOME_FRAGMENT_TAG)
                .commitNow()
    }

    /**
     * Gives the pager its seven pages, once.
     *
     * Deferred until an area first opens, so a tab that opens on Home builds one preference page
     * rather than two. ViewPager2 keeps the state it restored until it has an adapter, so attaching
     * late still brings back the pages and the position a rotation saved.
     */
    private fun attachPager() {
        if (pagerAttached || _binding == null) return
        pagerAttached = true
        binding.watchPager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = SECTIONS.size

            override fun createFragment(position: Int): Fragment {
                val section = SECTIONS[position].key
                val highlight = pendingHighlightKey?.takeIf {
                    !restoredFromState && section == requestedSection
                }
                if (highlight != null) pendingHighlightKey = null
                return WatchFacePrefsFragment.newInstance(section, highlight)
            }
        }
        tabMediator = attachPagerTabs(binding.watchTabs, binding.watchPager) { tab, position ->
            tab.setText(SECTIONS[position].title)
        }
        tintNavigation()
    }

    // ------------------------------------------------------------------ the theme strip

    private fun setUpThemeStrip() {
        val pictures = WatchLookThumbnailer(requireContext())
        thumbnailer = pictures
        looksAdapter = WatchLooksAdapter(
                thumbnailer = pictures,
                profileFor = ::profileForLook,
                onPick = ::onLookPicked,
                onFavorite = ::toggleFavoriteLook)
        looksScrolledToApplied = false
        refreshLooks()
    }

    /**
     * Hands the strip to the list Home has just bound, carrying its scroll position over when the
     * row was rebuilt. On first load the active theme lines up under the live preview.
     */
    internal fun showLooksIn(list: RecyclerView, accent: Int, surface: Int, background: Int) {
        val adapter = looksAdapter ?: return
        if (looksList !== list) {
            looksList?.layoutManager?.onSaveInstanceState()?.let { looksListState = it }
            looksList?.let { thumbnailer?.stopTracking(it) }
            looksList?.adapter = null
            looksList = list
            thumbnailer?.trackScroll(list)
        }
        if (list.layoutManager == null) {
            list.layoutManager = LinearLayoutManager(list.context, RecyclerView.HORIZONTAL, false)
        }
        adapter.setColors(accent, surface, background)
        if (list.adapter !== adapter) list.adapter = adapter
        val saved = looksListState
        if (saved != null) {
            looksListState = null
            list.layoutManager?.onRestoreInstanceState(saved)
        } else if (!looksScrolledToApplied) {
            looksScrolledToApplied = true
            val applied = adapter.appliedIndex
            if (applied > 0) list.doOnLayout { revealApplied(list, applied) }
        }
    }

    /** Show neighbours on both sides where possible. The layout manager clamps the first
     * and last few positions at the ends of the strip, including in right-to-left layouts. */
    private fun revealApplied(list: RecyclerView, applied: Int) {
        if (looksList !== list) return
        val manager = list.layoutManager as? LinearLayoutManager ?: return
        val tileWidth = list.getChildAt(0)?.width ?: return
        val room = list.width - list.paddingStart - list.paddingEnd - tileWidth
        manager.scrollToPositionWithOffset(applied, room.coerceAtLeast(0) / 2)
    }

    private fun refreshLooks() {
        val adapter = looksAdapter ?: return
        val prefs = defaultPrefs
        adapter.submit(WatchLooks.build(
                profiles = themeRepository.load(),
                allowedFaces = ThemeAppearance.ALLOWED_BASE_FACES,
                archivedFaces = ArchivedFaces.KEYS,
                showArchived = prefs.getBoolean(QuickThemeSwitch.SHOW_ARCHIVED_PREF, false),
                active = ThemeAppearance.resolve(prefs),
                favorites = ThemeFavorites(prefs).ordered(themesLastUsed)))
    }

    /**
     * The look to draw for a tile, read when its turn to be drawn comes.
     *
     * The applied theme is drawn from the live values, including edits not yet captured into a
     * saved theme, so its picture matches the preview above it; any other saved theme from the
     * library; a built-in layout from the values the user has given it, which is what applying it
     * gives.
     */
    private fun profileForLook(look: WatchLook): WatchThemeProfile? {
        if (_binding == null) return null
        val prefs = defaultPrefs
        val active = ThemeAppearance.resolve(prefs)
        return when (look) {
            is WatchLook.BuiltIn ->
                themeRepository.previewProfile(prefs, AppearanceContext.BuiltIn(look.face))
            is WatchLook.Saved ->
                if ((active as? AppearanceContext.Custom)?.themeId == look.profile.id) {
                    themeRepository.previewProfile(prefs, active)
                } else {
                    look.profile
                }
            WatchLook.Community -> null
        }
    }

    /**
     * The renderer a style picker draws its grid with: this tab's, because it already holds the
     * cover that is playing and the shape of the connected watch.
     */
    internal fun choicePictures(): WatchLookThumbnailer? = thumbnailer

    /** A renderer of its own for larger pictures, which whoever asked releases. */
    internal fun lookPictures(sizeDp: Float): WatchLookThumbnailer? =
            thumbnailer?.another(requireContext(), sizeDp)

    private fun redrawActiveThumbnail() {
        if (_binding == null) return
        val key = activeQuickThemeKey(ThemeAppearance.resolve(defaultPrefs))
        thumbnailer?.invalidate(key)
        looksAdapter?.redraw(key)
    }

    /** The strip follows the change by itself: [prefListener] hears it, Undo's included. */
    private fun toggleFavoriteLook(tile: WatchLookTile) {
        val context = context ?: return
        val look = tile.look
        val name = when (look) {
            is WatchLook.BuiltIn -> WatchThemeRepository.displayNameForFace(context, look.face)
            is WatchLook.Saved -> look.profile.name
            WatchLook.Community -> return
        }
        ThemeFavorites(defaultPrefs).toggle(
                context, look.key, favorite = !tile.favorite, name = name,
                picture = thumbnailer?.picture(look.key))
    }

    private fun onLookPicked(tile: WatchLookTile) {
        val look = tile.look
        if (look is WatchLook.Community) {
            openCommunityGallery()
            return
        }
        if (tile.applied) return
        val context = context ?: return
        val prefs = defaultPrefs
        val previous = activeQuickThemeKey(ThemeAppearance.resolve(prefs))
        // Captures the saved theme being left before applying, so edits made to it a moment ago
        // are kept in it rather than overwritten - see QuickThemeSwitch.apply.
        val name = QuickThemeSwitch.apply(context, prefs, look.key)
        if (name == null) {
            Notice.error(context, R.string.watch_theme_apply_error)
            return
        }
        showApplied(context, name, undoKey = previous)
    }

    /**
     * Says what was applied, with Undo. Applying is one tap and nothing asks first, so the way back
     * has to be just as close: Undo re-applies the theme that was in use, its own edits included,
     * since applying captured them.
     */
    private fun showApplied(context: Context, name: String, undoKey: String?) {
        Notice.done(context, context.getString(R.string.watch_theme_apply_success, name),
                action = undoKey?.let { key ->
                    Notice.Action(R.string.quick_panel_editor_undo) { undoApply(it, key) }
                })
    }

    /** Uses nothing of this page, which is gone when Undo is pressed on another tab. */
    private fun undoApply(context: Context, key: String) {
        val name = QuickThemeSwitch.apply(context, PreferenceManager.getDefaultSharedPreferences(context), key)
        if (name == null) {
            Notice.error(context, R.string.watch_theme_apply_error)
            return
        }
        showApplied(context, name, undoKey = null)
    }

    internal fun openThemeLibrary() {
        val context = context ?: return
        // Persist any edits made in the shared Watch editor before the manager reads its
        // phone-local library. Only the resulting Apply action is synchronized to Wear.
        themeRepository.captureActive(defaultPrefs)
        themeManagerLauncher.launch(Intent(context, WatchThemesActivity::class.java))
    }

    private fun openCommunityGallery() {
        (activity as? MainActivity)?.openCommunityGallery()
    }

    // ------------------------------------------------------------------ caption

    /** Reads the applied theme's name; called when the theme may have changed. */
    private fun refreshCaptionName() {
        if (_binding == null || !isAdded) return
        val prefs = defaultPrefs
        val appearance = ThemeAppearance.resolve(prefs)
        captionThemeName = when (appearance) {
            is AppearanceContext.Custom ->
                themeRepository.activeProfile(prefs)?.name
                        ?: getString(R.string.watch_theme_unknown_name)
            is AppearanceContext.BuiltIn ->
                WatchThemeRepository.displayNameForFace(requireContext(), appearance.baseFace)
        }
        renderCaption()
        offerTrackDetailsLookup(appearance.baseFace)
    }

    /**
     * Asks, once, whether the online lookup may fill in the Metadata layout.
     *
     * The layout draws a row for what it knows and nothing for what it does not, so with the lookup
     * off there is simply no label and no release date, and nothing on the watch says why. Asked
     * from here because this runs for every way the layout can arrive: picked on Home or on the
     * Player page, applied with a theme or from the gallery, or chosen on the watch and seen the
     * next time this tab opens. The switch itself stays on the Player page, under the table's chips.
     */
    private fun offerTrackDetailsLookup(face: String) {
        val context = context ?: return
        if (face != TrackMetadataFields.FACE || trackDetailsQuestion?.isShowing == true ||
                !OnlineLookup.TRACK_DETAILS.isOffered(context)) return
        trackDetailsQuestion = OnlineLookupOffer.ask(context, OnlineLookup.TRACK_DETAILS) {
            childFragmentManager.fragments.filterIsInstance<WatchFacePrefsFragment>()
                    .forEach { it.onTrackDetailsLookupChanged() }
        }
    }

    /**
     * Names what is being edited under the preview: the theme, and the screen the preview has
     * switched to when that is not the player. The theme's name is on screen wherever something is
     * edited, because every edit lands in that theme and nothing else said so.
     */
    private fun renderCaption() {
        val caption = _binding?.watchPreviewCaption ?: return
        val name = captionThemeName
        val surface = binding.watchPreview.currentSurface
        val suffix = if (place == WatchTabPlace.Home) {
            binding.watchPreviewPrevious.contentDescription =
                    getString(PreviewCaption.labelRes(PreviewCaption.adjacent(surface, -1)))
            binding.watchPreviewNext.contentDescription =
                    getString(PreviewCaption.labelRes(PreviewCaption.adjacent(surface, 1)))
            getString(PreviewCaption.labelRes(surface))
        } else {
            PreviewCaption.suffixRes(surface)?.let(::getString)
        }
        if (suffix == null) {
            caption.contentDescription = null
            caption.text = name
            return
        }
        val joined = getString(R.string.watch_theme_custom_subtitle_authored, name, suffix)
        caption.contentDescription = if (place == WatchTabPlace.Home) {
            getString(R.string.watch_theme_custom_subtitle_authored,
                    getString(R.string.watch_theme_customize), joined)
        } else null
        val start = joined.lastIndexOf(suffix)
        caption.text = SpannableString(joined).apply {
            if (start >= 0) {
                setSpan(
                        ForegroundColorSpan(ContextCompat.getColor(
                                requireContext(), R.color.svtfs_text_secondary)),
                        start, start + suffix.length, Spanned.SPAN_EXCLUSIVE_EXCLUSIVE)
            }
        }
    }

    /**
     * Conditional rows remain searchable, but opening an invisible result would look broken.
     * Redirect to the choice that reveals it without changing any saved value on the user's behalf.
     */
    private fun resolveSearchTarget(section: String, key: String): SearchTarget {
        val rawPrefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val store = FaceScopedPreferenceDataStore(rawPrefs)
        val target = WatchSearchTargetResolver.resolve(
            section = section,
            key = key,
            readString = { preferenceKey, default ->
                store.getString(preferenceKey, default) ?: default
            },
            readBoolean = { preferenceKey, default ->
                store.getBoolean(preferenceKey, default)
            }
        )
        return SearchTarget(target.section, target.key, target.redirected)
    }

    /**
     * Tells the preview which panel the Panels editor has open.
     *
     * Its two page-wide controls sit above the tab rail and belong to no single surface, so the
     * preview cannot route them from the key alone. See `WatchPreviewView.setPanelEditorSurface`.
     */
    internal fun onPanelEditorTarget(section: String, surface: WatchPreviewView.PreviewSurface) {
        if (_binding == null || activeSection != section) return
        previews { it.setPanelEditorSurface(surface) }
    }

    /** Called only by the currently visible preference page. Candidate values let List/Switch
     *  choices paint before Android persists them; the shared-preference callback then replaces
     *  that transient state with the committed value. */
    internal fun onWatchPreferenceInteraction(
        section: String,
        key: String,
        candidateValue: Any?
    ) {
        if (_binding == null || activeSection != section) return
        selectedPreviewPreference = key
        // The source and the file it points at are two separate edits, and the miniature has to
        // answer both - so this runs for any interaction rather than being keyed to one row.
        refreshCustomBackdrop()
        previews { it.showPreference(key, candidateValue) }
    }

    /** WatchInfo may have arrived only once, long before this dialog had a view. */
    private fun openFullScreenPreview() {
        val activity = activity ?: return
        val docked = preview ?: return
        fullScreenPreview = WatchPreviewFullScreen.show(
                activity,
                host = viewLifecycleOwner,
                onDismiss = {
                    fullScreenPreview = null
                    fullScreenCovers = null
                    docked.visibility = View.VISIBLE
                },
                covers = {
                    fullScreenCovers = it
                    bindCovers(it)
                }
        ) { large -> large.mirrorPreview(docked) }
        // The opaque dialog draws the same face. Keep feeding the dock, but stop its frame loop.
        if (fullScreenPreview != null) docked.visibility = View.INVISIBLE
    }

    // ------------------------------------------------------------------ the covers

    private fun bindCovers(button: SampleCoverButton) {
        button.setOnClickListener { turnCover() }
        button.setOnLongClickListener { showSongAgain() }
        ViewCompat.replaceAccessibilityAction(
                button,
                AccessibilityActionCompat.ACTION_LONG_CLICK,
                getString(R.string.preview_cover_back)) { _, _ -> showSongAgain() }
        renderCovers()
    }

    /** Draws every preview and every theme on the next cover. Nothing of a theme changes. */
    private fun turnCover() {
        val context = context ?: return
        val next = nextSample(SampleSongChoice.current(context), songPlaying, sampleOverSong)
        if (next == null) {
            showSongAgain()
            return
        }
        SampleSongChoice.choose(context, next)
        sampleOverSong = songPlaying
        contentPreviews { it.showChosenSample() }
        // The sample has a time of its own.
        pushPlayback()
        drawStripOn(null)
        renderCovers()
    }

    /** Takes the sample off the song that is playing. False where there is none to take off. */
    private fun showSongAgain(): Boolean {
        if (!sampleOverSong) return false
        sampleOverSong = false
        pushNowPlaying(mediaController?.metadata, fromSample = true)
        pushPlayback()
        return true
    }

    private fun renderCovers() {
        val context = context ?: return
        val chosen = SampleSongChoice.current(context)
        val song = songCover.takeIf { songPlaying && !sampleOverSong }
        val next = nextSample(chosen, songPlaying, sampleOverSong)
        val name = if (songPlaying && !sampleOverSong) "" else chosen.title
        for (button in listOfNotNull(_binding?.watchPreviewCover, fullScreenCovers)) {
            button.show(song ?: SampleCovers.small(chosen),
                    next?.let(SampleCovers::small) ?: songCover ?: SampleCovers.small(chosen), name)
        }
    }

    /** By the lower corner of a round watch, where the square around it is empty. */
    private fun placeCovers(previewSize: Int) {
        val covers = binding.watchPreviewCover
        val density = resources.displayMetrics.density
        // Never further in than the rim of the watch, however small the preview is.
        val away = maxOf(previewSize / 2f - 22f * density, previewSize * .33f + 6f * density)
        covers.translationX = away * readingDirection()
        covers.translationY = away
    }

    /** Loads the device-local backdrop for whatever source the current face has, so the miniature
     *  is right on entry rather than only after the next preference touch. */
    private fun primeCustomBackdrop() {
        customBackdropKey = null
        refreshCustomBackdrop()
    }

    /** Exposes the preview's live album accent triple to the color-treatment picker dialog
     *  (see ColorTreatmentPreference/WatchFacePrefsFragment) so its swatches match what's on
     *  screen instead of re-extracting a possibly different palette. Falls back to a neutral gray
     *  if the preview hasn't been created yet - not expected in practice, since the prefs page is
     *  only shown alongside it. */
    internal fun currentAlbumAccents(): Triple<Int, Int, Int> =
            preview?.currentAlbumAccents() ?: Triple(NEUTRAL_ACCENT, NEUTRAL_ACCENT, NEUTRAL_ACCENT)

    /** The same treated palette the miniature paints, including the sample when idle. Right after the
     *  cover changes the miniature is still on its way to it. */
    internal fun currentThemePalette() = preview?.settledTriad()

    /** The live cover's Material seed, for the Material You swatches; null with no live cover. */
    internal fun currentMaterialSeed(): Int? = preview?.currentMaterialSeed()

    /** The live cover's background colour, for the Backdrop color swatches; null with no live
     *  cover. */
    internal fun currentBackdrop(): Int? = preview?.currentBackdrop()

    /** The live cover's most colourful part, for the Highlight color swatches; null with no live
     *  cover. */
    internal fun currentHighlight(): Int? = preview?.currentHighlight()

    private fun tintNavigation() {
        val activity = activity as? MainActivity ?: return
        activity.applyAccentToView(binding.watchTabs)
        binding.watchEditorHome.imageTintList = ColorStateList.valueOf(
                ContextCompat.getColor(activity, R.color.svtfs_on_surface))
    }

    private fun setPreviewNavigationVisible(visible: Boolean) {
        binding.watchPreviewPrevious.isVisible = visible
        binding.watchPreviewNext.isVisible = visible
        val caption = binding.watchPreviewCaption
        val density = resources.displayMetrics.density
        caption.minHeight = ((if (visible) 48 else 30) * density).roundToInt()
        val pencil = if (visible) {
            ContextCompat.getDrawable(caption.context, R.drawable.ic_edit)?.mutate()?.apply {
                val side = (15 * density).roundToInt()
                setBounds(0, 0, side, side)
                setTint(ContextCompat.getColor(caption.context, R.color.svtfs_text_secondary))
            }
        } else null
        caption.setCompoundDrawablesRelative(null, null, pencil, null)
        caption.setOnClickListener(if (visible) View.OnClickListener { editHomeSurface() } else null)
        caption.isFocusable = visible
        caption.isClickable = visible
        resizePreview(binding.root.width, binding.root.height)
    }

    /** Jump to the screen being shown, down to the tab inside the Panels editor. */
    private fun editHomeSurface() {
        homeSurface = binding.watchPreview.currentSurface
        val section = PreviewCaption.editorSection(homeSurface)
        openArea(section)
        val key = PreviewCaption.panelKey(homeSurface) ?: return
        onWatchPreferenceInteraction(section, key, null)
        val request = WatchFacePrefsFragment.PREVIEW_PANEL_REQUEST
        childFragmentManager.setFragmentResult(request, Bundle().apply { putString(request, key) })
    }

    /** Browsing is local to the preview. It never selects a theme or edits a preference. */
    private fun stepHomePreview(step: Int) {
        if (place != WatchTabPlace.Home) return
        val watch = binding.watchPreview
        val next = PreviewCaption.adjacent(watch.currentSurface, step)
        selectedPreviewPreference = null
        homeSurface = next
        watch.showPreviewSurface(next)
        watch.animate().cancel()
        watch.alpha = 0.55f
        watch.translationX = watch.width * 0.06f * step * readingDirection()
        watch.animate().alpha(1f).translationX(0f).setDuration(170L).start()
    }

    private fun readingDirection() =
            if (binding.root.layoutDirection == View.LAYOUT_DIRECTION_RTL) -1 else 1

    /** The clickable watch consumes its own touches, so handle drags there and in the margins.
     * A tap on the face still opens the large copy, including when invoked by accessibility. */
    @SuppressLint("ClickableViewAccessibility")
    private fun bindPreviewSwipe() {
        val touchSlop = ViewConfiguration.get(requireContext()).scaledTouchSlop
        var startX = 0f
        var startY = 0f
        var moved = false
        val listener = View.OnTouchListener { target, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    startX = event.x
                    startY = event.y
                    moved = false
                }
                MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> if (!moved) {
                    val deltaX = event.x - startX
                    val deltaY = event.y - startY
                    if (abs(deltaY) > touchSlop && abs(deltaY) >= abs(deltaX)) {
                        moved = true
                    } else if (abs(deltaX) > touchSlop * 2) {
                        moved = true
                        val step = if (deltaX < 0f) readingDirection() else -readingDirection()
                        if (place == WatchTabPlace.Home) {
                            stepHomePreview(step)
                        } else {
                            // Follow the same one-page path as a tab tap. A smooth pager jump
                            // can overshoot as the adjacent preference page finishes laying out.
                            val tabs = binding.watchTabs
                            val next = tabs.selectedTabPosition + step
                            if (next in SECTIONS.indices) tabs.getTabAt(next)?.select()
                        }
                    } else if (event.actionMasked == MotionEvent.ACTION_UP && target.isClickable) {
                        target.performClick()
                    }
                }
                MotionEvent.ACTION_CANCEL -> moved = true
            }
            true
        }
        binding.watchPreviewPanel.setOnTouchListener(listener)
        binding.watchPreview.setOnTouchListener(listener)
    }

    private fun resizePreview(rootWidth: Int, rootHeight: Int) {
        if (rootWidth <= 0 || rootHeight <= 0 || _binding == null) return
        val density = resources.displayMetrics.density
        fun dp(value: Int) = (value * density).roundToInt()

        val landscape = resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
        // In landscape reserve a full touch target on each side, keeping the list at least
        // half the screen wide. Editors have no arrows and keep their original, wider preview.
        val home = place == WatchTabPlace.Home
        val sideSpace = if (home) dp(112) else dp(24)
        val spread = WatchStage.spread(requireContext())
        val size = if (landscape) {
            val room = if (spread == 1f) rootHeight - dp(if (home) 64 else 46) else {
                val panel = binding.watchPreviewPanel
                WatchStage.roomOnSide(rootHeight, panel.paddingTop + panel.paddingBottom,
                        binding.watchPreviewCaption, binding.watchNoWatchNote)
            }
            minOf(rootWidth * 0.30f, room / spread,
                    min((rootWidth * 0.5f - sideSpace) / spread, dp(240).toFloat()))
        } else {
            min(
                min(rootWidth - dp(32).toFloat(), rootWidth * 0.48f),
                min(rootHeight * 0.30f, dp(200).toFloat())
            )
        }.roundToInt().coerceAtLeast(dp(80))

        val previewParams = binding.watchPreview.layoutParams
        if (previewParams.width != size || previewParams.height != size) {
            previewParams.width = size
            previewParams.height = size
            binding.watchPreview.layoutParams = previewParams
        }
        placeCovers(size)
        WatchStage.fit(binding.watchStage, size)

        if (landscape) {
            // What the watch stands on does not go under the arrows.
            val panelWidth = (size * spread).roundToInt() + sideSpace + if (spread == 1f) 0 else dp(8)
            val panelParams = binding.watchPreviewPanel.layoutParams
            if (panelParams.width != panelWidth) {
                panelParams.width = panelWidth
                binding.watchPreviewPanel.layoutParams = panelParams
            }
        }
    }

    private fun bindMediaController(controller: MediaController?) {
        unregisterMediaCallback()
        mediaController = controller
        registerMediaCallback()
        readSession()
    }

    /**
     * Reads the session once, when it changes and when this screen comes back to it. Its callbacks
     * keep the answer current after that. Every read is a call to another process, and one of the
     * metadata brings a new copy of the cover with it.
     */
    private fun readSession() {
        playbackState = mediaController?.playbackState
        pushNowPlaying(mediaController?.metadata)
        restartPlaybackTicker()
    }

    private fun registerMediaCallback() {
        val controller = mediaController ?: return
        if (!mediaCallbackRegistered) {
            controller.registerCallback(mediaCallback)
            mediaCallbackRegistered = true
        }
    }

    private fun unregisterMediaCallback() {
        if (mediaCallbackRegistered) {
            mediaController?.unregisterCallback(mediaCallback)
            mediaCallbackRegistered = false
        }
    }

    private fun pushNowPlaying(metadata: MediaMetadata?, fromSample: Boolean = false) {
        trackDurationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
        val art = keepIfSame(customBackdrop
                ?: (activity as? MainActivity)?.activeMediaSession()?.artworkFor(mediaController, metadata))
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
        val playing = art != null || !title.isNullOrBlank() || !artist.isNullOrBlank()
        // Music that starts shows its own cover, whatever was being tried on before it.
        if (playing != songPlaying) sampleOverSong = false
        songPlaying = playing
        songCover = art
        if (!sampleOverSong) contentPreviews { it.setNowPlaying(art, title, artist, fromSample) }
        drawStripOn(art.takeUnless { sampleOverSong })
        pushSourceGlyph()
        renderCovers()
    }

    /**
     * [art], or the copy already shown when it is the same picture. A player republishes its
     * metadata often, and every copy arrives as a new bitmap of the same cover. A preview handed a
     * new one crops it, blurs it and reads its colours again, and the strip redraws every theme.
     */
    private fun keepIfSame(art: Bitmap?): Bitmap? {
        val shown = songCover
        if (art == null || shown == null || art === shown) return art
        if (art.width != shown.width || art.height != shown.height) return art
        return if (runCatching { art.sameAs(shown) }.getOrDefault(false)) shown else art
    }

    /**
     * Draws the theme strip on [art], or on the chosen sample where it is null, so that the strip is
     * always on the cover of the preview above it. It redraws its pictures when that is another one.
     */
    private fun drawStripOn(art: Bitmap?) {
        val sample = context?.let(SampleSongChoice::current)
        val otherSample = art == null && sample != stripSample
        // A session may have ended while stopped. Even a null cover must then redraw the strip.
        if (art === thumbnailArtwork && !artworkReleased && !otherSample) return
        thumbnailArtwork = art
        stripSample = sample
        val otherCover = thumbnailer?.setArtwork(art) == true
        if (otherSample) thumbnailer?.sampleChanged()
        if (otherCover || otherSample || artworkReleased) looksAdapter?.redrawAll()
        artworkReleased = false
        val home = childFragmentManager.findFragmentByTag(HOME_FRAGMENT_TAG) as? WatchFacePrefsFragment
        home?.refreshHomeValues()
    }

    /**
     * The picture a device-local artwork source would put behind the player, once loaded.
     *
     * Substituted for the cover in the one place the miniature is handed artwork, which is the same
     * arrangement the watch has: `MusicService` resolves one backdrop and the faces draw it through
     * the ordinary pipeline, so every treatment, filter, shading layer and the album-accent palette
     * all follow the picture actually on screen. Doing it here rather than inside
     * `readPreferenceSnapshot` is what keeps a gallery decode off the synchronous path that runs on
     * every preference change.
     */
    private var customBackdrop: android.graphics.Bitmap? = null

    /** Which source and file the loaded [customBackdrop] belongs to, so an unchanged selection is
     *  not re-decoded on every preference touch. */
    private var customBackdropKey: String? = null

    /**
     * Loads the chosen picture when the selected source needs one, and drops it when it does not.
     *
     * Deliberately re-run on preference changes rather than only at start: choosing the source, and
     * then choosing the file, are two separate interactions, and the preview has to answer the
     * second one. A folder shows its first picture rather than a random draw - the miniature is a
     * still, and a background that changed every time a slider moved would read as a glitch instead
     * of as the feature.
     */
    private fun refreshCustomBackdrop() {
        val context = context ?: return
        val prefs = PreferenceManager.getDefaultSharedPreferences(context.applicationContext)
        val source = AlbumArtSource.fromPref(FaceScopedPreferences.getString(
                prefs, MiscPreferences.WEAR_ALBUM_ART_SOURCE, ThemeAppearance.resolve(prefs)))
        if (!source.isDeviceLocal) {
            if (customBackdrop != null || customBackdropKey != null) {
                customBackdrop = null
                customBackdropKey = null
                pushCustomBackdrop()
            }
            return
        }
        val stored = prefs.getString(
                if (source == AlbumArtSource.CUSTOM_FOLDER) {
                    MiscPreferences.CUSTOM_ALBUM_ART_FOLDER.key
                } else {
                    MiscPreferences.CUSTOM_ALBUM_ART_IMAGE.key
                }, "").orEmpty()
        val key = "${source.preferenceValue}|$stored"
        if (key == customBackdropKey) return
        customBackdropKey = key
        if (stored.isBlank()) {
            customBackdrop = null
            pushCustomBackdrop()
            return
        }
        val appContext = context.applicationContext
        viewLifecycleOwner.lifecycleScope.launch {
            // Read and decoded together off the main thread: the decode is artwork-sized.
            val decoded = withContext(Dispatchers.IO) {
                CustomArtworkSource.previewArtwork(appContext, source)
                        ?.let { SampledBitmaps.decode(it, OnlineArtworkFetcher.MAX_ARTWORK_PX) }
            }
            if (_binding == null || key != customBackdropKey) return@launch
            customBackdrop = decoded
            pushCustomBackdrop()
        }
    }

    /** Shows the picture that was picked or dropped, also over a sample that was being tried on. */
    private fun pushCustomBackdrop() {
        sampleOverSong = false
        pushNowPlaying(mediaController?.metadata)
        pushPlayback()
    }

    /**
     * The playing app's own mark, so the miniature shows the glyph the watch will actually draw
     * rather than a stand-in.
     *
     * [AppGlyphStore] is the same persistent store `MusicService` sends the watch from, and it is
     * consulted before the launcher icon for the reason recorded there: the notification small icon
     * is what the faces show. The store's bytes are a flat white template and must be reported as
     * tintable; a launcher icon is real artwork and must not be, which is why the two travel
     * together instead of being decided separately.
     */
    private fun pushSourceGlyph() {
        val context = context ?: return
        val packageName = mediaController?.packageName
        if (packageName == null) {
            showSourceGlyph(null, tintable = true)
            return
        }
        val template = AppGlyphStore.drawable(context, packageName)
        if (template != null) {
            showSourceGlyph(template.toBitmapOrNull(), tintable = true)
            return
        }
        val launcher = try {
            context.packageManager.getApplicationIcon(packageName)
        } catch (e: PackageManager.NameNotFoundException) {
            null
        }
        showSourceGlyph(launcher?.toBitmapOrNull(), tintable = false)
    }

    /** The mark on every preview, and on the pictures drawn by the same renderer. */
    private fun showSourceGlyph(glyph: Bitmap?, tintable: Boolean) {
        contentPreviews { it.setSourceGlyph(glyph, tintable) }
        if (thumbnailer?.setSourceGlyph(glyph, tintable) == true) looksAdapter?.redrawAll()
    }

    private fun Drawable.toBitmapOrNull(): Bitmap? {
        if (this is BitmapDrawable) return bitmap
        val width = intrinsicWidth.takeIf { it > 0 } ?: return null
        val height = intrinsicHeight.takeIf { it > 0 } ?: return null
        return try {
            Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888).also {
                val canvas = Canvas(it)
                setBounds(0, 0, canvas.width, canvas.height)
                draw(canvas)
            }
        } catch (e: RuntimeException) {
            Timber.w(e, "Could not rasterize the source glyph for the preview")
            null
        }
    }

    /** Pushes the current (interpolated) playback position/state into the preview - the state's
     *  position snapshot is anchored at lastPositionUpdateTime, so extrapolate while playing. */
    private fun pushPlayback() {
        val state = playbackState
        if (mediaController == null || state == null) {
            contentPreviews { it.setPlayback(null, -1, -1) }
            if (!previewPlayingConfig) {
                previewPlayingConfig = true
                loadMiniButtons()
            }
            return
        }

        val playing = state.isPlaying()
        if (previewPlayingConfig != playing) {
            previewPlayingConfig = playing
            loadMiniButtons()
        }
        val position = if (playing && state.lastPositionUpdateTime > 0L) {
            val now = state.position +
                    ((SystemClock.elapsedRealtime() - state.lastPositionUpdateTime) * state.playbackSpeed).toLong()
            if (trackDurationMs > 0L) now.coerceAtMost(trackDurationMs) else now
        } else {
            state.position
        }
        // A sample shown over the song keeps its own time, and plays and pauses with the song.
        if (sampleOverSong) contentPreviews { it.setPlayback(playing, -1, -1) }
        else contentPreviews { it.setPlayback(playing, position, trackDurationMs) }
    }

    private fun restartPlaybackTicker() {
        tickHandler.removeCallbacks(playbackTick)
        playbackTick.run()
    }

    override fun onStart() {
        super.onStart()
        thumbnailer?.pause(false)
        tickHandler.removeCallbacks(trimThumbnails)
        if (parentFragmentManager.findFragmentById(R.id.fragment_container) === this) {
            (activity as? TitledActivity)?.updateActivityTitle(getString(R.string.nav_watch_face))
        }
        PreferenceManager.getDefaultSharedPreferences(requireContext())
                .registerOnSharedPreferenceChangeListener(prefListener)
        // LiveData does not necessarily emit the same MediaController version again when this
        // observer merely returns to STARTED, so explicitly resume its callbacks here.
        registerMediaCallback()
        preview?.refresh()
        refreshCaptionName()
        // Read as the strip comes into view and kept while it is there: a favorite that jumped to
        // the front the moment it was tapped would move the strip under the finger.
        context?.let { themesLastUsed = ThemeRecency.timestamps(it) }
        refreshLooks()
        tintNavigation()
        loadMiniButtons()
        // The song may have changed with the callbacks off.
        readSession()
        // Re-primed rather than merely refreshed: the picture may have been re-picked, or the file
        // deleted, while another screen was in front of this one.
        primeCustomBackdrop()
    }

    override fun onStop() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        themeRepository.captureActive(prefs)
        prefs.unregisterOnSharedPreferenceChangeListener(prefListener)
        thumbnailer?.pause(true)
        tickHandler.removeCallbacks(showAppearanceChanges)
        changedAppearance.clear()
        unregisterMediaCallback()
        tickHandler.removeCallbacks(playbackTick)
        tickHandler.removeCallbacks(activeThumbnailRefresh)
        tickHandler.postDelayed(trimThumbnails, THUMBNAIL_TRIM_DELAY_MS)
        super.onStop()
    }

    override fun onDestroyView() {
        // The dialog holds a view that would outlive this fragment's view tree, and it is fed by
        // the ticker being torn down here, so it cannot be left standing.
        fullScreenPreview = null
        fullScreenCovers = null
        pickerPreviews.clear()
        // Unanswered, so it is asked again when the tab is rebuilt.
        trackDetailsQuestion?.dismiss()
        trackDetailsQuestion = null
        tickHandler.removeCallbacks(playbackTick)
        tickHandler.removeCallbacks(activeThumbnailRefresh)
        binding.root.removeOnLayoutChangeListener(previewLayoutListener)
        binding.watchPreviewPanel.setOnTouchListener(null)
        binding.watchPreview.setOnTouchListener(null)
        binding.watchPager.unregisterOnPageChangeCallback(pageCallback)
        tabMediator?.detach()
        tabMediator = null
        binding.watchPager.adapter = null
        pagerAttached = false
        looksList?.let { thumbnailer?.stopTracking(it) }
        looksList?.adapter = null
        looksList = null
        looksListState = null
        looksAdapter = null
        tickHandler.removeCallbacks(trimThumbnails)
        thumbnailer?.release()
        thumbnailer = null
        thumbnailArtwork = null
        songCover = null
        stripSample = null
        songPlaying = false
        sampleOverSong = false
        artworkReleased = false
        customBackdrop = null
        customBackdropKey = null
        miniButtonsLoadJob?.cancel()
        miniButtonsLoadJob = null
        unregisterMediaCallback()
        mediaController = null
        preview?.onSurfaceChanged = null
        preview = null
        _binding = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_PLACE, WatchTabNavigation.encode(place))
        outState.putString(STATE_HOME_SURFACE, homeSurface.name)
        outState.putString(STATE_PREVIEW_PREFERENCE, selectedPreviewPreference)
        outState.putBoolean(STATE_PAGER_ATTACHED, pagerAttached)
        super.onSaveInstanceState(outState)
    }

    private data class SearchTarget(
        val section: String?,
        val key: String?,
        val redirected: Boolean
    )
}
