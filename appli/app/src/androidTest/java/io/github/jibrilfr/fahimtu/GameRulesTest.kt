package io.github.jibrilfr.fahimtu

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.longClick
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.jibrilfr.fahimtu.ui.games.GameType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** The rules of a game: shown the first time only, then from the « ? » of the game. */
@RunWith(AndroidJUnit4::class)
class GameRulesTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun rulesShowOnceThenOnRequest() {
        skipOnboarding()
        launchApp().use {
            compose.waitForHome()
            compose.openTab(R.string.app_tab_games)
            compose.waitForText(text(R.string.games_play_all_words))
            compose.onNodeWithText(text(R.string.games_play_all_words)).performClick()

            // First time: the rules, without a button at first.
            val rule = text(R.string.games_rule_quiz)
            compose.waitForText(text(R.string.games_quiz_title))
            compose.onNodeWithText(text(R.string.games_quiz_title)).performClick()
            compose.waitForText(rule)
            assertFalse(compose.exists(hasText(text(R.string.games_rules_start))))
            compose.waitForText(text(R.string.games_rules_start))
            compose.onNodeWithText(text(R.string.games_rules_start)).performClick()
            compose.waitForText(text(R.string.games_direction_to_french))
            assertEquals(setOf(GameType.QUIZ.storedName), testApp.settings.current.gameRulesSeen)

            // In the game: the « ? » shows them again, and the question is still there afterwards.
            compose.onNodeWithContentDescription(text(R.string.cd_games_rules)).performClick()
            compose.waitForText(rule)
            compose.onNodeWithText(text(R.string.common_ok)).performClick()
            compose.waitForGone(hasText(rule))
            compose.waitForText(text(R.string.games_counter, 1, 10))

            // Second time: the game at once.
            compose.onNodeWithContentDescription(text(R.string.cd_games_quit)).performClick()
            compose.waitForText(text(R.string.games_quiz_title))
            compose.onNodeWithText(text(R.string.games_quiz_title)).performClick()
            compose.waitForText(text(R.string.games_direction_to_french))
            assertFalse(compose.exists(hasText(rule)))

            // From the list: a long press on the tile opens a menu, which leads to the rules.
            compose.onNodeWithContentDescription(text(R.string.cd_games_quit)).performClick()
            compose.waitForText(text(R.string.games_quiz_title))
            compose.onNodeWithText(text(R.string.games_quiz_title)).performTouchInput { longClick() }
            compose.waitForText(text(R.string.cd_games_rules))
            assertFalse(compose.exists(hasText(rule)))
            compose.onNodeWithText(text(R.string.cd_games_rules)).performClick()
            compose.waitForText(rule)
        }
    }
}
