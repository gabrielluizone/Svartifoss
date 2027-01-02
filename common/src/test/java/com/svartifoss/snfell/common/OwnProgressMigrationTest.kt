package com.svartifoss.snfell.common

import org.junit.Assert.assertEquals
import org.junit.Test

class OwnProgressMigrationTest {

    private val setting = MiscPreferences.WEAR_INTERNAL_PROGRESS_VISIBLE.key

    @Test
    fun `a switch left over from another layout does not take the ring away`() {
        assertEquals(
                listOf("$setting@expressive"),
                OwnProgressMigration.leftovers(mapOf("$setting@expressive" to false, "$setting@poster" to false), null))
        // The one that all layouts shared.
        assertEquals(
                listOf("$setting@expressive", "$setting@chat"),
                OwnProgressMigration.leftovers(mapOf(setting to false, "$setting@material" to true), "poster"))
        assertEquals(
                listOf("$setting@custom_active"),
                OwnProgressMigration.leftovers(mapOf("$setting@custom_active" to false), "material"))
    }

    @Test
    fun `nothing is written where the progress is on, or on a layout that always obeyed`() {
        assertEquals(emptyList<String>(), OwnProgressMigration.leftovers(emptyMap<String, Any>(), "chat"))
        assertEquals(emptyList<String>(), OwnProgressMigration.leftovers(
                mapOf("$setting@custom_active" to false, "$setting@studio" to false), "studio"))
    }
}
