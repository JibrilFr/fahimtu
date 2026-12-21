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
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.reminder.Reminder
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.CardFront
import io.github.jibrilfr.fahimtu.ui.components.CardShape
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.QuestionPhonetic
import io.github.jibrilfr.fahimtu.ui.components.RecallButtons
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.WordCardContent
import io.github.jibrilfr.fahimtu.ui.components.basePhonetic
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_TIP_DECLINED
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsTipIntro
import io.github.jibrilfr.fahimtu.ui.words.PieceQuestion
import io.github.jibrilfr.fahimtu.ui.words.rememberExample

/** A session (specification, §6): the reviews as cards, then the new words with their quiz. */
@Composable
fun SessionScreen(
    type: SessionType,
    modifier: Modifier = Modifier,
    viewModel: SessionViewModel = viewModel(factory = SessionViewModel.factory(LocalAppContext.current.app, type))
) {
    val state by viewModel.state.collectAsStateWithLifecycle()

    val ctx = LocalAppContext.current
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val intro = state.intro
    // The first time, just before the first new word: how it goes.
    val explanationDue = state.step is Step.NewWord && NEW_WORDS_EXPLANATION !in settings.gameRulesSeen
    if (intro != null || explanationDue) {
        SessionIntroScreen(
            intro,
            state,
            onLessonOpen = { viewModel.onLessonOpened() },
            onStart = { viewModel.closeIntro() },
            modifier = modifier
        )
        return
    }

    val markedKnown = stringResource(R.string.common_marked_known)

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

                    is Step.Reminder -> stringResource(R.string.session_counter_reminder)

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
                is Step.Card -> key(s) {
                    ReviewCardStep(
                        s,
                        example = viewModel.exampleFor(s.wordId),
                        canFlip = { viewModel.canFlip(s) },
                        onKnowAlready = { viewModel.markKnownOnCard(s)?.let { undo -> ctx.showMessage(markedKnown, undo) } },
                        onAnswer = { known -> viewModel.answerCard(s, known) }
                    )
                }

                is Step.NewWord -> NewWordStep(
                    s,
                    example = viewModel.exampleFor(s.wordId),
                    onKnowAlready = { viewModel.markKnownOnNewWord(s)?.let { undo -> ctx.showMessage(markedKnown, undo) } },
                    onNext = { viewModel.nextAfterNewWord(s) }
                )

                is Step.Quiz -> QuizStep(s, onAnswer = { id -> viewModel.answerQuiz(s, id) }, onNext = { viewModel.nextQuestion(s) })

                is Step.Reminder -> ReminderStep(s, onNext = { viewModel.closeReminder(s) })

                Step.End -> SessionEnd(
                    state,
                    hasWordsLeft = { viewModel.hasWordsLeft() },
                    remainingToday = { pace -> viewModel.remainingToday(pace) },
                    onLearnMore = { n -> viewModel.learnMore(n) }
                )
            }
        }
    }
}

/** Before the cards: a mini-lesson to do, then « Maintenant, ta séance du jour ». Null: how the new words go, the first time. */
@Composable
private fun SessionIntroScreen(
    intro: SessionIntro?,
    state: SessionUiState,
    onLessonOpen: () -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    when (intro) {
        null -> NewWordsExplanation(
            state.newWordsTotal,
            onStart = { ctx.settings.update { it.copy(gameRulesSeen = it.gameRulesSeen + NEW_WORDS_EXPLANATION) } },
            onClose = { ctx.nav.close() },
            modifier = modifier
        )

        is SessionIntro.LessonOffer -> {
            val laterMessage = stringResource(R.string.session_tip_later)
            val neverMessage = stringResource(R.string.session_tip_never)
            AttachedWordsTipIntro(
                intro.lesson,
                onNow = {
                    onLessonOpen()
                    ctx.nav.open(Screen.AttachedWordsMiniLesson(intro.lesson.number))
                },
                onLater = {
                    onStart()
                    ctx.settings.update { AttachedWordsPath.postponed(it, ctx.today()) }
                    ctx.showMessage(laterMessage)
                },
                onNever = {
                    onStart()
                    ctx.progress.markLessonDone(ATTACHED_WORDS_TIP_DECLINED)
                    ctx.showMessage(neverMessage)
                },
                onClose = { ctx.nav.close() },
                modifier = modifier
            )
        }

        is SessionIntro.Ready -> {
            val lessons by ctx.progress.lessons.collectAsStateWithLifecycle()
            SessionReady(
                lessonDone = AttachedWordsPath.isDone(intro.lesson, lessons),
                reviews = state.totalCards,
                newWords = state.newWordsTotal,
                onStart = onStart,
                onLater = { ctx.nav.close() },
                modifier = modifier
            )
        }
    }
}

// ====================================================================== review card

@Composable
private fun ReviewCardStep(
    s: Step.Card,
    example: String?,
    canFlip: () -> Boolean,
    onKnowAlready: () -> Unit,
    onAnswer: (known: Boolean) -> Unit
) {
    val ctx = LocalAppContext.current
    val wordId = s.wordId
    // The example verse of the session (not the same verse twice for two words).
    val word = ctx.database.word(wordId)?.copy(example = example) ?: return
    var flipped by remember(wordId) { mutableStateOf(false) }
    // A touch too fast after the card changed (double tap on « Su ») does not flip the card.
    val flip: () -> Unit = {
        if (canFlip()) {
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
                    {
                        ArabicText(word.arabic, size = 72f, color = neutral, lineHeightFactor = 1.4f)
                        QuestionPhonetic(word)
                    },
                    stringResource(R.string.session_card_prompt),
                    wordId,
                    badge
                )
            } else {
                Box(Modifier.fillMaxSize().graphicsLayer { rotationY = 180f }) {
                    WordCardContent(
                        word,
                        badge,
                        onKnowAlready = onKnowAlready,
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
                    pluralText(R.plurals.session_recall_in_days, days, days)
                },
                onDontKnow = { onAnswer(false) },
                onKnow = { onAnswer(true) },
                modifier = Modifier.padding(bottom = 8.dp)
            )
        }
    }
}

// ====================================================================== new words: introduction

@Composable
private fun NewWordStep(s: Step.NewWord, example: String?, onKnowAlready: () -> Unit, onNext: () -> Unit) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(s.wordId)?.copy(example = example) ?: return
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        if (s.announcedCount != null) {
            Text(
                pluralText(R.plurals.session_announcement, s.announcedCount, s.announcedCount),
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
                onKnowAlready = onKnowAlready,
                arabicColor = MaterialTheme.colorScheme.onSurface
            )
        }
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(
                stringResource(if (s.lastInGroup) R.string.session_to_quiz else R.string.common_next),
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

// ====================================================================== new words: quiz

@Composable
private fun QuizStep(s: Step.Quiz, onAnswer: (chosenWordId: Int) -> Boolean, onNext: () -> Unit) {
    val ctx = LocalAppContext.current
    val word = ctx.database.word(s.question.wordId) ?: return
    val display = LocalDisplayOptions.current
    var chosen by remember(s) { mutableStateOf<Int?>(null) }
    val haptics = rememberAppHaptics()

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
            // The phonetics only appear with the correction (except with « Toujours »); their room is kept: nothing jumps.
            if (display.phonetics) {
                Text(
                    if (display.academicPhonetics) word.academicPhonetic else word.frenchPhonetic,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.alpha(if (chosen != null || display.phoneticsOnQuestions) 1f else 0f)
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
                AnswerChoice(c.meaning, choiceState, onClick = {
                    if (onAnswer(c.id)) {
                        chosen = c.id
                        haptics.answer(c.id == word.id)
                    }
                })
            }
            chosen?.let { AnswerVerdict(it == word.id, word.meaning) }
            Spacer(Modifier.height(12.dp))
        }
        if (chosen != null) {
            Button(onClick = onNext, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text(stringResource(R.string.common_next), style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

// ====================================================================== a small attached word to remember

@Composable
private fun ReminderStep(s: Step.Reminder, onNext: () -> Unit) {
    val word = rememberExample(s.piece)
    var answered by remember(s) { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                stringResource(R.string.session_reminder_piece_title),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(vertical = 16.dp)
            )
            word?.let { PieceQuestion(s.piece, it, seed = s.piece.key.hashCode() + 1L, onAnswer = { answered = true }) }
        }
        Button(onClick = onNext, enabled = answered, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
            Text(stringResource(R.string.common_next), style = MaterialTheme.typography.titleMedium)
        }
    }
}

// ====================================================================== end

@Composable
private fun SessionEnd(
    state: SessionUiState,
    hasWordsLeft: () -> Boolean,
    remainingToday: (pace: Int) -> Int,
    onLearnMore: (n: Int) -> Unit
) {
    val ctx = LocalAppContext.current
    val settings by ctx.settings.settings.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val reminderOn = stringResource(R.string.session_reminder_on)
    val reminderDenied = stringResource(R.string.session_reminder_denied)
    val haptics = rememberAppHaptics()
    LaunchedEffect(Unit) { if (state.savedWords > 0) haptics.success() }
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
            if (state.learnedCount > 0) add(pluralText(R.plurals.session_end_learned, state.learnedCount, state.learnedCount))
            if (state.reviewedCount > 0) add(pluralText(R.plurals.session_end_reviewed, state.reviewedCount, state.reviewedCount))
            if (state.missed.isNotEmpty()) add(stringResource(R.string.session_end_to_rework, state.missed.size))
        }
        Text(
            if (lines.isEmpty()) stringResource(R.string.session_end_nothing) else lines.joinToString(" · "),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (state.learnedCount > 0) {
            Text(
                pluralText(R.plurals.session_end_tomorrow, state.learnedCount, state.learnedCount),
                style = MaterialTheme.typography.bodyLarge,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 12.dp)
            )
        }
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
                    Column(Modifier.width(96.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        ArabicText(w.arabic, size = 24f)
                        SmallPhonetic(basePhonetic(w))
                    }
                    Spacer(Modifier.width(12.dp))
                    Text(w.meaning, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                }
            }
            Spacer(Modifier.height(24.dp))
        }
        // Goal of the day not reached yet: we offer to finish it; otherwise « Encore 5 mots ? ».
        val remaining = remember(state.learnedCount) { remainingToday(settings.pace) }
        val wordsLeft = remember(state.learnedCount) { hasWordsLeft() }
        if (wordsLeft) {
            Button(
                onClick = { onLearnMore(if (remaining > 0) remaining else 5) },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)
            ) {
                Text(
                    if (remaining > 0) {
                        pluralText(R.plurals.session_end_continue, remaining, remaining)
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
