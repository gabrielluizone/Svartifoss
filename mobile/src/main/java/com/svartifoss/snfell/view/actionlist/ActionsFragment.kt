package com.svartifoss.snfell.view.actionlist

import android.os.Bundle
import android.view.View
import androidx.core.os.bundleOf
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.snackbar.Snackbar
import com.google.android.material.tabs.TabLayoutMediator
import com.svartifoss.snfell.R
import com.svartifoss.snfell.databinding.FragmentActionsBinding
import com.svartifoss.snfell.view.FabFragment
import com.svartifoss.snfell.view.TitledActivity
import com.svartifoss.snfell.view.attachPagerTabs

/** The menu orders actions. The library orders saved links, including ones used only by a button. */
class ActionsFragment : Fragment(R.layout.fragment_actions), FabFragment {
    private var tabs: TabLayoutMediator? = null
    private var pager: ViewPager2? = null
    private var addButton: FloatingActionButton? = null
    private val pageChange = object : ViewPager2.OnPageChangeCallback() {
        override fun onPageSelected(position: Int) {
            addButton?.let(::prepareFab)
        }
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val binding = FragmentActionsBinding.bind(view)
        pager = binding.actionsPager.apply {
            adapter = object : FragmentStateAdapter(this@ActionsFragment) {
                override fun getItemCount() = 2
                override fun createFragment(position: Int): Fragment =
                        if (position == SHORTCUTS) SavedShortcutsFragment() else ActionListFragment()
            }
            if (savedInstanceState == null && arguments?.getBoolean(OPEN_SHORTCUTS) == true) {
                setCurrentItem(SHORTCUTS, false)
            }
            registerOnPageChangeCallback(pageChange)
        }
        tabs = attachPagerTabs(binding.actionsTabs, binding.actionsPager) { tab, position ->
            tab.setText(if (position == SHORTCUTS) R.string.add_menu_saved_title
                    else R.string.actions_watch_menu_section)
        }
    }

    override fun onStart() {
        super.onStart()
        (activity as? TitledActivity)?.updateActivityTitle(getString(R.string.nav_actions))
    }

    override fun prepareFab(fab: FloatingActionButton) {
        addButton = fab
        fab.contentDescription = getString(if (pager?.currentItem == SHORTCUTS)
            R.string.playlist_shortcuts_add else R.string.actions_add)
    }

    override fun onFabClicked() {
        if (pager?.currentItem == SHORTCUTS) {
            childFragmentManager.fragments.filterIsInstance<SavedShortcutsFragment>()
                    .firstOrNull()?.addShortcut()
        } else {
            childFragmentManager.fragments.filterIsInstance<ActionListFragment>()
                    .firstOrNull()?.addAction()
        }
    }

    override fun onDestroyView() {
        tabs?.detach()
        tabs = null
        pager?.unregisterOnPageChangeCallback(pageChange)
        pager?.adapter = null
        pager = null
        addButton = null
        super.onDestroyView()
    }

    companion object {
        private const val SHORTCUTS = 1
        private const val OPEN_SHORTCUTS = "open_shortcuts"

        fun newInstance(openShortcuts: Boolean) = ActionsFragment().apply {
            arguments = bundleOf(OPEN_SHORTCUTS to openShortcuts)
        }
    }
}

/** The add button sits outside the pages' CoordinatorLayouts. Keep Undo and Add block above it. */
internal fun Fragment.actionsSnackbar(message: CharSequence, duration: Int): Snackbar {
    val fab = activity?.findViewById<View>(R.id.fab)?.takeIf { it.isShown }
    return Snackbar.make(fab ?: requireView(), message, duration).apply {
        if (fab != null) setAnchorView(fab)
    }
}
