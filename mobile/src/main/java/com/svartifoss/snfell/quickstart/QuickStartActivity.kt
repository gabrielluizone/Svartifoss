package com.svartifoss.snfell.quickstart

import android.content.Context
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.activity.OnBackPressedCallback
import androidx.core.content.ContextCompat
import androidx.core.content.edit
import androidx.core.view.ViewCompat
import androidx.preference.PreferenceManager
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.svartifoss.snfell.NotificationService
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AdaptiveTextContrast
import com.svartifoss.snfell.setup.SetupCheckActivity
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.mainactivity.NOTIFICATION_ACCESS_PROMPTED_PREF
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * The quick start: five short pages that show a new install how Svartifoss works on the phone and
 * on the watch ([QuickStartPages]). A new install reaches it once from the welcome screen
 * ([WelcomeActivity], opened by [QuickStartPrompt]); the help screen
 * opens it again on request.
 *
 * Skip is always at hand, and Back goes to the previous page before it leaves. When the phone still
 * lacks notification access, the last button opens the setup check, which is what comes next, and
 * records that the check has been offered so the main screen does not open it a second time.
 */
class QuickStartActivity : SvtfsActivity() {

    private lateinit var pages: List<QuickStartPage>
    private var setupPending = false

    private lateinit var pager: ViewPager2
    private lateinit var position: TextView
    private lateinit var dots: LinearLayout
    private lateinit var skip: MaterialButton
    private lateinit var back: MaterialButton
    private lateinit var next: MaterialButton
    private var accent = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_quick_start)

        setupPending = if (intent.hasExtra(EXTRA_PREVIEW_PENDING)) {
            intent.getBooleanExtra(EXTRA_PREVIEW_PENDING, false)
        } else !NotificationService.isEnabled(this)
        pages = QuickStartPages.pages(setupPending)
        accent = SvtfsAccent.resolve(this)
        val textAccent = SvtfsAccent.contrastSafe(accent, PhoneTheme.background(this), minimumContrast = 4.5)

        position = findViewById(R.id.quick_start_position)
        dots = findViewById(R.id.quick_start_dots)
        skip = findViewById(R.id.quick_start_skip)
        back = findViewById(R.id.quick_start_back)
        next = findViewById(R.id.quick_start_next)
        pager = findViewById(R.id.quick_start_pager)

        skip.setTextColor(textAccent)
        back.setTextColor(textAccent)
        next.backgroundTintList = ColorStateList.valueOf(accent)
        // The button style's label is always white, which is unreadable on a light accent.
        next.setTextColor(if (AdaptiveTextContrast.prefersDarkText(accent)) Color.BLACK else Color.WHITE)

        pager.adapter = PagesAdapter(pages, accent)
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(position: Int) = showPosition(position)
        })
        buildDots()

        skip.setOnClickListener { finish() }
        back.setOnClickListener { pager.currentItem = pager.currentItem - 1 }
        next.setOnClickListener {
            if (pager.currentItem < pages.lastIndex) pager.currentItem = pager.currentItem + 1
            else finishGuide()
        }
        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (pager.currentItem > 0) pager.currentItem = pager.currentItem - 1 else finish()
            }
        })

        showPosition(pager.currentItem)
    }

    private fun showPosition(index: Int) {
        val text = getString(R.string.quick_start_position, index + 1, pages.size)
        position.text = text
        val last = index == pages.lastIndex
        back.visibility = if (index == 0) View.INVISIBLE else View.VISIBLE
        skip.visibility = if (last) View.INVISIBLE else View.VISIBLE
        next.setText(when {
            !last -> R.string.quick_start_next
            setupPending -> R.string.setup_check
            else -> R.string.quick_start_finish
        })
        for (i in 0 until dots.childCount) paintDot(dots.getChildAt(i), i == index)
        // The pages change without a new window, so the screen reader is told where it is.
        ViewCompat.setAccessibilityPaneTitle(pager, text)
    }

    private fun finishGuide() {
        if (setupPending && !intent.hasExtra(EXTRA_PREVIEW_PENDING)) {
            PreferenceManager.getDefaultSharedPreferences(this)
                    .edit { putBoolean(NOTIFICATION_ACCESS_PROMPTED_PREF, true) }
            startActivity(Intent(this, SetupCheckActivity::class.java))
        }
        finish()
    }

    private fun buildDots() {
        val density = resources.displayMetrics.density
        repeat(pages.size) {
            dots.addView(View(this).apply {
                layoutParams = LinearLayout.LayoutParams((8 * density).toInt(), (8 * density).toInt()).apply {
                    marginStart = (4 * density).toInt()
                    marginEnd = (4 * density).toInt()
                }
            })
        }
    }

    private fun paintDot(dot: View, current: Boolean) {
        val density = resources.displayMetrics.density
        dot.layoutParams = (dot.layoutParams as LinearLayout.LayoutParams).apply {
            width = ((if (current) 22 else 8) * density).toInt()
        }
        dot.background = GradientDrawable().apply {
            cornerRadius = 4 * density
            setColor(if (current) accent else ContextCompat.getColor(this@QuickStartActivity, R.color.svtfs_divider))
        }
    }

    private class PagesAdapter(
            private val pages: List<QuickStartPage>,
            private val accent: Int
    ) : RecyclerView.Adapter<PagesAdapter.Holder>() {

        class Holder(view: View) : RecyclerView.ViewHolder(view) {
            val badge: View = view.findViewById(R.id.quick_start_badge)
            val icon: ImageView = view.findViewById(R.id.quick_start_icon)
            val title: TextView = view.findViewById(R.id.quick_start_page_title)
            val description: TextView = view.findViewById(R.id.quick_start_page_desc)
        }

        override fun getItemCount() = pages.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int) = Holder(
                LayoutInflater.from(parent.context).inflate(R.layout.item_quick_start_page, parent, false))

        override fun onBindViewHolder(holder: Holder, position: Int) {
            val page = pages[position]
            // The same soft wash of the accent behind an accent glyph the Updates screen uses.
            holder.badge.backgroundTintList = ColorStateList.valueOf((accent and 0x00FFFFFF) or (0x24 shl 24))
            holder.icon.setImageResource(page.icon)
            holder.icon.imageTintList = ColorStateList.valueOf(accent)
            holder.title.setText(page.title)
            holder.description.setText(page.description)
        }
    }

    companion object {
        private const val EXTRA_PREVIEW_PENDING = "preview_setup_pending"

        fun preview(context: Context, setupPending: Boolean) {
            context.startActivity(Intent(context, QuickStartActivity::class.java)
                    .putExtra(EXTRA_PREVIEW_PENDING, setupPending))
        }

        fun open(context: Context) = context.startActivity(Intent(context, QuickStartActivity::class.java))
    }
}
