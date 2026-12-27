package com.svartifoss.snfell.music

import com.svartifoss.snfell.common.LyricsLookupKey
import com.svartifoss.snfell.common.LyricsStatus
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import timber.log.Timber

/** What the phone answers a lyrics request with; maps straight onto `lyrics.proto`. */
data class LyricsAnswer(
        val status: Int,
        val lrc: String? = null,
        val plain: String? = null,
)

/**
 * Resolves lyrics for a track and remembers the answer for the rest of the process.
 *
 * The cache is **in memory only, and deliberately so**. Lyrics are wanted while a screen is open
 * and worthless afterwards, so persisting them would buy nothing except a folder of other people's
 * copyrighted text sitting on the user's disk and a privacy question to answer about it. Process
 * lifetime is the right amount of "temporarily": re-opening the screen during one listening
 * session is instant, and a phone restart forgets everything.
 *
 * Failures are **not** cached. A lookup that failed because the phone was in a lift should retry
 * the next time the screen opens; caching it would make one bad moment stick for the whole session.
 */
object LyricsRepository {

    private val cache = LyricsCache()

    suspend fun lyricsFor(title: String?, artist: String?, durationMs: Long): LyricsAnswer {
        // LRCLIB matches on both, and a blank one would match some unrelated song rather than
        // nothing at all - the worst outcome available, since it looks like it worked.
        if (title.isNullOrBlank() || artist.isNullOrBlank()) return LyricsAnswer(LyricsStatus.NONE)

        val key = LyricsLookupKey.fromMillis(title, artist, durationMs)
        return cache.getOrLoad(key) { resolve(title, artist, key.durationSec) }
    }

    private suspend fun resolve(title: String, artist: String, durationSec: Long): LyricsAnswer {
        val exact = try {
            LyricsFetcher.getExact(title, artist, durationSec)
        } catch (e: LyricsFetcher.LookupFailed) {
            Timber.w(e, "Lyrics exact lookup failed for %s - %s", artist, title)
            return LyricsAnswer(LyricsStatus.FAILED)
        }

        // Take the exact answer only when it is genuinely synced *and* parses to something. Plain
        // lyrics from /api/get are not good enough to stop here: another upload of the same song
        // often carries timings, and following along is the whole reason this screen exists.
        exact?.synced?.let { return LyricsAnswer(LyricsStatus.SYNCED, lrc = it) }

        val best = try {
            LyricsFetcher.pickBest(LyricsFetcher.search(title, artist), durationSec)
        } catch (e: LyricsFetcher.LookupFailed) {
            Timber.w(e, "Lyrics search failed for %s - %s", artist, title)
            // The exact endpoint may already have handed us something usable; a failed *fallback*
            // must not throw that away and report the whole lookup as broken.
            exact?.plain?.let { return LyricsAnswer(LyricsStatus.PLAIN, plain = it) }
            return LyricsAnswer(LyricsStatus.FAILED)
        }

        best?.synced?.let { return LyricsAnswer(LyricsStatus.SYNCED, lrc = it) }

        // Fall back through the plain texts in order of trustworthiness: the exact endpoint's own
        // answer first, then the best search candidate's.
        exact?.plain?.let { return LyricsAnswer(LyricsStatus.PLAIN, plain = it) }
        best?.plain?.let { return LyricsAnswer(LyricsStatus.PLAIN, plain = it) }

        // An instrumental record is a real answer - the track has no words - and reaches here with
        // both lyric fields empty, same as a track nobody has transcribed. Both are NONE.
        return LyricsAnswer(LyricsStatus.NONE)
    }

}

/** The Verse face, the lyrics screen and the watch's retry can ask while a lookup is running. */
internal class LyricsCache(private val capacity: Int = 32) {
    private val answers = object : LinkedHashMap<LyricsLookupKey, LyricsAnswer>(0, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<LyricsLookupKey, LyricsAnswer>?) =
                size > capacity
    }
    private val pending = mutableMapOf<LyricsLookupKey, CompletableDeferred<LyricsAnswer>>()

    suspend fun getOrLoad(key: LyricsLookupKey, load: suspend () -> LyricsAnswer): LyricsAnswer {
        while (true) {
            var owner = false
            val request = synchronized(answers) {
                answers[key]?.let { return it }
                pending.getOrPut(key) {
                    owner = true
                    CompletableDeferred()
                }
            }
            if (!owner) {
                try {
                    return request.await()
                } catch (e: CancellationException) {
                    // A different caller owned the cancelled lookup. A live waiter can take over.
                    currentCoroutineContext().ensureActive()
                    continue
                }
            }

            // Neither the network call nor resuming other callers holds the cache lock.
            val answer = try {
                load()
            } catch (e: Throwable) {
                synchronized(answers) { pending.remove(key) }
                request.completeExceptionally(e)
                throw e
            }
            synchronized(answers) {
                pending.remove(key)
                if (answer.status != LyricsStatus.FAILED) answers[key] = answer
            }
            request.complete(answer)
            return answer
        }
    }
}
