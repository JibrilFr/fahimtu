package io.github.jibrilfr.fahimtu.review

import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word

/**
 * The learning path (specification, §6): which words to learn, which ones to review,
 * and where the user stands. Only computations, no storage.
 */
class LearningPath(
    private val words: List<Word>,
    private val totalOccurrences: Long,
    private val cards: Map<Int, ReviewCard>,
    private val today: Long,
    /** The attached pronouns may come as new words: their lesson is done (see `AttachedWordsPath.pronounsAllowed`). */
    private val pronounsAllowed: Boolean = true
) {
    private fun card(id: Int) = cards[id] ?: ReviewCard(id)

    /**
     * The queue of new words: first the kept words (in the order they were kept),
     * then all the others by frequency. The attached pronouns of the lesson « Les petits mots collés »
     * are slipped among them, at most 2 out of 5 words (decision of 16/12/2026): the first session mixes
     * common words that have a sound (min « de », Allah…) and a few small attached words, never pronounced alone.
     * Until their lesson ([pronounsAllowed] false), they wait at the very end (decision of 19/12/2026).
     */
    fun newWordQueue(): List<Word> {
        val unseen = words.filter { !card(it.id).seen }
        val kept = unseen.filter { card(it.id).kept }.sortedBy { card(it.id).keptAt }
        val keptIds = kept.mapTo(HashSet()) { it.id }
        val rest = unseen.filter { it.id !in keptIds }
        val (pronouns, others) = rest.partition { it.inSmallWordsLesson }
        return kept + if (pronounsAllowed) interleave(others, pronouns) else others + pronouns
    }

    /** The words to review today, the most overdue first. */
    fun dueWords(): List<Word> = words
        .filter { card(it.id).isDue(today) }
        .sortedWith(compareBy({ card(it.id).due }, { it.id }))

    /** Number of words learned today (for « 4 / 10 »). */
    fun learnedToday(): Int = cards.values.count { !it.alreadyKnown && it.seenOn == today }

    /** Share of the Quran understood, from 0 to 1 (see [Comprehension]). */
    fun understood(): Double = Comprehension.understood(words, cards, totalOccurrences)

    /** Share of the Quran already seen, from 0 to 1: the words seen at least once, weighted by their occurrences. */
    fun seen(): Double = Comprehension.seen(words, cards, totalOccurrences)

    /** Words of the chosen tier not yet seen. */
    fun remainingForGoal(goal: Int): Int = words.count { (it.tier ?: 999) <= goal && !card(it.id).seen }

    fun wordsInGoal(goal: Int): Int = words.count { (it.tier ?: 999) <= goal }

    fun count(status: Status): Int = words.count { card(it.id).status == status }

    fun keptCount(): Int = cards.values.count { it.kept }

    companion object {
        /** Out of 5 words of the queue, the places of the small attached words: 2 out of 5, whatever the start of the group. */
        private val SMALL_WORD_SLOTS = setOf(2, 4)

        /**
         * Slips the [small] words among the [others]: places 3 and 5 of each run of 5 words
         * (so 5 consecutive words never contain more than 2 of them). Each list keeps its order.
         */
        fun interleave(others: List<Word>, small: List<Word>): List<Word> {
            val result = ArrayList<Word>(others.size + small.size)
            var o = 0
            var s = 0
            while (o < others.size || s < small.size) {
                val smallSlot = result.size % 5 in SMALL_WORD_SLOTS
                if ((smallSlot && s < small.size) || o >= others.size) result += small[s++] else result += others[o++]
            }
            return result
        }

        /** Consecutive days the user worked, up to today (or yesterday, if the day is not over). */
        fun streak(activeDays: Set<Long>, today: Long): Int {
            var day = if (today in activeDays) today else today - 1
            var n = 0
            while (day in activeDays) {
                n++
                day--
            }
            return n
        }

        /** Estimated length of a session, in minutes: ~8 s per review, ~40 s per new word (introduction + quiz). */
        fun durationMinutes(reviews: Int, newWords: Int): Int =
            ((reviews * 8 + newWords * 40) / 60.0).let { kotlin.math.ceil(it).toInt() }.coerceAtLeast(1)
    }
}
