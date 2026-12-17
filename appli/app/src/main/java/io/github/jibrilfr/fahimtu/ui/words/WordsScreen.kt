package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.IndexedWord
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.components.FloatingSearch
import io.github.jibrilfr.fahimtu.ui.components.InfoBubble
import io.github.jibrilfr.fahimtu.ui.components.InlineSearchField
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.rememberFloatingSearchState
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.pluralForm
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** [KEPT_RECENTLY] is only offered for kept words: it is the only sort by date added. */
private enum class SortOrder(val label: String) {
    FREQUENCY("fréquence"),
    ARABIC("alphabet arabe"),
    MEANING("sens (A → Z)"),
    RECENTLY_SEEN("vus récemment"),
    KEPT_RECENTLY("gardés récemment")
}

/** [explanation]: the info bubble shown under the selector when the choice is touched. */
internal enum class WordSelection(val label: String, val explanation: String) {
    MY_WORDS("Mes mots", "Les mots que tu as déjà vus en séance ou appris, et tes mots gardés."),
    KEPT_WORDS("Mots gardés", "Les mots que tu as gardés avec le marque-page, même s’ils ne sont pas encore appris."),
    ALL("Tous", "Tous les mots du Coran, y compris ceux que tu n’as pas encore vus.")
}

/**
 * Request from another screen: open the Words tab on a given selection.
 * For example the « Mots gardés » tile of My progress: `WordsTabRequest.keptWords()`, then switch to the Words tab.
 */
object WordsTabRequest {
    internal var selection by mutableStateOf<WordSelection?>(null)
    internal var status: Status? = null

    /** The Words tab will open on the kept words, without search or filter. */
    fun keptWords() {
        status = null
        selection = WordSelection.KEPT_WORDS
    }

    /** The Words tab will open on « Mes mots », filtered on this status (« Sus » and « En cours » tiles of My progress). */
    fun myWords(s: Status) {
        status = s
        selection = WordSelection.MY_WORDS
    }
}

/** Pause after the last letter typed before searching: typing stays smooth. */
private const val TYPING_DELAY_MS = 180L

/** Everything that decides the list shown. */
private data class ListCriteria(
    val query: String,
    val selection: WordSelection,
    val status: Status?,
    val category: Category?,
    val theme: String?,
    val sort: SortOrder
) {
    val hasFilters: Boolean get() = status != null || category != null || theme != null
}

/** The list to show. Off the main thread: the search goes through the 4,805 words. */
private fun computeList(index: List<IndexedWord>, cards: Map<Int, ReviewCard>, answerTimes: Map<Int, Long>, k: ListCriteria): List<Word> {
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

/** Words tab: the dictionary (specification, §7). */
@Composable
fun WordsScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    var query by rememberSaveable { mutableStateOf("") }
    var selection by rememberSaveable { mutableStateOf(WordSelection.MY_WORDS) }
    var status by rememberSaveable { mutableStateOf<Status?>(null) }
    var category by rememberSaveable { mutableStateOf<Category?>(null) }
    var theme by rememberSaveable { mutableStateOf<String?>(null) }
    var sort by rememberSaveable { mutableStateOf(SortOrder.FREQUENCY) }
    val listState = rememberLazyListState()
    val focus = LocalFocusManager.current
    val search = rememberFloatingSearchState()
    val hazeState = rememberHazeState()
    val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
    // The selector choice whose info bubble is shown (null: none).
    var bubble by remember { mutableStateOf<WordSelection?>(null) }

    fun select(s: WordSelection) {
        selection = s
        if (sort == SortOrder.KEPT_RECENTLY && s != WordSelection.KEPT_WORDS) sort = SortOrder.FREQUENCY
    }

    fun clearFilters() {
        status = null
        category = null
        theme = null
    }

    // Opening requested by another screen (« Mots gardés » tile of My progress).
    val request = WordsTabRequest.selection
    LaunchedEffect(request) {
        if (request != null) {
            query = ""
            clearFilters()
            select(request)
            status = WordsTabRequest.status
            WordsTabRequest.status = null
            WordsTabRequest.selection = null
        }
    }
    // Touching the Words tab while already on it: back to the top of the list.
    ScrollToTopEffect { listState.animateScrollToItem(0) }

    // The badge of the Words tab counts the kept words not looked at yet: seeing them resets it
    // (also for a word kept while already looking at « Mots gardés »).
    val unseenKept = remember(cards, ctx.keptSeenUntil) { ctx.unseenKeptCount(cards) }
    val keptCount = remember(cards) { cards.values.count { it.kept } }
    LaunchedEffect(selection, unseenKept) { if (selection == WordSelection.KEPT_WORDS) ctx.markKeptWordsSeen() }

    // ------------------------------------------------------------ the list, computed in the background
    val criteria = ListCriteria(query.trim(), selection, status, category, theme, sort)
    var list by remember {
        // First display: direct computation if the words are ready (a few milliseconds), to find the position again.
        mutableStateOf(
            if (ctx.database.searchIndexReady) {
                computeList(ctx.database.searchIndex, cards, ctx.progress.lastAnswerTimes, criteria)
            } else {
                null
            }
        )
    }
    var shownCriteria by rememberSaveable { mutableStateOf<String?>(null) }
    LaunchedEffect(criteria, cards) {
        if (criteria.query.isNotEmpty() && list != null) delay(TYPING_DELAY_MS)
        val answerTimes = ctx.progress.lastAnswerTimes
        val newList = withContext(Dispatchers.Default) { computeList(ctx.database.searchIndex, cards, answerTimes, criteria) }
        list = newList
        // New search or new filters: back to the top (just under the field when the floating search is unfolded).
        // A kept or reviewed word does not move the list.
        val signature = criteria.toString()
        val target = search.scrollTarget(SEARCH_INDEX)
        if (shownCriteria != null && shownCriteria != signature &&
            (listState.firstVisibleItemIndex != target || listState.firstVisibleItemScrollOffset > 0)
        ) {
            listState.scrollToItem(target)
        }
        shownCriteria = signature
    }
    // The info bubble closes as soon as the list moves, or when the selector disappears (search).
    LaunchedEffect(listState.isScrollInProgress, query.isBlank()) {
        if (listState.isScrollInProgress || query.isNotBlank()) bubble = null
    }

    val themes = remember(ctx.database, category, theme) {
        // Only the themes that exist for the chosen category (themes are mostly set on nouns).
        (ctx.database.words.filter { category == null || it.category == category }.mapNotNull { it.theme } + listOfNotNull(theme))
            .distinct().sorted()
    }
    val sorts = SortOrder.entries.filter { it != SortOrder.KEPT_RECENTLY || selection == WordSelection.KEPT_WORDS }
    val colors = LocalAppColors.current

    Box(modifier.fillMaxSize().statusBarsPadding()) {
        LazyColumn(
            Modifier.fillMaxSize().hazeSource(hazeState),
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current)
        ) {
            item(key = "titre") { ScreenTitle("Mots", Modifier.padding(start = 4.dp, top = 16.dp, bottom = 12.dp)) }
            // The search field scrolls with the list, at its normal size (decision of 17/12/2026): once it is out of the
            // screen, the round glass button takes over (see FloatingSearch below).
            item(key = SEARCH_KEY) {
                InlineSearchField(search, query, { query = it }, SEARCH_PLACEHOLDER, Modifier.padding(bottom = 16.dp))
            }
            if (query.isBlank()) {
                // Explains the number badge of the Words tab: kept words not looked at yet.
                if (unseenKept > 0 && selection != WordSelection.KEPT_WORDS) {
                    item(key = "gardes_non_vus") {
                        KeptWordsBanner(unseenKept) { select(WordSelection.KEPT_WORDS) }
                    }
                }
                item(key = "selection") {
                    Box {
                        // Common height: if a label wraps (small screen, large font), the whole row grows and the
                        // three choices keep the same height, text centered.
                        SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            WordSelection.entries.forEachIndexed { i, s ->
                                // « Mots gardés (2) »: the number of kept words. The non-breaking space keeps « (2) »
                                // next to « gardés » when the label wraps.
                                val label = if (s == WordSelection.KEPT_WORDS && keptCount > 0) "${s.label}\u00A0($keptCount)" else s.label
                                SegmentedButton(
                                    selected = selection == s,
                                    onClick = {
                                        focus.clearFocus()
                                        select(s)
                                        bubble = s
                                    },
                                    shape = SegmentedButtonDefaults.itemShape(i, WordSelection.entries.size),
                                    modifier = Modifier.fillMaxHeight()
                                    // Check mark on the active choice, like the other selectors of the app.
                                ) { Text(label, textAlign = TextAlign.Center, maxLines = 3) }
                            }
                        }
                        // The explanation of the touched choice, just below, the arrow in the middle of that choice.
                        val n = WordSelection.entries.size
                        InfoBubble(
                            text = bubble?.explanation,
                            pointer = ((bubble?.ordinal ?: 0) * 2 + 1) / (2f * n),
                            onDismiss = { bubble = null }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                }
                item(key = "filtres") {
                    // A single row of chips, which scrolls sideways if it overflows (fade on the edge).
                    ScrollingChipRow(Modifier.padding(bottom = 8.dp)) {
                        MenuChip(
                            title = "Statut",
                            options = listOf(Status.LEARNED.label, Status.LEARNING.label),
                            selected = when (status) {
                                Status.LEARNED -> 0
                                Status.LEARNING -> 1
                                else -> null
                            },
                            onSelect = { i ->
                                status = when (i) {
                                    0 -> Status.LEARNED
                                    1 -> Status.LEARNING
                                    else -> null
                                }
                            },
                            allLabel = "Tous les statuts",
                            header = "« Su » : retenu au moins trois semaines, ou déjà connu. « En cours » : en train d’être appris."
                        )
                        MenuChip(
                            title = "Nature",
                            options = Category.entries.map { it.plural },
                            selected = category?.ordinal,
                            onSelect = { i -> category = i?.let { Category.entries[it] } },
                            allLabel = "Toutes les natures",
                            dots = Category.entries.map { colors.categoryColor(it) },
                            header = "La couleur de l’arabe montre la nature du mot."
                        )
                        MenuChip(
                            title = "Thème",
                            options = themes,
                            selected = theme?.let { themes.indexOf(it) }?.takeIf { it >= 0 },
                            onSelect = { i -> theme = i?.let { themes[it] } },
                            allLabel = "Tous les thèmes"
                        )
                        MenuChip(
                            title = "Tri",
                            // The default sort (frequency) is not shown: the chip stays short.
                            label = if (sort == SortOrder.FREQUENCY) "Tri" else "Tri : ${sort.label}",
                            options = sorts.map { it.label },
                            selected = sorts.indexOf(sort),
                            onSelect = { i -> sort = sorts[i ?: 0] },
                            header = "Trier par"
                        )
                    }
                }
                // The tip « Les petits mots collés », as long as it is neither done nor declined.
                if (isTipTileShown(lessons)) {
                    item(key = "astuce") {
                        AttachedWordsTipTile(onOpen = { ctx.nav.open(Screen.AttachedWordsLesson) }, Modifier.padding(bottom = 12.dp))
                    }
                }
            } else {
                list?.takeIf { it.isNotEmpty() }?.let { l ->
                    item(key = "nombre") {
                        Text(
                            if (l.size >= WordSearch.MAX_RESULTS) {
                                "Les ${l.size} premiers mots trouvés"
                            } else {
                                "${countLabel(l.size, "mot")} ${pluralForm(l.size, "trouvé")}"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp)
                        )
                    }
                }
            }
            val l = list
            if (l != null && l.isEmpty()) {
                item(key = "vide") {
                    when {
                        query.isNotBlank() -> EmptyMessage("Aucun mot ne correspond à « ${query.trim()} ».")

                        criteria.hasFilters -> EmptyMessage("Aucun mot pour ces filtres.", "Retirer les filtres") { clearFilters() }

                        selection == WordSelection.KEPT_WORDS ->
                            EmptyMessage("Tu n’as encore gardé aucun mot. Touche « Garder » sur la fiche d’un mot pour le retrouver ici.")

                        selection == WordSelection.MY_WORDS ->
                            EmptyMessage(
                                "Tu n’as encore vu aucun mot. Lance ta première séance depuis l’Accueil, ou regarde « Tous les mots »."
                            )

                        else -> EmptyMessage("Aucun mot.")
                    }
                }
            }
            if (l != null) {
                items(l, key = { it.id }) { w ->
                    WordRow(w, cards[w.id] ?: ReviewCard(w.id), onClick = { ctx.nav.open(Screen.WordSheet(w.id)) })
                }
            }
        }
        FloatingSearch(
            search,
            listState,
            SEARCH_KEY,
            SEARCH_INDEX,
            query,
            { query = it },
            SEARCH_PLACEHOLDER,
            hazeState,
            Modifier.align(Alignment.TopEnd)
        )
    }
}

/** The key and the place, in the list, of the search field (after the title). */
private const val SEARCH_KEY = "recherche"
private const val SEARCH_INDEX = 1

private const val SEARCH_PLACEHOLDER = "Français, phonétique ou arabe"

/**
 * « 2 mots gardés depuis ta dernière visite · Voir »: explains the number badge of the Words tab.
 * Touching it opens « Mots gardés », which resets the badge.
 */
@Composable
private fun KeptWordsBanner(count: Int, onShow: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Row(
        Modifier.fillMaxWidth().padding(bottom = 12.dp).clip(RoundedCornerShape(20.dp)).background(c.primaryContainer)
            .clickable(onClickLabel = "Voir les mots gardés", role = Role.Button, onClick = onShow)
            .padding(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.Bookmark, null, tint = c.onPrimaryContainer, modifier = Modifier.size(20.dp))
        Spacer(Modifier.width(12.dp))
        Text(
            "${countLabel(count, "mot gardé", "mots gardés")} depuis ta dernière visite",
            style = MaterialTheme.typography.bodyMedium,
            color = c.onPrimaryContainer,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(12.dp))
        Text("Voir", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold, color = c.primary)
    }
}

@Composable
private fun EmptyMessage(text: String, action: String? = null, onAction: () -> Unit = {}) {
    Column(Modifier.fillMaxWidth().padding(vertical = 32.dp, horizontal = 8.dp)) {
        Text(text, color = MaterialTheme.colorScheme.onSurfaceVariant)
        if (action != null) TextButton(onClick = onAction, Modifier.padding(top = 8.dp)) { Text(action) }
    }
}
