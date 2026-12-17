package io.github.jibrilfr.fahimtu.ui.home

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.onLongClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.ScrollToTopEffect
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.LocalBottomPadding
import io.github.jibrilfr.fahimtu.ui.components.LongPressMenu
import io.github.jibrilfr.fahimtu.ui.components.ScreenTitle
import io.github.jibrilfr.fahimtu.ui.components.TILE_SPACING
import io.github.jibrilfr.fahimtu.ui.components.UpdateCard
import io.github.jibrilfr.fahimtu.ui.components.WindowBounds
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.TipBadge
import io.github.jibrilfr.fahimtu.ui.words.TipIcon
import kotlinx.coroutines.launch

/**
 * Home (specification, §6): progress, session of the day, next new words. The tip « Les petits mots collés » is no
 * longer here (decision of 17/12/2026 in the evening): it is offered before the first session, then in the Words tab.
 */
@Composable
fun HomeScreen(modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val cards by ctx.progress.cards.collectAsStateWithLifecycle()
    val activeDays by ctx.progress.activeDays.collectAsStateWithLifecycle()
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val today = ctx.today()
    val path = remember(cards, today) { LearningPath(ctx.database.words, ctx.database.totalOccurrences, cards, today) }

    val understood = remember(path) { path.understood() }
    val seen = remember(path) { path.seen() }
    val remaining = remember(path, settings.goal) { path.remainingForGoal(settings.goal) }
    val toReview = remember(path) { path.dueWords().size }
    val learnedToday = path.learnedToday()
    val queue = remember(path) { path.newWordQueue() }
    // No more new words announced than there are left to learn.
    val newToday = (settings.pace - learnedToday).coerceAtLeast(0).coerceAtMost(queue.size)
    val streak = LearningPath.streak(activeDays, today)

    val scroll = rememberScrollState()
    ScrollToTopEffect { scroll.animateScrollTo(0) }

    val coroutines = rememberCoroutineScope()

    // The top margin stays outside the scrolling area: the content no longer goes under the clock.
    Column(
        modifier.fillMaxSize().statusBarsPadding().verticalScroll(scroll)
            .padding(horizontal = 16.dp).padding(top = 16.dp, bottom = LocalBottomPadding.current)
    ) {
        // ---------------------------------------------------------------- header
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f).padding(start = 4.dp)) {
                ScreenTitle(stringResource(R.string.home_title))
                if (streak >= 2) {
                    Text(
                        pluralStringResource(R.plurals.home_streak, streak, streak),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            // During any download (sounds or new version), on the left of the gear.
            DownloadButton(onShowUpdate = { coroutines.launch { scroll.animateScrollTo(0) } })
            IconButton(onClick = { ctx.nav.open(Screen.Settings) }) {
                Icon(Icons.Rounded.Settings, stringResource(R.string.cd_home_settings))
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---------------------------------------------------------------- new version on GitHub, at the very top
        UpdateCard(settings.checkForUpdates)

        // ---------------------------------------------------------------- progress: what you understand, what you have seen
        Column(
            Modifier.fillMaxWidth().clip(RoundedCornerShape(32.dp)).background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(onClickLabel = stringResource(R.string.cd_home_open_progress), role = Role.Button) {
                    ctx.nav.open(Screen.MyProgress)
                }
                .padding(start = 24.dp, end = 16.dp, top = 18.dp, bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    stringResource(R.string.home_understand),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                // Makes it visible that the card can be touched.
                Text(
                    stringResource(R.string.home_my_progress),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Icon(
                    Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                    null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp)
                )
            }
            Row(verticalAlignment = Alignment.Bottom, modifier = Modifier.padding(end = 8.dp)) {
                Text(
                    stringResource(R.string.home_percent, formatPercent(understood)),
                    fontSize = 64.sp,
                    lineHeight = 64.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-2).sp,
                    maxLines = 1
                )
                Spacer(Modifier.width(10.dp))
                Text(
                    stringResource(R.string.home_of_quran_words),
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f).padding(bottom = 8.dp)
                )
            }
            Column(Modifier.padding(end = 8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                UnderstandingBar(understood, seen, settings.goal)
                UnderstandingLegend(understood, seen)
                Text(
                    goalSentence(settings.goal, understood, remaining),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(16.dp))

        // ---------------------------------------------------------------- session of the day: the big pill of the mock-up
        val nothingToDo = toReview == 0 && newToday == 0
        Row(
            // Flexible height: with a large font, the pill grows instead of being cut.
            Modifier.fillMaxWidth().heightIn(min = 80.dp).clip(RoundedCornerShape(40.dp)).background(MaterialTheme.colorScheme.primary)
                .clickable(onClickLabel = stringResource(R.string.cd_home_start_session), role = Role.Button) {
                    ctx.nav.open(Screen.Session(if (nothingToDo) SessionType.LEARN else SessionType.ALL))
                }
                .padding(start = 26.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(Modifier.weight(1f)) {
                Text(
                    when {
                        nothingToDo -> stringResource(R.string.home_session_done)
                        toReview > 0 && newToday == 0 -> stringResource(R.string.home_session_review)
                        else -> stringResource(R.string.home_session_today)
                    },
                    fontSize = 20.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onPrimary
                )
                Text(
                    when {
                        nothingToDo && queue.isEmpty() -> stringResource(R.string.home_session_all_seen)

                        nothingToDo -> stringResource(R.string.common_five_more)

                        else -> listOfNotNull(
                            toReview.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_session_to_review, it, it) },
                            newToday.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_new_words, it, it) },
                            // Non-breaking spaces (in the resource): « environ 7 min » is not cut before « min ».
                            stringResource(R.string.home_session_duration, LearningPath.durationMinutes(toReview, newToday))
                        ).joinToString(" · ")
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onPrimary
                )
            }
            Spacer(Modifier.width(8.dp))
            Box(
                Modifier.size(52.dp).clip(CircleShape).background(MaterialTheme.colorScheme.onPrimary),
                contentAlignment = Alignment.Center
            ) { Icon(Icons.Rounded.PlayArrow, null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(30.dp)) }
        }
        if (!nothingToDo && toReview > 0 && newToday > 0) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.REVIEW)) }) {
                    Text(stringResource(R.string.home_only_review))
                }
                Text("·")
                TextButton(onClick = { ctx.nav.open(Screen.Session(SessionType.LEARN)) }) {
                    Text(stringResource(R.string.home_only_learn))
                }
            }
        } else {
            Spacer(Modifier.height(12.dp))
        }

        // ---------------------------------------------------------------- summary of the day
        val reviewedToday = cards.values.count { it.lastReviewDay == today && it.seenOn != today }
        if (reviewedToday + learnedToday > 0) {
            Text(
                stringResource(
                    R.string.home_today_summary,
                    listOfNotNull(
                        reviewedToday.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_today_reviewed, it, it) },
                        learnedToday.takeIf { it > 0 }?.let { pluralStringResource(R.plurals.home_new_words, it, it) }
                    ).joinToString(" · ")
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                textAlign = TextAlign.Center
            )
        }

        // ---------------------------------------------------------------- learning to read Arabic
        if (!settings.alphabetKnown && !settings.alphabetTab) AlphabetCard()

        // ---------------------------------------------------------------- next new words, as spaced tiles
        if (queue.isNotEmpty()) {
            // With a large font, the counter goes under the title instead of cutting it into two lines.
            @OptIn(ExperimentalLayoutApi::class)
            FlowRow(
                Modifier.fillMaxWidth().padding(top = 4.dp, bottom = 8.dp, start = 4.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                itemVerticalAlignment = Alignment.Bottom
            ) {
                Text(
                    stringResource(R.string.home_next_words),
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.padding(end = 12.dp)
                )
                Text(
                    stringResource(R.string.home_next_words_today, learnedToday, settings.pace),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)),
                verticalArrangement = Arrangement.spacedBy(TILE_SPACING)
            ) {
                queue.take(5).forEach { w -> NextWordTile(w, kept = cards[w.id]?.kept == true) }
            }
        }
    }
}
