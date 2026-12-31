package com.svartifoss.snfell.view.watchface.theme

import androidx.annotation.DrawableRes
import androidx.annotation.LayoutRes
import androidx.annotation.StringRes
import com.svartifoss.snfell.R

/**
 * How the Community themes gallery lays out its cards.
 *
 * Every view binds the same views by the same ids, so the card logic in [OnlineThemesActivity]
 * (preview, author photograph, likes, installed marker, status badge) is written once and each view
 * only decides how much of it is on screen and how large:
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
        @StringRes val label: Int,
        @DrawableRes val icon: Int,
        /** Whether the card has room for the likes and downloads line. */
        val showsMetrics: Boolean,
        private val minimumColumnWidthDp: Int,
        private val largeTextColumnWidthDp: Int,
        private val maximumColumns: Int
) {
    GRID(
            preferenceValue = "grid",
            itemLayout = R.layout.item_community_theme_card,
            label = R.string.online_theme_view_grid,
            icon = R.drawable.ic_grid_view,
            showsMetrics = true,
            minimumColumnWidthDp = 164,
            largeTextColumnWidthDp = 190,
            maximumColumns = 4),
    LIST(
            preferenceValue = "list",
            itemLayout = R.layout.item_community_theme_list,
            label = R.string.online_theme_view_list,
            icon = R.drawable.ic_view_list,
            showsMetrics = true,
            minimumColumnWidthDp = 300,
            largeTextColumnWidthDp = 360,
            maximumColumns = 3),
    SHOWCASE(
            preferenceValue = "showcase",
            itemLayout = R.layout.item_community_theme_showcase,
            label = R.string.online_theme_view_showcase,
            icon = R.drawable.ic_view_agenda,
            showsMetrics = true,
            minimumColumnWidthDp = 320,
            largeTextColumnWidthDp = 340,
            maximumColumns = 2),
    MOSAIC(
            preferenceValue = "mosaic",
            itemLayout = R.layout.item_community_theme_mosaic,
            label = R.string.online_theme_view_mosaic,
            icon = R.drawable.ic_apps,
            showsMetrics = false,
            minimumColumnWidthDp = 104,
            largeTextColumnWidthDp = 128,
            maximumColumns = 6);

    /** Adaptive column count, kept pure so narrow phones and large text cannot crush a card. */
    fun spanCount(viewportWidthDp: Int, fontScale: Float): Int {
        val horizontalListPaddingDp = 14
        val columnWidthDp = if (fontScale >= 1.3f) largeTextColumnWidthDp else minimumColumnWidthDp
        return ((viewportWidthDp - horizontalListPaddingDp) / columnWidthDp)
                .coerceIn(1, maximumColumns)
    }

    companion object {
        const val PREFERENCE_KEY = "community_gallery_view"

        val DEFAULT = GRID

        fun fromPreference(value: String?): CommunityGalleryView =
                values().firstOrNull { it.preferenceValue == value } ?: DEFAULT
    }
}
