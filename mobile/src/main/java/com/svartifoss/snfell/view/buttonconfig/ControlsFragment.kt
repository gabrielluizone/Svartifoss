package com.svartifoss.snfell.view.buttonconfig

import android.content.Intent
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Switch
import androidx.appcompat.widget.TooltipCompat
import androidx.core.content.ContextCompat
import androidx.core.view.AccessibilityDelegateCompat
import androidx.core.view.ViewCompat
import androidx.core.view.accessibility.AccessibilityNodeInfoCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayoutMediator
import com.svartifoss.snfell.R
import com.svartifoss.snfell.config.buttons.SharedControls
import com.svartifoss.snfell.databinding.FragmentControlsBinding
import com.svartifoss.snfell.view.ActivityResultReceiver
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.attachPagerTabs
import com.svartifoss.snfell.view.mainactivity.MainActivity

/**
 * One destination for configuring controls in both playback states. The two configurations are
 * deliberately presented as states of the same feature instead of unrelated bottom-nav pages.
 *
 * The chain beside the two tabs joins them into one set of controls ([SharedControls]).
 */
class ControlsFragment : Fragment(), ActivityResultReceiver {
    companion object {
        private const val STATE_SELECTED_MODE = "selectedControlMode"
        private const val MODE_PLAYING = 0
        private const val MODE_STOPPED = 1

        // Bottom-nav destinations are replaced rather than kept alive. Remember the last mode for
        // the current process so returning to Controls does not unexpectedly jump to another state.
        private var lastSelectedMode = MODE_PLAYING
    }

    private var _binding: FragmentControlsBinding? = null
    private val binding get() = _binding!!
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

        binding.controlsShared.setOnClickListener { share(!pages.shared) }
        TooltipCompat.setTooltipText(binding.controlsShared, getString(R.string.controls_shared))
        // It is drawn as an icon and works like a switch, so a screen reader calls it one.
        ViewCompat.setAccessibilityDelegate(binding.controlsShared, object : AccessibilityDelegateCompat() {
            override fun onInitializeAccessibilityNodeInfo(host: View, info: AccessibilityNodeInfoCompat) {
                super.onInitializeAccessibilityNodeInfo(host, info)
                info.className = Switch::class.java.name
                info.isCheckable = true
                info.isChecked = pages.shared
            }
        })

        (activity as? MainActivity)?.applyAccentToView(binding.controlsTabs)
        tintShared()
    }

    /** With one set of controls there is one page, and its tab says that it is for both. */
    private inner class Pages(var shared: Boolean) : FragmentStateAdapter(this@ControlsFragment) {
        override fun getItemCount() = if (shared) 1 else 2

        override fun createFragment(position: Int): Fragment =
            ButtonConfigFragment.newInstance(position == MODE_PLAYING)
    }

    private fun openPages() = childFragmentManager.fragments.filterIsInstance<ButtonConfigFragment>()

    private fun share(shared: Boolean) {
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
        tintShared()
        Notice.done(requireContext(),
            if (shared) R.string.controls_shared_on else R.string.controls_shared_off)
    }

    private fun showMode(mode: Int) {
        selectedMode = mode
        lastSelectedMode = mode
    }

    /** In the accent while the tabs are joined, and as quiet as an unselected tab otherwise. */
    private fun tintShared() {
        val button = binding.controlsShared
        button.setTag(R.id.tag_uses_accent, pages.shared)
        button.imageTintList = ContextCompat.getColorStateList(requireContext(),
            if (pages.shared) R.color.lyra_accent else R.color.lyra_text_secondary)
        (activity as? MainActivity)?.applyAccentToView(button)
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
