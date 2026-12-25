package com.svartifoss.snfell.view.settings

import android.content.Context
import android.graphics.drawable.Drawable
import androidx.core.content.ContextCompat
import com.svartifoss.snfell.R
import com.svartifoss.snfell.common.AppIconStyle

/** Only the original and KitKat resources are packaged for GitHub. */
object AppIconPreviews {

    fun phone(context: Context, style: AppIconStyle): Drawable? = ContextCompat.getDrawable(
            context,
            when (style) {
                AppIconStyle.SOLID -> R.drawable.launcher_preview_phone_solid
                AppIconStyle.KITKAT -> R.drawable.launcher_preview_phone_kitkat
                AppIconStyle.CHOCOLATE -> R.drawable.launcher_preview_phone_chocolate
                else -> error("Unavailable GitHub icon: $style")
            })

    fun watch(context: Context, style: AppIconStyle): Drawable? = ContextCompat.getDrawable(
            context,
            when (style) {
                AppIconStyle.SOLID -> R.drawable.launcher_preview_watch_solid
                AppIconStyle.KITKAT -> R.drawable.launcher_preview_watch_kitkat
                AppIconStyle.CHOCOLATE -> R.drawable.launcher_preview_watch_chocolate
                else -> error("Unavailable GitHub icon: $style")
            })
}
