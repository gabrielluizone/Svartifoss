package com.svartifoss.snfell.view.watchface.home

import android.annotation.SuppressLint
import android.content.Context
import android.util.AttributeSet
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.ViewGroup
import android.widget.FrameLayout
import android.widget.LinearLayout
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.attachPagerTabs
import com.svartifoss.snfell.view.settings.PhoneTheme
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
    /** Both lists, inflated once. The pager only shows them, so their height is always known. */
    private val pages by lazy {
        listOf(R.layout.pref_home_areas, R.layout.pref_home_quick).map {
            LayoutInflater.from(context).inflate(it, pager, false)
        }
    }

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
        bindAreas(pages[0])
        bindQuick(pages[1])
        if (!PhoneTheme.isExpressive(context)) {
            tabs.setTabTextColors(secondary, textAccent)
            tabs.setSelectedTabIndicatorColor(accent)
        }
        // Updates to the live palette or a switch must not reset a swipe in progress.
        if (pager.adapter != null) return

        pager.offscreenPageLimit = 1
        pager.adapter = PagesAdapter()
        pager.setCurrentItem(if (showQuick) 1 else 0, false)
        attachPagerTabs(tabs, pager) { tab, position ->
            tab.setText(if (position == 0) R.string.watch_home_areas_title else R.string.watch_home_quick_title)
        }
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = this@WatchHomePages.onSelect(position == 1)
        })
    }

    /**
     * Gives every name the same room around it. Tabs of equal width leave a short name far more
     * room than a long one, which looks off centre however exact it is.
     *
     * Done at every measure, because TabLayout makes the tabs equal again whenever the indicator is
     * given a colour, and the accent changes with every cover.
     */
    private fun balanceTabs() {
        val strip = tabs.getChildAt(0) as ViewGroup
        for (index in 0 until strip.childCount) {
            // The fields and not a new object: setting that would ask for another layout from here.
            (strip.getChildAt(index).layoutParams as LayoutParams).apply {
                width = LayoutParams.WRAP_CONTENT
                weight = 1f
            }
        }
    }

    /** The pager is as tall as the taller list. Left to itself it takes the height of the page in
     *  front and cuts the end of the other. */
    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        val width = MeasureSpec.makeMeasureSpec(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.EXACTLY)
        val natural = MeasureSpec.makeMeasureSpec(0, MeasureSpec.UNSPECIFIED)
        pager.layoutParams.height = pages.maxOf {
            it.measure(width, natural)
            it.measuredHeight
        }
        balanceTabs()
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
    }

    private inner class PagesAdapter : RecyclerView.Adapter<RecyclerView.ViewHolder>() {
        override fun getItemCount() = pages.size
        override fun getItemViewType(position: Int) = position

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
            val frame = FrameLayout(parent.context)
            frame.layoutParams = ViewGroup.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            return object : RecyclerView.ViewHolder(frame) {}
        }

        override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
            val page = pages[position]
            if (page.parent === holder.itemView) return
            (page.parent as? ViewGroup)?.removeView(page)
            (holder.itemView as ViewGroup).addView(page)
        }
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
