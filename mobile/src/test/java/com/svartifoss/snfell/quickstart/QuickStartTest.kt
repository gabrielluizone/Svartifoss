package com.svartifoss.snfell.quickstart

import com.svartifoss.snfell.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class QuickStartTest {

    @Test
    fun `a new install sees the quick start once`() {
        assertEquals(QuickStartPolicy.Action.SHOW, QuickStartPolicy.decide(seen = false, isUpdateInstall = false))
        assertEquals(QuickStartPolicy.Action.NOTHING, QuickStartPolicy.decide(seen = true, isUpdateInstall = false))
    }

    @Test
    fun `an update is recorded and shown nothing`() {
        assertEquals(QuickStartPolicy.Action.REMEMBER, QuickStartPolicy.decide(seen = null, isUpdateInstall = true))
        assertEquals(QuickStartPolicy.Action.NOTHING, QuickStartPolicy.decide(seen = true, isUpdateInstall = true))
    }

    @Test
    fun `clearing data on an updated install makes the welcome due again`() {
        assertEquals(QuickStartPolicy.Action.SHOW, QuickStartPolicy.decide(seen = false, isUpdateInstall = true))
    }

    @Test
    fun `the guide stays short`() {
        val pages = QuickStartPages.pages(setupPending = true)
        assertTrue(pages.size in 3..6)
        assertEquals(pages.size, pages.map { it.title }.toSet().size)
    }

    @Test
    fun `the last page says what comes next`() {
        assertEquals(R.string.quick_start_ready_setup_desc,
                QuickStartPages.pages(setupPending = true).last().description)
        assertEquals(R.string.quick_start_ready_play_desc,
                QuickStartPages.pages(setupPending = false).last().description)
    }

    @Test
    fun `the launcher opens welcome before the normal screen and waits for the guide`() {
        val path = "src/main/java/com/svartifoss/snfell"
        val root = listOf(File(path), File("mobile/$path")).first { it.isDirectory }
        val main = root.resolve("view/mainactivity/MainActivity.kt").readText()
        val create = main.substringAfter("override fun onCreate(savedInstanceState:")
                .substringBefore("\n    }")
        val route = create.substringAfter("if (QuickStartPrompt.shouldOpen(this)) {")
        assertTrue(route.contains("openWelcome()"))
        assertTrue(main.contains("welcomeLauncher.launch(Intent(this, WelcomeActivity::class.java)"))
        assertTrue(route.indexOf("return") in route.indexOf("openWelcome()") until route.indexOf("startMain("))
        assertTrue("delay(" !in root.resolve("quickstart/QuickStartPrompt.kt").readText())
        val welcome = root.resolve("quickstart/WelcomeActivity.kt").readText()
        assertTrue(welcome.contains("Intent.FLAG_ACTIVITY_FORWARD_RESULT"))
        assertTrue(welcome.substringAfter("override fun onCreate(").substringBefore("\n    }")
                .contains("reveal()"))
    }
}
