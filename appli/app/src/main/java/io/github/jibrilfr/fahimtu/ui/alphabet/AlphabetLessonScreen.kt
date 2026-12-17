package io.github.jibrilfr.fahimtu.ui.alphabet

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import io.github.jibrilfr.fahimtu.ui.LocalAppContext
import io.github.jibrilfr.fahimtu.ui.Screen
import io.github.jibrilfr.fahimtu.ui.components.ArabicText
import io.github.jibrilfr.fahimtu.ui.components.LARGE_SOUND_BUTTON_SIZE
import io.github.jibrilfr.fahimtu.ui.components.LocalDisplayOptions
import io.github.jibrilfr.fahimtu.ui.components.SoundButton
import io.github.jibrilfr.fahimtu.ui.components.SoundCircle
import io.github.jibrilfr.fahimtu.ui.countLabel
import io.github.jibrilfr.fahimtu.ui.games.ChoiceButton
import io.github.jibrilfr.fahimtu.ui.games.ChoiceState
import io.github.jibrilfr.fahimtu.ui.games.GameFrame
import kotlin.random.Random

/** The name of the word reading lesson (stage 3). */
const val WORDS_LESSON_TITLE = "Lire de vrais mots du Coran"

/**
 * The ongoing exercises of a lesson. They stay in memory after leaving the lesson: if you come back within the
 * hour, you resume where you were instead of starting again at question 1.
 */
private class LessonRound(val seed: Long) {
    var index by mutableIntStateOf(0)
    var selected by mutableStateOf<Int?>(null)
    val results = mutableStateListOf<Boolean>()
    var lastActivity = System.currentTimeMillis()
    val answerCount: Int get() = results.size
}

private const val RESUME_WINDOW_MS = 60 * 60 * 1000L
private val rounds = mutableMapOf<String, LessonRound>()

private fun ongoingRound(lessonKey: String): LessonRound? {
    val round = rounds[lessonKey] ?: return null
    if (System.currentTimeMillis() - round.lastActivity < RESUME_WINDOW_MS) return round
    rounds.remove(lessonKey)
    return null
}

/** A lesson of the Alphabet tab: a letter family, the vowels and signs, or reading words. */
@Composable
fun AlphabetLessonScreen(key: String, modifier: Modifier = Modifier) {
    val ctx = LocalAppContext.current
    val academic = LocalDisplayOptions.current.academicPhonetics
    val family = FAMILIES.firstOrNull { it.key == key }
    val lessonKey = family?.let { familyLessonKey(it) } ?: if (key == "voyelles") VOWELS_LESSON else WORDS_LESSON
    val doneLessons by ctx.progress.lessons.collectAsStateWithLifecycle()
    val isDone = lessonKey in doneLessons
    val title = when {
        family != null -> "Leçon ${family.lessonNumber} · ${family.names(academic)}"
        key == "voyelles" -> "Voyelles et signes"
        else -> WORDS_LESSON_TITLE
    }
    // The phone's back only acts here if the lesson is in the foreground (not under Sons hors ligne).
    val isOnTop = ctx.nav.stack.lastOrNull() == Screen.AlphabetLesson(key)
    var round by remember { mutableStateOf(ongoingRound(lessonKey)) }
    var inExercises by remember { mutableStateOf(false) }

    fun startNewRound() {
        val newRound = LessonRound(System.nanoTime())
        rounds[lessonKey] = newRound
        round = newRound
        inExercises = true
    }

    val currentRound = round
    if (inExercises && currentRound != null) {
        val questions = remember(currentRound.seed, academic) {
            val random = Random(currentRound.seed)
            when {
                family != null -> familyQuestions(ctx, family, random, academic)
                key == "voyelles" -> vowelQuestions(random, academic)
                else -> wordQuestions(ctx, random, academic)
            }
        }
        val finished = currentRound.index >= questions.size
        var confirmQuit by remember { mutableStateOf(false) }
        // The cross closes the lesson; back returns to the explanation. With answers at stake, we ask first.
        val quit: () -> Unit = { if (!finished && currentRound.answerCount > 0) confirmQuit = true else ctx.nav.close() }
        BackHandler(enabled = isOnTop) {
            when {
                finished -> ctx.nav.close()
                currentRound.answerCount > 0 -> confirmQuit = true
                else -> inExercises = false
            }
        }
        if (confirmQuit) {
            AlertDialog(
                onDismissRequest = { confirmQuit = false },
                title = { Text("Arrêter la leçon ?") },
                text = {
                    Text(
                        "Tu as répondu à ${countLabel(currentRound.answerCount, "question")} sur ${questions.size}. " +
                            "Si tu reviens dans l’heure, tu reprendras là où tu en es ; plus tard, les exercices recommenceront au début."
                    )
                },
                confirmButton = {
                    TextButton(onClick = {
                        confirmQuit = false
                        ctx.nav.close()
                    }) { Text("Arrêter") }
                },
                dismissButton = { TextButton(onClick = { confirmQuit = false }) { Text("Continuer la leçon") } }
            )
        }
        if (finished) {
            LessonResult(
                modifier = modifier,
                title = title,
                correctCount = currentRound.results.count { it },
                total = questions.size,
                seed = currentRound.seed,
                lessonKey = lessonKey,
                alreadyDone = isDone,
                onRestart = { startNewRound() },
                onReview = {
                    round = null
                    inExercises = false
                }
            )
        } else {
            QuestionScreen(title, questions[currentRound.index], currentRound, questions.size, quit, modifier)
        }
        return
    }

    // ------------------------------------------------------------------ first screen: the explanation
    GameFrame(title, null, { ctx.nav.close() }, modifier) {
        Column(Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState())) {
            when {
                family != null -> {
                    Text(
                        family.explanation(academic),
                        style = MaterialTheme.typography.bodyLarge,
                        modifier = Modifier.padding(vertical = 8.dp)
                    )
                    family.letterNumbers.map(::letter).forEach { LetterCard(it, academic) }
                }

                key == "voyelles" -> VowelsPage(academic)

                else -> WordsPage(academic)
            }
        }
        // « Je connais déjà »: the lesson is done at once. A done lesson can become to do again.
        TextButton(
            onClick = {
                if (isDone) {
                    ctx.progress.unmarkLesson(lessonKey)
                    ctx.showMessage("Leçon à refaire")
                } else {
                    ctx.progress.markLessonDone(lessonKey)
                    rounds.remove(lessonKey)
                    ctx.showMessage("Leçon marquée comme faite")
                    ctx.nav.close()
                }
            },
            modifier = Modifier.align(Alignment.CenterHorizontally)
        ) {
            Text(
                when {
                    isDone -> "Marquer à refaire"
                    family != null && family.letterNumbers.size == 1 -> "Je connais déjà cette lettre"
                    family != null -> "Je connais déjà ces lettres"
                    key == "voyelles" -> "Je connais déjà ces signes"
                    else -> "Je sais déjà lire ces mots"
                }
            )
        }
        if (currentRound != null && currentRound.answerCount > 0) {
            Button(onClick = { inExercises = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text("Reprendre à la question ${currentRound.index + 1}", style = MaterialTheme.typography.titleMedium)
            }
            TextButton(onClick = { startNewRound() }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) {
                Text("Recommencer les exercices")
            }
        } else {
            Button(
                onClick = { if (currentRound == null) startNewRound() else inExercises = true },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
            ) {
                Text(if (family != null || key == "voyelles") "Exercices" else "Commencer", style = MaterialTheme.typography.titleMedium)
            }
        }
    }
}

@Composable
private fun QuestionScreen(
    title: String,
    question: AlphabetQuestion,
    round: LessonRound,
    total: Int,
    onQuit: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val haptics = LocalHapticFeedback.current
    // « Quelle syllabe entends-tu ? »: the sound is the question itself, so it plays even with « Lire les sons
    // automatiquement » off (the other sounds wait for a touch).
    LaunchedEffect(round.index) { if (round.selected == null) question.sound?.let { ctx.player.playFile(it) } }
    GameFrame(title, round.index / total.toFloat(), onQuit, modifier, trailing = "${round.index + 1} / $total") {
        Column(
            Modifier.weight(1f).fillMaxWidth().verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(Modifier.height(16.dp))
            if (question.sound != null) {
                SoundCircle({ ctx.player.playFile(question.sound) }, "Réécouter", size = LARGE_SOUND_BUTTON_SIZE)
            }
            question.arabic?.let { ArabicText(it, size = 60f) }
            Spacer(Modifier.height(8.dp))
            Text(question.prompt, style = MaterialTheme.typography.titleMedium, textAlign = TextAlign.Center)
            Spacer(Modifier.height(16.dp))
            val selected = round.selected
            question.choices.forEachIndexed { i, choice ->
                val state = when {
                    selected == null -> ChoiceState.NEUTRAL
                    i == question.correctIndex -> ChoiceState.CORRECT
                    i == selected -> ChoiceState.WRONG
                    else -> ChoiceState.DIMMED
                }
                ChoiceButton(choice, question.arabicChoices, state, onClick = {
                    haptics.performHapticFeedback(if (i == question.correctIndex) HapticFeedbackType.Confirm else HapticFeedbackType.Reject)
                    round.selected = i
                    round.results.add(i == question.correctIndex)
                    round.lastActivity = System.currentTimeMillis()
                })
            }
            if (selected != null) {
                question.explanation?.let {
                    Text(
                        it,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }
                // The word read, recited: you hear it after answering (if it exists in the « Mots » sound pack).
                question.wordId?.let { SoundButton(it, Modifier.padding(top = 12.dp), autoPlay = true) }
            }
        }
        if (round.selected != null) {
            Button(
                onClick = {
                    round.index++
                    round.selected = null
                    round.lastActivity = System.currentTimeMillis()
                },
                modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)
            ) {
                Text(if (round.selected == question.correctIndex) "Bien joué !" else "Continuer")
            }
        }
    }
}

/**
 * The score screen. All correct: the lesson is saved as soon as you get here (even if you leave with « back »).
 * Otherwise: « Recommencer », « Revoir la leçon », and more discreet « Valider quand même ».
 */
@Composable
private fun LessonResult(
    title: String,
    correctCount: Int,
    total: Int,
    seed: Long,
    lessonKey: String,
    alreadyDone: Boolean,
    onRestart: () -> Unit,
    onReview: () -> Unit,
    modifier: Modifier = Modifier
) {
    val ctx = LocalAppContext.current
    val allCorrect = correctCount == total
    LaunchedEffect(seed) {
        rounds.remove(lessonKey)
        if (allCorrect) ctx.progress.markLessonDone(lessonKey)
    }
    GameFrame(title, 1f, { ctx.nav.close() }, modifier) {
        Column(
            Modifier.weight(1f).fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text("$correctCount / $total", style = MaterialTheme.typography.displayMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            Text(
                if (allCorrect) "Bravo, leçon faite !" else "Pas encore validée",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center
            )
            Text(
                when {
                    allCorrect -> "Tout est juste."
                    alreadyDone -> "Il faut $total bonnes réponses sur $total pour valider. Cette leçon reste marquée comme faite."
                    else -> "Il faut $total bonnes réponses sur $total pour valider la leçon. Encore un essai ?"
                },
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier.padding(top = 8.dp, start = 16.dp, end = 16.dp)
            )
        }
        if (allCorrect) {
            Button(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp).padding(bottom = 8.dp)) {
                Text("Continuer")
            }
        } else {
            Button(onClick = onRestart, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) { Text("Recommencer") }
            OutlinedButton(onClick = onReview, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp).padding(top = 8.dp)) {
                Text("Revoir la leçon")
            }
            if (alreadyDone) {
                TextButton(onClick = { ctx.nav.close() }, modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)) { Text("Fermer") }
            } else {
                TextButton(
                    onClick = {
                        ctx.progress.markLessonDone(lessonKey)
                        ctx.showMessage("Leçon marquée comme faite")
                        ctx.nav.close()
                    },
                    modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                ) { Text("Valider quand même") }
            }
        }
    }
}
