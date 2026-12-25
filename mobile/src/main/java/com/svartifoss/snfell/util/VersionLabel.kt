package com.svartifoss.snfell.util

import com.svartifoss.snfell.BuildConfig

/** The installed version in full, as support needs it: name, version code and where it came from. */
object VersionLabel {
    val phone: String
        get() = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE}) · " +
                if (BuildConfig.FLAVOR == "play") "Google Play" else "GitHub"
}
