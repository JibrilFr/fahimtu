package io.github.jibrilfr.fahimtu.donnees

import java.text.Normalizer

/** Recherche d'un mot en arabe, en français ou en phonétique, sans tenir compte des accents ni des voyelles arabes. */
object Recherche {
    private val diacritiquesArabes = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val arabe = Regex("[\\u0600-\\u06FF]")

    fun estArabe(texte: String) = arabe.containsMatchIn(texte)

    /** Arabe sans voyelles ni tatweel, alifs unifiés (أ إ آ ٱ → ا), ى → ي, ة → ه. */
    fun normaliserArabe(texte: String): String =
        texte.replace(diacritiquesArabes, "")
            .replace(Regex("[أإآٱ]"), "ا")
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace("ـ", "")
            .trim()

    /** Latin en minuscules, sans accents ni apostrophes : « Allâh » → « allah ». */
    fun normaliserLatin(texte: String): String =
        Normalizer.normalize(texte.lowercase(), Normalizer.Form.NFD)
            .replace(Regex("\\p{Mn}+"), "")
            .replace(Regex("['’ʿʾ`-]"), "")
            .trim()

    /** Score de correspondance (plus petit = meilleur), ou null si le mot ne correspond pas. */
    fun score(mot: Mot, requete: String): Int? {
        if (requete.isBlank()) return 0
        return if (estArabe(requete)) {
            val q = normaliserArabe(requete)
            val m = normaliserArabe(mot.arabe)
            when {
                m == q -> 0
                m.startsWith(q) -> 1
                q.length >= 2 && m.contains(q) -> 2
                else -> null
            }
        } else {
            val q = normaliserLatin(requete)
            if (q.isEmpty()) return 0
            val sens = normaliserLatin(mot.sens)
            val mots = sens.split(Regex("[^a-z0-9]+")).filter { it.isNotEmpty() }
            val phon = normaliserLatin(mot.phonetiqueFr)
            val phonAcad = normaliserLatin(mot.phonetiqueAcad)
            when {
                mots.any { it == q } || phon == q || phonAcad == q -> 0
                mots.any { it.startsWith(q) } || phon.startsWith(q) || phonAcad.startsWith(q) -> 1
                q.length >= 3 && (sens.contains(q) || phon.contains(q)) -> 2
                else -> null
            }
        }
    }
}
