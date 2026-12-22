package com.svartifoss.snfell.res

import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import java.io.File

/**
 * Pins that both Play bundles deliver every language to every device.
 *
 * An app bundle is split by language unless told otherwise, and Play then installs only the
 * languages the device is set to. That is right for an app that follows the system, and wrong for
 * this one: the language is picked inside the phone app and the watch applies the same choice with
 * its own configuration, so a language missing from the device's settings has no text installed at
 * all. Nothing fails - the picker shows the choice and the app stays in English. A sideloaded APK
 * carries every language, so only a Play install can show it.
 */
class LanguageSplitContractTest {

    private fun buildScript(module: String): String {
        listOf(File("$module/build.gradle"), File("../$module/build.gradle"))
                .forEach { if (it.exists()) return it.readText() }
        fail("Not found from either module dir or repo root: $module/build.gradle")
        error("unreachable")
    }

    @Test
    fun neitherBundleIsSplitByLanguage() {
        val languageSplitOff = Regex(
                """bundle\s*\{\s*language\s*\{\s*enableSplit\s*=\s*false\s*}""")
        for (module in listOf("mobile", "wear")) {
            val code = buildScript(module).lineSequence()
                    .filterNot { it.trim().startsWith("//") }
                    .joinToString("\n")
            assertTrue("$module/build.gradle must keep `bundle { language { enableSplit = false } }`: " +
                    "with the split on, a language picked in the app and not on the device has no " +
                    "text installed", languageSplitOff.containsMatchIn(code))
        }
    }
}
