package com.svartifoss.snfell.watch.config

import com.svartifoss.snfell.proto.LikeState
import com.svartifoss.snfell.proto.MusicState
import org.junit.Assert.assertEquals
import org.junit.Test

class LikeStatusTest {
    private fun state(like: LikeState, title: String = "Song") =
            MusicState.newBuilder().setPlaying(true).setTitle(title).setLikeState(like).build()

    @Test
    fun `a press shows at once and goes back when the player never confirms it`() {
        val status = LikeStatus().apply { onState(state(LikeState.NOT_LIKED)) }
        status.press(0)
        assertEquals(LikeState.LIKED, status.shown(1))
        assertEquals(LikeState.NOT_LIKED, status.shown(LikeStatus.ANSWER_MS))
    }

    @Test
    fun `a refusal or another track ends it`() {
        val status = LikeStatus().apply { onState(state(LikeState.NOT_LIKED)) }
        status.press(0)
        status.refused()
        assertEquals(LikeState.NOT_LIKED, status.shown(1))
        status.press(1)
        status.onState(state(LikeState.NOT_LIKED, "Next"))
        assertEquals(LikeState.NOT_LIKED, status.shown(2))
    }

    @Test
    fun `nothing is claimed while the player does not say`() {
        val status = LikeStatus().apply { onState(state(LikeState.LIKE_UNKNOWN)) }
        status.press(0)
        assertEquals(LikeState.LIKE_UNKNOWN, status.shown(1))
    }

    @Test
    fun `an older phone says liked or nothing`() {
        val old = MusicState.newBuilder().setPlaying(true)
        assertEquals(LikeState.LIKE_UNKNOWN, LikeStatus.stateOf(old.build()))
        assertEquals(LikeState.LIKED, LikeStatus.stateOf(old.setLiked(true).build()))
    }
}
