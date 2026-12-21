package io.github.jibrilfr.fahimtu.ui.games

import androidx.annotation.StringRes
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LARGE_SOUND_BUTTON_SIZE
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.Pronunciation
import io.github.jibrilfr.fahimtu.ui.components.QuestionPhonetic
import io.github.jibrilfr.fahimtu.ui.components.SmallPhonetic
import io.github.jibrilfr.fahimtu.ui.components.SoundState
import io.github.jibrilfr.fahimtu.ui.components.WordSoundCircle
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.components.rememberFormPhonetic
import io.github.jibrilfr.fahimtu.ui.components.soundState
import io.github.jibrilfr.fahimtu.ui.quran.ColoredWord
import io.github.jibrilfr.fahimtu.ui.quran.PartTiles
import io.github.jibrilfr.fahimtu.ui.quran.loadVerseWord
import io.github.jibrilfr.fahimtu.ui.words.VerseCard
import io.github.jibrilfr.fahimtu.ui.words.rememberVerse
import kotlin.random.Random
import kotlinx.coroutines.delay

/** What a question shows. */
sealed interface QuestionPrompt {
    data class Arabic(val text: String) : QuestionPrompt

    data class French(val text: String) : QuestionPrompt

    data class Verse(val reference: Reference) : QuestionPrompt

    data class Sound(val wordId: Int) : QuestionPrompt
}

/** A detail shown with the correction of a question. */
sealed interface QuestionNote {
    /** « Le mot montré était son pluriel. » */
    data object Plural : QuestionNote

    /** « La forme montrée : présent, ils. » ([description]: as stored in the word database). */
    data class VerbForm(val description: String) : QuestionNote

    /** « Racine ك ت ب : écrire. » */
    data class Root(val letters: String, val meaning: String?) : QuestionNote
}

/**
 * A 4-choice question. [instruction]: the question asked (string resource). [note]: a detail shown with the correction.
 * [choiceWordIds]: for choices in Arabic, the word of each choice (its phonetics and its sound).
 * [direction]: for a game that mixes several kinds of questions, which one this is (« Arabe → français »), shown above.
 */
data class GameQuestion(
    val wordId: Int,
    @StringRes val instruction: Int,
    val prompt: QuestionPrompt,
    val choices: List<String>,
    val arabicChoices: Boolean,
    val correctIndex: Int,
    val note: QuestionNote? = null,
    val choiceWordIds: List<Int>? = null,
    @StringRes val direction: Int? = null
)

/**
 * Common engine of the 4-choice games: Quiz, Mot en contexte, Racines, Écoute, Pluriels, Formes.
 * Nothing moves above the choices after the answer: the correction comes below, and the Suivant button
 * has its place reserved from the start (greyed out until the user answers).
 */
@Composable
fun MultipleChoiceGame(
    game: GameType,
    questions: List<GameQuestion>,
    onAnswer: (WordResult) -> Unit,
    onFinish: (GameResult) -> Unit,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val display = LocalDisplayOptions.current
    val haptics = rememberAppHaptics()
    val resources = LocalResources.current
    var index by remember(questions) { mutableIntStateOf(0) }
    var selected by remember(questions) { mutableStateOf<Int?>(null) }
    val results = remember(questions) { mutableStateListOf<WordResult>() }
    val diskVersion by ctx.downloads.diskVersion.collectAsStateWithLifecycle()

    if (questions.isEmpty()) {
        EmptyGame(game.title, onQuit, modifier)
        return
    }
    val q = questions[index]
    val word = ctx.database.word(q.wordId)
    // Each question starts again from the top.
    val scrollState = remember(questions, index) { ScrollState(0) }
    // The choices in Arabic: their phonetics (depending on the setting) and, if the pack is there, their sound.
    val choiceWords = remember(q) { q.choiceWordIds?.map { ctx.database.word(it) } }
    val choiceSounds = remember(q, diskVersion) { q.choiceWordIds?.map { ctx.soundState(it) == SoundState.AVAILABLE } }
    val progress = (index + if (selected != null) 1 else 0) / questions.size.toFloat()

    GameFrame(game.title, progress, onQuit, modifier, trailing = stringResource(R.string.games_counter, index + 1, questions.size)) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(scrollState), horizontalAlignment = Alignment.CenterHorizontally) {
            Spacer(Modifier.height(12.dp))
            q.direction?.let {
                Text(stringResource(it), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            }
            when (val prompt = q.prompt) {
                is QuestionPrompt.Arabic -> {
                    ArabicText(prompt.text, size = 56f)
                    // Under a plural or a verb form, its pronunciation is computed from the vowelled text.
                    if (word != null && word.arabic == prompt.text) {
                        QuestionPhonetic(word)
                    } else {
                        SmallPhonetic(
                            rememberFormPhonetic(prompt.text, pause = true),
                            onQuestion = true,
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                }

                is QuestionPrompt.French -> Text(
                    prompt.text,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.SemiBold,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.padding(vertical = 16.dp)
                )

                // The translation of the verse only comes with the correction, under the choices (otherwise
                // everything would move down).
                is QuestionPrompt.Verse -> VerseCard(prompt.reference, arabicSize = 24f, withTranslation = false)

                is QuestionPrompt.Sound -> {
                    // The Écoute game: the sound is the question, so it plays even with « Lire les sons
                    // automatiquement » off. Only the word: with those around it, one could not tell which one to guess.
                    LaunchedEffect(index) { ctx.playWord(prompt.wordId, wordOnly = true) }
                    WordSoundCircle(
                        prompt.wordId,
                        stringResource(R.string.cd_common_listen_again),
                        Modifier.padding(8.dp),
                        size = LARGE_SOUND_BUTTON_SIZE,
                        wordOnly = true
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(stringResource(q.instruction), style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            q.choices.forEachIndexed { i, text ->
                val state = when {
                    selected == null -> ChoiceState.NEUTRAL
                    i == q.correctIndex -> ChoiceState.CORRECT
                    i == selected -> ChoiceState.WRONG
                    else -> ChoiceState.DIMMED
                }
                val choiceWord = choiceWords?.getOrNull(i)
                val phonetic = choiceWord?.takeIf { display.phonetics }
                    ?.let { if (display.academicPhonetics) it.academicPhonetic else it.frenchPhonetic }
                val hasSound = choiceSounds?.getOrNull(i) == true && choiceWord != null
                val listenLabel = stringResource(R.string.cd_games_listen_choice)
                ChoiceButton(
                    text,
                    q.arabicChoices,
                    state,
                    subtitle = phonetic,
                    trailingContent = if (hasSound) {
                        { WordSoundCircle(choiceWord.id, listenLabel) }
                    } else {
                        null
                    },
                    onClick = {
                        selected = i
                        haptics.answer(i == q.correctIndex)
                        val r = WordResult(q.wordId, i == q.correctIndex)
                        results.add(r)
                        onAnswer(r)
                    }
                )
            }
            // The correction, under the choices: the word, its pronunciation (with the sound) and its meaning. It
            // scrolls into view as soon as it appears (otherwise it stays below the edge of the screen).
            if (selected != null && word != null) {
                val bringIntoView = remember(q) { BringIntoViewRequester() }
                Correction(q, word, Modifier.bringIntoViewRequester(bringIntoView))
                LaunchedEffect(q) {
                    // One frame for the correction (and the translation of the verse) to take its place.
                    withFrameNanos { }
                    delay(150)
                    bringIntoView.bringIntoView()
                }
            }
            Spacer(Modifier.height(8.dp))
        }
        // At the bottom: the message (✓ or ✗) and the Suivant button, at a fixed place.
        val s = selected
        Column(Modifier.fillMaxWidth().padding(top = 8.dp, bottom = 8.dp)) {
            Column(Modifier.fillMaxWidth().heightIn(min = 30.dp)) {
                if (s != null) {
                    val correct = s == q.correctIndex
                    AnswerMessage(
                        correct,
                        when {
                            correct -> stringResource(R.string.games_answer_right)
                            q.arabicChoices -> stringResource(R.string.games_answer_missed_arabic)
                            else -> stringResource(R.string.games_answer_missed, q.choices[q.correctIndex])
                        }
                    )
                }
            }
            Button(
                onClick = {
                    if (index + 1 < questions.size) {
                        index++
                        selected = null
                    } else {
                        onFinish(
                            GameResult(
                                results.toList(),
                                resources.getString(R.string.games_counter, results.count { it.correct }, questions.size),
                                detail = resources.getString(R.string.games_quiz_detail)
                            )
                        )
                    }
                },
                enabled = s != null,
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(top = 4.dp)
            ) {
                Text(
                    stringResource(if (index + 1 < questions.size) R.string.common_next else R.string.games_see_result),
                    style = MaterialTheme.typography.titleMedium
                )
            }
        }
    }
}

/** The correction of a question: the base word (said as such if it was shown in another form). */
@Composable
private fun Correction(q: GameQuestion, word: Word, modifier: Modifier = Modifier) {
    val prompt = q.prompt
    // In a verse, a plural or a verb form, the word shown is not the base word: we say so.
    val otherForm = prompt is QuestionPrompt.Verse || (prompt is QuestionPrompt.Arabic && prompt.text != word.arabic)
    Column(
        modifier.fillMaxWidth().padding(top = 12.dp).clip(RoundedCornerShape(20.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerLow).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // The highlighted word as it is in the verse, its attached parts in color, when it has some.
        val verseWord = loadVerseWord((prompt as? QuestionPrompt.Verse)?.reference)?.word?.takeIf { it.parts.size > 1 }
        if (verseWord != null) {
            ColoredWord(verseWord, size = 38f)
            SmallPhonetic(rememberFormPhonetic(verseWord.form), style = MaterialTheme.typography.titleSmall)
            PartTiles(verseWord, Modifier.padding(top = 4.dp, bottom = 12.dp))
        }
        if (otherForm) {
            Text(
                stringResource(
                    if (prompt is QuestionPrompt.Verse) R.string.games_correction_highlighted else R.string.games_correction_base_word
                ),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
        ArabicText(word.arabic, size = 34f, lineHeightFactor = 1.6f)
        Pronunciation(word, Modifier.padding(top = 4.dp))
        Text(
            word.meaning,
            style = MaterialTheme.typography.titleMedium,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
        if (prompt is QuestionPrompt.Verse) {
            rememberVerse(prompt.reference)?.translation?.let { t ->
                Text(t, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.padding(top = 12.dp))
            }
        }
        if (q.note != null) {
            Text(
                noteText(q.note),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 8.dp),
                textAlign = TextAlign.Center
            )
        }
    }
}

/** The text of a note of the correction. */
@Composable
private fun noteText(note: QuestionNote): String = when (note) {
    QuestionNote.Plural -> stringResource(R.string.games_note_plural)

    is QuestionNote.VerbForm -> stringResource(R.string.games_note_verb_form, formLabel(note.description))

    is QuestionNote.Root ->
        note.meaning?.let { stringResource(R.string.games_note_root_meaning, note.letters, it) }
            ?: stringResource(R.string.games_note_root, note.letters)
}

// ====================================================================== building the questions

private fun meaningQuestion(
    database: WordDatabase,
    word: Word,
    random: Random,
    @StringRes instruction: Int,
    prompt: QuestionPrompt
): GameQuestion? {
    val distractors = Games.distractors(database, word, random)
    if (distractors.size < 3) return null
    val choices = (distractors + word).shuffled(random)
    return GameQuestion(word.id, instruction, prompt, choices.map { it.meaning }, false, choices.indexOf(word))
}

/** Quiz: Arabic → French, then French → Arabic, in turn. Each question says which one it is. */
fun quizQuestions(database: WordDatabase, words: List<Word>, random: Random): List<GameQuestion> = words.mapIndexedNotNull { i, word ->
    when (i % 2) {
        0 -> meaningQuestion(database, word, random, R.string.games_question_meaning, QuestionPrompt.Arabic(word.arabic))
            ?.copy(direction = R.string.games_direction_to_french)

        else -> {
            val distractors = Games.distractors(database, word, random)
            if (distractors.size < 3) {
                null
            } else {
                val choices = (distractors + word).shuffled(random)
                GameQuestion(
                    word.id,
                    R.string.games_question_arabic,
                    QuestionPrompt.French(word.meaning),
                    choices.map { it.arabic },
                    true,
                    choices.indexOf(word),
                    choiceWordIds = choices.map { it.id },
                    direction = R.string.games_direction_to_arabic
                )
            }
        }
    }
}

/** Mot en contexte: a real verse where the word is highlighted. */
fun contextQuestions(database: WordDatabase, words: List<Word>, random: Random): List<GameQuestion> = words.mapNotNull { word ->
    val places = database.occurrences(word.id)
    if (places.isEmpty()) return@mapNotNull null
    val ref = places[random.nextInt(places.size)]
    meaningQuestion(database, word, random, R.string.games_question_highlighted, QuestionPrompt.Verse(ref))
}

/** Racines: find the root (3 letters) of a word among 4. */
fun rootQuestions(database: WordDatabase, words: List<Word>, count: Int, random: Random): List<GameQuestion> {
    val withRoot = words.filter { it.rootId != null }
    val allRoots = database.words.mapNotNull { it.rootId }.distinct()
    return withRoot.take(count).mapNotNull { word ->
        val correct = database.root(word.rootId!!) ?: return@mapNotNull null
        val others = allRoots.filter { it != correct.id }.shuffled(random).take(3).mapNotNull { database.root(it) }
        if (others.size < 3) return@mapNotNull null
        val choices = (others + correct).shuffled(random)
        GameQuestion(
            word.id,
            R.string.games_question_root,
            QuestionPrompt.Arabic(word.arabic),
            choices.map { "${it.letters}   ·   ${it.meaning ?: ""}" },
            false,
            choices.indexOf(correct),
            note = QuestionNote.Root(correct.letters, correct.meaning)
        )
    }
}

/** Écoute: the user hears the recited word and finds its meaning. */
fun listeningQuestions(database: WordDatabase, words: List<Word>, random: Random): List<GameQuestion> = words.mapNotNull { word ->
    meaningQuestion(database, word, random, R.string.games_question_heard, QuestionPrompt.Sound(word.id))
}
