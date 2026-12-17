package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.alphabet.FAMILIES
import io.github.jibrilfr.fahimtu.ui.alphabet.LETTERS
import io.github.jibrilfr.fahimtu.ui.alphabet.Vowel
import io.github.jibrilfr.fahimtu.ui.alphabet.letter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Small texts prepared for display: verses shown alone, small attached words, emphatic letters. */
class DisplayTextsTest {
    private val nbsp = "\u00A0"

    @Test
    fun `a verse shown alone has matched quotation marks`() {
        // The quotation goes on in the next verse: we close it.
        assertEquals("Ils disent$nbsp: «${nbsp}Seigneur$nbsp!$nbsp»", WordDatabase.balanceQuotes("Ils disent$nbsp: «${nbsp}Seigneur$nbsp!"))
        // It started in the previous verse: we open it.
        assertEquals("«${nbsp}Tu es le Sage.$nbsp»", WordDatabase.balanceQuotes("Tu es le Sage.$nbsp»"))
        val balanced = "Il dit$nbsp: «${nbsp}Oui$nbsp»."
        assertSame(balanced, WordDatabase.balanceQuotes(balanced))
    }

    @Test
    fun `a small attached word loses its long stroke but keeps its attached form`() {
        val zwj = "\u200D"
        assertEquals("${zwj}هُ", WordDatabase.attachedForm("ـهُ"))
        assertEquals("${zwj}كُمْ / ${zwj}تُمْ / ${zwj}وا", WordDatabase.attachedForm("ـكُمْ / ـتُمْ / ـوا"))
        assertEquals("وَ · بِ · ${zwj}هُ", WordDatabase.attachedForm("وَ · بِ · ـهُ"))
        // A tatweel that carries a hamza, or in the middle of a word, stays.
        assertEquals("ـَٔادَمُ", WordDatabase.attachedForm("ـَٔادَمُ"))
        assertEquals("ٱلرَّحْمَـٰنِ", WordDatabase.attachedForm("ٱلرَّحْمَـٰنِ"))
        val plain = "قَلْب"
        assertSame(plain, WordDatabase.attachedForm(plain))
    }

    @Test
    fun `emphatic letters have a hint in French spelling`() {
        val ha = letter(6)
        assertEquals("h du fond de la gorge", ha.hint(academic = false))
        assertNull(ha.hint(academic = true))
        assertEquals("ta (t appuyé)", letter(16).transcriptionWithHint(Vowel.A, academic = false))
        assertEquals("ta", letter(3).transcriptionWithHint(Vowel.A, academic = false))
        assertEquals("ṭa", letter(16).transcriptionWithHint(Vowel.A, academic = true))
        assertEquals("djîm, hâ' (gorge), khâ'", FAMILIES[2].names(academic = false))
        // In French spelling, two letters never read the same once the hint is added.
        Vowel.entries.forEach { v ->
            val readings = LETTERS.drop(1).map { it.transcriptionWithHint(v, academic = false) }
            assertEquals(readings.size, readings.toSet().size)
        }
    }
}
