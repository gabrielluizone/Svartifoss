package com.svartifoss.snfell.common

import com.svartifoss.snfell.common.actions.StandardActions

/**
 * What a long press on the centre of the now-playing screen does while [CenterButton.hold] has no
 * action of its own.
 *
 * These five were once all there was to choose from. Now the gesture takes any action, like every
 * other one, and this is what it does for somebody who never gave it one: the choice they had made
 * here, or the face picker. It is also all that a watch app from before that understands, so the
 * phone keeps it in step with the assignments where it can ([settingFor]).
 *
 * Exists as a choice because the gesture used to be a single boolean
 * ([MiscPreferences.WEAR_CENTER_LONG_PRESS_QUEUE], default off) that only ever meant "open the
 * queue". That left the gesture doing nothing at all for anyone who had not turned it on, which is
 * where the on-watch face picker goes: reachable without touching the phone, and without taking the
 * gesture away from the people who did opt into the queue.
 *
 * It is also the largest target there is and the only press that needs no aim, so it can carry the
 * two things people ask to do without looking: [RESTART] and [LIKE].
 */
enum class CenterLongPressAction {
    /** Open the on-watch face picker. */
    FACES,

    /** Open the playback queue - what the legacy boolean meant when it was on. */
    QUEUE,

    /** Play what is playing again from its start. */
    RESTART,

    /** Like what is playing, or take the like back, where the player offers it. */
    LIKE,

    /** Do nothing, for anyone who wants the centre to be play/pause and nothing else. */
    NONE;

    companion object {
        const val VALUE_FACES = "faces"
        const val VALUE_QUEUE = "queue"
        const val VALUE_RESTART = "restart"
        const val VALUE_LIKE = "like"
        const val VALUE_NONE = "none"

        /**
         * Resolves the stored preference. Anything unset resolves to [FACES].
         *
         * Deliberately does **not** consult the legacy
         * [MiscPreferences.WEAR_CENTER_LONG_PRESS_QUEUE] boolean. It briefly did, on the reasoning
         * that an install which had opted into long-press-for-queue should keep it - but that
         * boolean is off by default, so for almost everyone it only had the effect of keeping the
         * gesture inert, and for the few who had set it the result was a long press that opened the
         * queue when they were reaching for the face picker. The queue has other routes (the
         * actions menu, a mini button, Chat's own action row); an on-watch way to change the face
         * has none. Anyone who does want the queue on this gesture picks it explicitly, and that
         * choice is then honoured above.
         *
         * An unrecognised value resolves to [FACES] rather than [NONE]: a value that cannot be
         * parsed is a bug or a newer build's key, and silently disabling a gesture is a worse
         * outcome than performing the default one.
         */
        fun resolve(value: String?): CenterLongPressAction =
                when (value?.trim()?.lowercase()) {
                    VALUE_QUEUE -> QUEUE
                    VALUE_RESTART -> RESTART
                    VALUE_LIKE -> LIKE
                    VALUE_NONE -> NONE
                    else -> FACES
                }

        /**
         * What to store for a watch app that reads only this setting, or null to leave it alone. It
         * has one value for both playback states, so it can say what they do only when they do the
         * same, and only when that is one of the five.
         */
        fun settingFor(playingKey: String, stoppedKey: String): String? =
                valueFor(playingKey)?.takeIf { it == valueFor(stoppedKey) }

        private fun valueFor(actionKey: String): String? = when {
            actionKey == StandardActions.ACTION_OPEN_FACE_PICKER -> VALUE_FACES
            actionKey == StandardActions.ACTION_OPEN_PLAYLIST_MENU -> VALUE_QUEUE
            actionKey == StandardActions.ACTION_RESTART -> VALUE_RESTART
            actionKey == StandardActions.ACTION_LIKE -> VALUE_LIKE
            actionKey.endsWith(".NullAction") -> VALUE_NONE
            else -> null
        }
    }
}
