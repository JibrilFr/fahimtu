package io.github.jibrilfr.fahimtu.review

import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One word answered in a session of [day]: discovered ([firstTime], its quiz) or reviewed as a card. */
data class HistoryAnswer(val day: Long, val wordId: Int, val firstTime: Boolean, val missed: Boolean)

/**
 * What was done on a study day. A word is counted once: among the [learned] ones the day it was discovered, otherwise
 * among the [reviewed] ones. [missed]: the words that got at least one wrong answer.
 */
data class HistoryDay(val day: Long, val learned: List<Int>, val reviewed: List<Int>, val missed: Set<Int>) {
    val words: List<Int> get() = learned + reviewed
}

/** The history of the sessions, day by day (decision of 19/12/2026), built from the answers already stored. */
object SessionHistory {
    /** The days of work, the latest first. [answers]: in the order they were given. */
    fun days(answers: List<HistoryAnswer>): List<HistoryDay> = answers.groupBy { it.day }.map { (day, ofDay) ->
        val learned = ofDay.filter { it.firstTime }.map { it.wordId }.distinct()
        HistoryDay(
            day,
            learned,
            ofDay.map { it.wordId }.distinct() - learned.toSet(),
            ofDay.filter { it.missed }.mapTo(HashSet()) { it.wordId }
        )
    }.sortedByDescending { it.day }

    /** « vendredi 18 décembre », with the year when it is not the current one. */
    fun dateLabel(day: Long, today: Long): String {
        val date = LocalDate.ofEpochDay(day)
        val pattern = if (date.year == LocalDate.ofEpochDay(today).year) "EEEE d MMMM" else "EEEE d MMMM yyyy"
        return date.format(DateTimeFormatter.ofPattern(pattern, Locale.FRANCE))
    }
}
