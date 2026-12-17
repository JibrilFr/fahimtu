package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.AppSettings
import io.github.jibrilfr.fahimtu.ui.components.SoundState
import io.github.jibrilfr.fahimtu.ui.components.autoPlays
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_TIP_DECLINED
import io.github.jibrilfr.fahimtu.ui.words.AttachedWordsTipOffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** Decisions of 17/12/2026 in the evening: no sound by itself, and the tip offered before the first session. */
class AutoPlayAndTipTest {
    @Test
    fun `sounds no longer play by themselves by default`() {
        assertFalse(AppSettings().autoPlaySounds)
        assertFalse(autoPlays(requested = true, settingOn = AppSettings().autoPlaySounds, state = SoundState.AVAILABLE))
    }

    @Test
    fun `with the setting on, a sound plays by itself only where it is asked and available`() {
        assertTrue(autoPlays(requested = true, settingOn = true, state = SoundState.AVAILABLE))
        assertFalse(autoPlays(requested = false, settingOn = true, state = SoundState.AVAILABLE))
        assertFalse(autoPlays(requested = true, settingOn = true, state = SoundState.PACK_MISSING))
        assertFalse(autoPlays(requested = true, settingOn = true, state = SoundState.NO_RECORDING))
    }

    @Test
    fun `the tip is offered at the first session, neither done nor declined`() {
        val today = 20_000L
        assertTrue(AttachedWordsTipOffer.shouldOffer(emptySet(), AppSettings(), today))
        assertTrue(AttachedWordsTipOffer.shouldOffer(setOf("alphabet_1"), AppSettings(), today))
        assertFalse(AttachedWordsTipOffer.shouldOffer(setOf(ATTACHED_WORDS_LESSON), AppSettings(), today))
        assertFalse(AttachedWordsTipOffer.shouldOffer(setOf(ATTACHED_WORDS_TIP_DECLINED), AppSettings(), today))
    }

    @Test
    fun `later brings the tip back once, on a later day, then no more`() {
        val today = 20_000L
        val once = AttachedWordsTipOffer.postponed(AppSettings(), today)
        assertEquals(1, once.attachedWordsTipPostponements)
        assertEquals(today, once.attachedWordsTipPostponedOn)
        // Not again the same day.
        assertFalse(AttachedWordsTipOffer.shouldOffer(emptySet(), once, today))
        // Once more on a following day.
        assertTrue(AttachedWordsTipOffer.shouldOffer(emptySet(), once, today + 1))
        assertTrue(AttachedWordsTipOffer.shouldOffer(emptySet(), once, today + 5))
        // A second « Plus tard »: it no longer comes back by itself.
        val twice = AttachedWordsTipOffer.postponed(once, today + 1)
        assertFalse(AttachedWordsTipOffer.shouldOffer(emptySet(), twice, today + 30))
    }

    @Test
    fun `the tip is closed once done or declined`() {
        assertFalse(AttachedWordsTipOffer.closed(emptySet()))
        assertTrue(AttachedWordsTipOffer.closed(setOf(ATTACHED_WORDS_LESSON)))
        assertTrue(AttachedWordsTipOffer.closed(setOf(ATTACHED_WORDS_TIP_DECLINED)))
        // The stored value read by the Words tab: it must not change.
        assertEquals("petits_mots_refusee", ATTACHED_WORDS_TIP_DECLINED)
    }
}
