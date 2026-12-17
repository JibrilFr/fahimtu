package io.github.jibrilfr.fahimtu.data

/**
 * Part of speech of a word, as stored in the word database ([label]).
 * [storedName] is the value saved in game word filters ("c:NOM"): it must never change.
 */
enum class Category(val label: String, val plural: String, val storedName: String) {
    NOUN("nom", "Noms", "NOM"),
    VERB("verbe", "Verbes", "VERBE"),
    PARTICLE("mot outil", "Mots outils", "OUTIL"),
    PROPER_NOUN("nom propre", "Noms propres", "PROPRE")
    ;

    companion object {
        fun fromLabel(text: String?): Category = entries.firstOrNull { it.label == text } ?: NOUN

        /** The category saved under [name] (throws if unknown, like `valueOf`). */
        fun fromStoredName(name: String): Category = entries.first { it.storedName == name }
    }
}

/** A base word (lemma) of the Quran. Its id is also its frequency rank. */
data class Word(
    val id: Int,
    val arabic: String,
    val bareArabic: String,
    val rootId: Int?,
    val category: Category,
    val occurrences: Int,
    val tier: Int?,
    val frenchPhonetic: String,
    val academicPhonetic: String,
    val meaning: String,
    val theme: String?,
    val knownInFrench: String?,
    val note: String?,
    val inSmallWordsLesson: Boolean,
    /** Example verse, "surah:verse:position". */
    val example: String?
) {
    val rank: Int get() = id
}

data class Root(val id: Int, val arabic: String, val letters: String, val meaning: String?)

data class ContextMeaning(val meaning: String, val share: Double, val example: Reference?)

data class WordForm(val form: String, val description: String, val occurrences: Int)

data class Morpheme(val key: String, val type: String, val arabic: String?, val name: String, val explanation: String)

data class Surah(val number: Int, val name: String, val meaning: String?, val verseCount: Int, val arabicName: String? = null)

/** A place in the Quran: surah, verse and, when known, the word position. */
data class Reference(val surah: Int, val verse: Int, val position: Int? = null) {
    override fun toString() = "$surah:$verse"

    companion object {
        fun parse(text: String?): Reference? {
            val p = text?.split(':')?.mapNotNull { it.toIntOrNull() } ?: return null
            return when (p.size) {
                2 -> Reference(p[0], p[1])
                3 -> Reference(p[0], p[1], p[2])
                else -> null
            }
        }
    }
}

/** A verse ready to display: its words (to highlight one of them) and its translation. */
data class Verse(val reference: Reference, val words: List<String>, val translation: String?)

/** Status of a word for the user (specification, §6). */
enum class Status(val label: String) {
    NEW("Nouveau"),
    LEARNING("En cours"),
    LEARNED("Su")
}

/** A part of a Quran word: prefix, base word or suffix (specification, §7). */
data class WordPart(val form: String, val role: String, val key: String?, val wordId: Int?)

/** A word as written in a verse. */
data class QuranWord(
    val reference: Reference,
    val form: String,
    val wordId: Int,
    val parts: List<WordPart>,
    /** Meaning of this word in this verse (QUL French word-by-word). */
    val meaningHere: String?
)

/** Timing of a recited verse: start and end of the verse, and of each word (ms, relative to the verse file). */
data class VerseTiming(val start: Int, val end: Int, val words: List<Triple<Int, Int, Int>>)
