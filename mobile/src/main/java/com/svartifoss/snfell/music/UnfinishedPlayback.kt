package com.svartifoss.snfell.music

import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Bundle
import android.support.v4.media.MediaBrowserCompat
import androidx.media.MediaBrowserServiceCompat.BrowserRoot
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber

/** A player as the request for one item sees it. */
internal interface AskedPlayer {
    /** What it holds, playing or not. */
    val title: String?

    /** False only when it says so. */
    val takesSearches: Boolean

    fun observe(): PlaybackObservation
    fun play()
    fun playFromId(mediaId: String)
    fun playFromUri(uri: String)
    fun playFromSearch(query: String)
}

internal fun AskedPlayer.holds(item: UnfinishedItem): Boolean = UnfinishedItems.isTitleOf(item, title)

/** Asks with [ask] and says whether [item] then plays. Playing something else is not an answer. */
internal suspend fun AskedPlayer.plays(item: UnfinishedItem, ask: () -> Unit): Boolean {
    if (holds(item) && observe().playing) return true
    if (!awaitRequestedPlayback(read = ::observe, issue = ask)) return false
    // The title can come after the sound.
    return withTimeoutOrNull(TITLE_WAIT_MS) {
        while (!holds(item)) delay(TITLE_POLL_MS)
        true
    } ?: false
}

/** Asks for [item] by what the app itself called it. */
internal suspend fun AskedPlayer.playsByAddress(item: UnfinishedItem): Boolean =
        (item.mediaId.isNotEmpty() && plays(item) { playFromId(item.mediaId) }) ||
                (item.mediaUri.isNotEmpty() && plays(item) { playFromUri(item.mediaUri) })

/** Asks for [item] by name. The app picks what it finds closest, which counts only if it is the
 *  item itself. */
internal suspend fun AskedPlayer.playsByName(item: UnfinishedItem): Boolean = takesSearches &&
        plays(item) { playFromSearch("${item.title} ${item.artist}".trim()) }

private const val TITLE_WAIT_MS = 2_000L
private const val TITLE_POLL_MS = 200L

/**
 * Asks an app to go on with something it played before, with nothing opening on the phone.
 *
 * The app's own memory comes first, because its place is better than ours. A player that is open may
 * still hold the item, and one that was closed can name the single thing it would go on with, which
 * is how Android's own media controls bring a player back ([BrowserRoot.EXTRA_RECENT]). After that
 * the item is asked for by the id the app gave it, then looked up in the app's library under exactly
 * this title, and last by name, which is the one request YouTube Music takes from outside.
 *
 * What podcast and audiobook players make of this is in `docs/player-integration-notes.md`.
 */
internal object UnfinishedPlayback {
    /** A closed player has to start first. Longer than this and people have opened it themselves. */
    private const val TOTAL_MS = 25_000L
    private const val SESSION_WAIT_MS = 4_000L
    private const val LIBRARY_WAIT_MS = 4_000L
    private const val POLL_MS = 200L

    /** Whether there is any way to ask [item]'s app for it. */
    fun canAsk(context: Context, item: UnfinishedItem): Boolean =
            item.mediaId.isNotEmpty() || item.mediaUri.isNotEmpty() ||
                    MediaBrowserSearch.findBrowserServices(context, item.packageName).isNotEmpty()

    /** True once [item] plays. [sessions] are the open sessions of its app at that moment. */
    suspend fun start(
            context: Context,
            item: UnfinishedItem,
            sessions: () -> List<MediaController>
    ): Boolean {
        val wasPlaying = sessions().any { it.isPlaying() }
        val played = withTimeoutOrNull(TOTAL_MS) {
            try {
                ask(context, item, sessions)
            } catch (e: CancellationException) {
                throw e
            } catch (e: RuntimeException) {
                Timber.w(e, "%s broke off while it was asked for an item", item.packageName)
                false
            }
        } ?: false
        // Whatever it started instead, nobody asked for.
        if (!played && !wasPlaying) {
            sessions().firstOrNull { it.isPlaying() }?.transportControls?.pause()
        }
        return played
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private suspend fun ask(
            context: Context,
            item: UnfinishedItem,
            sessions: () -> List<MediaController>
    ): Boolean = coroutineScope {
        val open = sessions()
        open.firstOrNull { UnfinishedItems.isTitleOf(item, titleOf(it)) }?.let {
            Timber.d("An open session still holds the item")
            val player = SessionPlayer(it, sessions)
            return@coroutineScope player.plays(item, player::play)
        }

        val services = MediaBrowserSearch.findBrowserServices(context, item.packageName)
        val request = async {
            // An app without anything recent turns the first request away and takes the second.
            (if (open.isEmpty()) {
                MediaBrowserSearch.connectFirst(context, services, RECENT)
            } else null) ?: MediaBrowserSearch.connectFirst(context, services)
        }
        try {
            // The request starts a closed app, whose session can be back on the item long before
            // the library answers. Retro Music 3.5 never answers, and closes again once the
            // request is given up, so it has to be asked while the request still stands.
            if (open.isEmpty()) {
                awaitHolder(item, sessions, whileActive = request)?.let {
                    Timber.d("%s came back holding the item", item.packageName)
                    val player = SessionPlayer(it, sessions)
                    if (player.plays(item, player::play)) return@coroutineScope true
                }
            }
            request.await()?.let {
                return@coroutineScope askLibrary(context, it, item, wasClosed = open.isEmpty(), sessions)
            }
        } finally {
            if (request.isCompleted && !request.isCancelled) request.getCompleted()?.disconnect()
            else request.cancel()
        }

        // Turned away, the request still started the app, and its session listens to anybody who
        // may see it.
        val awake = open.firstOrNull()
                ?: (if (services.isEmpty()) null else awaitSession(sessions))
                ?: return@coroutineScope false
        Timber.d("%s has no library for this app, asking its session", item.packageName)
        val player = SessionPlayer(awake, sessions)
        if (player.holds(item)) player.plays(item, player::play)
        else player.playsByAddress(item) || player.playsByName(item)
    }

    private suspend fun askLibrary(
            context: Context,
            browser: MediaBrowserCompat,
            item: UnfinishedItem,
            wasClosed: Boolean,
            sessions: () -> List<MediaController>
    ): Boolean {
        val session = browser.sessionToken.token as MediaSession.Token
        val player = SessionPlayer(MediaController(context, session), sessions)
        val goesOnWithIt = wasClosed && (player.holds(item) || recentIs(browser, item))
        Timber.d("Asking the library of %s, which goes on with it: %s", item.packageName, goesOnWithIt)
        return (goesOnWithIt && player.plays(item, player::play)) ||
                player.playsByAddress(item) ||
                find(browser, item)?.let { id -> player.plays(item) { player.playFromId(id) } } == true ||
                player.playsByName(item)
    }

    /** Whether the one thing the closed player would go on with is [item]. */
    private suspend fun recentIs(browser: MediaBrowserCompat, item: UnfinishedItem): Boolean {
        val children = withTimeoutOrNull(LIBRARY_WAIT_MS) {
            MediaBrowserLibrary.childrenOf(browser, browser.root)
        }
        // An app that does not know the question answers with its whole library instead.
        val recent = children?.singleOrNull()?.takeIf { it.isPlayable } ?: return false
        return UnfinishedItems.isTitleOf(item, recent.description.title?.toString())
    }

    private suspend fun find(browser: MediaBrowserCompat, item: UnfinishedItem): String? =
            withTimeoutOrNull(LIBRARY_WAIT_MS) { MediaBrowserSearch.searchOn(browser, item.title) }
                    ?.firstOrNull {
                        it.isPlayable && UnfinishedItems.isTitleOf(item, it.description.title?.toString())
                    }?.mediaId

    /** The session of a starting app that says it holds [item], for as long as [whileActive] runs. */
    private suspend fun awaitHolder(
            item: UnfinishedItem,
            sessions: () -> List<MediaController>,
            whileActive: Job
    ): MediaController? {
        while (whileActive.isActive) {
            sessions().firstOrNull { UnfinishedItems.isTitleOf(item, titleOf(it)) }?.let { return it }
            delay(POLL_MS)
        }
        return null
    }

    /** The session of an app that is starting, once it says what it holds. */
    private suspend fun awaitSession(sessions: () -> List<MediaController>): MediaController? {
        var found: MediaController? = null
        withTimeoutOrNull(SESSION_WAIT_MS) {
            while (found?.let(::titleOf) == null) {
                delay(POLL_MS)
                found = sessions().firstOrNull()
            }
        }
        return found
    }

    private val RECENT get() = Bundle().apply { putBoolean(BrowserRoot.EXTRA_RECENT, true) }

    /** What [controller] plays, or would go on with. */
    fun titleOf(controller: MediaController): String? =
            controller.metadata?.getString(MediaMetadata.METADATA_KEY_TITLE)
                    ?.takeIf { it.isNotBlank() }
                    ?: queuedTrackOf(controller)?.title?.toString()

    /**
     * An app as one player: [asked] is the session that takes the requests, and what comes of them
     * is read from whichever of its sessions plays. Retro Music takes them on the session of its
     * library and plays on another.
     */
    private class SessionPlayer(
            private val asked: MediaController,
            private val sessions: () -> List<MediaController>
    ) : AskedPlayer {
        private val speaking: MediaController
            get() = sessions().firstOrNull {
                it.playbackState?.state == PlaybackState.STATE_PLAYING
            } ?: asked

        override val title: String? get() = titleOf(speaking)

        override val takesSearches: Boolean get() =
            MediaSessionCapabilities.advertisesPlayFromSearch(asked.playbackState?.actions)

        override fun observe(): PlaybackObservation {
            val controller = speaking
            val state = controller.playbackState
            val metadata = controller.metadata
            return PlaybackObservation(
                    active = state?.state in setOf(PlaybackState.STATE_PLAYING,
                            PlaybackState.STATE_BUFFERING, PlaybackState.STATE_CONNECTING),
                    identity = listOf(state?.activeQueueItemId?.toString(),
                            metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID),
                            metadata?.getString(MediaMetadata.METADATA_KEY_TITLE),
                            metadata?.getString(MediaMetadata.METADATA_KEY_ARTIST)),
                    positionMs = state?.position ?: -1L,
                    playing = state?.state == PlaybackState.STATE_PLAYING)
        }

        override fun play() = asked.transportControls.play()
        override fun playFromId(mediaId: String) =
                asked.transportControls.playFromMediaId(mediaId, null)

        override fun playFromUri(uri: String) =
                asked.transportControls.playFromUri(Uri.parse(uri), null)

        override fun playFromSearch(query: String) =
                asked.transportControls.playFromSearch(query, null)
    }
}
