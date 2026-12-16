package io.github.jibrilfr.fahimtu.donnees

import java.text.Normalizer

/**
 * Un mot préparé pour la recherche et le tri : toutes les formes normalisées sont calculées une seule fois
 * (au chargement de la base), pour que chaque lettre tapée ne coûte presque rien.
 *
 * Les textes « entourés » commencent et finissent par une espace, et leurs mots sont séparés par une seule espace :
 * « ␣jardin␣paradis␣ ». Chercher « ␣paradis␣ » trouve ainsi un mot entier, « ␣para » un début de mot.
 */
class MotIndexe internal constructor(
    val mot: Mot,
    internal val arabe: String,
    /** Le sens entier, parenthèses comprises. */
    internal val sens: String,
    /** Le sens sans ce qui est entre parenthèses (« paradis (jardin le plus élevé) » → « paradis »). */
    internal val sensPrincipal: String,
    /** Chacun des sens séparés par une virgule, hors parenthèses (« poitrine, cœur » → poitrine ; coeur). */
    internal val sensExacts: Set<String>,
    internal val phonetique: String,
    internal val phonetiqueAcad: String,
    /** Clé du tri « alphabet arabe ». */
    val cleArabe: String,
    /** Clé du tri « sens (A → Z) ». */
    val cleSens: String,
)

/** Recherche d'un mot en arabe, en français ou en phonétique, sans tenir compte des accents ni des voyelles arabes. */
object Recherche {
    private val diacritiquesArabes = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val alifs = Regex("[أإآٱ]")
    private val arabe = Regex("[\\u0600-\\u06FF]")
    private val marques = Regex("\\p{Mn}+")
    private val apostrophes = Regex("['’‘ʿʾ`´-]")
    private val separateurs = Regex("[^a-z0-9]+")
    private val parentheses = Regex("\\([^)]*\\)")

    /** Nombre maximum de résultats affichés. */
    const val MAX_RESULTATS = 200

    fun estArabe(texte: String) = arabe.containsMatchIn(texte)

    /** Arabe sans voyelles ni tatweel (ni liant invisible des petits mots collés), alifs unifiés (أ إ آ ٱ → ا), ى → ي, ة → ه. */
    fun normaliserArabe(texte: String): String =
        texte.replace(diacritiquesArabes, "")
            .replace(alifs, "ا")
            .replace('ى', 'ي')
            .replace('ة', 'ه')
            .replace("ـ", "")
            .replace("‍", "")
            .trim()

    /** Minuscules, ligatures défaites (« œ » → « oe », « æ » → « ae ») et accents retirés. */
    private fun sansAccents(texte: String): String =
        Normalizer.normalize(texte.lowercase().replace("œ", "oe").replace("æ", "ae"), Normalizer.Form.NFD)
            .replace(marques, "")

    /** Latin en minuscules, sans accents ni apostrophes : « Allâh » → « allah », « cœur » → « coeur ». */
    fun normaliserLatin(texte: String): String = sansAccents(texte).replace(apostrophes, "").trim()

    /** Français : les apostrophes et la ponctuation séparent les mots (« coup d'œil » → « coup d oeil »). */
    private fun motsFrancais(texte: String): String = sansAccents(texte).replace(separateurs, " ").trim()

    /** Phonétique : les apostrophes disparaissent (« fou'âd » → « fouad »), le reste sépare les mots. */
    private fun motsPhonetiques(texte: String): String = normaliserLatin(texte).replace(separateurs, " ").trim()

    private fun entoure(texte: String) = " $texte "

    fun indexer(mot: Mot): MotIndexe {
        val sens = motsFrancais(mot.sens)
        val sansParentheses = mot.sens.replace(parentheses, " ")
        return MotIndexe(
            mot = mot,
            arabe = normaliserArabe(mot.arabe),
            sens = entoure(sens),
            sensPrincipal = entoure(motsFrancais(sansParentheses)),
            sensExacts = sansParentheses.split(',', ';', '/').map(::motsFrancais).filter { it.isNotEmpty() }.toSet(),
            phonetique = entoure(motsPhonetiques(mot.phonetiqueFr)),
            phonetiqueAcad = entoure(motsPhonetiques(mot.phonetiqueAcad)),
            cleArabe = normaliserArabe(mot.arabe),
            cleSens = sens,
        )
    }

    fun indexer(mots: List<Mot>): List<MotIndexe> = mots.map(::indexer)

    /** La requête, préparée une fois pour tous les mots. */
    class Requete internal constructor(
        val arabe: Boolean,
        /** Arabe normalisé, ou français découpé en mots. */
        internal val texte: String,
        internal val phonetique: String,
    ) {
        val vide: Boolean get() = texte.isEmpty() && phonetique.isEmpty()
    }

    fun requete(texte: String): Requete =
        if (estArabe(texte)) Requete(true, normaliserArabe(texte), "")
        else Requete(false, motsFrancais(texte), motsPhonetiques(texte))

    /**
     * 0 : tout le texte ; 1 : mot entier ; 2 : début d'un mot ; 3 : ailleurs dans un mot (3 lettres au moins) ;
     * null : absent.
     */
    private fun niveau(texte: String, q: String): Int? = when {
        q.isEmpty() -> null
        texte.length == q.length + 2 && texte.contains(" $q ") -> 0
        texte.contains(" $q ") -> 1
        texte.contains(" $q") -> 2
        q.length >= 3 && texte.contains(q) -> 3
        else -> null
    }

    /**
     * Score de correspondance (plus petit = meilleur), ou null si le mot ne correspond pas.
     * Dans l'ordre : un des sens exactement (« cœur » pour « poitrine, cœur »), mot entier, début de mot,
     * puis le reste ; à niveau égal, ce qui est trouvé seulement entre parenthèses passe après.
     */
    fun score(m: MotIndexe, r: Requete): Int? {
        if (r.vide) return null
        if (r.arabe) {
            val q = r.texte
            return when {
                m.arabe == q -> 0
                m.arabe.startsWith(q) -> 4
                q.length >= 2 && m.arabe.contains(q) -> 6
                else -> null
            }
        }
        return listOfNotNull(
            if (r.texte.isNotEmpty() && r.texte in m.sensExacts) 0 else null,
            niveau(m.sensPrincipal, r.texte)?.let { maxOf(it, 1) * 2 },
            niveau(m.sens, r.texte)?.let { maxOf(it, 1) * 2 + 1 },
            niveau(m.phonetique, r.phonetique)?.let { it * 2 },
            niveau(m.phonetiqueAcad, r.phonetique)?.let { it * 2 },
        ).minOrNull()
    }

    /** Raccourci pour un mot seul (tests) : préférer [chercher] sur un index préparé. */
    fun score(mot: Mot, requete: String): Int? = score(indexer(mot), requete(requete))

    /** Les mots qui correspondent, les meilleurs d'abord, puis par fréquence. Une requête sans lettre ne trouve rien. */
    fun chercher(index: List<MotIndexe>, texte: String, max: Int = MAX_RESULTATS): List<Mot> {
        val r = requete(texte)
        if (r.vide) return emptyList()
        return index.mapNotNull { m -> score(m, r)?.let { m to it } }
            .sortedWith(compareBy({ it.second }, { it.first.mot.id }))
            .take(max)
            .map { it.first.mot }
    }
}
