package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.components.FieldPlace
import io.github.jibrilfr.fahimtu.ui.components.FloatingSearchRules
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_LESSON
import io.github.jibrilfr.fahimtu.ui.words.ATTACHED_WORDS_TIP_DECLINED
import io.github.jibrilfr.fahimtu.ui.words.isTipTileShown
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** The search of the lists (round glass button, unfolded search) and the tip tile of the Words tab. */
class FloatingSearchTest {
    private val fieldIndex = 2

    @Test
    fun `the field is in view at the top of the list`() {
        assertEquals(FieldPlace.IN_VIEW, FloatingSearchRules.place(fieldIndex, 0, fieldTop = 300, fieldBottom = 372))
        // Not laid out but still below (list not scrolled that far): no button.
        assertEquals(FieldPlace.IN_VIEW, FloatingSearchRules.place(fieldIndex, 0, null, null))
    }

    @Test
    fun `the field cut by the top of the list is partly hidden`() {
        assertEquals(FieldPlace.PARTLY_HIDDEN, FloatingSearchRules.place(fieldIndex, 2, fieldTop = -20, fieldBottom = 52))
    }

    @Test
    fun `the field above the top of the list is scrolled away`() {
        assertEquals(FieldPlace.SCROLLED_AWAY, FloatingSearchRules.place(fieldIndex, 3, fieldTop = -72, fieldBottom = 0))
        // No longer laid out: the list is further down.
        assertEquals(FieldPlace.SCROLLED_AWAY, FloatingSearchRules.place(fieldIndex, 10, null, null))
    }

    @Test
    fun `the round button only shows once the field has left the screen`() {
        assertFalse(FloatingSearchRules.isGlassShown(FieldPlace.IN_VIEW, expanded = false))
        assertFalse(FloatingSearchRules.isGlassShown(FieldPlace.PARTLY_HIDDEN, expanded = false))
        assertTrue(FloatingSearchRules.isGlassShown(FieldPlace.SCROLLED_AWAY, expanded = false))
        // Unfolded, the search stays shown wherever the list is.
        assertTrue(FloatingSearchRules.isGlassShown(FieldPlace.PARTLY_HIDDEN, expanded = true))
    }

    @Test
    fun `the unfolded search folds back at the top, or when scrolling with an empty field`() {
        assertTrue(FloatingSearchRules.foldsBackAt(FieldPlace.IN_VIEW))
        assertFalse(FloatingSearchRules.foldsBackAt(FieldPlace.PARTLY_HIDDEN))
        assertFalse(FloatingSearchRules.foldsBackAt(FieldPlace.SCROLLED_AWAY))
        assertTrue(FloatingSearchRules.foldsBackOnScroll(""))
        assertTrue(FloatingSearchRules.foldsBackOnScroll("  "))
        assertFalse(FloatingSearchRules.foldsBackOnScroll("baqara"))
    }

    @Test
    fun `a new search goes back to the top, or just under the field when unfolded`() {
        assertEquals(0, FloatingSearchRules.scrollTarget(expanded = false, fieldIndex))
        assertEquals(fieldIndex + 1, FloatingSearchRules.scrollTarget(expanded = true, fieldIndex))
    }

    @Test
    fun `the tip tile shows until the tip is done or declined`() {
        assertTrue(isTipTileShown(emptySet()))
        assertTrue(isTipTileShown(setOf("alphabet_1")))
        assertFalse(isTipTileShown(setOf(ATTACHED_WORDS_LESSON)))
        assertFalse(isTipTileShown(setOf(ATTACHED_WORDS_TIP_DECLINED)))
    }
}
