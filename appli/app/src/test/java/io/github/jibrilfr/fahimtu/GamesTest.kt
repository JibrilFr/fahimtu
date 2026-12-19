package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.games.Games
import io.github.jibrilfr.fahimtu.ui.games.WordResult
import io.github.jibrilfr.fahimtu.ui.games.WordSource
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GamesTest {
    private fun word(id: Int, meaning: String, occurrences: Int = 10, arabic: String = "م$id") = Word(
        id = id, arabic = arabic, bareArabic = arabic, rootId = null, category = Category.NOUN, occurrences = occurrences,
        tier = null, frenchPhonetic = "", academicPhonetic = "", meaning = meaning, theme = null, knownInFrench = null, note = null,
        inSmallWordsLesson = false, example = null
    )

    @Test
    fun `the choice of words is read from its key`() {
        // « Tous les mots · Les mots qui font 90 % du Coran »: the set, then the tier of the filter.
        assertEquals(R.string.games_set_all, WordSource.setLabel("tous|p90"))
        assertEquals("p90", WordSource.filter("tous|p90"))
        assertEquals("90", WordSource.tier("p90"))
        assertNull(WordSource.tier("t:Animaux"))
        // The old key « liste » is the kept words; an unknown set falls back to « Mes mots ».
        assertEquals(R.string.games_set_kept, WordSource.setLabel("liste"))
        assertEquals(R.string.games_set_mine, WordSource.setLabel("mes"))
        assertEquals(R.string.games_set_mine, WordSource.setLabel("autre"))
    }

    @Test
    fun `all words favors frequent words`() {
        // 10 very frequent words, 1000 words that appear only once.
        val words = (1..10).map { word(it, "f$it", 2000) } + (11..1010).map { word(it, "r$it", 1) }
        val random = Random(42)
        var frequent = 0
        repeat(200) { frequent += WordSource.draw("tous", words, random).take(10).count { it.occurrences > 1 } }
        // With a pure random draw, we would get about 1 %; weighted by the square root of the occurrences, about 30 %.
        assertTrue("only $frequent frequent words out of 2000", frequent > 400)
        // The draw keeps all the words, each one only once.
        assertEquals(words.toSet(), WordSource.draw("tous", words, random).toSet())
    }

    @Test
    fun `pairs without duplicate meanings`() {
        val words = listOf(word(1, "dire"), word(2, "Dire"), word(3, "voir"), word(4, "venir"), word(5, "voir "), word(6, "aller"))
        val pairs = Games.distinctPairWords(words)
        assertEquals(listOf(1, 3, 4, 6), pairs.map { it.id })
    }

    @Test
    fun `only words in review or kept come back sooner`() {
        assertFalse(Games.comesBackSooner(null)) // never seen, not kept
        assertTrue(Games.comesBackSooner(ReviewCard(1, seenOn = 100)))
        assertFalse(Games.comesBackSooner(ReviewCard(1, alreadyKnown = true)))
        assertTrue(Games.comesBackSooner(ReviewCard(1, keptAt = 5)))
    }

    @Test
    fun `touching the same button in Sprint brings nothing`() {
        fun results(right: Int, wrong: Int) = List(right) { WordResult(it, true) } + List(wrong) { WordResult(it, false) }
        assertEquals(12, Games.sprintScore(results(15, 3)))
        assertEquals(0, Games.sprintScore(results(40, 40)))
        // Never a negative score.
        assertEquals(0, Games.sprintScore(results(1, 5)))
        assertEquals(0, Games.sprintScore(emptyList()))
    }

    @Test
    fun `each mistake in Pairs adds two seconds`() {
        assertEquals(123, Games.pairsTime(12_345, mistakes = 0))
        assertEquals(183, Games.pairsTime(12_345, mistakes = 3))
    }
}
