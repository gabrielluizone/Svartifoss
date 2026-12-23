package com.svartifoss.snfell.view

import android.content.res.Resources
import android.graphics.Bitmap
import android.graphics.drawable.Drawable
import android.widget.ImageView
import androidx.core.graphics.drawable.RoundedBitmapDrawableFactory
import androidx.core.graphics.drawable.toBitmap
import com.svartifoss.snfell.R

/**
 * [cover] cut to a circle, as the lists on the phone and the watch show it.
 *
 * The picture itself is round. Clipping the view to its round background is not enough: a row that
 * is being dragged is drawn from a snapshot, and a snapshot ignores that clip.
 */
fun roundCover(resources: Resources, cover: Drawable): Drawable {
    val picture = cover.toBitmap()
    val side = minOf(picture.width, picture.height)
    val square = if (picture.width == picture.height) picture else {
        Bitmap.createBitmap(picture, (picture.width - side) / 2, (picture.height - side) / 2, side, side)
    }
    return RoundedBitmapDrawableFactory.create(resources, square).apply {
        isCircular = true
        setAntiAlias(true)
    }
}

/** Fills this icon view with [cover] in a circle, undoing what a glyph needed before it. */
fun ImageView.showRoundCover(cover: Drawable) {
    clearColorFilter()
    imageTintList = null
    setBackgroundResource(R.drawable.circle_icon_bg)
    setPadding(0, 0, 0, 0)
    scaleType = ImageView.ScaleType.CENTER_CROP
    setImageDrawable(roundCover(resources, cover))
}
