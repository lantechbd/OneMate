package com.lantechbd.onemate

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.1.454.1: every dialog, menu and keypad opens through ui/Windows.kt. One that is opened directly lets the page's text selection
 * and its copy bar reach into another window, and the app closes when a finger is held on a text (found on a phone in v0.1.452 and
 * v0.1.454).
 */
class WindowsTest {
    private val source = listOf("src", "app/src").map { File(it) }.first { File(it, "main/kotlin").isDirectory }

    /** The code without its comments, so words in a comment are not taken for a call. */
    private fun code(file: File) = file.readText().replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        .lines().joinToString("\n") { it.substringBefore("//") }

    @Test fun everyWindowOpensThroughWindowsKt() {
        val files = source.walkTopDown().filter { it.extension == "kt" && "test" !in it.path.split(File.separatorChar) && it.name != "Windows.kt" }.toList()
        assertTrue("source files found: ${files.size}", files.size > 300)
        val direct = Regex("androidx\\.compose\\.ui\\.window\\.(Dialog|Popup)(?![A-Za-z])|(?<![A-Za-z0-9_.])(Dialog|Popup)\\(")
        val wrong = files.flatMap { f -> code(f).lines().mapIndexedNotNull { i, line -> if (direct.containsMatchIn(line)) "${f.name}:${i + 1} ${line.trim()}" else null } }
        assertEquals("use AppDialog or AppPopup", emptyList<String>(), wrong)
    }

    @Test fun aWindowKeepsOutOfTheSelectionOfThePage() {
        val text = code(source.walkTopDown().first { it.name == "Windows.kt" })
        assertTrue("DisableSelection(content)" in text)
        assertTrue("LocalTextContextMenuToolbarProvider provides null" in text)
        assertTrue("LocalTextContextMenuDropdownProvider provides null" in text)
        // Both kinds of pop-up and the dialog hand their content to the same guard
        assertEquals(3, Regex("\\{ OwnWindow\\(content\\) \\}").findAll(text).count())
    }
}
