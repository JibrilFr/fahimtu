package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.isolateArabic
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Test

/** Arabic words inside a French text are isolated (FSI … PDI) so that they display in the right order. */
class ArabicIsolationTest {
    private val fsi = "⁨"
    private val pdi = "⁩"

    @Test
    fun `each Arabic word is isolated, the arrow stays between them`() {
        assertEquals("${fsi}قَلْب$pdi → ${fsi}قُلُوب$pdi", "قَلْب → قُلُوب".isolateArabic())
    }

    @Test
    fun `consecutive Arabic words stay together`() {
        assertEquals("Pluriel : ${fsi}يَوْمَ ٱلْحَسْرَة$pdi (19:39).", "Pluriel : يَوْمَ ٱلْحَسْرَة (19:39).".isolateArabic())
    }

    @Test
    fun `a text without Arabic does not change`() {
        val text = "cœur, esprit"
        assertSame(text, text.isolateArabic())
    }
}
