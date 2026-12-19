package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.review.HistoryAnswer
import io.github.jibrilfr.fahimtu.review.HistoryDay
import io.github.jibrilfr.fahimtu.review.SessionHistory
import io.github.jibrilfr.fahimtu.ui.games.WordSource
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** The history of the sessions, day by day (decision of 19/12/2026). */
class SessionHistoryTest {
    private fun quiz(day: Long, word: Int, right: Boolean = true) = HistoryAnswer(day, word, firstTime = true, missed = !right)

    private fun card(day: Long, word: Int, right: Boolean = true) = HistoryAnswer(day, word, firstTime = false, missed = !right)

    @Test
    fun `each day counts its new words and its reviews, the latest day first`() {
        val days = SessionHistory.days(
            listOf(quiz(10, 1), quiz(10, 2, right = false), card(11, 1), card(11, 2, right = false), card(11, 2), quiz(11, 3))
        )
        assertEquals(
            listOf(HistoryDay(11, listOf(3), listOf(1, 2), setOf(2)), HistoryDay(10, listOf(1, 2), emptyList(), setOf(2))),
            days
        )
        assertTrue(SessionHistory.days(emptyList()).isEmpty())
    }

    @Test
    fun `a word discovered and seen again the same day is counted once`() {
        val day = SessionHistory.days(listOf(quiz(10, 1), card(10, 1))).single()
        assertEquals(listOf(1), day.learned)
        assertTrue(day.reviewed.isEmpty())
    }

    @Test
    fun `the date is written in French, with the year only if it is another one`() {
        val today = LocalDate.of(2026, 12, 20).toEpochDay()
        assertEquals("vendredi 18 décembre", SessionHistory.dateLabel(today - 2, today))
        assertEquals("mercredi 31 décembre 2025", SessionHistory.dateLabel(LocalDate.of(2025, 12, 31).toEpochDay(), today))
    }

    @Test
    fun `the words of a day can be played again`() {
        val key = WordSource.ofWords(listOf(4, 12, 7))
        assertEquals(setOf(4, 12, 7), WordSource.wordIds(key))
        assertEquals(null, WordSource.wordIds("tous|p90"))
    }
}
