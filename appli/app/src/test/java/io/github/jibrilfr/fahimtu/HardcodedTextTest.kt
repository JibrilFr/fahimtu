package io.github.jibrilfr.fahimtu

import java.io.File
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * The displayed texts live in `res/values/strings.xml` (CONTRIBUTING.md). Android Lint only spots texts written
 * directly in XML layouts (`HardcodedText`), not in Compose: this test fills the gap by looking, in the Kotlin code,
 * for a text written as is where the app displays one (`Text("…")`, `contentDescription = "…"`, notifications…).
 * A text made only of numbers, symbols or values (`"$done / $total"`, `" · "`) is allowed.
 */
class HardcodedTextTest {
    private val displayCall = Regex(
        """(?:\bText\(|\b(?:text|title|contentDescription|onClickLabel|stateDescription|placeholder)\s*=\s*|""" +
            """\bshowMessage\(|\bsetContent(?:Title|Text)\()\s*"((?:[^"\\\n]|\\.)*)""""
    )
    private val template = Regex("""\$\{[^}]*}|\$[A-Za-z_][A-Za-z0-9_]*""")
    private val words = Regex("[A-Za-zÀ-ÿ]{2,}")

    /** Proper names shown as they are in every language. */
    private val allowed = setOf("Fahimtu")

    @Test
    fun `no displayed text is written in the Kotlin code`() {
        val sources = File("src/main/java")
        assertTrue("Run from the app module: src/main/java not found", sources.isDirectory)
        val found = sources.walk().filter { it.extension == "kt" }.flatMap { file ->
            file.readLines().withIndex().flatMap { (i, line) ->
                displayCall.findAll(line).map { it.groupValues[1] }
                    .filter { it !in allowed && words.containsMatchIn(template.replace(it, "")) }
                    .map { "${file.path}:${i + 1}: \"$it\"" }
            }
        }.toList()
        assertTrue("Texts to move into res/values/strings.xml:\n" + found.joinToString("\n"), found.isEmpty())
    }

    /** Plurals go through ui/Plurals.kt (rules of the texts' language): Android's would show « 0 mots » on an English phone. */
    @Test
    fun `plurals use the rules of the texts' language`() {
        val direct = Regex("""\bpluralStringResource\(|\bgetQuantityString\(""")
        val found = File("src/main/java").walk().filter { it.extension == "kt" && it.name != "Plurals.kt" }.flatMap { file ->
            file.readLines().withIndex().filter { direct.containsMatchIn(it.value) }.map { "${file.path}:${it.index + 1}" }
        }.toList()
        assertTrue("Use pluralText / quantityText (ui/Plurals.kt):\n" + found.joinToString("\n"), found.isEmpty())
    }
}
