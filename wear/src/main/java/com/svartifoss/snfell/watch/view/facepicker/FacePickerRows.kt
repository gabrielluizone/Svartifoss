package com.svartifoss.snfell.watch.view.facepicker

import com.svartifoss.snfell.common.ThemeSections

/** The parts of the picker, in the order it shows them. */
enum class FaceSection { FAVORITES, CUSTOM, BUILT_IN }

/** One row of the picker. */
sealed interface FacePickerRow {
    /** Tells the row from every other one, so the list keeps its place when rows are added. */
    val id: String

    /** The screen's title. */
    data object Title : FacePickerRow {
        override val id: String get() = "title"
    }

    data class Heading(val section: FaceSection) : FacePickerRow {
        override val id: String get() = "heading:$section"
    }

    data class Theme(val option: WatchFaceOption) : FacePickerRow {
        override val id: String get() = "theme:${option.key}"
    }

    /** The button that shows more of [section]. */
    data class LoadMore(val section: FaceSection) : FacePickerRow {
        override val id: String get() = "more:$section"
    }
}

/**
 * What the picker shows, worked out from the themes and from how much of each part was asked for.
 *
 * The favorites and the user's own themes open as a few rows with a button that brings the next
 * ones, because everything below them has to be scrolled past on a screen that fits three rows. The
 * built-in themes are the last part, so nothing is behind them and they need no button.
 *
 * Pure, so what is on screen and where it opens are pinned by JVM tests.
 */
object FacePickerRows {
    /** How many favorites show before the button: the picker's reason to open, so the longer list. */
    const val FAVORITES_FIRST = 6

    /** How many of the user's own and downloaded themes show before the button. */
    const val CUSTOM_FIRST = 4

    /** How many more each press of the button brings. */
    const val STEP = 6

    /**
     * How many of [total] rows to show when [limit] were asked for.
     *
     * A button that would bring a single row takes that row's place, so the row is shown instead.
     */
    fun shown(total: Int, limit: Int): Int = if (total <= limit + 1) total else limit

    /**
     * The limit a part opens with: [first], or as many presses more as it takes for the theme in
     * use to be on the list. A picker that hides the one you have on looks as if it lost track.
     */
    fun openingLimit(options: List<WatchFaceOption>, first: Int, selectedKey: String): Int {
        val selected = options.indexOfFirst { it.key == selectedKey }
        var limit = first
        while (selected >= shown(options.size, limit)) limit += STEP
        return limit
    }

    fun build(
            sections: ThemeSections<WatchFaceOption>,
            favoritesLimit: Int,
            customLimit: Int
    ): List<FacePickerRow> = buildList {
        fun part(section: FaceSection, options: List<WatchFaceOption>, limit: Int) {
            // An empty titled part promises content that never arrives.
            if (options.isEmpty()) return
            add(FacePickerRow.Heading(section))
            val shown = shown(options.size, limit)
            options.take(shown).forEach { add(FacePickerRow.Theme(it)) }
            if (shown < options.size) add(FacePickerRow.LoadMore(section))
        }
        add(FacePickerRow.Title)
        part(FaceSection.FAVORITES, sections.favorites, favoritesLimit)
        part(FaceSection.CUSTOM, sections.custom, customLimit)
        part(FaceSection.BUILT_IN, sections.builtIn, Int.MAX_VALUE - 1)
    }

    /**
     * The row to open on, or null to open at the top.
     *
     * Without favorites that is the theme in use, which is usually off-screen. With them, the
     * picker opens on the favorites, because reaching those without scrolling is what they are for:
     * on the one in use if it is a favorite, and otherwise at the top, where they start.
     */
    fun openingRow(rows: List<FacePickerRow>, selectedKey: String): Int? {
        val selected = rows.indexOfFirst { (it as? FacePickerRow.Theme)?.option?.key == selectedKey }
                .takeIf { it >= 0 } ?: return null
        if (rows.none { it == FacePickerRow.Heading(FaceSection.FAVORITES) }) return selected
        val favoritesEnd = rows.indexOfFirst {
            it is FacePickerRow.Heading && it.section != FaceSection.FAVORITES
        }
        return selected.takeIf { favoritesEnd < 0 || it < favoritesEnd }
    }
}
