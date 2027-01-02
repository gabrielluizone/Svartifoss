package com.svartifoss.snfell.view.watchface.theme

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.svartifoss.snfell.R

/**
 * How the Community themes gallery lays out its cards, and Watch themes too: the same four views,
 * with the same names and icons, each screen remembering a choice of its own.
 *
 * Every view binds the same views by the same ids, so the card logic in [OnlineThemesActivity]
 * (preview, author photograph, likes, installed marker, status badge) is written once and each view
 * only decides how much of it is on screen and how large. The same goes for the star, the menu and
 * the outline of a card in [WatchThemesActivity], whose layouts are [watchThemeLayout]:
 *
 * - [GRID] is the original two-column card and stays the default.
 * - [LIST] is one row per theme with a small watch beside the name, author, layout and counts, for
 *   reading through names and authors quickly - the view for someone who knows what they want.
 * - [SHOWCASE] gives each theme the full width, so the watch is drawn about as large as the phone
 *   allows and the details of a face (its fonts, rings and panels) can be judged before opening it.
 * - [MOSAIC] shows only the watches, three or more to a row with the name under each, for browsing
 *   by look across many themes at once.
 *
 * The choice is a phone-only preference: it never reaches the watch and is not part of a theme.
 */
internal enum class CommunityGalleryView(
        val preferenceValue: String,
        @LayoutRes val itemLayout: Int,
        /** The card of Watch themes, where the themes are this phone's own. */
        @LayoutRes val watchThemeLayout: Int,
        @StringRes val label: Int,
        @DrawableRes val icon: Int,
        /** Whether the card has room for the likes and downloads line. */
        val showsMetrics: Boolean,
        private val minimumColumnWidthDp: Int,
        private val largeTextColumnWidthDp: Int,
        private val maximumColumns: Int,
        /** What a card of Watch themes keeps of its column on both sides of the watch, margins
         *  included, and the widest it draws one. */
        private val watchThemeInsetDp: Int,
        private val watchThemeMaximumDp: Int
) {
    GRID(
            preferenceValue = "grid",
            itemLayout = R.layout.item_community_theme_card,
            watchThemeLayout = R.layout.item_watch_theme_grid,
            label = R.string.online_theme_view_grid,
            icon = R.drawable.ic_grid_view,
            showsMetrics = true,
            minimumColumnWidthDp = 164,
            largeTextColumnWidthDp = 190,
            maximumColumns = 4,
            watchThemeInsetDp = 38,
            watchThemeMaximumDp = 400),
    LIST(
            preferenceValue = "list",
            itemLayout = R.layout.item_community_theme_list,
            watchThemeLayout = R.layout.item_watch_theme,
            label = R.string.online_theme_view_list,
            icon = R.drawable.ic_view_list,
            showsMetrics = true,
            minimumColumnWidthDp = 300,
            largeTextColumnWidthDp = 360,
            maximumColumns = 3,
            watchThemeInsetDp = 0,
            watchThemeMaximumDp = 80),
    SHOWCASE(
            preferenceValue = "showcase",
            itemLayout = R.layout.item_community_theme_showcase,
            watchThemeLayout = R.layout.item_watch_theme_showcase,
            label = R.string.online_theme_view_showcase,
            icon = R.drawable.ic_view_agenda,
            showsMetrics = true,
            minimumColumnWidthDp = 320,
            largeTextColumnWidthDp = 340,
            maximumColumns = 2,
            watchThemeInsetDp = 50,
            watchThemeMaximumDp = 300),
    MOSAIC(
            preferenceValue = "mosaic",
            itemLayout = R.layout.item_community_theme_mosaic,
            watchThemeLayout = R.layout.item_watch_theme_mosaic,
            label = R.string.online_theme_view_mosaic,
            icon = R.drawable.ic_apps,
            showsMetrics = false,
            minimumColumnWidthDp = 104,
            largeTextColumnWidthDp = 128,
            maximumColumns = 6,
            watchThemeInsetDp = 22,
            watchThemeMaximumDp = 400);

    /** Adaptive column count, kept pure so narrow phones and large text cannot crush a card. */
    fun spanCount(viewportWidthDp: Int, fontScale: Float): Int = columns(viewportWidthDp,
            if (fontScale >= LARGE_TEXT) largeTextColumnWidthDp else minimumColumnWidthDp)

    /**
     * The same for Watch themes, where the cards of [GRID] and [MOSAIC] hold nothing but the watch
     * and its name: they fit side by side on a narrower phone and with larger text, and seeing two
     * themes at once is what the view is for.
     */
    fun watchThemeSpanCount(viewportWidthDp: Int, fontScale: Float): Int = when (this) {
        GRID -> columns(viewportWidthDp, if (fontScale >= LARGE_TEXT) 170 else 150)
        MOSAIC -> columns(viewportWidthDp, if (fontScale >= LARGE_TEXT) 112 else 100)
        LIST, SHOWCASE -> spanCount(viewportWidthDp, fontScale)
    }

    private fun columns(viewportWidthDp: Int, columnWidthDp: Int): Int =
            ((viewportWidthDp - LIST_PADDING_DP) / columnWidthDp).coerceIn(1, maximumColumns)

    /**
     * How wide Watch themes draws a watch in a column of [columnWidthDp]. The pictures are drawn at
     * this size and not scaled, so that a theme is as sharp in the list as the phone can show it.
     */
    fun watchThemePictureDp(columnWidthDp: Float): Float =
            (columnWidthDp - watchThemeInsetDp).coerceIn(1f, watchThemeMaximumDp.toFloat())

    companion object {
        private const val LARGE_TEXT = 1.3f
        private const val LIST_PADDING_DP = 14

        const val PREFERENCE_KEY = "community_gallery_view"

        /** The view of Watch themes, chosen apart from the gallery's. */
        const val WATCH_THEMES_PREFERENCE_KEY = "watch_themes_view"

        val DEFAULT = GRID

        fun fromPreference(value: String?): CommunityGalleryView =
                values().firstOrNull { it.preferenceValue == value } ?: DEFAULT
    }
}
