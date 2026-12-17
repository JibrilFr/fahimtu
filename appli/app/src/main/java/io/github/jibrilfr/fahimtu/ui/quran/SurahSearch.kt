package io.github.jibrilfr.fahimtu.ui.quran

import io.github.jibrilfr.fahimtu.data.Surah
import io.github.jibrilfr.fahimtu.data.WordSearch

/**
 * Search for a surah by its name, its meaning or its number, tolerant of the usual ways of spelling it
 * (audit no. 24): « al baqara », « Al-Baqarah », « baqara », « yusuf », « nur », « ya sin », « 36 »…
 *
 * Names are reduced to a simple key: without accents, spaces, hyphens or apostrophes, without the article,
 * with neighbouring spellings merged (ou/u, y/i, q/k, dj/j, sh/ch…) and doubled letters simplified.
 * The meaning is searched by word start: « anges » no longer finds « Les Rangés ».
 */
object SurahSearch {
    private val nonAlnum = Regex("[^a-z0-9]+")
    private val apostrophesAndHyphens = Regex("['’‘ʿʾ`´-]")

    /** A few common spellings that cannot be deduced from the rules. */
    private val ALIASES = mapOf(
        12 to listOf("youssef", "yousef", "yusef"),
        47 to listOf("mohammed", "mohamed", "muhammad"),
        71 to listOf("noah")
    )
    private val doubled = Regex("(.)\\1+")

    /**
     * Removes the leading article: « al », « el », or « a » + doubled sun letter (« achchams », « annas »).
     * At least 3 letters must remain: « alaq » keeps its « al ».
     */
    private fun withoutArticle(t: String): String {
        val rest = when {
            t.startsWith("al") || t.startsWith("el") -> t.substring(2)
            listOf("ch", "sh", "th", "dh").any { t.startsWith("a$it$it") } -> t.substring(3)
            t.length > 2 && t[0] == 'a' && t[1] == t[2] && t[1] !in "aeiou" -> t.substring(2)
            else -> t
        }
        return if (rest.length >= 3) rest else t
    }

    /** Neighbouring spellings merged, doubled letters simplified, silent final « h » or « e ». */
    private fun fold(t: String): String {
        var r = t.replace("ou", "u").replace("oo", "u").replace("dj", "j").replace("sh", "ch")
            .replace('q', 'k').replace('y', 'i').replace('w', 'u')
        r = r.replace(doubled, "$1")
        if (r.length > 3 && (r.endsWith("h") || r.endsWith("e"))) r = r.dropLast(1)
        return r
    }

    private fun raw(text: String) = WordSearch.normalizeLatin(text).replace(nonAlnum, "")

    /** Full key and key without the article. */
    internal fun keys(text: String): Pair<String, String> {
        val b = raw(text)
        return fold(b) to fold(withoutArticle(b))
    }

    /** The meaning as words separated by a space, surrounded by spaces: « ␣l␣araignee␣ ». */
    private fun meaningWords(text: String) =
        " " + WordSearch.normalizeLatin(text.replace(apostrophesAndHyphens, " ")).replace(nonAlnum, " ").trim() + " "

    /** A surah prepared for the search (computed only once). */
    class Indexed internal constructor(
        val surah: Surah,
        internal val names: List<Pair<String, String>>,
        internal val meaning: String,
        internal val arabic: String
    )

    fun index(s: Surah) = Indexed(
        s,
        (listOf(s.name) + (ALIASES[s.number] ?: emptyList())).map { keys(it) },
        meaningWords(s.meaning ?: ""),
        WordSearch.normalizeArabic(s.arabicName ?: "")
    )

    /** The surahs that match [query], names that start with the query first. */
    fun search(index: List<Indexed>, query: String): List<Surah> {
        val q = query.trim()
        if (q.isEmpty()) return index.map { it.surah }
        q.toIntOrNull()?.let { n -> return index.filter { it.surah.number == n }.map { it.surah } }
        if (WordSearch.isArabic(q)) {
            val a = WordSearch.normalizeArabic(q)
            return index.filter { a.isNotEmpty() && it.arabic.contains(a) }.map { it.surah }
        }
        val (full, noArticle) = keys(q)
        val meaning = meaningWords(q).trimEnd()
        return index.mapNotNull { s ->
            val rank = when {
                s.names.any { (f, na) ->
                    (full.isNotEmpty() && f.startsWith(full)) || (noArticle.isNotEmpty() && na.startsWith(noArticle))
                } -> 0

                s.names.any { (f, na) -> (full.isNotEmpty() && f.contains(full)) || (noArticle.length >= 3 && na.contains(noArticle)) } -> 1

                meaning.isNotBlank() && s.meaning.contains(meaning) -> 2

                else -> null
            }
            rank?.let { it to s.surah }
        }.sortedBy { it.first }.map { it.second }
    }
}
