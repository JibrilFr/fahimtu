package io.github.jibrilfr.fahimtu

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.jibrilfr.fahimtu.review.StudyDay
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsPath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The first mini-lesson, offered on the third day, done to the end; and the examples of all the lessons. */
@RunWith(AndroidJUnit4::class)
class AttachedWordsLessonTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun firstLessonThenTheSession() {
        skipOnboarding()
        val today = StudyDay.today()
        testApp.progress.markActiveDay(today - 2)
        testApp.progress.markActiveDay(today - 1)
        launchApp().use {
            compose.waitForHome()
            compose.onNodeWithText(text(R.string.home_session_today)).performClick()
            val lesson = AttachedWordsPath.lessons.first()
            compose.waitForText(text(lesson.title))
            compose.onNodeWithText(text(R.string.words_attached_now)).performClick()

            val byKey = testApp.readyDatabase.morphemes.associateBy { it.key }
            val next = hasText(text(R.string.common_next)) and hasRole(Role.Button) and isEnabled()
            lesson.pieces.forEach { piece ->
                compose.waitForText(text(piece.after))
                compose.waitFor(next)
                compose.onNode(next).performClick()
                compose.waitForText(text(R.string.words_attached_question))
                compose.onNodeWithText(byKey.getValue(piece.key).name).performScrollTo().performClick()
                compose.waitFor(next)
                compose.onNode(next).performClick()
            }
            compose.waitForText(text(R.string.words_mini_done_title))
            compose.onNodeWithText(text(R.string.common_continue)).performClick()

            // The session says that it starts now.
            compose.waitForText(text(R.string.session_ready_title))
            assertEquals(1, AttachedWordsPath.doneCount(testApp.progress.lessons.value))
            compose.onNodeWithText(text(R.string.common_start)).performClick()
            // Then, the first time, how the new words go.
            compose.waitForText(text(R.string.games_rules_start))
            compose.onNodeWithText(text(R.string.games_rules_start)).performClick()
            compose.waitForText(text(R.string.session_new_word_badge))
        }
    }

    /** Each example is a real word of the database that carries its piece, and can be colored piece by piece. */
    @Test
    fun theExamplesCarryTheirPiece() {
        skipOnboarding()
        launchApp().use {
            compose.waitForHome()
            val database = testApp.readyDatabase
            val keys = database.morphemes.map { it.key }.toSet()
            AttachedWordsPath.lessons.flatMap { it.pieces }.forEach { piece ->
                val ref = piece.example
                val word = database.surahWords(ref.surah)[ref.verse - 1].first { it.reference.position == ref.position }
                assertTrue("${piece.key} at $ref", word.parts.any { it.key == piece.key } && piece.key in keys)
                assertEquals("$ref", word.form, word.parts.joinToString("") { it.form })
            }
        }
    }
}
