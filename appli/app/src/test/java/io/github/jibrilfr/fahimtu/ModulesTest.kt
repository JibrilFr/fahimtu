package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.games.formLabel
import org.junit.Assert.assertEquals
import org.junit.Test

class ModulesTest {
    @Test
    fun `verb form labels`() {
        assertEquals("présent, ils", formLabel("présent 3MP"))
        assertEquals("passé, nous (passif)", formLabel("passé 1P (passif)"))
        assertEquals("impératif, vous", formLabel("impératif 2MP"))
        assertEquals("pluriel", formLabel("pluriel"))
    }
}
