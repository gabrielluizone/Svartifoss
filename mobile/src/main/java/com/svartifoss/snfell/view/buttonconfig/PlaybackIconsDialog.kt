package com.svartifoss.snfell.view.buttonconfig

import android.app.Dialog
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import androidx.appcompat.app.AlertDialog
import androidx.core.content.ContextCompat
import androidx.core.view.isVisible
import androidx.fragment.app.DialogFragment
import androidx.preference.PreferenceManager
import com.google.android.material.checkbox.MaterialCheckBox
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.NullAction
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.actions.playback.PlayPauseToggleAction
import com.svartifoss.snfell.actions.playback.SkipToNextAction
import com.svartifoss.snfell.actions.playback.SkipToPrevAction
import com.svartifoss.snfell.common.IconInk
import com.svartifoss.snfell.common.AppearanceContext
import com.svartifoss.snfell.common.CenterButton
import com.svartifoss.snfell.common.ScreenQuadrant
import com.svartifoss.snfell.common.ThemeAppearance
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.common.buttonconfig.GESTURE_LONG_TAP
import com.svartifoss.snfell.common.buttonconfig.GESTURE_SINGLE_TAP
import com.svartifoss.snfell.common.buttonconfig.NUM_BUTTON_GESTURES
import com.svartifoss.snfell.config.actionKeyOf
import com.svartifoss.snfell.config.buttons.PlaybackIconChoice
import com.svartifoss.snfell.config.buttons.PlaybackIconChoice.Selection
import com.svartifoss.snfell.config.buttons.PlayerControls
import com.svartifoss.snfell.databinding.DialogPlaybackIconsBinding
import com.svartifoss.snfell.databinding.ItemPlaybackIconBinding
import com.svartifoss.snfell.view.BuiltInIconPicker
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.applySvtfsDialogStyling
import com.svartifoss.snfell.view.settings.FaceScopedPreferenceDataStore
import com.svartifoss.snfell.view.watchface.theme.WatchThemeRepository

/** The current Controls page owns the assignments. The active face owns the three styles. */
class PlaybackIconsDialog : DialogFragment() {
    private val page get() = requireParentFragment() as ButtonConfigFragment
    private val config get() = requireNotNull(page.viewModel.buttonConfig.value)
    private val prefs get() = PreferenceManager.getDefaultSharedPreferences(requireContext())
    private val accent by lazy { SvtfsAccent.contrastSafe(requireContext(), SvtfsAccent.resolve(requireContext())) }
    private lateinit var binding: DialogPlaybackIconsBinding
    private lateinit var appearance: AppearanceContext
    private lateinit var glyphs: PlaybackGlyphs
    private lateinit var positions: List<Position>
    private var galleryKey: String? = null

    private inner class Position(val button: ButtonInfo, val label: String) {
        val code = button.buttonCode
        val key = button.getKey()
        val actions = List(NUM_BUTTON_GESTURES) {
            if (!button.physicalButton && code == CenterButton.TAP && it == GESTURE_LONG_TAP) null
            else config.getScreenAction(button.copy(gesture = it))
        }
        val initial = PlaybackIconChoice(PlayerControls.ownAction(button), actions.map {
            PlayerControls.Press(it?.let(::actionKeyOf), it?.followsPlayer ?: true, it?.usePlayerIcon == true)
        }, actions[GESTURE_SINGLE_TAP]?.customIconUri?.toString(), actions[GESTURE_SINGLE_TAP]?.iconInk)
        var choice = initial
        val row by lazy { ItemPlaybackIconBinding.inflate(layoutInflater, binding.positions, true) }

        fun action(gesture: Int): PhoneAction = actions[gesture]?.let {
            requireNotNull(PhoneAction.deserialize<PhoneAction>(requireContext(), it.serialize()))
        } ?: if (initial.own == null) NullAction(requireContext()) else when (code) {
            ScreenQuadrant.LEFT -> SkipToPrevAction(requireContext())
            ScreenQuadrant.RIGHT -> SkipToNextAction(requireContext())
            else -> PlayPauseToggleAction(requireContext())
        }

        private val tap by lazy { action(GESTURE_SINGLE_TAP) }

        fun render() {
            tap.customIconUri = choice.customUri?.let(Uri::parse)
            tap.iconInk = choice.ink
            glyphs.show(row.icon, code.takeUnless { button.physicalButton }, tap,
                    page.configuresPlaybackActions(), page.playerIcons.value, page.customIconStorage,
                    ContextCompat.getColor(requireContext(), R.color.svtfs_on_surface), choice.android)
            row.position.text = label
            row.source.setText(when {
                choice.android -> R.string.playback_icons_android
                choice.customUri != null -> R.string.playback_icons_custom
                else -> R.string.setting_theme
            })
            row.source.setTextColor(if (choice.android) accent else
                ContextCompat.getColor(requireContext(), R.color.svtfs_text_secondary))
            row.root.setOnClickListener { chooseSource(this) }
        }

        fun save() {
            choice.presses.forEachIndexed { gesture, press ->
                val tap = gesture == GESTURE_SINGLE_TAP
                val customChanged = tap && choice.customUri != initial.customUri
                val inkChanged = tap && choice.ink != initial.ink
                if (press == initial.presses[gesture] && !customChanged && !inkChanged) return@forEachIndexed
                val updated = action(gesture)
                updated.usePlayerIcon = press.usePlayerIcon
                if (customChanged) updated.customIconUri = choice.customUri?.let(Uri::parse)
                if (tap) updated.iconInk = choice.ink
                config.saveButtonAction(button.copy(gesture = gesture), updated)
            }
        }
    }

    override fun onCreateDialog(savedInstanceState: Bundle?): Dialog {
        binding = DialogPlaybackIconsBinding.inflate(layoutInflater)
        appearance = ThemeAppearance.resolve(prefs)
        glyphs = PlaybackGlyphs(appearance.baseFace, FaceScopedPreferenceDataStore(prefs))
        positions = buildList {
            fun zone(code: Int, label: Int) =
                    Position(ButtonInfo(false, code, GESTURE_SINGLE_TAP), getString(label))
            add(zone(ScreenQuadrant.LEFT, R.string.touch_zone_left))
            add(zone(CenterButton.TAP, R.string.touch_zone_center))
            add(zone(ScreenQuadrant.RIGHT, R.string.touch_zone_right))
            page.otherControls().forEach { (button, label) -> add(Position(button, label)) }
        }.filter { it.initial.visible }
        binding.positions.isVisible = positions.isNotEmpty()
        if (savedInstanceState != null) restoreDraft(savedInstanceState)
        binding.allButtons.playerIcons.setOnClickListener {
            val enabled = selection() != Selection.ALL
            positions.forEach { it.choice = it.choice.useAndroid(enabled) }
            render()
        }
        binding.theme.setTextColor(accent)
        val face = WatchThemeRepository.displayNameForFace(requireContext(), glyphs.face)
        binding.theme.text = getString(R.string.setting_theme) + " · " + face
        glyphs.bind(binding.glyphs, accent, ::render)
        page.playerIcons.observe(this) { render() }
        render()
        return AlertDialog.Builder(requireContext())
                .setTitle(R.string.setting_playback_icons)
                .setView(binding.root)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    if (ThemeAppearance.resolve(prefs) == appearance) glyphs.save()
                    val edited = positions.filter { it.initial != it.choice }
                    edited.forEach { it.save() }
                    if (edited.isNotEmpty()) page.viewModel.commitConfig(requireContext().applicationContext)
                    else page.refreshAssignments()
                }.create()
    }

    override fun onStart() {
        super.onStart()
        (dialog as AlertDialog).applySvtfsDialogStyling(accent)
    }

    private fun selection() = PlaybackIconChoice.selection(positions.map { it.choice })

    private fun render() {
        val selection = selection()
        binding.allButtons.root.isVisible = selection != Selection.UNAVAILABLE
        binding.allButtons.playerIcons.checkedState = when (selection) {
            Selection.ALL -> MaterialCheckBox.STATE_CHECKED
            Selection.SOME -> MaterialCheckBox.STATE_INDETERMINATE
            else -> MaterialCheckBox.STATE_UNCHECKED
        }
        binding.fallback.isVisible = positions.any { it.choice.android || it.choice.customUri != null }
        positions.forEach { it.render() }
    }

    private fun chooseSource(position: Position) {
        val choice = position.choice
        val labels = buildList {
            add(R.string.player_controls_icons)
            add(R.string.setting_theme)
            add(R.string.change_icon)
        }
        val selected = when {
            choice.android -> R.string.player_controls_icons
            choice.customUri != null -> R.string.change_icon
            else -> R.string.setting_theme
        }
        AlertDialog.Builder(requireContext()).setTitle(position.label)
                .setSingleChoiceItems(labels.map { getString(it) }.toTypedArray(), labels.indexOf(selected)) { dialog, i ->
                    dialog.dismiss()
                    when (labels[i]) {
                        R.string.player_controls_icons -> position.choice = choice.useAndroid(true)
                        R.string.setting_theme -> position.choice = choice.manual(null)
                        else -> pickCustom(position)
                    }
                    render()
                }
                .setNegativeButton(android.R.string.cancel, null)
                .show().applySvtfsDialogStyling(accent)
    }

    private fun pickCustom(position: Position) {
        val shown = position.row.icon
        val choice = position.choice
        BuiltInIconPicker.show(requireActivity(), accent,
                BuiltInIconPicker.Now(shown.drawable, tintable = shown.imageTintList != null, ink = choice.ink,
                        restore = if (choice.customUri == null && choice.ink == null) null else ({
                            position.choice = position.choice.manual(null).withInk(null)
                            render()
                        })),
                onChosen = { icon, ink ->
                    icon?.let { (uri, bitmap) -> picked(position, uri, bitmap) }
                    position.choice = position.choice.withInk(ink)
                    render()
                },
                onGalleryRequested = {
                    galleryKey = position.key
                    gallery.open()
                })
    }

    private val gallery = ButtonIconGallery(this) { uri, bitmap ->
        positions.find { it.key == galleryKey }?.let { picked(it, uri, bitmap) }
    }

    private fun picked(position: Position, uri: Uri, bitmap: Bitmap) {
        page.customIconStorage.setIcon(uri, bitmap)
        position.choice = position.choice.manual(uri.toString())
        render()
    }

    override fun onSaveInstanceState(outState: Bundle) {
        super.onSaveInstanceState(outState)
        outState.putString("gallery", galleryKey)
        outState.putString("face", appearance.toString())
        glyphs.values.forEach { (key, value) -> outState.putString(key, value) }
        positions.filter { it.initial != it.choice }.forEach {
            outState.putBoolean("android." + it.key, it.choice.android)
            outState.putString("custom." + it.key, it.choice.customUri)
            it.choice.ink?.let { ink ->
                outState.putInt("ink." + it.key, ink.color)
                outState.putBoolean("adapts." + it.key, ink.adapts)
            }
        }
    }

    private fun restoreDraft(state: Bundle) {
        galleryKey = state.getString("gallery")
        if (state.getString("face") == appearance.toString()) {
            glyphs.values.keys.forEach { key -> state.getString(key)?.let { glyphs.values[key] = it } }
        }
        positions.filter { state.containsKey("android." + it.key) }.forEach {
            val ink = if (!state.containsKey("ink." + it.key)) null else
                IconInk(state.getInt("ink." + it.key), state.getBoolean("adapts." + it.key))
            it.choice = it.initial.manual(state.getString("custom." + it.key)).withInk(ink)
                    .useAndroid(state.getBoolean("android." + it.key))
        }
    }
}
