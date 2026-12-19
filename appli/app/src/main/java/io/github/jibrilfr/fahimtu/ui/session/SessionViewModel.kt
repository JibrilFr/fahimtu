package io.github.jibrilfr.fahimtu.ui.session

import android.os.SystemClock
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.jibrilfr.fahimtu.FahimtuApp
import io.github.jibrilfr.fahimtu.data.ProgressStore
import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.SettingsRepository
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordDatabase
import io.github.jibrilfr.fahimtu.review.Fsrs
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.QuizChoices
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.review.StudyDay
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.words.AttachedPiece
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsMiniLesson
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import kotlin.random.Random
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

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

    /** A small attached word already learned, asked again now and then at the end of a session. */
    data class Reminder(val piece: AttachedPiece) : Step

    data object End : Step
}

data class QuizQuestion(val wordId: Int, val choices: List<Word>)

/** What comes before the first card of a round. */
sealed interface SessionIntro {
    /** A mini-lesson of « Les petits mots collés » is offered. */
    data class LessonOffer(val lesson: AttachedWordsMiniLesson) : SessionIntro

    /** Back from the lesson, done or left midway: « Maintenant, ta séance du jour ». */
    data class Ready(val lesson: AttachedWordsMiniLesson) : SessionIntro
}

/** What a session needs from the data (word database and progress). The tests replace it with a fake. */
interface SessionData {
    val words: List<Word>
    val totalOccurrences: Long
    val cards: Map<Int, ReviewCard>

    /** The attached pronouns may come as new words (their lesson is done). */
    val pronounsAllowed: Boolean get() = true

    fun word(id: Int): Word?

    fun exampleExcluding(wordId: Int, excluded: Set<Pair<Int, Int>>): String?

    fun card(wordId: Int): ReviewCard

    fun save(card: ReviewCard)

    fun recordAnswer(wordId: Int, grade: Int, type: String, day: Long)

    fun recordSession(day: Long)

    fun markActiveDay(day: Long)
}

/** The real data of the app. */
class AppSessionData(private val database: WordDatabase, private val progress: ProgressStore, private val settings: SettingsRepository) :
    SessionData {
    override val pronounsAllowed get() = AttachedWordsPath.pronounsAllowed(progress.lessons.value, settings.current)
    override val words get() = database.words
    override val totalOccurrences get() = database.totalOccurrences
    override val cards get() = progress.cards.value

    override fun word(id: Int) = database.word(id)

    override fun exampleExcluding(wordId: Int, excluded: Set<Pair<Int, Int>>) = database.exampleExcluding(wordId, excluded)

    override fun card(wordId: Int) = progress.card(wordId)

    override fun save(card: ReviewCard) = progress.save(card)

    override fun recordAnswer(wordId: Int, grade: Int, type: String, day: Long) = progress.recordAnswer(wordId, grade, type, day)

    override fun recordSession(day: Long) = progress.recordSession(day)

    override fun markActiveDay(day: Long) = progress.markActiveDay(day)
}

/** The words of a session, computed once when it opens: reviews (cards) and new words. */
data class SessionPlan(val reviews: List<Int>, val newWords: List<Int>) {
    companion object {
        /** [pace]: the number of new words per day (settings). */
        fun compute(type: SessionType, data: SessionData, today: Long, pace: Int): SessionPlan {
            val path = LearningPath(data.words, data.totalOccurrences, data.cards, today, data.pronounsAllowed)
            val remaining = (pace - path.learnedToday()).coerceAtLeast(0)
            val reviews = if (type == SessionType.LEARN) emptyList() else path.dueWords().map { it.id }
            val newWords = when (type) {
                SessionType.REVIEW -> emptyList()

                // « Seulement apprendre » when the goal of the day is reached: « Encore 5 mots ».
                SessionType.LEARN -> path.newWordQueue().take(if (remaining > 0) remaining else 5).map { it.id }

                SessionType.ALL -> path.newWordQueue().take(remaining).map { it.id }
            }
            return SessionPlan(reviews, newWords)
        }
    }
}

/** Everything the session screen shows. */
data class SessionUiState(
    val step: Step = Step.End,
    val totalCards: Int = 0,
    val cardsDone: Int = 0,
    val newWordsTotal: Int = 0,
    /** Half a point for the introduction of a word, half a point for its quiz question. */
    val newWordsDone: Float = 0f,
    /** Words introduced (« Suivant ») but not yet quizzed: that is what would be lost by leaving. */
    val unsavedWords: Int = 0,
    /** Different words reviewed as cards. */
    val reviewedCount: Int = 0,
    val learnedCount: Int = 0,
    val knownCount: Int = 0,
    /** The words missed during the session (« Pas su » cards and quiz mistakes), for the end screen. */
    val missed: List<Int> = emptyList(),
    /** The screen shown before the cards of the round, if there is one. */
    val intro: SessionIntro? = null
) {
    /** Progress of the round, from 0 to 1. */
    val progress: Float
        get() {
            val total = totalCards + newWordsTotal
            return if (total == 0) 1f else ((cardsDone + newWordsDone) / total).coerceIn(0f, 1f)
        }

    /** Words already saved during this session (reviewed, learned in the quiz or marked « su »). */
    val savedWords: Int get() = reviewedCount + learnedCount + knownCount
}

/**
 * Course of a session (specification, §6): first the reviews as cards, then the new words in groups of 5
 * (introduction, then a quiz of 5 questions).
 *
 * Each answer is saved at once: a card as soon as « Su » or « Pas su » is touched, a new word as soon as it is
 * answered in the quiz. When leaving, only the words introduced but not yet quizzed are lost ([SessionUiState.unsavedWords]).
 *
 * Each action says which step it is about: a touch on a card that is leaving, or too fast right after the card
 * changed (double tap), is ignored.
 *
 * The progress is written right away, on the main thread, as before: the progress store keeps its cards in memory
 * and the next step reads them at once (a word marked « su » then cancelled, for example).
 *
 * [clock]: milliseconds since an arbitrary origin (for the double tap delay); the tests give their own.
 */
class SessionViewModel(
    private val data: SessionData,
    plan: SessionPlan,
    private val today: Long,
    /** The mini-lesson to offer now, or null: asked when the session opens, and before 5 more words. */
    private val lessonToOffer: () -> AttachedWordsMiniLesson? = { null },
    /** The small attached word to ask again at the end of the session, or null. */
    private var reminder: AttachedPiece? = null,
    private val clock: () -> Long = SystemClock::uptimeMillis
) : ViewModel() {
    private val random = Random(today)
    private var lessonOffered = false
    private var newWords: List<Int> = plan.newWords

    /** Cards to review: a word « pas su » comes back at the end of the queue. */
    private val cardQueue = ArrayDeque(plan.reviews)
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

    private val mutableState = MutableStateFlow(
        SessionUiState(totalCards = plan.reviews.size, newWordsTotal = plan.newWords.size, intro = nextIntro())
    )
    val state: StateFlow<SessionUiState> = mutableState.asStateFlow()

    private var s: SessionUiState
        get() = mutableState.value
        set(value) {
            mutableState.value = value
        }

    /** Time of the last step change, to ignore double taps. */
    private var lastStepChange = 0L

    init {
        data.recordSession(today)
        advance()
    }

    /**
     * The example verse of this word for this session: its own, unless it was already used for another word of the
     * session (another one is then taken, if there is one). Chosen once, when the word is shown for the first time.
     */
    fun exampleFor(wordId: Int): String? = examples[wordId] ?: data.word(wordId)?.example

    private fun pickExample(wordId: Int) {
        if (wordId in examples) return
        val own = data.word(wordId)?.example
        val reference = Reference.parse(own)
        val chosen = if (reference != null && (reference.surah to reference.verse) in shownVerses) {
            data.exampleExcluding(wordId, shownVerses) ?: own
        } else {
            own
        }
        Reference.parse(chosen)?.let { shownVerses += it.surah to it.verse }
        examples[wordId] = chosen
    }

    private fun noteMissed(id: Int) {
        if (id !in s.missed) s = s.copy(missed = s.missed + id)
    }

    private fun show(step: Step) {
        when (step) {
            is Step.Card -> pickExample(step.wordId)
            is Step.NewWord -> pickExample(step.wordId)
            else -> Unit
        }
        s = s.copy(step = step)
        lastStepChange = clock()
    }

    /** True if a touch can count: not while moving from one card to the next. */
    fun isReady(): Boolean = clock() - lastStepChange >= TAP_DELAY_MS

    private fun accepts(step: Step): Boolean = s.step == step && isReady()

    /** A mini-lesson, at most one per session. */
    private fun nextIntro(): SessionIntro? {
        if (lessonOffered) return null
        val lesson = lessonToOffer() ?: return null
        lessonOffered = true
        return SessionIntro.LessonOffer(lesson)
    }

    /** « C'est parti »: the lesson opens on top of the session, which says what comes next once it is closed. */
    fun onLessonOpened() {
        (s.intro as? SessionIntro.LessonOffer)?.let { s = s.copy(intro = SessionIntro.Ready(it.lesson)) }
    }

    /** The lesson was put off, or the user is ready: the cards start. */
    fun closeIntro() {
        s = s.copy(intro = null)
    }

    // ------------------------------------------------------------------ review cards

    fun answerCard(step: Step.Card, known: Boolean) {
        if (!accepts(step)) return
        var after = data.card(step.wordId).reviewed(known, today)
        if (!known) {
            missedToday += step.wordId
            noteMissed(step.wordId)
        }
        // A word missed then known in the same session comes back the next day (specification, §6).
        if (known && step.wordId in missedToday) after = after.copy(due = today + 1)
        data.save(after)
        // "carte": the kind of answer, stored in the progress database (do not change).
        data.recordAnswer(step.wordId, if (known) Fsrs.GOOD else Fsrs.AGAIN, "carte", today)
        if (reviewed.add(step.wordId)) s = s.copy(reviewedCount = reviewed.size)
        cardQueue.removeFirst()
        if (known) s = s.copy(cardsDone = s.cardsDone + 1) else cardQueue.addLast(step.wordId)
        if (cardQueue.isEmpty()) data.markActiveDay(today)
        advance()
    }

    /** Flipping the card: ignored right after a card change (double tap on « Su »). */
    fun canFlip(step: Step.Card): Boolean = accepts(step)

    /**
     * « Je le connais déjà » on a card: the word leaves the review. Returns the action of « Annuler » (it puts the
     * word back in the session), or null if the touch is ignored.
     */
    fun markKnownOnCard(step: Step.Card): (() -> Unit)? {
        if (!accepts(step)) return null
        val before = data.card(step.wordId)
        data.save(before.copy(alreadyKnown = true))
        cardQueue.removeAll { it == step.wordId }
        s = s.copy(knownCount = s.knownCount + 1, cardsDone = s.cardsDone + 1)
        if (cardQueue.isEmpty()) data.markActiveDay(today)
        advance()
        return { undoKnownOnCard(step.wordId, before) }
    }

    private fun undoKnownOnCard(wordId: Int, before: ReviewCard) {
        data.save(data.card(wordId).copy(alreadyKnown = before.alreadyKnown))
        s = s.copy(knownCount = (s.knownCount - 1).coerceAtLeast(0), cardsDone = (s.cardsDone - 1).coerceAtLeast(0))
        if (s.step is Step.Card || s.step == Step.End) {
            // Back to this word right away.
            cardQueue.addFirst(wordId)
            advance()
        } else {
            // A group of new words is in progress: the card will come back right after.
            cardQueue.addLast(wordId)
        }
    }

    // ------------------------------------------------------------------ new words

    fun nextAfterNewWord(step: Step.NewWord) {
        if (!accepts(step)) return
        introductionIndex++
        s = s.copy(newWordsDone = s.newWordsDone + 0.5f, unsavedWords = s.unsavedWords + 1)
        advance()
    }

    /**
     * « Je le connais déjà » at the introduction: the word will not be asked in the quiz. Returns the action of
     * « Annuler » (it puts the word back), or null if the touch is ignored.
     */
    fun markKnownOnNewWord(step: Step.NewWord): (() -> Unit)? {
        if (!accepts(step)) return null
        val before = data.card(step.wordId)
        data.save(before.copy(alreadyKnown = true))
        group.remove(step.wordId)
        s = s.copy(knownCount = s.knownCount + 1, newWordsDone = s.newWordsDone + 1f)
        advance()
        return { undoKnownOnNewWord(step.wordId, before) }
    }

    private fun undoKnownOnNewWord(wordId: Int, before: ReviewCard) {
        data.save(data.card(wordId).copy(alreadyKnown = before.alreadyKnown))
        s = s.copy(knownCount = (s.knownCount - 1).coerceAtLeast(0), newWordsDone = (s.newWordsDone - 1f).coerceAtLeast(0f))
        if (s.step is Step.NewWord && introductionIndex <= group.size) {
            // Still in the introductions of the same group: the word comes back right away.
            group.add(introductionIndex, wordId)
            showNewWord()
        } else {
            // The group is at the quiz (or finished): the word opens the next group.
            newWords = listOf(wordId) + newWords
            if (s.step == Step.End) advance()
        }
    }

    /** Answer to the quiz. The word is saved at once. Returns false if the touch is ignored. */
    fun answerQuiz(step: Step.Quiz, chosenWordId: Int): Boolean {
        if (!accepts(step) || step.question.wordId in answered) return false
        val id = step.question.wordId
        val correct = chosenWordId == id
        answered += id
        if (!correct) noteMissed(id)
        // "quiz": the kind of answer, stored in the progress database (do not change).
        data.recordAnswer(id, if (correct) Fsrs.GOOD else Fsrs.AGAIN, "quiz", today)
        // The word enters the review as soon as it is answered: it is kept even if the session is left afterwards.
        data.save(data.card(id).introduced(correct, today))
        data.markActiveDay(today)
        s = s.copy(learnedCount = s.learnedCount + 1, unsavedWords = (s.unsavedWords - 1).coerceAtLeast(0))
        return true
    }

    fun nextQuestion(step: Step.Quiz) {
        if (!accepts(step) || step.question.wordId !in answered) return
        questionIndex++
        s = s.copy(newWordsDone = s.newWordsDone + 0.5f)
        advance()
    }

    fun closeReminder(step: Step.Reminder) {
        if (accepts(step)) advance()
    }

    /** Are there words left to learn (for « Ajouter 5 mots »)? */
    fun hasWordsLeft(): Boolean = learningPath().newWordQueue().isNotEmpty()

    /** New words still to learn today to reach [pace] (0 when the goal of the day is reached). */
    fun remainingToday(pace: Int): Int = (pace - data.cards.values.count { !it.alreadyKnown && it.seenOn == today }).coerceAtLeast(0)

    /** « Encore N mots ? » at the end of the session: a new round, with its own progress bar. */
    fun learnMore(n: Int = 5): Boolean {
        val next = learningPath().newWordQueue().take(n).map { it.id }
        if (next.isEmpty()) return false
        newWords = next
        s = s.copy(
            totalCards = cardQueue.size,
            cardsDone = 0,
            newWordsTotal = next.size,
            newWordsDone = 0f,
            intro = nextIntro()
        )
        introduced.clear()
        advance()
        return true
    }

    private fun learningPath() = LearningPath(data.words, data.totalOccurrences, data.cards, today, data.pronounsAllowed)

    // ------------------------------------------------------------------ course

    private fun showNewWord() {
        val id = group[introductionIndex]
        val announcedCount = if (introduced.isEmpty() && s.totalCards > 0) s.newWordsTotal else null
        if (id !in introduced) introduced += id
        show(
            Step.NewWord(
                id,
                introduced.indexOf(id) + 1,
                s.newWordsTotal.coerceAtLeast(introduced.size),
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
                    QuizQuestion(id, QuizChoices.choices(data.word(id)!!, data.words, group, random))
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
            s = s.copy(unsavedWords = 0)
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

        // 4. A small attached word to remember, once, if the session was not empty.
        reminder?.takeIf { s.savedWords > 0 }?.let {
            reminder = null
            show(Step.Reminder(it))
            return
        }
        show(Step.End)
    }

    companion object {
        const val GROUP_SIZE = 5

        /** During this delay after a card change, touches are ignored. */
        const val TAP_DELAY_MS = 350L

        /** The session of type [type], with the data of the app (the plan is computed when it opens). */
        fun factory(app: FahimtuApp, type: SessionType): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val today = StudyDay.today()
                val data = AppSessionData(app.readyDatabase, app.progress, app.settings)
                SessionViewModel(
                    data,
                    SessionPlan.compute(type, data, today, app.settings.current.pace),
                    today,
                    lessonToOffer = {
                        AttachedWordsPath.toOffer(
                            app.progress.lessons.value,
                            app.settings.current,
                            today,
                            earlierDays = app.progress.activeDays.value.count { it < today },
                            learnedWords = app.progress.cards.value.values.count { it.seenOn != null && !it.alreadyKnown }
                        )
                    },
                    reminder = AttachedWordsPath.reminder(app.progress.lessons.value, today)
                )
            }
        }
    }
}
