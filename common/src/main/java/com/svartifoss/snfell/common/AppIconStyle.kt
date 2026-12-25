package com.svartifoss.snfell.common

/**
 * Launcher icon styles. The phone and the watch each choose their own, and each style has an icon
 * for both.
 *
 * - [SOLID]: the original flat background.
 * - [GRADIENT]: the Play build's branded default.
 * - [CREAM]: the same two colours on both devices with their roles swapped. The phone's icon is
 *   charcoal with a cream mark, the watch's is cream with a charcoal mark (`launcher_charcoal` and
 *   `launcher_cream` in `common`'s colours), which is the polarity each device already used for its
 *   other styles - a light mark on the phone, a dark one on the watch.
 * - [FEATHER]: Charcoal Feather (Portuguese: Pena de Carvão), after the haibane - the "charcoal
 *   feathers" - of the anime Haibane Renmei. Four colours rather than a swapped pair, still in the
 *   polarity above: the phone's icon is a dark green (#435244) with a warm grey mark (#BCB8AD), the
 *   watch's a pale yellow (#F5F3D9) with a brown mark (#6C5E3B) - the `launcher_feather_*` colours in
 *   `common`. The preference value is `feather` because values are `[a-z]+` protocol identifiers.
 * - [CORAL], [OCEAN] and [VIOLET]: a palette per device, like Feather, in the same polarity. Each is
 *   a saturated ground with a pale mark on the phone and a pale ground with a deep mark of the same
 *   hue on the watch (`launcher_coral_*`, `launcher_ocean_*`, `launcher_violet_*` in `common`).
 *
 * [KITKAT] uses the red and white of the Android 4.4 Easter egg. GitHub offers it alongside
 * the original flat icon. Play offers all the styles in this enum. [aliasName] is
 * what both launcher controllers address. The launcher only ever sees one of them enabled.
 * `AppIconStyleContractTest` pins that the enum, the manifests, the icon resources, the picker
 * arrays and the translations all list the same styles.
 */
enum class AppIconStyle(val preferenceValue: String, val aliasName: String) {
    SOLID("solid", ".LauncherIconSolid"),
    GRADIENT("gradient", ".LauncherIconGradient"),
    CREAM("cream", ".LauncherIconCream"),
    FEATHER("feather", ".LauncherIconFeather"),
    CORAL("coral", ".LauncherIconCoral"),
    OCEAN("ocean", ".LauncherIconOcean"),
    VIOLET("violet", ".LauncherIconViolet"),
    KITKAT("kitkat", ".LauncherIconKitKat"),
    /** The white badge with the chocolate mark. */
    CHOCOLATE("chocolate", ".LauncherIconChocolate");

    // A separate original alias avoids inheriting a disabled Play alias during an in-place upgrade.
    fun aliasForBuild(play: Boolean): String = if (!play && this == SOLID) ".LauncherIconOriginal" else aliasName

    companion object {
        private val githubStyles = listOf(SOLID, KITKAT, CHOCOLATE)

        fun available(play: Boolean): List<AppIconStyle> = if (play) entries else githubStyles

        /** Enforce the installed build's catalogue even for backups and mixed phone/watch pairs. */
        fun forBuild(value: String?, play: Boolean): AppIconStyle =
                available(play).firstOrNull { it.preferenceValue == value } ?: if (play) DEFAULT else SOLID

        /**
         * The watch's own choice. Without one it follows the phone's, as it did when there was a
         * single setting: `kitkat` then meant the chocolate badge on the watch, so it still does.
         */
        fun forWatch(watchValue: String?, phoneValue: String?, play: Boolean): AppIconStyle {
            if (!watchValue.isNullOrEmpty()) return forBuild(watchValue, play)
            val phone = forBuild(phoneValue, play)
            return if (phone == KITKAT) CHOCOLATE else phone
        }

        /** What a new install, an unknown value and a missing value all resolve to. */
        val DEFAULT = GRADIENT

        /**
         * Unknown or missing values use the Play build's branded default. That also keeps an older
         * build safe when a newer phone syncs a style it has never heard of: it shows the default
         * rather than nothing.
         */
        fun fromPreference(value: String?): AppIconStyle =
                forBuild(value, play = true)
    }
}
