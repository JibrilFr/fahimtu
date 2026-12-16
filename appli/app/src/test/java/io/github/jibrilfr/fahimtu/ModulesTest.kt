package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.jeux.etiquetteForme
import org.junit.Assert.assertEquals
import org.junit.Test

class ModulesTest {
    @Test
    fun `etiquettes des formes verbales`() {
        assertEquals("présent, ils", etiquetteForme("présent 3MP"))
        assertEquals("passé, nous (passif)", etiquetteForme("passé 1P (passif)"))
        assertEquals("impératif, vous", etiquetteForme("impératif 2MP"))
        assertEquals("pluriel", etiquetteForme("pluriel"))
    }
}
