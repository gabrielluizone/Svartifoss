package com.svartifoss.snfell.common.scene

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.pow
import kotlin.math.sin

/**
 * A pile of cards with the song that plays on top, for a scene that [Scene.deals].
 *
 * When the song changes, the card on top is pulled away and the one that lay under it stays where it
 * was, as the new top. Going back to the song that left last brings its card back, and the card it
 * covers lies under it from then on. No card is put down the way the one before it lay: it
 * leans to the other side, and two songs in a row are at least [APART] degrees from each other.
 *
 * Nothing here draws. The app asks [lay] how a card lies, for the card and for what is written on it.
 * All of it is used from the main thread.
 */
class SceneDeal {
    /** One song of the pile. It keeps its turn, and its state once it is no longer the song that plays. */
    class Card internal constructor(val id: Int, shown: SceneStage.Shown, val turn: Float, internal val drift: Float) {
        /** The pictures of its song, which are made again when the cover comes later than the name. */
        var shown: SceneStage.Shown = shown
            internal set

        /** How far it is from the pile: 0 on it, 1 out of the glass. */
        var away = 0f
            internal set
        internal var leaves = false

        /** How it lay when it came to light, and how far it has turned from there to its own [turn]. */
        internal var from = turn
        internal var laid = 1f

        /** Whether its song has been on top before, and only came back. */
        var returned = false
            internal set

        /** Where its song is, and how far it plays. After its song it stands as that left it. */
        internal var positionMs = 0L
            private set
        internal var live = false
            private set
        internal var flow = 1f
            private set
        private var seen = false

        /** The names beside it in the queue, which say whether the next one is ahead of it or behind. */
        internal var before = ""
            private set
        internal var after = ""
            private set

        /** Whether it is the card of the song that [now] tells about. */
        fun isOf(now: SceneMoment): Boolean = shown.song.let {
            if (it.title.isBlank() || now.isMessage) it.title.isBlank() && now.isMessage
            else it.title == now.title && it.artist == now.artist
        }

        /**
         * What is written on it in the place of the title and the artist, or null for what the song
         * that plays has there. A card whose song is over keeps its own names.
         */
        fun says(part: SceneLine.Part, now: SceneMoment): String? = when {
            shown.song.title.isBlank() || isOf(now) -> null
            part == SceneLine.Part.TITLE -> shown.song.title
            part == SceneLine.Part.ARTIST -> shown.song.artist
            else -> null
        }

        /** Takes the state of its song from [now], for as long as that is the one that plays. */
        internal fun follow(now: SceneMoment) {
            if (seen && !isOf(now)) return
            seen = true
            positionMs = now.positionMs
            live = now.progress == null
            flow = now.flow
            before = now.previousTitle
            after = now.nextTitle
        }

        /** How far it has come to light, from 0 to 1, for a picture that changes as it does. */
        val shows: Float get() = SceneMath.smooth(0f, .4f, laid)
    }

    /** From the lowest to the highest. */
    var cards: List<Card> = emptyList()
        private set

    /** The card of the song that plays, or of the last one that had its pictures ready. */
    var top: Card? = null
        private set

    private var under = 0f
    private var underFrom = 0f

    /** How far the next card has come out from under the one on top. */
    private var fan = 1f

    /** How far a card that leaves pulls the one under it with it, from 0 to 1. */
    private var pull = 0f

    private var deals = 0
    private var ids = 0
    private var last = 0L
    private var started = false
    private var moves = false
    private val departed = ArrayDeque<Pair<String, String>>()

    /** The turn of the card under the one on top. At first it lies exactly under that one. */
    val underTurn: Float get() = SceneMath.lerp(underFrom, under, SceneMath.smooth(0f, 1f, fan))

    /** Whether any of the next card can be seen. */
    val showsUnder: Boolean get() = fan > 0f

    /** Whether the next frame differs from this one. */
    val isMoving: Boolean get() = moves

    /**
     * How the card of a song lies that may have no card yet, as on the always-on screen, where songs
     * change and nothing is dealt.
     */
    fun turnOf(title: String, artist: String): Float =
            top?.takeIf { it.shown.song.title == title && it.shown.song.artist == artist }?.turn
                    ?: turnFor(title, artist, top?.turn)

    /**
     * Puts the song of [shown] on top. Another song is dealt, where [animated], and takes the place of
     * the one before it at once otherwise.
     */
    fun show(shown: SceneStage.Shown?, animated: Boolean) {
        if (shown == null) return clear()
        val before = top
        if (before?.shown === shown) return
        if (before == null || before.shown.scene !== shown.scene) {
            clear()
            start(shown, turnFor(shown.song.title, shown.song.artist, null))
            return
        }
        val song = shown.song
        val old = before.shown.song
        // The same song with its cover, or a message, which is no song to deal.
        if (song.title == old.title && song.artist == old.artist || song.title.isBlank() || old.title.isBlank()) {
            before.shown = shown
            return
        }
        val name = song.title to song.artist
        // In a queue of two songs the same name is on both sides, and the song that follows goes first.
        val returns = before.after != song.title &&
                (departed.lastOrNull() == name || before.before == song.title)
        if (returns) {
            if (departed.lastOrNull() == name) departed.removeLast()
        } else {
            departed.addLast(old.title to old.artist)
            if (departed.size > REMEMBERED) departed.removeFirst()
        }
        if (!animated) {
            val turn = turnFor(song.title, song.artist, before.turn)
            deals++
            start(shown, turn)
            return
        }

        // It may still be in the air, or lie under the one that is coming back.
        val known = cards.lastOrNull { it.shown.song.title == song.title && it.shown.song.artist == song.artist }
        if (known != null) {
            known.shown = shown
            if (!known.leaves) cards.forEach { if (it !== known) it.leaves = true }
            known.leaves = false
            known.returned = true
            top = known
            deals++
            return
        }
        if (returns) {
            val turn = turnFor(song.title, song.artist, before.turn)
            deals++
            top = card(shown, turn).apply {
                away = 1f
                returned = true
            }.also { cards = cards + it }
            return
        }
        // It lies where the next one has been seen, or hidden under the one that leaves.
        val from = if (showsUnder) underTurn else before.turn
        val turn = under.takeIf { abs(it - before.turn) >= APART } ?: turnFor(song.title, song.artist, before.turn)
        deals++
        cards.forEach { it.leaves = true }
        top = card(shown, turn).also {
            it.from = from
            it.laid = 0f
            cards = listOf(it) + cards
            settle(it)
            fan = 0f
        }
    }

    /**
     * Moves on to the frame drawn at [nowMs]. [hasNext] says whether there is a card to lie under the
     * one on top. Returns whether [cards] has changed.
     */
    fun advance(nowMs: Long, animated: Boolean, hasNext: Boolean): Boolean {
        val top = top ?: return false
        // A movement begins with its first frame, however long nothing moved before it.
        val passed = if (moves) (nowMs - last).coerceIn(0L, LONGEST_FRAME_MS).toFloat() else 0f
        last = nowMs
        val snaps = !animated || !started
        started = true

        for (card in cards) {
            val step = if (snaps) 1f else passed / FLIGHT_MS
            card.away = if (card.leaves) minOf(1f, card.away + step) else maxOf(0f, card.away - step)
            card.laid = if (snaps) 1f else minOf(1f, card.laid + passed / FAN_MS)
        }
        // What came back lies on the card that was on top, which is the next one now.
        var covered = if (cards.size == 1) null else cards.lastOrNull { it !== top && !it.leaves }
        if (covered != null && top.away <= 0f && hasNext) {
            underFrom = top.turn
            under = covered.turn
            fan = 1f
            covered = null
        }
        val rests = covered != null
        fun done(card: Card) = card !== top && (if (card.leaves) card.away >= 1f else !rests)
        val changed = cards.any(::done)
        if (changed) cards = cards.filterNot(::done)

        // The next one comes out once the one on top can be seen, and hides while another comes back.
        val leaving = if (cards.size == 1) null else cards.firstOrNull { it.leaves }
        pull = leaving?.away ?: 0f
        val target = if (hasNext && !rests) 1f else 0f
        if (fan != target && (target == 0f || leaving == null || leaving.away >= FAN_AT)) {
            val step = if (snaps) 1f else passed / FAN_MS
            fan = if (target > fan) minOf(target, fan + step) else maxOf(target, fan - step)
        }
        moves = fan != target || cards.any { it.laid < 1f || it.away != if (it.leaves) 1f else 0f }
        return changed
    }

    /** How [card], whose middle is at [x], [y] on the pile, lies at this moment. [sway] turns it a little more. */
    fun lay(card: Card, x: Float, y: Float, sway: Float, into: ScenePose): Boolean {
        val far = card.away.pow(1.7f)
        val onTop = card === top
        // A card that leaves takes the one under it along for a moment, as paper does.
        val dragged = if (onTop && card.away == 0f) sin(PI.toFloat() * pull) * (1f - pull) else 0f
        // Only the one on top sways. Any other comes to rest, or starts to, with what moves over it.
        val loose = when {
            !onTop && !card.leaves -> top?.away ?: 0f
            onTop && pull > 0f -> pull
            else -> 1f - card.away
        }
        return into.lie(SceneMath.lerp(card.from, card.turn, SceneMath.smooth(0f, 1f, card.laid)) +
                sway * loose - SPIN * far - dragged * 1.6f, x, y,
                right = -REACH * far - dragged * 5f, down = card.drift * far,
                size = 1f + LIFT * SceneMath.smooth(0f, .5f, card.away))
    }

    fun clear() {
        cards = emptyList()
        top = null
        started = false
        moves = false
        pull = 0f
        departed.clear()
    }

    private fun start(shown: SceneStage.Shown, turn: Float) {
        top = card(shown, turn).also {
            cards = listOf(it)
            settle(it)
        }
        fan = 1f
        started = false
        moves = false
        pull = 0f
    }

    /** Chooses how the card after [card] lies. */
    private fun settle(card: Card) {
        underFrom = card.turn
        under = pick(SongRandom(seedOf(card.shown.song.title, card.shown.song.artist) + 1), card.turn)
    }

    private fun card(shown: SceneStage.Shown, turn: Float) = Card(ids++, shown, turn,
            drift = SceneMath.lerp(-30f, 12f, SongRandom(seedOf(shown.song.title, shown.song.artist) + 2).next()))

    private fun turnFor(title: String, artist: String, apartFrom: Float?) = pick(SongRandom(seedOf(title, artist)), apartFrom)

    /** Another number each time a song comes round, so that it is not put down as it was before. */
    private fun seedOf(title: String, artist: String) = SongRandom.seedOf(title, artist) + deals * 7919

    companion object {
        /**
         * The furthest a card is turned, the least, and the least between two that follow each other.
         * The last is enough for a corner of the next card to show, and turns each one the other way.
         */
        const val MOST = 8f
        const val LEAST = 2.5f
        const val APART = 8f

        const val FLIGHT_MS = 560f
        private const val FAN_MS = 320f

        /** How far the card on its way out has to be before the next one shows under the new top. */
        private const val FAN_AT = .55f

        /** How far to the left it goes, which is out of the glass, and how it turns and rises on its way. */
        private const val REACH = 220f
        private const val SPIN = 22f
        private const val LIFT = .05f
        private const val LONGEST_FRAME_MS = 50L
        private const val REMEMBERED = 30

        /** How a song without a pile lies: always the same way. */
        fun turnOf(title: String, artist: String): Float = pick(SongRandom.of(title, artist), null)

        internal fun pick(random: SongRandom, apartFrom: Float?): Float {
            if (apartFrom == null) {
                val turn = SceneMath.lerp(LEAST - MOST, MOST - LEAST, random.next())
                return if (turn < 0f) turn - LEAST else turn + LEAST
            }
            // Nothing so far away is left on the side the last one leans to.
            val turn = SceneMath.lerp(maxOf(LEAST, APART - abs(apartFrom)), MOST, random.next())
            return if (apartFrom > 0f) -turn else turn
        }
    }
}
