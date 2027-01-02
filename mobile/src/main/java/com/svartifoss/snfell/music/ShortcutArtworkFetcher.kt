package com.svartifoss.snfell.music

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.preference.PreferenceManager
import com.svartifoss.snfell.common.BitmapBorderTrim
import timber.log.Timber
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.GlobalScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Fetches a thumbnail for a saved streaming shortcut from the service's public **oEmbed** endpoint
 * (the same open metadata Spotify/YouTube/SoundCloud expose for link previews) and caches it via
 * [ShortcutArtworkStore], so each thumbnail is downloaded at most once.
 *
 * This is the only feature that touches the network besides the update check, so it is strictly
 * **opt-in**: nothing here runs unless [isEnabled] (Settings toggle) is on. No account, API key or
 * personal data is involved - only the already-public share link is sent to the service's oEmbed
 * endpoint.
 *
 * The same oEmbed answer carries the item's title, which is what fills in a shortcut's name when
 * a link is added to the watch menu ([lookupInfo]); a YouTube Music link has no name of its own.
 */
object ShortcutArtworkFetcher {
    const val ENABLED_KEY = "streaming_shortcut_artwork"

    private const val CONNECT_TIMEOUT_MS = 12_000
    private const val READ_TIMEOUT_MS = 12_000
    // Large enough to fill a full-width quick-panel pill on current Wear OS screens without
    // visible upscaling blur - shrinkPreservingRatio only ever shrinks a cached thumbnail, never
    // enlarges it, so this is the hard ceiling on cover quality regardless of how it is displayed.
    // Referenced by ActionListTransmitter to clamp the size it sends for the cover-pill treatment.
    const val MAX_THUMBNAIL_PX = 480
    private const val LARGE_COVER_PX = 1080
    private const val LARGE_DECODED_SIDE = 1920

    fun isEnabled(context: Context): Boolean =
            PreferenceManager.getDefaultSharedPreferences(context)
                    .getBoolean(ENABLED_KEY, false)

    /**
     * Ensures a thumbnail is cached for [link] when the feature is on and one isn't already stored
     * - unless [force] is set, which re-downloads and overwrites it regardless (used to pick up a
     * changed remote cover, or a higher [MAX_THUMBNAIL_PX] than what was cached previously).
     * Returns true when a thumbnail was (re)fetched (so callers can re-sync). Safe to call from a
     * background thread; never throws.
     */
    fun ensureCached(context: Context, link: String, force: Boolean = false): Boolean {
        if (!isEnabled(context)) return false
        // A liked-songs collection has no oEmbed record (it is not a public item), but two
        // services publish its artwork - fetched once per collection, whichever spelling of it
        // was saved.
        StreamingCollection.forLink(link)?.let { return ensureCollectionCached(context, it, force) }
        if (!force && ShortcutArtworkStore.has(context, link)) return false
        val bytes = fetchThumbnailPng(context, link) ?: return false
        ShortcutArtworkStore.put(context, link, bytes)
        return true
    }

    /** Fetches thumbnails for any uncached shortcuts, or every shortcut when [force] is set.
     *  Returns true if at least one was added/refreshed. */
    fun ensureCachedAll(context: Context, shortcuts: List<PlaylistShortcut>, force: Boolean = false): Boolean {
        if (!isEnabled(context)) return false
        var changed = false
        for (shortcut in shortcuts) {
            if (ensureCached(context, shortcut.link, force)) changed = true
        }
        return changed
    }

    /**
     * Fetches [collection]'s official artwork ([StreamingCollection.officialArtworkUrl]) into the
     * store under its [StreamingCollection.storeKey], under the same switch and the same rules as
     * a playlist cover. True when new bytes were stored. Blocking; never throws.
     *
     * The address is the service's own public image, not an API: if it ever moves, the request
     * fails and the drawn cover simply stays.
     */
    fun ensureCollectionCached(
            context: Context,
            collection: StreamingCollection,
            force: Boolean = false
    ): Boolean {
        val url = collection.officialArtworkUrl ?: return false
        if (!isEnabled(context)) return false
        if (!force && ShortcutArtworkStore.has(context, collection.storeKey)) return false
        val png = downloadBytes(url)?.let(::reencodeThumbnail) ?: return false
        ShortcutArtworkStore.put(context, collection.storeKey, png)
        return true
    }

    /** Collections already tried in this process, so a failed download is not retried on every
     *  config push - the next process start tries again. */
    private val collectionsTried = mutableSetOf<StreamingCollection>()

    /**
     * Fetches, in the background, the official artwork of whichever of [collections] lacks it, then
     * runs [onFetched] on the main thread if anything arrived - so a config that was just sent with
     * the drawn cover can be sent again with the real one. Each collection is tried at most once per
     * process. Does nothing with the switch off.
     */
    fun fetchMissingCollections(
            context: Context,
            collections: Collection<StreamingCollection>,
            onFetched: () -> Unit
    ) {
        if (!isEnabled(context)) return
        val appContext = context.applicationContext
        val pending = synchronized(collectionsTried) {
            collections.filter { collection ->
                collection.officialArtworkUrl != null &&
                        !ShortcutArtworkStore.has(appContext, collection.storeKey) &&
                        collectionsTried.add(collection)
            }
        }
        if (pending.isEmpty()) return
        GlobalScope.launch(Dispatchers.IO) {
            var changed = false
            for (collection in pending) {
                if (ensureCollectionCached(appContext, collection)) changed = true
            }
            if (changed) {
                withContext(Dispatchers.Main) { onFetched() }
            }
        }
    }

    private fun fetchThumbnailPng(context: Context, link: String): ByteArray? {
        val thumbnailUrl = resolveThumbnailUrl(link) ?: return null
        val raw = downloadBytes(thumbnailUrl) ?: return null
        return reencodeThumbnail(raw)
    }

    // Keep one full-resolution cover or up to three smaller ones for repeat opens.
    private const val COVER_CACHE_BYTES = 5 * 1024 * 1024
    private val largeCovers = object : android.util.LruCache<String, Bitmap>(COVER_CACHE_BYTES) {
        override fun sizeOf(key: String, value: Bitmap) =
                value.allocationByteCount.coerceAtLeast(COVER_CACHE_BYTES / 3)
    }

    /**
     * [link]'s cover in the largest size its service publishes, for a screen that shows it across
     * the phone. Kept in memory only. Null with the switch off, or when nothing arrived. Blocking.
     */
    fun largeCover(context: Context, link: String): Bitmap? {
        if (!isEnabled(context)) return null
        largeCovers.get(link)?.let { return it }
        val published = resolveThumbnailUrl(link) ?: return null
        for (url in LargeCoverUrl.candidates(published)) {
            val cover = downloadBytes(url)?.let { squareCover(it, LARGE_COVER_PX, LARGE_DECODED_SIDE) }
                    ?: continue
            largeCovers.put(link, cover)
            return cover
        }
        return null
    }

    /** Reads the service's oEmbed JSON and returns its `thumbnail_url`, or null when unsupported. */
    private fun resolveThumbnailUrl(link: String): String? = lookupInfo(link)?.thumbnailUrl

    /** Whether the link's service publishes an oEmbed record at all, i.e. whether [lookupInfo]
     *  can ever answer. Apple Music, Amazon Music and Tidal cannot, and neither can a bare link. */
    fun supportsLookup(link: String): Boolean = oembedEndpoint(link) != null

    /**
     * The name and cover URL the service publishes for [link], from one request to its oEmbed
     * endpoint - the same request, to the same host, that fetching a thumbnail already makes, so
     * reading the title adds nothing to what leaves the phone. Blocking; never throws.
     *
     * Deliberately **not** gated on [isEnabled]: the switch decides whether covers are fetched
     * unprompted, whereas this is also what the "Get name" button in the add-to-menu sheet calls,
     * and a person tapping that has asked for exactly this one request. The caller is the gate.
     */
    fun lookupInfo(link: String): OembedInfo? {
        val oembed = oembedEndpoint(link) ?: return null
        val json = downloadText(oembed) ?: return null
        return OembedParser.parse(json)
    }

    /**
     * Public details for one share link. oEmbed is preferred because it is an explicit preview
     * contract; an Open Graph/JSON-LD read of the public page fills gaps for services without
     * oEmbed, or where its answer has no creator/description. No login, cookies or private player
     * endpoint is used. Blocking; callers must use an IO dispatcher.
     */
    fun lookupPublicMetadata(link: String): PublicLinkMetadata? {
        val preview = lookupInfo(link)?.toPublicMetadata()
        val needsPage = preview == null || !preview.hasDetails
        if (!needsPage) return preview
        val page = publicPageUrl(link) ?: return preview
        return PublicLinkMetadataParser.parse(downloadText(page).orEmpty())?.mergeFallback(preview)
                ?: preview
    }

    private fun oembedEndpoint(link: String): String? {
        val service = StreamingShortcutLinks.detect(link)
        val source = when (service) {
            StreamingService.SPOTIFY ->
                "https://open.spotify.com/oembed?url=" + encode(StreamingShortcutLinks.forBrowser(link))
            StreamingService.YOUTUBE_MUSIC ->
                "https://www.youtube.com/oembed?format=json&url=" + encode(youtubeWatchUrl(link))
            StreamingService.SOUNDCLOUD ->
                "https://soundcloud.com/oembed?format=json&url=" + encode(StreamingShortcutLinks.forBrowser(link))
            StreamingService.DEEZER ->
                "https://api.deezer.com/oembed?output=json&url=" + encode(StreamingShortcutLinks.forBrowser(link))
            // Apple Music, Amazon Music and Tidal have no public oEmbed; fall back to the app icon.
            else -> null
        }
        return source
    }

    /** A web page is only fetched for a recognised streaming provider and a regular public web
     * share link, never an arbitrary generic URL or app URI. Besides being more honest about the
     * feature's scope, that prevents a pasted `http://` address from turning metadata lookup into
     * a probe of a local/network service. */
    private fun publicPageUrl(link: String): String? {
        if (StreamingShortcutLinks.detect(link) == StreamingService.GENERIC) return null
        return StreamingShortcutLinks.forBrowser(link)
                .takeIf { it.startsWith("https://", ignoreCase = true) ||
                        it.startsWith("http://", ignoreCase = true) }
    }

    /** YouTube's oEmbed only accepts youtube.com/watch URLs, so normalise the music.youtube link. */
    private fun youtubeWatchUrl(link: String): String {
        val playback = StreamingShortcutLinks.forPlayback(link) // music.youtube.com/watch?...
        return playback.replace("music.youtube.com", "www.youtube.com")
    }

    private fun encode(value: String): String = URLEncoder.encode(value, "UTF-8")

    private fun downloadText(url: String): String? = openConnection(url) { connection ->
        connection.inputStream.use {
            ShortcutImageLimits.read(it, ShortcutImageLimits.MAX_METADATA_BYTES).toString(Charsets.UTF_8)
        }
    }

    private fun downloadBytes(url: String): ByteArray? = openConnection(url) { connection ->
        connection.inputStream.use { ShortcutImageLimits.read(it, ShortcutImageLimits.MAX_IMAGE_BYTES) }
    }

    private fun <T> openConnection(url: String, block: (HttpURLConnection) -> T): T? {
        return try {
            val connection = URL(url).openConnection() as HttpURLConnection
            try {
                connection.connectTimeout = CONNECT_TIMEOUT_MS
                connection.readTimeout = READ_TIMEOUT_MS
                connection.instanceFollowRedirects = true
                connection.setRequestProperty("User-Agent", "Svartifoss-shortcut-artwork")
                if (connection.responseCode != HttpURLConnection.HTTP_OK) return null
                block(connection)
            } finally {
                connection.disconnect()
            }
        } catch (e: Exception) {
            Timber.w(e, "Shortcut artwork request failed")
            null
        }
    }

    /**
     * Decodes, **center-crops to a square** and bounds the size, then re-encodes as PNG. Cropping
     * to a square here means a rectangular cover (e.g. a 16:9 YouTube thumbnail) fills a round or
     * square slot with no letterbox bars, and the circular clip applied when it is displayed has a
     * square source to work from.
     */
    private fun reencodeThumbnail(raw: ByteArray): ByteArray? {
        val square = squareCover(raw, MAX_THUMBNAIL_PX) ?: return null
        try {
            return ByteArrayOutputStream().use { stream ->
                square.compress(Bitmap.CompressFormat.PNG, 100, stream)
                stream.toByteArray()
            }
        } finally {
            square.recycle()
        }
    }

    /** The picture in [raw] without its bars, cut to a square of at most [maxPx]. */
    private fun squareCover(raw: ByteArray, maxPx: Int, maxDecodedSide: Int? = null): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(raw, 0, raw.size, bounds)
        val sample = (if (maxDecodedSide == null) ShortcutImageLimits.sampleSize(bounds.outWidth, bounds.outHeight)
                else ShortcutImageLimits.sampleSize(bounds.outWidth, bounds.outHeight, maxDecodedSide)) ?: return null
        val decoded = BitmapFactory.decodeByteArray(raw, 0, raw.size,
                BitmapFactory.Options().apply { inSampleSize = sample }) ?: return null
        // All these bitmaps are private to this conversion. Some operations return their input,
        // so recycle distinct instances only, including on a failed conversion - all but the result.
        val owned = java.util.Collections.newSetFromMap(java.util.IdentityHashMap<Bitmap, Boolean>())
        owned.add(decoded)
        try {
            // Trim solid letterbox/pillarbox borders first. YouTube Music "art track" thumbnails wrap
            // the real square cover in bars (black, or a flat album colour); without this the square
            // crop keeps those bars and the cover ends up as a small square inside the circle.
            val trimmed = BitmapBorderTrim.trim(decoded).also { owned.add(it) }
            val side = minOf(trimmed.width, trimmed.height)
            if (side <= 0) return null
            val left = (trimmed.width - side) / 2
            val top = (trimmed.height - side) / 2
            val square = Bitmap.createBitmap(trimmed, left, top, side, side).also { owned.add(it) }
            val scaled = if (side > maxPx) {
                Bitmap.createScaledBitmap(square, maxPx, maxPx, true)
            } else {
                square
            }
            owned.add(scaled)
            owned.remove(scaled)
            return scaled
        } finally {
            owned.forEach { it.recycle() }
        }
    }

}
