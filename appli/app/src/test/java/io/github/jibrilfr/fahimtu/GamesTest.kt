package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.jeux.Jeux
import io.github.jibrilfr.fahimtu.ui.jeux.SourceMots
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class JeuxTest {
    private fun mot(id: Int, sens: String, occurrences: Int = 10, arabe: String = "م$id") = Word(
        id = id, arabic = arabe, bareArabic = arabe, rootId = null, category = Category.NOUN, occurrences = occurrences,
        tier = null, frenchPhonetic = "", academicPhonetic = "", meaning = sens, theme = null, knownInFrench = null, note = null,
        inSmallWordsLesson = false, example = null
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
        assertTrue(Jeux.revientPlusTot(ReviewCard(1, seenOn = 100)))
        assertFalse(Jeux.revientPlusTot(ReviewCard(1, alreadyKnown = true)))
        assertTrue(Jeux.revientPlusTot(ReviewCard(1, keptAt = 5)))
    }
}
