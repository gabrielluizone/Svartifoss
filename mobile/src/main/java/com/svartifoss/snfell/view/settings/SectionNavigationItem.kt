package com.svartifoss.snfell.view.settings

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes

/** A visible destination on a Settings overview screen. */
data class SectionNavigationItem(
    val key: String,
    @StringRes val title: Int,
    @StringRes val description: Int,
    @DrawableRes val icon: Int
)
