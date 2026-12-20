package io.github.jibrilfr.fahimtu

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasAnyDescendant
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onFirst
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/**
 * The session of the day: the tip « Les petits mots collés » put off with « Plus tard », the new words, the quiz, the end
 * screen, then Home, which now counts the words seen today.
 */
@RunWith(AndroidJUnit4::class)
class SessionTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private val next = hasText(text(R.string.common_next)) and hasRole(Role.Button)
    private val toQuiz = hasText(text(R.string.session_to_quiz)) and hasRole(Role.Button)
    private val end = hasText(text(R.string.session_end_title))

    /**
     * An answer of the quiz: a touchable line of text without a role (the buttons have one), in the page of the quiz
     * (Home stays underneath the session, with its touchable word tiles).
     */
    private val answer = hasClickAction() and isEnabled() and hasAnyText() and hasNoRole() and
        hasAnyAncestor(hasScrollAction() and hasAnyDescendant(hasText(text(R.string.session_quiz_title))))

    private fun click(matcher: SemanticsMatcher) = compose.onAllNodes(matcher).onFirst().performClick()

    /** All the texts on screen: they change with each accepted touch (new word, answer shown, next question…). */
    private fun screenTexts(): List<String> = runCatching {
        compose.onAllNodes(hasAnyText()).fetchSemanticsNodes().flatMap { n -> n.config[SemanticsProperties.Text].map { it.text } }
    }.getOrDefault(emptyList())

    @Test
    fun sessionOfTheDay() {
        val pace = 5
        skipOnboarding(pace)
        launchApp().use {
            compose.waitForHome()
            compose.onNodeWithText(text(R.string.home_session_today)).performClick()

            // The first time, how it goes; the lessons on the small attached words only come on the third day.
            compose.waitForText(plural(R.plurals.session_explanation_discover, pace))
            compose.waitForText(text(R.string.games_rules_start))
            compose.onNodeWithText(text(R.string.games_rules_start)).performClick()
            compose.waitFor(hasText(text(R.string.session_new_word_badge)))

            // New words (« Suivant », « Passer au quiz ») then quiz (any answer, then « Suivant »), until the end screen.
            // The session ignores a touch made right after a change of step (double tap): if the screen does not
            // change, the same touch is made again.
            var touches = 0
            while (!compose.exists(end)) {
                if (++touches > MAX_TOUCHES) {
                    compose.logScreen()
                    fail("The session did not end after $MAX_TOUCHES touches")
                }
                compose.waitOrLog { compose.exists(end) || compose.exists(toQuiz) || compose.exists(next) || compose.exists(answer) }
                val before = screenTexts()
                when {
                    compose.exists(end) -> Unit
                    compose.exists(toQuiz) -> click(toQuiz)
                    compose.exists(next) -> click(next)
                    else -> click(answer)
                }
                runCatching { compose.waitUntil(STEP_WAIT_MS) { screenTexts() != before } }
            }
            compose.waitFor(hasText(plural(R.plurals.session_end_learned, pace), substring = true))
            assertEquals(pace, testApp.progress.cards.value.values.count { it.seen })

            // Back to Home: the summary of the day counts the words seen.
            compose.onNodeWithText(text(R.string.session_end_back_home)).performScrollTo().performClick()
            val summary = text(R.string.home_today_summary, plural(R.plurals.home_new_words, pace))
            compose.waitForText(summary)

            // The history: today, its words, and the session to do again as cards.
            compose.onNodeWithText(summary).performClick()
            compose.waitForText(text(R.string.history_today))
            compose.onNodeWithText(text(R.string.history_today)).performClick()
            compose.waitForText(text(R.string.history_redo))
            compose.onNodeWithText(text(R.string.history_redo)).performClick()
            compose.waitForText(text(R.string.games_rules_start))
            compose.onNodeWithText(text(R.string.games_rules_start)).performClick()
            compose.waitForText(text(R.string.games_counter, 1, pace))
        }
    }

    private companion object {
        /** 5 words: 5 introductions and 5 questions with their « Suivant », and room for touches made again. */
        const val MAX_TOUCHES = 100
        const val STEP_WAIT_MS = 2_000L
    }
}
