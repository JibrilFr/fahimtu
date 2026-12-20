package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.QuranWordSounds
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuranWordSoundsTest {
    @Test
    fun `the sizes take three bytes each`() {
        assertArrayEquals(intArrayOf(1, 0, 70_000), QuranWordSounds.readSizes(byteArrayOf(0, 0, 1, 0, 0, 0, 1, 17, 112)))
    }

    @Test
    fun `a word is found after those of its surah`() {
        // Words 0 and 1: another surah. Word 3 has no sound.
        val sizes = intArrayOf(500, 500, 10, 0, 30)
        assertEquals(0L..9L, QuranWordSounds.placeOf(sizes, 2, 2))
        assertTrue(QuranWordSounds.placeOf(sizes, 2, 3).isEmpty())
        assertEquals(10L..39L, QuranWordSounds.placeOf(sizes, 2, 4))
    }
}
