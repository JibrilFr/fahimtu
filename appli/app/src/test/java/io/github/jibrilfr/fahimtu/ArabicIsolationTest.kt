package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.mots.arabeIsole
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

class TextesArabesTest {
    private val fsi = "⁨"
    private val pdi = "⁩"

    @Test
    fun `chaque mot arabe est isole, la fleche reste entre les deux`() {
        assertEquals("${fsi}قَلْب$pdi → ${fsi}قُلُوب$pdi", "قَلْب → قُلُوب".arabeIsole())
    }

    @Test
    fun `des mots arabes qui se suivent restent ensemble`() {
        assertEquals("Pluriel : ${fsi}يَوْمَ ٱلْحَسْرَة$pdi (19:39).", "Pluriel : يَوْمَ ٱلْحَسْرَة (19:39).".arabeIsole())
    }

    @Test
    fun `un texte sans arabe ne change pas`() {
        val texte = "cœur, esprit"
        assertSame(texte, texte.arabeIsole())
    }
}
