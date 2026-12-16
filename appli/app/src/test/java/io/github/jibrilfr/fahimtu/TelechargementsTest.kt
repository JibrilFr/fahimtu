package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.audio.Recitateur
import io.github.jibrilfr.fahimtu.audio.Telechargements
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** Tailles annoncées dans Sons hors ligne (audit du 16/12/2026, n° 18). */
class TelechargementsTest {
    @Test
    fun `les tailles s'écrivent en français`() {
        assertEquals("1,7 Go", Telechargements.formaterTaille(1_709_000_000))
        assertEquals("26 Mo", Telechargements.formaterTaille(25_756_852))
        assertEquals("494 Ko", Telechargements.formaterTaille(494_145))
    }

    @Test
    fun `la taille estimée d'une sourate suit sa longueur`() {
        // Al-Baqara (286 versets) : environ 130 Mo chez Alafasy ; Al-Fâtiha (7 versets) : moins de 2 Mo.
        val baqara = Telechargements.tailleSourate(Recitateur.ALAFASY, 2, 286)
        val fatiha = Telechargements.tailleSourate(Recitateur.ALAFASY, 1, 7)
        assertTrue("Al-Baqara : $baqara", baqara in 100_000_000..160_000_000)
        assertTrue("Al-Fâtiha : $fatiha", fatiha in 200_000..2_000_000)
        // Abdul Basit en 192 kb/s pèse plus lourd qu'Al-Husary en 64 kb/s.
        assertTrue(Telechargements.tailleSourate(Recitateur.ABDUL_BASIT, 2, 286) > Telechargements.tailleSourate(Recitateur.HUSARY, 2, 286))
    }
}
