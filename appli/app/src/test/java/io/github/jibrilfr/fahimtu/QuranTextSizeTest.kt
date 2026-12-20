package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.quran.QuranTextSize
import org.junit.Assert.assertEquals
import org.junit.Test

class QuranTextSizeTest {
    @Test
    fun `the size moves in steps of 5 percent and stays in its range`() {
        assertEquals(1.05f, QuranTextSize.rounded(1.06f), 0.001f)
        assertEquals(1.1f, QuranTextSize.rounded(1.08f), 0.001f)
        assertEquals(2f, QuranTextSize.rounded(3.4f), 0.001f)
        assertEquals(0.7f, QuranTextSize.rounded(0.1f), 0.001f)
    }
}
