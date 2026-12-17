package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordSearch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WordSearchTest {

    private fun word(id: Int, arabic: String, phon: String, acad: String, meaning: String) =
        Word(id, arabic, arabic, null, Category.NOUN, 1000 - id, null, phon, acad, meaning, null, null, null, false, null)

    // A small dictionary taken from the real database (same meanings and phonetics).
    private val words = listOf(
        word(1, "اللَّه", "allâh", "allāh", "Allah (Dieu)"),
        word(12, "رَبّ", "rabb", "rabb", "Seigneur, maître"),
        word(24, "أَرْض", "ard", "arḍ", "terre, pays"),
        word(50, "كِتَاب", "kitâb", "kitāb", "livre, écrit"),
        word(76, "إِلَٰه", "ilâh", "ilāh", "dieu, divinité"),
        word(77, "جَنَّة", "djanna", "jannah", "jardin, paradis"),
        word(88, "قَلْب", "qalb", "qalb", "cœur"),
        word(101, "رَحِيم", "rahîm", "raḥīm", "très miséricordieux"),
        word(208, "رَحْمَٰن", "rahmân", "raḥmān", "Tout Miséricordieux"),
        word(209, "عَيْن", "‘ayn", "ʿayn", "œil, source"),
        word(264, "صَدْر", "sadr", "ṣadr", "poitrine, cœur"),
        word(319, "نَجَّىٰ", "nadjdjâ", "najjā", "sauver, délivrer"),
        word(969, "خَسَفَ", "khasafa", "khasafa", "faire engloutir (par la terre)"),
        word(1071, "زُبُر", "zoubour", "zubur", "écritures, livres"),
        word(1392, "كَرْه", "karh", "karh", "contrainte, à contrecœur"),
        word(1846, "رَبَّانِيّ", "rabbânî", "rabbānī", "savant voué au Seigneur, rabbin"),
        word(2599, "لَمْح", "lamh", "lamḥ", "clin d'œil, coup d'œil"),
        word(3188, "تَسْنِيم", "tasnîm", "tasnīm", "Tasnîm (source du Paradis)"),
        word(3170, "تَرَبُّص", "tarabbous", "tarabbuṣ", "attente, délai d'attente")
    )
    private val index = WordSearch.index(words)

    private fun ids(query: String) = WordSearch.search(index, query).map { it.id }

    @Test
    fun `oe and ae stand for the ligatures`() {
        assertEquals(88, ids("coeur").first())
        assertTrue(264 in ids("coeur"))
        assertEquals(209, ids("oeil").first())
        assertTrue(2599 in ids("oeil")) // « coup d'œil »: the apostrophe separates the words
        assertEquals(ids("cœur"), ids("coeur"))
    }

    @Test
    fun `straight or typographic apostrophe, same thing`() {
        // The database writes « crainte d’Allah » (typographic apostrophe); people often type the straight one.
        val taqwa = word(500, "تَقْوَىٰ", "taqwâ", "taqwā", "crainte d’Allah, piété")
        val i = WordSearch.index(listOf(taqwa))
        assertEquals(listOf(500), WordSearch.search(i, "crainte d'Allah").map { it.id })
        assertEquals(listOf(500), WordSearch.search(i, "crainte d’Allah").map { it.id })
        assertEquals(listOf(500), WordSearch.search(i, "d'allah").map { it.id })
    }

    @Test
    fun `whole word before start of word before the rest`() {
        // « dieu »: the deity first, the « miséricordieux » next.
        val god = ids("dieu")
        assertEquals(76, god.first())
        assertTrue(god.indexOf(76) < god.indexOf(101))
        // « livre »: livre, then livres, then délivrer.
        val book = ids("livre")
        assertEquals(listOf(50, 1071, 319), book)
        // « cœur » alone, or one of the meanings, before « à contrecœur ».
        assertEquals(1392, ids("coeur").last())
    }

    @Test
    fun `allah is found by allah and by dieu`() {
        assertEquals(1, ids("allah").first())
        assertEquals(1, ids("Allâh").first())
        // « dieu »: the deity (exact meaning), then Allah right after, before the « miséricordieux ».
        assertEquals(listOf(76, 1), ids("dieu").take(2))
        assertEquals(listOf(76, 1), ids("Dieu").take(2))
    }

    @Test
    fun `a small attached word is found with or without its joiner`() {
        val pronoun = word(17, "\u200Dهُ", "hou", "hu", "lui, cela")
        val i = WordSearch.index(listOf(pronoun))
        assertEquals(listOf(17), WordSearch.search(i, "ه").map { it.id })
        assertEquals(listOf(17), WordSearch.search(i, "ـهُ").map { it.id })
    }

    @Test
    fun `what is in brackets comes after`() {
        assertEquals(listOf(77, 3188), ids("paradis"))
        assertEquals(listOf(24, 969), ids("terre"))
    }

    @Test
    fun `phonetics`() {
        assertEquals(listOf(50), ids("kitab"))
        assertEquals(listOf(50), ids("kitāb"))
        val rabb = ids("rabb")
        assertEquals(12, rabb.first())
        assertTrue(rabb.indexOf(1846) < rabb.indexOf(3170)) // rabbânî (start) before tarabbous (middle)
        assertEquals(listOf(209), ids("ayn")) // the apostrophe of ‘ayn does not get in the way
    }

    @Test
    fun `arabic without vowels`() {
        assertEquals(listOf(50), ids("كتاب"))
        assertEquals(listOf(50), ids("كِتَاب"))
        assertEquals(24, ids("ارض").first()) // أ and ا merged
    }

    @Test
    fun `a query without letters finds nothing`() {
        assertTrue(ids("-").isEmpty())
        assertTrue(ids("  ").isEmpty())
        assertTrue(ids("'").isEmpty())
    }

    @Test
    fun `score of a single word`() {
        val m = words.first { it.id == 50 }
        assertNotNull(WordSearch.score(m, "ecrit"))
        assertNull(WordSearch.score(m, "maison"))
    }
}
