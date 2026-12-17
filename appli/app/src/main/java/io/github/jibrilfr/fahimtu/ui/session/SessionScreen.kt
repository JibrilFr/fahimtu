package io.github.jibrilfr.fahimtu.ui.session

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.CardFront
import io.github.jibrilfr.fahimtu.ui.components.CardShape
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.RecallButtons
import io.github.jibrilfr.fahimtu.ui.components.WordCardContent
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_TIP_DECLINED
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsTipIntro
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsTipOffer

/** A session (specification, §6): the reviews as cards, then the new words with their quiz. */
@Composable
fun SessionScreen(type: SessionType, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current

    // What the session will contain, computed once when it opens.
    val plan = remember {
        val today = ctx.today()
        val path = LearningPath(ctx.database.words, ctx.database.totalOccurrences, ctx.progress.cards.value, today)
        val pace = ctx.settings.current.pace
        val remaining = (pace - path.learnedToday()).coerceAtLeast(0)
        val reviews = if (type == SessionType.LEARN) emptyList() else path.dueWords().map { it.id }
        val newWords = when (type) {
            SessionType.REVIEW -> emptyList()

            // « Seulement apprendre » when the goal of the day is reached: « Encore 5 mots ».
            SessionType.LEARN -> path.newWordQueue().take(if (remaining > 0) remaining else 5).map { it.id }

            SessionType.ALL -> path.newWordQueue().take(remaining).map { it.id }
        }
        reviews to newWords
    }

    val state = remember { SessionState(ctx, plan.first, plan.second) }

    // The tip « Les petits mots collés », offered before the first session (decision of 17/12/2026 in the evening):
    // « La faire maintenant » opens it on top of the session, which starts once it is closed.
    var tipIntro by remember {
        mutableStateOf(AttachedWordsTipOffer.shouldOffer(ctx.progress.lessons.value, ctx.settings.current, ctx.today()))
    }
    if (tipIntro) {
        val laterMessage = stringResource(R.string.session_tip_later)
        val neverMessage = stringResource(R.string.session_tip_never)
        AttachedWordsTipIntro(
            onNow = {
                tipIntro = false
                ctx.nav.open(Screen.AttachedWordsLesson)
            },
            onLater = {
                tipIntro = false
                ctx.settings.update { AttachedWordsTipOffer.postponed(it, ctx.today()) }
                ctx.showMessage(laterMessage)
            },
            onNever = {
                tipIntro = false
                ctx.progress.markLessonDone(ATTACHED_WORDS_TIP_DECLINED)
                ctx.showMessage(neverMessage)
            },
            onClose = { ctx.nav.close() },
            modifier = modifier
        )
        return
    }

    // Leaving in the middle of a group would lose the words introduced but not yet quizzed: we ask first.
    var confirmStop by remember { mutableStateOf(false) }
    val leave: () -> Unit = {
        if (state.unsavedWords > 0) {
            confirmStop = true
        } else {
            ctx.nav.close()
        }
    }
    BackHandler(enabled = state.unsavedWords > 0) { confirmStop = true }
    if (confirmStop) {
        AlertDialog(
            onDismissRequest = { confirmStop = false },
            title = { Text(stringResource(R.string.session_stop_title)) },
            text = {
                val n = state.unsavedWords
                val saved = state.savedWords
                // Without the number when there is only one word (« le dernier mot »): two texts rather than a plural.
                val unsaved = if (n > 1) {
                    stringResource(R.string.session_stop_unsaved_many, n)
                } else {
                    stringResource(R.string.session_stop_unsaved_one)
                }
                val savedText = when {
                    saved == 0 -> null
                    saved == 1 -> stringResource(R.string.session_stop_saved_one)
                    else -> stringResource(R.string.session_stop_saved_many, saved)
                }
                Text(savedText?.let { stringResource(R.string.session_stop_text_with_saved, unsaved, it) } ?: unsaved)
            },
            // Material order: the confirming action (« Arrêter ») on the right, « Continuer » on the left.
            confirmButton = {
                TextButton(onClick = {
                    confirmStop = false
                    ctx.nav.close()
                }) { Text(stringResource(R.string.common_stop)) }
            },
            dismissButton = { TextButton(onClick = { confirmStop = false }) { Text(stringResource(R.string.session_stop_dismiss)) } }
        )
    }

    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        // ---------------------------------------------------------------- top bar: close + progress
        Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp, vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = leave) { Icon(Icons.Rounded.Close, stringResource(R.string.cd_common_stop_session)) }
            SessionProgressBar(state.progress, Modifier.weight(1f).padding(horizontal = 8.dp))
            // A single counter, the one of what is being done right now.
            Text(
                when (val s = state.step) {
                    is Step.Card -> stringResource(
                        R.string.session_counter_review,
                        (state.cardsDone + 1).coerceAtMost(state.totalCards),
                        state.totalCards
                    )

                    is Step.NewWord -> stringResource(R.string.session_counter_new_word, s.number, s.total)

                    is Step.Quiz -> stringResource(R.string.session_counter_question, s.number, s.total)

                    Step.End -> ""
                },
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(end = 12.dp)
            )
        }
        AnimatedContent(
            targetState = state.step,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(120)) },
            modifier = Modifier.weight(1f),
            label = "step"
        ) { s ->
            when (s) {
                is Step.Card -> key(s) { ReviewCardStep(s, state) }
                is Step.NewWord -> NewWordStep(s, state)
                is Step.Quiz -> QuizStep(s, state)
                Step.End -> SessionEnd(state)
            }
        }
    }
}

// ====================================================================== review card

@Composable
private fun ReviewCardStep(s: Step.Card, state: SessionState) {
    val ctx = LocalAppContext.current
    val wordId = s.wordId
    // The example verse of the session (not the same verse twice for two words).
    val word = ctx.database.word(wordId)?.let { it.copy(example = state.exampleFor(wordId)) } ?: return
    var flipped by remember(wordId) { mutableStateOf(false) }
    // A touch too fast after the card changed (double tap on « Su ») does not flip the card.
    val flip: () -> Unit = {
        if (state.canFlip(s)) {
            flipped = true
        }
    }
    val rotation by animateFloatAsState(if (flipped) 180f else 0f, tween(420), label = "flip")
    val card = ctx.progress.card(wordId)
    val today = ctx.today()
    val badge = card.status.label
    val neutral = MaterialTheme.colorScheme.onSurface

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp)
                .graphicsLayer {
                    rotationY = rotation
                    cameraDistance = 14f * density
                }
                .clip(CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    enabled = !flipped,
                    onClickLabel = stringResource(R.string.cd_session_show_answer)
                ) { flip() },
            contentAlignment = Alignment.Center
        ) {
            if (rotation <= 90f) {
                CardFront(
                    { ArabicText(word.arabic, size = 72f, color = neutral, lineHeightFactor = 1.4f) },
                    stringResource(R.string.session_card_prompt),
                    wordId,
                    badge
                )
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    WordCardContent(
                        word,
                        badge,
                        onKnowAlready = { state.markKnownOnCard(s) },
                        arabicColor = neutral
                    )
                }
            }
        }
        if (!flipped) {
            Button(onClick = flip, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text(stringResource(R.string.common_show_answer), style = MaterialTheme.typography.titleMedium)
            }
        } else {
            val days = card.daysIfKnown(today)
            RecallButtons(
                stringResource(R.string.session_recall_soon),
                if (days <= 1) {
                    stringResource(R.string.session_recall_tomorrow)
                } else {
                    pluralStringResource(R.plurals.session_recall_in_days, days, days)
                },
                onDontKnow = { state.answerCard(s, false) },
                onKnow = { state.answerCard(s, true) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

// ====================================================================== new words: introduction

@Composable
private fun NewWordStep(s: Step.NewWord, state: SessionState) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(s.wordId)?.let { it.copy(example = state.exampleFor(s.wordId)) } ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (s.announcedCount != null) {
            Text(
                pluralStringResource(R.plurals.session_announcement, s.announcedCount, s.announcedCount),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp)
            )
        }
        Box(
            Modifier.weight(1f).fillMaxWidth().padding(vertical = 8.dp).clip(CardShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh)
        ) {
            WordCardContent(
                word,
                stringResource(R.string.session_new_word_badge),
                onKnowAlready = { state.markKnownOnNewWord(s) },
                arabicColor = MaterialTheme.colorScheme.onSurface
            )
        }
        Button(onClick = { state.nextAfterNewWord(s) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(
                stringResource(if (s.lastInGroup) R.string.session_to_quiz else R.string.common_next),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

// ====================================================================== new words: quiz

@Composable
private fun QuizStep(s: Step.Quiz, state: SessionState) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(s.question.wordId) ?: return
    val display = LocalDisplayOptions.current
    var chosen by remember(s) { mutableStateOf<Int?>(null) }

    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.session_quiz_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(top = 16.dp)
            )
            Spacer(Modifier.height(16.dp))
            ArabicText(word.arabic, size = 56f, color = MaterialTheme.colorScheme.onSurface)
            // The phonetics only appear with the correction; their room is kept so that nothing jumps.
            if (display.phonetics) {
                Text(
                    if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(if (chosen != null) 1f else 0f)
                )
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(R.string.session_quiz_question), style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(20.dp))
            s.question.choices.forEach { c ->
                val choiceState = when {
                    chosen == null -> AnswerState.NEUTRAL
                    c.id == word.id -> AnswerState.CORRECT
                    c.id == chosen -> AnswerState.WRONG
                    else -> AnswerState.DIMMED
                }
                AnswerChoice(c.meaning, choiceState, onClick = { if (state.answerQuiz(s, c.id)) chosen = c.id })
            }
            chosen?.let { AnswerVerdict(it == word.id, word.meaning) }
            Spacer(Modifier.height(12.dp))
        }
        if (chosen != null) {
            Button(onClick = { state.nextQuestion(s) }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text(stringResource(R.string.common_next), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// ====================================================================== end

@Composable
private fun SessionEnd(state: SessionState) {
    val ctx = LocalAppContext.current
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reminderOn = stringResource(R.string.session_reminder_on)
    val reminderDenied = stringResource(R.string.session_reminder_denied)
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        ctx.settings.update { it.copy(reminderEnabled = ok, reminderOffered = true) }
        Reminder.schedule(context)
        ctx.showMessage(if (ok) reminderOn else reminderDenied)
    }

    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        ArabicText("أَحْسَنْتَ", size = 48f, color = MaterialTheme.colorScheme.primary)
        Text(
            stringResource(R.string.session_end_title),
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(12.dp))
        val lines = buildList {
            if (state.learnedCount > 0) add(pluralStringResource(R.plurals.session_end_learned, state.learnedCount, state.learnedCount))
            if (state.reviewedCount > 0) add(pluralStringResource(R.plurals.session_end_reviewed, state.reviewedCount, state.reviewedCount))
            if (state.missed.isNotEmpty()) add(stringResource(R.string.session_end_to_rework, state.missed.size))
        }
        Text(
            if (lines.isEmpty()) stringResource(R.string.session_end_nothing) else lines.joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(32.dp))

        // The reminder is offered only once, at the end of the first session.
        if (!settings.reminderOffered) {
            Column(
                Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp)).background(MaterialTheme.colorScheme.secondaryContainer).padding(
                    20.dp
                )
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.NotificationsActive, null, tint = MaterialTheme.colorScheme.onSecondaryContainer)
                    Spacer(Modifier.width(12.dp))
                    Text(
                        stringResource(R.string.session_reminder_title),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSecondaryContainer
                    )
                }
                Text(
                    stringResource(R.string.session_reminder_text),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.padding(vertical = 8.dp)
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = {
                        if (Build.VERSION.SDK_INT >= 33 && !Reminder.notificationsAllowed(context)) {
                            permission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        } else {
                            ctx.settings.update { it.copy(reminderEnabled = true, reminderOffered = true) }
                            Reminder.schedule(context)
                            ctx.showMessage(reminderOn)
                        }
                    }) { Text(stringResource(R.string.session_reminder_yes)) }
                    TextButton(onClick = { ctx.settings.update { it.copy(reminderOffered = true) } }) {
                        Text(stringResource(R.string.session_reminder_no))
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        // The missed words, to review: each one opens its sheet.
        if (state.missed.isNotEmpty()) {
            Text(
                stringResource(R.string.common_to_review),
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.fillMaxWidth()
            )
            Text(
                stringResource(R.string.session_end_missed_explanation),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(bottom = 4.dp)
            )
            val openSheet = stringResource(R.string.cd_common_open_sheet)
            state.missed.mapNotNull { ctx.database.word(it) }.forEach { w ->
                Row(
                    Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                        .clickable(onClickLabel = openSheet) { ctx.nav.open(Screen.WordSheet(w.id)) }
                        .padding(vertical = 6.dp, horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    ArabicText(w.arabic, size = 24f, modifier = Modifier.width(96.dp))
                    Spacer(Modifier.width(12.dp))
                    Text(w.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        // Goal of the day not reached yet: we offer to finish it; otherwise « Encore 5 mots ? ».
        val remaining = remember(state.learnedCount) {
            val today = ctx.today()
            (settings.pace - ctx.progress.cards.value.values.count { !it.alreadyKnown && it.seenOn == today }).coerceAtLeast(0)
        }
        val wordsLeft = remember(state.learnedCount) { state.hasWordsLeft() }
        if (wordsLeft) {
            Button(
                onClick = { state.learnMore(if (remaining > 0) remaining else 5) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                Text(
                    if (remaining > 0) {
                        pluralStringResource(R.plurals.session_end_continue, remaining, remaining)
                    } else {
                        stringResource(R.string.common_five_more)
                    },
                    style = MaterialTheme.typography.titleMedium
                )
            }
        } else {
            Text(
                stringResource(R.string.session_end_all_discovered),
                style = MaterialTheme.typography.titleMedium,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
        TextButton(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.session_end_back_home))
        }
    }
}
