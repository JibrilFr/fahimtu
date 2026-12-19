package io.github.jibrilfr.fahimtu.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.review.HistoryDay
import io.github.jibrilfr.fahimtu.review.SessionHistory
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.SectionTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.games.GameType
import io.github.jibrilfr.fahimtu.ui.games.WordSource
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.words.WordRow
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The days of work, read off the main thread (null while they are read); read again when the progress changes. */
@Composable
private fun rememberHistory(): List<HistoryDay>? {
    val progress = LocalAppContext.current.progress
    val cards by progress.cards.collectAsStateWithLifecycle()
    val days by produceState<List<HistoryDay>?>(null, cards) {
        value = withContext(Dispatchers.IO) { SessionHistory.days(progress.sessionAnswers()) }
    }
    return days
}

/** « Aujourd'hui », « Hier », otherwise the date: « Vendredi 18 décembre ». */
@Composable
private fun dayTitle(day: Long): String {
    val today = LocalAppContext.current.today()
    return when (day) {
        today -> stringResource(R.string.history_today)
        today - 1 -> stringResource(R.string.history_yesterday)
        else -> SessionHistory.dateLabel(day, today).replaceFirstChar(Char::uppercase)
    }
}

/** « 10 nouveaux mots · 8 mots revus ». */
@Composable
private fun daySummary(d: HistoryDay): String = listOfNotNull(
    d.learned.size.takeIf { it > 0 }?.let { pluralText(R.plurals.home_new_words, it, it) },
    d.reviewed.size.takeIf { it > 0 }?.let { pluralText(R.plurals.home_today_reviewed, it, it) }
).joinToString(" · ")

/** The history of the sessions (decision of 19/12/2026): one row per day of work, the latest first. */
@Composable
fun SessionHistoryScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val days = rememberHistory()
    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.history_title), onBack = { ctx.nav.close() })
        if (days != null && days.isEmpty()) {
            Text(
                stringResource(R.string.history_empty),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(32.dp)
            )
        }
        LazyColumn(contentPadding = listPadding(), verticalArrangement = Arrangement.spacedBy(TILE_SPACING)) {
            items(days.orEmpty(), key = { it.day }) { d ->
                TileGroup {
                    TileRow(dayTitle(d.day), subtitle = daySummary(d), onClick = { ctx.nav.open(Screen.HistoryDay(d.day)) }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

/** A day of the history: its words, and « Refaire cette séance », a free training (only the misses change the review). */
@Composable
fun HistoryDayScreen(day: Long, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val d = rememberHistory()?.firstOrNull { it.day == day }
    Column(modifier.fillMaxSize()) {
        TitleBar(dayTitle(day), onBack = { ctx.nav.close() })
        if (d == null) return@Column
        LazyColumn(contentPadding = listPadding(), verticalArrangement = Arrangement.spacedBy(TILE_SPACING)) {
            item {
                Column(Modifier.padding(horizontal = 4.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(daySummary(d), style = MaterialTheme.typography.bodyLarge)
                    Button(
                        onClick = { ctx.nav.open(Screen.Game(GameType.CARDS, WordSource.ofWords(d.words), d.words.size)) },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
                    ) { Text(stringResource(R.string.history_redo), style = MaterialTheme.typography.titleMedium) }
                    Text(
                        stringResource(R.string.history_redo_text),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            listOf(
                R.string.history_missed to d.words.filter { it in d.missed },
                R.string.history_learned to d.learned.filter { it !in d.missed },
                R.string.history_reviewed to d.reviewed.filter { it !in d.missed }
            ).filter { it.second.isNotEmpty() }.forEach { (title, ids) ->
                item { SectionTitle(stringResource(title)) }
                items(ids.mapNotNull { ctx.database.word(it) }, key = { it.id }) { w ->
                    WordRow(w, ctx.progress.card(w.id).let { cards[w.id] ?: it }, onClick = { ctx.nav.open(Screen.WordSheet(w.id)) })
                }
            }
        }
    }
}

@Composable
private fun listPadding() = PaddingValues(
    start = 16.dp,
    end = 16.dp,
    top = 4.dp,
    bottom = WindowInsets.safeDrawing.asPaddingValues().calculateBottomPadding() + 24.dp
)
