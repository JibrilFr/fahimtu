package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.alphabet.FAMILLES
import io.github.jibrilfr.fahimtu.ui.alphabet.LETTRES
import io.github.jibrilfr.fahimtu.ui.alphabet.Voyelle
import io.github.jibrilfr.fahimtu.ui.alphabet.lettre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertSame
import org.junit.Test

/** Petits textes préparés pour l'affichage : versets montrés seuls, petits mots collés, lettres fortes. */
class TextesTraductionsTest {
    private val nbsp = "\u00A0"

    @Test
    fun `un verset montre seul a ses guillemets apparies`() {
        // La citation continue au verset suivant : on la referme.
        assertEquals("Ils disent$nbsp: «${nbsp}Seigneur$nbsp!$nbsp»", WordDatabase.balanceQuotes("Ils disent$nbsp: «${nbsp}Seigneur$nbsp!"))
        // Elle a commencé au verset d'avant : on l'ouvre.
        assertEquals("«${nbsp}Tu es le Sage.$nbsp»", WordDatabase.balanceQuotes("Tu es le Sage.$nbsp»"))
        val juste = "Il dit$nbsp: «${nbsp}Oui$nbsp»."
        assertSame(juste, WordDatabase.balanceQuotes(juste))
    }

    @Test
    fun `un petit mot colle perd son long trait mais garde sa forme attachee`() {
        val zwj = "\u200D"
        assertEquals("${zwj}هُ", WordDatabase.attachedForm("ـهُ"))
        assertEquals("${zwj}كُمْ / ${zwj}تُمْ / ${zwj}وا", WordDatabase.attachedForm("ـكُمْ / ـتُمْ / ـوا"))
        assertEquals("وَ · بِ · ${zwj}هُ", WordDatabase.attachedForm("وَ · بِ · ـهُ"))
        // Un tatweel qui porte une hamza, ou au milieu d'un mot, reste.
        assertEquals("ـَٔادَمُ", WordDatabase.attachedForm("ـَٔادَمُ"))
        assertEquals("ٱلرَّحْمَـٰنِ", WordDatabase.attachedForm("ٱلرَّحْمَـٰنِ"))
        val sans = "قَلْب"
        assertSame(sans, WordDatabase.attachedForm(sans))
    }

    @Test
    fun `les lettres fortes ont une precision en ecriture francaise`() {
        val ha = lettre(6)
        assertEquals("h du fond de la gorge", ha.precision(acad = false))
        assertNull(ha.precision(acad = true))
        assertEquals("ta (t appuyé)", lettre(16).transcriptionPrecise(Voyelle.A, acad = false))
        assertEquals("ta", lettre(3).transcriptionPrecise(Voyelle.A, acad = false))
        assertEquals("ṭa", lettre(16).transcriptionPrecise(Voyelle.A, acad = true))
        assertEquals("djîm, hâ' (gorge), khâ'", FAMILLES[2].noms(acad = false))
        // En écriture française, deux lettres ne se lisent jamais pareil une fois la précision ajoutée.
        Voyelle.entries.forEach { v ->
            val lus = LETTRES.drop(1).map { it.transcriptionPrecise(v, acad = false) }
            assertEquals(lus.size, lus.toSet().size)
        }
    }
}
