package com.svartifoss.snfell.view.buttonconfig

import android.content.res.ColorStateList
import android.app.Activity
import android.content.Intent
import android.graphics.PorterDuff
import android.graphics.Rect
import android.os.Bundle
import android.os.PersistableBundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.fragment.app.FragmentContainerView
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.BuiltInIconPicker
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.settings.svtfsRuntimeAccent
import com.svartifoss.snfell.actions.NullAction
import com.svartifoss.snfell.actions.OpenFacePickerAction
import com.svartifoss.snfell.actions.OpenPlaylistAction
import com.svartifoss.snfell.actions.OpenQuickActionsPanelAction
import com.svartifoss.snfell.actions.playback.LikeAction
import com.svartifoss.snfell.actions.playback.RestartTrackAction
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.playback.PlayPauseToggleAction
import com.svartifoss.snfell.actions.playback.SkipToNextAction
import com.svartifoss.snfell.actions.playback.SkipToPrevAction
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.DoublePinchGesture
import com.svartifoss.snfell.common.SwipeGesture
import com.svartifoss.snfell.common.actions.StandardActions
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_DOUBLE_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.NUM_BUTTON_GESTURES
import com.svartifoss.snfell.common.over
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.CustomIconStorage
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.config.buttons.ButtonConfig
import com.svartifoss.snfell.config.buttons.PlayerControls
import com.svartifoss.snfell.databinding.ItemGestureActionBinding
import com.svartifoss.snfell.databinding.PopupGesturePickerBinding
import com.svartifoss.snfell.di.LocalActivityConfig
import com.svartifoss.snfell.view.ActivityResultReceiver
import com.svartifoss.snfell.view.actionconfigs.ActionConfigFragment
import com.svartifoss.snfell.view.watchface.bindEditorSwitch
import dagger.android.support.AndroidSupportInjection
import javax.inject.Inject

class GesturePickerFragment : DialogFragment() {
    companion object {
        const val REQUEST_CODE_SAVE_NOTIFICATION = 1578

        private const val STATE_SAVED = "gesture_picker_saved"
        private const val STATE_ACTION = "gesture_picker_action_"
        private const val STATE_REPLACED = "gesture_picker_replaced"
        private const val STATE_CENTER_HOLD = "gesture_picker_center_hold"
        private const val STATE_CHANGED = "gesture_picker_changed"

        private const val PARAM_SETS_PLAYBACK_ACTIONS = "SetsPlaybackActions"
        private const val PARAM_BUTTON_INFO = "ButtonInfo"
        private const val PARAM_BUTTON_NAME = "ButtonName"
        private const val PARAM_SUPPORTS_LONG_PRESS = "SupportsLongPress"
        private const val PARAM_SINGLE_ACTION_ONLY = "SingleActionOnly"
        private const val PARAM_NOTE = "InputNote"

        private const val REQUEST_CODE_PICK_ACTION = 5891
        private const val REQUEST_CODE_PICK_ACTION_TO = REQUEST_CODE_PICK_ACTION + NUM_BUTTON_GESTURES


        /**
         * [note] explains an input whose behaviour its name cannot carry, shown above the
         * assignment. Supplied by the caller because the caller is the side holding what the
         * watch actually reported about this input.
         */
        fun newInstance(
            setsPlaybackButtons: Boolean,
            baseButtonInfo: ButtonInfo,
            buttonName: String,
            supportsLongPress: Boolean,
            singleActionOnly: Boolean = false,
            note: CharSequence? = null
        ): GesturePickerFragment {
            val fragment = GesturePickerFragment()

            val args = Bundle()
            args.putBoolean(PARAM_SETS_PLAYBACK_ACTIONS, setsPlaybackButtons)
            args.putParcelable(PARAM_BUTTON_INFO, baseButtonInfo.serialize())
            args.putString(PARAM_BUTTON_NAME, buttonName)
            args.putBoolean(PARAM_SUPPORTS_LONG_PRESS, supportsLongPress)
            args.putBoolean(PARAM_SINGLE_ACTION_ONLY, singleActionOnly)
            args.putCharSequence(PARAM_NOTE, note)

            fragment.arguments = args
            return fragment
        }
    }

    private var setsPlaybackButtons: Boolean = false
    private var _binding: PopupGesturePickerBinding? = null
    private val binding get() = checkNotNull(_binding)
    private lateinit var baseButtonInfo: ButtonInfo
    private lateinit var buttonName: String
    private var supportsLongPress: Boolean = false

    /** True for an input with no double press of its own: a swipe, a hand gesture and the
     *  mini buttons. */
    private var singleActionOnly: Boolean = false

    private lateinit var actions: Array<PhoneAction?>
    private val isCenter: Boolean
        get() = !baseButtonInfo.physicalButton && baseButtonInfo.buttonCode == CenterButton.TAP
    private var pendingCenterHold: String? = null

    /** What the music app has in the place of this button. See [PlayerControls]. */
    private var ownAction: String? = null

    /** What the tap did before the switch gave it to the music app, for turning it off again. */
    private var replacedAction: PhoneAction? = null

    @Inject
    @LocalActivityConfig
    lateinit var config: ActionConfig

    @Inject
    lateinit var customIconStorage: CustomIconStorage

    private lateinit var buttonConfig: ButtonConfig
    private lateinit var buttons: Array<ButtonSet>
    private var anyActionChanged = false
    private var markAccent = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        baseButtonInfo = ButtonInfo(requireArguments().getParcelable(PARAM_BUTTON_INFO)!!)
        buttonName = requireArguments().getString(PARAM_BUTTON_NAME)!!
        setsPlaybackButtons = requireArguments().getBoolean(PARAM_SETS_PLAYBACK_ACTIONS)
        supportsLongPress = requireArguments().getBoolean(PARAM_SUPPORTS_LONG_PRESS)
        singleActionOnly = requireArguments().getBoolean(PARAM_SINGLE_ACTION_ONLY)

        AndroidSupportInjection.inject(this)

        setStyle(STYLE_NORMAL, R.style.AppTheme_Dialog_Short)

        buttonConfig = if (setsPlaybackButtons)
            config.getPlayingConfig()
        else
            config.getStoppedConfig()

        actions = Array(NUM_BUTTON_GESTURES) {
            buttonConfig.getScreenAction(baseButtonInfo.copy(gesture = it))
        }
        ownAction = PlayerControls.ownAction(baseButtonInfo)
        if (isCenter) {
            // This gesture has one owner across both playback states, shared with Settings.
            actions[GESTURE_LONG_TAP] = null
        }

        // Picks not yet saved survive a rotation, or a return from the action picker after one:
        // reloaded from the saved config, they were silently dropped.
        if (savedInstanceState != null && savedInstanceState.getBoolean(STATE_SAVED)) {
            for (gesture in actions.indices) {
                if (isCenter && gesture == GESTURE_LONG_TAP) continue
                actions[gesture] = PhoneAction.deserialize(requireContext(),
                        savedInstanceState.getParcelable<PersistableBundle>(STATE_ACTION + gesture))
            }
            replacedAction = PhoneAction.deserialize(requireContext(),
                    savedInstanceState.getParcelable<PersistableBundle>(STATE_REPLACED))
            pendingCenterHold = savedInstanceState.getString(STATE_CENTER_HOLD)
            anyActionChanged = savedInstanceState.getBoolean(STATE_CHANGED)
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        if (!::actions.isInitialized) return
        outState.putBoolean(STATE_SAVED, true)
        actions.forEachIndexed { gesture, action ->
            outState.putParcelable(STATE_ACTION + gesture, action?.serialize())
        }
        outState.putParcelable(STATE_REPLACED, replacedAction?.serialize())
        outState.putString(STATE_CENTER_HOLD, pendingCenterHold)
        outState.putBoolean(STATE_CHANGED, anyActionChanged)
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, savedInstanceState: Bundle?): View {
        _binding = PopupGesturePickerBinding.inflate(inflater, container, false)

        return binding.root
    }

    override fun onDestroyView() {
        buttons = emptyArray()
        _binding = null
        super.onDestroyView()
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        dialog!!.setCanceledOnTouchOutside(true)
        // For a screen reader, which reads the name of a window that opens.
        dialog!!.setTitle(buttonName)
        binding.inputName.text = buttonName

        (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)
            ?.applyAccentToView(view)

        // The watch in the picture is black in both themes, and the card is not.
        binding.inputPlace.show(baseButtonInfo, com.svartifoss.snfell.view.SvtfsAccent.contrastSafe(
                svtfsRuntimeAccent(), android.graphics.Color.BLACK, minimumContrast = 4.5))
        markAccent = com.svartifoss.snfell.view.SvtfsAccent.contrastSafe(
                svtfsRuntimeAccent(), ContextCompat.getColor(requireContext(), R.color.svtfs_divider),
                minimumContrast = 3.0)

        buttons = arrayOf(
                ButtonSet(binding.singlePress, binding.singlePressConfigFragment),
                ButtonSet(binding.doublePress, binding.doublePressConfigFragment),
                ButtonSet(binding.longPress, binding.longPressConfigFragment)
        )
        // The attribute of the same name is only read from Android 12.
        binding.gestureCard.clipToOutline = true
        buttons.forEachIndexed { gesture, set ->
            // Set here and not in the layout, which is the same file three times.
            set.row.gestureName.setText(gestureName(gesture))
            set.row.mark.gesture = gesture
            set.row.mark.isVisible = isPressed
        }

        buttons.forEachIndexed { gesture, set -> updateButton(set, displayedAction(gesture)) }
        showPlayerControls()

        // The button's colour is @color/svtfs_accent in the layout, which is the *static* sage
        // rather than whatever accent is on screen. Lifted against the popup's own surface, since a
        // very light album colour needs more of a push there than it does on the page behind it.
        val chipAccent = com.svartifoss.snfell.view.SvtfsAccent.contrastSafe(
                svtfsRuntimeAccent(),
                ContextCompat.getColor(requireContext(), R.color.svtfs_surface),
                minimumContrast = 4.5)
        binding.customizeIcon.setTextColor(chipAccent)
        // TextButton defaults can contain theme-state greens that the generic traversal cannot
        // identify by defaultColor. This button explicitly owns its foreground/background pair.
        binding.pinchSettings.setTag(R.id.tag_handles_accent_locally, true)
        binding.pinchSettings.setTextColor(chipAccent)
        binding.pinchSettings.strokeColor = ColorStateList.valueOf(chipAccent)
        binding.pinchSettings.backgroundTintList = ColorStateList.valueOf(android.graphics.Color.TRANSPARENT)
        binding.pinchSettings.rippleColor = ColorStateList.valueOf(
                androidx.core.graphics.ColorUtils.setAlphaComponent(chipAccent, 32))

        binding.longPress.root.isVisible = supportsLongPress
        binding.longPressRule.isVisible = supportsLongPress
        binding.doublePress.root.isVisible = !singleActionOnly
        binding.doublePressRule.isVisible = !singleActionOnly

        val note = requireArguments().getCharSequence(PARAM_NOTE)
        binding.inputNote.text = note
        binding.inputNote.isVisible = !note.isNullOrBlank()

        binding.pinchSettings.isVisible = !baseButtonInfo.physicalButton &&
                baseButtonInfo.buttonCode in setOf(DoublePinchGesture.DOUBLE_PINCH, ArmGesture.BUTTON_CODE)
        binding.pinchSettings.setOnClickListener {
            PinchSettingsDialog().show(childFragmentManager, "pinch_settings")
        }

        binding.customizeIcon.setOnClickListener { startIconSelection() }
        binding.singlePress.root.setOnClickListener { changeAction(GESTURE_SINGLE_TAP) }
        binding.doublePress.root.setOnClickListener { changeAction(GESTURE_DOUBLE_TAP) }
        binding.longPress.root.setOnClickListener {
            if (isCenter) chooseCenterHold() else changeAction(GESTURE_LONG_TAP)
        }
        binding.okButton.setOnClickListener { save() }
        binding.cancelButton.setOnClickListener { dismiss() }
    }

    override fun onStart() {
        super.onStart()
        // Give wrapping text a real width. The old zero-minimum dialog measured long notes
        // against their desired width, which could exceed the visible rounded window.
        val metrics = resources.displayMetrics
        val available = Rect().also { requireActivity().window.decorView.getWindowVisibleDisplayFrame(it) }
        val width = (available.width().takeIf { it > 0 } ?: metrics.widthPixels) -
                (32 * metrics.density).toInt()
        dialog?.window?.setLayout(width.coerceAtMost((520 * metrics.density).toInt()),
                WindowManager.LayoutParams.WRAP_CONTENT)
    }

    private fun centerHold(): CenterLongPressAction = CenterLongPressAction.resolve(
            pendingCenterHold ?: PreferenceManager.getDefaultSharedPreferences(requireContext())
                    .getString(MiscPreferences.WEAR_CENTER_LONG_PRESS.key, null))

    private fun displayedAction(gesture: Int): PhoneAction? {
        actions[gesture]?.let { return it }
        if (!isCenter) return null
        val context = requireContext()
        return when (gesture) {
            GESTURE_SINGLE_TAP -> PlayPauseToggleAction(context)
            GESTURE_DOUBLE_TAP -> OpenQuickActionsPanelAction(context)
            else -> when (centerHold()) {
                CenterLongPressAction.FACES -> OpenFacePickerAction(context)
                CenterLongPressAction.QUEUE -> OpenPlaylistAction(context)
                CenterLongPressAction.RESTART -> RestartTrackAction(context)
                CenterLongPressAction.LIKE -> LikeAction(context)
                CenterLongPressAction.NONE -> null
            }
        }
    }

    private fun chooseCenterHold() {
        val values = resources.getStringArray(R.array.wear_center_long_press_values)
        val current = centerHold()
        val selected = values.indexOfFirst { CenterLongPressAction.resolve(it) == current }
        AlertDialog.Builder(requireContext())
                .setTitle(R.string.setting_wear_center_long_press)
                .setSingleChoiceItems(R.array.wear_center_long_press_entries, selected) { dialog, which ->
                    pendingCenterHold = values[which]
                    updateButton(buttons[GESTURE_LONG_TAP], displayedAction(GESTURE_LONG_TAP))
                    dialog.dismiss()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show()
                .applySvtfsDialogStyling(accent = svtfsRuntimeAccent())
    }

    private fun changeAction(gesture: Int) {
        if (gesture == GESTURE_SINGLE_TAP && !binding.singlePress.root.isEnabled) return
        val requestCode = REQUEST_CODE_PICK_ACTION + gesture
        val intent = Intent(activity, ActionPickerActivity::class.java)
                .putExtra(ActionPickerActivity.EXTRA_CURRENT_ACTION,
                        (displayedAction(gesture) ?: NullAction(requireContext())).serialize())
        // A swipe or a pinch has only one way to be made, so its own name says everything.
        if (isPressed) {
            intent.putExtra(ActionPickerActivity.EXTRA_HEADING, getString(gestureName(gesture)))
                    .putExtra(ActionPickerActivity.EXTRA_INPUT_NAME, buttonName)
                    .putExtra(ActionPickerActivity.EXTRA_GESTURE, gesture)
        } else {
            intent.putExtra(ActionPickerActivity.EXTRA_HEADING, buttonName)
        }
        startActivityForResult(intent, requestCode)
    }

    private fun presses(): List<PlayerControls.Press> = actions.map {
        PlayerControls.Press(it?.let(::actionKeyOf), it?.followsPlayer ?: true, it?.usePlayerIcon == true)
    }

    private fun showPlayerControls() {
        val presses = presses()
        val offered = PlayerControls.isOffered(ownAction, presses)
        binding.playerControls.isVisible = offered
        binding.playerControlsRule.isVisible = offered
        val on = PlayerControls.isOn(ownAction, presses)
        binding.singlePress.root.apply {
            isEnabled = !on
            alpha = if (on) 0.38f else 1f
        }
        binding.singlePressConfigFragment.isVisible = !on
        // A shortcut into the same picker for every touch zone, even with a locked single press.
        binding.customizeIcon.isVisible = !baseButtonInfo.physicalButton
        if (!offered) return

        val governed = PlayerControls.actionsOf(ownAction, presses)
        val previous = StandardActions.ACTION_SKIP_TO_PREV in governed
        val next = StandardActions.ACTION_SKIP_TO_NEXT in governed
        binding.playerControlsDescription.setText(when {
            previous && next -> R.string.player_controls_tracks
            previous -> R.string.player_controls_previous
            next -> R.string.player_controls_next
            else -> R.string.player_controls_play
        })
        binding.playerControls.bindEditorSwitch(binding.playerControlsSwitch.root, markAccent,
                on, ::leaveToMusicApp)
    }

    /** Changes copies, because [actions] are the assignments in use until this window is saved. */
    private fun leaveToMusicApp(leave: Boolean) {
        val replaced = replacedAction
        if (!leave && replaced != null) {
            replacedAction = null
            changeTo(GESTURE_SINGLE_TAP, replaced)
        } else {
            applyPresses(PlayerControls.turned(ownAction, presses(), leave))
        }
        showPlayerControls()
    }

    private fun applyPresses(after: List<PlayerControls.Press>) {
        val before = presses()
        after.forEachIndexed { gesture, press ->
            if (press == before[gesture]) return@forEachIndexed
            val current = actions[gesture]
            val same = press.actionKey == before[gesture].actionKey
            if (!same) replacedAction = current
            val action = if (same) copyOf(current!!) else newAction(press.actionKey!!)
            action.followsPlayer = press.followsPlayer
            action.usePlayerIcon = press.usePlayerIcon
            changeTo(gesture, action)
        }
    }

    private fun changeTo(gesture: Int, action: PhoneAction) {
        anyActionChanged = true
        actions[gesture] = action
        updateButton(buttons[gesture], action)
    }

    private fun copyOf(action: PhoneAction): PhoneAction =
            PhoneAction.deserialize(requireContext(), action.serialize())!!

    private fun newAction(key: String): PhoneAction = when (key) {
        StandardActions.ACTION_SKIP_TO_PREV -> SkipToPrevAction(requireContext())
        StandardActions.ACTION_SKIP_TO_NEXT -> SkipToNextAction(requireContext())
        else -> PlayPauseToggleAction(requireContext())
    }

    /** Whether this is something that gets pressed, and not a movement of the finger or the hand. */
    private val isPressed: Boolean
        get() = baseButtonInfo.physicalButton || baseButtonInfo.buttonCode !in setOf(
                SwipeGesture.UP, SwipeGesture.DOWN, SwipeGesture.LEFT,
                DoublePinchGesture.DOUBLE_PINCH, ArmGesture.BUTTON_CODE)

    private fun gestureName(gesture: Int): Int = when {
        !isPressed -> R.string.gesture_swipe_action
        gesture == GESTURE_DOUBLE_TAP -> R.string.gesture_double_press
        gesture == GESTURE_LONG_TAP -> R.string.gesture_long_press
        else -> R.string.gesture_single_press
    }

    private fun updateButton(buttonSet: ButtonSet, phoneAction: PhoneAction?) {
        val isNotSet = phoneAction == null || phoneAction is NullAction
        val mutableAction = phoneAction ?: NullAction(requireActivity())

        // "Not set" gets a subtle muted look with a + affordance; real actions use their own icon.
        val primaryColor = ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface)
        val mutedColor = ContextCompat.getColor(requireContext(), R.color.svtfs_text_secondary)

        var icon = if (isNotSet) {
            ContextCompat.getDrawable(requireContext(), R.drawable.ic_plus)!!
        } else {
            customIconStorage.shown(mutableAction)
        }
        icon = icon.mutate()
        if (isNotSet || mutableAction.iconTintable) {
            icon.setColorFilter(
                    if (isNotSet) mutedColor else mutableAction.iconInk.over(primaryColor),
                    PorterDuff.Mode.SRC_ATOP
            )
        } else {
            icon.clearColorFilter()
        }

        buttonSet.row.actionTitle.text = mutableAction.title
        buttonSet.row.actionTitle.setTextColor(if (isNotSet) mutedColor else primaryColor)
        buttonSet.row.actionIcon.setImageDrawable(icon)
        buttonSet.row.mark.setColor(if (isNotSet) mutedColor else markAccent)

        val configFragmentClass = mutableAction.configFragment
        if (configFragmentClass != null) {
            @Suppress("UNCHECKED_CAST")
            val configFragment: ActionConfigFragment<PhoneAction> = configFragmentClass.newInstance() as ActionConfigFragment<PhoneAction>
            childFragmentManager.beginTransaction()
                    .replace(buttonSet.configFragmentContainer.id, configFragment)
                    .commit()

            configFragment.load(mutableAction)

        } else {
            val existingFragment = childFragmentManager.findFragmentById(buttonSet.configFragmentContainer.id)
            existingFragment?.let {
                childFragmentManager.beginTransaction()
                        .remove(it)
                        .commit()
            }
        }
    }

    fun save() {
        pendingCenterHold?.let {
            PreferenceManager.getDefaultSharedPreferences(requireContext()).edit()
                    .putString(MiscPreferences.WEAR_CENTER_LONG_PRESS.key, it).apply()
        }
        val anyActionHasConfigFragment = buttons
                .mapNotNull { childFragmentManager.findFragmentById(it.configFragmentContainer.id) }
                .isNotEmpty()

        if (anyActionChanged || anyActionHasConfigFragment) {
            for ((gesture, action) in actions.withIndex()) {
                if (isCenter && gesture == GESTURE_LONG_TAP) continue
                val button = buttons[gesture]
                if (action != null) {
                    @Suppress("UNCHECKED_CAST")
                    (childFragmentManager.findFragmentById(button.configFragmentContainer.id) as? ActionConfigFragment<PhoneAction>)
                            ?.save(action)
                }

                val buttonInfo = baseButtonInfo.copy(gesture = gesture)

                buttonConfig.saveButtonAction(buttonInfo, action)
            }

            (activity as ActivityResultReceiver)
                    .onActivityResult(REQUEST_CODE_SAVE_NOTIFICATION, Activity.RESULT_OK, null)
        }

        dismiss()
    }

    private fun startIconSelection() {
        val accent = (activity as? com.svartifoss.snfell.view.mainactivity.MainActivity)
                ?.currentAccentColor()
                ?: com.svartifoss.snfell.view.SvtfsAccent.resolve(requireContext())

        val action = displayedAction(GESTURE_SINGLE_TAP) ?: ownAction?.let(::newAction)
        BuiltInIconPicker.show(
                requireActivity(),
                accent,
                BuiltInIconPicker.Now(action?.let { customIconStorage[it] }, action?.iconTintable ?: true,
                        action?.iconInk,
                        restore = if (action?.customIconUri == null && action?.iconInk == null) null else ({
                            changeTo(GESTURE_SINGLE_TAP, copyOf(requireNotNull(action)).apply {
                                customIconUri = null
                                iconInk = null
                            })
                        })),
                onChosen = { icon, ink ->
                    if (icon != null) applyPickedIcon(icon.first, icon.second)
                    val shown = displayedAction(GESTURE_SINGLE_TAP) ?: action
                    if (shown != null && shown.iconInk != ink) {
                        changeTo(GESTURE_SINGLE_TAP, copyOf(shown).apply { iconInk = ink })
                    }
                },
                onGalleryRequested = gallery::open
        )
    }

    /** On a copy, as every change here: the button keeps its icon if the window is not saved. */
    private fun applyPickedIcon(iconUri: android.net.Uri, bitmap: android.graphics.Bitmap) {
        // A manual drawing takes precedence without changing what the button does.
        val before = presses()
        if (PlayerControls.usesPlayerIcons(ownAction, before)) {
            applyPresses(PlayerControls.withPlayerIcons(ownAction, before, false))
        }
        val action = displayedAction(GESTURE_SINGLE_TAP)?.let(::copyOf)
                ?: ownAction?.let(::newAction) ?: NullAction(requireContext())
        action.usePlayerIcon = false
        action.customIconUri = iconUri
        customIconStorage.setIcon(iconUri, bitmap)
        changeTo(GESTURE_SINGLE_TAP, action)
    }

    private val gallery = ButtonIconGallery(this, ::applyPickedIcon)

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        if (resultCode != Activity.RESULT_OK || data == null) {
            return
        }

        if (requestCode in REQUEST_CODE_PICK_ACTION until REQUEST_CODE_PICK_ACTION_TO) {
            val gesture = requestCode - REQUEST_CODE_PICK_ACTION
            val actionBundle = data.getParcelableExtra<PersistableBundle>(ActionPickerActivity.EXTRA_ACTION_BUNDLE)
            // The picker returns null for None. An absent center assignment has a built-in
            // fallback, so an explicit None must travel to the watch as an action.
            val action = PhoneAction.deserialize<PhoneAction>(requireActivity(), actionBundle)
                    ?: if (isCenter) NullAction(requireContext()) else null

            // Choosing an action never turns the switch on: with it off, the button does what
            // its name says, and so does the next one somebody puts there.
            val presses = presses()
            if (PlayerControls.isOffered(ownAction, presses) &&
                    !PlayerControls.isOn(ownAction, presses)) {
                action?.followsPlayer = false
            } else if (PlayerControls.usesPlayerIcons(ownAction, presses) &&
                    action != null && (actionKeyOf(action) in setOf(
                            StandardActions.ACTION_SKIP_TO_PREV, StandardActions.ACTION_SKIP_TO_NEXT) ||
                            gesture == GESTURE_SINGLE_TAP && PlayerControls.isPlayAction(actionKeyOf(action)))) {
                action.usePlayerIcon = true
            }
            if (gesture == GESTURE_SINGLE_TAP) replacedAction = null

            anyActionChanged = anyActionChanged || action != actions[gesture]

            actions[gesture] = action
            if (_binding == null) return
            updateButton(buttons[gesture], displayedAction(gesture))
            showPlayerControls()
        }
    }

    private class ButtonSet(val row: ItemGestureActionBinding, val configFragmentContainer: FragmentContainerView)
}
