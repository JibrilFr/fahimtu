package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.Downloads
import io.github.jibrilfr.fahimtu.audio.RecitationFiles
import io.github.jibrilfr.fahimtu.audio.Reciter
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Sizes shown in « Sons hors ligne » (audit of 16/12/2026, no. 18). */
class DownloadsTest {
    @Test
    fun `sizes are written in French`() {
        assertEquals("1,7 Go", Downloads.formatSize(1_709_000_000))
        assertEquals("26 Mo", Downloads.formatSize(25_756_852))
        assertEquals("494 Ko", Downloads.formatSize(494_145))
    }

    @Test
    fun `the estimated size of a surah follows its length`() {
        // Al-Baqara (286 verses): about 130 MB with Alafasy; Al-Fâtiha (7 verses): less than 2 MB.
        val baqara = RecitationFiles.estimatedSize(Reciter.ALAFASY, 2, 286)
        val fatiha = RecitationFiles.estimatedSize(Reciter.ALAFASY, 1, 7)
        assertTrue("Al-Baqara : $baqara", baqara in 100_000_000..160_000_000)
        assertTrue("Al-Fâtiha : $fatiha", fatiha in 200_000..2_000_000)
        // Abdul Basit at 192 kb/s weighs more than Al-Husary at 64 kb/s.
        assertTrue(RecitationFiles.estimatedSize(Reciter.ABDUL_BASIT, 2, 286) > RecitationFiles.estimatedSize(Reciter.HUSARY, 2, 286))
    }

    @Test
    fun `a surah stopped on the way counts as started, with its space`() {
        val files = mapOf(
            // Al-Fâtiha complete.
            "001001.mp3" to 10L, "001002.mp3" to 10L, "001003.mp3" to 10L, "001004.mp3" to 10L,
            "001005.mp3" to 10L, "001006.mp3" to 10L, "001007.mp3" to 10L,
            // Al-Ikhlâs: two verses out of four, and part of the third one.
            "112001.mp3" to 5L, "112002.mp3" to 6L, "112003.mp3.part" to 2L,
            // A foreign file does not count.
            "notes.txt" to 100L
        )
        val summary = RecitationFiles.summary(files, listOf(1 to 7, 112 to 4, 114 to 6))
        assertEquals(mapOf(1 to 70L), summary.complete)
        assertEquals(mapOf(112 to 13L), summary.started)
    }
}
