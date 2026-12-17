package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.QuranWord
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.games.GameResult
import io.github.jibrilfr.fahimtu.ui.games.GameViewModel
import io.github.jibrilfr.fahimtu.ui.games.NewRecord
import io.github.jibrilfr.fahimtu.ui.quran.QuranData
import io.github.jibrilfr.fahimtu.ui.quran.QuranViewModel
import kotlin.random.Random
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

/** The reading of a surah (QuranViewModel) and a game (GameViewModel), with fake data. */
@OptIn(ExperimentalCoroutinesApi::class)
class ScreenViewModelsTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    // ------------------------------------------------------------------ Quran

    private class FakeQuran : QuranData {
        val reads = ArrayList<Int>()

        override fun surahWords(surah: Int): List<List<QuranWord>> {
            reads += surah
            return (1..surah).map { v -> listOf(QuranWord(Reference(surah, v, 1), "ك", v, emptyList(), null)) }
        }

        override fun surahTranslation(surah: Int, source: String) = mapOf(1 to "$source $surah")
    }

    @Test
    fun `a surah is read in the background, and never shown in place of another`() = runTest {
        val data = FakeQuran()
        val vm = QuranViewModel(data, dispatcher)
        vm.show(2, "hamidullah")
        assertNull("loading", vm.state.value.versesOf(2))
        advanceUntilIdle()
        assertEquals(2, vm.state.value.versesOf(2)?.size)
        assertEquals(mapOf(1 to "hamidullah 2"), vm.state.value.translationsOf(2, "hamidullah"))

        // Next surah: the verses of surah 2 are no longer given while surah 3 loads.
        vm.show(3, "hamidullah")
        assertNull(vm.state.value.versesOf(3))
        assertNull(vm.state.value.versesOf(2))
        assertTrue(vm.state.value.translationsOf(3, "hamidullah").isEmpty())
        advanceUntilIdle()
        assertEquals(3, vm.state.value.versesOf(3)?.size)

        // Another translation: only the translation is read again.
        vm.show(3, "autre")
        assertTrue(vm.state.value.translationsOf(3, "autre").isEmpty())
        advanceUntilIdle()
        assertEquals(mapOf(1 to "autre 3"), vm.state.value.translationsOf(3, "autre"))
        assertTrue(vm.state.value.translationsOf(3, "hamidullah").isEmpty())

        // Coming back to the tab on the same surah: nothing is read again.
        vm.show(3, "autre")
        advanceUntilIdle()
        assertEquals(listOf(2, 3), data.reads)
    }

    // ------------------------------------------------------------------ games

    private fun word(id: Int) = Word(id, "م$id", "م$id", null, Category.NOUN, 100, 80, "", "", "sens$id", null, null, null, false, null)

    @Test
    fun `a game is prepared, played, finished and replayed`() = runTest {
        var cards = mapOf(1 to ReviewCard(1).introduced(true, 10))
        val prepared = ArrayList<Map<Int, ReviewCard>>()
        var records = 0
        val vm = GameViewModel(
            cards = { cards },
            prepare = { before, _ ->
                prepared += before
                listOf(word(1), word(2)) to emptyList()
            },
            submitRecord = {
                records++
                NewRecord.FIRST
            },
            computeDispatcher = dispatcher,
            newRandom = { Random(42) }
        )
        assertNull("being prepared", vm.state.value.preparation)
        advanceUntilIdle()
        val p = vm.state.value.preparation
        assertNotNull(p)
        assertEquals(listOf(1, 2), p!!.words.map { it.id })
        assertEquals(0, p.gameNumber)
        assertFalse(vm.state.value.answered)

        vm.onAnswer()
        assertTrue(vm.state.value.answered)

        // A finished game without a record value does not touch the records.
        vm.finish(GameResult(emptyList(), "2 / 2"))
        assertEquals(0, records)
        assertNull(vm.state.value.newRecord)
        assertEquals("2 / 2", vm.state.value.result?.score)

        // « Rejouer »: a new game, prepared with the cards as they are now.
        cards = cards + (2 to ReviewCard(2).introduced(false, 11))
        vm.replay()
        val s = vm.state.value
        assertEquals(1, s.gameNumber)
        assertNull(s.result)
        assertFalse(s.answered)
        assertEquals(cards, s.cardsBefore)
        advanceUntilIdle()
        assertEquals(1, vm.state.value.preparation?.gameNumber)
        assertEquals(listOf(1, 2), prepared.map { it.size })

        vm.finish(GameResult(emptyList(), "12", recordValue = 12))
        assertEquals(1, records)
        assertEquals(NewRecord.FIRST, vm.state.value.newRecord)
    }
}
