package io.github.jibrilfr.fahimtu.data

import java.text.Normalizer

/**
 * A word prepared for search and sorting: all the normalized forms are computed only once
 * (when the database loads), so that each typed letter costs almost nothing.
 *
 * "Padded" texts start and end with a space, and their words are separated by a single space:
 * « ␣jardin␣paradis␣ ». Searching « ␣paradis␣ » thus finds a whole word, « ␣para » the start of a word.
 */
class IndexedWord internal constructor(
    val word: Word,
    internal val arabic: String,
    /** The whole meaning, brackets included. */
    internal val meaning: String,
    /** The meaning without what is in brackets (« paradis (jardin le plus élevé) » → « paradis »). */
    internal val mainMeaning: String,
    /** Each of the comma-separated meanings, outside brackets (« poitrine, cœur » → poitrine ; coeur). */
    internal val exactMeanings: Set<String>,
    internal val phonetic: String,
    internal val academicPhonetic: String,
    /** Key of the "Arabic alphabet" sort. */
    val arabicKey: String,
    /** Key of the "meaning (A → Z)" sort. */
    val meaningKey: String
)

/** Search for a word in Arabic, French or phonetics, ignoring accents and Arabic vowels. */
object WordSearch {
    private val arabicDiacritics = Regex("[\\u0610-\\u061A\\u064B-\\u065F\\u0670\\u06D6-\\u06ED\\u0640]")
    private val alifs = Regex("[أإآٱ]")
    private val arabicLetters = Regex("[\\u0600-\\u06FF]")
    private val marks = Regex("\\p{Mn}+")
    private val apostrophes = Regex("['’‘ʿʾ`´-]")
    private val separators = Regex("[^a-z0-9]+")
    private val brackets = Regex("\\([^)]*\\)")

    /** Maximum number of results shown. */
    const val MAX_RESULTS = 200

    fun isArabic(text: String) = arabicLetters.containsMatchIn(text)

    /** Arabic without vowels or tatweel (nor the invisible joiner of small attached words), alifs unified (أ إ آ ٱ → ا), ى → ي, ة → ه. */
    fun normalizeArabic(text: String): String = text.replace(arabicDiacritics, "")
        .replace(alifs, "ا")
        .replace('ى', 'ي')
        .replace('ة', 'ه')
        .replace("ـ", "")
        .replace("‍", "")
        .trim()

    /** Lower case, ligatures split (« œ » → « oe », « æ » → « ae ») and accents removed. */
    private fun withoutAccents(text: String): String =
        Normalizer.normalize(text.lowercase().replace("œ", "oe").replace("æ", "ae"), Normalizer.Form.NFD)
            .replace(marks, "")

    /** Latin in lower case, without accents or apostrophes: « Allâh » → « allah », « cœur » → « coeur ». */
    fun normalizeLatin(text: String): String = withoutAccents(text).replace(apostrophes, "").trim()

    /** French: apostrophes and punctuation separate words (« coup d'œil » → « coup d oeil »). */
    private fun frenchWords(text: String): String = withoutAccents(text).replace(separators, " ").trim()

    /** Phonetics: apostrophes disappear (« fou'âd » → « fouad »), the rest separates words. */
    private fun phoneticWords(text: String): String = normalizeLatin(text).replace(separators, " ").trim()

    private fun padded(text: String) = " $text "

    fun index(word: Word): IndexedWord {
        val meaning = frenchWords(word.meaning)
        val withoutBrackets = word.meaning.replace(brackets, " ")
        return IndexedWord(
            word = word,
            arabic = normalizeArabic(word.arabic),
            meaning = padded(meaning),
            mainMeaning = padded(frenchWords(withoutBrackets)),
            exactMeanings = withoutBrackets.split(',', ';', '/').map(::frenchWords).filter { it.isNotEmpty() }.toSet(),
            phonetic = padded(phoneticWords(word.frenchPhonetic)),
            academicPhonetic = padded(phoneticWords(word.academicPhonetic)),
            arabicKey = normalizeArabic(word.arabic),
            meaningKey = meaning
        )
    }

    fun index(words: List<Word>): List<IndexedWord> = words.map(::index)

    /** The query, prepared once for all the words. */
    class Query internal constructor(
        val arabic: Boolean,
        /** Normalized Arabic, or French split into words. */
        internal val text: String,
        internal val phonetic: String
    ) {
        val isEmpty: Boolean get() = text.isEmpty() && phonetic.isEmpty()
    }

    fun query(text: String): Query = if (isArabic(text)) {
        Query(true, normalizeArabic(text), "")
    } else {
        Query(false, frenchWords(text), phoneticWords(text))
    }

    /**
     * 0: the whole text; 1: a whole word; 2: the start of a word; 3: elsewhere in a word (at least 3 letters);
     * null: absent.
     */
    private fun matchLevel(text: String, q: String): Int? = when {
        q.isEmpty() -> null
        text.length == q.length + 2 && text.contains(" $q ") -> 0
        text.contains(" $q ") -> 1
        text.contains(" $q") -> 2
        q.length >= 3 && text.contains(q) -> 3
        else -> null
    }

    /**
     * Match score (smaller = better), or null if the word does not match.
     * In order: one of the meanings exactly (« cœur » for « poitrine, cœur »), whole word, start of a word,
     * then the rest; at equal level, what is found only in brackets comes after.
     */
    fun score(m: IndexedWord, q: Query): Int? {
        if (q.isEmpty) return null
        if (q.arabic) {
            val text = q.text
            return when {
                m.arabic == text -> 0
                m.arabic.startsWith(text) -> 4
                text.length >= 2 && m.arabic.contains(text) -> 6
                else -> null
            }
        }
        return listOfNotNull(
            if (q.text.isNotEmpty() && q.text in m.exactMeanings) 0 else null,
            matchLevel(m.mainMeaning, q.text)?.let { maxOf(it, 1) * 2 },
            matchLevel(m.meaning, q.text)?.let { maxOf(it, 1) * 2 + 1 },
            matchLevel(m.phonetic, q.phonetic)?.let { it * 2 },
            matchLevel(m.academicPhonetic, q.phonetic)?.let { it * 2 }
        ).minOrNull()
    }

    /** Shortcut for a single word (tests): prefer [search] on a prepared index. */
    fun score(word: Word, query: String): Int? = score(index(word), query(query))

    /** The matching words, best first, then by frequency. A query without any letter finds nothing. */
    fun search(index: List<IndexedWord>, text: String, max: Int = MAX_RESULTS): List<Word> {
        val q = query(text)
        if (q.isEmpty) return emptyList()
        return index.mapNotNull { m -> score(m, q)?.let { m to it } }
            .sortedWith(compareBy({ it.second }, { it.first.word.id }))
            .take(max)
            .map { it.first.word }
    }
}
