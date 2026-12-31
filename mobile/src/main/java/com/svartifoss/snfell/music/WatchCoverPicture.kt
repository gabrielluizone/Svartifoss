package com.svartifoss.snfell.music

import android.graphics.Bitmap
import com.matejdro.wearutils.miscutils.BitmapUtils
import com.svartifoss.snfell.common.SampledBitmaps

/**
 * The now-playing cover as the watch holds it: sized for the watch's screen, sent as lossy WebP
 * ([WatchImageCodec]) and decoded there.
 *
 * The watch reads its album colours from that picture, so a phone surface that promises the same
 * colours has to read them from the same pixels. The Watch tab's preview used to read them from
 * the phone's own full-quality crop instead. On a cover with plenty of colour the two agree, but on
 * one that is nearly grey the choice of main colour is a near tie, and the compression alone moved
 * it: Sukkubys' *Promise* was the pale olive of its figures in the preview and the grey-green of
 * its background, brought up to mint, on the wrist.
 */
object WatchCoverPicture {

    /** What [of] was built from, so a caller can keep the result while nothing has changed. */
    data class Key(val source: Bitmap, val side: Int, val square: Boolean)

    /**
     * [source] at the size it is sent to a watch whose screen is [width] x [height]: the whole
     * cover for a square album-art style (the watch letterboxes it), a centre crop otherwise.
     * Returns [source] itself when it is already small enough.
     */
    fun sized(source: Bitmap, width: Int, height: Int, square: Boolean): Bitmap =
            if (square) {
                BitmapUtils.shrinkPreservingRatio(source, width, height)
            } else {
                BitmapUtils.resizeAndCrop(source, width, height, true)
            }

    /**
     * The picture the watch decodes for [source], for a round or square screen [side] pixels
     * across (0 when no watch has said, in which case the cover travels at its own size). Falls
     * back to the sized, uncompressed picture if the encoder refuses it. The result is a new
     * bitmap unless both steps handed [source] back.
     */
    fun of(source: Bitmap, side: Int, square: Boolean): Bitmap {
        val sized = if (side > 0) sized(source, side, side, square) else source
        val decoded = WatchImageCodec.encode(sized)?.let { bytes ->
            SampledBitmaps.decode(bytes, maxOf(sized.width, sized.height))
        } ?: return sized
        if (sized !== source) sized.recycle()
        return decoded
    }
}
