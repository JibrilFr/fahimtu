package io.github.jibrilfr.fahimtu.ui.session

import android.os.SystemClock
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.Fsrs
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.QuizChoices
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.AppContext
import kotlin.random.Random

/** What the session shows right now. */
sealed interface Step {
    /** [pass]: a « Pas su » word that comes back is a new card (it shows face down). */
    data class Card(val wordId: Int, val pass: Int = 0) : Step

    /**
     * Introduction of a new word. [number] / [total]: its place among the new words of the session.
     * [announcedCount]: the number of new words, announced when moving from reviews to new words
     * (« Révisions finies ! Maintenant, 5 nouveaux mots. »), null otherwise.
     */
    data class NewWord(val wordId: Int, val number: Int, val total: Int, val lastInGroup: Boolean, val announcedCount: Int? = null) : Step

    data class Quiz(val question: QuizQuestion, val number: Int, val total: Int) : Step

    data object End : Step
}

data class QuizQuestion(val wordId: Int, val choices: List<Word>)

/**
 * Course of a session (specification, §6): first the reviews as cards, then the new words in groups of 5
 * (introduction, then a quiz of 5 questions).
 *
 * Each answer is saved at once: a card as soon as « Su » or « Pas su » is touched, a new word as soon as it is
 * answered in the quiz. When leaving, only the words introduced but not yet quizzed are lost ([unsavedWords]).
 *
 * Each action says which step it is about: a touch on a card that is leaving, or too fast right after the card
 * changed (double tap), is ignored.
 */
@Stable
class SessionState(private val ctx: AppContext, reviews: List<Int>, private var newWords: List<Int>) {
    private val today = ctx.today()
    private val random = Random(today)

    /** Cards to review: a word « pas su » comes back at the end of the queue. */
    private val cardQueue = ArrayDeque(reviews)
    private val group = ArrayList<Int>()
    private var introductionIndex = 0
    private var questions: List<QuizQuestion> = emptyList()
    private var questionIndex = 0
    private val answered = HashSet<Int>()
    private var passes = 0

    /** Words missed today in this session: if they are known afterwards, they still come back tomorrow. */
    private val missedToday = HashSet<Int>()

    /** The new words already introduced in this round (for « Nouveau mot 3 / 10 »). */
    private val introduced = ArrayList<Int>()
    private val reviewed = HashSet<Int>()

    /** Example verses already shown in the session (surah, verse), and the one chosen for each word. */
    private val shownVerses = HashSet<Pair<Int, Int>>()
    private val examples = HashMap<Int, String?>()

    /**
     * The example verse of this word for this session: its own, unless it was already used for another word of the
     * session (another one is then taken, if there is one). Chosen once, when the word is shown for the first time.
     */
    fun exampleFor(wordId: Int): String? = examples[wordId] ?: ctx.database.word(wordId)?.example

    private fun pickExample(wordId: Int) {
        if (wordId in examples) return
        val own = ctx.database.word(wordId)?.example
        val reference = Reference.parse(own)
        val chosen = if (reference != null && (reference.surah to reference.verse) in shownVerses) {
            ctx.database.exampleExcluding(wordId, shownVerses) ?: own
        } else {
            own
        }
        Reference.parse(chosen)?.let { shownVerses += it.surah to it.verse }
        examples[wordId] = chosen
    }

    /** The words missed during the session (« Pas su » cards and quiz mistakes), for the end screen. */
    val missed = mutableStateListOf<Int>()

    private fun noteMissed(id: Int) {
        if (id !in missed) missed.add(id)
    }

    var step by mutableStateOf<Step>(Step.End)
        private set

    /** Time of the last step change, to ignore double taps. */
    private var lastStepChange = 0L

    private fun show(s: Step) {
        when (s) {
            is Step.Card -> pickExample(s.wordId)
            is Step.NewWord -> pickExample(s.wordId)
            else -> Unit
        }
        step = s
        lastStepChange = SystemClock.uptimeMillis()
    }

    /** True if a touch can count: not while moving from one card to the next. */
    fun isReady(): Boolean = SystemClock.uptimeMillis() - lastStepChange >= TAP_DELAY_MS

    private fun accepts(s: Step): Boolean = step == s && isReady()

    // ------------------------------------------------------------------ progress (a round = the session, or « Encore 5 mots »)

    var totalCards by mutableIntStateOf(reviews.size)
        private set
    var cardsDone by mutableIntStateOf(0)
        private set
    var newWordsTotal by mutableIntStateOf(newWords.size)
        private set

    /** Half a point for the introduction of a word, half a point for its quiz question. */
    var newWordsDone by mutableFloatStateOf(0f)
        private set

    /** Progress of the round, from 0 to 1. */
    val progress: Float
        get() {
            val total = totalCards + newWordsTotal
            return if (total == 0) 1f else ((cardsDone + newWordsDone) / total).coerceIn(0f, 1f)
        }

    /** Words introduced (« Suivant ») but not yet quizzed: that is what would be lost by leaving. */
    var unsavedWords by mutableIntStateOf(0)
        private set

    /** Words already saved during this session (reviewed, learned in the quiz or marked « su »). */
    val savedWords: Int get() = reviewedCount + learnedCount + knownCount
    private var knownCount by mutableIntStateOf(0)

    // ------------------------------------------------------------------ summary shown at the end

    /** Different words reviewed as cards. */
    var reviewedCount by mutableIntStateOf(0)
        private set
    var learnedCount by mutableIntStateOf(0)
        private set

    init {
        ctx.progress.recordSession(today)
        advance()
    }

    // ------------------------------------------------------------------ review cards

    fun answerCard(s: Step.Card, known: Boolean) {
        if (!accepts(s)) return
        var after = ctx.progress.card(s.wordId).reviewed(known, today)
        if (!known) {
            missedToday += s.wordId
            noteMissed(s.wordId)
        }
        // A word missed then known in the same session comes back the next day (specification, §6).
        if (known && s.wordId in missedToday) after = after.copy(due = today + 1)
        ctx.progress.save(after)
        // "carte": the kind of answer, stored in the progress database (do not change).
        ctx.progress.recordAnswer(s.wordId, if (known) Fsrs.GOOD else Fsrs.AGAIN, "carte", today)
        if (reviewed.add(s.wordId)) reviewedCount = reviewed.size
        cardQueue.removeFirst()
        if (known) cardsDone++ else cardQueue.addLast(s.wordId)
        if (cardQueue.isEmpty()) ctx.progress.markActiveDay(today)
        advance()
    }

    /** Flipping the card: ignored right after a card change (double tap on « Su »). */
    fun canFlip(s: Step.Card): Boolean = accepts(s)

    /** « Je le connais déjà » on a card: the word leaves the review. « Annuler » puts it back in the session. */
    fun markKnownOnCard(s: Step.Card) {
        if (!accepts(s)) return
        val before = ctx.progress.card(s.wordId)
        ctx.progress.save(before.copy(alreadyKnown = true))
        knownCount++
        cardQueue.removeAll { it == s.wordId }
        cardsDone++
        if (cardQueue.isEmpty()) ctx.progress.markActiveDay(today)
        ctx.showMessage(ctx.app.getString(R.string.common_marked_known)) { undoKnownOnCard(s.wordId, before) }
        advance()
    }

    private fun undoKnownOnCard(wordId: Int, before: ReviewCard) {
        ctx.progress.save(ctx.progress.card(wordId).copy(alreadyKnown = before.alreadyKnown))
        knownCount = (knownCount - 1).coerceAtLeast(0)
        cardsDone = (cardsDone - 1).coerceAtLeast(0)
        if (step is Step.Card || step == Step.End) {
            // Back to this word right away.
            cardQueue.addFirst(wordId)
            advance()
        } else {
            // A group of new words is in progress: the card will come back right after.
            cardQueue.addLast(wordId)
        }
    }

    // ------------------------------------------------------------------ new words

    fun nextAfterNewWord(s: Step.NewWord) {
        if (!accepts(s)) return
        introductionIndex++
        newWordsDone += 0.5f
        unsavedWords++
        advance()
    }

    /** « Je le connais déjà » at the introduction: the word will not be asked in the quiz. « Annuler » puts it back. */
    fun markKnownOnNewWord(s: Step.NewWord) {
        if (!accepts(s)) return
        val before = ctx.progress.card(s.wordId)
        ctx.progress.save(before.copy(alreadyKnown = true))
        knownCount++
        group.remove(s.wordId)
        newWordsDone += 1f
        ctx.showMessage(ctx.app.getString(R.string.common_marked_known)) { undoKnownOnNewWord(s.wordId, before) }
        advance()
    }

    private fun undoKnownOnNewWord(wordId: Int, before: ReviewCard) {
        ctx.progress.save(ctx.progress.card(wordId).copy(alreadyKnown = before.alreadyKnown))
        knownCount = (knownCount - 1).coerceAtLeast(0)
        newWordsDone = (newWordsDone - 1f).coerceAtLeast(0f)
        if (step is Step.NewWord && introductionIndex <= group.size) {
            // Still in the introductions of the same group: the word comes back right away.
            group.add(introductionIndex, wordId)
            showNewWord()
        } else {
            // The group is at the quiz (or finished): the word opens the next group.
            newWords = listOf(wordId) + newWords
            if (step == Step.End) advance()
        }
    }

    /** Answer to the quiz. The word is saved at once. Returns false if the touch is ignored. */
    fun answerQuiz(s: Step.Quiz, chosenWordId: Int): Boolean {
        if (!accepts(s) || s.question.wordId in answered) return false
        val id = s.question.wordId
        val correct = chosenWordId == id
        answered += id
        if (!correct) noteMissed(id)
        // "quiz": the kind of answer, stored in the progress database (do not change).
        ctx.progress.recordAnswer(id, if (correct) Fsrs.GOOD else Fsrs.AGAIN, "quiz", today)
        // The word enters the review as soon as it is answered: it is kept even if the session is left afterwards.
        ctx.progress.save(ctx.progress.card(id).introduced(correct, today))
        ctx.progress.markActiveDay(today)
        learnedCount++
        unsavedWords = (unsavedWords - 1).coerceAtLeast(0)
        return true
    }

    fun nextQuestion(s: Step.Quiz) {
        if (!accepts(s) || s.question.wordId !in answered) return
        questionIndex++
        newWordsDone += 0.5f
        advance()
    }

    /** Are there words left to learn (for « Encore 5 mots ? »)? */
    fun hasWordsLeft(): Boolean = learningPath().newWordQueue().isNotEmpty()

    /** « Encore N mots ? » at the end of the session: a new round, with its own progress bar. */
    fun learnMore(n: Int = 5): Boolean {
        val next = learningPath().newWordQueue().take(n).map { it.id }
        if (next.isEmpty()) return false
        newWords = next
        totalCards = cardQueue.size
        cardsDone = 0
        newWordsTotal = next.size
        newWordsDone = 0f
        introduced.clear()
        advance()
        return true
    }

    private fun learningPath() = LearningPath(ctx.database.words, ctx.database.totalOccurrences, ctx.progress.cards.value, today)

    // ------------------------------------------------------------------ course

    private fun showNewWord() {
        val id = group[introductionIndex]
        val announcedCount = if (introduced.isEmpty() && totalCards > 0) newWordsTotal else null
        if (id !in introduced) introduced += id
        show(
            Step.NewWord(
                id,
                introduced.indexOf(id) + 1,
                newWordsTotal.coerceAtLeast(introduced.size),
                lastInGroup = introductionIndex == group.lastIndex,
                announcedCount = announcedCount
            )
        )
    }

    private fun advance() {
        // 1. A group of new words in progress: it is finished before anything else.
        if (group.isNotEmpty()) {
            // Introduction of the words of the group.
            if (introductionIndex < group.size) {
                showNewWord()
                return
            }
            // Quiz on the group, once all the words are introduced.
            if (questions.isEmpty()) {
                questions = group.shuffled(random).map { id ->
                    QuizQuestion(id, QuizChoices.choices(ctx.database.word(id)!!, ctx.database.words, group, random))
                }
                questionIndex = 0
            }
            if (questionIndex < questions.size) {
                show(Step.Quiz(questions[questionIndex], questionIndex + 1, questions.size))
                return
            }
            // Group finished (each word was already saved when answered).
            group.clear()
            questions = emptyList()
            introductionIndex = 0
            unsavedWords = 0
        }

        // 2. The review cards.
        cardQueue.firstOrNull()?.let {
            show(Step.Card(it, passes++))
            return
        }

        // 3. Next group.
        if (newWords.isNotEmpty()) {
            group.addAll(newWords.take(GROUP_SIZE))
            newWords = newWords.drop(GROUP_SIZE)
            introductionIndex = 0
            showNewWord()
            return
        }
        show(Step.End)
    }

    companion object {
        const val GROUP_SIZE = 5

        /** During this delay after a card change, touches are ignored. */
        const val TAP_DELAY_MS = 350L
    }
}
