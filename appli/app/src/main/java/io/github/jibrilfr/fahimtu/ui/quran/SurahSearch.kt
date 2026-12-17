package io.github.jibrilfr.fahimtu.ui.coran

import io.github.jibrilfr.fahimtu.data.Surah
import io.github.jibrilfr.fahimtu.data.WordSearch

/**
 * Recherche d'une sourate par son nom, son sens ou son numéro, tolérante aux façons courantes de l'écrire
 * (audit n° 24) : « al baqara », « Al-Baqarah », « baqara », « yusuf », « nur », « ya sin », « 36 »…
 *
 * Les noms sont ramenés à une clé simple : sans accents, espaces, tirets ni apostrophes, sans l'article,
 * avec les graphies voisines confondues (ou/u, y/i, q/k, dj/j, sh/ch…) et les lettres doublées simplifiées.
 * Le sens se cherche par début de mot : « anges » ne trouve plus « Les Rangés ».
 */
object RechercheSourates {
    private val nonAlnum = Regex("[^a-z0-9]+")
    private val apostrophesEtTirets = Regex("['’‘ʿʾ`´-]")

    /** Quelques graphies courantes qui ne se déduisent pas des règles. */
    private val ALIAS = mapOf(
        12 to listOf("youssef", "yousef", "yusef"),
        47 to listOf("mohammed", "mohamed", "muhammad"),
        71 to listOf("noah")
    )
    private val doubles = Regex("(.)\\1+")

    /**
     * Retire l'article en tête : « al », « el », ou « a » + lettre solaire doublée (« achchams », « annas »).
     * Il doit rester au moins 3 lettres : « alaq » garde son « al ».
     */
    private fun sansArticle(t: String): String {
        val reste = when {
            t.startsWith("al") || t.startsWith("el") -> t.substring(2)
            listOf("ch", "sh", "th", "dh").any { t.startsWith("a$it$it") } -> t.substring(3)
            t.length > 2 && t[0] == 'a' && t[1] == t[2] && t[1] !in "aeiou" -> t.substring(2)
            else -> t
        }
        return if (reste.length >= 3) reste else t
    }

    /** Graphies voisines confondues, lettres doublées simplifiées, « h » ou « e » final muets. */
    private fun replier(t: String): String {
        var r = t.replace("ou", "u").replace("oo", "u").replace("dj", "j").replace("sh", "ch")
            .replace('q', 'k').replace('y', 'i').replace('w', 'u')
        r = r.replace(doubles, "$1")
        if (r.length > 3 && (r.endsWith("h") || r.endsWith("e"))) r = r.dropLast(1)
        return r
    }

    private fun brut(texte: String) = WordSearch.normalizeLatin(texte).replace(nonAlnum, "")

    /** Clé complète et clé sans l'article. */
    internal fun cles(texte: String): Pair<String, String> {
        val b = brut(texte)
        return replier(b) to replier(sansArticle(b))
    }

    /** Le sens en mots séparés par une espace, entouré d'espaces : « ␣l␣araignee␣ ». */
    private fun motsDuSens(texte: String) =
        " " + WordSearch.normalizeLatin(texte.replace(apostrophesEtTirets, " ")).replace(nonAlnum, " ").trim() + " "

    /** Une sourate préparée pour la recherche (calculé une seule fois). */
    class Indexee internal constructor(
        val sourate: Surah,
        internal val noms: List<Pair<String, String>>,
        internal val sens: String,
        internal val arabe: String
    )

    fun indexer(s: Surah) = Indexee(
        s,
        (listOf(s.name) + (ALIAS[s.number] ?: emptyList())).map { cles(it) },
        motsDuSens(s.meaning ?: ""),
        WordSearch.normalizeArabic(s.arabicName ?: "")
    )

    /** Les sourates qui répondent à [requete], les noms qui commencent par la recherche d'abord. */
    fun chercher(index: List<Indexee>, requete: String): List<Surah> {
        val q = requete.trim()
        if (q.isEmpty()) return index.map { it.sourate }
        q.toIntOrNull()?.let { n -> return index.filter { it.sourate.number == n }.map { it.sourate } }
        if (WordSearch.isArabic(q)) {
            val a = WordSearch.normalizeArabic(q)
            return index.filter { a.isNotEmpty() && it.arabe.contains(a) }.map { it.sourate }
        }
        val (complete, sansArt) = cles(q)
        val sens = motsDuSens(q).trimEnd()
        return index.mapNotNull { s ->
            val rang = when {
                s.noms.any { (c, sa) ->
                    (complete.isNotEmpty() && c.startsWith(complete)) || (sansArt.isNotEmpty() && sa.startsWith(sansArt))
                } -> 0

                s.noms.any { (c, sa) -> (complete.isNotEmpty() && c.contains(complete)) || (sansArt.length >= 3 && sa.contains(sansArt)) } -> 1

                sens.isNotBlank() && s.sens.contains(sens) -> 2

                else -> null
            }
            rang?.let { it to s.sourate }
        }.sortedBy { it.first }.map { it.second }
    }
}
