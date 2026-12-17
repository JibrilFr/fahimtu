package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.quran.VersePhonetics
import org.junit.Assert.assertEquals
import org.junit.Test

/** The pronunciation of the words as they are written in the verses (checked on the whole Quran against the pipeline). */
class VersePhoneticsTest {
    private fun check(arabic: String, french: String, academic: String, pause: Boolean = false, isolatedLetters: Boolean = false) {
        assertEquals(arabic, french, VersePhonetics.transcribe(arabic, academic = false, pause = pause, isolatedLetters = isolatedLetters))
        assertEquals(arabic, academic, VersePhonetics.transcribe(arabic, academic = true, pause = pause, isolatedLetters = isolatedLetters))
    }

    @Test
    fun `al-Fatiha`() {
        check("بِسْمِ", "bismi", "bismi")
        check("ٱللَّهِ", "Allâhi", "Allāhi")
        check("ٱلرَّحْمَٰنِ", "ar-rahmâni", "ar-raḥmāni")
        check("ٱلرَّحِيمِ", "ar-rahîm", "ar-raḥīm", pause = true)
        check("ٱلْحَمْدُ", "al-hamdou", "al-ḥamdu")
        check("لِلَّهِ", "lillâhi", "lillāhi")
        check("ٱلْعَٰلَمِينَ", "al-‘âlamîn", "al-ʿālamīn", pause = true)
        check("نَعْبُدُ", "na‘boudou", "naʿbudu")
        check("ٱلْمَغْضُوبِ", "al-maghdoûbi", "al-maġḍūbi")
        check("ٱلضَّآلِّينَ", "ad-dâllîn", "aḍ-ḍāllīn", pause = true)
    }

    @Test
    fun `rules specific to the verse text`() {
        // tâ marbûta read « t » in the verse, waw carrying the small alif
        check("ٱلصَّلَوٰةَ", "as-salâta", "aṣ-ṣalāta")
        // connecting alif after a prefix: moon and sun article
        check("وَٱلْقَمَرِ", "wal-qamari", "wal-qamari")
        check("وَٱلشَّمْسِ", "wach-chamsi", "waš-šamsi")
        check("وَٱلَّذِينَ", "walladhîna", "wallaḏīna")
        // silent letter (small zero)
        check("أُو۟لَٰٓئِكَ", "oulâ'ika", "ulāʾika")
        // assimilation shadda at the start of the word: not doubled
        check("مِّن", "min", "min")
        // hamza carried by a tatweel
        check("سَـَٔاتِيكُم", "sa'âtîkoum", "saʾātīkum")
        check("يَـُٔودُهُۥ", "ya'oûdouhoû", "yaʾūduhū")
    }

    @Test
    fun `pause at the end of the verse`() {
        check("أَحَدٌۢ", "ahad", "aḥad", pause = true)
        check("أَحَدٌ", "ahadoun", "aḥadun")
        check("هُدًى", "houdan", "hudan")
        check("كُفُوًا", "koufouwan", "kufuwan")
    }

    @Test
    fun `isolated letters`() {
        check("الٓمٓ", "alif lâm mîm", "alif lām mīm", isolatedLetters = true)
        check("كٓهيعٓصٓ", "kâf hâ yâ ‘ayn sâd", "kāf hā yā ʿayn ṣād", isolatedLetters = true)
        check("حمٓ", "hâ mîm", "ḥā mīm", isolatedLetters = true)
    }
}
