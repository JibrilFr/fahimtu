package io.github.jibrilfr.fahimtu.review

import io.github.jibrilfr.fahimtu.data.Status
import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId
import kotlin.math.min

/**
 * What the user knows about a word. No card = word never seen and not kept.
 * Days are "study days" (see [StudyDay]) counted in days since 1970.
 */
data class ReviewCard(
    val wordId: Int,
    val stability: Double? = null,
    val difficulty: Double? = null,
    /** Day when the word must come back for review. */
    val due: Long? = null,
    val lastReviewDay: Long? = null,
    /** Day of the first encounter (introduction). Null: the word is still « Nouveau ». */
    val seenOn: Long? = null,
    val repetitions: Int = 0,
    val lapses: Int = 0,
    /** « Je le connais déjà »: out of the learning path, counted as learned. */
    val alreadyKnown: Boolean = false,
    /** When the word was put in the kept words (milliseconds), null if it is not there. */
    val keptAt: Long? = null,
    val personalNote: String? = null,
    /**
     * When the word was marked « Je le connais déjà » (milliseconds), null if it is not. Used by the
     * "recently seen" sort: a word marked as known without ever being answered has no other date. Also null for
     * words marked as known before this date existed (they stay behind dated words).
     */
    val alreadyKnownAt: Long? = null
) {
    val seen: Boolean get() = seenOn != null || alreadyKnown
    val kept: Boolean get() = keptAt != null

    /**
     * The card ready to be saved: a word just marked as known gets the date [now] (it keeps its own if it already
     * had one), a word that no longer is loses it. All the screens that mark a word as known go through saving:
     * the date is set without them having to deal with it.
     */
    fun withKnownDate(now: Long): ReviewCard = when {
        alreadyKnown && alreadyKnownAt == null -> copy(alreadyKnownAt = now)
        !alreadyKnown && alreadyKnownAt != null -> copy(alreadyKnownAt = null)
        else -> this
    }

    val status: Status
        get() = when {
            alreadyKnown -> Status.LEARNED
            seenOn == null -> Status.NEW
            (stability ?: 0.0) >= LEARNED_THRESHOLD -> Status.LEARNED
            else -> Status.LEARNING
        }

    /** Mastery gauge, from 0 to 1: the stability relative to the « Su » threshold. */
    val mastery: Float
        get() = when {
            alreadyKnown -> 1f
            seenOn == null -> 0f
            else -> min(1.0, (stability ?: 0.0) / LEARNED_THRESHOLD).toFloat()
        }

    /**
     * The keys of the "recently seen" sort (largest first): the study day when the word was seen, then the
     * precise time to separate words of the same day. "Seen": the last answer ([lastAnswerTime], read from
     * the history) or the « Je le connais déjà ». A word that is only kept takes the date it was kept; -1: no date.
     */
    fun recentlySeenKeys(lastAnswerTime: Long?): Pair<Long, Long> {
        val day = listOfNotNull(lastReviewDay, alreadyKnownAt?.let(StudyDay::of)).maxOrNull() ?: keptAt?.let(StudyDay::of) ?: -1L
        val time = listOfNotNull(lastAnswerTime, alreadyKnownAt).maxOrNull() ?: keptAt ?: -1L
        return day to time
    }

    fun isDue(today: Long): Boolean = !alreadyKnown && seenOn != null && (due ?: Long.MAX_VALUE) <= today

    /** Days before the word comes back (0: today, or late), null if it is not in the review. */
    fun daysBeforeReview(today: Long): Int? =
        if (alreadyKnown || seenOn == null) null else due?.let { (it - today).coerceAtLeast(0).toInt() }

    /** First encounter: introduction then quiz. The word comes back the next day. */
    fun introduced(passedQuiz: Boolean, today: Long): ReviewCard {
        val m = Fsrs.first(if (passedQuiz) Fsrs.GOOD else Fsrs.AGAIN)
        return copy(
            stability = m.stability,
            difficulty = m.difficulty,
            due = today + 1,
            lastReviewDay = today,
            seenOn = today,
            repetitions = 1,
            lapses = if (passedQuiz) 0 else 1
        )
    }

    /** Answer to a review card: [known] is « Su », otherwise « Pas su ». */
    fun reviewed(known: Boolean, today: Long): ReviewCard {
        val before = Fsrs.Memory(stability ?: Fsrs.initialStability(Fsrs.GOOD), difficulty ?: Fsrs.initialDifficulty(Fsrs.GOOD))
        val days = today - (lastReviewDay ?: today)
        val m = Fsrs.after(before, if (known) Fsrs.GOOD else Fsrs.AGAIN, days)
        return copy(
            stability = m.stability,
            difficulty = m.difficulty,
            due = today + if (known) Fsrs.interval(m.stability) else 1,
            lastReviewDay = today,
            seenOn = seenOn ?: today,
            repetitions = repetitions + 1,
            lapses = lapses + if (known) 0 else 1
        )
    }

    /** Number of days before the word comes back if one answers « Su » now (shown on the button). */
    fun daysIfKnown(today: Long): Int = ((reviewed(true, today).due ?: today) - today).toInt()

    companion object {
        /** A word is « Su » (learned) when it holds three weeks without review. */
        const val LEARNED_THRESHOLD = 21.0
    }
}

/** The study day ends at 4 am, like in Anki: a late session counts for the day before. */
object StudyDay {
    const val ROLLOVER_HOUR = 4L

    fun today(now: LocalDateTime = LocalDateTime.now()): Long = now.minusHours(ROLLOVER_HOUR).toLocalDate().toEpochDay()

    /** The study day of a given time in milliseconds (phone time). */
    fun of(millis: Long): Long = today(LocalDateTime.ofInstant(Instant.ofEpochMilli(millis), ZoneId.systemDefault()))
}
