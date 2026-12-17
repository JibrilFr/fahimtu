package io.github.jibrilfr.fahimtu.ui.games

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.data.WordSearch
import kotlin.random.Random

/*
 * Games of the Plurals and Verb forms modules (specification, §8): recognition only.
 * We show a form really present in the Quran, and the user finds the base word.
 */

/** « présent 3MP (passif) » → « présent, ils (passif) ». */
fun formLabel(description: String): String {
    val persons = mapOf(
        "1S" to "je", "1P" to "nous", "2MS" to "tu", "2FS" to "tu (fém.)", "2MP" to "vous", "2FP" to "vous (fém.)",
        "2D" to "vous deux", "2MD" to "vous deux", "3MS" to "il", "3FS" to "elle", "3MP" to "ils", "3FP" to "elles",
        "3MD" to "eux deux", "3FD" to "elles deux"
    )
    val passive = description.contains("passif")
    val parts = description.replace("(passif)", "").trim().split(" ")
    val tense = parts.firstOrNull() ?: return description
    val person = parts.getOrNull(1)?.let { persons[it] ?: it }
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
            "Ce pluriel vient de quel mot ?",
            QuestionPrompt.Arabic(form.form),
            choices.map { it.meaning },
            false,
            choices.indexOf(word),
            note = "Le mot montré était son pluriel."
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
            "De quel verbe est-ce une forme ?",
            QuestionPrompt.Arabic(form.form),
            choices.map { it.meaning },
            false,
            choices.indexOf(word),
            note = "La forme montrée : ${formLabel(form.description)}."
        )
    }.take(count).toList()
