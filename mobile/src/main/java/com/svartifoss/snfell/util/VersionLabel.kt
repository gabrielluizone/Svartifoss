package com.svartifoss.snfell.util

import com.svartifoss.snfell.BuildConfig

/** The Play Store build is the app itself, so only the GitHub one says where it came from. */
object VersionLabel {
    val phone: String
        get() = BuildConfig.VERSION_NAME + if (BuildConfig.FLAVOR != "play") " · GitHub" else ""
}
