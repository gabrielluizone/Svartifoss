package com.svartifoss.snfell.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.Shader
import android.graphics.drawable.Drawable
import androidx.appcompat.content.res.AppCompatResources
import androidx.core.graphics.ColorUtils
import androidx.core.graphics.drawable.toBitmap
import androidx.palette.graphics.Palette
import com.svartifoss.snfell.R
import kotlin.math.roundToInt
import com.svartifoss.snfell.common.R as commonR

/**
 * Draws the covers a streaming destination gets when no picture of it was fetched.
 *
 * Two kinds. A [StreamingCollection] gets its own design, a gradient with a white glyph the way the
 * services draw a liked-songs collection (a heart for Spotify's Liked Songs). Any other link gets
 * its service's mark in the service's colour on near black, with a faint glow of it, so a playlist
 * whose cover was never looked up still says which player it opens in.
 *
 * The collection glyphs are Material Symbols (see `icons/`). The service marks are the vectors in
 * `common` the watch draws beside "Open on phone", so they stay sharp at any size; a service
 * without one is shown with the player's notification glyph or launcher icon. The one cover that
 * is a picture and not a drawing - YouTube Music's Liked Music, which the owner chose - is bundled
 * and resolved by [ShortcutCovers] before this is asked. Covers of [SIZE_PX] are cached in memory
 * - they cost a few milliseconds to draw, but list rows ask for them on every bind.
 */
object ShortcutCoverArt {

    /** Enough for the shortcut screen's cover on any watch, and small enough for a list row's PNG. */
    const val SIZE_PX = 256

    /** For the cover across a phone's width, where [SIZE_PX] looks soft. */
    const val LARGE_PX = 1024

    /** Near black, so a round cover still reads on a black page. */
    private const val BACKGROUND = 0xFF131314.toInt()

    /** A fifth of the service's colour in the middle, gone by the edge of the circle. */
    private const val GLOW_ALPHA = 51
    private const val GLOW_RADIUS = 250f / 512f

    private const val MARK_FRACTION = 240f / 512f

    /** The share of a collection's cover its white glyph spans. */
    private const val GLYPH_FRACTION = .44f

    /**
     * A player's notification glyph arrives with a margin of its own inside its square (see
     * `MediaNotificationActions`), so it is given more of the cover to come out the same size.
     */
    private const val APP_GLYPH_FRACTION = .56f

    /** A launcher icon carries its own background shape, so it stands a little larger. */
    private const val LAUNCHER_ICON_FRACTION = .5f

    private val cache = object : android.util.LruCache<String, Bitmap>(12) {}

    fun collection(context: Context, collection: StreamingCollection, side: Int = SIZE_PX): Bitmap =
            cached("collection:" + collection.name, side) {
                val glyph = AppCompatResources.getDrawable(context, glyphFor(collection))!!
                val fraction =
                        if (collection == StreamingCollection.SPOTIFY_LIKED) .40f else GLYPH_FRACTION
                val size = side.toFloat()
                val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
                val canvas = Canvas(bitmap)
                val gradient = collection.cover
                val (endX, endY) = when (gradient.direction) {
                    CoverGradient.Direction.VERTICAL -> 0f to size
                    CoverGradient.Direction.DIAGONAL -> size to size
                }
                canvas.drawRect(0f, 0f, size, size, Paint().apply {
                    shader = LinearGradient(0f, 0f, endX, endY, gradient.start, gradient.end,
                            Shader.TileMode.CLAMP)
                })
                drawMark(canvas, side, glyph, Color.WHITE, fraction)
                bitmap
            }

    /** The vector mark drawn for [service], or null when it has none. */
    fun ownMark(service: StreamingService): Int? = when (service) {
        StreamingService.YOUTUBE_MUSIC -> commonR.drawable.service_mark_youtube_music
        StreamingService.SPOTIFY -> commonR.drawable.service_mark_spotify
        StreamingService.SOUNDCLOUD -> commonR.drawable.service_mark_soundcloud
        StreamingService.DEEZER -> commonR.drawable.service_mark_deezer
        else -> null
    }

    /** [service]'s cover with its own mark ([ownMark]). */
    fun service(context: Context, service: StreamingService, markRes: Int, side: Int = SIZE_PX): Bitmap =
            cached("service:${service.name}", side) {
                val color = ServiceCoverPalette.colorFor(service)
                onBlack(side, color, AppCompatResources.getDrawable(context, markRes)!!,
                        color ?: Color.WHITE, MARK_FRACTION)
            }

    /**
     * [service]'s cover with [mark] - the player's own mark - in the middle, for a service with no
     * vector of its own. For a service the palette does not know, the colour comes from the
     * launcher icon.
     *
     * [markKey] identifies the mark for caching (a package name and which of its marks it is), so a
     * glyph learned later replaces the launcher icon instead of being masked by the cached cover.
     */
    fun player(
            service: StreamingService,
            mark: ShortcutAppMark,
            markKey: String,
            side: Int = SIZE_PX
    ): Bitmap = cached("player:${service.name}:$markKey:${mark.tintable}", side) {
        val color = ServiceCoverPalette.colorFor(service) ?: colorFromIcon(mark)
        if (mark.tintable) {
            onBlack(side, color, mark.drawable, color ?: Color.WHITE, APP_GLYPH_FRACTION)
        } else {
            onBlack(side, color, mark.drawable, null, LAUNCHER_ICON_FRACTION)
        }
    }

    /** Menu actions without a photo use the same lit background as the service covers. */
    fun action(mark: Drawable, accent: Int, tintable: Boolean): Bitmap =
            onBlack(SIZE_PX * 2, accent, mark, accent.takeIf { tintable }, GLYPH_FRACTION)

    private fun cached(key: String, side: Int, draw: () -> Bitmap): Bitmap {
        if (side != SIZE_PX) return draw()
        return cache.get(key) ?: draw().also { cache.put(key, it) }
    }

    private fun glyphFor(collection: StreamingCollection): Int = when (collection) {
        StreamingCollection.YOUTUBE_MUSIC_LIKED -> R.drawable.cover_glyph_thumb_up
        StreamingCollection.SPOTIFY_LIKED,
        StreamingCollection.SOUNDCLOUD_LIKES -> R.drawable.cover_glyph_favorite
        StreamingCollection.DEEZER_FLOW -> R.drawable.cover_glyph_graphic_eq
    }

    private fun onBlack(side: Int, glow: Int?, mark: Drawable, tint: Int?, fraction: Float): Bitmap {
        val bitmap = Bitmap.createBitmap(side, side, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(BACKGROUND)
        if (glow != null) {
            val centre = side / 2f
            val radius = side * GLOW_RADIUS
            canvas.drawCircle(centre, centre, radius, Paint(Paint.ANTI_ALIAS_FLAG).apply {
                shader = RadialGradient(centre, centre, radius,
                        ColorUtils.setAlphaComponent(glow, GLOW_ALPHA),
                        ColorUtils.setAlphaComponent(glow, 0), Shader.TileMode.CLAMP)
            })
        }
        drawMark(canvas, side, mark, tint, fraction)
        return bitmap
    }

    private fun drawMark(canvas: Canvas, side: Int, mark: Drawable, tint: Int?, fraction: Float) {
        // Rasterised at its final size first rather than drawn through setBounds, so a vector and
        // a cached glyph PNG go through one path, and a mutable copy can be tinted without
        // touching the drawable a list row is also showing.
        val markSide = (side * fraction).roundToInt().coerceAtLeast(1)
        val markBitmap = mark.toBitmap(markSide, markSide, Bitmap.Config.ARGB_8888)
        val offset = (side - markSide) / 2f
        canvas.drawBitmap(markBitmap, offset, offset, Paint(Paint.FILTER_BITMAP_FLAG).apply {
            if (tint != null) colorFilter = PorterDuffColorFilter(tint, PorterDuff.Mode.SRC_IN)
        })
    }

    /**
     * The colour of an app's own launcher icon, for a link to an app the palette does not know.
     * Null for a template glyph (it is white) and for an icon with no colour worth using.
     */
    private fun colorFromIcon(mark: ShortcutAppMark): Int? {
        if (mark.tintable) return null
        val icon = mark.drawable.toBitmap(96, 96, Bitmap.Config.ARGB_8888)
        val palette = Palette.from(icon).generate()
        val swatch = palette.vibrantSwatch ?: palette.dominantSwatch ?: return null
        return swatch.rgb.takeIf { swatch.hsl[1] >= .15f }
    }
}
