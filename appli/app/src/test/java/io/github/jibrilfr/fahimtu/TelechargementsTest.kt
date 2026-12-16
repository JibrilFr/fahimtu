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

    @Test
    fun `une sourate arrêtée en route compte comme commencée, avec sa place`() {
        val fichiers = mapOf(
            // Al-Fâtiha complète.
            "001001.mp3" to 10L, "001002.mp3" to 10L, "001003.mp3" to 10L, "001004.mp3" to 10L,
            "001005.mp3" to 10L, "001006.mp3" to 10L, "001007.mp3" to 10L,
            // Al-Ikhlâs : deux versets sur quatre, et un morceau du troisième.
            "112001.mp3" to 5L, "112002.mp3" to 6L, "112003.mp3.part" to 2L,
            // Un fichier étranger ne compte pas.
            "notes.txt" to 100L,
        )
        val bilan = Telechargements.bilanRecitation(fichiers, listOf(1 to 7, 112 to 4, 114 to 6))
        assertEquals(mapOf(1 to 70L), bilan.completes)
        assertEquals(mapOf(112 to 13L), bilan.commencees)
    }
}
