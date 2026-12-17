package io.github.jibrilfr.fahimtu.ui.games

import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.data.WordSearch
import kotlin.random.Random

/*
 * Games of the Plurals and Verb forms modules (specification, §8): recognition only.
 * We show a form really present in the Quran, and the user finds the base word.
 */

/** The persons of the verb forms: code stored in the word database (« 3MP ») → its name (« ils »). */
val PERSONS: Map<String, Int> = mapOf(
    "1S" to R.string.games_person_1s, "1P" to R.string.games_person_1p, "2MS" to R.string.games_person_2ms,
    "2FS" to R.string.games_person_2fs, "2MP" to R.string.games_person_2mp, "2FP" to R.string.games_person_2fp,
    "2D" to R.string.games_person_2d, "2MD" to R.string.games_person_2d, "3MS" to R.string.games_person_3ms,
    "3FS" to R.string.games_person_3fs, "3MP" to R.string.games_person_3mp, "3FP" to R.string.games_person_3fp,
    "3MD" to R.string.games_person_3md, "3FD" to R.string.games_person_3fd
)

/** « présent 3MP (passif) » → « présent, ils (passif) ». The tense comes from the word database. */
@Composable
@ReadOnlyComposable
fun formLabel(description: String): String {
    val resources = LocalResources.current
    return formLabel(description) { resources.getString(it) }
}

/** Same, with [text] to read the name of the person (a string resource of [PERSONS]). */
fun formLabel(description: String, text: (Int) -> String): String {
    val passive = description.contains("passif")
    val parts = description.replace("(passif)", "").trim().split(" ")
    val tense = parts.firstOrNull() ?: return description
    val person = parts.getOrNull(1)?.let { code -> PERSONS[code]?.let(text) ?: code }
    return buildString {
        append(tense)
        if (person != null) append(", ").append(person)
        if (passive) append(" (passif)")
    }
}

private fun isDifferentForm(form: String, word: Word) = WordSearch.normalizeArabic(form) != WordSearch.normalizeArabic(word.arabic)

private fun plurals(database: WordDatabase, word: Word) = if (word.category != Category.NOUN) {
    emptyList()
} else {
    database.forms(word.id).filter { it.description == "pluriel" && isDifferentForm(it.form, word) }
}

private fun verbForms(database: WordDatabase, word: Word) =
    if (word.category != Category.VERB) emptyList() else database.forms(word.id).filter { isDifferentForm(it.form, word) }

/** Can this word be used in the Plurals game? (a noun with a plural different from the singular) */
fun hasPlural(database: WordDatabase, word: Word): Boolean = plurals(database, word).isNotEmpty()

/** Can this word be used in the Verb forms game? (a verb with at least one form different from the base form) */
fun hasVerbForms(database: WordDatabase, word: Word): Boolean = verbForms(database, word).isNotEmpty()

/** Plurals: we show a plural (قُلُوب), the user finds the meaning of the word (cœur). */
fun pluralQuestions(database: WordDatabase, words: List<Word>, count: Int, random: Random): List<GameQuestion> =
    words.asSequence().mapNotNull { word ->
        val plurals = plurals(database, word)
        if (plurals.isEmpty()) return@mapNotNull null
        val form = plurals[random.nextInt(plurals.size)]
        val distractors = Games.distractors(database, word, random)
        if (distractors.size < 3) return@mapNotNull null
        val choices = (distractors + word).shuffled(random)
        GameQuestion(
            word.id,
            R.string.games_question_plural,
            QuestionPrompt.Arabic(form.form),
            choices.map { it.meaning },
            false,
            choices.indexOf(word),
            note = QuestionNote.Plural
        )
    }.take(count).toList()

/** Verb forms: we show a form of the verb (يَقُولُونَ), the user finds the verb (dire) and the hint « présent, ils ». */
fun verbFormQuestions(database: WordDatabase, words: List<Word>, count: Int, random: Random): List<GameQuestion> =
    words.asSequence().mapNotNull { word ->
        val forms = verbForms(database, word)
        if (forms.isEmpty()) return@mapNotNull null
        val form = forms[random.nextInt(forms.size)]
        val distractors = Games.distractors(database, word, random)
        if (distractors.size < 3) return@mapNotNull null
        val choices = (distractors + word).shuffled(random)
        GameQuestion(
            word.id,
            R.string.games_question_verb_form,
            QuestionPrompt.Arabic(form.form),
            choices.map { it.meaning },
            false,
            choices.indexOf(word),
            note = QuestionNote.VerbForm(form.description)
        )
    }.take(count).toList()
