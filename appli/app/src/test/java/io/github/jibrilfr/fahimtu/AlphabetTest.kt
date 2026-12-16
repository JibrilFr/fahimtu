package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.alphabet.FAMILLES
import io.github.jibrilfr.fahimtu.ui.alphabet.LETTRES
import io.github.jibrilfr.fahimtu.ui.alphabet.Voyelle
import io.github.jibrilfr.fahimtu.ui.alphabet.lettre
import io.github.jibrilfr.fahimtu.ui.alphabet.styler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AlphabetTest {
    @Test
    fun `un alif qui porte une voyelle prend la hamza`() {
        val alif = lettre(1)
        assertEquals("أَ", alif.syllabe(Voyelle.A))
        assertEquals("إِ", alif.syllabe(Voyelle.I))
        assertEquals("أُ", alif.syllabe(Voyelle.OU))
        assertEquals("بَ", lettre(2).syllabe(Voyelle.A))
    }

    @Test
    fun `la prononciation suit le reglage Phonetique`() {
        val djim = lettre(5)
        val ha = lettre(6)
        assertEquals("djou", djim.transcription(Voyelle.OU, acad = false))
        assertEquals("ǧu", djim.transcription(Voyelle.OU, acad = true))
        assertEquals("ha", ha.transcription(Voyelle.A, acad = false))
        assertEquals("ḥa", ha.transcription(Voyelle.A, acad = true))
        assertEquals("b{â}".let { styler(it, false) }, "bâ")
        assertEquals("b{â}".let { styler(it, true) }, "bā")
    }

    @Test
    fun `ecriture francaise sans signe academique`() {
        val academiques = "ḥṣḍṭẓʿʾṯǧḫḏšġāīū"
        LETTRES.forEach { l ->
            assertFalse(l.nomFr, l.nomFr.any { it in academiques })
            assertFalse(l.sonFr, l.sonFr.any { it in academiques })
            assertFalse(l.astuce(false), l.astuce(false).any { it in academiques })
        }
        FAMILLES.forEach { f -> assertFalse(f.explication(false), f.explication(false).any { it in academiques }) }
    }

    @Test
    fun `les familles couvrent les 28 lettres une seule fois`() {
        assertEquals((1..28).toList(), FAMILLES.flatMap { it.lettres }.sorted())
        assertTrue(FAMILLES.mapIndexed { i, f -> f.rang == i + 1 }.all { it })
    }
}
