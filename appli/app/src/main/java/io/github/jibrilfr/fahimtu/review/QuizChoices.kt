package io.github.jibrilfr.fahimtu.review

import io.github.jibrilfr.fahimtu.data.Word
import kotlin.math.abs
import kotlin.math.ln
import kotlin.random.Random

/**
 * The wrong answers of the small session quiz. They must be plausible, so that one cannot guess
 * by elimination: same family (an attached pronoun with other attached pronouns), same part of speech, close frequency.
 * The other words of the group just discovered are preferred: one really has to tell them apart.
 */
object QuizChoices {

    /** Maximum rank gap for a word outside the group. */
    private const val MAX_RANK_GAP = 400

    /** The wrong answers are drawn among the [POOL_SIZE] closest candidates. */
    private const val POOL_SIZE = 8

    /** Distance gap tolerated beyond the 3rd best candidate to enter the pool. */
    private const val MARGIN = 0.8

    /** The parts of a meaning: « ce que, quoi, ne… pas » → {ce que, quoi, ne… pas}. */
    fun meaningParts(meaning: String): Set<String> = meaning.lowercase()
        .replace(Regex("\\([^)]*\\)"), " ")
        .split(',', ';', '/')
        .map { it.replace('’', '\'').trim().removePrefix("(").removeSuffix(")").trim() }
        .filter { it.isNotEmpty() }
        .toSet()

    /** Two meanings that overlap (« il, lui » and « lui, cela »): both answers would be right. */
    fun overlap(a: String, b: String): Boolean {
        val pa = meaningParts(a)
        val pb = meaningParts(b)
        return pa.any { it in pb } || a.trim().equals(b.trim(), ignoreCase = true)
    }

    /** The smaller, the more [c] is a credible wrong answer for [word]. */
    private fun distance(word: Word, c: Word, inGroup: Boolean): Double {
        var d = abs(ln(c.occurrences.coerceAtLeast(1).toDouble()) - ln(word.occurrences.coerceAtLeast(1).toDouble()))
        if (c.category != word.category) d += 1.5
        if (c.inSmallWordsLesson != word.inSmallWordsLesson) d += 1.0
        if (inGroup) d -= 0.4
        return d
    }

    /**
     * The four choices (the right one and three wrong ones), shuffled. [words]: all the words; [group]: the ids
     * of the words discovered together with this one.
     */
    fun choices(word: Word, words: List<Word>, group: Collection<Int>, random: Random): List<Word> {
        val groupIds = group.toHashSet()
        val candidates = words.filter {
            it.id != word.id &&
                it.meaning.isNotBlank() &&
                (it.id in groupIds || abs(it.id - word.id) <= MAX_RANK_GAP || (word.inSmallWordsLesson && it.inSmallWordsLesson)) &&
                !overlap(it.meaning, word.meaning)
        }
        val distances = candidates.associate { it.id to distance(word, it, it.id in groupIds) }
        val sorted = candidates.sortedBy { distances.getValue(it.id) }
        // The pool: the closest ones, without moving far from the 3rd best (no word of another family
        // drawn at random when there are enough words of the same family).
        val threshold = (sorted.getOrNull(2)?.let { distances.getValue(it.id) } ?: Double.MAX_VALUE) + MARGIN
        val pool = sorted.take(POOL_SIZE).filterIndexed { i, c -> i < 3 || distances.getValue(c.id) <= threshold }
        val chosen = ArrayList<Word>(3)
        for (c in pool.shuffled(random) + sorted.drop(pool.size)) {
            if (chosen.size == 3) break
            // Two wrong answers that overlap with each other also give themselves away.
            if (chosen.none { overlap(it.meaning, c.meaning) }) chosen += c
        }
        return (chosen + word).shuffled(random)
    }
}
