package com.svartifoss.snfell.view.watchface.home

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import android.view.Choreographer
import android.view.View
import androidx.recyclerview.widget.RecyclerView
import com.svartifoss.snfell.view.watchface.PreviewButtonIcons
import com.svartifoss.snfell.view.watchface.PreviewElement
import com.svartifoss.snfell.view.watchface.WatchPreviewView
import com.svartifoss.snfell.view.watchface.theme.WatchThemeProfile
import timber.log.Timber
import kotlin.math.roundToInt

/**
 * Draws watch themes, and single choices within the active theme, as pictures - with the same code
 * that draws the Watch tab's preview.
 *
 * One [WatchPreviewView] that is never attached to a window, measured once and drawn into bitmaps:
 * the arrangement `SubmitCommunityThemeActivity.renderModerationPreview` already uses. A single
 * renderer rather than one live preview per tile, because each preview extracts the cover's
 * palette and blurs it for itself; here that is done once and every picture shares it, and a strip
 * or a grid then scrolls as plain images.
 *
 * Two kinds of picture:
 *
 *  - a **look** ([request]): a whole theme from a profile, on the cover that is playing or on the
 *    sample song chosen for every preview, so that all of them are compared on one cover. Kept in an in-memory cache, since the theme strip shows the same ones for as
 *    long as the tab is open;
 *  - a **choice** ([requestChoice]): the active theme with one value changed, on the screen that
 *    value belongs to - the candidate mechanism the editors already use to paint a picked value on
 *    the docked preview before it is stored, so a picture and the result of picking it come from
 *    the same code. Handed to the caller only; a picker keeps its pictures while it is open.
 *
 * A View has to draw on the main thread. Start at most one picture after each frame, and
 * pause while scrolling. Nothing is written to disk or
 * uploaded, and the moderation upload path is not involved.
 *
 * The renderer runs in the preview's moderation mode, which fixes the clock and the animation
 * phase. A cached picture showing the time it was drawn would disagree with the clock beside it a
 * minute later, and a title caught mid-scroll would look broken rather than animated.
 */
internal class WatchLookThumbnailer(
        context: Context,
        sizeDp: Float = THUMBNAIL_DP,
        cacheBytes: Int = CACHE_BYTES
) {

    /** Answers one [request] once its picture exists. */
    fun interface Listener {
        fun onThumbnail(key: String, thumbnail: Bitmap)
    }

    private class Job(
            val draw: () -> Bitmap?,
            val onDrawn: (Bitmap) -> Unit,
            val owner: Any? = null
    )

    /** One size for every consumer; an ImageView scales it down, so the renderer is laid out once. */
    val sizePx: Int = (sizeDp * context.resources.displayMetrics.density).roundToInt()

    private val renderer = WatchPreviewView(context).apply {
        setModerationPreviewMode(true)
        val spec = View.MeasureSpec.makeMeasureSpec(sizePx, View.MeasureSpec.EXACTLY)
        measure(spec, spec)
        layout(0, 0, sizePx, sizePx)
    }

    // Stale pictures stay visible until replaced and count against the same byte budget.
    private val stale = HashSet<String>()
    private val cache = object : LruCache<String, Bitmap>(cacheBytes) {
        override fun sizeOf(key: String, value: Bitmap) = value.allocationByteCount
        override fun entryRemoved(evicted: Boolean, key: String, oldValue: Bitmap, newValue: Bitmap?) {
            stale.remove(key)
        }
    }

    private val handler = Handler(Looper.getMainLooper())
    private val pending = LinkedHashMap<String, Job>()
    private val frames = Choreographer.getInstance()
    private val afterFrame = Choreographer.FrameCallback { handler.post(::drawNext) }
    private var draining = false
    private var released = false

    /** True while a list of these pictures is moving under a finger or a fling - see [hold]. */
    private var held = false
    private var scrolling = false
    private var paused = false
    private val scrollListener = object : RecyclerView.OnScrollListener() {
        override fun onScrollStateChanged(recyclerView: RecyclerView, newState: Int) {
            scrolling = newState != RecyclerView.SCROLL_STATE_IDLE
            if (!scrolling) scheduleNext()
        }
    }

    fun trackScroll(list: RecyclerView) {
        list.addOnScrollListener(scrollListener)
        scrollListener.onScrollStateChanged(list, list.scrollState)
    }

    fun stopTracking(list: RecyclerView) {
        list.removeOnScrollListener(scrollListener)
        scrolling = false
    }

    fun pause(paused: Boolean) {
        this.paused = paused
        if (!paused) scheduleNext()
    }

    /** True once a look has put a theme on [renderer], which a choice must take off again. */
    private var lookApplied = false

    /** Whoever shows the looks; told about each one as it is drawn. */
    var listener: Listener? = null

    /** What is playing now, whose cover every picture is drawn on. */
    private var artwork: Bitmap? = null

    private var deviceRound: Boolean? = null
    private var deviceWidthPx = 0
    private var deviceHeightPx = 0
    private var deviceDensity = 1f

    /** The picture to show for [key]: the current one, or the out-of-date one until it is replaced. */
    fun picture(key: String): Bitmap? = cache.get(key)

    /** Whether [key]'s picture is up to date; if not, [request] it. */
    fun isFresh(key: String): Boolean = key !in stale && cache.get(key) != null

    /**
     * Queues at most one picture per [key], owned by the most recently bound row.
     * [profile] is read only when its turn comes, so the theme is drawn as it is then, not as it
     * was when it was asked for.
     */
    fun request(key: String, owner: Any? = null, profile: () -> WatchThemeProfile?) {
        if (released || isFresh(key)) return
        pending[key] = Job(
                owner = owner,
                draw = { profile()?.let(::renderLook) },
                onDrawn = { picture ->
                    stale.remove(key)
                    cache.put(key, picture)
                    listener?.onThumbnail(key, picture)
                })
        scheduleNext()
    }

    /**
     * Queues a picture of the active theme with [key] set to [value], for a picker. [companions]
     * are the other values picking it would write, drawn with it. [onDrawn] gets the picture;
     * nothing is cached here, so a picker that closes takes its pictures with it.
     */
    fun requestChoice(
            key: String,
            value: String,
            companions: Map<String, Any?> = emptyMap(),
            onDrawn: (Bitmap) -> Unit
    ) {
        if (released) return
        val jobKey = choiceKey(key, value)
        if (jobKey in pending) return
        pending[jobKey] = Job(draw = { renderChoice(key, value, companions) }, onDrawn = onDrawn)
        scheduleNext()
    }

    /**
     * As [requestChoice], but drawing only [element] - a mini button, a queue row, the ring -
     * [widthPx] wide, for a picker's cell. Where the face has nothing of that kind to show alone,
     * the whole watch is drawn instead.
     */
    fun requestElement(
            key: String,
            value: String,
            companions: Map<String, Any?> = emptyMap(),
            element: PreviewElement,
            widthPx: Int,
            owner: Any,
            onDrawn: (Bitmap) -> Unit
    ) {
        if (released) return
        val jobKey = choiceKey(key, value)
        pending[jobKey] = Job(
                owner = owner,
                draw = { renderElement(key, value, companions, element, widthPx) },
                onDrawn = onDrawn)
        scheduleNext()
    }

    /**
     * How tall [element]'s picture is for its width, so a picker can leave the room before the
     * picture exists. 1 where the cell shows the whole watch.
     */
    fun elementAspect(
            key: String,
            value: String,
            companions: Map<String, Any?>,
            element: PreviewElement
    ): Float {
        if (released) return 1f
        return try {
            showCandidate(key, value, companions)
            renderer.elementBox(element)?.let { it.height / it.width } ?: 1f
        } catch (error: RuntimeException) {
            Timber.w(error, "Could not measure a watch theme picture")
            1f
        }
    }

    /**
     * Holds the queue while a list of pictures is moving, and lets it go when the list rests.
     *
     * A picture is drawn on the main thread and takes longer than a frame, so drawing while a grid
     * is flung cost a frame per picture: measured on a Pixel 3 over the 71 album art styles, one
     * frame in eight missed its deadline. Cells that scroll past are cancelled anyway, so what is
     * drawn once the list rests is only what is on screen.
     */
    fun hold(holding: Boolean) {
        if (held == holding) return
        held = holding
        if (!holding) scheduleNext()
    }

    /** A row recycled during a fling no longer needs a picture. */
    fun cancelLook(key: String, owner: Any) {
        // RecyclerView may have rebound a replacement holder before recycling the old one.
        if (pending[key]?.owner === owner) pending.remove(key)
    }

    /** Forgets a queued choice that scrolled away before its turn came. */
    fun cancelChoice(key: String, value: String, owner: Any) {
        cancelLook(choiceKey(key, value), owner)
    }

    /** Forgets every queued choice; the picker that asked for them has closed. */
    fun cancelChoices() {
        pending.keys.removeAll { it.startsWith(CHOICE_PREFIX) }
    }

    /** Marks [key]'s picture out of date; it stays on screen until the next [request] replaces it. */
    fun invalidate(key: String) {
        if (cache.get(key) != null) stale.add(key)
    }

    fun invalidateAll() {
        stale.addAll(cache.snapshot().keys)
    }

    /**
     * The sample song chosen for the previews is another one. Returns whether pictures went out of
     * date, which they do where nothing playing covers the sample. The renderer finds the song by
     * itself the next time it draws.
     */
    fun sampleChanged(): Boolean {
        if (artwork != null) return false
        invalidateAll()
        return true
    }

    /**
     * The cover now playing, or null for the chosen sample song. A different picture makes every
     * look stale, because each one shows that theme on this cover.
     */
    fun setArtwork(art: Bitmap?): Boolean {
        if (art === artwork) return false
        artwork = art
        renderer.setNowPlaying(art, null, null)
        invalidateAll()
        return true
    }

    private var buttonIcons: PreviewButtonIcons? = null
    private var sourceGlyph: Bitmap? = null
    private var sourceGlyphTintable = true

    /**
     * The user's own mini buttons (and quadrant and quick-panel icons), from the same action config
     * the docked preview reads. Without them every picture showed a watch with no mini buttons -
     * a layout grid in which the text sat lower than it will on the wrist, and a mini-button
     * picker that could only draw sample icons. Returns whether the pictures went out of date.
     */
    fun setButtonIcons(icons: PreviewButtonIcons): Boolean {
        if (icons == buttonIcons) return false
        buttonIcons = icons
        renderer.setButtonIcons(icons)
        invalidateAll()
        return true
    }

    /** The playing app's mark, as the docked preview has it. Returns whether pictures went stale. */
    fun setSourceGlyph(glyph: Bitmap?, tintable: Boolean): Boolean {
        // Compared by content: the Watch tab converts the app's drawable afresh on every media
        // change, and redrawing every picture for the same mark would cost a frame per tile.
        val same = glyph === sourceGlyph ||
                (glyph != null && sourceGlyph?.let { glyph.sameAs(it) } == true)
        if (same && tintable == sourceGlyphTintable) return false
        sourceGlyph = glyph
        sourceGlyphTintable = tintable
        renderer.setSourceGlyph(glyph, tintable)
        invalidateAll()
        return true
    }

    /** The connected watch's shape, so a square watch is not shown its themes on a round one. */
    fun setDeviceProfile(round: Boolean?, widthPx: Int, heightPx: Int, density: Float): Boolean {
        if (round == deviceRound && widthPx == deviceWidthPx && heightPx == deviceHeightPx &&
                density == deviceDensity) {
            return false
        }
        deviceRound = round
        deviceWidthPx = widthPx
        deviceHeightPx = heightPx
        deviceDensity = density
        renderer.setDeviceProfile(round, widthPx, heightPx, density)
        invalidateAll()
        return true
    }

    /** Another renderer, for pictures of [sizeDp] of the same song on the same watch. */
    fun another(context: Context, sizeDp: Float): WatchLookThumbnailer =
            WatchLookThumbnailer(context, sizeDp).also { other ->
                other.setArtwork(artwork)
                buttonIcons?.let(other::setButtonIcons)
                other.setSourceGlyph(sourceGlyph, sourceGlyphTintable)
                other.setDeviceProfile(deviceRound, deviceWidthPx, deviceHeightPx, deviceDensity)
            }

    /**
     * Keeps the pictures used last, which are about the ones on screen, and forgets the others.
     * They are drawn again when they are next seen.
     */
    fun trim() {
        cache.trimToSize(BACKGROUND_BYTES)
        artwork = null
        renderer.releaseArtwork()
        invalidateAll()
    }

    /** Stops drawing and forgets every picture; the owner is going away. */
    fun release() {
        released = true
        frames.removeFrameCallback(afterFrame)
        handler.removeCallbacksAndMessages(null)
        pending.clear()
        cache.evictAll()
        stale.clear()
        listener = null
    }

    private fun scheduleNext() {
        if (released || draining || held || scrolling || paused || pending.isEmpty()) return
        draining = true
        frames.postFrameCallback(afterFrame)
    }

    private fun drawNext() {
        draining = false
        if (released || held || scrolling || paused) return
        val next = pending.entries.firstOrNull() ?: return
        pending.remove(next.key)
        next.value.draw()?.let(next.value.onDrawn)
        scheduleNext()
    }

    private fun renderLook(profile: WatchThemeProfile): Bitmap? = drawSafely {
        lookApplied = true
        renderer.setThemeProfile(profile, useLocalArtwork = true)
        drawWatch()
    }

    private fun renderChoice(
            key: String,
            value: String,
            companions: Map<String, Any?>
    ): Bitmap? = drawSafely {
        showCandidate(key, value, companions)
        drawWatch()
    }

    private fun renderElement(
            key: String,
            value: String,
            companions: Map<String, Any?>,
            element: PreviewElement,
            widthPx: Int
    ): Bitmap? = drawSafely {
        showCandidate(key, value, companions)
        val box = renderer.elementBox(element)
        if (box == null) {
            drawWatch()
        } else {
            val heightPx = (widthPx * box.height / box.width).roundToInt().coerceAtLeast(1)
            Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888).also { bitmap ->
                renderer.drawElement(Canvas(bitmap), element, widthPx, heightPx)
            }
        }
    }

    /**
     * The active theme read from the live preferences, with [value] as the candidate for [key] -
     * which also moves the picture to the screen that key belongs to. Built-in or saved, the active
     * theme is what the picker is editing, and a layout choice keeps that theme's values on the new
     * layout, exactly as picking it does.
     *
     * The candidate stays on the renderer until the next picture: every picture, a choice or a
     * look, sets its own, and reading the preferences once more to clear it cost as much as
     * setting it.
     */
    private fun showCandidate(key: String, value: String, companions: Map<String, Any?>) {
        if (lookApplied) {
            renderer.clearThemeProfile()
            lookApplied = false
        }
        renderer.showPreference(key, value, companions)
    }

    private fun drawWatch(): Bitmap =
            Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).also { bitmap ->
                renderer.draw(Canvas(bitmap))
            }

    private fun drawSafely(draw: () -> Bitmap): Bitmap? = try {
        draw()
    } catch (error: RuntimeException) {
        // A look the preview cannot draw keeps an empty tile rather than taking the tab down.
        Timber.w(error, "Could not draw a watch theme picture")
        null
    } catch (error: OutOfMemoryError) {
        Timber.w(error, "No memory left for a watch theme picture")
        cache.evictAll()
        stale.clear()
        null
    }

    private fun choiceKey(key: String, value: String) = "$CHOICE_PREFIX$key=$value"

    private companion object {
        /** A look is shown at 78dp on Home; a picker's grid cell needs a little more. */
        const val THUMBNAIL_DP = 112f

        /** Keep the visible rows and a few screens on either side, at most 8 MiB total. */
        const val CACHE_BYTES = 8 * 1024 * 1024
        const val BACKGROUND_BYTES = 2 * 1024 * 1024

        const val CHOICE_PREFIX = "choice:"
    }
}
