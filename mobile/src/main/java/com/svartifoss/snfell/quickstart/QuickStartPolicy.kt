package com.svartifoss.snfell.quickstart

/**
 * When the quick start opens by itself, as a pure decision a JVM test can pin: [QuickStartPrompt]
 * only reads the two facts and acts on the answer.
 *
 * It is for somebody who has just installed Svartifoss. Somebody updating already knows the app,
 * and is greeted by the Updates screen or "What's new" instead, so an update only records that the
 * guide is not owed. Either way it opens once at most: the help screen opens it again on request.
 */
object QuickStartPolicy {

    enum class Action {
        /** Already shown or already ruled out; nothing to read or write. */
        NOTHING,

        /** Record that it is not owed, and show nothing. */
        REMEMBER,

        /** Show it, once, and record that it was shown. */
        SHOW,
    }

    /**
     * @param seen true once shown or ruled out, false for a pending welcome after setup or a
     *        data reset, null on an older installation with no marker
     * @param isUpdateInstall whether the OS says this install has been updated at least once
     *        (`lastUpdateTime` later than `firstInstallTime`); false for a fresh install
     */
    fun decide(seen: Boolean?, isUpdateInstall: Boolean): Action = when {
        seen == true -> Action.NOTHING
        seen == null && isUpdateInstall -> Action.REMEMBER
        else -> Action.SHOW
    }
}
