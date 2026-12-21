package io.github.jibrilfr.fahimtu.ui.words

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Verse
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.components.basePhonetic
import io.github.jibrilfr.fahimtu.ui.pluralText
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
private class LoadedVerses(val verses: List<Verse>, val total: Int?)

/**
 * All the verses where a word appears. They are loaded off the main thread, in batches added at the bottom of the
 * list: each card arrives whole, nothing jumps.
 */
@Composable
fun VersesScreen(wordId: Int, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(wordId) ?: return
    val translation = ctx.settings.current.translation.source
    val state by produceState(LoadedVerses(emptyList(), null), wordId, translation) {
        // A verse where the word appears twice is shown only once (first place highlighted).
        val references = withContext(Dispatchers.IO) { ctx.database.occurrences(wordId).distinctBy { it.surah to it.verse } }
        val loaded = ArrayList<Verse>(references.size)
        value = LoadedVerses(emptyList(), references.size)
        references.chunked(30).forEach { batch ->
            loaded += withContext(Dispatchers.IO) { batch.map { ctx.database.verse(it, translation) } }
            value = LoadedVerses(loaded.toList(), references.size)
        }
    }
    // Position recorded continuously: « Revenir » (after « Ouvrir dans le Coran ») reopens the list on the same verse.
    val screen = remember(wordId) { Screen.Verses(wordId) }
    val listState = rememberLazyListState()
    val toRestore = remember(screen) { ctx.pendingScrollPositions.remove(screen) }
    var restored by remember(screen) { mutableStateOf(toRestore == null) }
    LaunchedEffect(screen) {
        snapshotFlow { listState.firstVisibleItemIndex * 100_000 + listState.firstVisibleItemScrollOffset.coerceAtMost(99_999) }
            .collect { if (restored) ctx.scrollPositions[screen] = it }
    }
    DisposableEffect(screen) { onDispose { ctx.scrollPositions.remove(screen) } }
    // The verses arrive in batches: we wait until the one we were on is loaded.
    val ready = toRestore != null && !restored && state.verses.size >= toRestore / 100_000
    LaunchedEffect(ready) {
        if (ready && toRestore != null) {
            listState.scrollToItem(toRestore / 100_000, toRestore % 100_000)
            restored = true
        }
    }
    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.words_verses_title), onBack = { ctx.nav.close() })
        LazyColumn(
            state = listState,
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, bottom = LocalBottomPadding.current),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "titre") { VersesHeader(word, state.total) }
            items(state.verses, key = { "${it.reference.surah}:${it.reference.verse}" }) { v ->
                VerseCard(
                    v.reference,
                    verse = v,
                    openable = true,
                    wordId = wordId,
                    background = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }
            val total = state.total
            if (total == null || state.verses.size < total) {
                item(key = "chargement") {
                    Box(Modifier.fillMaxWidth().padding(24.dp), contentAlignment = Alignment.Center) { CircularProgressIndicator() }
                }
            }
        }
    }
}

/** The word in large, its meaning, and the number of verses, each on its own line (Arabic does not mix with French). */
@Composable
private fun VersesHeader(word: Word, total: Int?) {
    Column(
        Modifier.fillMaxWidth().padding(bottom = 8.dp).semantics(mergeDescendants = true) { heading() },
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ArabicText(word.arabic, size = 40f, lineHeightFactor = 1.6f)
        SmallPhonetic(basePhonetic(word), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.words_verses_meaning, word.meaning),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Text(
            if (total != null) {
                pluralText(R.plurals.words_verses_count, total, total)
            } else {
                stringResource(R.string.words_verses_searching)
            },
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
