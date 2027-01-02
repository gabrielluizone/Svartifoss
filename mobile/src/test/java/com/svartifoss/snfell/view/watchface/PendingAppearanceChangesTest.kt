package com.svartifoss.snfell.view.watchface

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PendingAppearanceChangesTest {
    @Test fun aThemeSchedulesOneRefreshAndRetainsOrder() {
        val changes = PendingAppearanceChanges()
        val controls = List(180) { "control_$it" }
        assertEquals(1, (controls + controls).count(changes::add))
        val batch = changes.take()
        assertTrue(changes.add("another"))
        assertEquals(controls, batch.toList())
        assertEquals(setOf("another"), changes.take())
    }

    @Test fun leavingThePageCancelsOldWorkAndAllowsANewRefresh() {
        val changes = PendingAppearanceChanges()
        changes.add("old")
        changes.clear()
        assertTrue(changes.take().isEmpty())
        assertTrue(changes.add("new"))
        assertEquals(setOf("new"), changes.take())
    }
}
