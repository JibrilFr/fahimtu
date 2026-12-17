package io.github.jibrilfr.fahimtu

import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Assert.assertEquals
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
        compose.waitForText(option)
        compose.onNodeWithText(option).performClick()
    }

    @Test
    fun firstLaunchLeadsToHome() {
        launchApp().use {
            answer(text(R.string.common_start))
            answer(text(R.string.onboarding_alphabet_yes))
            answer(text(R.string.onboarding_phonetics_yes))
            answer(text(R.string.onboarding_goal_option, 80))
            answer(plural(R.plurals.onboarding_pace_option, 5))
            // The modules (plurals, verb forms): none ticked, then « Continuer ».
            answer(text(R.string.common_continue))
            // The sounds: « Plus tard », so that the test downloads nothing.
            compose.waitForText(text(R.string.onboarding_sounds_yes))
            answer(text(R.string.common_later))

            compose.waitForHome()
            val settings = testApp.settings.current
            assertTrue(settings.onboardingDone)
            assertTrue(settings.alphabetKnown)
            assertEquals(80, settings.goal)
            assertEquals(5, settings.pace)
            // Nothing seen yet: the session of the day announces the 5 new words chosen.
            compose.waitFor(hasText(plural(R.plurals.home_new_words, 5), substring = true), timeoutMs = 5_000)
        }
    }
}
