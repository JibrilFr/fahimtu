package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_TIP_DECLINED
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** « Les petits mots collés » in three mini-lessons (decision of 19/12/2026). */
class AttachedWordsPathTest {
    private val today = 20_000L
    private val lessons = AttachedWordsPath.lessons

    private fun offer(done: Set<String> = emptySet(), settings: AppSettings = AppSettings(), days: Int = 2, words: Int = 0) =
        AttachedWordsPath.toOffer(done, settings, today, days, words)

    @Test
    fun `the first lesson comes on the third day, or after 20 words`() {
        assertNull(offer(days = 0, words = 10))
        assertNull(offer(days = 1, words = 19))
        assertEquals(lessons[0], offer(days = 2, words = 10))
        assertEquals(lessons[0], offer(days = 0, words = 20))
    }

    @Test
    fun `the lessons come one after the other, then stop`() {
        val done = mutableSetOf<String>()
        lessons.forEachIndexed { i, lesson ->
            assertEquals(i, AttachedWordsPath.doneCount(done))
            assertEquals(lesson, offer(done))
            done += AttachedWordsPath.keysWhenDone(lesson, done)
        }
        assertNull(offer(done))
        // The key of the old single lesson is written too, and is enough on its own (older progress).
        assertTrue(ATTACHED_WORDS_LESSON in done)
        assertNull(offer(setOf(ATTACHED_WORDS_LESSON)))
        assertEquals(3, AttachedWordsPath.doneCount(setOf(ATTACHED_WORDS_LESSON)))
    }

    @Test
    fun `later brings the lesson back once on another day, never is respected`() {
        val once = AttachedWordsPath.postponed(AppSettings(), today)
        assertNull(offer(settings = once))
        assertNotNull(AttachedWordsPath.toOffer(emptySet(), once, today + 1, 3, 0))
        val twice = AttachedWordsPath.postponed(once, today + 1)
        assertNull(AttachedWordsPath.toOffer(emptySet(), twice, today + 30, 9, 99))
        assertNull(offer(done = setOf(ATTACHED_WORDS_TIP_DECLINED)))
    }

    @Test
    fun `the pronouns wait for their lesson, but not forever`() {
        assertFalse(AttachedWordsPath.pronounsAllowed(emptySet(), AppSettings()))
        assertFalse(AttachedWordsPath.pronounsAllowed(setOf(lessons[0].storedKey, lessons[1].storedKey), AppSettings()))
        assertTrue(AttachedWordsPath.pronounsAllowed(lessons.map { it.storedKey }.toSet(), AppSettings()))
        assertTrue(AttachedWordsPath.pronounsAllowed(setOf(ATTACHED_WORDS_LESSON), AppSettings()))
        assertTrue(AttachedWordsPath.pronounsAllowed(setOf(ATTACHED_WORDS_TIP_DECLINED), AppSettings()))
        assertTrue(AttachedWordsPath.pronounsAllowed(emptySet(), AppSettings(attachedWordsTipPostponements = 2)))
    }

    @Test
    fun `a learned piece is asked again every other day, each in turn`() {
        assertNull(AttachedWordsPath.reminder(emptySet(), today))
        val done = setOf(lessons[0].storedKey)
        assertNull(AttachedWordsPath.reminder(done, today + 1))
        val asked = (0L until 8L step 2).map { AttachedWordsPath.reminder(done, today + it) }
        assertEquals(lessons[0].pieces.toSet(), asked.toSet())
    }

    @Test
    fun `each question has three different answers, with the right one`() {
        lessons.flatMap { it.pieces }.forEach { piece ->
            val choices = AttachedWordsPath.choices(piece, seed = 7)
            assertEquals(3, choices.toSet().size)
            assertTrue(piece in choices)
        }
    }

    @Test
    fun `the stored keys never change`() {
        assertEquals(listOf("petits_mots_1", "petits_mots_2", "petits_mots_3"), lessons.map { it.storedKey })
        assertEquals("petits_mots", ATTACHED_WORDS_LESSON)
        assertEquals("petits_mots_refusee", ATTACHED_WORDS_TIP_DECLINED)
    }
}
