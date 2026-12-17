package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Surah
import io.github.jibrilfr.fahimtu.ui.coran.RechercheSourates
import org.junit.Assert.assertEquals
import org.junit.Test

/** Recherche des sourates (audit n° 24) : les façons courantes d'écrire un nom doivent toutes trouver la sourate. */
class RechercheSouratesTest {
    private val index = listOf(
        Surah(1, "Al-Fâtiha", "L’Ouverture", 7),
        Surah(2, "Al-Baqara", "La Vache", 286),
        Surah(3, "Âl ‘Imrân", "La Famille d’Imran", 200),
        Surah(12, "Yoûsouf", "Joseph", 111),
        Surah(22, "Al-Hadjdj", "Le Pèlerinage", 78),
        Surah(24, "An-Noûr", "La Lumière", 64),
        Surah(29, "Al-‘Ankaboût", "L’Araignée", 69),
        Surah(36, "Yâ-Sîn", "Yâ-Sîn", 83),
        Surah(37, "As-Sâffât", "Les Rangés", 182),
        Surah(79, "An-Nâzi‘ât", "Les Anges qui arrachent les âmes", 46),
        Surah(91, "Ach-Chams", "Le Soleil", 15),
        Surah(96, "Al-‘Alaq", "L’Adhérence", 19),
        Surah(114, "An-Nâs", "Les Hommes", 6)
    ).map { RechercheSourates.indexer(it) }

    private fun premier(requete: String) = RechercheSourates.chercher(index, requete).firstOrNull()?.number

    @Test
    fun nomsCourants() {
        listOf("al baqara", "Al-Baqarah", "baqara", "albaqara", "bakara").forEach { assertEquals(it, 2, premier(it)) }
        listOf("yusuf", "youssef", "Yoûsouf", "yousouf").forEach { assertEquals(it, 12, premier(it)) }
        listOf("nur", "nour", "an nur", "an-nour", "al nour").forEach { assertEquals(it, 24, premier(it)) }
        listOf("ya sin", "yasin", "yassine", "Yâ-Sîn", "ya-sin").forEach { assertEquals(it, 36, premier(it)) }
        listOf("ash shams", "ach-chams", "chams", "shams").forEach { assertEquals(it, 91, premier(it)) }
        listOf("imran", "al imran", "aal imran", "ali imran").forEach { assertEquals(it, 3, premier(it)) }
        listOf("alaq", "al alaq", "al-'alaq").forEach { assertEquals(it, 96, premier(it)) }
        listOf("hajj", "al hajj", "hadj").forEach { assertEquals(it, 22, premier(it)) }
        listOf("ankabut", "araignee", "fatiha", "al fatihah").forEach {
            assertEquals(it, it.let { q -> if (q == "ankabut" || q == "araignee") 29 else 1 }, premier(it))
        }
        assertEquals(114, premier("nas"))
    }

    @Test
    fun numeroEtSens() {
        assertEquals(listOf(36), RechercheSourates.chercher(index, "36").map { it.number })
        assertEquals(2, premier("vache"))
        // La base écrit « L’Ouverture » : l'apostrophe droite tapée au clavier la trouve aussi.
        assertEquals(1, premier("l'ouverture"))
        assertEquals(3, premier("famille d'imran"))
        // « anges » trouve les Anges, pas « Les Rangés »
        assertEquals(listOf(79), RechercheSourates.chercher(index, "anges").map { it.number })
        assertEquals(emptyList<Int>(), RechercheSourates.chercher(index, "xylophone").map { it.number })
        assertEquals(index.size, RechercheSourates.chercher(index, "  ").size)
    }
}
