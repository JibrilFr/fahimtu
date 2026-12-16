package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.revision.Carte
import io.github.jibrilfr.fahimtu.ui.jeux.Jeux
import io.github.jibrilfr.fahimtu.ui.jeux.SourceMots
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class JeuxTest {
    private fun mot(id: Int, sens: String, occurrences: Int = 10, arabe: String = "م$id") = Mot(
        id = id, arabe = arabe, arabeNu = arabe, racineId = null, categorie = Categorie.NOM, occurrences = occurrences,
        palier = null, phonetiqueFr = "", phonetiqueAcad = "", sens = sens, theme = null, dejaConnuFr = null, note = null,
        leconPetitsMots = false, exemple = null,
    )

    @Test
    fun `le palier est dit sans jargon`() {
        assertEquals("Les mots qui font 80 % du Coran", SourceMots.libelleFiltre("p80"))
        assertEquals("Tous les mots · Les mots qui font 90 % du Coran", SourceMots.libelle("tous|p90"))
    }

    @Test
    fun `tous les mots privilegie les mots frequents`() {
        // 10 mots très fréquents, 1000 mots qui n'apparaissent qu'une fois.
        val mots = (1..10).map { mot(it, "f$it", 2000) } + (11..1010).map { mot(it, "r$it", 1) }
        val hasard = Random(42)
        var frequents = 0
        repeat(200) { frequents += SourceMots.tirage("tous", mots, hasard).take(10).count { it.occurrences > 1 } }
        // Au hasard pur, on en aurait environ 1 % ; pondéré par la racine carrée des occurrences, environ 30 %.
        assertTrue("seulement $frequents mots fréquents sur 2000", frequents > 400)
        // Le tirage garde tous les mots, une seule fois chacun.
        assertEquals(mots.toSet(), SourceMots.tirage("tous", mots, hasard).toSet())
    }

    @Test
    fun `paires sans doublon de sens`() {
        val mots = listOf(mot(1, "dire"), mot(2, "Dire"), mot(3, "voir"), mot(4, "venir"), mot(5, "voir "), mot(6, "aller"))
        val paires = Jeux.motsPaires(mots)
        assertEquals(listOf(1, 3, 4, 6), paires.map { it.id })
    }

    @Test
    fun `seuls les mots en revision ou gardes reviennent plus tot`() {
        assertFalse(Jeux.revientPlusTot(null)) // jamais vu, pas gardé
        assertTrue(Jeux.revientPlusTot(Carte(1, vuLe = 100)))
        assertFalse(Jeux.revientPlusTot(Carte(1, connu = true)))
        assertTrue(Jeux.revientPlusTot(Carte(1, gardeLe = 5)))
    }
}
