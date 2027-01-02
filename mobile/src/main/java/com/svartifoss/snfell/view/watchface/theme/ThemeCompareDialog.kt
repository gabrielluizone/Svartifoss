package com.svartifoss.snfell.view.watchface.theme

import android.app.Activity
import android.app.Dialog
import android.content.res.ColorStateList
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageButton
import android.widget.LinearLayout
import android.widget.TextView
import androidx.annotation.IdRes
import androidx.core.graphics.ColorUtils
import androidx.core.view.ViewCompat
import androidx.core.view.children
import androidx.core.view.doOnPreDraw
import androidx.core.view.marginBottom
import androidx.core.view.marginTop
import androidx.core.view.updateLayoutParams
import androidx.recyclerview.widget.RecyclerView
import androidx.viewpager2.widget.ViewPager2
import com.google.android.material.button.MaterialButton
import com.google.android.material.button.MaterialButtonToggleGroup
import com.svartifoss.snfell.R
import com.svartifoss.snfell.view.ExpressiveParts
import com.svartifoss.snfell.view.SvtfsAccent
import com.svartifoss.snfell.view.SystemBars
import com.svartifoss.snfell.view.settings.PhoneTheme
import com.svartifoss.snfell.view.watchface.PreviewButtonIcons
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.WatchPreviewView.PreviewSurface
import com.svartifoss.snfell.view.watchface.sample.SampleCoverButton
import com.svartifoss.snfell.view.watchface.sample.SampleCovers
import com.svartifoss.snfell.view.watchface.sample.SampleSongChoice
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * The watch themes one at a time, as large as the phone allows, to choose one without putting each
 * on the watch.
 *
 * Opened from a card of Watch themes. A swipe moves to the next theme in the order of that screen,
 * on the same song and cover and on the same screen of the watch (player, always-on, quick panel
 * and the rest), so what changes from one page to the next is the theme alone. Looking around
 * writes nothing: only Apply does, through [Host]. The window then stays open with the button saying
 * so, because the next thing somebody does is look at their wrist, and perhaps try another. The
 * covers by the watch's corner draw all of them on another song.
 *
 * The pages are live [WatchPreviewView]s, the one in front and its two neighbours, and go with the
 * window. The order is the one the window opened with: a theme made a favorite here would otherwise
 * slide away from under the finger to its new section.
 */
internal class ThemeCompareDialog(
        private val activity: Activity,
        private var themes: List<Theme>,
        startKey: String,
        surface: PreviewSurface,
        icons: PreviewButtonIcons?,
        private val host: Host
) {
    /** A theme as this window shows it. [profile] is read when its page comes up. */
    class Theme(
            val key: String,
            val name: String,
            val description: String,
            val applied: Boolean,
            val favorite: Boolean,
            val profile: () -> WatchThemeProfile?
    )

    /** What the window asks of Watch themes, which answers each with [update]. */
    interface Host {
        fun apply(key: String)
        fun toggleFavorite(key: String)
        /** Draws every theme on the next cover, those of the list too, and answers with [showCover]. */
        fun changeCover()
        fun showMenu(anchor: View, key: String)
        fun onClosed(key: String)
    }

    private enum class Surface(@IdRes val button: Int, val surface: PreviewSurface) {
        PLAYER(R.id.compare_surface_player, PreviewSurface.PLAYER),
        AOD(R.id.compare_surface_aod, PreviewSurface.AOD),
        QUICK_PANEL(R.id.compare_surface_quick_panel, PreviewSurface.QUICK_PANEL),
        VOLUME(R.id.compare_surface_volume, PreviewSurface.VOLUME),
        PROGRESS(R.id.compare_surface_progress, PreviewSurface.SEEK),
        QUEUE(R.id.compare_surface_queue, PreviewSurface.QUEUE)
    }

    private val dialog = Dialog(activity, R.style.SvtfsPickerDialog)
    // The activity's inflater, so AppCompat still puts its own views in, with the dialog's theme.
    private val root: View = activity.layoutInflater.cloneInContext(dialog.context)
            .inflate(R.layout.dialog_theme_compare, null)
    private val density = activity.resources.displayMetrics.density
    private val accent = SvtfsAccent.resolve(activity)

    private val stage: ViewGroup = root.findViewById(R.id.compare_stage)
    /** The pager with the covers on top of it, as tall as the watch. */
    private val watch: View = root.findViewById(R.id.compare_watch)
    private val pager: ViewPager2 = root.findViewById(R.id.compare_pager)
    private val covers: SampleCoverButton = root.findViewById(R.id.compare_cover)
    private val name: TextView = root.findViewById(R.id.compare_name)
    private val description: TextView = root.findViewById(R.id.compare_description)
    private val position: TextView = root.findViewById(R.id.compare_position)
    private val star: ImageButton = root.findViewById(R.id.compare_favorite)
    private val applyButton: MaterialButton = root.findViewById(R.id.compare_apply)
    private val surfaces: MaterialButtonToggleGroup = root.findViewById(R.id.compare_surfaces)

    private var current = themes.indexOfFirst { it.key == startKey }.coerceAtLeast(0)
    private var shown = Surface.values().firstOrNull { it.surface == surface } ?: Surface.PLAYER
    private var buttonIcons = icons
    private val mirrored = activity.resources.configuration.layoutDirection == View.LAYOUT_DIRECTION_RTL
    private var pages: PageAdapter? = null

    /** The theme in front, and the screen it is on, for reopening the window after a rotation. */
    val key: String get() = themes[current].key
    val surface: PreviewSurface get() = shown.surface

    fun show() {
        dialog.setContentView(root, ViewGroup.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        dialog.window?.let {
            SystemBars.fillDialog(it, root, darkMarks = !PhoneTheme.isDark(activity))
        }
        ViewCompat.setAccessibilityPaneTitle(root, activity.getText(R.string.watch_themes_title))

        root.findViewById<View>(R.id.compare_back).setOnClickListener { dialog.dismiss() }
        root.findViewById<View>(R.id.compare_more).setOnClickListener { host.showMenu(it, key) }
        star.setOnClickListener { host.toggleFavorite(key) }
        applyButton.setOnClickListener { host.apply(key) }
        covers.setOnClickListener { host.changeCover() }
        covers.showSample()
        surfaces.check(shown.button)
        surfaces.addOnButtonCheckedListener { _, checked, isChecked ->
            // The group reports the new button before it lets go of the old one, so the colours are
            // set from [shown], never from what is checked at this moment.
            if (isChecked) Surface.values().firstOrNull { it.button == checked }?.let(::turnTo)
            colourSurfaces()
        }
        colourSurfaces()
        showCurrent()
        setUpPager()
        dialog.setOnDismissListener {
            val last = key
            pager.adapter = null
            pages = null
            host.onClosed(last)
        }
        dialog.show()
    }

    fun dismiss() = dialog.dismiss()

    /**
     * The library or the applied theme changed. The pages keep their order; a theme that is gone
     * leaves it, and a new one, such as a copy, joins at the end.
     */
    fun update(latest: List<Theme>) {
        if (!dialog.isShowing) return
        val front = key
        val before = themes.map(Theme::key)
        val byKey = latest.associateBy(Theme::key)
        val next = before.mapNotNull(byKey::get) + latest.filter { it.key !in before }
        if (next.isEmpty()) {
            dialog.dismiss()
            return
        }
        themes = next
        current = next.indexOfFirst { it.key == front }.takeIf { it >= 0 }
                ?: current.coerceAtMost(next.lastIndex)
        if (next.map(Theme::key) != before) {
            pages?.notifyDataSetChanged()
            pager.setCurrentItem(current, false)
        }
        showCurrent()
    }

    fun setButtonIcons(icons: PreviewButtonIcons) {
        buttonIcons = icons
        pages?.previews { it.setButtonIcons(icons) }
    }

    /** The pages turn to the cover chosen for every preview, in the theme each of them has. */
    fun showCover() {
        pages?.previews { it.showChosenSample() }
        covers.showSample()
    }

    private fun dp(value: Int) = (value * density).roundToInt()

    private fun setUpPager() {
        pager.registerOnPageChangeCallback(object : ViewPager2.OnPageChangeCallback() {
            override fun onPageSelected(index: Int) {
                if (index == current) return
                current = index
                showCurrent()
            }
        })
        stage.doOnPreDraw {
            // The words under the watch keep their room, with a line to spare for a theme whose
            // description is longer than this one's, and the watch takes the largest circle left.
            val upright = description.parent === stage
            val spare = if (upright && description.lineCount < 2) description.lineHeight else 0
            val words = spare + stage.children.filter { it !== watch }
                    .sumOf { it.height + it.marginTop + it.marginBottom }
            val size = min(dp(WATCH_MAX_DP), min(stage.width - dp(WATCH_SIDE_DP),
                    stage.height - words - dp(WATCH_MARGIN_DP))).coerceAtLeast(1)
            // Placed once, so the watch stays where it is from one theme to the next.
            watch.updateLayoutParams<LinearLayout.LayoutParams> {
                height = size + dp(WATCH_MARGIN_DP)
                topMargin = ((stage.height - words - height) / 2).coerceAtLeast(0)
            }
            placeCovers(size)
            // The neighbours show at the sides, which says that there is something to swipe to.
            val side = ((stage.width - size - dp(PEEK_GAP_DP)) / 2).coerceAtLeast(0)
            (pager.getChildAt(0) as RecyclerView).apply {
                setPadding(side, 0, side, 0)
                clipToPadding = false
                clipChildren = false
            }
            pager.offscreenPageLimit = 1
            // Shrunk, and with the room its shadow needs, the next watch would only just miss the
            // screen. This brings it as close as a gap to the one in front.
            val nearer = (size * NEIGHBOUR_ROOM - dp(PEEK_GAP_DP / 2)) * if (mirrored) -1 else 1
            // On its side the window ends the pager half way across, which would cut a neighbour
            // that shows in the middle of nothing. There it only comes up on a swipe.
            val resting = if (upright) NEIGHBOUR_ALPHA else 0f
            pager.setPageTransformer { page, offset ->
                val away = min(1f, abs(offset))
                page.translationX = -nearer * offset.coerceIn(-1f, 1f)
                page.alpha = 1f - away * (1f - resting)
                page.scaleX = 1f - away * (1f - NEIGHBOUR_SCALE)
                page.scaleY = page.scaleX
                // Only what is in front moves, and both while one takes the place of the other.
                page.findViewById<WatchPreviewView>(R.id.visual_choice_preview).animated = away < 1f
            }
            pages = PageAdapter(size).also { pager.adapter = it }
            pager.setCurrentItem(current, false)
        }
    }

    /** By the lower corner of the round watch, where its square is empty, as on the Watch tab. */
    private fun placeCovers(size: Int) {
        val away = max(size / 2f - dp(22), size * .33f + dp(6))
        covers.translationX = if (mirrored) -away else away
        covers.translationY = away
    }

    private fun turnTo(surface: Surface) {
        if (shown == surface) return
        shown = surface
        pages?.previews { it.showPreviewSurface(surface.surface) }
    }

    /** The words, the star and the button, for the theme in front. */
    private fun showCurrent() {
        val theme = themes[current]
        name.text = theme.name
        description.text = theme.description
        position.text = activity.getString(
                if (theme.applied) R.string.visual_choice_position_current
                else R.string.visual_choice_position,
                current + 1, themes.size)

        star.setImageResource(
                if (theme.favorite) com.svartifoss.snfell.common.R.drawable.ic_star
                else R.drawable.ic_star_border)
        star.imageTintList = ColorStateList.valueOf(
                if (theme.favorite) SvtfsAccent.contrastSafe(activity, accent)
                else activity.getColor(R.color.svtfs_on_surface))
        star.isSelected = theme.favorite
        star.contentDescription = activity.getString(
                if (theme.favorite) R.string.watch_theme_favorite_remove
                else R.string.watch_theme_favorite_add)

        // Once the theme is on, the button says so in the same place, and has nothing left to do.
        val surface = activity.getColor(R.color.svtfs_surface)
        val ink = if (theme.applied) activity.getColor(R.color.svtfs_on_surface)
                else SvtfsAccent.foregroundFor(accent)
        applyButton.isEnabled = !theme.applied
        applyButton.setText(
                if (theme.applied) R.string.watch_theme_compare_applied else R.string.color_picker_apply)
        applyButton.setIconResource(if (theme.applied) R.drawable.ic_check_circle else 0)
        applyButton.iconTint = ColorStateList.valueOf(
                SvtfsAccent.contrastSafe(accent, surface, minimumContrast = 3.0))
        applyButton.setTextColor(ink)
        applyButton.backgroundTintList = ColorStateList.valueOf(if (theme.applied) surface else accent)
        applyButton.strokeWidth = if (theme.applied) dp(1) else 0
        applyButton.strokeColor = ColorStateList.valueOf(activity.getColor(R.color.svtfs_divider))
        if (theme.applied) ExpressiveParts.tonal(applyButton)
    }

    /** As in the details of a community theme: the screen in front is filled with the accent. */
    private fun colourSurfaces() {
        val surface = activity.getColor(R.color.svtfs_surface)
        val quiet = SvtfsAccent.contrastSafe(
                ColorUtils.blendARGB(surface, activity.getColor(R.color.svtfs_text_secondary), 0.55f),
                surface, minimumContrast = 3.0)
        val edge = SvtfsAccent.contrastSafe(accent, surface, minimumContrast = 3.0)
        val text = SvtfsAccent.contrastSafe(accent, surface, minimumContrast = 4.5)
        for (choice in Surface.values()) {
            val isShown = choice == shown
            root.findViewById<MaterialButton>(choice.button).apply {
                backgroundTintList = ColorStateList.valueOf(if (isShown) accent else surface)
                strokeColor = ColorStateList.valueOf(if (isShown) edge else quiet)
                setTextColor(if (isShown) SvtfsAccent.foregroundFor(accent) else text)
                ExpressiveParts.choice(this, isShown)
            }
        }
    }

    private inner class PageAdapter(private val size: Int) : RecyclerView.Adapter<Page>() {
        private val bound = LinkedHashSet<WatchPreviewView>()

        fun previews(action: (WatchPreviewView) -> Unit) = bound.forEach(action)

        override fun getItemCount() = themes.size

        override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): Page {
            val view = LayoutInflater.from(parent.context)
                    .inflate(R.layout.item_visual_choice_page, parent, false)
            val preview = view.findViewById<WatchPreviewView>(R.id.visual_choice_preview)
            preview.updateLayoutParams {
                width = size
                height = size
            }
            val page = Page(view, preview)
            // A tap on the neighbour that shows at the side turns to it.
            view.setOnClickListener {
                val index = page.bindingAdapterPosition
                if (index != RecyclerView.NO_POSITION && index != current) pager.setCurrentItem(index, true)
            }
            view.isSoundEffectsEnabled = false
            return page
        }

        override fun onBindViewHolder(page: Page, index: Int) {
            val theme = themes[index]
            bound.add(page.preview)
            page.itemView.contentDescription = theme.name + ". " + theme.description
            buttonIcons?.let(page.preview::setButtonIcons)
            theme.profile()?.let { page.preview.setThemeProfile(it, useLocalArtwork = true) }
            if (shown != Surface.PLAYER) page.preview.showPreviewSurface(shown.surface)
        }

        override fun onViewRecycled(page: Page) {
            bound.remove(page.preview)
        }
    }

    private class Page(view: View, val preview: WatchPreviewView) : RecyclerView.ViewHolder(view)

    private companion object {
        /** The largest the watch is drawn, so a tablet does not fill the screen with it. */
        const val WATCH_MAX_DP = 420

        /** Room left beside the watch, for the neighbours to show in. */
        const val WATCH_SIDE_DP = 64

        /** Room above and below the watch, where its shadow falls. */
        const val WATCH_MARGIN_DP = 20
        const val PEEK_GAP_DP = 12
        const val NEIGHBOUR_ALPHA = 0.45f
        const val NEIGHBOUR_SCALE = 0.9f

        /** What a preview, and one at [NEIGHBOUR_SCALE], leave free beside the watch they draw. */
        const val NEIGHBOUR_ROOM = 0.107f
    }
}

/** The cover chosen for every preview, with the one a tap brings up under it. */
internal fun SampleCoverButton.showSample() {
    val song = SampleSongChoice.current(context)
    show(SampleCovers.small(song), SampleCovers.small(song.next), song.title)
}
