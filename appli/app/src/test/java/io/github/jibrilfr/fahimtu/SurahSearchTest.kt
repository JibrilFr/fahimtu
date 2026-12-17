package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.data.Surah
import io.github.jibrilfr.fahimtu.ui.quran.SurahSearch
import org.junit.Assert.assertEquals
import org.junit.Test

/** Surah search (audit no. 24): the usual ways of spelling a name must all find the surah. */
class SurahSearchTest {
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
    ).map { SurahSearch.index(it) }

    private fun first(query: String) = SurahSearch.search(index, query).firstOrNull()?.number

    @Test
    fun `common spellings of the names`() {
        listOf("al baqara", "Al-Baqarah", "baqara", "albaqara", "bakara").forEach { assertEquals(it, 2, first(it)) }
        listOf("yusuf", "youssef", "Yoûsouf", "yousouf").forEach { assertEquals(it, 12, first(it)) }
        listOf("nur", "nour", "an nur", "an-nour", "al nour").forEach { assertEquals(it, 24, first(it)) }
        listOf("ya sin", "yasin", "yassine", "Yâ-Sîn", "ya-sin").forEach { assertEquals(it, 36, first(it)) }
        listOf("ash shams", "ach-chams", "chams", "shams").forEach { assertEquals(it, 91, first(it)) }
        listOf("imran", "al imran", "aal imran", "ali imran").forEach { assertEquals(it, 3, first(it)) }
        listOf("alaq", "al alaq", "al-'alaq").forEach { assertEquals(it, 96, first(it)) }
        listOf("hajj", "al hajj", "hadj").forEach { assertEquals(it, 22, first(it)) }
        listOf("ankabut", "araignee", "fatiha", "al fatihah").forEach {
            assertEquals(it, it.let { q -> if (q == "ankabut" || q == "araignee") 29 else 1 }, first(it))
        }
        assertEquals(114, first("nas"))
    }

    @Test
    fun `number and meaning`() {
        assertEquals(listOf(36), SurahSearch.search(index, "36").map { it.number })
        assertEquals(2, first("vache"))
        // The database writes « L’Ouverture »: the straight apostrophe typed on the keyboard finds it too.
        assertEquals(1, first("l'ouverture"))
        assertEquals(3, first("famille d'imran"))
        // « anges » finds the Angels, not « Les Rangés »
        assertEquals(listOf(79), SurahSearch.search(index, "anges").map { it.number })
        assertEquals(emptyList<Int>(), SurahSearch.search(index, "xylophone").map { it.number })
        assertEquals(index.size, SurahSearch.search(index, "  ").size)
    }
}
