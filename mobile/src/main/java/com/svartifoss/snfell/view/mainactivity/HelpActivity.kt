package com.svartifoss.snfell.view.mainactivity

import android.os.Bundle
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.viewpager2.adapter.FragmentStateAdapter
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.tabs.TabLayout
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.attachPagerTabs

/**
 * Hosts the usage guide: two pages, the phone app and the watch ([HelpPage]), each a
 * [TutorialFragment]. The guide used to be a bottom-nav tab; that slot now belongs to the watch
 * face customization screen, so the guide opens from the toolbar's help button instead.
 */
class HelpActivity : SvtfsActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_help)

        setSupportActionBar(findViewById(R.id.help_toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.tutorial_header)

        // Outside MainActivity's live accent traversal, so the tabs take the accent once here.
        val accent = SvtfsAccent.resolve(this)
        val tabs = findViewById<TabLayout>(R.id.help_tabs)
        if (!PhoneTheme.isExpressive(this)) {
            tabs.setSelectedTabIndicatorColor(accent)
            tabs.setTabTextColors(
                    ContextCompat.getColor(this, R.color.svtfs_text_secondary),
                    SvtfsAccent.contrastSafe(accent, PhoneTheme.background(this), minimumContrast = 4.5))
        }

        val pager = findViewById<ViewPager2>(R.id.help_pager)
        pager.adapter = object : FragmentStateAdapter(this) {
            override fun getItemCount() = HelpPage.entries.size
            override fun createFragment(position: Int): Fragment =
                    TutorialFragment.newInstance(HelpPage.entries[position])
        }
        attachPagerTabs(tabs, pager) { tab, position ->
            tab.setText(when (HelpPage.entries[position]) {
                HelpPage.PHONE -> R.string.update_device_phone
                HelpPage.WATCH -> R.string.update_device_watch
            })
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }
}
