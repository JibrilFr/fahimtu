package io.github.jibrilfr.fahimtu.ui.words

import androidx.annotation.StringRes
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.createSavedStateHandle
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.IndexedWord
import io.github.jibrilfr.fahimtu.data.ProgressStore
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.review.ReviewCard
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** [KEPT_RECENTLY] is only offered for kept words: it is the only sort by date added. */
internal enum class SortOrder(@StringRes val labelRes: Int) {
    FREQUENCY(R.string.words_sort_frequency),
    ARABIC(R.string.words_sort_arabic),
    MEANING(R.string.words_sort_meaning),
    RECENTLY_SEEN(R.string.words_sort_recently_seen),
    KEPT_RECENTLY(R.string.words_sort_kept_recently)
}

/** [explanationRes]: the info bubble shown under the selector when the choice is touched. */
internal enum class WordSelection(@StringRes val labelRes: Int, @StringRes val explanationRes: Int) {
    MY_WORDS(R.string.words_selection_my_words, R.string.words_selection_my_words_explanation),
    KEPT_WORDS(R.string.words_selection_kept, R.string.words_selection_kept_explanation),
    ALL(R.string.words_selection_all, R.string.words_selection_all_explanation)
}

/** Everything that decides the list shown. */
internal data class ListCriteria(
    val query: String = "",
    val selection: WordSelection = WordSelection.MY_WORDS,
    val status: Status? = null,
    val category: Category? = null,
    val theme: String? = null,
    val sort: SortOrder = SortOrder.FREQUENCY
) {
    val hasFilters: Boolean get() = status != null || category != null || theme != null
}

/** The list to show. Off the main thread: the search goes through the 4,805 words. */
internal fun computeList(index: List<IndexedWord>, cards: Map<Int, ReviewCard>, answerTimes: Map<Int, Long>, k: ListCriteria): List<Word> {
    // The search always looks in the whole dictionary.
    if (k.query.isNotBlank()) return WordSearch.search(index, k.query)
    val kept = index.filter { i ->
        val w = i.word
        val c = cards[w.id]
        val inSelection = when (k.selection) {
            WordSelection.MY_WORDS -> c != null && (c.seen || c.kept)
            WordSelection.KEPT_WORDS -> c?.kept == true
            WordSelection.ALL -> true
        }
        inSelection && (k.status == null || (c?.status ?: Status.NEW) == k.status) &&
            (k.category == null || w.category == k.category) && (k.theme == null || w.theme == k.theme)
    }
    val sorted = when (k.sort) {
        SortOrder.FREQUENCY -> kept // the index already follows frequency (identifier = rank)

        SortOrder.ARABIC -> kept.sortedBy { it.arabicKey }

        SortOrder.MEANING -> kept.sortedBy { it.meaningKey }

        // The day first, then, for words of the same day, the time of the last answer (or of « Je le connais
        // déjà »: a word marked as known without being answered also comes up first).
        SortOrder.RECENTLY_SEEN -> {
            val keys = kept.associate { i -> i.word.id to (cards[i.word.id]?.recentlySeenKeys(answerTimes[i.word.id]) ?: (-1L to -1L)) }
            kept.sortedWith(
                compareByDescending<IndexedWord> { keys.getValue(it.word.id).first }.thenByDescending { keys.getValue(it.word.id).second }
            )
        }

        SortOrder.KEPT_RECENTLY -> kept.sortedByDescending { cards[it.word.id]?.keptAt ?: -1 }
    }
    return sorted.map { it.word }
}

/** What the Words tab needs from the data (word database and progress). The tests replace it with a fake. */
interface WordsData {
    val words: List<Word>
    val searchIndexReady: Boolean

    /** Built on first use (a few hundred milliseconds): read it off the main thread when it is not ready. */
    val searchIndex: List<IndexedWord>
    val cards: StateFlow<Map<Int, ReviewCard>>
    val lastAnswerTimes: Map<Int, Long>
}

/** The real data of the app. */
class AppWordsData(private val database: WordDatabase, private val progress: ProgressStore) : WordsData {
    override val words get() = database.words
    override val searchIndexReady get() = database.searchIndexReady
    override val searchIndex get() = database.searchIndex
    override val cards get() = progress.cards
    override val lastAnswerTimes get() = progress.lastAnswerTimes
}

/** Everything the Words tab shows, apart from the text of the search field ([WordsViewModel.query]). */
internal data class WordsUiState(
    val criteria: ListCriteria = ListCriteria(),
    /** The list shown, null while it is computed for the first time. */
    val list: List<Word>? = null,
    /** The criteria that gave [list] (to scroll back to the top when they change, and only then). */
    val listCriteria: ListCriteria? = null,
    /** The themes offered in the filter: only those that exist for the chosen category. */
    val themes: List<String> = emptyList()
) {
    val selection get() = criteria.selection
    val status get() = criteria.status
    val category get() = criteria.category
    val theme get() = criteria.theme
    val sort get() = criteria.sort

    /** The sorts offered: « Gardés récemment » only for the kept words. */
    val sorts: List<SortOrder> get() = SortOrder.entries.filter { it != SortOrder.KEPT_RECENTLY || selection == WordSelection.KEPT_WORDS }
}

/**
 * Words tab (specification, §7): the search, the selection (« Mes mots », « Mots gardés », « Tous »), the filters, the
 * sort, and the list they give, computed in the background.
 *
 * One per activity: the tab finds its choices and its list again when coming back to it. They are also kept in the
 * [SavedStateHandle]: when Android closes the app in the background, the tab comes back as it was.
 *
 * [computeDispatcher]: where the list is computed (the tests give theirs).
 */
internal class WordsViewModel(
    private val data: WordsData,
    private val handle: SavedStateHandle,
    private val computeDispatcher: CoroutineDispatcher = Dispatchers.Default
) : ViewModel() {
    /**
     * The text of the search field. A Compose state rather than a flow: the field must see each letter at once
     * (a delayed value moves the cursor or loses letters). The list follows it, with a short pause.
     */
    var query by mutableStateOf(handle.get<String>(KEY_QUERY) ?: "")
        private set

    private val criteria = MutableStateFlow(
        ListCriteria(
            query = query.trim(),
            selection = handle.get<WordSelection>(KEY_SELECTION) ?: WordSelection.MY_WORDS,
            status = handle.get<Status>(KEY_STATUS),
            category = handle.get<Category>(KEY_CATEGORY),
            theme = handle.get<String>(KEY_THEME),
            sort = handle.get<SortOrder>(KEY_SORT) ?: SortOrder.FREQUENCY
        )
    )

    private val mutableState = MutableStateFlow(
        criteria.value.let { k ->
            // First display: direct computation if the words are ready (a few milliseconds), to find the position again.
            val list = if (data.searchIndexReady) computeList(data.searchIndex, data.cards.value, data.lastAnswerTimes, k) else null
            WordsUiState(k, list, if (list != null) k else null, themesFor(k.category, k.theme))
        }
    )
    val state: StateFlow<WordsUiState> = mutableState.asStateFlow()

    init {
        viewModelScope.launch {
            combine(criteria, data.cards) { k, cards -> k to cards }.collectLatest { (k, cards) ->
                // Typing stays smooth: we wait for a short pause after the last letter.
                if (k.query.isNotEmpty() && mutableState.value.list != null) delay(TYPING_DELAY_MS)
                val answerTimes = data.lastAnswerTimes
                val list = withContext(computeDispatcher) { computeList(data.searchIndex, cards, answerTimes, k) }
                mutableState.update { it.copy(list = list, listCriteria = k) }
            }
        }
    }

    private fun themesFor(category: Category?, theme: String?): List<String> =
        (data.words.filter { category == null || it.category == category }.mapNotNull { it.theme } + listOfNotNull(theme))
            .distinct().sorted()

    /** Changes the criteria, saves them and recomputes the themes offered. */
    private fun change(f: (ListCriteria) -> ListCriteria) {
        val k = f(criteria.value)
        criteria.value = k
        handle[KEY_SELECTION] = k.selection
        handle[KEY_STATUS] = k.status
        handle[KEY_CATEGORY] = k.category
        handle[KEY_THEME] = k.theme
        handle[KEY_SORT] = k.sort
        mutableState.update { it.copy(criteria = k, themes = themesFor(k.category, k.theme)) }
    }

    fun onQueryChange(text: String) {
        query = text
        handle[KEY_QUERY] = text
        if (criteria.value.query != text.trim()) change { it.copy(query = text.trim()) }
    }

    /** « Mes mots », « Mots gardés » or « Tous ». The sort by date kept only exists for the kept words. */
    fun select(selection: WordSelection) = change {
        val keptSortLost = it.sort == SortOrder.KEPT_RECENTLY && selection != WordSelection.KEPT_WORDS
        it.copy(selection = selection, sort = if (keptSortLost) SortOrder.FREQUENCY else it.sort)
    }

    fun setStatus(status: Status?) = change { it.copy(status = status) }

    fun setCategory(category: Category?) = change { it.copy(category = category) }

    fun setTheme(theme: String?) = change { it.copy(theme = theme) }

    fun setSort(sort: SortOrder) = change { it.copy(sort = sort) }

    fun clearFilters() = change { it.copy(status = null, category = null, theme = null) }

    /** Opening requested by another screen (« Mots gardés » tile of My progress): no search, no filter. */
    fun open(selection: WordSelection, status: Status?) {
        onQueryChange("")
        clearFilters()
        select(selection)
        setStatus(status)
    }

    companion object {
        /** Pause after the last letter typed before searching: typing stays smooth. */
        const val TYPING_DELAY_MS = 180L

        // Keys of the saved state (they only live while Android keeps the app in the background).
        private const val KEY_QUERY = "query"
        private const val KEY_SELECTION = "selection"
        private const val KEY_STATUS = "status"
        private const val KEY_CATEGORY = "category"
        private const val KEY_THEME = "theme"
        private const val KEY_SORT = "sort"

        fun factory(app: FahimtuApp): ViewModelProvider.Factory = viewModelFactory {
            initializer { WordsViewModel(AppWordsData(app.readyDatabase, app.progress), createSavedStateHandle()) }
        }
    }
}
