package com.svartifoss.snfell.view.buttonconfig

import android.content.SharedPreferences
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.Rect
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import androidx.core.view.doOnLayout
import androidx.core.view.isVisible
import androidx.core.view.ViewCompat
import androidx.fragment.app.DialogFragment
import androidx.lifecycle.lifecycleScope
import androidx.preference.PreferenceManager
import com.google.android.gms.wearable.CapabilityClient
import com.google.android.gms.wearable.Wearable
import com.google.android.material.button.MaterialButton
import com.matejdro.wearutils.preferences.definition.Preferences
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.ArmGesture
import com.svartifoss.snfell.common.ArmSensitivity
import com.svartifoss.snfell.common.CommPaths
import com.svartifoss.snfell.common.MiscPreferences
import com.svartifoss.snfell.common.PinchCalibration
import com.svartifoss.snfell.common.PinchDetectorSettings
import com.svartifoss.snfell.common.PinchMode
import com.svartifoss.snfell.common.PinchPreferences
import com.svartifoss.snfell.common.PinchScope
import com.svartifoss.snfell.databinding.ItemPinchSliderBinding
import com.svartifoss.snfell.databinding.PopupPinchSettingsBinding
import com.svartifoss.snfell.view.LyraAccent
import com.svartifoss.snfell.view.styleAsBetaBadge
import com.svartifoss.snfell.view.settings.lyraRuntimeAccent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withTimeout

/** One input shared by both action assignments; edits remain a draft until Save. */
class PinchSettingsDialog : DialogFragment() {
    private lateinit var prefs: SharedPreferences
    private var viewBinding: PopupPinchSettingsBinding? = null
    private val binding get() = viewBinding!!
    private var mode = PinchMode.NATIVE
    private var scope = PinchScope.SCREEN
    private var armDown = false
    private var armGesture = ArmGesture.TWIST_TWICE
    private var armSensitivity = ArmSensitivity.NORMAL
    private var advanced = false
    private var settings = PinchDetectorSettings()
    private var openRequest: Job? = null
    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == MiscPreferences.WEAR_PINCH_CALIBRATION.key || LyraAccent.affectsResolvedColor(key)) {
            activity?.runOnUiThread {
                if (viewBinding != null) {
                    updateProfileState()
                    updateColors()
                }
            }
        }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        setStyle(STYLE_NO_TITLE, R.style.AppTheme_Dialog_Short)
        prefs = PreferenceManager.getDefaultSharedPreferences(requireContext())
        mode = PinchMode.parse(state?.getString("mode")
                ?: Preferences.getString(prefs, MiscPreferences.WEAR_HAND_GESTURE_MODE))
        scope = PinchScope.parse(state?.getString("scope")
                ?: Preferences.getString(prefs, MiscPreferences.WEAR_PINCH_SCOPE))
        armGesture = ArmGesture.parse(state?.getString("armGesture")
                ?: Preferences.getString(prefs, MiscPreferences.WEAR_ARM_GESTURE))
        armSensitivity = ArmSensitivity.parse(state?.getString("armSensitivity")
                ?: Preferences.getString(prefs, MiscPreferences.WEAR_ARM_SENSITIVITY))
        armDown = state?.getBoolean("armDown")
                ?: Preferences.getBoolean(prefs, MiscPreferences.WEAR_PINCH_ARM_DOWN)
        advanced = state?.getBoolean("advanced") ?: false
        val stored = PinchPreferences.readSettings(prefs)
        settings = PinchDetectorSettings(
                state?.getInt("sensitivity") ?: stored.sensitivityPercent,
                state?.getInt("gap") ?: stored.maxPinchGapMs,
                state?.getInt("cooldown") ?: stored.cooldownMs
        ).normalized()
    }

    override fun onCreateView(inflater: LayoutInflater, container: ViewGroup?, state: Bundle?): View {
        viewBinding = PopupPinchSettingsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, state: Bundle?) {
        super.onViewCreated(view, state)
        // This surface owns complete foreground/background pairs, including its selected modes.
        binding.root.setTag(R.id.tag_handles_accent_locally, true)
        binding.modeGroup.check(when (mode) {
            PinchMode.NATIVE -> R.id.native_mode
            PinchMode.EXPERIMENTAL -> R.id.experimental_mode
            PinchMode.COMBINED -> R.id.combined_mode
        })
        binding.modeGroup.setOnCheckedChangeListener { _, id ->
            mode = when (id) {
                R.id.experimental_mode -> PinchMode.EXPERIMENTAL
                R.id.combined_mode -> PinchMode.COMBINED
                else -> PinchMode.NATIVE
            }
            renderChoices()
        }
        binding.scopeGroup.check(when (scope) {
            PinchScope.PLAYER -> R.id.scope_player
            PinchScope.SCREEN -> R.id.scope_screen
            PinchScope.ALWAYS -> R.id.scope_always
        })
        binding.scopeGroup.setOnCheckedChangeListener { _, id ->
            scope = when (id) {
                R.id.scope_player -> PinchScope.PLAYER
                R.id.scope_always -> PinchScope.ALWAYS
                else -> PinchScope.SCREEN
            }
            renderChoices()
        }
        binding.armGestureGroup.check(when (armGesture) {
            ArmGesture.TWIST_TWICE -> R.id.arm_twist_twice
            ArmGesture.TWIST_THREE_TIMES -> R.id.arm_twist_three_times
            ArmGesture.HAMMER_TWICE -> R.id.arm_hammer_twice
        })
        binding.armGestureGroup.setOnCheckedChangeListener { _, id ->
            armGesture = when (id) {
                R.id.arm_twist_three_times -> ArmGesture.TWIST_THREE_TIMES
                R.id.arm_hammer_twice -> ArmGesture.HAMMER_TWICE
                else -> ArmGesture.TWIST_TWICE
            }
            updateColors()
        }
        binding.armSensitivityGroup.check(when (armSensitivity) {
            ArmSensitivity.LOW -> R.id.arm_sensitivity_low
            ArmSensitivity.NORMAL -> R.id.arm_sensitivity_normal
            ArmSensitivity.HIGH -> R.id.arm_sensitivity_high
        })
        binding.armSensitivityGroup.setOnCheckedChangeListener { _, id ->
            armSensitivity = when (id) {
                R.id.arm_sensitivity_low -> ArmSensitivity.LOW
                R.id.arm_sensitivity_high -> ArmSensitivity.HIGH
                else -> ArmSensitivity.NORMAL
            }
            updateColors()
        }
        binding.armDown.isChecked = armDown
        binding.armDown.setOnCheckedChangeListener { _, checked -> armDown = checked }
        bindSlider(binding.sensitivity, R.string.pinch_sensitivity_label, R.string.pinch_sensitivity_help,
                R.string.pinch_value_percent, 50, 200, settings.sensitivityPercent) {
            settings = settings.copy(sensitivityPercent = it)
        }
        bindSlider(binding.gap, R.string.pinch_gap_label, R.string.pinch_gap_help,
                R.string.pinch_value_ms, 250, 1500, settings.maxPinchGapMs) {
            settings = settings.copy(maxPinchGapMs = it)
        }
        bindSlider(binding.cooldown, R.string.pinch_cooldown_label, R.string.pinch_cooldown_help,
                R.string.pinch_value_ms, 250, 3000, settings.cooldownMs) {
            settings = settings.copy(cooldownMs = it)
        }
        binding.advancedButton.setOnClickListener { advanced = !advanced; renderAdvanced() }
        // The same screen of the watch: it tests its own detector too, calibrated or not.
        binding.calibrateButton.setOnClickListener {
            openOnWatch(binding.calibrateButton, binding.connectionStatus)
        }
        binding.testButton.setOnClickListener { openOnWatch(binding.testButton, binding.testStatus) }
        binding.cancelButton.setOnClickListener { dismiss() }
        binding.saveButton.setOnClickListener { saveSettings() }
        renderChoices()
        renderAdvanced()
        updateProfileState()
    }

    private fun bindSlider(row: ItemPinchSliderBinding, label: Int, help: Int, valueFormat: Int,
                           min: Int, max: Int, initial: Int, changed: (Int) -> Unit) {
        row.label.setText(label)
        row.help.setText(help)
        row.value.text = getString(valueFormat, initial)
        row.slider.max = max - min
        row.slider.progress = initial - min
        row.slider.contentDescription = getString(label)
        ViewCompat.setStateDescription(row.slider, row.value.text)
        row.slider.setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, value: Int, fromUser: Boolean) {
                row.value.text = getString(valueFormat, value + min)
                ViewCompat.setStateDescription(bar, row.value.text)
                changed(value + min)
            }
            override fun onStartTrackingTouch(bar: SeekBar) = Unit
            override fun onStopTrackingTouch(bar: SeekBar) = Unit
        })
    }

    private fun renderChoices() {
        binding.nativeContent.isVisible = !mode.usesCalibration
        binding.experimentalContent.isVisible = mode.usesCalibration
        binding.modeDescription.setText(when (mode) {
            PinchMode.NATIVE -> R.string.pinch_native_description
            PinchMode.EXPERIMENTAL -> R.string.pinch_experimental_description
            PinchMode.COMBINED -> R.string.pinch_combined_description
        })
        binding.scopeDescription.setText(when {
            scope == PinchScope.PLAYER -> R.string.pinch_scope_player_description
            // The other two promise more than this detector can do by itself.
            mode == PinchMode.EXPERIMENTAL -> R.string.pinch_scope_experimental_description
            scope == PinchScope.ALWAYS -> R.string.pinch_scope_always_description
            else -> R.string.pinch_scope_screen_description
        })
        updateColors()
        fitWindowHeight()
    }

    private fun renderAdvanced() {
        binding.advancedContent.isVisible = advanced
        binding.advancedButton.setText(if (advanced) R.string.pinch_advanced_hide else R.string.pinch_advanced_show)
        fitWindowHeight()
    }

    private fun updateProfileState() {
        val stored = Preferences.getString(prefs, MiscPreferences.WEAR_PINCH_CALIBRATION)
        val calibrated = PinchCalibration.decode(stored) != null
        binding.profileState.setText(when {
            calibrated -> R.string.pinch_profile_saved
            PinchCalibration.isOutdated(stored) -> R.string.pinch_profile_outdated
            else -> R.string.pinch_profile_missing
        })
        binding.calibrateButton.setText(if (calibrated) R.string.pinch_recalibrate_watch else R.string.pinch_calibrate_watch)
    }

    /** All tints come from the current dialog accent, never the static green theme defaults. */
    private fun updateColors() {
        val ctx = requireContext()
        val accent = lyraRuntimeAccent()
        val surface = ContextCompat.getColor(ctx, R.color.lyra_surface)
        val readable = LyraAccent.contrastSafe(accent, surface, minimumContrast = 4.5)
        val secondary = ContextCompat.getColor(ctx, R.color.lyra_text_secondary)
        val divider = ContextCompat.getColor(ctx, R.color.lyra_divider)
        val controls = ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                intArrayOf(divider, readable))
        fun button(button: MaterialButton, filled: Boolean = false) {
            button.backgroundTintList = ColorStateList.valueOf(if (filled) readable else Color.TRANSPARENT)
            val text = if (filled) LyraAccent.foregroundFor(readable) else readable
            button.setTextColor(ColorStateList(arrayOf(intArrayOf(-android.R.attr.state_enabled), intArrayOf()),
                    intArrayOf(secondary, text)))
            button.strokeColor = controls
            button.rippleColor = ColorStateList.valueOf(androidx.core.graphics.ColorUtils.setAlphaComponent(
                    if (filled) text else readable, 32))
        }
        binding.betaBadge.styleAsBetaBadge()
        button(binding.testButton)
        button(binding.calibrateButton)
        button(binding.advancedButton)
        button(binding.saveButton, filled = true)
        button(binding.cancelButton)
        binding.cancelButton.setTextColor(secondary)
        listOf(binding.nativeMode, binding.experimentalMode, binding.combinedMode,
                binding.scopePlayer, binding.scopeScreen, binding.scopeAlways,
                binding.armTwistTwice, binding.armTwistThreeTimes, binding.armHammerTwice,
                binding.armSensitivityLow, binding.armSensitivityNormal, binding.armSensitivityHigh).forEach { radio ->
            radio.setUseMaterialThemeColors(false)
            radio.buttonTintList = ColorStateList(arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                    intArrayOf(readable, secondary))
            radio.background = GradientDrawable().apply {
                cornerRadius = 12 * resources.displayMetrics.density
                setColor(if (radio.isChecked) androidx.core.graphics.ColorUtils.setAlphaComponent(accent, 20) else Color.TRANSPARENT)
            }
        }
        binding.armDown.thumbTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()), intArrayOf(readable, secondary))
        binding.armDown.trackTintList = ColorStateList(
                arrayOf(intArrayOf(android.R.attr.state_checked), intArrayOf()),
                intArrayOf(androidx.core.graphics.ColorUtils.setAlphaComponent(readable, 96), divider))
        listOf(binding.sensitivity, binding.gap, binding.cooldown).forEach { row ->
            row.slider.thumbTintList = controls
            row.slider.progressTintList = controls
            row.slider.progressBackgroundTintList = ColorStateList.valueOf(divider)
            row.value.setTextColor(readable)
        }
    }

    override fun onStart() {
        super.onStart()
        prefs.registerOnSharedPreferenceChangeListener(listener)
        updateProfileState()
        updateColors()
        dialog?.window?.setLayout(dialogWidth(), WindowManager.LayoutParams.WRAP_CONTENT)
        fitWindowHeight()
    }

    private fun availableFrame(): Rect =
            Rect().also { requireActivity().window.decorView.getWindowVisibleDisplayFrame(it) }

    private fun dialogWidth(): Int {
        val width = (availableFrame().width().takeIf { it > 0 }
                ?: resources.displayMetrics.widthPixels) - dp(32)
        return width.coerceAtMost(dp(520))
    }

    private fun availableHeight(): Int = ((availableFrame().height().takeIf { it > 0 }
            ?: resources.displayMetrics.heightPixels) - dp(32)).coerceAtLeast(dp(160))

    /**
     * Wraps the content while it fits, and pins the window to the available height once it does
     * not - the one state in which the weighted body is handed a bounded height and scrolls.
     *
     * Measured rather than left to the window: a WRAP_CONTENT window around taller content is
     * clipped by the display instead of being told to shrink, which is how the advanced sliders
     * ended up below the screen with nothing to scroll. Re-run whenever a section opens or closes.
     */
    private fun fitWindowHeight() {
        val root = viewBinding?.root ?: return
        // After a layout (so the width is real), and posted out of it, since resizing the window
        // from inside a layout pass would only schedule another one mid-flight.
        root.doOnLayout { root.post { applyWindowHeight(root) } }
    }

    private fun applyWindowHeight(root: View) {
        // Posted, so the dialog may have been dismissed in between.
        if (!isAdded || viewBinding == null || root.width <= 0) return
        val window = dialog?.window ?: return
        root.measure(
                View.MeasureSpec.makeMeasureSpec(root.width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED))
        // The dialog background's own insets sit between the window edge and this root.
        val chrome = (window.decorView.height - root.height).coerceAtLeast(0)
        val limit = availableHeight()
        val height = if (root.measuredHeight + chrome > limit) limit
                else WindowManager.LayoutParams.WRAP_CONTENT
        if (window.attributes.height != height) {
            window.setLayout(dialogWidth(), height)
        }
        // The measure above was taken with an unbounded height; lay out again with the real one.
        root.requestLayout()
    }

    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()

    /**
     * Always saves, also a mode that still needs a calibration: refusing it looked like a button
     * that did nothing. The watch keeps its own detector until it has a calibration, and then
     * starts the other by itself, so there is no second trip back to this dialog.
     */
    private fun saveSettings() {
        prefs.edit()
                .putString(MiscPreferences.WEAR_HAND_GESTURE_MODE.key, mode.value)
                .putString(MiscPreferences.WEAR_PINCH_SCOPE.key, scope.value)
                .putBoolean(MiscPreferences.WEAR_PINCH_ARM_DOWN.key, armDown)
                .putString(MiscPreferences.WEAR_ARM_GESTURE.key, armGesture.value)
                .putString(MiscPreferences.WEAR_ARM_SENSITIVITY.key, armSensitivity.value)
                .also { PinchPreferences.writeSettings(it, settings) }
                .apply()
        dismiss()
    }

    private fun openOnWatch(button: MaterialButton, status: TextView) {
        if (openRequest?.isActive == true) return
        val ctx = requireContext()
        button.isEnabled = false
        status.isVisible = true
        status.setText(R.string.pinch_open_sending)
        fitWindowHeight()
        openRequest = viewLifecycleOwner.lifecycleScope.launch {
            try {
                withTimeout(8_000) {
                    val nodes = Wearable.getCapabilityClient(ctx).getCapability(
                            CommPaths.WATCH_APP_CAPABILITY, CapabilityClient.FILTER_REACHABLE).await().nodes
                    val node = nodes.firstOrNull { it.isNearby } ?: nodes.firstOrNull() ?: error("No reachable watch")
                    Wearable.getMessageClient(ctx).sendMessage(node.id,
                            CommPaths.MESSAGE_OPEN_PINCH_CALIBRATION, ByteArray(0)).await()
                }
                status.setText(R.string.pinch_open_sent)
            } catch (e: CancellationException) {
                if (e is kotlinx.coroutines.TimeoutCancellationException) status.setText(R.string.pinch_open_failed)
                else throw e
            } catch (_: Exception) {
                status.setText(R.string.pinch_open_failed)
            } finally { button.isEnabled = true }
        }
    }

    override fun onStop() {
        prefs.unregisterOnSharedPreferenceChangeListener(listener)
        super.onStop()
    }

    override fun onDestroyView() {
        openRequest?.cancel()
        viewBinding = null
        super.onDestroyView()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString("mode", mode.value)
        outState.putString("scope", scope.value)
        outState.putBoolean("armDown", armDown)
        outState.putString("armGesture", armGesture.value)
        outState.putString("armSensitivity", armSensitivity.value)
        outState.putBoolean("advanced", advanced)
        outState.putInt("sensitivity", settings.sensitivityPercent)
        outState.putInt("gap", settings.maxPinchGapMs)
        outState.putInt("cooldown", settings.cooldownMs)
        super.onSaveInstanceState(outState)
    }
}
