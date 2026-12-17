package io.github.jibrilfr.fahimtu

import io.github.jibrilfr.fahimtu.ui.coran.PhonetiqueVerset
import org.junit.Assert.assertEquals
import org.junit.Test

/** La prononciation des mots tels qu'ils sont écrits dans les versets (vérifiée sur tout le Coran contre le pipeline). */
class PhonetiqueVersetTest {
    private fun verifie(arabe: String, fr: String, acad: String, pause: Boolean = false, lettresIsolees: Boolean = false) {
        assertEquals(arabe, fr, PhonetiqueVerset.transcrire(arabe, academique = false, pause = pause, lettresIsolees = lettresIsolees))
        assertEquals(arabe, acad, PhonetiqueVerset.transcrire(arabe, academique = true, pause = pause, lettresIsolees = lettresIsolees))
    }

    @Test
    fun alFatiha() {
        verifie("بِسْمِ", "bismi", "bismi")
        verifie("ٱللَّهِ", "Allâhi", "Allāhi")
        verifie("ٱلرَّحْمَٰنِ", "ar-rahmâni", "ar-raḥmāni")
        verifie("ٱلرَّحِيمِ", "ar-rahîm", "ar-raḥīm", pause = true)
        verifie("ٱلْحَمْدُ", "al-hamdou", "al-ḥamdu")
        verifie("لِلَّهِ", "lillâhi", "lillāhi")
        verifie("ٱلْعَٰلَمِينَ", "al-‘âlamîn", "al-ʿālamīn", pause = true)
        verifie("نَعْبُدُ", "na‘boudou", "naʿbudu")
        verifie("ٱلْمَغْضُوبِ", "al-maghdoûbi", "al-maġḍūbi")
        verifie("ٱلضَّآلِّينَ", "ad-dâllîn", "aḍ-ḍāllīn", pause = true)
    }

    @Test
    fun reglesDuVerset() {
        // tâ marbûta lue « t » dans le verset, waw qui porte le petit alif
        verifie("ٱلصَّلَوٰةَ", "as-salâta", "aṣ-ṣalāta")
        // alif de liaison après un préfixe : article lunaire et solaire
        verifie("وَٱلْقَمَرِ", "wal-qamari", "wal-qamari")
        verifie("وَٱلشَّمْسِ", "wach-chamsi", "waš-šamsi")
        verifie("وَٱلَّذِينَ", "walladhîna", "wallaḏīna")
        // lettre muette (petit zéro)
        verifie("أُو۟لَٰٓئِكَ", "oulâ'ika", "ulāʾika")
        // shadda d'assimilation en tête de mot : pas doublée
        verifie("مِّن", "min", "min")
        // hamza portée par un tatweel
        verifie("سَـَٔاتِيكُم", "sa'âtîkoum", "saʾātīkum")
        verifie("يَـُٔودُهُۥ", "ya'oûdouhoû", "yaʾūduhū")
    }

    @Test
    fun pauseEnFinDeVerset() {
        verifie("أَحَدٌۢ", "ahad", "aḥad", pause = true)
        verifie("أَحَدٌ", "ahadoun", "aḥadun")
        verifie("هُدًى", "houdan", "hudan")
        verifie("كُفُوًا", "koufouwan", "kufuwan")
    }

    @Test
    fun lettresIsolees() {
        verifie("الٓمٓ", "alif lâm mîm", "alif lām mīm", lettresIsolees = true)
        verifie("كٓهيعٓصٓ", "kâf hâ yâ ‘ayn sâd", "kāf hā yā ʿayn ṣād", lettresIsolees = true)
        verifie("حمٓ", "hâ mîm", "ḥā mīm", lettresIsolees = true)
    }
}
