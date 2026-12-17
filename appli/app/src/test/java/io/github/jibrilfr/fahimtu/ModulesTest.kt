package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.games.PERSONS
import io.github.jibrilfr.fahimtu.ui.games.formLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class ModulesTest {
    /** The label, with the string resource of the person in place of its text. */
    private fun label(description: String) = formLabel(description) { "<$it>" }

    @Test
    fun `verb form labels`() {
        assertEquals("présent, <${R.string.games_person_3mp}>", label("présent 3MP"))
        assertEquals("passé, <${R.string.games_person_1p}> (passif)", label("passé 1P (passif)"))
        assertEquals("impératif, <${R.string.games_person_2mp}>", label("impératif 2MP"))
        assertEquals("pluriel", label("pluriel"))
        // « vous deux », with or without the gender.
        assertEquals(PERSONS["2D"], PERSONS["2MD"])
    }
}
