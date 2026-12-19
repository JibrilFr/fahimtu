package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.ui.SessionType
import io.github.jibrilfr.fahimtu.ui.session.SessionData
import io.github.jibrilfr.fahimtu.ui.session.SessionIntro
import io.github.jibrilfr.fahimtu.ui.session.SessionPlan
import io.github.jibrilfr.fahimtu.ui.session.SessionViewModel
import io.github.jibrilfr.fahimtu.ui.session.Step
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** The course of a session (SessionViewModel), with a fake word database and progress. */
class SessionViewModelTest {
    private val today = 20_000L

    /** The double tap clock: each test moves it forward by hand. */
    private var now = 1_000_000L

    private fun later() {
        now += SessionViewModel.TAP_DELAY_MS
    }

    private val meanings = listOf(
        "eau", "feu", "terre", "ciel", "jour", "nuit", "livre", "maison", "main", "œil", "cœur", "porte",
        "mer", "montagne", "arbre", "chemin"
    )

    private fun word(id: Int) = Word(
        id, "م$id", "م$id", null, Category.NOUN, 1000 - id, 80, "", "", meanings[id - 1], null, null, null, false, "2:$id"
    )

    private class FakeData(override val words: List<Word>, initial: Map<Int, ReviewCard>) : SessionData {
        val saved = HashMap(initial)
        val answers = ArrayList<Triple<Int, Int, String>>()
        val sessions = ArrayList<Long>()
        val activeDays = HashSet<Long>()
        override val totalOccurrences = words.sumOf { it.occurrences.toLong() }
        override val cards: Map<Int, ReviewCard> get() = saved

        override fun word(id: Int) = words.firstOrNull { it.id == id }

        override fun exampleExcluding(wordId: Int, excluded: Set<Pair<Int, Int>>): String? = null

        override fun card(wordId: Int) = saved[wordId] ?: ReviewCard(wordId)

        override fun save(card: ReviewCard) {
            saved[card.wordId] = card
        }

        override fun recordAnswer(wordId: Int, grade: Int, type: String, day: Long) {
            answers += Triple(wordId, grade, type)
        }

        override fun recordSession(day: Long) {
            sessions += day
        }

        override fun markActiveDay(day: Long) {
            activeDays += day
        }
    }

    /** Words 1 and 2 are due today; the others are new. */
    private fun data() = FakeData(
        (1..16).map(::word),
        mapOf(
            1 to ReviewCard(1).introduced(true, today - 3).copy(due = today - 1),
            2 to ReviewCard(2).introduced(true, today - 3).copy(due = today)
        )
    )

    private fun session(data: FakeData, type: SessionType = SessionType.ALL, pace: Int = 5) =
        SessionViewModel(data, SessionPlan.compute(type, data, today, pace), today, clock = { now })

    @Test
    fun `the plan takes the due words then the new words of the day`() {
        val d = data()
        assertEquals(SessionPlan(listOf(1, 2), listOf(3, 4, 5, 6, 7)), SessionPlan.compute(SessionType.ALL, d, today, 5))
        assertEquals(SessionPlan(listOf(1, 2), emptyList()), SessionPlan.compute(SessionType.REVIEW, d, today, 5))
        assertEquals(SessionPlan(emptyList(), listOf(3, 4, 5)), SessionPlan.compute(SessionType.LEARN, d, today, 3))
        // Goal of the day reached: « Seulement apprendre » still offers 5 words.
        d.saved[3] = ReviewCard(3).introduced(true, today)
        assertEquals(5, SessionPlan.compute(SessionType.LEARN, d, today, 1).newWords.size)
        assertTrue(SessionPlan.compute(SessionType.ALL, d, today, 1).newWords.isEmpty())
    }

    @Test
    fun `a whole session reviews the cards then teaches the new words with their quiz`() {
        val d = data()
        val vm = session(d)
        assertEquals(listOf(today), d.sessions)
        assertEquals(Step.Card(1, 0), vm.state.value.step)

        // A touch right after the card appeared (double tap) does not count.
        vm.answerCard(Step.Card(1, 0), true)
        assertEquals(Step.Card(1, 0), vm.state.value.step)
        later()
        vm.answerCard(Step.Card(1, 0), true)
        assertEquals(Step.Card(2, 1), vm.state.value.step)
        assertEquals(1, vm.state.value.cardsDone)

        // « Pas su »: the word comes back at the end of the queue, as a new card.
        later()
        vm.answerCard(Step.Card(2, 1), false)
        assertEquals(Step.Card(2, 2), vm.state.value.step)
        assertEquals(listOf(2), vm.state.value.missed)
        later()
        vm.answerCard(Step.Card(2, 2), true)
        // Missed then known in the same session: it comes back tomorrow.
        assertEquals(today + 1, d.card(2).due)
        assertTrue(today in d.activeDays)
        assertEquals(2, vm.state.value.reviewedCount)

        // The new words: the announcement, then « Nouveau mot 1 / 5 ».
        val first = vm.state.value.step as Step.NewWord
        assertEquals(Step.NewWord(3, 1, 5, lastInGroup = false, announcedCount = 5), first)
        assertEquals("2:3", vm.exampleFor(3))
        repeat(5) {
            later()
            vm.nextAfterNewWord(vm.state.value.step as Step.NewWord)
        }
        assertEquals(5, vm.state.value.unsavedWords)

        // The quiz: each answer saves the word at once.
        repeat(5) { i ->
            val q = vm.state.value.step as Step.Quiz
            assertEquals(i + 1, q.number)
            assertEquals(4, q.question.choices.size)
            later()
            assertTrue(vm.answerQuiz(q, q.question.wordId))
            assertFalse("a second answer is ignored", vm.answerQuiz(q, q.question.wordId))
            assertNotNull(d.card(q.question.wordId).seenOn)
            vm.nextQuestion(q)
        }
        val end = vm.state.value
        assertEquals(Step.End, end.step)
        assertEquals(0, end.unsavedWords)
        assertEquals(5, end.learnedCount)
        assertEquals(7, end.savedWords)
        assertEquals(1f, end.progress)
        assertEquals(0, vm.remainingToday(5))
        assertTrue(vm.hasWordsLeft())
    }

    @Test
    fun `je le connais deja on a card can be cancelled`() {
        val d = data()
        val vm = session(d)
        later()
        assertNull("a touch on another card is ignored", vm.markKnownOnCard(Step.Card(2, 0)))
        val undo = vm.markKnownOnCard(Step.Card(1, 0))
        assertNotNull(undo)
        assertTrue(d.card(1).alreadyKnown)
        assertEquals(Step.Card(2, 1), vm.state.value.step)
        assertEquals(1, vm.state.value.knownCount)

        undo!!.invoke()
        assertFalse(d.card(1).alreadyKnown)
        assertEquals(1, vm.state.value.step.let { (it as Step.Card).wordId })
        assertEquals(0, vm.state.value.knownCount)
        assertEquals(0, vm.state.value.cardsDone)
    }

    @Test
    fun `a new word marked as known skips the quiz, and comes back if cancelled`() {
        val d = data()
        val vm = session(d, SessionType.LEARN, pace = 3)
        val step = vm.state.value.step as Step.NewWord
        assertEquals(3, step.wordId)
        assertNull("no announcement without reviews", step.announcedCount)
        later()
        val undo = vm.markKnownOnNewWord(step)
        assertNotNull(undo)
        assertEquals(4, (vm.state.value.step as Step.NewWord).wordId)
        undo!!.invoke()
        assertEquals(3, (vm.state.value.step as Step.NewWord).wordId)

        // The word is introduced again then quizzed: 3 questions in all.
        repeat(3) {
            later()
            vm.nextAfterNewWord(vm.state.value.step as Step.NewWord)
        }
        val quiz = vm.state.value.step as Step.Quiz
        assertEquals(3, quiz.total)
    }

    @Test
    fun `a wrong quiz answer counts the word as missed`() {
        val d = data()
        val vm = session(d, SessionType.LEARN, pace = 2)
        repeat(2) {
            later()
            vm.nextAfterNewWord(vm.state.value.step as Step.NewWord)
        }
        val q = vm.state.value.step as Step.Quiz
        val wrong = q.question.choices.first { it.id != q.question.wordId }
        later()
        assertTrue(vm.answerQuiz(q, wrong.id))
        assertEquals(listOf(q.question.wordId), vm.state.value.missed)
        assertEquals(1, d.card(q.question.wordId).lapses)
    }

    @Test
    fun `encore 5 mots starts a new round with its own progress`() {
        val d = data()
        val vm = session(d, SessionType.REVIEW)
        repeat(2) {
            later()
            vm.answerCard(vm.state.value.step as Step.Card, true)
        }
        assertEquals(Step.End, vm.state.value.step)
        assertTrue(vm.learnMore(5))
        val s = vm.state.value
        assertEquals(0, s.cardsDone)
        assertEquals(5, s.newWordsTotal)
        assertEquals(0f, s.progress)
        assertEquals(Step.NewWord(3, 1, 5, lastInGroup = false), s.step)
    }

    @Test
    fun `a mini-lesson is offered once, then the session says it starts`() {
        val lesson = AttachedWordsPath.lessons.first()
        val d = data()
        val plan = SessionPlan.compute(SessionType.REVIEW, d, today, 5)
        val vm = SessionViewModel(d, plan, today, lessonToOffer = { lesson }, clock = { now })
        assertEquals(SessionIntro.LessonOffer(lesson), vm.state.value.intro)
        vm.onLessonOpened()
        assertEquals(SessionIntro.Ready(lesson), vm.state.value.intro)
        vm.closeIntro()
        assertNull(vm.state.value.intro)
        assertEquals(Step.Card(1, 0), vm.state.value.step)
        // Five more words in the same session: not a second lesson.
        assertTrue(vm.learnMore(5))
        assertNull(vm.state.value.intro)
    }

    @Test
    fun `a lesson can also come before five more words`() {
        val lesson = AttachedWordsPath.lessons.first()
        var ready = false
        val plan = SessionPlan(emptyList(), emptyList())
        val vm = SessionViewModel(data(), plan, today, lessonToOffer = { lesson.takeIf { ready } }, clock = { now })
        assertNull(vm.state.value.intro)
        ready = true
        assertTrue(vm.learnMore(5))
        assertEquals(SessionIntro.LessonOffer(lesson), vm.state.value.intro)
    }

    @Test
    fun `a learned piece is asked again just before the end, once`() {
        val piece = AttachedWordsPath.lessons.first().pieces.first()
        val d = data()
        val vm = SessionViewModel(d, SessionPlan(listOf(1), emptyList()), today, reminder = piece, clock = { now })
        later()
        vm.answerCard(Step.Card(1, 0), true)
        assertEquals(Step.Reminder(piece), vm.state.value.step)
        later()
        vm.closeReminder(Step.Reminder(piece))
        assertEquals(Step.End, vm.state.value.step)
        // Nothing was done: no reminder.
        val empty = SessionViewModel(d, SessionPlan(emptyList(), emptyList()), today, reminder = piece, clock = { now })
        assertEquals(Step.End, empty.state.value.step)
    }
}
