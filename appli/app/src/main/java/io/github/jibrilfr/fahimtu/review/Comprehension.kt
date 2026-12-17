package io.github.jibrilfr.fahimtu.review

import io.github.jibrilfr.fahimtu.data.Word

/**
 * « Tu comprends X % » (specification, §16): each word counts according to its mastery gauge
 * (stability / 21 days, capped at 1, see [ReviewCard.mastery]), multiplied by its number of occurrences.
 *
 * A word just learned counts a little, a « Su » word or one marked « Je le connais déjà » counts fully,
 * a missed word falls back almost to zero. A word never seen does not count.
 *
 * It is the only computation of the "understood" percentage in the app: Home, My progress, Quran (surah by surah).
 */
object Comprehension {

    /** What a word counts, from 0 to 1. */
    fun weight(card: ReviewCard?): Double = card?.mastery?.toDouble() ?: 0.0

    /** Share of the Quran understood, from 0 to 1: the sum of (gauge × occurrences), divided by [totalOccurrences]. */
    fun understood(
        words: List<Word>,
        cards: Map<Int, ReviewCard>,
        totalOccurrences: Long = words.sumOf { it.occurrences.toLong() }
    ): Double {
        if (totalOccurrences <= 0L) return 0.0
        var sum = 0.0
        for (w in words) {
            val c = cards[w.id] ?: continue
            sum += weight(c) * w.occurrences
        }
        return (sum / totalOccurrences).coerceIn(0.0, 1.0)
    }

    /** Share of the Quran already seen, from 0 to 1: the occurrences of the words seen (learning, learned or already known). */
    fun seen(words: List<Word>, cards: Map<Int, ReviewCard>, totalOccurrences: Long = words.sumOf { it.occurrences.toLong() }): Double {
        if (totalOccurrences <= 0L) return 0.0
        var sum = 0L
        for (w in words) if (cards[w.id]?.seen == true) sum += w.occurrences
        return (sum.toDouble() / totalOccurrences).coerceIn(0.0, 1.0)
    }

    /**
     * Same computation for a text (a surah): [lemmas] gives the base word of each word of the text,
     * so a word present 3 times counts 3 times.
     */
    fun understoodInText(lemmas: IntArray?, cards: Map<Int, ReviewCard>): Double {
        if (lemmas == null || lemmas.isEmpty()) return 0.0
        var sum = 0.0
        for (id in lemmas) sum += weight(cards[id])
        return sum / lemmas.size
    }
}
