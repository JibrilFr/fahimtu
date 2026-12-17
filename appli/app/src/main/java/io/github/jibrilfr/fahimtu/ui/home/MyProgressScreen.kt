package io.github.jibrilfr.fahimtu.ui.home

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Bookmark
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Upcoming
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.Tab
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.TileGroup
import io.github.jibrilfr.fahimtu.ui.components.TitleBar
import io.github.jibrilfr.fahimtu.ui.theme.LocalAppColors
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.TipIcon
import io.github.jibrilfr.fahimtu.ui.words.WordsTabRequest

/** « Ma progression » screen: what you understand, your goals (80, 90, 95 %) and the detail of the words. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyProgressScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val path = remember(cards) { LearningPath(ctx.database.words, ctx.database.totalOccurrences, cards, ctx.today()) }

    Column(modifier.fillMaxSize()) {
        TitleBar(stringResource(R.string.home_progress_title), onBack = { ctx.nav.close() })
        Column(Modifier.verticalScroll(rememberScrollState()).padding(horizontal = 16.dp).padding(bottom = 32.dp)) {
            // ---------------------------------------------------------------- what you understand
            val understood = remember(path) { path.understood() }
            val seen = remember(path) { path.seen() }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    stringResource(R.string.home_progress_understood, formatPercent(understood)),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold
                )
                UnderstandingBar(understood, seen, settings.goal)
                UnderstandingLegend(understood, seen)
                Text(
                    stringResource(R.string.home_progress_explanation),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // ---------------------------------------------------------------- the goals: 80, 90, 95 %
            Spacer(Modifier.height(16.dp))
            TileGroup(title = stringResource(R.string.home_progress_goals)) {
                listOf(80, 90, 95).forEach { p ->
                    val total = path.wordsInGoal(p)
                    val seenInGoal = total - path.remainingForGoal(p)
                    val yourGoal = p == settings.goal
                    TileRow(
                        stringResource(if (yourGoal) R.string.home_progress_your_goal else R.string.home_progress_goal, p),
                        subtitle = pluralStringResource(R.plurals.home_progress_goal_seen, seenInGoal, seenInGoal, total),
                        highlighted = yourGoal,
                        below = {
                            LinearProgressIndicator(
                                progress = { if (total == 0) 0f else seenInGoal / total.toFloat() },
                                modifier = Modifier.fillMaxWidth().padding(start = 20.dp, end = 20.dp, bottom = 14.dp)
                            )
                        }
                    )
                }
            }
            Spacer(Modifier.height(16.dp))
            TileGroup(title = stringResource(R.string.home_progress_words)) {
                // « Sus » and « En cours » open the Words tab filtered on this status.
                TileRow(
                    stringResource(R.string.home_progress_learned),
                    subtitle = stringResource(R.string.home_progress_learned_text),
                    icon = Icons.Rounded.CheckCircle,
                    iconColor = LocalAppColors.current.success,
                    onClick = {
                        WordsTabRequest.myWords(Status.LEARNED)
                        ctx.nav.closeAll()
                        ctx.nav.tab = Tab.WORDS
                    }
                ) {
                    Text("${path.count(Status.LEARNED)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TileRow(
                    stringResource(R.string.home_progress_learning),
                    subtitle = stringResource(R.string.home_progress_learning_text),
                    icon = Icons.Rounded.Schedule,
                    onClick = {
                        WordsTabRequest.myWords(Status.LEARNING)
                        ctx.nav.closeAll()
                        ctx.nav.tab = Tab.WORDS
                    }
                ) {
                    Text("${path.count(Status.LEARNING)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                TileRow(
                    stringResource(R.string.home_progress_upcoming),
                    subtitle = stringResource(R.string.home_progress_upcoming_text),
                    icon = Icons.Rounded.Upcoming,
                    iconColor = MaterialTheme.colorScheme.tertiary
                ) {
                    Text("${path.count(Status.NEW)}", style = MaterialTheme.typography.titleMedium)
                }
                TileRow(
                    stringResource(R.string.home_progress_kept),
                    subtitle = stringResource(R.string.home_progress_kept_text),
                    icon = Icons.Rounded.Bookmark,
                    onClick = {
                        // The Words tab opens directly on « Mots gardés ».
                        WordsTabRequest.keptWords()
                        ctx.nav.closeAll()
                        ctx.nav.tab = Tab.WORDS
                    }
                ) {
                    Text("${cards.values.count(ReviewCard::kept)}", style = MaterialTheme.typography.titleMedium)
                    Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            // ---------------------------------------------------------------- the starting tip, once done
            // A discreet line to see it again (while it is not done, it is on Home).
            val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
            if (ATTACHED_WORDS_LESSON in lessons) {
                Row(
                    Modifier.fillMaxWidth().padding(top = 8.dp).clip(RoundedCornerShape(20.dp))
                        .clickable(onClickLabel = stringResource(R.string.cd_home_progress_tip_review)) {
                            ctx.nav.open(Screen.AttachedWordsLesson)
                        }
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(TipIcon, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        stringResource(R.string.home_progress_tip),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Icon(
                        Icons.Rounded.Check,
                        stringResource(R.string.cd_home_progress_tip_done),
                        tint = LocalAppColors.current.success,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.home_progress_tip_review),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
            // ---------------------------------------------------------------- week by week
            val activeDays by ctx.progress.activeDays.collectAsStateWithLifecycle()
            val today = ctx.today()
            val streak = LearningPath.streak(activeDays, today)
            Spacer(Modifier.height(16.dp))
            TileGroup(title = stringResource(R.string.home_progress_weeks)) {
                val weeks = (7 downTo 0).map { k ->
                    val start = today - 7 * k - 6
                    cards.values.count { c -> !c.alreadyKnown && c.seenOn != null && c.seenOn in start..(start + 6) }
                }
                val max = (weeks.maxOrNull() ?: 0).coerceAtLeast(1)
                Tile {
                    Row(
                        Modifier.fillMaxWidth().height(120.dp).padding(horizontal = 20.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.Bottom
                    ) {
                        weeks.forEachIndexed { i, n ->
                            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                                if (n > 0) {
                                    Text(
                                        "$n",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                val barColor = if (i == weeks.lastIndex) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.primaryContainer
                                }
                                Box(
                                    Modifier.fillMaxWidth().height((70f * n / max).dp.coerceAtLeast(3.dp)).clip(RoundedCornerShape(6.dp))
                                        .background(barColor)
                                )
                            }
                        }
                    }
                    Text(
                        if (streak >= 1) {
                            pluralStringResource(R.plurals.home_progress_weeks_text_streak, streak, streak)
                        } else {
                            stringResource(R.string.home_progress_weeks_text)
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, bottom = 12.dp)
                    )
                }
            }

            // ---------------------------------------------------------------- the most missed words
            // Only « Pas su » in review count: a quiz mistake, the day the word is discovered, is not forgetting.
            val misses = remember(cards) { ctx.progress.reviewMisses() }
            val hardest = misses.entries.filter { cards[it.key]?.alreadyKnown != true }.sortedByDescending { it.value }.take(8)
            if (hardest.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                TileGroup(title = stringResource(R.string.home_progress_hardest)) {
                    hardest.forEach { (id, n) ->
                        val w = ctx.database.word(id) ?: return@forEach
                        TileRow(
                            w.meaning,
                            subtitle = pluralStringResource(R.plurals.home_progress_missed, n, n),
                            onClick = { ctx.nav.open(Screen.WordSheet(w.id)) }
                        ) {
                            ArabicText(w.arabic, size = 22f)
                        }
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        }
    }
}
