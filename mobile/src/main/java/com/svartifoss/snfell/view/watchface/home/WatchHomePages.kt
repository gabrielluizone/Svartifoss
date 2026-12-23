package com.svartifoss.snfell.view.watchface.home

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.google.android.material.tabs.TabLayoutMediator
import com.svartifoss.snfell.R
import kotlin.math.abs

/** One horizontal pager inside the vertical preference list. The preview and theme strip
 * are siblings outside this view, so their horizontal gestures never reach the pager. */
class WatchHomePages(context: Context, attrs: AttributeSet?) : LinearLayout(context, attrs) {
    private val tabs by lazy { findViewById<TabLayout>(R.id.home_tabs) }
    private val pager by lazy { findViewById<ViewPager2>(R.id.home_pager) }
    private val slop = ViewConfiguration.get(context).scaledTouchSlop
    private var startX = 0f
    private var startY = 0f
    private var overTabs = false
    private var onSelect: (Boolean) -> Unit = {}
    private var bindPage: (Int, View) -> Unit = { _, _ -> }

    internal fun bind(
            showQuick: Boolean,
            accent: Int,
            textAccent: Int,
            secondary: Int,
            onSelect: (Boolean) -> Unit,
            bindAreas: (View) -> Unit,
            bindQuick: (View) -> Unit
    ) {
        setTag(R.id.tag_handles_accent_locally, true)
        this.onSelect = onSelect
        bindPage = { position, root ->
            if (position == 0) bindAreas(root) else bindQuick(root)
        }
        tabs.setTabTextColors(secondary, textAccent)
        tabs.setSelectedTabIndicatorColor(accent)
        val adapter = pager.adapter
        if (adapter != null) {
            // Updates to the live palette or a switch must not reset a swipe in progress.
            adapter.notifyItemRangeChanged(0, adapter.itemCount, Unit)
            return
        }

        pager.offscreenPageLimit = 1
        pager.adapter = PagesAdapter()
        pager.setCurrentItem(if (showQuick) 1 else 0, false)
        TabLayoutMediator(tabs, pager, false) { tab, position ->
            tab.setText(if (position == 0) R.string.watch_home_areas_title else R.string.watch_home_quick_title)
        }.attach()
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = this@WatchHomePages.onSelect(position == 1)
        })
    }

    private inner class PagesAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = 2
        override fun getItemViewType(position: Int) =
                if (position == 0) R.layout.pref_home_areas else R.layout.pref_home_quick

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val page = LayoutInflater.from(parent.context).inflate(viewType, parent, false)
            page.layoutParams.height = ViewGroup.LayoutParams.MATCH_PARENT
            return object : RecyclerView.ViewHolder(page) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) =
                bindPage(position, holder.itemView)
    }

    // TabLayout normally handles taps only. Hand a deliberate horizontal drag on its labels
    // to the same pager so velocity, RTL and the indicator all follow the list's gesture.
    override fun onInterceptTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> {
                startX = event.x
                startY = event.y
                overTabs = event.y < tabs.bottom
            }
            MotionEvent.ACTION_MOVE -> if (overTabs) {
                val dx = abs(event.x - startX)
                val dy = abs(event.y - startY)
                if (dy > slop && dy >= dx) overTabs = false
                if (dx > slop && dx > dy && pager.beginFakeDrag()) {
                    parent.requestDisallowInterceptTouchEvent(true)
                    return true
                }
            }
        }
        return false
    }

    @SuppressLint("ClickableViewAccessibility")
    override fun onTouchEvent(event: MotionEvent): Boolean {
        if (!pager.isFakeDragging) return super.onTouchEvent(event)
        when (event.actionMasked) {
            MotionEvent.ACTION_MOVE, MotionEvent.ACTION_UP -> {
                pager.fakeDragBy(event.x - startX)
                startX = event.x
                if (event.actionMasked == MotionEvent.ACTION_UP) pager.endFakeDrag()
            }
            MotionEvent.ACTION_CANCEL -> pager.endFakeDrag()
        }
        return true
    }
}
