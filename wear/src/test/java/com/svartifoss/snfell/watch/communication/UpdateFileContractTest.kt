package com.svartifoss.snfell.watch.communication

import java.io.File
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Sending an update again abandons the one that still waits to be confirmed. That is reported as a
 * failed install while the new file already sits under the same name, so a failure must not delete it.
 */
class UpdateFileContractTest {

    @Test
    fun onlyAFinishedUpdateRemovesTheReceivedFile() {
        val source = listOf(File("."), File("wear"))
                .map { File(it, "src/github/java/com/svartifoss/snfell/watch/update/InstallResultReceiver.kt") }
                .first { it.isFile }.readText()
        val result = source.substringAfter("override fun onReceive").substringBefore("\n    private fun ")
        val finished = source.substringAfter("private fun onUpdateFinished").substringBefore("\n    private fun ")

        assertFalse("cleanUp(" in result)
        assertTrue("cleanUp(" in finished)
    }
}
