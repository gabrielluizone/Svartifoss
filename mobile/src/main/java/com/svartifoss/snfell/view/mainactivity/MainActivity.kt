package com.svartifoss.snfell.view.mainactivity

import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.PlaybackState
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.text.TextPaint
import android.util.TypedValue
import android.view.View
import android.view.ViewGroup
import android.view.Gravity
import android.view.animation.Interpolator
import androidx.activity.viewModels
import androidx.appcompat.app.ActionBarDrawerToggle
import androidx.appcompat.content.res.AppCompatResources
import androidx.appcompat.widget.ActionMenuView
import androidx.appcompat.widget.SwitchCompat
import androidx.fragment.app.Fragment
import androidx.fragment.app.FragmentManager
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.settings.PhoneTypeface
import com.svartifoss.snfell.music.QueueArtworkResolver
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.common.TrackTimeFormat
import com.svartifoss.snfell.databinding.ActivityMainBinding
import com.svartifoss.snfell.di.InjectableViewModelFactory
import com.svartifoss.snfell.music.isPlaying
import com.svartifoss.snfell.notifications.AnnouncementHistory
import com.svartifoss.snfell.notifications.AnnouncementStore
import com.svartifoss.snfell.notifications.InAppMessages
import com.svartifoss.snfell.review.ReviewPrompt
import com.svartifoss.snfell.quickstart.QuickStartPrompt
import com.svartifoss.snfell.quickstart.WelcomeActivity
import com.svartifoss.snfell.support.DrawerSupportSection
import com.svartifoss.snfell.view.ActivityResultReceiver
import com.svartifoss.snfell.view.CoverAccent
import com.svartifoss.snfell.view.FabFragment
import com.svartifoss.snfell.view.IconRowLayout
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.accent.AccentResources
import com.svartifoss.snfell.view.animationsEnabled
import com.svartifoss.snfell.view.watchface.WatchThemeAccent
import com.svartifoss.snfell.view.SvtfsSheet
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.actionlist.ActionsFragment
import com.svartifoss.snfell.view.buttonconfig.ControlsFragment
import com.svartifoss.snfell.view.notifications.BellDrawable
import com.svartifoss.snfell.view.notifications.BellMark
import com.svartifoss.snfell.view.notifications.NotificationsActivity
import com.svartifoss.snfell.view.settings.SettingsHomeFragment
import com.svartifoss.snfell.view.settings.SettingsSearchActivity
import androidx.activity.result.contract.ActivityResultContracts
import com.svartifoss.snfell.view.watchface.WatchFaceFragment
import com.svartifoss.snfell.view.watchface.theme.OnlineThemesActivity
import android.graphics.Bitmap
import android.graphics.drawable.ColorDrawable
import android.widget.SeekBar
import android.widget.ImageButton
import android.widget.TextView
import android.widget.ImageView
import android.widget.LinearLayout
import androidx.core.content.ContextCompat
import androidx.core.graphics.drawable.DrawableCompat
import androidx.core.view.MenuItemCompat
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.doOnPreDraw
import androidx.core.view.isVisible
import androidx.core.view.updateLayoutParams
import androidx.core.view.updatePadding
import androidx.palette.graphics.Palette
import androidx.preference.PreferenceManager
import com.google.android.material.bottomsheet.BottomSheetDialog
import com.google.android.material.tabs.TabLayout
import androidx.interpolator.view.animation.FastOutLinearInInterpolator
import androidx.interpolator.view.animation.LinearOutSlowInInterpolator
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.lifecycleScope
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.withResumed
import com.svartifoss.snfell.update.UpdateGateway
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import com.matejdro.wearutils.companionnotice.WearCompanionPhoneActivity
import com.matejdro.wearutils.preferences.definition.Preferences
import dagger.android.AndroidInjection
import dagger.android.AndroidInjector
import dagger.android.DispatchingAndroidInjector
import dagger.android.HasAndroidInjector
import javax.inject.Inject
import timber.log.Timber

private const val REQUEST_CODE_SETTINGS_SEARCH = 1003

/** Phone-local UI state: whether the setup check has opened by itself once (here, or from the last
 *  page of the quick start). Deliberately not in MiscPreferences.EXPORTABLE - it describes this
 *  phone's prompt history, so it neither syncs to the watch nor survives into a config backup as a
 *  meaningful setting. */
internal const val NOTIFICATION_ACCESS_PROMPTED_PREF = "notification_access_prompted"

class MainActivity : WearCompanionPhoneActivity(),
        TitledActivity, ActivityResultReceiver, HasAndroidInjector, SystemBars.Handled {

    private companion object {
        const val STATE_WAITING_FOR_WELCOME = "waitingForWelcome"

        /** After this window's first frame is drawn, the system still has to show it, which takes a
         *  busy phone a while. The launcher's own animation is opening the window meanwhile. */
        const val FIRST_FRAME_SHOWS_MS = 300L

        /** Android says that the frame is drawn from version 10 on. Before that, and if it never
         *  says so, this is long enough. */
        const val FIRST_FRAME_DRAWN_MS = 100L
        const val FIRST_FRAME_AT_MOST_MS = 1_500L

        /** Fallback refresh for a player that moves the active entry without publishing a new
         *  PlaybackState. The controller callback normally beats this. */
        const val QUEUE_SELECTION_SETTLE_MS = 300L

        /** How often the mini player's progress bar is advanced while a track plays. */
        const val PROGRESS_TICK_MS = 500L
        const val ARTWORK_GRACE_MS = 4_000L

        /**
         * When the artwork is read again after a metadata change, in case the player publishes the
         * cover a moment after the text of the same track.
         *
         * Two bounded looks rather than the poll that used to cover this: that one re-read the
         * session's metadata on every progress tick, for as long as music played, and a metadata
         * read hands back the cover as a brand-new Bitmap every time.
         */
        val LATE_ARTWORK_CHECKS_MS = longArrayOf(1_500L, 4_000L)

        /** How long the tabs take to leave the screen or come back. */
        const val TABS_MOVE_MS = 200L
    }


    private lateinit var binding: ActivityMainBinding
    private val opening = OpeningAnimation()

    private var waitingForWelcome = false
    private var welcomeIsNext = false
    private val welcomeLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()) {
        waitingForWelcome = false
        startMain(freshLaunch = true, afterWelcome = true)
    }

    private var currentFragment: Fragment? = null

    /**
     * The community gallery, opened from the toolbar rather than through the Watch tab.
     *
     * Started for a result for the one thing that route skips: the gallery installs and applies a
     * theme itself, and the Watch tab - which may be the very screen underneath - has its own
     * preference listener unregistered while another Activity is in front. So it is told directly
     * on the way back, exactly as the themes screen already tells it.
     */
    private val communityGalleryLauncher = registerForActivityResult(
            ActivityResultContracts.StartActivityForResult()) { result ->
        if (result.resultCode == RESULT_OK) {
            (currentFragment as? WatchFaceFragment)?.onThemeLibraryChanged()
        }
    }

    /**
     * Opens the community gallery so that, whatever it applies, the Watch tab is told on the way
     * back. The toolbar's shortcut and the last tile of the Watch tab's theme strip both come here.
     */
    fun openCommunityGallery() {
        communityGalleryLauncher.launch(Intent(this, OnlineThemesActivity::class.java))
    }

    /** (tab, section, preference key) a settings-search result is waiting to land on. */
    private var pendingSearchTarget: Triple<String, String, String>? = null
    private var miniPlayerController: MediaController? = null

    private val progressHandler = Handler(Looper.getMainLooper())
    private val progressRunnable = Runnable { updateMiniPlayerProgress() }

    private var mediaDetailsDialog: BottomSheetDialog? = null
    private var fullScreenArtDialog: android.app.Dialog? = null
    private var detailSeekBar: SeekBar? = null
    private var detailTimeElapsed: TextView? = null
    private var detailTimeTotal: TextView? = null
    private var detailTitle: TextView? = null
    private var detailArtist: TextView? = null
    private var detailPlayPause: ImageButton? = null
    private var detailAlbumArt: ImageView? = null
    private var detailQueueList: androidx.recyclerview.widget.RecyclerView? = null
    private var detailQueueEmpty: TextView? = null
    private var detailQueueHeader: TextView? = null
    private var queueAdapter: QueueAdapter? = null
    private var isSeeking = false
    // Holds the currently extracted dynamic accent color (null = use default svtfs_accent)
    private var dynamicAccentColor: Int? = null
    private var paletteGeneration = 0
    private var lastPaletteArt: Bitmap? = null
    private var lastPaletteDescription: String? = null
    private var lastAppliedAccentColor: Int? = null

    /** How far the system's navigation bar reaches up from the end of the screen. */
    private var navigationBarHeight = 0
    private var navigationButtonsHeight = 0
    private var tabsShown = true

    /** What a page has to leave free at its end, now that nothing of the app's own is below it. */
    private val _roomBelow = MutableLiveData(0)
    val roomBelow: LiveData<Int> get() = _roomBelow

    /**
     * Whether this screen is started - the only time the mini player has anyone to show anything
     * to. Everything it does per tick or per callback is gated on it: the progress ticker used to
     * be stopped only in onDestroy, so with the app merely in the background it kept running for
     * as long as music played, which can be hours.
     */
    private var miniPlayerStarted = false

    /**
     * What the progress tick extrapolates from, cached from the controller's own callbacks so the
     * tick makes no binder calls. It used to ask the session for its playback state *and* its
     * metadata twice a second, and the metadata read carries the cover bitmap across the binder.
     */
    private var miniPlayerState: PlaybackState? = null
    private var miniPlayerDurationMs = -1L

    /** The cover the mini player is showing, so a late re-read can tell new artwork from old. */
    private var displayedMiniArt: Bitmap? = null

    /** The active queue entry the queue sheet last drew, so a playback state that did not move it
     *  does not read the whole queue again. */
    private var queueSheetActiveId: Long? = null

    // The notification listener can keep a stopped activity in memory for hours. The next
    // onStart reads the controller again. Never recycle an image another window may still use.
    private val releasePlayerImages = Runnable {
        if (::binding.isInitialized && !miniPlayerStarted) {
            displayedMiniArt = null
            lastPaletteArt = null
            lastPaletteDescription = null
            paletteGeneration++
            binding.miniAlbumArt.setImageDrawable(null)
            detailAlbumArt?.setImageDrawable(null)
            queueAdapter?.releaseImages()
        }
    }

    private val lateArtworkCheck = Runnable {
        val metadata = miniPlayerController?.metadata ?: return@Runnable
        val art = artOf(metadata) ?: return@Runnable
        if (!isSameArtwork(art, displayedMiniArt)) {
            applyMiniPlayerArt(art, albumArtDescription(metadata))
        }
    }

    @Inject
    lateinit var fragmentInjector: DispatchingAndroidInjector<Fragment>

    @Inject
    lateinit var viewModelFactory: InjectableViewModelFactory<MainActivityViewModel>

    private val viewmodel: MainActivityViewModel by viewModels { viewModelFactory }

    private val miniPlayerCallback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) {
            updateMiniPlayerMetadata(metadata)
            scheduleLateArtworkChecks()
        }

        override fun onPlaybackStateChanged(state: PlaybackState?) {
            // Position reports change the anchor without changing the icons or accessibility labels.
            if (miniPlayerState?.isPlaying() == state?.isPlaying()) miniPlayerState = state
            else updateMiniPlayerPlayState(state)
            if (state?.isPlaying() == true) startProgressUpdates() else stopProgressUpdates()
            // The queue sheet marks the playing entry, and a jump within the queue can move it
            // without any metadata change. This used to be refreshed only as a side effect of the
            // accent being re-applied on every progress tick.
            if (mediaDetailsDialog?.isShowing == true &&
                    state?.activeQueueItemId != queueSheetActiveId) {
                updateQueueList()
            }
        }

        override fun onQueueChanged(queue: MutableList<android.media.session.MediaSession.QueueItem>?) {
            if (mediaDetailsDialog?.isShowing == true) updateQueueList()
        }
    }

    private var accentRefreshPending = false
    private val refreshAccent = Runnable {
        accentRefreshPending = false
        // The same cover may resolve differently after an appearance change.
        lastPaletteArt = null
        lastPaletteDescription = null
        updateMiniPlayerMetadata(miniPlayerController?.metadata)
    }

    private val preferenceChangeListener = android.content.SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == PhoneTypeface.KEY) {
            // Let the picker dismiss before the activity restores its settings page.
            binding.root.post { if (!isFinishing && !isDestroyed) recreate() }
        }
        val followsWatch = key == SvtfsAccent.FOLLOWS_WATCH_PREF ||
                (WatchThemeAccent.affectedBy(key) &&
                        PreferenceManager.getDefaultSharedPreferences(this)
                                .getBoolean(SvtfsAccent.FOLLOWS_WATCH_PREF, false))
        if (key == "dynamic_accent_color" || key == "desaturated_color" || key == "custom_accent_color" ||
                followsWatch) {
            // Applying one theme changes several accent keys together.
            if (!accentRefreshPending) {
                accentRefreshPending = true
                binding.root.post(refreshAccent)
            }
        }
        if (key == MiscPreferences.MINI_PLAYER_ENABLED.key) {
            refreshMiniPlayerVisibility()
        }
    }

    private fun miniPlayerPreferenceEnabled(): Boolean = Preferences.getBoolean(
            PreferenceManager.getDefaultSharedPreferences(this), MiscPreferences.MINI_PLAYER_ENABLED
    )

    fun onCustomAccentColorChanged(hex: String?) {
        val color = if (hex != null) {
            try { android.graphics.Color.parseColor(hex) } catch (e: Exception) { resolveDefaultAccent() }
        } else {
            resolveDefaultAccent()
        }
        dynamicAccentColor = if (hex != null) color else null
        applyAccentColor(color)
    }

    private fun resolveDefaultAccent(): Int = SvtfsAccent.withoutCover(this)

    private val playFabRunnable = Runnable {
        // Whether something is actually playing, not the mini player's own visibility - those
        // used to be the same thing, but the mini player can now also be hidden by user
        // preference while a session is still active, and the Play FAB (which means "tap to
        // resume") must not appear in that case.
        val isFabFragment = currentFragment is FabFragment
        // The Watch tab is excluded outright. Its whole surface is the live preview plus the
        // appearance list, and a floating button parked over the bottom-right corner covers the
        // controls being edited - on a tab where "resume playback" is not what the user came for.
        // Settings is out for the same reason: it is a list to its very last row, and the button
        // covered the arrow of whichever row had stopped under it, Credits among them.
        val hidesPlayFab = isFabFragment || currentFragment is WatchFaceFragment ||
                currentFragment is SettingsHomeFragment
        binding.fabPlay.visibility =
                if (miniPlayerController == null && !hidesPlayFab) View.VISIBLE else View.GONE
    }

    override fun attachBaseContext(newBase: Context) = super.attachBaseContext(PhoneTheme.dress(newBase))

    override fun onCreate(savedInstanceState: Bundle?) {
        AndroidInjection.inject(this)
        super.onCreate(savedInstanceState)

        // Restored launchers already have an activity result pending, including after rotation.
        waitingForWelcome = savedInstanceState?.getBoolean(STATE_WAITING_FOR_WELCOME) == true
        if (waitingForWelcome) return
        if (QuickStartPrompt.shouldOpen(this)) {
            waitingForWelcome = true
            if (!UpdateGateway.SUPPORTS_SELF_UPDATE) {
                com.svartifoss.snfell.whatsnew.WhatsNewPrompt.recordFreshInstall(this)
            }
            openWelcome()
            return
        }
        startMain(freshLaunch = savedInstanceState == null, afterWelcome = false)
    }

    /** Below Android 12 no system splash covers the start. The launcher leaves as soon as the welcome
     *  screen is asked for, and everything would be black until that is drawn. So there the opening's
     *  background is on the screen first, and the welcome screen goes on from the same one. */
    private fun openWelcome() {
        welcomeIsNext = true
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S || !animationsEnabled(this)) return launchWelcome()
        window.setBackgroundDrawable(ColorDrawable(PhoneTheme.background(this)))
        val decor = window.decorView
        // Somebody who leaves before that gets the welcome screen on return.
        val open = Runnable { lifecycleScope.launch { lifecycle.withResumed { launchWelcome() } } }
        decor.doOnPreDraw {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                decor.viewTreeObserver.registerFrameCommitCallback { decor.postDelayed(open, FIRST_FRAME_SHOWS_MS) }
                decor.postDelayed(open, FIRST_FRAME_AT_MOST_MS)
            } else decor.postDelayed(open, FIRST_FRAME_DRAWN_MS + FIRST_FRAME_SHOWS_MS)
        }
    }

    private fun launchWelcome() {
        if (!welcomeIsNext) return
        welcomeIsNext = false
        welcomeLauncher.launch(Intent(this, WelcomeActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        // Created again before the welcome screen was asked for, this has to ask for it once more.
        outState.putBoolean(STATE_WAITING_FOR_WELCOME, waitingForWelcome && !welcomeIsNext)
        super.onSaveInstanceState(outState)
    }

    private fun startMain(freshLaunch: Boolean, afterWelcome: Boolean) {
        // Covers users who open the app without playing music (MusicService has the same
        // throttled check for the reverse case).
        lifecycleScope.launch {
            UpdateGateway.maybeCheckInBackground(this@MainActivity)
        }

        // First launch after an install that bumped the versionCode: show the same Updates
        // screen used everywhere else, now reporting "you're current" plus its release notes,
        // instead of leaving the update a silent, undiscoverable fact. (No-op on the Play build,
        // which has no in-app update screen.)
        if (UpdateGateway.consumePostUpdateWelcome(this) && !afterWelcome) {
            UpdateGateway.openUpdateScreen(this)
        }

        // The counterpart of the welcome above for a build with no updater screen (Play): the first
        // time the app opens after an update, a window says what changed. Play's own "What's new"
        // lives in the Store, which an update never sends anybody back to.
        if (!UpdateGateway.SUPPORTS_SELF_UPDATE) {
            com.svartifoss.snfell.whatsnew.WhatsNewPrompt.attach(this)
        }

        // Play build: asks for a rating with Play's own in-app card once the app has been opened
        // on a few different days, and decides for itself when (see ReviewPromptPolicy). It is
        // wired here, at start-up, and nowhere a user can press, on purpose: Play advises against
        // a button that raises the card. Inert in the github build.
        ReviewPrompt.attach(this)

        // The developer's messages that appear inside the app, over this screen.
        InAppMessages.attach(this)

        // Opened by a tap on an announcement in the notification shade.
        if (freshLaunch) NotificationsActivity.openTapped(this, intent)

        opening.show(this, freshLaunch && !afterWelcome) { behindSplash ->
            createContent(behindSplash)
            // The legacy splash defers inflation until after onResume.
            if (behindSplash != null) {
                refreshContent()
                prepareFirstLayout(behindSplash)
            }
        }
    }

    // The splash already fills the window. Lay out its match-parent sibling in the same
    // posted task as inflation, while RenderThread can still move the strokes. Otherwise
    // the next frame waits for the Watch tab to create and measure its first rows.
    private fun prepareFirstLayout(parent: ViewGroup) {
        if (!parent.isLaidOut || parent.width == 0 || parent.height == 0) return
        val page = binding.root
        parent.rootWindowInsets?.let { page.dispatchApplyWindowInsets(it) }
        page.measure(View.MeasureSpec.makeMeasureSpec(parent.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(parent.height, View.MeasureSpec.EXACTLY))
        page.layout(0, 0, parent.width, parent.height)
    }

    private fun createContent(behindSplash: ViewGroup?) {
        binding = ActivityMainBinding.inflate(layoutInflater)
        if (behindSplash == null) setContentView(binding.root)
        else behindSplash.addView(binding.root, 0)

        PreferenceManager.getDefaultSharedPreferences(this)
            .registerOnSharedPreferenceChangeListener(preferenceChangeListener)

        fitSystemBars()

        setSupportActionBar(binding.toolbar)
        supportActionBar?.setDisplayShowTitleEnabled(true)
        alignToolbarTitleWithNavigationIcon()
        // After every layout, because the actions beside the title come and go.
        binding.toolbar.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ -> fitToolbarTitle() }
        lifecycleScope.launch {
            repeatOnLifecycle(Lifecycle.State.STARTED) {
                // An announcement can arrive with the app open, and marks the bell at once.
                AnnouncementStore.history(this@MainActivity).collect { invalidateOptionsMenu() }
            }
        }

        // Apply accent color as soon as each fragment's view is ready (commit() is async)
        supportFragmentManager.registerFragmentLifecycleCallbacks(object : FragmentManager.FragmentLifecycleCallbacks() {
            override fun onFragmentViewCreated(fm: FragmentManager, f: Fragment, v: View, savedInstanceState: Bundle?) {
                val color = dynamicAccentColor ?: resolveDefaultAccent()
                applyAccentColorToViewTree(v, color)
                if (f is androidx.preference.PreferenceFragmentCompat) {
                    f.listView?.let(::trackAccentOnPreferenceList)
                    f.listView?.let { RowBlocks.group(it) { row -> row is IconRowLayout } }
                }
            }
        }, true)

        val toggle = ActionBarDrawerToggle(
            this, binding.drawerLayout, binding.toolbar,
            R.string.navigation_drawer_open, R.string.navigation_drawer_close
        )
        binding.drawerLayout.addDrawerListener(toggle)
        toggle.syncState()

        setupNavDrawerHeader()

        binding.bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.watch_face -> {
                    updateActivityTitle(getString(R.string.nav_watch_face))
                    val target = consumeSearchTarget(SettingsSearchActivity.TAB_WATCH_FACE)
                    swapFragment(WatchFaceFragment.newInstance(target?.first, target?.second))
                }
                R.id.controls -> {
                    updateActivityTitle(getString(R.string.controls_header))
                    val target = consumeSearchTarget(SettingsSearchActivity.TAB_CONTROLS)
                    swapFragment(ControlsFragment.newInstance(openIcons = target != null))
                }
                R.id.actions_menu -> {
                    updateActivityTitle(getString(R.string.nav_actions))
                    swapFragment(ActionsFragment.newInstance(openShortcuts))
                }
                R.id.settings -> {
                    updateActivityTitle(getString(R.string.action_settings))
                    val target = consumeSearchTarget(SettingsSearchActivity.TAB_SETTINGS)
                    swapFragment(SettingsHomeFragment.newInstance(target?.first, target?.second))
                }
            }
            true
        }

        binding.fab.setOnClickListener {
            (currentFragment as? FabFragment)?.onFabClicked()
        }

        binding.miniPrev.setOnClickListener {
            miniPlayerController?.transportControls?.skipToPrevious()
        }
        binding.miniNext.setOnClickListener {
            miniPlayerController?.transportControls?.skipToNext()
        }
        binding.miniPlayPause.setOnClickListener {
            val controls = miniPlayerController?.transportControls ?: return@setOnClickListener
            if (miniPlayerController?.isPlaying() == true) controls.pause() else controls.play()
        }

        // Enable marquee for scrolling song titles
        binding.miniTitle.isSelected = true
        binding.miniArtist.isSelected = true
        // As in Queue, older Android versions ignore clipToOutline in the layout.
        binding.miniAlbumArt.clipToOutline = true

        // Click to expand song details
        binding.miniMetadataContainer.setOnClickListener {
            showMediaDetailsDialog()
        }

        // Listen for seeking in mini progress bar
        binding.miniProgress.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {}

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isSeeking = true
                stopProgressUpdates()
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isSeeking = false
                val controller = miniPlayerController
                val duration = controller?.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
                if (duration > 0 && seekBar != null) {
                    val newPos = (seekBar.progress.toFloat() / 1000 * duration).toLong()
                    controller?.transportControls?.seekTo(newPos)
                }
                if (controller?.isPlaying() == true) {
                    startProgressUpdates()
                }
            }
        })

        viewmodel.activeMediaSessionProvider.observe(this) { resource ->
            val controller = resource?.data
            miniPlayerController?.unregisterCallback(miniPlayerCallback)
            miniPlayerController = controller
            controller?.registerCallback(miniPlayerCallback)

            if (controller != null) {
                updateMiniPlayerMetadata(controller.metadata)
                updateMiniPlayerPlayState(controller.playbackState)
                scheduleLateArtworkChecks()
            } else {
                miniPlayerState = null
                miniPlayerDurationMs = -1L
            }
            refreshMiniPlayerVisibility()
        }

        // Play FAB click: resume the active session or send a system media key if none is bound yet
        binding.fabPlay.setOnClickListener {
            val controls = miniPlayerController?.transportControls
            if (controls != null) {
                controls.play()
            } else {
                val am = getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager
                am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN, android.view.KeyEvent.KEYCODE_MEDIA_PLAY))
                am.dispatchMediaKeyEvent(android.view.KeyEvent(android.view.KeyEvent.ACTION_UP, android.view.KeyEvent.KEYCODE_MEDIA_PLAY))
            }
        }

        updateCurrentFragment(supportFragmentManager.findFragmentById(R.id.fragment_container))

        // Default landing screen on a fresh launch (no fragment restored by the FragmentManager
        // yet). The Watch tab: it opens on a picture of the watch and the themes, which explain
        // themselves, where the button mapping of Controls does not. It needs no watch connected.
        if (currentFragment == null) {
            binding.bottomNav.selectedItemId = R.id.watch_face
            // selectedItemId normally invokes the listener above. Keep a defensive fallback for
            // restored view state where Watch was already marked selected before attachment.
            if (currentFragment == null) {
                swapFragment(WatchFaceFragment.newInstance(null, null))
            }
        }
    }

    /** The active phone media session, for fragments that want live now-playing data (the
     *  Watch tab's preview shows the actual current track/art through this). */
    fun activeMediaSession() = viewmodel.activeMediaSessionProvider

    /** The exact display profile reported by the connected watch. The Watch preview uses it to
     *  reproduce round/square geometry and the real dp canvas instead of assuming every device
     *  is a 192dp circle. */
    fun connectedWatchInfo(): androidx.lifecycle.LiveData<com.svartifoss.snfell.config.WatchInfoWithIcons?> =
            viewmodel.watchInfoProvider

    /** Used by contextual links such as "Swipe gestures" and "Mini buttons" so explanatory
     *  settings rows lead directly to the place where those controls are assigned. */
    fun openControls() {
        binding.bottomNav.selectedItemId = R.id.controls
    }

    private var openShortcuts = false

    /** Both settings links lead to the same library as the Actions tab. */
    fun openSavedShortcuts() {
        openShortcuts = true
        binding.bottomNav.selectedItemId = R.id.actions_menu
        openShortcuts = false
    }

    override fun onCreateOptionsMenu(menu: android.view.Menu): Boolean {
        menuInflater.inflate(R.menu.toolbar_main, menu)
        return true
    }

    /** Shows an "update available" toolbar action, in the accent, next to help while a checked release is
     *  newer than what's installed - a nudge for someone who dismissed or missed the one-shot
     *  update notification. Re-evaluated every time the menu is invalidated (see onResume), so it
     *  picks up both a fresh background check and an update just installed via the updater.
     *  Always hidden on the Play build ([UpdateGateway.hasPendingUpdate] is a no-op there). */
    override fun onPrepareOptionsMenu(menu: android.view.Menu): Boolean {
        menu.findItem(R.id.menu_update_available)?.let { item ->
            item.isVisible = UpdateGateway.hasPendingUpdate(this)
            // The accent on screen, also below Android 11 and after a cover changed it, where the
            // drawable's own svtfs_accent cannot have followed (see applyAccentColor).
            item.icon = item.icon?.mutate()?.apply { setTint(accentTextColor(currentAccentColor())) }
        }
        // A setting should be discoverable before the user knows whether it lives under Watch or
        // Settings. Keep search available from every primary tab; choosing a result performs the
        // cross-tab navigation and opens its owning section.
        menu.findItem(R.id.menu_search_settings)?.isVisible = true
        menu.findItem(R.id.menu_notifications)?.let(::showBellMark)
        return super.onPrepareOptionsMenu(menu)
    }

    /**
     * What the bell has to say without being opened: that the notification access is missing, which
     * the app cannot read any media session without, or that there is an announcement to read. The
     * first used to be a card fixed over every tab until it was granted. Asked again whenever the
     * menu is, so coming back from the system's settings with the access granted clears it.
     */
    private fun showBellMark(item: android.view.MenuItem) {
        val mark = BellMark.of(
                accessGranted = NotificationService.isEnabled(this),
                hasUnread = AnnouncementHistory.hasUnread(AnnouncementStore.history(this).value))
        val bell = AppCompatResources.getDrawable(this, R.drawable.ic_notifications) ?: return
        val color = SvtfsAccent.contrastSafe(this, currentAccentColor())
        item.icon = BellDrawable(bell.mutate(), mark, color, SvtfsAccent.foregroundFor(color))
        val title = getString(R.string.notifications_title)
        MenuItemCompat.setContentDescription(item, when (mark) {
            BellMark.NONE -> title
            BellMark.NEW -> "$title. ${getString(R.string.announcement_new)}"
            BellMark.NEEDS_YOU -> "$title. ${getString(R.string.error_service_not_enabled)}"
        })
    }

    override fun onOptionsItemSelected(item: android.view.MenuItem): Boolean {
        when (item.itemId) {
            R.id.menu_search_settings -> {
                startActivityForResult(
                        SettingsSearchActivity.createIntent(this), REQUEST_CODE_SETTINGS_SEARCH)
                return true
            }
            R.id.menu_community_themes -> {
                openCommunityGallery()
                return true
            }
            R.id.menu_notifications -> {
                startActivity(NotificationsActivity.intent(this))
                return true
            }
            R.id.menu_help -> {
                startActivity(Intent(this, HelpActivity::class.java))
                return true
            }
            R.id.menu_update_available -> {
                UpdateGateway.openUpdateScreen(this)
                return true
            }
        }
        return super.onOptionsItemSelected(item)
    }

    override fun onStart() {
        super.onStart()
        progressHandler.removeCallbacks(releasePlayerImages)
        miniPlayerStarted = true
        // Caught up here rather than kept current in the background: nothing below is visible
        // while the screen is stopped, and a playing session can be left like that for hours.
        miniPlayerController?.let { controller ->
            controller.registerCallback(miniPlayerCallback)
            updateMiniPlayerMetadata(controller.metadata)
            updateMiniPlayerPlayState(controller.playbackState)
            if (binding.miniPlayer.visibility == View.VISIBLE) startProgressUpdates()
        }
    }

    override fun onResume() {
        super.onResume()
        if (::binding.isInitialized) refreshContent()
    }

    private fun refreshContent() {
        showNotificationServiceWarning()
        applyAccentColor(dynamicAccentColor ?: resolveDefaultAccent())
        invalidateOptionsMenu()
    }

    override fun onUserInteraction() {
        if (::binding.isInitialized) opening.dismiss()
        super.onUserInteraction()
    }

    override fun onStop() {
        opening.dismiss()
        miniPlayerStarted = false
        // Every callback of this controller used to keep arriving while the app sat in the
        // background, and its playback-state callback restarted the progress ticker each time -
        // so a single play/pause brought the whole twice-a-second loop back for a screen nobody
        // could see. onStart registers it again and catches the views up.
        miniPlayerController?.unregisterCallback(miniPlayerCallback)
        stopProgressUpdates()
        progressHandler.removeCallbacks(lateArtworkCheck)
        progressHandler.postDelayed(releasePlayerImages, ARTWORK_GRACE_MS)
        super.onStop()
    }

    override fun onDestroy() {
        progressHandler.removeCallbacksAndMessages(null)
        if (::binding.isInitialized) binding.root.removeCallbacks(refreshAccent)
        // Neither window outlives the activity: left open over a rotation they leaked.
        mediaDetailsDialog?.dismiss()
        mediaDetailsDialog = null
        fullScreenArtDialog?.dismiss()
        fullScreenArtDialog = null
        miniPlayerController?.unregisterCallback(miniPlayerCallback)
        stopProgressUpdates()
        PreferenceManager.getDefaultSharedPreferences(this)
            .unregisterOnSharedPreferenceChangeListener(preferenceChangeListener)
        super.onDestroy()
    }

    /** The editor needs the whole page, even when a session starts while it is open.
     *  Keep the controller attached for the live preview and the current cover colour. */
    private fun refreshMiniPlayerVisibility() {
        val visible = tabsShown && miniPlayerController != null && miniPlayerPreferenceEnabled()
        binding.miniPlayer.isVisible = visible
        layOutBottom()
        updatePlayFabVisibility()

        if (visible) startProgressUpdates() else stopProgressUpdates()
    }

    /**
     * Keeps the content clear of the system bars, except at the bottom: there the tabs go on to the
     * end of the screen, and with them the mark of a touch on one.
     */
    private fun fitSystemBars() {
        // The tabs would pad themselves for all four sides, three of which are done here.
        ViewCompat.setOnApplyWindowInsetsListener(binding.bottomNav) { _, insets -> insets }
        ViewCompat.setOnApplyWindowInsetsListener(binding.mainContent) { content, insets ->
            val taken = SystemBars.taken(insets)
            content.setPadding(taken.left, taken.top, taken.right, 0)
            navigationBarHeight = taken.bottom
            navigationButtonsHeight = SystemBars.buttons(insets)
            layOutBottom()
            insets
        }
        layOutBottom()
    }

    /** Gives the page the room that the tabs and the mini player leave it. */
    private fun layOutBottom() {
        val miniPlayer = binding.miniPlayer.isVisible
        binding.bottomNav.updatePadding(bottom = navigationBarHeight)
        // While the tabs are on their way out they still are the end of the screen.
        val tabsThere = binding.bottomNav.isVisible
        binding.bottomContainer.isVisible = tabsThere

        val tabs = if (tabsShown) resources.getDimensionPixelSize(R.dimen.bottom_nav_height) else 0
        val player = if (miniPlayer) resources.getDimensionPixelSize(R.dimen.mini_player_height) else 0
        val covered = if (tabs + player == 0) 0 else tabs + player + navigationBarHeight
        binding.fragmentContainer.updatePadding(bottom = covered)
        _roomBelow.value = if (covered == 0) navigationBarHeight else 0
        SystemBars.veil(findViewById(android.R.id.content), if (covered == 0) navigationButtonsHeight else 0)

        val margin = maxOf(covered, navigationBarHeight) +
                resources.getDimensionPixelSize(R.dimen.fab_margin)
        for (button in listOf(binding.fab, binding.fabPlay)) {
            button.updateLayoutParams<ViewGroup.MarginLayoutParams> { bottomMargin = margin }
        }
    }

    /**
     * Shows or hides the four tabs. An area of the Watch tab hides them: Back is the way out of it,
     * and its settings have a better use for the room.
     */
    fun showTabs(show: Boolean, animate: Boolean = true) {
        if (tabsShown == show) return
        tabsShown = show
        val tabs = binding.bottomNav
        val bottom = binding.bottomContainer
        bottom.animate().cancel()
        tabs.animate().cancel()
        tabs.isVisible = true
        refreshMiniPlayerVisibility()

        val away = resources.getDimension(R.dimen.bottom_nav_height)
        val settle = Runnable {
            tabs.isVisible = show
            tabs.alpha = 1f
            bottom.translationY = 0f
            layOutBottom()
        }
        if (!animate) return settle.run()
        // Unless they are still on their way out, and turn around where they are.
        if (show && bottom.translationY == 0f) {
            bottom.translationY = away
            tabs.alpha = 0f
        }
        val curve: Interpolator =
                if (show) LinearOutSlowInInterpolator() else FastOutLinearInInterpolator()
        tabs.animate().alpha(if (show) 1f else 0f).setDuration(TABS_MOVE_MS)
        bottom.animate().translationY(if (show) 0f else away)
                .setDuration(TABS_MOVE_MS).setInterpolator(curve).withEndAction(settle)
    }

    private fun updateMiniPlayerMetadata(metadata: MediaMetadata?) {
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "—"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""

        binding.miniTitle.text = title
        binding.miniArtist.text = artist
        val hadDuration = miniPlayerDurationMs > 0L
        miniPlayerDurationMs = metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
        if (!hadDuration && miniPlayerDurationMs > 0L) startProgressUpdates()

        if (mediaDetailsDialog?.isShowing == true) {
            detailTitle?.text = title
            detailArtist?.text = artist
        }

        val art = artOf(metadata)
        applyMiniPlayerArt(art, if (art != null) albumArtDescription(metadata) else null)

        if (mediaDetailsDialog?.isShowing == true) {
            updateQueueList()
        }
    }

    private fun artOf(metadata: MediaMetadata?): Bitmap? =
            viewmodel.activeMediaSessionProvider.artworkFor(miniPlayerController, metadata)

    /** Puts [art] on the mini player (and the open details sheet) and derives the accent from it. */
    private fun applyMiniPlayerArt(art: Bitmap?, description: String?) {
        displayedMiniArt = art
        if (art != null) {
            binding.miniAlbumArt.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            binding.miniAlbumArt.setImageBitmap(art)
        } else {
            binding.miniAlbumArt.scaleType = android.widget.ImageView.ScaleType.CENTER
            binding.miniAlbumArt.setImageResource(R.drawable.ic_music_note)
        }
        if (mediaDetailsDialog?.isShowing == true) {
            if (art != null) {
                detailAlbumArt?.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
                detailAlbumArt?.setImageBitmap(art)
            } else {
                detailAlbumArt?.scaleType = android.widget.ImageView.ScaleType.CENTER
                detailAlbumArt?.setImageResource(R.drawable.ic_music_note)
            }
        }
        updateDynamicAccentFromArt(art, description)
    }

    /**
     * Whether two covers are the same picture.
     *
     * By content, not by reference: every metadata read from a session unparcels the cover into a
     * new Bitmap, so two reads of an unchanged cover are never the same object. The reference check
     * this replaces was therefore never true, and the accent was extracted again - and every view
     * re-tinted - on each progress tick.
     */
    private fun isSameArtwork(a: Bitmap?, b: Bitmap?): Boolean = when {
        a === b -> true
        a == null || b == null -> false
        else -> try {
            !a.isRecycled && !b.isRecycled && a.sameAs(b)
        } catch (e: RuntimeException) {
            false
        }
    }

    /** Reads the cover again shortly after a metadata change - see [LATE_ARTWORK_CHECKS_MS]. */
    private fun scheduleLateArtworkChecks() {
        progressHandler.removeCallbacks(lateArtworkCheck)
        if (!miniPlayerStarted) return
        LATE_ARTWORK_CHECKS_MS.forEach { progressHandler.postDelayed(lateArtworkCheck, it) }
    }

    private fun updatePlayFabVisibility() {
        progressHandler.removeCallbacks(playFabRunnable)
        progressHandler.postDelayed(playFabRunnable, 250)
    }

    /** Black or white for an icon on the accent-filled FAB, whichever reads better on it. */
    private fun contrastIconColor(bgColor: Int): android.content.res.ColorStateList =
            android.content.res.ColorStateList.valueOf(SvtfsAccent.foregroundFor(bgColor))

    private fun applyAccentColor(color: Int) {
        // Persist the accent actually being displayed so standalone dialog activities
        // (action picker/editor) can match it via SvtfsAccent.resolve - the dynamic
        // album-art color exists nowhere else.
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (prefs.getInt(SvtfsAccent.CURRENT_ACCENT_PREF, 0) != color) {
            prefs.edit().putInt(SvtfsAccent.CURRENT_ACCENT_PREF, color).apply()
        }

        // The second design gives each part its own colour, and the accent never changes under it.
        if (PhoneTheme.isExpressive(this)) {
            binding.navView.getHeaderView(0).findViewById<ImageView>(R.id.drawer_app_logo)?.imageTintList =
                ContextCompat.getColorStateList(this, R.color.svtfs_strong)
            if (lastAppliedAccentColor != color) invalidateOptionsMenu()
            lastAppliedAccentColor = color
            return
        }

        val csl = android.content.res.ColorStateList.valueOf(color)
        val fabIconCsl = contrastIconColor(color)
        binding.miniProgress.progressTintList = csl
        binding.miniProgress.thumbTintList = csl
        binding.miniPlayPause.imageTintList = csl
        binding.fabPlay.backgroundTintList = csl
        binding.fabPlay.imageTintList = fabIconCsl
        binding.fab.backgroundTintList = csl
        binding.fab.imageTintList = fabIconCsl
        detailSeekBar?.progressTintList = csl
        detailSeekBar?.thumbTintList = csl
        detailPlayPause?.imageTintList = csl

        val states = arrayOf(
            intArrayOf(android.R.attr.state_checked),
            intArrayOf()
        )
        val colors = intArrayOf(
            accentTextColor(color),
            ContextCompat.getColor(this, R.color.svtfs_nav_inactive)
        )
        val colorStateList = android.content.res.ColorStateList(states, colors)
        binding.bottomNav.itemIconTintList = colorStateList
        binding.bottomNav.itemTextColor = colorStateList

        // Apply to nav drawer header (logo + ABOUT label)
        val navHeader = binding.navView.getHeaderView(0)
        applyAccentColorToViewTree(navHeader, color)
        navHeader.findViewById<ImageView>(R.id.drawer_app_logo)?.imageTintList = csl

        if (mediaDetailsDialog?.isShowing == true) {
            updateQueueList()
        }

        applyAccentColorToFragmentView(currentFragment, color)
        // The update badge and the bell's mark take the accent when the menu is prepared, so a new
        // accent asks for it.
        if (lastAppliedAccentColor != color) invalidateOptionsMenu()
        lastAppliedAccentColor = color
    }

    private fun startProgressUpdates() {
        progressHandler.removeCallbacks(progressRunnable)
        // Playback callbacks still arrive while the theme editor has the screen.
        if (!miniPlayerStarted || !binding.miniPlayer.isVisible) return
        updateMiniPlayerProgress()
    }

    private fun stopProgressUpdates() {
        progressHandler.removeCallbacks(progressRunnable)
    }

    /**
     * Advances the progress bar one tick and schedules the next.
     *
     * Works entirely from [miniPlayerState] and [miniPlayerDurationMs], which the controller's
     * callbacks keep current, so a tick makes no binder call at all. And it removes any pending
     * tick before posting its own: a caller that ran it directly while a chain was already going
     * (opening the details sheet did) otherwise started a second chain alongside the first.
     */
    private fun updateMiniPlayerProgress() {
        progressHandler.removeCallbacks(progressRunnable)
        val state = miniPlayerState ?: return
        val duration = miniPlayerDurationMs
        if (duration > 0) {
            val elapsed = SystemClock.elapsedRealtime() - state.lastPositionUpdateTime
            val pos = (state.position + (elapsed * state.playbackSpeed).toLong()).coerceAtLeast(0L)
            val progressPercent = ((pos.toFloat() / duration) * 1000).toInt().coerceIn(0, 1000)

            if (!isSeeking) {
                binding.miniProgress.progress = progressPercent
            }

            // Update dialog progress if showing
            if (mediaDetailsDialog?.isShowing == true && !isSeeking) {
                detailSeekBar?.progress = progressPercent
                detailTimeElapsed?.text = formatTime(pos)
                detailTimeTotal?.text = formatTime(duration)
            }
        }
        if (miniPlayerStarted && duration > 0 && state.isPlaying()) {
            progressHandler.postDelayed(progressRunnable, PROGRESS_TICK_MS)
        }
    }

    private fun albumArtDescription(metadata: MediaMetadata?): String? {
        if (metadata == null) return null
        return metadata.getString(MediaMetadata.METADATA_KEY_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM_ART_URI)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_ALBUM)
            ?: metadata.getString(MediaMetadata.METADATA_KEY_TITLE)
    }

    private fun updateDynamicAccentFromArt(art: Bitmap?, description: String?) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (!prefs.getBoolean("dynamic_accent_color", true) || PhoneTheme.usesSystemColors(this)) {
            if (dynamicAccentColor != null) {
                dynamicAccentColor = null
                lastPaletteArt = null
                lastPaletteDescription = null
                applyAccentColor(resolveDefaultAccent())
            }
            return
        }

        if (dynamicAccentColor != null && description == lastPaletteDescription &&
                isSameArtwork(art, lastPaletteArt)) {
            return
        }
        lastPaletteArt = art
        lastPaletteDescription = description

        if (art == null) {
            dynamicAccentColor = null
            applyAccentColor(resolveDefaultAccent())
            return
        }

        val generation = ++paletteGeneration
        if (prefs.getBoolean(SvtfsAccent.FOLLOWS_WATCH_PREF, false)) {
            // The colour the watch's current theme gives this cover, worked out the way the watch
            // does it (WatchThemeAccent), so the app and the wrist wear the same colour.
            val watchSide = connectedWatchInfo().value?.watchInfo
                    ?.let { minOf(it.displayWidth, it.displayHeight) }?.coerceAtLeast(0) ?: 0
            lifecycleScope.launch {
                val watchColor = withContext(Dispatchers.Default) {
                    runCatching { WatchThemeAccent.of(prefs, art, watchSide) }.getOrNull()
                }
                if (generation != paletteGeneration || art !== lastPaletteArt) return@launch
                // Moved only as far as a mark needs to be seen on the app's background: softening
                // it as well would undo the match.
                val extracted = CoverAccent.of(
                        watchColor ?: resolveDefaultAccent(),
                        desaturated = false,
                        background = PhoneTheme.background(this@MainActivity))
                val alreadyShowing = extracted == dynamicAccentColor && extracted == lastAppliedAccentColor
                dynamicAccentColor = extracted
                if (!alreadyShowing) applyAccentColor(extracted)
            }
            return
        }
        Palette.from(art).generate { palette ->
            if (generation != paletteGeneration || art !== lastPaletteArt) {
                return@generate
            }

            val extracted = CoverAccent.of(
                    extractAccentFromPalette(palette),
                    desaturated = prefs.getBoolean("desaturated_color", true),
                    background = PhoneTheme.background(this))

            // A new cover often lands on the colour already showing (the next track of the same
            // album). Re-tinting walks every view in the activity, so it waits for a real change.
            val alreadyShowing = extracted == dynamicAccentColor && extracted == lastAppliedAccentColor
            dynamicAccentColor = extracted
            if (!alreadyShowing) applyAccentColor(extracted)
        }
    }

    private fun extractAccentFromPalette(palette: Palette?): Int {
        if (palette == null) {
            return resolveDefaultAccent()
        }
        return listOf(
            palette.vibrantSwatch,
            palette.mutedSwatch,
            palette.lightVibrantSwatch,
            palette.darkVibrantSwatch,
            palette.lightMutedSwatch,
            palette.darkMutedSwatch,
            palette.dominantSwatch
        ).firstNotNullOfOrNull { it?.rgb } ?: resolveDefaultAccent()
    }

    private fun updateMiniPlayerPlayState(state: PlaybackState?) {
        miniPlayerState = state
        val playing = state?.isPlaying() == true
        val icon = if (playing) R.drawable.ic_nav_stopped else R.drawable.ic_nav_playing
        // The label has to move with the icon, not just accompany it: a button that reads
        // "Play" while showing a pause glyph is worse for a screen reader than an unlabelled
        // one. The details dialog carried the icon swap alone until it was given a label at all.
        val label = getString(if (playing) R.string.action_pause else R.string.action_play)
        binding.miniPlayPause.setImageResource(icon)
        binding.miniPlayPause.contentDescription = label
        updatePlayFabVisibility()

        // Update dialog play/pause button if showing
        if (mediaDetailsDialog?.isShowing == true) {
            detailPlayPause?.setImageResource(icon)
            detailPlayPause?.contentDescription = label
        }
    }

    private fun formatTime(ms: Long): String = TrackTimeFormat.format(ms)

    /**
     * Feeds the queue sheet.
     *
     * Builds the whole row list and hands it to the adapter, which diffs it - so a refresh while
     * the sheet is open (a track change, an accent change) redraws only what moved instead of
     * tearing the list down and rebuilding every row, which is what the hand-inflated column had
     * to do and what made a scroll position impossible to keep.
     */
    private fun updateQueueList() {
        val adapter = queueAdapter ?: return
        val list = detailQueueList ?: return
        val queue = miniPlayerController?.queue
        val activeQueueId = miniPlayerController?.playbackState?.activeQueueItemId ?: -1L
        queueSheetActiveId = activeQueueId

        val empty = queue.isNullOrEmpty()
        detailQueueEmpty?.visibility = if (empty) View.VISIBLE else View.GONE
        list.visibility = if (empty) View.GONE else View.VISIBLE
        detailQueueHeader?.text = if (empty) {
            getString(R.string.queue_header)
        } else {
            // The count is the one thing the header can say that the list itself cannot: how much
            // is below the fold.
            resources.getQuantityString(
                    R.plurals.queue_header_count, queue!!.size, queue.size)
        }
        if (empty) {
            adapter.submitList(emptyList())
            return
        }

        // Resolved once per rebuild rather than per row: the switch is one preference read, and a
        // toggle landing mid-build would otherwise give a half-remote list.
        adapter.setAllowRemoteArtwork(QueueArtworkResolver.remoteArtworkEnabled(this))
        adapter.accentColor = dynamicAccentColor ?: resolveDefaultAccent()

        val activeIndex = queue.indexOfFirst { it.queueId == activeQueueId }
        val rows = queue.mapIndexed { index, item ->
            QueueAdapter.Row(
                    item = item,
                    position = index + 1,
                    isPlaying = item.queueId == activeQueueId,
                    // Only dim when the playing entry is actually known: with no active id every
                    // row would compare as "past" and the whole list would fade out.
                    isPast = activeIndex >= 0 && index < activeIndex)
        }
        val hadRows = adapter.itemCount > 0
        adapter.submitList(rows) {
            // Open on the track being played rather than at the top, the way the watch queue does
            // - on anything longer than a screenful the playing entry is otherwise below the fold.
            // Only on the first fill, so a later refresh cannot yank a scrolled list back.
            if (!hadRows && activeIndex > 0) {
                // The row *before* the playing one goes to the top, so there is a line of context
                // above it rather than the playing track pinned flush against the edge. Expressed
                // as a position rather than a pixel offset, which would have to track row height.
                (list.layoutManager as? androidx.recyclerview.widget.LinearLayoutManager)
                        ?.scrollToPositionWithOffset(activeIndex - 1, 0)
            }
        }
    }

    private fun showMediaDetailsDialog() {
        val dialog = BottomSheetDialog(this)
        val dialogView = layoutInflater.inflate(R.layout.dialog_media_details, null)
        dialog.setContentView(dialogView)

        mediaDetailsDialog = dialog

        detailAlbumArt = dialogView.findViewById(R.id.detail_album_art)
        detailTitle = dialogView.findViewById(R.id.detail_title)
        detailArtist = dialogView.findViewById(R.id.detail_artist)
        detailSeekBar = dialogView.findViewById(R.id.detail_seek_bar)
        detailTimeElapsed = dialogView.findViewById(R.id.detail_time_elapsed)
        detailTimeTotal = dialogView.findViewById(R.id.detail_time_total)
        detailPlayPause = dialogView.findViewById(R.id.detail_play_pause)
        detailQueueList = dialogView.findViewById(R.id.detail_queue_list)
        detailQueueEmpty = dialogView.findViewById(R.id.detail_queue_empty)
        detailQueueHeader = dialogView.findViewById(R.id.queue_header)
        val adapter = QueueAdapter(lifecycleScope) { item ->
            miniPlayerController?.transportControls?.skipToQueueItem(item.queueId)
            // The controller reports the move through onPlaybackStateChanged, which already
            // refreshes this list; the delayed pass is the fallback for a player that changes the
            // active item without publishing a new state.
            progressHandler.postDelayed({ updateQueueList() }, QUEUE_SELECTION_SETTLE_MS)
        }
        queueAdapter = adapter
        detailQueueList?.layoutManager =
                androidx.recyclerview.widget.LinearLayoutManager(this)
        detailQueueList?.adapter = adapter
        // Nothing in this list animates on its own; the default change animation made a row blink
        // white every time the playing entry moved.
        detailQueueList?.itemAnimator = null

        detailTitle?.isSelected = true
        detailArtist?.isSelected = true

        detailAlbumArt?.setOnClickListener {
            val art = displayedMiniArt
            if (art != null) showAlbumArtFullscreen(art)
        }

        val prevBtn = dialogView.findViewById<ImageButton>(R.id.detail_prev)
        val nextBtn = dialogView.findViewById<ImageButton>(R.id.detail_next)

        prevBtn.setOnClickListener {
            miniPlayerController?.transportControls?.skipToPrevious()
        }
        nextBtn.setOnClickListener {
            miniPlayerController?.transportControls?.skipToNext()
        }
        detailPlayPause?.setOnClickListener {
            val controls = miniPlayerController?.transportControls ?: return@setOnClickListener
            if (miniPlayerController?.isPlaying() == true) controls.pause() else controls.play()
        }

        detailSeekBar?.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(seekBar: SeekBar?, progress: Int, fromUser: Boolean) {}

            override fun onStartTrackingTouch(seekBar: SeekBar?) {
                isSeeking = true
            }

            override fun onStopTrackingTouch(seekBar: SeekBar?) {
                isSeeking = false
                val controller = miniPlayerController
                val duration = controller?.metadata?.getLong(MediaMetadata.METADATA_KEY_DURATION) ?: -1L
                if (duration > 0 && seekBar != null) {
                    val newPos = (seekBar.progress.toFloat() / 1000 * duration).toLong()
                    controller?.transportControls?.seekTo(newPos)
                }
            }
        })

        dialog.setOnDismissListener {
            mediaDetailsDialog = null
            queueSheetActiveId = null
            detailAlbumArt = null
            detailTitle = null
            detailArtist = null
            detailSeekBar = null
            detailTimeElapsed = null
            detailTimeTotal = null
            detailPlayPause = null
            detailQueueList?.adapter = null
            detailQueueList = null
            detailQueueEmpty = null
            detailQueueHeader = null
            queueAdapter = null
        }

        // Before the rest, so that the views are attached to the window. The list inside scrolls, so
        // the sheet itself does not follow the finger.
        SvtfsSheet.show(dialog, draggable = false)

        // Then populate with current data (views are now ready)
        val metadata = miniPlayerController?.metadata
        val title = metadata?.getString(MediaMetadata.METADATA_KEY_TITLE) ?: "\u2014"
        val artist = metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: metadata?.getString(MediaMetadata.METADATA_KEY_ALBUM_ARTIST) ?: ""
        detailTitle?.text = title
        detailTitle?.isSelected = true
        detailArtist?.text = artist
        detailArtist?.isSelected = true

        val art = displayedMiniArt ?: artOf(metadata)
        if (art != null) {
            detailAlbumArt?.scaleType = android.widget.ImageView.ScaleType.CENTER_CROP
            detailAlbumArt?.setImageBitmap(art)
        } else {
            detailAlbumArt?.scaleType = android.widget.ImageView.ScaleType.CENTER
            detailAlbumArt?.setImageResource(R.drawable.ic_music_note)
        }

        // Apply current dynamic color to the dialog SeekBar and play button
        val accentColor = dynamicAccentColor ?: resolveDefaultAccent()
        val accentCsl = android.content.res.ColorStateList.valueOf(accentColor)
        detailSeekBar?.progressTintList = accentCsl
        detailSeekBar?.thumbTintList = accentCsl
        detailPlayPause?.imageTintList = accentCsl
        if (PhoneTheme.isExpressive(this)) detailPlayPause?.apply {
            foreground = background
            setBackgroundResource(R.drawable.center_button_bg)
            backgroundTintList = ContextCompat.getColorStateList(context, R.color.svtfs_strong)
            imageTintList = ContextCompat.getColorStateList(context, R.color.svtfs_on_strong)
        }

        updateMiniPlayerPlayState(miniPlayerController?.playbackState)
        // Through startProgressUpdates rather than a direct tick, which would have begun a second
        // chain of ticks beside the one already running - one more for every time the sheet opened.
        startProgressUpdates()
        updateQueueList()
    }

    private fun showAlbumArtFullscreen(bitmap: android.graphics.Bitmap) {
        val dialog = android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen)
        fullScreenArtDialog = dialog
        val imageView = android.widget.ImageView(this).apply {
            setImageBitmap(bitmap)
            scaleType = android.widget.ImageView.ScaleType.FIT_CENTER
            setBackgroundColor(android.graphics.Color.BLACK)
        }

        val downloadBtn = android.widget.Button(this).apply {
            PhoneTypeface.applyTo(this)
            text = getString(R.string.download_album_art)
            setTextColor(android.graphics.Color.WHITE)
            setBackgroundColor(0xCC000000.toInt())
            setPadding(48, 24, 48, 24)
        }
        downloadBtn.setOnClickListener { saveAlbumArtToGallery(bitmap) }

        val root = android.widget.FrameLayout(this)
        root.addView(imageView, android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
            android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        ))
        val btnLp = android.widget.FrameLayout.LayoutParams(
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
            android.widget.FrameLayout.LayoutParams.WRAP_CONTENT,
            android.view.Gravity.BOTTOM or android.view.Gravity.CENTER_HORIZONTAL
        ).also { it.bottomMargin = 64 }
        root.addView(downloadBtn, btnLp)

        root.setOnClickListener { dialog.dismiss() }
        dialog.setContentView(root)
        dialog.show()
    }

    /** The cover waiting for the storage permission that Android 9 and older need to save it. */
    private var pendingAlbumArtSave: android.graphics.Bitmap? = null
    private val storagePermissionLauncher = registerForActivityResult(
            ActivityResultContracts.RequestPermission()) { granted ->
        val bitmap = pendingAlbumArtSave
        pendingAlbumArtSave = null
        if (bitmap == null) return@registerForActivityResult
        if (granted) saveAlbumArtToGallery(bitmap) else Notice.error(this, R.string.album_art_save_error)
    }

    private fun saveAlbumArtToGallery(bitmap: android.graphics.Bitmap) {
        val title = miniPlayerController?.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?.replace(Regex("[^a-zA-Z0-9_\\-]"), "_") ?: "album_art"
        val filename = "${title}_${System.currentTimeMillis()}.jpg"

        if (android.os.Build.VERSION.SDK_INT < android.os.Build.VERSION_CODES.Q &&
                ContextCompat.checkSelfPermission(this,
                        android.Manifest.permission.WRITE_EXTERNAL_STORAGE) !=
                android.content.pm.PackageManager.PERMISSION_GRANTED) {
            // Declared in the manifest but never asked for, so on Android 6 to 9 every save failed.
            pendingAlbumArtSave = bitmap
            storagePermissionLauncher.launch(android.Manifest.permission.WRITE_EXTERNAL_STORAGE)
            return
        }

        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.Q) {
            val images = android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            val values = android.content.ContentValues().apply {
                put(android.provider.MediaStore.Images.Media.DISPLAY_NAME, filename)
                put(android.provider.MediaStore.Images.Media.MIME_TYPE, "image/jpeg")
                put(android.provider.MediaStore.Images.Media.RELATIVE_PATH,
                    android.os.Environment.DIRECTORY_PICTURES + "/Svartifoss")
                // Hidden from the gallery until the picture is whole.
                put(android.provider.MediaStore.Images.Media.IS_PENDING, 1)
            }
            var uri: android.net.Uri? = null
            try {
                uri = contentResolver.insert(images, values)
                        ?: throw java.io.IOException("MediaStore refused the picture")
                val written = contentResolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 95, out)
                } ?: false
                if (!written) throw java.io.IOException("Could not write the picture")
                contentResolver.update(uri, android.content.ContentValues().apply {
                    put(android.provider.MediaStore.Images.Media.IS_PENDING, 0)
                }, null, null)
                Notice.done(this, R.string.album_art_saved)
            } catch (e: Exception) {
                // No empty entry left behind in the gallery.
                uri?.let { runCatching { contentResolver.delete(it, null, null) } }
                Notice.error(this, R.string.album_art_save_error)
            }
        } else {
            try {
                @Suppress("DEPRECATION")
                val path = android.provider.MediaStore.Images.Media.insertImage(
                    contentResolver, bitmap, title, null)
                if (path != null) {
                    Notice.done(this, R.string.album_art_saved)
                } else {
                    Notice.error(this, R.string.album_art_save_error)
                }
            } catch (e: Exception) {
                Notice.error(this, R.string.album_art_save_error)
            }
        }
    }

    private fun setupNavDrawerHeader() {
        val header = binding.navView.getHeaderView(0)
        header.findViewById<TextView>(R.id.drawer_version_text)?.let { versionText ->
            versionText.text = getString(R.string.drawer_version_format,
                    com.svartifoss.snfell.util.VersionLabel.phone)
        }

        // The support section differs per distribution: Buy Me a Coffee and Ko-fi links in the
        // github build, a tip sold through Google Play Billing in the Play build, whose Payments
        // policy forbids a button leading to any other way of paying. Each flavor supplies this
        // object and its own layout (src/github, src/play); nothing of either is in src/main.
        DrawerSupportSection.bind(this, header)
    }

    private fun swapFragment(newFragment: Fragment) {
        supportFragmentManager.beginTransaction()
                .replace(R.id.fragment_container, newFragment)
                .commitNow()
        updateCurrentFragment(newFragment)
    }

    private fun updateCurrentFragment(newFragment: Fragment?) {
        currentFragment = newFragment
        if (newFragment == null) return
        // Only an area of the Watch tab goes without them, and it says so itself.
        if (newFragment !is WatchFaceFragment) showTabs(true, animate = false)

        if (newFragment is FabFragment) {
            binding.fab.let {
                it.show()
                newFragment.prepareFab(it)
            }
        } else {
            binding.fab.hide()
        }

        // Keep play FAB visibility updated based on fragment changes
        updatePlayFabVisibility()
        // Accent color is applied via FragmentLifecycleCallbacks.onFragmentViewCreated
    }

    private fun applyAccentColorToFragmentView(fragment: Fragment?, color: Int) {
        val view = fragment?.view ?: return
        applyAccentColorToViewTree(view, color)

        if (fragment is androidx.preference.PreferenceFragmentCompat) {
            // The traversal above already visited every attached row.
            val recyclerView = fragment.listView ?: return
            trackAccentOnPreferenceList(recyclerView)
        }
    }

    /**
     * Keeps a preference list on the accent for as long as it is on screen. Two things undo it and
     * each needs its own hook.
     *
     * A row that scrolls in or is created is bound and *then* attached, so the attach callback
     * sees its final state and recolors it.
     *
     * A row that is **rebound in place** is not detached, so that callback never fires again - and
     * `PreferenceGroupAdapter.onBindViewHolder` calls `PreferenceViewHolder.resetState()`, which
     * puts every title back to the color it was inflated with. For a category header that is the
     * static `svtfs_accent` (sage green), so the first rebind of "Community themes" or "Updates"
     * turned it green for good while a header nothing had rebound stayed on the accent. Any change
     * to the list (a summary arriving, a category shown or hidden) rebinds rows, and a rebind only
     * happens while the list is laid out, so the titles are put back after each layout, before the
     * frame is drawn. Only titles are touched: they are the one thing `resetState` restores, and
     * setting a text color only invalidates, so this cannot start another layout.
     */
    private fun trackAccentOnPreferenceList(list: RecyclerView) {
        if (PhoneTheme.isExpressive(this)) return
        if (list.getTag(R.id.tag_accent_listener_attached) == true) return
        list.setTag(R.id.tag_accent_listener_attached, true)
        list.addOnChildAttachStateChangeListener(object : RecyclerView.OnChildAttachStateChangeListener {
            override fun onChildViewAttachedToWindow(child: View) {
                applyAccentColorToViewTree(child, dynamicAccentColor ?: resolveDefaultAccent())
            }

            override fun onChildViewDetachedFromWindow(child: View) {}
        })
        list.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
            val readable = accentTextColor(dynamicAccentColor ?: resolveDefaultAccent())
            for (i in 0 until list.childCount) {
                val holder = list.getChildViewHolder(list.getChildAt(i))
                        as? androidx.preference.PreferenceViewHolder ?: continue
                val title = holder.findViewById(android.R.id.title) as? android.widget.TextView ?: continue
                if (title.getTag(R.id.tag_uses_accent) == true && title.currentTextColor != readable) {
                    title.setTextColor(readable)
                }
            }
        }
    }

    fun applyAccentToView(view: View) {
        val color = dynamicAccentColor ?: resolveDefaultAccent()
        applyAccentColorToViewTree(view, color)
    }

    /** The accent actually on screen right now - the live dynamic (album-art) color when one
     *  is active, else custom/default. Unlike SvtfsAccent.resolve this never returns a stale
     *  persisted value, so in-activity UI (settings dialogs, the accent dot) should prefer it. */
    fun currentAccentColor(): Int = dynamicAccentColor ?: resolveDefaultAccent()

    /**
     * Accent adapted for small labels drawn directly on the app background. Album artwork can
     * yield almost any color; using it unmodified for selected tab/navigation text made some
     * combinations unreadable even though the decorative indicator itself still looked fine.
     */
    private fun accentTextColor(accent: Int): Int = SvtfsAccent.contrastSafe(
            accent, PhoneTheme.background(this), minimumContrast = 4.5)

    /** Resolve resource history and text contrast once for the entire view tree. */
    private inner class TreeAccent(val color: Int, val staticAccent: Set<Int>) {
        val previousAccent = lastAppliedAccentColor
        val csl = android.content.res.ColorStateList.valueOf(color)
        val readableAccent = accentTextColor(color)
        val readableCsl = android.content.res.ColorStateList.valueOf(readableAccent)
        val switchAccent by lazy(LazyThreadSafetyMode.NONE) {
            SvtfsAccent.contrastSafe(this@MainActivity, color)
        }
    }

    private fun applyAccentColorToViewTree(view: View, color: Int) {
        if (PhoneTheme.isExpressive(this)) return
        applyAccentToSubtree(view, TreeAccent(color, AccentResources.staticAccentValues(this)))
    }

    private fun applyAccentToSubtree(view: View, palette: TreeAccent) {
        val color = palette.color
        // Complex controls with stateful foreground/background pairs must recolor themselves as a
        // unit. Traversing their children would flatten those state lists to one accent color and
        // can produce accent text on an accent fill (the compact Watch Text editor is one such
        // surface). The owning view refreshes itself whenever the runtime accent changes.
        if (view.getTag(R.id.tag_handles_accent_locally) == true) return

        if (view is TabLayout) {
            view.setSelectedTabIndicatorColor(color)
            val inactive = ContextCompat.getColor(this, R.color.svtfs_text_secondary)
            val selected = palette.readableAccent
            val currentColors = view.tabTextColors
            val currentSelected = currentColors?.getColorForState(
                intArrayOf(android.R.attr.state_selected),
                currentColors.defaultColor
            )

            // Material rebuilds/re-measures every tab label whenever setTabTextColors is called,
            // even when both colors are unchanged. Avoiding that redundant update removes the
            // brief vertical jump that used to happen as a page became selected.
            if (currentColors?.defaultColor != inactive || currentSelected != selected) {
                view.setTabTextColors(inactive, selected)
            }
            // TabLayout owns internal TextViews whose implementation is not part of its public
            // contract. Tint the component once and do not recolor those children with the raw
            // album accent below.
            return
        }

        val staticAccent = palette.staticAccent
        val previousAccent = palette.previousAccent
        val csl = palette.csl
        val readableAccent = palette.readableAccent
        val readableCsl = palette.readableCsl
        if (view is SwitchCompat) {
            SvtfsAccent.applyToSwitch(view, palette.switchAccent)
            view.jumpDrawablesToCurrentState()
        } else if (view is android.widget.CompoundButton) {
            view.buttonTintList = csl
        } else if (view is android.widget.SeekBar) {
            view.progressTintList = csl
            view.thumbTintList = csl
        } else if (view is com.google.android.material.floatingactionbutton.FloatingActionButton) {
            view.backgroundTintList = csl
        } else if (view is com.google.android.material.button.MaterialButton) {
            // Stroke/background were previously overwritten unconditionally on every
            // MaterialButton, regardless of whether that button's style actually wanted an
            // accent-colored stroke or fill. That turned e.g. SvtfsGestureButton's neutral gray
            // divider stroke into a stray pink outline, and silently solidified a TextButton's
            // near-transparent ripple-tint background into an opaque accent-colored block
            // (hiding its own text, since the text got recolored to the same accent). Both are
            // now gated the same way text color already was: only follow the accent if the
            // button's OWN stroke/background was already tracking it.
            if (view.getTag(R.id.tag_uses_accent_stroke) == true ||
                usesAccentTint(view.strokeColor?.defaultColor, staticAccent, previousAccent)) {
                view.strokeColor = csl
                view.setTag(R.id.tag_uses_accent_stroke, true)
            }
            // Icon tint follows the accent only when it was accent to begin with (e.g. the
            // palette icon on "Change icon") - unconditionally tinting used to recolor every
            // action icon on the gesture buttons. Ripple is deliberately untouched: press
            // highlights are theme-neutral now (see colorControlHighlight in styles.xml), and
            // the old unconditional opaque-accent ripple was part of the mismatched-color mess.
            if (view.getTag(R.id.tag_uses_accent_icon) == true ||
                usesAccentTint(view.iconTint?.defaultColor, staticAccent, previousAccent)) {
                view.iconTint = readableCsl
                view.setTag(R.id.tag_uses_accent_icon, true)
            }
            if (view.getTag(R.id.tag_uses_accent) == true ||
                usesAccentTint(view.currentTextColor, staticAccent, previousAccent)) {
                view.setTextColor(readableAccent)
                view.setTag(R.id.tag_uses_accent, true)
            }
            // Uses its own tag, never the text-color one above: those used to share a single
            // tag, so a button with accent-colored TEXT (extremely common, e.g. the dialog's OK
            // button) would flag the tag as "true" once, and from then on this background block
            // would also fire for that same view even though its background was never meant to
            // track the accent at all.
            val originalBackgroundAlpha = view.backgroundTintList?.defaultColor
                ?.let { android.graphics.Color.alpha(it) } ?: 0
            // A translucent/near-transparent tint (a TextButton/OutlinedButton's ripple-mask
            // color, typically) is never a genuine solid fill - leave it alone entirely rather
            // than guessing at how to retint it. Only a clearly opaque fill (a real filled CTA
            // button) is eligible to follow the accent.
            if (originalBackgroundAlpha > 200 &&
                (view.getTag(R.id.tag_uses_accent_background) == true ||
                    usesAccentTint(view.backgroundTintList?.defaultColor, staticAccent, previousAccent))) {
                view.backgroundTintList = csl
                view.setTag(R.id.tag_uses_accent_background, true)
            }
        } else if (view is android.widget.Button) {
            if (view.getTag(R.id.tag_uses_accent) == true ||
                usesAccentTint(view.currentTextColor, staticAccent, previousAccent)) {
                view.setTextColor(readableAccent)
                view.setTag(R.id.tag_uses_accent, true)
            }
        } else if (view is ImageView) {
            if (view.getTag(R.id.tag_uses_accent) == true ||
                usesAccentTint(view.imageTintList?.defaultColor, staticAccent, previousAccent)) {
                view.imageTintList = readableCsl
                view.setTag(R.id.tag_uses_accent, true)
            }
        } else if (view is android.widget.EditText) {
            // Selection UI (highlight, cursor, teardrop handles) and the focused underline all come
            // from the theme's colorControlActivated (static sage), resolved once at inflation, and
            // can never follow a runtime accent - so tint them explicitly. Shared with the
            // standalone dialog activities via SvtfsAccent. Handled before the TextView branch below
            // (EditText is a TextView).
            SvtfsAccent.applyToEditText(view, color)
        } else if (view is android.widget.TextView) {
            if (view.getTag(R.id.tag_uses_accent) == true ||
                usesAccentTint(view.currentTextColor, staticAccent, previousAccent)) {
                view.setTextColor(readableAccent)
                view.setTag(R.id.tag_uses_accent, true)
            }
        }

        // Plain View with solid accent background (e.g. active queue indicator bar)
        // Plain decorative Views only (e.g. the active-queue indicator bar). Buttons/labels/icons
        // are TextView/ImageView subclasses and MUST be excluded: they set the shared
        // tag_uses_accent for their TEXT/image tint above, and this block reading that same tag
        // used to then flood their BACKGROUND with opaque accent too - that was the "solid block
        // hiding its own text" bug on the dialog's OK / Change-icon buttons. It also gets its own
        // background tag now, so no text-tracking view can ever opt it in by accident.
        if (view !is android.view.ViewGroup &&
            view !is android.widget.TextView &&
            view !is ImageView) {
            if (view.getTag(R.id.tag_uses_accent_background) == true ||
                usesAccentTint(view.backgroundTintList?.defaultColor, staticAccent, previousAccent) ||
                usesAccentTint(
                    (view.background as? android.graphics.drawable.ColorDrawable)?.color,
                    staticAccent,
                    previousAccent
                )) {
                view.backgroundTintList = csl
                view.setTag(R.id.tag_uses_accent_background, true)
            }
        }

        if (view is android.view.ViewGroup) {
            for (i in 0 until view.childCount) {
                applyAccentToSubtree(view.getChildAt(i), palette)
            }
        }
    }

    private fun usesAccentTint(color: Int?, staticAccent: Set<Int>, previousAccent: Int?): Boolean {
        if (color == null) return false
        return color in staticAccent || color == previousAccent
    }

    /**
     * Surfaces the missing notification-access permission, which the app cannot read any media
     * session without. The explaining dialog interrupts **once** per install - it is worth one
     * interruption because nothing in the app works until it is granted - and from then on the
     * state lives in the mark on the toolbar's bell and in the window it opens ([showBellMark]).
     * Re-showing the modal on every [onResume] (the previous behavior) taxed exactly the user who
     * had already read it and chosen to grant it later, since the dialog is dismissible and the
     * condition therefore stays true.
     */
    private fun showNotificationServiceWarning() {
        if (NotificationService.isEnabled(this)) return

        val prefs = PreferenceManager.getDefaultSharedPreferences(this)
        if (prefs.getBoolean(NOTIFICATION_ACCESS_PROMPTED_PREF, false)) return
        prefs.edit().putBoolean(NOTIFICATION_ACCESS_PROMPTED_PREF, true).apply()

        openSetupCheck()
    }

    private fun openSetupCheck() {
        startActivity(Intent(this, SetupCheckActivity::class.java))
    }

    /** The setup check says the same about the watch, so while it still has something to ask this
     *  dialog would only be a second voice. */
    override fun onWatchAppInstalledResult(watchAppInstalled: Boolean) {
        if (!waitingForWelcome && NotificationService.isEnabled(this)) super.onWatchAppInstalledResult(watchAppInstalled)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CODE_SETTINGS_SEARCH) {
            if (resultCode == RESULT_OK && data != null) openSearchResult(data)
            return
        }
        currentFragment?.onActivityResult(requestCode, resultCode, data)
    }

    /**
     * Navigation half of the settings search: the search screen returns which tab, section and
     * preference key was chosen, and this puts the user on it.
     *
     * The target is stashed rather than passed, because switching tabs goes through the bottom
     * navigation listener, which is what constructs the fragment - so the listener picks it up on
     * its way past. When the wanted tab is already selected, setting `selectedItemId` to it fires
     * nothing at all, so that case swaps the fragment directly instead of silently doing nothing.
     */
    private fun openSearchResult(data: Intent) {
        val tab = data.getStringExtra(SettingsSearchActivity.EXTRA_TARGET_TAB) ?: return
        val section = data.getStringExtra(SettingsSearchActivity.EXTRA_TARGET_SECTION) ?: return
        val key = data.getStringExtra(SettingsSearchActivity.EXTRA_TARGET_KEY) ?: return
        pendingSearchTarget = Triple(tab, section, key)

        val targetItem = when (tab) {
            SettingsSearchActivity.TAB_CONTROLS -> R.id.controls
            SettingsSearchActivity.TAB_WATCH_FACE -> R.id.watch_face
            else -> R.id.settings
        }
        if (binding.bottomNav.selectedItemId == targetItem) {
            val target = consumeSearchTarget(tab)
            swapFragment(when (tab) {
                SettingsSearchActivity.TAB_CONTROLS -> ControlsFragment.newInstance(openIcons = true)
                SettingsSearchActivity.TAB_WATCH_FACE ->
                    WatchFaceFragment.newInstance(target?.first, target?.second)
                else -> SettingsHomeFragment.newInstance(target?.first, target?.second)
            })
        } else {
            binding.bottomNav.selectedItemId = targetItem
        }
    }

    /** Section + preference key a pending search result wants on [tab], consumed on read. Any
     *  pending target is dropped on the first navigation regardless of tab, so a result the user
     *  navigated away from cannot resurface later. */
    private fun consumeSearchTarget(tab: String): Pair<String, String>? {
        val target = pendingSearchTarget?.takeIf { it.first == tab }
        pendingSearchTarget = null
        return target?.let { it.second to it.third }
    }

    override fun updateActivityTitle(newTitle: String) {
        supportActionBar?.title = newTitle
        alignToolbarTitleWithNavigationIcon()
    }

    private fun toolbarTitle(): TextView? =
            binding.toolbar.findViewById(androidx.appcompat.R.id.action_bar_title)
                    ?: binding.toolbar.children.filterIsInstance<TextView>()
                            .firstOrNull { it.text == binding.toolbar.title }

    /** The size the style gives the title, before [fitToolbarTitle] ever changed it. */
    private var toolbarTitleSize = 0f

    /**
     * Makes the title smaller where it would end in an ellipsis. Four actions leave it little more
     * than 110dp on a narrow phone, and "Configurações" and a dozen others are longer than that.
     */
    private fun fitToolbarTitle() {
        val title = toolbarTitle() ?: return
        val toolbar = binding.toolbar
        val actions = toolbar.children.firstOrNull { it is ActionMenuView } ?: return
        val navigation = toolbar.children.firstOrNull { it is ImageButton }?.width ?: 0
        if (toolbarTitleSize == 0f) toolbarTitleSize = title.textSize
        val wanted = TextPaint(title.paint).apply { textSize = toolbarTitleSize }
                .measureText(title.text.toString())
        val room = toolbar.width - toolbar.paddingLeft - toolbar.paddingRight - actions.width -
                maxOf(navigation, toolbar.contentInsetStartWithNavigation)
        val size = ToolbarTitleFit.size(wanted, room.toFloat(), toolbarTitleSize)
        // Not while the toolbar is still being laid out, which would ignore it.
        if (size != title.textSize) title.post { title.setTextSize(TypedValue.COMPLEX_UNIT_PX, size) }
    }

    private fun alignToolbarTitleWithNavigationIcon() {
        binding.toolbar.post {
            // Toolbar can create its own title without an ID. The font's extra top and
            // bottom padding no longer fits the app bar at larger accessibility sizes.
            val titleTextView = toolbarTitle() ?: return@post
            titleTextView.gravity = Gravity.CENTER_VERTICAL
            titleTextView.includeFontPadding = false
            val params = titleTextView.layoutParams as? androidx.appcompat.widget.Toolbar.LayoutParams
            if (params != null) {
                params.gravity = Gravity.CENTER_VERTICAL
                titleTextView.layoutParams = params
            }
        }
    }

    override fun getWatchAppPresenceCapability(): String = CommPaths.WATCH_APP_CAPABILITY

    // Where this leads depends on how the app was distributed, so it is answered by the flavour
    // rather than here: the sideload build opens the GitHub releases page on the phone, while the
    // Play build remote-opens the shared listing on the watch (the `wearutils` base behaviour,
    // which was only ever wrong while the app was off the Play Store). The dialog's wording is
    // split the same way, through each flavour's own `no_watch_app_description`.
    override fun openWatchPlayStorePage() = WatchAppInstallRoute.open(this)

    @Suppress("UNCHECKED_CAST")
    override fun androidInjector(): AndroidInjector<Any> {
        return fragmentInjector as AndroidInjector<Any>
    }
}
