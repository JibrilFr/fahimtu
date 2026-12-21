package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.data.PhoneticsMode
import io.github.jibrilfr.fahimtu.data.StoredSettings
import io.github.jibrilfr.fahimtu.ui.onboarding.OnboardingPosition
import io.github.jibrilfr.fahimtu.ui.onboarding.QuestionReveal
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The vertical onboarding and the three choices of phonetics (decisions of 19/12/2026). */
class OnboardingPositionTest {
    @Test
    fun `one can look back at the questions, and come down no further than the first one without an answer`() {
        var p = OnboardingPosition()
        assertFalse(p.canGoBack)
        assertEquals(p, p.back())
        repeat(3) { p = p.answered() }
        assertEquals(OnboardingPosition(3, 3), p)
        // The question on screen has no answer yet: no way further down.
        assertEquals(p, p.forward())
        p = p.back().back()
        assertEquals(OnboardingPosition(1, 3), p)
        assertTrue(p.canGoForward)
        assertEquals(OnboardingPosition(3, 3), p.forward().forward().forward())
        // Changing an earlier answer moves on to the next question, without losing the later ones.
        assertEquals(OnboardingPosition(2, 3), p.answered())
    }

    @Test
    fun `a question is written in a second at most`() {
        assertEquals(110L, QuestionReveal.wordDelay(3))
        assertTrue(QuestionReveal.wordDelay(14) * 14 <= 1_000)
        assertEquals(0L, QuestionReveal.wordDelay(0))
    }

    @Test
    fun `the phonetics of the Quran follows « Toujours » until it is switched itself`() {
        assertFalse(StoredSettings.read(emptyMap<String, Any>()).quranPhonetics)
        assertTrue(StoredSettings.read(mapOf("phonetique" to true, "phonetique_toujours" to true)).quranPhonetics)
        assertFalse(StoredSettings.read(mapOf("phonetique" to false, "phonetique_toujours" to true)).quranPhonetics)
        assertFalse(StoredSettings.read(mapOf("phonetique_toujours" to true, "phonetique_coran" to false)).quranPhonetics)
        assertTrue(StoredSettings.read(mapOf("phonetique_coran" to true)).quranPhonetics)
    }

    @Test
    fun `the phonetics has three modes, and the old setting keeps its meaning`() {
        assertEquals(PhoneticsMode.WITH_ANSWER, AppSettings().phoneticsMode)
        // Stored by the versions before the third choice.
        assertEquals(PhoneticsMode.NEVER, StoredSettings.read(mapOf("phonetique" to false)).phoneticsMode)
        assertEquals(PhoneticsMode.WITH_ANSWER, StoredSettings.read(mapOf("phonetique" to true)).phoneticsMode)
        assertEquals(PhoneticsMode.ALWAYS, StoredSettings.read(mapOf("phonetique" to true, "phonetique_toujours" to true)).phoneticsMode)
        PhoneticsMode.entries.forEach { assertEquals(it, AppSettings().withPhonetics(it).phoneticsMode) }
    }
}
