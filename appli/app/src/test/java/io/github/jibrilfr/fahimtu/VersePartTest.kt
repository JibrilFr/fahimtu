package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.partAround
import io.github.jibrilfr.fahimtu.data.VerseTiming
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VersePartTest {
    /** 6 words of one second each. */
    private val verse = VerseTiming(0, 6_000, (1..6).map { Triple(it, (it - 1) * 1_000, it * 1_000) })

    @Test
    fun `a word is heard with the 2 words before and the word after`() {
        assertEquals(1_000..5_000, verse.partAround(4))
    }

    @Test
    fun `nothing is taken from the verses around`() {
        assertEquals(0..2_000, verse.partAround(1))
        assertEquals(0..3_000, verse.partAround(2))
        assertEquals(3_000..6_000, verse.partAround(6))
    }

    @Test
    fun `only one word before when they are very stretched`() {
        val stretched = VerseTiming(0, 10_000, listOf(Triple(1, 0, 5_000), Triple(2, 5_000, 8_000), Triple(3, 8_000, 10_000)))
        assertEquals(5_000..10_000, stretched.partAround(3))
    }

    @Test
    fun `a word without timing has no part`() = assertNull(verse.partAround(9))
}
