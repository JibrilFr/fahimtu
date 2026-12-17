package io.github.jibrilfr.fahimtu.ui.words

import androidx.lifecycle.SavedStateHandle
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.IndexedWord
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.review.ReviewCard
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Before
import org.junit.Test

/** The Words tab (WordsViewModel): selection, filters, sort, search and saved state, with fake data. */
@OptIn(ExperimentalCoroutinesApi::class)
class WordsViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() = Dispatchers.setMain(dispatcher)

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun word(id: Int, meaning: String, category: Category = Category.NOUN, theme: String? = null) = Word(
        id, "م$id", "م$id", null, category, 1000 - id, 80, "", "", meaning, theme, null, null, false, null
    )

    private val words = listOf(
        word(1, "Allah (Dieu)", Category.PROPER_NOUN),
        word(2, "dire", Category.VERB),
        word(3, "terre, pays", theme = "nature"),
        word(4, "livre, écrit", theme = "religion"),
        word(5, "jardin, paradis", theme = "nature"),
        word(6, "venir", Category.VERB)
    )

    private class FakeData(override val words: List<Word>, cards: Map<Int, ReviewCard>) : WordsData {
        override val searchIndexReady = true
        override val searchIndex: List<IndexedWord> = WordSearch.index(words)
        override val cards = MutableStateFlow(cards)
        override val lastAnswerTimes: Map<Int, Long> = emptyMap()
    }

    /** Words 2, 3 and 5 are seen; 4 and 6 are kept (6 after 4); 3 is learned. */
    private fun data() = FakeData(
        words,
        mapOf(
            2 to ReviewCard(2).introduced(true, 100),
            3 to ReviewCard(3, alreadyKnown = true),
            5 to ReviewCard(5).introduced(false, 100),
            4 to ReviewCard(4, keptAt = 1_000),
            6 to ReviewCard(6, keptAt = 2_000)
        )
    )

    private fun ids(vm: WordsViewModel) = vm.state.value.list?.map { it.id }

    @Test
    fun `my words are the seen and kept words, by frequency`() = runTest {
        val vm = WordsViewModel(data(), SavedStateHandle(), dispatcher)
        // Computed at once when the words are ready: the list keeps its position.
        assertEquals(listOf(2, 3, 4, 5, 6), ids(vm))
        advanceUntilIdle()
        assertEquals(listOf(2, 3, 4, 5, 6), ids(vm))
        assertEquals(vm.state.value.criteria, vm.state.value.listCriteria)
    }

    @Test
    fun `filters and sorts narrow the list`() = runTest {
        val vm = WordsViewModel(data(), SavedStateHandle(), dispatcher)
        vm.select(WordSelection.ALL)
        vm.setCategory(Category.NOUN)
        advanceUntilIdle()
        assertEquals(listOf(3, 4, 5), ids(vm))
        assertEquals(listOf("nature", "religion"), vm.state.value.themes)

        vm.setTheme("nature")
        vm.setSort(SortOrder.MEANING)
        advanceUntilIdle()
        assertEquals(listOf(5, 3), ids(vm))

        vm.setTheme(null)
        vm.setStatus(Status.LEARNED)
        advanceUntilIdle()
        assertEquals(listOf(3), ids(vm))

        vm.clearFilters()
        advanceUntilIdle()
        assertEquals(6, ids(vm)?.size)
        assertEquals(SortOrder.MEANING, vm.state.value.sort)
    }

    @Test
    fun `the sort by date kept only exists for the kept words`() = runTest {
        val vm = WordsViewModel(data(), SavedStateHandle(), dispatcher)
        assertEquals(SortOrder.entries - SortOrder.KEPT_RECENTLY, vm.state.value.sorts)
        vm.select(WordSelection.KEPT_WORDS)
        vm.setSort(SortOrder.KEPT_RECENTLY)
        advanceUntilIdle()
        assertEquals(listOf(6, 4), ids(vm))
        assertEquals(SortOrder.entries, vm.state.value.sorts)

        vm.select(WordSelection.MY_WORDS)
        assertEquals(SortOrder.FREQUENCY, vm.state.value.sort)
    }

    @Test
    fun `the search waits for a pause in the typing, then looks in the whole dictionary`() = runTest {
        val vm = WordsViewModel(data(), SavedStateHandle(), dispatcher)
        advanceUntilIdle()
        vm.onQueryChange("venir ")
        assertEquals("venir ", vm.query)
        advanceTimeBy(WordsViewModel.TYPING_DELAY_MS - 10)
        assertEquals("the list does not change while typing", listOf(2, 3, 4, 5, 6), ids(vm))
        advanceUntilIdle()
        assertEquals(listOf(6), ids(vm))
        assertEquals("venir", vm.state.value.listCriteria?.query)
    }

    @Test
    fun `a newly kept word enters my words`() = runTest {
        val d = data()
        val vm = WordsViewModel(d, SavedStateHandle(), dispatcher)
        advanceUntilIdle()
        d.cards.value += 1 to ReviewCard(1, keptAt = 3_000)
        advanceUntilIdle()
        assertEquals(listOf(1, 2, 3, 4, 5, 6), ids(vm))
    }

    @Test
    fun `the choices survive the closing of the app by Android`() = runTest {
        val handle = SavedStateHandle()
        val first = WordsViewModel(data(), handle, dispatcher)
        first.select(WordSelection.KEPT_WORDS)
        first.setSort(SortOrder.KEPT_RECENTLY)
        first.onQueryChange("dire")

        val again = WordsViewModel(data(), handle, dispatcher)
        assertEquals("dire", again.query)
        assertEquals(WordSelection.KEPT_WORDS, again.state.value.selection)
        assertEquals(SortOrder.KEPT_RECENTLY, again.state.value.sort)
        assertEquals(listOf(2), ids(again))
    }

    @Test
    fun `an opening from another screen clears the search and the filters`() = runTest {
        val vm = WordsViewModel(data(), SavedStateHandle(), dispatcher)
        vm.onQueryChange("terre")
        vm.setCategory(Category.VERB)
        vm.open(WordSelection.MY_WORDS, Status.LEARNING)
        advanceUntilIdle()
        assertEquals("", vm.query)
        assertNull(vm.state.value.category)
        assertEquals(listOf(2, 5), ids(vm))
    }
}
