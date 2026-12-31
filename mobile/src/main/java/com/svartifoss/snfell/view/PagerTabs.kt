package com.svartifoss.snfell.view

import android.view.ViewGroup
import android.widget.TextView
import androidx.core.view.children
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import kotlin.math.abs

/**
 * Ties [tabs] to [pager] so that a page slides in after a swipe and after a tap on its neighbour,
 * and a tap further away jumps.
 *
 * `TabLayoutMediator` offers only one answer for both. Without its smooth scroll a swipe loses its
 * animation too: letting go selects the new tab, and the mediator then sets that page at once in
 * the middle of the slide. With it, a long jump lays out every page in between, and the pager
 * could come to rest on a different page from the selected tab.
 */
fun attachPagerTabs(tabs: TabLayout, pager: ViewPager2,
                    configure: TabLayoutMediator.TabConfigurationStrategy): TabLayoutMediator {
    val mediator = TabLayoutMediator(tabs, pager, /* autoRefresh = */ true, /* smoothScroll = */ true, configure)
    centreNames(tabs)
    mediator.attach()
    // Added last, so TabLayout asks it first. The mediator then finds the pager already there.
    // A swipe has moved the current page before its tab is selected, so it is left alone.
    tabs.addOnTabSelectedListener(object : TabLayout.OnTabSelectedListener {
        override fun onTabSelected(tab: TabLayout.Tab) {
            if (abs(tab.position - pager.currentItem) > 1) pager.setCurrentItem(tab.position, false)
        }

        override fun onTabUnselected(tab: TabLayout.Tab) = Unit
        override fun onTabReselected(tab: TabLayout.Tab) = Unit
    })
    return mediator
}

/** Centres the names by their letters, as [CenteredLabel] does. TabLayout centres the line, and
 *  before Google Sans's padded box was corrected the names stood above an icon on the same row. */
private fun centreNames(tabs: TabLayout) = tabs.addOnLayoutChangeListener { _, _, _, _, _, _, _, _, _ ->
    val strip = tabs.getChildAt(0) as? ViewGroup ?: return@addOnLayoutChangeListener
    for (tab in strip.children) {
        val name = (tab as? ViewGroup)?.children?.filterIsInstance<TextView>()?.firstOrNull() ?: continue
        val first = name.visibleTop() ?: continue
        val last = name.visibleBottom(alone = true) ?: continue
        name.translationY = tab.height / 2f - name.top - (first + last) / 2f
    }
}
