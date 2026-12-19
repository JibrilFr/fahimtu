package io.github.jibrilfr.fahimtu.ui.onboarding

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.data.PhoneticsMode
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.ui.components.rememberAppHaptics
import io.github.jibrilfr.fahimtu.ui.pluralText
import java.util.Locale
import kotlin.math.ceil

/** The questions, after the welcome screen (step 0). The explanation comes after the last one. */
private val QUESTION_TITLES = listOf(
    R.string.onboarding_alphabet_title,
    R.string.onboarding_phonetics_title,
    R.string.onboarding_goal_title,
    R.string.onboarding_pace_title,
    R.string.onboarding_modules_title,
    R.string.onboarding_sounds_title
)

/** What was answered so far. Null: not answered yet. */
private class OnboardingAnswers(
    val alphabetKnown: Boolean?,
    val phonetics: PhoneticsMode?,
    val goal: Int?,
    val pace: Int?,
    val plurals: Boolean,
    val forms: Boolean
)

/**
 * First launch (specification, §5): welcome, then direct questions, the download of the sounds, and how the sessions
 * work. The questions follow each other from bottom to top (decision of 19/12/2026): answering brings the next one; the
 * finger or the arrow goes back to the previous ones.
 */
@Composable
fun OnboardingScreen(app: FahimtuApp, database: WordDatabase, modifier: Modifier = Modifier) {
    var position by rememberSaveable(stateSaver = OnboardingPosition.Saver) { mutableStateOf(OnboardingPosition()) }
    // The questions already written once: they show at once when one comes back to them.
    var revealed by rememberSaveable { mutableIntStateOf(0) }
    var alphabetKnown by rememberSaveable { mutableStateOf<Boolean?>(null) }
    var phonetics by rememberSaveable { mutableStateOf<PhoneticsMode?>(null) }
    var goal by rememberSaveable { mutableStateOf<Int?>(null) }
    var pace by rememberSaveable { mutableStateOf<Int?>(null) }
    var plurals by rememberSaveable { mutableStateOf(false) }
    var forms by rememberSaveable { mutableStateOf(false) }
    val haptics = rememberAppHaptics()

    val lastQuestion = QUESTION_TITLES.size
    val explaining = position.step > lastQuestion

    fun finish() {
        haptics.success()
        app.settings.update {
            it.copy(
                onboardingDone = true,
                alphabetKnown = alphabetKnown == true,
                alphabetTab = alphabetKnown != true,
                goal = goal ?: 80,
                pace = pace ?: 10,
                pluralsModule = plurals,
                formsModule = forms
            ).withPhonetics(phonetics ?: PhoneticsMode.WITH_ANSWER)
        }
    }

    BackHandler(enabled = position.canGoBack) { position = position.back() }

    Column(modifier.fillMaxSize().safeDrawingPadding()) {
        // The top bar fades in when leaving the welcome screen, and goes away with the questions.
        AnimatedVisibility(visible = position.step > 0 && !explaining, enter = fadeIn(), exit = fadeOut()) {
            Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { position = position.back() }) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, stringResource(R.string.cd_common_back))
                }
                Spacer(Modifier.weight(1f))
                StepDots((position.step - 1).coerceIn(0, lastQuestion - 1), lastQuestion)
                Spacer(Modifier.weight(1f))
                Spacer(Modifier.width(48.dp))
            }
        }
        AnimatedContent(
            targetState = position.step,
            transitionSpec = {
                if (targetState > lastQuestion || initialState > lastQuestion) {
                    // The questions are over: they fade out instead of sliding.
                    fadeIn(tween(500, 200)) togetherWith fadeOut(tween(250))
                } else {
                    val direction = if (targetState > initialState) 1 else -1
                    (slideInVertically(tween(SLIDE_MS)) { it * direction } + fadeIn(tween(SLIDE_MS))) togetherWith
                        (slideOutVertically(tween(SLIDE_MS)) { -it * direction } + fadeOut(tween(SLIDE_MS / 2)))
                }
            },
            modifier = Modifier.weight(1f).slideBetweenQuestions(
                onBack = { if (!explaining) position = position.back() },
                onForward = { if (position.step < lastQuestion) position = position.forward() }
            ),
            label = "step"
        ) { s ->
            when {
                s == 0 -> WelcomeStep(wordsInTier(database, 80)) { position = position.answered() }

                s > lastQuestion -> OnboardingExplanation(pace ?: 10, onFinish = { finish() })

                else -> Question(
                    app,
                    database,
                    s,
                    OnboardingAnswers(alphabetKnown, phonetics, goal, pace, plurals, forms),
                    animate = s > revealed,
                    onReveal = { revealed = maxOf(revealed, s) },
                    onAnswer = { answer ->
                        when (answer) {
                            is Answer.Alphabet -> alphabetKnown = answer.known
                            is Answer.Phonetics -> phonetics = answer.mode
                            is Answer.Goal -> goal = answer.percent
                            is Answer.Pace -> pace = answer.words
                            is Answer.Modules -> Unit
                            is Answer.Sounds -> Unit
                        }
                        if (position.step == s) {
                            revealed = maxOf(revealed, s)
                            position = position.answered()
                        }
                    },
                    onTogglePlurals = { plurals = !plurals },
                    onToggleForms = { forms = !forms }
                )
            }
        }
    }
}

private const val SLIDE_MS = 420

private sealed interface Answer {
    data class Alphabet(val known: Boolean) : Answer

    data class Phonetics(val mode: PhoneticsMode) : Answer

    data class Goal(val percent: Int) : Answer

    data class Pace(val words: Int) : Answer

    data object Modules : Answer

    data object Sounds : Answer
}

@Composable
private fun Question(
    app: FahimtuApp,
    database: WordDatabase,
    number: Int,
    answers: OnboardingAnswers,
    animate: Boolean,
    onReveal: () -> Unit,
    onAnswer: (Answer) -> Unit,
    onTogglePlurals: () -> Unit,
    onToggleForms: () -> Unit
) {
    val modules = number == 5
    QuestionStep(
        number,
        QUESTION_TITLES.size,
        stringResource(QUESTION_TITLES[number - 1]),
        subtitle = when (number) {
            1 -> stringResource(R.string.onboarding_alphabet_text)
            2 -> stringResource(R.string.onboarding_phonetics_text)
            3 -> stringResource(R.string.onboarding_goal_text)
            4 -> stringResource(R.string.onboarding_pace_text)
            5 -> stringResource(R.string.onboarding_modules_text)
            else -> soundsText(app, answers.alphabetKnown)
        },
        options = when (number) {
            1 -> alphabetOptions(answers, onAnswer)
            2 -> phoneticsOptions(answers, onAnswer)
            3 -> goalOptions(database, answers, onAnswer)
            4 -> paceOptions(database, answers, onAnswer)
            5 -> modulesOptions(answers, onTogglePlurals, onToggleForms)
            else -> soundsOptions(app, answers, onAnswer)
        },
        animate = animate,
        onReveal = onReveal,
        nextTitle = QUESTION_TITLES.getOrNull(number)?.let { stringResource(it) },
        buttonLabel = if (!modules) {
            null
        } else {
            stringResource(if (answers.plurals || answers.forms) R.string.common_continue else R.string.onboarding_modules_none)
        },
        onContinue = { onAnswer(Answer.Modules) }
    )
}

@Composable
private fun alphabetOptions(answers: OnboardingAnswers, onAnswer: (Answer) -> Unit) = listOf(
    ChoiceOption(stringResource(R.string.onboarding_alphabet_yes), null, answers.alphabetKnown == true) {
        onAnswer(Answer.Alphabet(true))
    },
    ChoiceOption(
        stringResource(R.string.onboarding_alphabet_no),
        stringResource(R.string.onboarding_alphabet_no_detail),
        answers.alphabetKnown == false
    ) { onAnswer(Answer.Alphabet(false)) }
)

@Composable
private fun phoneticsOptions(answers: OnboardingAnswers, onAnswer: (Answer) -> Unit) = listOf(
    Triple(PhoneticsMode.ALWAYS, R.string.onboarding_phonetics_always, R.string.onboarding_phonetics_always_detail),
    Triple(PhoneticsMode.WITH_ANSWER, R.string.onboarding_phonetics_answer, R.string.onboarding_phonetics_answer_detail),
    Triple(PhoneticsMode.NEVER, R.string.onboarding_phonetics_never, R.string.onboarding_phonetics_never_detail)
).map { (mode, title, detail) ->
    ChoiceOption(
        stringResource(title),
        stringResource(detail),
        answers.phonetics == mode,
        // Those who do not read Arabic yet need it all the time; the others learn better without seeing it first.
        recommended = mode == if (answers.alphabetKnown == true) PhoneticsMode.WITH_ANSWER else PhoneticsMode.ALWAYS
    ) { onAnswer(Answer.Phonetics(mode)) }
}

@Composable
private fun goalOptions(database: WordDatabase, answers: OnboardingAnswers, onAnswer: (Answer) -> Unit) = listOf(80, 90, 95).map { p ->
    val words = wordsInTier(database, p)
    val referencePace = 10
    ChoiceOption(
        stringResource(R.string.onboarding_goal_option, p),
        stringResource(R.string.onboarding_goal_detail, formatThousands(words), durationLabel(words, referencePace), referencePace),
        answers.goal == p,
        recommended = p == 80
    ) { onAnswer(Answer.Goal(p)) }
}

@Composable
private fun paceOptions(database: WordDatabase, answers: OnboardingAnswers, onAnswer: (Answer) -> Unit) = listOf(5, 10, 15).map { r ->
    ChoiceOption(
        pluralText(R.plurals.onboarding_pace_option, r, r),
        stringResource(R.string.onboarding_pace_detail, durationLabel(wordsInTier(database, answers.goal ?: 80), r)),
        answers.pace == r,
        recommended = r == 10
    ) { onAnswer(Answer.Pace(r)) }
}

/**
 * The reading direction is forced left to right (« singulier → pluriel », as French is read), and each Arabic word is
 * isolated (FSI … PDI) so that it is not put back in Arabic order.
 */
@Composable
private fun modulesOptions(answers: OnboardingAnswers, onTogglePlurals: () -> Unit, onToggleForms: () -> Unit) = listOf(
    ChoiceOption(
        stringResource(R.string.onboarding_plurals_title),
        stringResource(R.string.onboarding_plurals_detail),
        answers.plurals,
        checkbox = true,
        example = "\u2068قَلْب\u2069 → \u2068قُلُوب\u2069",
        note = stringResource(R.string.onboarding_modules_note),
        action = onTogglePlurals
    ),
    ChoiceOption(
        stringResource(R.string.onboarding_forms_title),
        stringResource(R.string.onboarding_forms_detail),
        answers.forms,
        checkbox = true,
        example = "\u2068قَالَ\u2069 → \u2068يَقُولُ\u2069",
        note = stringResource(R.string.onboarding_modules_note),
        action = onToggleForms
    )
)

/**
 * The packs to offer: the sounds of the alphabet only for those who learn to read ("alphabet" and "noms" are stored
 * identifiers).
 */
private fun packsFor(app: FahimtuApp, alphabetKnown: Boolean?) =
    app.downloads.catalog.value.filter { (it.id != "alphabet" && it.id != "noms") || alphabetKnown != true }

@Composable
private fun soundsText(app: FahimtuApp, alphabetKnown: Boolean?): String = stringResource(
    if (alphabetKnown != true) R.string.onboarding_sounds_text_with_alphabet else R.string.onboarding_sounds_text,
    Downloads.formatSize(packsFor(app, alphabetKnown).sumOf { it.size })
)

@Composable
private fun soundsOptions(app: FahimtuApp, answers: OnboardingAnswers, onAnswer: (Answer) -> Unit): List<ChoiceOption> {
    val waitForWifi = remember { app.settings.current.wifiOnly && !app.downloads.isOnWifi() }
    return listOf(
        ChoiceOption(
            stringResource(R.string.onboarding_sounds_yes),
            // « Wi-Fi uniquement » is on by default: without Wi-Fi, we wait instead of using the data plan.
            stringResource(if (waitForWifi) R.string.onboarding_sounds_wait_wifi else R.string.onboarding_sounds_background),
            false,
            recommended = true
        ) {
            packsFor(app, answers.alphabetKnown).filterNot { app.downloads.isInstalled(it.id) }.forEach { app.downloads.downloadPack(it) }
            onAnswer(Answer.Sounds)
        },
        ChoiceOption(
            stringResource(R.string.onboarding_sounds_later),
            stringResource(R.string.onboarding_sounds_later_detail),
            false
        ) { onAnswer(Answer.Sounds) }
    )
}

private fun wordsInTier(database: WordDatabase, percent: Int): Int = database.words.count { (it.tier ?: 999) <= percent }

/** 1074 → « 1 074 » (thousands separated by a space, as in French). */
private fun formatThousands(n: Int): String = String.format(Locale.FRANCE, "%,d", n).replace('\u202F', '\u00A0')

@Composable
private fun durationLabel(words: Int, pace: Int): String {
    val days = ceil(words / pace.toDouble()).toInt()
    return when {
        days < 14 -> pluralText(R.plurals.onboarding_duration_days, days, days)
        days < 60 -> ceil(days / 7.0).toInt().let { pluralText(R.plurals.onboarding_duration_weeks, it, it) }
        else -> ceil(days / 30.0).toInt().let { pluralText(R.plurals.onboarding_duration_months, it, it) }
    }
}
