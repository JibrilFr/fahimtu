package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.RecitationState
import io.github.jibrilfr.fahimtu.ui.quran.PlayerMode
import io.github.jibrilfr.fahimtu.ui.quran.allowedDrag
import io.github.jibrilfr.fahimtu.ui.quran.playerMode
import io.github.jibrilfr.fahimtu.ui.quran.shiftToShow
import org.junit.Assert.assertEquals
import org.junit.Test

/** How the Quran moves around an open word, and the forms of the player. The reading zone goes from 100 to 500. */
class ReadingScrollTest {
    @Test
    fun `a verse already in the zone does not move`() {
        assertEquals(0f, shiftToShow(120f, 480f, 100f, 500f, toTop = false))
    }

    @Test
    fun `a verse under the sheet rises just above it`() {
        assertEquals(200f, shiftToShow(600f, 700f, 100f, 500f, toTop = false))
        // The recited verse goes up to the top.
        assertEquals(500f, shiftToShow(600f, 700f, 100f, 500f, toTop = true))
    }

    @Test
    fun `a verse under the header comes back down`() {
        assertEquals(-60f, shiftToShow(40f, 200f, 100f, 500f, toTop = false))
    }

    @Test
    fun `a long verse follows the finger up to its ends`() {
        // Finger up: until the end of the verse reaches the bottom of the zone.
        assertEquals(-50f, allowedDrag(-50f, 100f, 900f, 100f, 500f))
        assertEquals(-30f, allowedDrag(-50f, -270f, 530f, 100f, 500f))
        // Finger down: until its start reaches the top.
        assertEquals(20f, allowedDrag(50f, 80f, 900f, 100f, 500f))
    }

    @Test
    fun `a verse that fits does not follow the finger`() {
        assertEquals(0f, allowedDrag(-50f, 150f, 400f, 100f, 500f))
        assertEquals(0f, allowedDrag(50f, 150f, 400f, 100f, 500f))
    }

    @Test
    fun `the player is small when scrolling down, except for an error`() {
        val playing = RecitationState(2, 5, playing = true)
        assertEquals(PlayerMode.LISTEN, playerMode(null, wordByWord = false, compact = true))
        assertEquals(PlayerMode.FULL, playerMode(playing, wordByWord = false, compact = false))
        assertEquals(PlayerMode.SMALL, playerMode(playing, wordByWord = false, compact = true))
        assertEquals(PlayerMode.FULL, playerMode(playing.copy(error = "…"), wordByWord = false, compact = true))
        assertEquals(PlayerMode.WORD_BY_WORD, playerMode(playing, wordByWord = true, compact = false))
    }
}
