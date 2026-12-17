package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.donnees.Categorie
import io.github.jibrilfr.fahimtu.donnees.Mot
import io.github.jibrilfr.fahimtu.donnees.Recherche
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class RechercheTest {

    private fun mot(id: Int, arabe: String, phon: String, acad: String, sens: String) =
        Mot(id, arabe, arabe, null, Categorie.NOM, 1000 - id, null, phon, acad, sens, null, null, null, false, null)

    // Un petit dictionnaire tiré de la vraie base (sens et phonétiques identiques).
    private val mots = listOf(
        mot(1, "اللَّه", "allâh", "allāh", "Allah (Dieu)"),
        mot(12, "رَبّ", "rabb", "rabb", "Seigneur, maître"),
        mot(24, "أَرْض", "ard", "arḍ", "terre, pays"),
        mot(50, "كِتَاب", "kitâb", "kitāb", "livre, écrit"),
        mot(76, "إِلَٰه", "ilâh", "ilāh", "dieu, divinité"),
        mot(77, "جَنَّة", "djanna", "jannah", "jardin, paradis"),
        mot(88, "قَلْب", "qalb", "qalb", "cœur"),
        mot(101, "رَحِيم", "rahîm", "raḥīm", "très miséricordieux"),
        mot(208, "رَحْمَٰن", "rahmân", "raḥmān", "Tout Miséricordieux"),
        mot(209, "عَيْن", "‘ayn", "ʿayn", "œil, source"),
        mot(264, "صَدْر", "sadr", "ṣadr", "poitrine, cœur"),
        mot(319, "نَجَّىٰ", "nadjdjâ", "najjā", "sauver, délivrer"),
        mot(969, "خَسَفَ", "khasafa", "khasafa", "faire engloutir (par la terre)"),
        mot(1071, "زُبُر", "zoubour", "zubur", "écritures, livres"),
        mot(1392, "كَرْه", "karh", "karh", "contrainte, à contrecœur"),
        mot(1846, "رَبَّانِيّ", "rabbânî", "rabbānī", "savant voué au Seigneur, rabbin"),
        mot(2599, "لَمْح", "lamh", "lamḥ", "clin d'œil, coup d'œil"),
        mot(3188, "تَسْنِيم", "tasnîm", "tasnīm", "Tasnîm (source du Paradis)"),
        mot(3170, "تَرَبُّص", "tarabbous", "tarabbuṣ", "attente, délai d'attente"),
    )
    private val index = Recherche.indexer(mots)

    private fun ids(requete: String) = Recherche.chercher(index, requete).map { it.id }

    @Test
    fun `oe et ae valent les ligatures`() {
        assertEquals(88, ids("coeur").first())
        assertTrue(264 in ids("coeur"))
        assertEquals(209, ids("oeil").first())
        assertTrue(2599 in ids("oeil")) // « coup d'œil » : l'apostrophe sépare les mots
        assertEquals(ids("cœur"), ids("coeur"))
    }

    @Test
    fun `apostrophe droite ou typographique, c'est pareil`() {
        // La base écrit « crainte d’Allah » (apostrophe typographique) ; on tape souvent l'apostrophe droite.
        val taqwa = mot(500, "تَقْوَىٰ", "taqwâ", "taqwā", "crainte d’Allah, piété")
        val i = Recherche.indexer(listOf(taqwa))
        assertEquals(listOf(500), Recherche.chercher(i, "crainte d'Allah").map { it.id })
        assertEquals(listOf(500), Recherche.chercher(i, "crainte d’Allah").map { it.id })
        assertEquals(listOf(500), Recherche.chercher(i, "d'allah").map { it.id })
    }

    @Test
    fun `mot entier avant debut de mot avant le reste`() {
        // « dieu » : la divinité d'abord, les « miséricordieux » ensuite.
        val dieu = ids("dieu")
        assertEquals(76, dieu.first())
        assertTrue(dieu.indexOf(76) < dieu.indexOf(101))
        // « livre » : livre, puis livres, puis délivrer.
        val livre = ids("livre")
        assertEquals(listOf(50, 1071, 319), livre)
        // « cœur » seul, ou un des sens, avant « à contrecœur ».
        assertEquals(1392, ids("coeur").last())
    }

    @Test
    fun `allah se trouve par allah et par dieu`() {
        assertEquals(1, ids("allah").first())
        assertEquals(1, ids("Allâh").first())
        // « dieu » : la divinité (sens exact), puis Allah aussitôt après, avant les « miséricordieux ».
        assertEquals(listOf(76, 1), ids("dieu").take(2))
        assertEquals(listOf(76, 1), ids("Dieu").take(2))
    }

    @Test
    fun `un petit mot colle se trouve avec ou sans son liant`() {
        val pronom = mot(17, "\u200Dهُ", "hou", "hu", "lui, cela")
        val i = Recherche.indexer(listOf(pronom))
        assertEquals(listOf(17), Recherche.chercher(i, "ه").map { it.id })
        assertEquals(listOf(17), Recherche.chercher(i, "ـهُ").map { it.id })
    }

    @Test
    fun `ce qui est entre parentheses passe apres`() {
        assertEquals(listOf(77, 3188), ids("paradis"))
        assertEquals(listOf(24, 969), ids("terre"))
    }

    @Test
    fun `phonetique`() {
        assertEquals(listOf(50), ids("kitab"))
        assertEquals(listOf(50), ids("kitāb"))
        val rabb = ids("rabb")
        assertEquals(12, rabb.first())
        assertTrue(rabb.indexOf(1846) < rabb.indexOf(3170)) // rabbânî (début) avant tarabbous (milieu)
        assertEquals(listOf(209), ids("ayn")) // l'apostrophe de ‘ayn ne gêne pas
    }

    @Test
    fun `arabe sans voyelles`() {
        assertEquals(listOf(50), ids("كتاب"))
        assertEquals(listOf(50), ids("كِتَاب"))
        assertEquals(24, ids("ارض").first()) // أ et ا confondus
    }

    @Test
    fun `une requete sans lettre ne trouve rien`() {
        assertTrue(ids("-").isEmpty())
        assertTrue(ids("  ").isEmpty())
        assertTrue(ids("'").isEmpty())
    }

    @Test
    fun `score d'un mot seul`() {
        val m = mots.first { it.id == 50 }
        assertNotNull(Recherche.score(m, "ecrit"))
        assertNull(Recherche.score(m, "maison"))
    }
}
