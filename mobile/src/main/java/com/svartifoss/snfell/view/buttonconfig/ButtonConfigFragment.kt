package com.svartifoss.snfell.view.buttonconfig

import android.content.SharedPreferences
import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.Switch
import androidx.annotation.StringRes
import androidx.appcompat.widget.TooltipCompat
import androidx.constraintlayout.widget.ConstraintLayout
import androidx.core.content.ContextCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.core.view.updateLayoutParams
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.Observer
import androidx.preference.PreferenceManager
import androidx.appcompat.app.AlertDialog
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.HandGestureAvailability
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PinchCalibration
import com.svartifoss.snfell.common.PinchMode
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.common.ScreenButtons
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardIcons
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.view.FourWayTouchLayout
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.config.WatchInfoWithIcons
import com.svartifoss.snfell.config.buttons.ButtonConfig
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import com.svartifoss.snfell.config.buttons.SharedControls
import com.svartifoss.snfell.view.mainactivity.MainActivity
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.watchface.QuickPanelEditorActivity
import com.svartifoss.snfell.databinding.FragmentButtonConfigBinding
import com.svartifoss.snfell.databinding.ItemSwipeGestureBinding
import com.svartifoss.snfell.databinding.ItemWatchButtonBinding
import com.svartifoss.snfell.di.InjectableViewModelFactory
import com.svartifoss.snfell.view.TitledActivity
import dagger.Provides
import dagger.android.support.AndroidSupportInjection
import javax.inject.Inject
import javax.inject.Named
import com.svartifoss.snfell.view.styleAsBetaBadge

class ButtonConfigFragment : Fragment(), FourWayTouchLayout.UserActionListener {
    companion object {
        private const val ARGUMENT_SETS_PLAYBACK_ACTIONS = "SetsPlaybackActions"

        fun newInstance(setsPlaybackActions: Boolean): ButtonConfigFragment {
            val arguments = Bundle()
            arguments.putBoolean(ARGUMENT_SETS_PLAYBACK_ACTIONS, setsPlaybackActions)

            val fragment = ButtonConfigFragment()
            fragment.arguments = arguments
            return fragment
        }
    }

    private var setsPlaybackActions: Boolean = false
    private var watchInfo: WatchInfoWithIcons? = null

    /** Lets the Controls pager route its legacy save notification to the owning page only. */
    internal fun configuresPlaybackActions(): Boolean =
        arguments?.getBoolean(ARGUMENT_SETS_PLAYBACK_ACTIONS, setsPlaybackActions)
            ?: setsPlaybackActions

    /** One set of controls for both states, starting from what this page shows, or two again. */
    internal fun shareControls(shared: Boolean) {
        val controls = SharedControls(requireContext().applicationContext, viewModel.buttonConfigProvider)
        if (shared) controls.share(fromPlaying = setsPlaybackActions) else controls.separate()
    }

    internal val playerIcons get() = (requireParentFragment() as ControlsFragment).playerIcons

    internal fun refreshAssignments() = viewModel.refresh()

    private var _binding: FragmentButtonConfigBinding? = null
    private val binding get() = checkNotNull(_binding)
    internal val viewModel: ButtonConfigViewModel by viewModels { viewModelFactory }

    @Inject
    lateinit var viewModelFactory: InjectableViewModelFactory<ButtonConfigViewModel>

    @Inject
    lateinit var customIconStorage: CustomIconStorage


    override fun onCreate(savedInstanceState: Bundle?) {
        setsPlaybackActions = requireArguments().getBoolean(ARGUMENT_SETS_PLAYBACK_ACTIONS)
        AndroidSupportInjection.inject(this)

        super.onCreate(savedInstanceState)
    }

    override fun onResume() {
        super.onResume()
        if ((parentFragment as? ControlsFragment)?.consumeIconRequest() == true) {
            binding.playbackIcons.root.post { if (isResumed) openPlaybackIcons() }
        }
        // The other tab may have changed the active theme's playback drawings.
        currentButtonConfig?.let(::updateWatchPreview)
        updateHandGestureHint()
        // The accent can change while this screen is away.
        binding.handGesturesBeta.styleAsBetaBadge()
    }

    /**
     * The mode and the calibration both change off this screen - in the pinch settings dialog,
     * which is a window over it and does not pause it, and on the watch, whose calibration arrives
     * through preference sync - so the hint listens instead of waiting for the next resume.
     * Held as a field: SharedPreferences keeps its listeners weakly.
     */
    private val handGesturePreferenceListener =
            SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
                if (key == MiscPreferences.WEAR_HAND_GESTURE_MODE.key ||
                        key == MiscPreferences.WEAR_PINCH_CALIBRATION.key) {
                    activity?.runOnUiThread { if (isAdded && view != null) updateHandGestureHint() }
                }
            }

    override fun onStop() {
        PreferenceManager.getDefaultSharedPreferences(requireContext())
                .unregisterOnSharedPreferenceChangeListener(handGesturePreferenceListener)
        super.onStop()
    }

    override fun onStart() {
        super.onStart()
        PreferenceManager.getDefaultSharedPreferences(requireContext())
                .registerOnSharedPreferenceChangeListener(handGesturePreferenceListener)
        if (parentFragmentManager.findFragmentById(R.id.fragment_container) !== this) return

        val activity = activity
        if (activity is TitledActivity) {
            activity.updateActivityTitle(getString(if (setsPlaybackActions) R.string.playing_controls else R.string.stopped_controls))
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityCreated(savedInstanceState: Bundle?) {
        super.onActivityCreated(savedInstanceState)

        viewModel.watchInfoProvider.observe(viewLifecycleOwner, watchInfoObserver)
        viewModel.buttonConfig.observe(viewLifecycleOwner, buttonsConfigObserver)
        playerIcons.observe(viewLifecycleOwner) {
            currentButtonConfig?.let(::updateWatchPreview)
        }
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = FragmentButtonConfigBinding.inflate(layoutInflater, container, false)
        return binding.root
    }

    override fun onDestroyView() {
        swipeGestureRows.clear()
        screenButtonRows.clear()
        physicalButtonRows.clear()
        doublePinchTile = null
        armGestureTile = null
        watchInfo = null
        _binding = null
        super.onDestroyView()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        binding.fourWayTouch.listener = this
        binding.fourWayTouch.setTapFeedbackColor(
                ContextCompat.getColor(requireContext(), R.color.controls_watch_ink))
        setupTouchZone(binding.iconTop, ScreenQuadrant.TOP, R.string.touch_zone_top)
        setupTouchZone(binding.iconBottom, ScreenQuadrant.BOTTOM, R.string.touch_zone_bottom)
        setupTouchZone(binding.iconLeft, ScreenQuadrant.LEFT, R.string.touch_zone_left)
        setupTouchZone(binding.iconRight, ScreenQuadrant.RIGHT, R.string.touch_zone_right)
        setupCenterButton()
        binding.playbackIcons.root.setOnClickListener { openPlaybackIcons() }
        // On its side the first design has this heading at the other end, away from what it heads.
        if (binding.controlsTopEnd != null && PhoneTheme.isExpressive(requireContext())) {
            binding.captionPhysicalButtons.updateLayoutParams<ConstraintLayout.LayoutParams> {
                startToStart = R.id.physical_buttons_hint
                endToEnd = ConstraintLayout.LayoutParams.UNSET
            }
        }
        setupSwipeGestureRows()
        setupScreenButtonRows()
        // Last, matching the screen: the hand gesture is the one input here that not every watch
        // has, so it sits after the rows every watch does have rather than between them.
        setupDoublePinchRow()
        setupArmGestureTile()
        setupSharedLink()
        updateHandGestureHint()
        binding.handGesturesBeta.styleAsBetaBadge()
        binding.quickPanelLink.setOnClickListener {
            startActivity(QuickPanelEditorActivity.createIntent(requireContext()))
        }
        binding.restoreControls.setOnClickListener {
            AlertDialog.Builder(requireContext())
                    .setTitle(R.string.controls_restore)
                    .setMessage(R.string.controls_restore_message)
                    .setNegativeButton(android.R.string.cancel, null)
                    .setPositiveButton(R.string.controls_restore_confirm) { _, _ ->
                        (parentFragment as? ControlsFragment)?.restoreDefaults(
                                viewModel.buttonConfigProvider, viewModel.watchInfoProvider.value?.watchInfo)
                    }
                    .show()
                    .applySvtfsDialogStyling()
        }
    }

    private fun setupSharedLink() {
        val link = binding.controlsShared
        link.setOnClickListener { (parentFragment as? ControlsFragment)?.toggleShared() }
        TooltipCompat.setTooltipText(link, getString(R.string.controls_shared))
        // It is drawn as an icon and works like a switch, so a screen reader calls it one.
        ViewCompat.setAccessibilityDelegate(link, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Switch::class.java.name
                info.isCheckable = true
                info.isChecked = SharedControls.isOn(host.context)
            }
        })
        showSharedLink(SharedControls.isOn(requireContext()))
    }

    /** In the accent while both tabs have the same controls, and as quiet as a hint otherwise. */
    internal fun showSharedLink(shared: Boolean) {
        val link = binding.controlsShared
        link.setTag(R.id.tag_uses_accent, shared)
        link.imageTintList = ContextCompat.getColorStateList(requireContext(),
                if (shared) R.color.svtfs_accent else R.color.svtfs_text_secondary)
        (activity as? MainActivity)?.applyAccentToView(link)
    }

    /** A track action may also be assigned to a shortcut or a watch key. Reuse the labels
     *  already shown on this page so its icon can be configured beside the playback buttons. */
    internal fun otherControls(): Map<ButtonInfo, String> = buildMap {
        fun add(code: Int, name: String) { put(ButtonInfo(false, code, GESTURE_SINGLE_TAP), name) }
        add(ScreenQuadrant.TOP, getString(R.string.touch_zone_top))
        add(ScreenQuadrant.BOTTOM, getString(R.string.touch_zone_bottom))
        swipeGestureRows.forEach { (code, tile) -> add(code, tile.accessibilityLabel) }
        screenButtonRows.forEach { (code, tile) -> add(code, tile.accessibilityLabel) }
        doublePinchTile?.let { add(DoublePinchGesture.DOUBLE_PINCH, it.accessibilityLabel) }
        armGestureTile?.let { add(ArmGesture.BUTTON_CODE, it.accessibilityLabel) }
        physicalButtonRows.forEach { (code, row) ->
            put(ButtonInfo(true, code, GESTURE_SINGLE_TAP), row.title)
        }
    }

    private fun openPlaybackIcons() {
        PlaybackIconsDialog().show(childFragmentManager, "playback_icons")
    }

    private fun setupCenterButton() {
        val imageView = binding.iconCenter ?: return
        imageView.isClickable = true
        imageView.isFocusable = true
        imageView.setOnClickListener {
            configureButton(
                false,
                CenterButton.TAP,
                getString(R.string.touch_zone_center),
                supportsLongPress = true
            )
        }
    }

    private fun setupTouchZone(imageView: ImageView, quadrant: Int, label: Int) {
        imageView.isClickable = true
        imageView.isFocusable = true
        imageView.setOnClickListener { onSingleTap(quadrant) }
        imageView.contentDescription = getString(
            R.string.touch_zone_action,
            getString(label),
            getString(R.string.no_action)
        )
    }

    // Populated once in setupSwipeGestureRows / setupScreenButtonRows, then refreshed
    // reactively by buttonsConfigObserver whenever the assigned action changes - same idea as
    // the four quadrant icons (binding.iconTop etc.), just for the three configurable swipe
    // directions and the three on-screen mini-button slots.
    private val swipeGestureRows = mutableMapOf<Int, IconTile>()
    private var doublePinchTile: IconTile? = null
    private var armGestureTile: IconTile? = null
    private val screenButtonRows = mutableMapOf<Int, IconTile>()
    private val physicalButtonRows = mutableMapOf<Int, PhysicalButtonRow>()
    private var currentButtonConfig: ButtonConfig? = null

    /** Populates the "Swipe gestures" section: 3 fixed tiles in one row (unlike the
     *  physical-buttons list, not driven by any live watch-info data), one per configurable
     *  [SwipeGesture] direction, each opening the same gesture picker a quadrant tap does - just
     *  in single-action mode, since a swipe has no double/long-press equivalent. Each tile is
     *  just an icon plus a concise direction caption (see item_swipe_gesture.xml). The caption
     *  remains after a user action replaces the arrow, preserving orientation without verbose
     *  helper text. */
    private fun setupSwipeGestureRows() {
        val container = binding.swipeGestureContainer ?: return
        val directions = listOf(
                Triple(SwipeGesture.UP, getString(R.string.swipe_gesture_up), R.drawable.ic_arrow_up)
                        to getString(R.string.swipe_gesture_label_up),
                Triple(SwipeGesture.DOWN, getString(R.string.swipe_gesture_down), R.drawable.ic_arrow_down)
                        to getString(R.string.swipe_gesture_label_down),
                Triple(SwipeGesture.LEFT, getString(R.string.swipe_gesture_left), R.drawable.ic_arrow_left)
                        to getString(R.string.swipe_gesture_label_left)
        )

        val inflater = LayoutInflater.from(requireContext())
        for ((info, shortLabel) in directions) {
            val (code, label, defaultIconRes) = info
            val tileBinding = ItemSwipeGestureBinding.inflate(inflater, container, true)
            tileBinding.label.text = shortLabel
            tileBinding.root.setOnClickListener {
                configureButton(false, code, label, supportsLongPress = false, singleActionOnly = true)
            }
            swipeGestureRows[code] = IconTile(tileBinding, defaultIconRes, shortLabel, label)
        }
    }

    /** One system-recognized hand gesture, and the last section on this screen. The app calls it
     * double pinch because that is the physical gesture on the currently supported Pixel watches;
     * Wear OS still routes it as the semantic primary action so compatible OEMs can supply their
     * own equivalent - and on a watch that supplies none, the assignment is simply inert, which is
     * why it is kept after the inputs that always work rather than in among them. */
    private fun setupDoublePinchRow() {
        val container = binding.handGestureContainer ?: return
        val label = getString(R.string.double_pinch)
        val tileBinding = ItemSwipeGestureBinding.inflate(LayoutInflater.from(requireContext()), container, true)
        tileBinding.label.text = label
        tileBinding.root.setOnClickListener {
            configureButton(
                physicalButton = false,
                buttonCode = DoublePinchGesture.DOUBLE_PINCH,
                buttonName = label,
                supportsLongPress = false,
                singleActionOnly = true,
                // The one row on this screen whose name does not describe what it does, when it
                // does it, or whether this watch can do it at all - and whose every failure is
                // the same silence. The picker is the last moment before an action is assigned,
                // so the explanation belongs there rather than only in a caption above it.
                note = handGestureNote()
            )
        }
        doublePinchTile = IconTile(tileBinding, R.drawable.ic_plus, label, label)
    }

    /** The second gesture, beside the pinch. Which movement it is, is chosen in the settings. */
    private fun setupArmGestureTile() {
        val container = binding.handGestureContainer ?: return
        val label = getString(R.string.arm_gesture)
        val tileBinding = ItemSwipeGestureBinding.inflate(LayoutInflater.from(requireContext()), container, true)
        tileBinding.label.text = label
        tileBinding.root.setOnClickListener {
            configureButton(
                physicalButton = false,
                buttonCode = ArmGesture.BUTTON_CODE,
                buttonName = label,
                supportsLongPress = false,
                singleActionOnly = true,
                note = getString(R.string.arm_gesture_note)
            )
        }
        armGestureTile = IconTile(tileBinding, R.drawable.ic_plus, label, label)
    }

    // The section is offered to everyone, marked BETA (hand_gestures_beta). It used to sit behind
    // the "Show archived options" developer switch while the only inputs were the few watches
    // with a native detector; the calibrated experimental detector makes it usable on any watch
    // with motion sensors, and the hint below says which state this watch is in.

    /**
     * What the watch last reported about the primary hand gesture, or `null` while the phone has
     * heard nothing from it. Kept apart from the two renderers below so "not connected" stays a
     * distinct answer from "connected, and the answer is that it cannot" - the whole reason the
     * watch reports this at all.
     */
    private fun handGestureAvailability(): HandGestureAvailability? {
        val info = watchInfo?.watchInfo ?: return null
        // A watch build from before the field says nothing rather than saying UNSUPPORTED: this
        // phone cannot tell a watch that lacks the hardware from one that lacks the report.
        if (!info.hasHandGesture()) return HandGestureAvailability.UNKNOWN
        return HandGestureAvailability.fromCode(info.handGesture)
    }

    @StringRes
    private fun handGestureStateString(): Int = when (handGestureAvailability()) {
        // Asking for the watch before the first answer is in would flash at every opening.
        null -> if (viewModel.watchInfoProvider.isInitialized) R.string.hand_gestures_hint_disconnected
                else R.string.hand_gestures_hint
        HandGestureAvailability.UNKNOWN -> R.string.hand_gestures_hint_outdated
        HandGestureAvailability.UNSUPPORTED -> R.string.hand_gestures_hint_unsupported
        HandGestureAvailability.DISABLED -> R.string.hand_gestures_hint_disabled
        HandGestureAvailability.READY -> R.string.hand_gestures_hint_ready
    }

    /** The section caption's summary: one line, naming the state this watch is actually in. */
    private fun updateHandGestureHint() {
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val mode = PinchMode.parse(Preferences.getString(prefs, MiscPreferences.WEAR_HAND_GESTURE_MODE))
        val calibrated = PinchCalibration.decode(
                Preferences.getString(prefs, MiscPreferences.WEAR_PINCH_CALIBRATION)) != null
        binding.handGesturesHint.setText(when {
            // The watch uses its own detector until there is a calibration, and this says so.
            mode.usesCalibration && !calibrated -> R.string.pinch_controls_uncalibrated
            mode == PinchMode.EXPERIMENTAL -> R.string.pinch_controls_calibrated
            else -> handGestureStateString()
        })
    }

    /** Keep the action window brief; availability is shown beside the Controls section. */
    private fun handGestureNote(): CharSequence = getString(R.string.pinch_gesture_note)

    /** Populates the "Mini buttons" section: 3 fixed tiles, one per [ScreenButtons] slot, in
     *  the same left-to-right order the watch renders them under the track time. Unlike swipes
     *  a slot is a real visible button, so it supports a long press as a second action -
     *  double tap stays off because a visible button that waits out the double-tap timeout
     *  before reacting would feel broken. */
    private fun setupScreenButtonRows() {
        val container = binding.screenButtonContainer ?: return
        val slots = listOf(
                ScreenButtons.SLOT_1 to getString(R.string.screen_button_1) to getString(R.string.screen_button_label_1),
                ScreenButtons.SLOT_2 to getString(R.string.screen_button_2) to getString(R.string.screen_button_label_2),
                ScreenButtons.SLOT_3 to getString(R.string.screen_button_3) to getString(R.string.screen_button_label_3)
        )

        val inflater = LayoutInflater.from(requireContext())
        for ((codeAndLabel, shortLabel) in slots) {
            val (code, label) = codeAndLabel
            val tileBinding = ItemSwipeGestureBinding.inflate(inflater, container, true)
            tileBinding.label.text = shortLabel
            tileBinding.root.setOnClickListener {
                configureButton(false, code, label, supportsLongPress = true, singleActionOnly = true)
            }
            screenButtonRows[code] = IconTile(tileBinding, R.drawable.ic_plus, shortLabel, label)
        }
    }

    /** [defaultIconRes] is the placeholder shown until an action is assigned - a directional
     *  arrow for swipe tiles (each direction needs its own) or a "+" for mini-button slots. */
    private class IconTile(
        val binding: ItemSwipeGestureBinding,
        val defaultIconRes: Int,
        val defaultLabel: String,
        val accessibilityLabel: String
    )

    private class PhysicalButtonRow(
        val binding: ItemWatchButtonBinding,
        val title: String,
        val supportsLongPress: Boolean
    )

    private val watchInfoObserver = Observer<WatchInfoWithIcons?> {
        this.watchInfo = it
        updateHandGestureHint()

        while (binding.watchButtonContainer.childCount > 0) {
            binding.watchButtonContainer.removeViewAt(0)
        }
        physicalButtonRows.clear()

        val buttonsCount = it?.watchInfo?.buttonsCount ?: 0

        binding.captionPhysicalButtons.visibility = View.VISIBLE
        binding.physicalButtonsHint.visibility = if (buttonsCount > 0) View.GONE else View.VISIBLE
        binding.physicalButtonsHint.setText(
            if (it == null) R.string.physical_buttons_disconnected
            else R.string.physical_buttons_unavailable
        )

        if (it == null) {
            return@Observer
        }

        if (it.watchInfo.roundWatch) {
            binding.watchDisplayBackground.setImageResource(R.drawable.watch_round_background)
            binding.watchDisplayBorder.setImageResource(R.drawable.watch_round_border)
        } else {
            binding.watchDisplayBackground.setImageResource(R.drawable.watch_square_background)
            binding.watchDisplayBorder.setImageResource(R.drawable.watch_square_border)
        }

        val inflater = LayoutInflater.from(activity)
        for (buttonIndex in 0 until buttonsCount) {
            val buttonInfo = watchInfo!!.watchInfo.buttonsList[buttonIndex]
            val buttonTitle = buttonInfo.label
            val buttonCode = if (buttonInfo.hasCode()) buttonInfo.code else buttonIndex

            val icon = if (StandardIcons.hasIcon(buttonCode)) {
                ContextCompat.getDrawable(requireContext(), StandardIcons.getIcon(buttonCode))
            } else {
                watchInfo!!.icons[buttonCode]
            }

            // Tint to the theme's on-surface color so icons stay visible in both light and dark mode.
            icon?.setTint(ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface))

            val buttonBinding = ItemWatchButtonBinding.inflate(inflater, binding.watchButtonContainer, true)

            buttonBinding.buttonTitle.text = buttonTitle
            buttonBinding.buttonIcon.setImageDrawable(icon)
            buttonBinding.root.setOnClickListener {
                // The button's own label: an English "<name> button" was the picker's title, and
                // TalkBack's, in every language.
                configureButton(true, buttonCode, buttonTitle, buttonInfo.supportsLongPress)
            }
            physicalButtonRows[buttonCode] = PhysicalButtonRow(
                    buttonBinding, buttonTitle, buttonInfo.supportsLongPress)
        }
        RowBlocks.group(binding.watchButtonContainer)
        currentButtonConfig?.let(::updatePhysicalButtonRows)
    }

    private val buttonsConfigObserver = Observer<ButtonConfig?> {
        if (it == null) {
            return@Observer
        }
        currentButtonConfig = it

        updateWatchPreview(it)

        for ((code, tile) in swipeGestureRows) {
            val action = it.getScreenAction(ButtonInfo(false, code, GESTURE_SINGLE_TAP))
            setTileIcon(tile, action)
        }

        doublePinchTile?.let { tile ->
            val action = it.getScreenAction(DoublePinchGesture.buttonInfo())
            setTileIcon(tile, action)
        }
        armGestureTile?.let { tile ->
            setTileIcon(tile, it.getScreenAction(ArmGesture.buttonInfo()))
        }

        for ((code, tile) in screenButtonRows) {
            val tap = it.getScreenAction(ButtonInfo(false, code, GESTURE_SINGLE_TAP))
            val hold = it.getScreenAction(ButtonInfo(false, code, GESTURE_LONG_TAP))
            // The watch renders the primary action's icon, but the phone overview must expose
            // both assignments so a configured long press does not disappear behind the tap.
            val summary = listOfNotNull(
                    tap?.let { action -> getString(R.string.control_assignment_tap, action.title) },
                    hold?.let { action -> getString(R.string.control_assignment_hold, action.title) }
            ).ifEmpty { listOf(getString(R.string.no_action)) }
                    .joinToString("\n")
            setTileIcon(tile, tap ?: hold, summary)
        }
        updatePhysicalButtonRows(it)
    }

    private fun updatePhysicalButtonRows(config: ButtonConfig) {
        for ((code, row) in physicalButtonRows) {
            val single = config.getScreenAction(ButtonInfo(true, code, GESTURE_SINGLE_TAP))
            val double = config.getScreenAction(ButtonInfo(true, code, GESTURE_DOUBLE_TAP))
            val hold = if (row.supportsLongPress) {
                config.getScreenAction(ButtonInfo(true, code, GESTURE_LONG_TAP))
            } else {
                null
            }

            val assignments = mutableListOf(
                    formatAssignment(R.string.gesture_single_press, single),
                    formatAssignment(R.string.gesture_double_press, double)
            ).apply {
                if (row.supportsLongPress) {
                    add(formatAssignment(R.string.gesture_long_press, hold))
                }
            }
            row.binding.buttonActions.text = assignments.joinToString("\n")
            row.binding.root.contentDescription = buildString {
                append(row.title)
                append(". ")
                append(row.binding.buttonActions.text)
            }
        }
    }

    private fun formatAssignment(label: Int, action: PhoneAction?): String =
            "${getString(label)}: ${action?.title ?: getString(R.string.no_action)}"

    private fun updateWatchPreview(config: ButtonConfig) {
        val prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        val glyphs = PlaybackGlyphs(ThemeAppearance.resolve(prefs).baseFace, FaceScopedPreferenceDataStore(prefs))
        val ink = ContextCompat.getColor(requireContext(), R.color.controls_watch_ink)
        fun showZone(view: ImageView, code: Int, label: Int) {
            val action = config.getScreenAction(ButtonInfo(false, code, GESTURE_SINGLE_TAP))
            glyphs.show(view, code, action, setsPlaybackActions, playerIcons.value, customIconStorage, ink)
            val fallback = if (code == CenterButton.TAP) R.string.action_play_pause else R.string.no_action
            view.contentDescription = getString(R.string.touch_zone_action,
                    getString(label), action?.title ?: getString(fallback))
        }
        showZone(binding.iconTop, ScreenQuadrant.TOP, R.string.touch_zone_top)
        showZone(binding.iconBottom, ScreenQuadrant.BOTTOM, R.string.touch_zone_bottom)
        showZone(binding.iconLeft, ScreenQuadrant.LEFT, R.string.touch_zone_left)
        showZone(binding.iconCenter, CenterButton.TAP, R.string.touch_zone_center)
        showZone(binding.iconRight, ScreenQuadrant.RIGHT, R.string.touch_zone_right)
    }

    /** A swipe or mini-button tile sits on the page itself, so its icon has the colour of the text
     *  there. Falls back to the tile's placeholder icon when unconfigured. */
    private fun setTileIcon(
        tile: IconTile,
        phoneAction: PhoneAction?,
        actionSummary: String = phoneAction?.title ?: getString(R.string.no_action)
    ) {
        val isNotSet = phoneAction == null
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.svtfs_text_secondary)

        val icon = if (isNotSet) {
            ContextCompat.getDrawable(requireContext(), tile.defaultIconRes)
        } else {
            customIconStorage.shown(phoneAction)
        }
        tile.binding.icon.setImageDrawable(icon)
        tile.binding.icon.clearColorFilter()
        val isTemplate = isNotSet || phoneAction?.iconTintable == true
        if (isTemplate) {
            tile.binding.icon.setColorFilter(if (isNotSet) mutedColor else phoneAction.iconInk.over(primaryColor))
        }
        tile.binding.label.text = tile.defaultLabel
        tile.binding.actionLabel.text = actionSummary
        tile.binding.root.contentDescription = getString(
                R.string.touch_zone_action,
                tile.accessibilityLabel,
                actionSummary
        )
    }

    override fun onSingleTap(quadrant: Int) {
        // The translated zone name, as the zone itself is labelled; the picker's title used to be
        // the English "Left touch" in every language.
        val buttonName = getString(when (quadrant) {
            ScreenQuadrant.LEFT -> R.string.touch_zone_left
            ScreenQuadrant.TOP -> R.string.touch_zone_top
            ScreenQuadrant.RIGHT -> R.string.touch_zone_right
            else -> R.string.touch_zone_bottom
        })

        configureButton(false, quadrant, buttonName, true)
    }

    private fun configureButton(
        physicalButton: Boolean,
        buttonCode: Int,
        buttonName: String,
        supportsLongPress: Boolean,
        singleActionOnly: Boolean = false,
        note: CharSequence? = null
    ) {
        val buttonInfo = ButtonInfo(physicalButton, buttonCode, GESTURE_SINGLE_TAP)

        val gesturePicker = GesturePickerFragment.newInstance(setsPlaybackActions,
                buttonInfo,
                buttonName,
                supportsLongPress,
                singleActionOnly,
                note)
        gesturePicker.show(requireFragmentManager(), "GesturePickerFragment")
    }

    private fun onButtonConfigurationFinished() {
        viewModel.commitConfig(requireContext().applicationContext)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (requestCode == GesturePickerFragment.REQUEST_CODE_SAVE_NOTIFICATION &&
                resultCode == Activity.RESULT_OK) {
            onButtonConfigurationFinished()
        }
    }

    override fun onUpwardsSwipe() = Unit

    override fun onDownwardsSwipe() = Unit

    override fun onSwipeLeft() = Unit

    override fun onDoubleTap(quadrant: Int) = Unit

    override fun onLongTap(quadrant: Int) = Unit

    @dagger.Module
    class Module {
        @Provides
        @Named(ButtonConfigViewModel.ARG_DISPLAY_PLAYBACK_ACTIONS)
        fun displayPlaybackActions(configFragment: ButtonConfigFragment) = configFragment.setsPlaybackActions
    }
}
