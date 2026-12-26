package com.svartifoss.snfell.common

/**
 * One launcher icon on one device. Every colour style has two looks, the phone's and the watch's,
 * and either device can wear either: [other] is the look made for the other device. The two KitKat
 * badges are each a style of their own and have a single look.
 */
data class LauncherIcon(val style: AppIconStyle, val other: Boolean = false) {
    val preferenceValue: String get() = style.preferenceValue + if (other) OTHER_SUFFIX else ""

    fun aliasForBuild(play: Boolean): String = style.aliasForBuild(play) + if (other) "Other" else ""

    companion object {
        private const val OTHER_SUFFIX = "_other"

        fun hasOtherLook(style: AppIconStyle) =
                style != AppIconStyle.KITKAT && style != AppIconStyle.CHOCOLATE

        fun available(play: Boolean): List<LauncherIcon> = AppIconStyle.available(play).flatMap {
            if (hasOtherLook(it)) listOf(LauncherIcon(it), LauncherIcon(it, true)) else listOf(LauncherIcon(it))
        }

        fun forBuild(value: String?, play: Boolean): LauncherIcon {
            val base = value?.removeSuffix(OTHER_SUFFIX)
            val style = AppIconStyle.forBuild(base, play)
            val other = base != value && base == style.preferenceValue && hasOtherLook(style)
            return LauncherIcon(style, other)
        }

        /**
         * The watch's own choice. Without one it follows the phone's style in the watch's look, as
         * it did when there was a single setting: `kitkat` then meant the chocolate badge there.
         */
        fun forWatch(watchValue: String?, phoneValue: String?, play: Boolean): LauncherIcon {
            if (!watchValue.isNullOrEmpty()) return forBuild(watchValue, play)
            val phone = forBuild(phoneValue, play).style
            return LauncherIcon(if (phone == AppIconStyle.KITKAT) AppIconStyle.CHOCOLATE else phone)
        }
    }
}
