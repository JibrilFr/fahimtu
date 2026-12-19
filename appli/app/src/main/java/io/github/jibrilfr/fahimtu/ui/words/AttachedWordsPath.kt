package io.github.jibrilfr.fahimtu.ui.words

import androidx.annotation.StringRes
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.ui.graphics.vector.ImageVector
import io.github.jibrilfr.fahimtu.R
import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.Reference

/** The icon of « Les petits mots collés » everywhere (session, Words tab, word sheet). */
val TipIcon: ImageVector get() = Icons.Rounded.Lightbulb

/**
 * The single lesson of the first versions, in the progress database (stored value: do not change). It still means that
 * everything is done, and it is written again once the three mini-lessons are.
 */
const val ATTACHED_WORDS_LESSON = "petits_mots"

/** « Ne plus proposer », stored like a lesson in the progress (stored value: do not change). */
const val ATTACHED_WORDS_TIP_DECLINED = "petits_mots_refusee"

/**
 * A small attached word to discover. [key]: its key among the morphemes of the word database. [example]: a real word of
 * the Quran that carries it, already cut into pieces in the database. [before] → [after]: « livre » → « le livre ».
 */
data class AttachedPiece(val key: String, val example: Reference, @StringRes val before: Int, @StringRes val after: Int)

/** A one-minute lesson: a few pieces, one after the other, each one followed by a question. */
data class AttachedWordsMiniLesson(val number: Int, @StringRes val title: Int, val pieces: List<AttachedPiece>) {
    /** Stored value: do not change. */
    val storedKey: String get() = "petits_mots_$number"
}

/**
 * The path of « Les petits mots collés » (decision of 19/12/2026): three mini-lessons instead of a page of 27 lines.
 * They are offered one per session, once the user has had time to learn plain words.
 */
object AttachedWordsPath {
    private const val LORD = R.string.words_mini_lord

    val lessons = listOf(
        AttachedWordsMiniLesson(
            1,
            R.string.words_mini_title_1,
            listOf(
                AttachedPiece("ال|DET", Reference(2, 2, 2), R.string.words_mini_book, R.string.words_mini_the_book),
                AttachedPiece("و|CONJ", Reference(2, 177, 17), R.string.words_mini_the_book, R.string.words_mini_and_the_book),
                AttachedPiece("ب|P", Reference(3, 119, 7), R.string.words_mini_the_book, R.string.words_mini_by_the_book),
                AttachedPiece("ل|P", Reference(2, 230, 29), R.string.words_mini_people, R.string.words_mini_for_people)
            )
        ),
        AttachedWordsMiniLesson(
            2,
            R.string.words_mini_title_2,
            listOf(
                AttachedPiece("ف|CONJ", Reference(2, 31, 9), R.string.words_mini_he_said, R.string.words_mini_then_he_said),
                AttachedPiece("ك|P", Reference(2, 17, 2), R.string.words_mini_example, R.string.words_mini_like_example),
                AttachedPiece("س|FUT", Reference(2, 142, 1), R.string.words_mini_he_says, R.string.words_mini_he_will_say),
                AttachedPiece("أ|INTG", Reference(2, 30, 11), R.string.words_mini_you_place, R.string.words_mini_do_you_place)
            )
        ),
        AttachedWordsMiniLesson(
            3,
            R.string.words_mini_title_3,
            listOf(
                AttachedPiece("PRON|3MS", Reference(2, 124, 4), LORD, R.string.words_mini_his_lord),
                AttachedPiece("PRON|3MP", Reference(2, 46, 5), LORD, R.string.words_mini_their_lord),
                AttachedPiece("PRON|2MP", Reference(2, 76, 21), LORD, R.string.words_mini_your_plural_lord),
                AttachedPiece("PRON|1P", Reference(2, 128, 1), LORD, R.string.words_mini_our_lord),
                AttachedPiece("PRON|2MS", Reference(2, 30, 3), LORD, R.string.words_mini_your_lord)
            )
        )
    )

    /** Sessions start offering the lessons on the third day of work, or from this many learned words. */
    private const val MIN_EARLIER_DAYS = 2
    const val MIN_LEARNED_WORDS = 20

    /** After this many « Plus tard » in a row, the lessons no longer come back by themselves. */
    const val MAX_POSTPONEMENTS = 2

    fun isDone(lesson: AttachedWordsMiniLesson, done: Set<String>) = ATTACHED_WORDS_LESSON in done || lesson.storedKey in done

    fun doneCount(done: Set<String>): Int = lessons.count { isDone(it, done) }

    /** The next lesson to do, or null when the three are done. */
    fun next(done: Set<String>): AttachedWordsMiniLesson? = lessons.firstOrNull { !isDone(it, done) }

    /**
     * The lesson to offer at the start of a session (or of 5 more words), or null.
     * [earlierDays]: days of work before today; [learnedWords]: words already seen, without those already known.
     */
    fun toOffer(done: Set<String>, settings: AppSettings, today: Long, earlierDays: Int, learnedWords: Int): AttachedWordsMiniLesson? {
        val ready = earlierDays >= MIN_EARLIER_DAYS || learnedWords >= MIN_LEARNED_WORDS
        if (!ready || givenUp(done, settings) || settings.attachedWordsTipPostponedOn == today) return null
        return next(done)
    }

    /**
     * May the attached pronouns (« lui », « vous »…) come as new words? Only once their lesson is done, or if the user
     * does not want the lessons: otherwise they would wait forever.
     */
    fun pronounsAllowed(done: Set<String>, settings: AppSettings): Boolean = next(done) == null || givenUp(done, settings)

    private fun givenUp(done: Set<String>, settings: AppSettings) =
        ATTACHED_WORDS_TIP_DECLINED in done || settings.attachedWordsTipPostponements >= MAX_POSTPONEMENTS

    /** « Plus tard »: counted, with the day (it does not come back the same day). */
    fun postponed(settings: AppSettings, today: Long): AppSettings = settings.copy(
        attachedWordsTipPostponements = settings.attachedWordsTipPostponements + 1,
        attachedWordsTipPostponedOn = today
    )

    /** The stored keys once [lesson] is done: the last one also writes the key of the old single lesson. */
    fun keysWhenDone(lesson: AttachedWordsMiniLesson, done: Set<String>): List<String> {
        val after = done + lesson.storedKey
        return if (next(after) == null) listOf(lesson.storedKey, ATTACHED_WORDS_LESSON) else listOf(lesson.storedKey)
    }

    /**
     * The piece to ask again in today's session, among the lessons done: every other day only, a different one each time,
     * so that the pieces are not forgotten. Null otherwise.
     */
    fun reminder(done: Set<String>, today: Long): AttachedPiece? {
        val learned = lessons.filter { isDone(it, done) }.flatMap { it.pieces }
        if (learned.isEmpty() || today % 2 != 0L) return null
        return learned[((today / 2) % learned.size).toInt()]
    }

    /** The pieces offered as answers for [piece]: itself and two others of its lesson, in an order that depends on [seed]. */
    fun choices(piece: AttachedPiece, seed: Long): List<AttachedPiece> {
        val random = kotlin.random.Random(seed)
        val others = lessons.first { piece in it.pieces }.pieces - piece
        return (others.shuffled(random).take(2) + piece).shuffled(random)
    }
}
