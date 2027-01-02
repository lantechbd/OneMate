package com.lantechbd.onemate

import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * v0.1.455, the owner's rule (ONEMATE_DESIGN_RULES.md, PIN 4): no outline (stroke) round anything in the app. A chosen box is shown by a
 * soft fill (`Modifier.chosen`), a chosen picture by a tick (`Modifier.chosenTick`), a box on a white page by a soft shadow.
 */
class StrokeTest {
    private val source = listOf("src", "app/src").map { File(it) }.first { File(it, "main/kotlin").isDirectory }

    /** The outlines of the mouse pad are in the source but switched off (Features.padOutline); the ring in the key lab is the picture of a blink. */
    private val allowed = mapOf("PadBody.kt" to 4, "KeyLab.kt" to 1)

    private fun code(file: File) = file.readText().replace(Regex("/\\*.*?\\*/", RegexOption.DOT_MATCHES_ALL), "")
        .lines().joinToString("\n") { it.substringBefore("//") }

    @Test fun nothingHasAnOutline() {
        val files = source.walkTopDown().filter { it.extension == "kt" && "test" !in it.path.split(File.separatorChar) }.toList()
        assertTrue("source files found: ${files.size}", files.size > 300)
        val outline = Regex("\\.border\\(|BorderStroke\\(")
        val wrong = files.mapNotNull { f ->
            val n = outline.findAll(code(f)).count()
            if (n > (allowed[f.name] ?: 0)) "${f.name}: $n" else null
        }
        assertEquals("no outlines: use Modifier.chosen, Modifier.chosenTick or a soft shadow", emptyList<String>(), wrong)
    }

    @Test fun theOutlinesOfTheMousePadStaySwitchedOff() {
        val text = source.walkTopDown().first { it.name == "Features.kt" }.readText()
        assertTrue("const val padOutline: Boolean = false" in text)
    }
}
