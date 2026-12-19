package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Status
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.data.WordSearch
import io.github.jibrilfr.fahimtu.review.Comprehension
import io.github.jibrilfr.fahimtu.review.Fsrs
import io.github.jibrilfr.fahimtu.review.LearningPath
import io.github.jibrilfr.fahimtu.review.QuizChoices
import io.github.jibrilfr.fahimtu.review.ReviewCard
import io.github.jibrilfr.fahimtu.review.StudyDay
import java.time.LocalDateTime
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReviewTest {

    @Test
    fun `the interval equals the stability for a 90 percent retention`() {
        assertEquals(10, Fsrs.interval(10.0))
        assertEquals(1, Fsrs.interval(0.3))
        assertEquals(0.9, Fsrs.retrievability(10.0, 10.0), 1e-9)
    }

    @Test
    fun `a word marked known gets a date and loses it when it no longer is`() {
        val known = ReviewCard(1, alreadyKnown = true).withKnownDate(5_000)
        assertEquals(5_000L, known.alreadyKnownAt)
        // Already dated: the date does not move on the next save.
        assertEquals(5_000L, known.withKnownDate(9_000).alreadyKnownAt)
        assertNull(known.copy(alreadyKnown = false).withKnownDate(9_000).alreadyKnownAt)
        assertNull(ReviewCard(1).withKnownDate(9_000).alreadyKnownAt)
    }

    @Test
    fun `recently seen, a word marked known without answer comes before a word answered earlier`() {
        val now = System.currentTimeMillis()
        val today = StudyDay.of(now)
        val answered = ReviewCard(1, lastReviewDay = today - 3, seenOn = today - 3)
        val known = ReviewCard(2, alreadyKnown = true).withKnownDate(now)
        assertTrue(
            compareValuesBy(
                known.recentlySeenKeys(null),
                answered.recentlySeenKeys(now - 3 * 86_400_000L),
                { it.first },
                { it.second }
            ) > 0
        )
        // An old known word, without a date: it stays behind.
        assertEquals(-1L to -1L, ReviewCard(3, alreadyKnown = true).recentlySeenKeys(null))
    }

    @Test
    fun `a learned word comes back the next day`() {
        val c = ReviewCard(1).introduced(passedQuiz = true, today = 100)
        assertEquals(101L, c.due)
        assertEquals(Status.LEARNING, c.status)
        assertTrue(c.isDue(101))
        assertTrue(!c.isDue(100))
    }

    @Test
    fun `intervals grow when known and shrink when forgotten`() {
        var c = ReviewCard(1).introduced(true, 0)
        var day = 1L
        val intervals = mutableListOf<Long>()
        repeat(4) {
            val before = day
            c = c.reviewed(true, day)
            day = c.due!!
            intervals += day - before
        }
        assertTrue("growing intervals: $intervals", intervals.zipWithNext().all { (a, b) -> b > a })
        val beforeLapse = c.stability!!
        c = c.reviewed(false, day)
        assertTrue(c.stability!! < beforeLapse)
        assertEquals(day + 1, c.due)
    }

    @Test
    fun `a word becomes learned after several spaced right answers`() {
        var c = ReviewCard(1).introduced(true, 0)
        var n = 0
        while (c.status != Status.LEARNED && n < 10) {
            c = c.reviewed(true, c.due!!)
            n++
        }
        assertEquals(Status.LEARNED, c.status)
        assertTrue("too fast: $n reviews", n >= 2)
    }

    @Test
    fun `the day ends at 4 am`() {
        val evening = StudyDay.today(LocalDateTime.of(2026, 12, 16, 23, 30))
        val night = StudyDay.today(LocalDateTime.of(2026, 12, 17, 3, 59))
        val morning = StudyDay.today(LocalDateTime.of(2026, 12, 17, 4, 0))
        assertEquals(evening, night)
        assertEquals(evening + 1, morning)
    }

    private fun word(id: Int, occ: Int, tier: Int? = 80, lesson: Boolean = false) = Word(
        id, "م$id", "م$id", null, Category.NOUN, occ, tier, "", "", "sens $id", null, null, null, lesson, null
    )

    @Test
    fun `the queue puts kept words first then frequency with small words slipped in`() {
        val words = listOf(word(1, 50), word(2, 40), word(3, 30, lesson = true), word(4, 20), word(5, 10, tier = null))
        val cards = mapOf(
            5 to ReviewCard(5, keptAt = 2000),
            4 to ReviewCard(4, keptAt = 1000),
            1 to ReviewCard(1).introduced(true, 0)
        )
        val p = LearningPath(words, 150, cards, 1)
        assertEquals(listOf(4, 5, 2, 3), p.newWordQueue().map { it.id })
        assertEquals(50.0 / 150, p.seen(), 1e-9)
        assertEquals(3, p.remainingForGoal(80))
        assertEquals(listOf(1), p.dueWords().map { it.id })
    }

    @Test
    fun `the first session mixes small attached words 2 out of 5 at most`() {
        // 10 common words (1 to 10) and 6 small attached words (11 to 16).
        val others = (1..10).map { word(it, 1000 - it) }
        val small = (11..16).map { word(it, 900 - it, lesson = true) }
        val p = LearningPath(others + small, 20_000, emptyMap(), 1)
        val queue = p.newWordQueue()
        assertEquals(16, queue.size)
        // The first word is a common word (it has a sound), and the first group has 2 small attached words.
        assertTrue(!queue[0].inSmallWordsLesson)
        assertEquals(2, queue.take(5).count { it.inSmallWordsLesson })
        // Never more than 2 small attached words out of 5 consecutive words, as long as common words remain.
        queue.take(15).windowed(5).forEach { g -> assertTrue("group $g", g.count { it.inSmallWordsLesson } <= 2) }
        // Each list keeps its frequency order.
        assertEquals((1..10).toList(), queue.filter { !it.inSmallWordsLesson }.map { it.id })
        assertEquals((11..16).toList(), queue.filter { it.inSmallWordsLesson }.map { it.id })
        // Before their lesson, they wait behind all the others (nothing is lost).
        val waiting = LearningPath(others + small, 20_000, emptyMap(), 1, pronounsAllowed = false).newWordQueue()
        assertEquals((1..16).toList(), waiting.map { it.id })
    }

    @Test
    fun `a word says in how many days it comes back`() {
        assertEquals(null, ReviewCard(1).daysBeforeReview(10))
        assertEquals(null, ReviewCard(1, alreadyKnown = true, seenOn = 5, due = 12).daysBeforeReview(10))
        assertEquals(1, ReviewCard(1).introduced(true, 10).daysBeforeReview(10))
        assertEquals(0, ReviewCard(1).introduced(true, 5).daysBeforeReview(10))
    }

    @Test
    fun `you understand counts each word by its gauge and its occurrences`() {
        val words = listOf(word(1, 600), word(2, 300), word(3, 100))
        // Never seen: 0.
        assertEquals(0.0, Comprehension.understood(words, emptyMap()), 1e-9)
        // Just learned: it counts a little, but not fully.
        val learned = ReviewCard(1).introduced(passedQuiz = true, today = 0)
        val c1 = Comprehension.understood(words, mapOf(1 to learned))
        assertTrue("just learned: $c1", c1 > 0.0 && c1 < 0.6 * 0.2)
        assertEquals(0.6 * learned.mastery, c1, 1e-6)
        // « Je le connais déjà »: fully.
        assertEquals(0.6, Comprehension.understood(words, mapOf(1 to ReviewCard(1, alreadyKnown = true))), 1e-9)
        // Learned (stability beyond 21 days): fully, like a known word.
        val solid = ReviewCard(2, stability = 40.0, difficulty = 5.0, seenOn = 0, lastReviewDay = 0)
        assertEquals(0.3, Comprehension.understood(words, mapOf(2 to solid)), 1e-9)
        // Missed: it falls back almost to zero.
        var missed = ReviewCard(1).introduced(true, 0)
        missed = missed.reviewed(true, 1).reviewed(true, missed.reviewed(true, 1).due!!)
        val before = Comprehension.understood(words, mapOf(1 to missed))
        missed = missed.reviewed(false, missed.due!! + 30)
        val after = Comprehension.understood(words, mapOf(1 to missed))
        assertTrue("missed: $before -> $after", after < before / 2 && after < 0.6 * 0.15)
        // « Vus » counts fully every word met.
        assertEquals(0.6, Comprehension.seen(words, mapOf(1 to learned)), 1e-9)
        // In a text, each occurrence counts: 1 1 1 3 → 3/4 of known words.
        val known = mapOf(1 to ReviewCard(1, alreadyKnown = true))
        assertEquals(0.75, Comprehension.understoodInText(intArrayOf(1, 1, 1, 3), known), 1e-9)
        // The learning path gives the same figure.
        assertEquals(0.6, LearningPath(words, 1000, known, 1).understood(), 1e-9)
    }

    @Test
    fun `the quiz offers plausible wrong answers`() {
        val pronouns = listOf(
            Word(17, "ـهُ", "ه", null, Category.PARTICLE, 637, 80, "hou", "hu", "lui, cela", null, null, null, true, null),
            Word(23, "ـهُمْ", "هم", null, Category.PARTICLE, 464, 80, "houm", "hum", "eux", null, null, null, true, null),
            Word(28, "ـكُمْ", "كم", null, Category.PARTICLE, 395, 80, "koum", "kum", "vous", null, null, null, true, null),
            Word(40, "ـنا", "نا", null, Category.PARTICLE, 300, 80, "nâ", "nā", "nous", null, null, null, true, null),
            Word(45, "ـكَ", "ك", null, Category.PARTICLE, 290, 80, "ka", "ka", "toi", null, null, null, true, null)
        )
        val others = listOf(
            Word(20, "هُوَ", "هو", null, Category.PARTICLE, 481, 80, "houwa", "huwa", "il, lui", null, null, null, false, null),
            Word(21, "يَوْم", "يوم", null, Category.NOUN, 475, 80, "yawm", "yawm", "jour", null, null, null, false, null),
            Word(24, "أَرْض", "ارض", null, Category.NOUN, 461, 80, "ard", "arḍ", "terre", null, null, null, false, null),
            Word(
                3000, "رَمَضَان", "رمضان", null, Category.PROPER_NOUN, 1, null,
                "ramadân", "ramaḍān", "Ramadan", null, null, null, false, null
            )
        )
        val all = pronouns + others
        repeat(20) { seed ->
            val choices = QuizChoices.choices(pronouns[0], all, listOf(17, 21, 24), kotlin.random.Random(seed))
            assertEquals(4, choices.size)
            assertTrue(pronouns[0] in choices)
            // « il, lui » would also be a right answer for « lui, cela »: never offered.
            assertTrue(choices.none { it.id == 20 })
            // A rare word, of another part of speech, would be guessed by elimination.
            assertTrue(choices.none { it.id == 3000 })
            // For an attached pronoun, the wrong answers are mostly other attached pronouns.
            assertTrue("$choices", choices.count { it.inSmallWordsLesson } >= 3)
        }
    }

    @Test
    fun `streak of days`() {
        assertEquals(3, LearningPath.streak(setOf(8, 9, 10), 10))
        assertEquals(3, LearningPath.streak(setOf(8, 9, 10), 11)) // today not done yet: the streak holds
        assertEquals(0, LearningPath.streak(setOf(8, 9), 11))
    }

    @Test
    fun `search without vowels or accents`() {
        val w = Word(10, "كِتاب", "كتاب", null, Category.NOUN, 200, 80, "kitâb", "kitāb", "livre, écrit", null, null, null, false, null)
        assertNotNull(WordSearch.score(w, "كتاب"))
        assertNotNull(WordSearch.score(w, "كِتَاب"))
        assertNotNull(WordSearch.score(w, "kitab"))
        assertNotNull(WordSearch.score(w, "ecrit"))
        assertNull(WordSearch.score(w, "maison"))
    }
}
