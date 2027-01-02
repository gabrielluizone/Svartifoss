package com.svartifoss.snfell.view.buttonconfig

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.svartifoss.snfell.R
import com.svartifoss.snfell.actions.PhoneAction
import com.svartifoss.snfell.common.CenterLongPressAction
import com.svartifoss.snfell.common.buttonconfig.ButtonInfo
import com.svartifoss.snfell.config.ActionConfig
import com.svartifoss.snfell.config.DefaultConfigGenerator
import com.svartifoss.snfell.config.buttons.ButtonConfig
import com.svartifoss.snfell.config.buttons.CenterHold
import com.svartifoss.snfell.config.buttons.SharedControls
import com.svartifoss.snfell.databinding.FragmentControlsBinding
import com.svartifoss.snfell.proto.WatchInfo
import com.svartifoss.snfell.view.ActivityResultReceiver
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.attachPagerTabs
import com.svartifoss.snfell.view.mainactivity.MainActivity

/**
 * One destination for configuring controls in both playback states. The two configurations are
 * deliberately presented as states of the same feature instead of unrelated bottom-nav pages.
 *
 * The chain on the first line of a page joins them into one set of controls ([SharedControls]).
 */
class ControlsFragment : Fragment(), ActivityResultReceiver {
    companion object {
        private const val OPEN_ICONS = "openPlaybackIcons"

        fun newInstance(openIcons: Boolean) = ControlsFragment().apply {
            arguments = Bundle().apply { putBoolean(OPEN_ICONS, openIcons) }
        }

        private const val STATE_SELECTED_MODE = "selectedControlMode"
        private const val MODE_PLAYING = 0
        private const val MODE_STOPPED = 1

        // Bottom-nav destinations are replaced rather than kept alive. Remember the last mode for
        // the current process so returning to Controls does not unexpectedly jump to another state.
        private var lastSelectedMode = MODE_PLAYING
    }

    private var _binding: FragmentControlsBinding? = null
    private val binding get() = _binding!!
    internal val playerIcons by lazy {
        PreviewIconSource((requireActivity() as MainActivity).activeMediaSession(),
                requireContext().applicationContext)
    }
    private var selectedMode = MODE_PLAYING
    private lateinit var pages: Pages
    private var tabsMediator: TabLayoutMediator? = null
    private var pageChangeCallback: ViewPager2.OnPageChangeCallback? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentControlsBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        pages = Pages(SharedControls.isOn(requireContext()))
        binding.controlsPager.adapter = pages

        tabsMediator = attachPagerTabs(binding.controlsTabs, binding.controlsPager) { tab, position ->
            tab.setText(when {
                pages.shared -> R.string.controls_state_both
                position == MODE_PLAYING -> R.string.controls_state_playing
                else -> R.string.controls_state_stopped
            })
        }

        selectedMode = (savedInstanceState?.getInt(STATE_SELECTED_MODE) ?: lastSelectedMode)
            .coerceIn(MODE_PLAYING, pages.itemCount - 1)

        pageChangeCallback = object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) {
                showMode(position)
            }
        }.also { binding.controlsPager.registerOnPageChangeCallback(it) }

        binding.controlsPager.setCurrentItem(selectedMode, false)
        showMode(selectedMode)

        (activity as? MainActivity)?.applyAccentToView(binding.controlsTabs)
    }

    /** With one set of controls there is one page, and its tab says that it is for both. */
    private inner class Pages(var shared: Boolean) : FragmentStateAdapter(this@ControlsFragment) {
        override fun getItemCount() = if (shared) 1 else 2

        override fun createFragment(position: Int): Fragment =
            ButtonConfigFragment.newInstance(position == MODE_PLAYING)
    }

    /** Only the resumed page of the pager consumes a search hit. */
    internal fun consumeIconRequest(): Boolean {
        if (arguments?.getBoolean(OPEN_ICONS) != true) return false
        arguments?.remove(OPEN_ICONS)
        return true
    }

    private fun openPages() = childFragmentManager.fragments.filterIsInstance<ButtonConfigFragment>()

    /** The chain of one of the pages was tapped. */
    internal fun toggleShared() {
        val shared = !pages.shared
        val open = openPages().filter { it.view != null }
        // The page on screen is the one whose controls go to both.
        val page = open.firstOrNull { it.configuresPlaybackActions() == (selectedMode == MODE_PLAYING) }
            ?: return
        page.shareControls(shared)
        open.forEach { it.refreshAssignments() }
        // What was replaced could not be set aside, so nothing was.
        if (SharedControls.isOn(requireContext()) != shared) return

        if (shared) binding.controlsPager.setCurrentItem(MODE_PLAYING, false)
        pages.shared = shared
        if (shared) pages.notifyItemRemoved(MODE_STOPPED) else pages.notifyItemInserted(MODE_STOPPED)
        open.forEach { it.showSharedLink(shared) }
        Notice.done(requireContext(),
            if (shared) R.string.controls_shared_on else R.string.controls_shared_off)
    }

    /** Both states go back to what a new install has, on this phone and with this watch. */
    internal fun restoreDefaults(config: ActionConfig, watch: WatchInfo?) {
        val context = requireContext()
        val sets = listOf(true to config.getPlayingConfig(), false to config.getStoppedConfig())
        val before = sets.map { (_, set) -> set.getAllActions().map { it.key to it.value } }
        val centerHold = CenterHold(context.applicationContext, config)
        val holdBefore = centerHold.setting
        if (pages.shared) toggleShared()

        // The one default that is not an assignment.
        centerHold.setting = CenterLongPressAction.VALUE_FACES
        val defaults = DefaultConfigGenerator(context.applicationContext)
        sets.forEach { (playing, set) ->
            // A watch that is not there cannot say which buttons it has, so its own stay.
            val hardware = if (watch != null) defaults.hardwareButtons(playing, watch).toList()
            else set.getAllActions().filter { it.key.physicalButton }.map { it.key to it.value }
            set.assign(defaults.screenButtons(playing).toList() + hardware)
        }
        openPages().filter { it.view != null }.forEach { it.refreshAssignments() }
        Notice.done(context, getString(R.string.controls_restored),
            action = Notice.Action(R.string.quick_panel_editor_undo) {
                centerHold.setting = holdBefore
                sets.zip(before).forEach { (set, actions) -> set.second.assign(actions) }
                if (_binding != null) {
                    openPages().filter { it.view != null }.forEach { it.refreshAssignments() }
                }
            })
    }

    private fun ButtonConfig.assign(actions: List<Pair<ButtonInfo, PhoneAction>>) {
        getAllActions().map { it.key }.forEach { saveButtonAction(it, null) }
        actions.forEach { (button, action) -> saveButtonAction(button, action) }
        commit()
    }

    private fun showMode(mode: Int) {
        selectedMode = mode
        lastSelectedMode = mode
    }

    override fun onStart() {
        super.onStart()
        (activity as? TitledActivity)?.updateActivityTitle(getString(R.string.controls_header))
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putInt(STATE_SELECTED_MODE, selectedMode)
        super.onSaveInstanceState(outState)
    }

    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        val activeModePlaysMusic = (_binding?.controlsPager?.currentItem ?: selectedMode) == MODE_PLAYING
        childFragmentManager.fragments
            .asSequence()
            .filterIsInstance<ButtonConfigFragment>()
            .firstOrNull { it.configuresPlaybackActions() == activeModePlaysMusic }
            ?.onActivityResult(requestCode, resultCode, data)
    }

    override fun onDestroyView() {
        pageChangeCallback?.let(binding.controlsPager::unregisterOnPageChangeCallback)
        pageChangeCallback = null
        tabsMediator?.detach()
        tabsMediator = null
        binding.controlsPager.adapter = null
        _binding = null
        super.onDestroyView()
    }
}
