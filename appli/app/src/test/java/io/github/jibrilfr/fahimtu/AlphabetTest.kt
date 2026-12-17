package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.alphabet.FAMILIES
import io.github.jibrilfr.fahimtu.ui.alphabet.LETTERS
import io.github.jibrilfr.fahimtu.ui.alphabet.Vowel
import io.github.jibrilfr.fahimtu.ui.alphabet.letter
import io.github.jibrilfr.fahimtu.ui.alphabet.styleText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetTest {
    @Test
    fun `an alif that carries a vowel takes the hamza`() {
        val alif = letter(1)
        assertEquals("أَ", alif.syllable(Vowel.A))
        assertEquals("إِ", alif.syllable(Vowel.I))
        assertEquals("أُ", alif.syllable(Vowel.U))
        assertEquals("بَ", letter(2).syllable(Vowel.A))
    }

    @Test
    fun `the pronunciation follows the Phonetics setting`() {
        val djim = letter(5)
        val ha = letter(6)
        assertEquals("djou", djim.transcription(Vowel.U, academic = false))
        assertEquals("ǧu", djim.transcription(Vowel.U, academic = true))
        assertEquals("ha", ha.transcription(Vowel.A, academic = false))
        assertEquals("ḥa", ha.transcription(Vowel.A, academic = true))
        assertEquals("b{â}".let { styleText(it, false) }, "bâ")
        assertEquals("b{â}".let { styleText(it, true) }, "bā")
    }

    @Test
    fun `French writing has no academic sign`() {
        val academicSigns = "ḥṣḍṭẓʿʾṯǧḫḏšġāīū"
        LETTERS.forEach { l ->
            assertFalse(l.frenchName, l.frenchName.any { it in academicSigns })
            assertFalse(l.frenchSound, l.frenchSound.any { it in academicSigns })
            assertFalse(l.tip(false), l.tip(false).any { it in academicSigns })
        }
        FAMILIES.forEach { f -> assertFalse(f.explanation(false), f.explanation(false).any { it in academicSigns }) }
    }

    @Test
    fun `the families cover the 28 letters exactly once`() {
        assertEquals((1..28).toList(), FAMILIES.flatMap { it.letterNumbers }.sorted())
        assertTrue(FAMILIES.mapIndexed { i, f -> f.lessonNumber == i + 1 }.all { it })
    }
}
