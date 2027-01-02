package com.svartifoss.snfell.watch.input

import org.junit.Assert.*
import org.junit.Test

class CrownVolumeStepsTest {
    private val steps = CrownVolumeSteps()

    @Test fun discreteDetentsStayAdditiveWhileThePhoneReplies() {
        assertTrue(steps.accept(1f, 0.4f, 0, true))
        assertTrue(steps.accept(1f, 0.4f, 8, true))
        assertTrue(steps.accept(-1f, 0.4f, 12, true))
    }

    @Test fun smoothCrownFiltersBurstsButReversesImmediately() {
        assertFalse(steps.accept(0f, 0.4f, 0, false))
        assertFalse(steps.accept(1f, 0f, 0, false))
        assertTrue(steps.accept(1f, 0.4f, 0, false))
        assertFalse(steps.accept(1f, 0.4f, 30, false))
        assertTrue(steps.accept(1f, 0.4f, 80, false))
        assertTrue(steps.accept(-1f, 0.4f, 81, false))
        assertTrue(steps.accept(-1f, 0.8f, 121, false))
    }

    @Test fun feedbackUsesTheActualStepRegardlessOfTheOutputRange() {
        for (max in listOf(15, 25, 100, 127)) {
            val start = 5f / max
            steps.accept(1f, 0.4f, 10, true)
            steps.awaitConfirmation(start)
            assertNull(steps.confirm(start, 20))
            assertNull(steps.confirm(4f / max, 25))
            assertEquals(start, steps.confirm(6f / max, 30))
            assertNull(steps.confirm(7f / max, 50))
        }
    }

    @Test fun unrelatedLateChangesDoNotVibrate() {
        steps.accept(-1f, 0.4f, 10, false)
        steps.awaitConfirmation(0.5f)
        assertNull(steps.confirm(0.4f, 2000))
    }
}
