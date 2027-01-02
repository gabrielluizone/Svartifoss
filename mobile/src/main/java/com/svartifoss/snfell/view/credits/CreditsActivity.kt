package com.svartifoss.snfell.view.credits

import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.TextView
import androidx.annotation.DrawableRes
import androidx.preference.Preference
import androidx.preference.PreferenceCategory
import androidx.preference.PreferenceFragmentCompat
import androidx.preference.PreferenceScreen
import androidx.preference.PreferenceViewHolder
import com.svartifoss.snfell.R
import com.svartifoss.snfell.quickstart.WelcomeSlideshow
import com.svartifoss.snfell.view.IconRowLayout
import com.svartifoss.snfell.view.Notice
import com.svartifoss.snfell.view.RowBlocks
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SvtfsActivity
import com.svartifoss.snfell.view.settings.OpenSourceLicenses
import com.svartifoss.snfell.view.settings.PhoneTheme

/**
 * Who and what Svartifoss is built on, from Settings → Data & support: Music Center for Wear and
 * WearUtils by matejdro, where the app began; the photographers of the welcome screen's photos,
 * read from [WelcomeSlideshow.photos] so the two cannot disagree; LRCLIB, for the lyrics; and the
 * open-source licenses, the same dialog Settings opens. Each row opens its page.
 *
 * Profile photos and project icons are bundled so the screen works offline.
 */
class CreditsActivity : SvtfsActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_credits)
        setSupportActionBar(findViewById(R.id.credits_toolbar))
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        supportActionBar?.title = getString(R.string.credits_title)
        if (savedInstanceState == null) {
            supportFragmentManager.beginTransaction()
                    .replace(R.id.credits_list, CreditsFragment())
                    .commit()
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        finish()
        return true
    }

    class CreditsFragment : PreferenceFragmentCompat() {

        override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
            super.onViewCreated(view, savedInstanceState)
            RowBlocks.group(listView) { it is IconRowLayout }
        }

        override fun onCreatePreferences(savedInstanceState: Bundle?, rootKey: String?) {
            val context = preferenceManager.context
            val screen = preferenceManager.createPreferenceScreen(context)
            preferenceScreen = screen

            screen.category(R.string.credits_origin_category).apply {
                row(getString(R.string.credits_music_center), getString(R.string.credits_music_center_summary),
                        MUSIC_CENTER_URL, R.drawable.credit_music_center)
                row(getString(R.string.credits_wearutils), getString(R.string.credits_wearutils_summary),
                        WEARUTILS_URL, R.drawable.credit_matejdro)
            }

            screen.category(R.string.credits_photos_category).apply {
                // One row per photographer, in the order their first photo appears, opening that photo.
                WelcomeSlideshow.photos.groupBy { it.photographer }.forEach { (photographer, photos) ->
                    row(photographer.displayName,
                            resources.getQuantityString(R.plurals.credits_photos_summary, photos.size, photos.size),
                            UNSPLASH_PHOTO_URL + photos.first().unsplashId, photographer.portrait)
                }
            }

            screen.category(R.string.credits_lyrics_category).apply {
                row(getString(R.string.credits_lrclib), getString(R.string.credits_lrclib_summary), LRCLIB_URL,
                        R.drawable.credit_lrclib)
            }

            screen.category(R.string.credits_code_category).apply {
                addPreference(Preference(context).apply {
                    layoutResource = R.layout.pref_item
                    isPersistent = false
                    setIcon(R.drawable.ic_licenses)
                    title = getString(R.string.licenses)
                    summary = getString(R.string.credits_licenses_summary)
                    setOnPreferenceClickListener {
                        OpenSourceLicenses.show(requireActivity())
                        true
                    }
                })
            }
        }

        private fun PreferenceScreen.category(title: Int): PreferenceCategory =
                object : PreferenceCategory(context) {
                    override fun onBindViewHolder(holder: PreferenceViewHolder) {
                        super.onBindViewHolder(holder)
                        val accent = SvtfsAccent.contrastSafe(SvtfsAccent.resolve(context), PhoneTheme.background(context))
                        (holder.findViewById(android.R.id.title) as? TextView)?.setTextColor(accent)
                    }
                }.also { category ->
                    category.layoutResource = R.layout.pref_category_header
                    category.isIconSpaceReserved = false
                    category.title = getString(title)
                    addPreference(category)
                }

        private fun PreferenceCategory.row(title: String, summary: String, url: String, @DrawableRes avatar: Int) {
            addPreference(Preference(context).apply {
                layoutResource = R.layout.pref_item_avatar
                isPersistent = false
                setIcon(avatar)
                this.title = title
                this.summary = summary
                setOnPreferenceClickListener {
                    open(url)
                    true
                }
            })
        }

        private fun open(url: String) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
            } catch (e: ActivityNotFoundException) {
                Notice.error(requireContext(), R.string.playlist_shortcut_open_failed)
            }
        }
    }

    private companion object {
        const val MUSIC_CENTER_URL = "https://github.com/matejdro/WearMusicCenter"
        const val WEARUTILS_URL = "https://github.com/matejdro/WearUtils"
        const val LRCLIB_URL = "https://lrclib.net"
        const val UNSPLASH_PHOTO_URL = "https://unsplash.com/photos/"
    }
}
