package io.github.jibrilfr.fahimtu

import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isEnabled
import androidx.compose.ui.test.isSelected
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.ext.junit.runners.AndroidJUnit4
import io.github.jibrilfr.fahimtu.data.PhoneticsMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

/** First launch: the welcome, the questions one by one, the sounds (« Plus tard »: nothing downloaded), then Home. */
@RunWith(AndroidJUnit4::class)
class OnboardingTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    private fun answer(option: String) {
        // The answers come one by one: each can be touched as soon as it shows.
        val ready = hasText(option) and isEnabled() and hasClickAction()
        compose.waitFor(ready)
        // The welcome screen does not scroll: its button is always visible.
        runCatching { compose.onNode(ready).performScrollTo() }
        compose.onNode(ready).performClick()
    }

    @Test
    fun firstLaunchLeadsToHome() {
        launchApp().use {
            answer(text(R.string.common_start))
            answer(text(R.string.onboarding_alphabet_yes))
            // Back to the previous question, its answer kept, then down again.
            compose.waitForText(text(R.string.onboarding_phonetics_title))
            compose.onNodeWithContentDescription(text(R.string.cd_common_back)).performClick()
            compose.waitFor(hasText(text(R.string.onboarding_alphabet_yes)) and isSelected())
            answer(text(R.string.onboarding_alphabet_yes))
            answer(text(R.string.onboarding_phonetics_always))
            answer(text(R.string.onboarding_goal_option, 80))
            answer(plural(R.plurals.onboarding_pace_option, 5))
            // The plurals and the verb forms: none ticked.
            answer(text(R.string.onboarding_modules_none))
            // The sounds: not now, so that the test downloads nothing.
            answer(text(R.string.onboarding_sounds_later))
            // How it works: no button at first, then « C'est parti ».
            compose.waitForText(text(R.string.onboarding_explanation_title))
            assertFalse(compose.exists(hasText(text(R.string.onboarding_explanation_start))))
            compose.waitFor(hasText(text(R.string.onboarding_explanation_start)))
            compose.onNodeWithText(text(R.string.onboarding_explanation_start)).performClick()

            compose.waitForHome()
            val settings = testApp.settings.current
            assertTrue(settings.onboardingDone)
            assertTrue(settings.alphabetKnown)
            assertEquals(PhoneticsMode.ALWAYS, settings.phoneticsMode)
            assertEquals(80, settings.goal)
            assertEquals(5, settings.pace)
            // Nothing seen yet: the session of the day announces the 5 new words chosen.
            compose.waitFor(hasText(plural(R.plurals.home_new_words, 5), substring = true), timeoutMs = 5_000)
        }
    }
}
