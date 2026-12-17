package io.github.jibrilfr.fahimtu.data

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.res.stringResource
import io.github.jibrilfr.fahimtu.R

/**
 * Part of speech of a word, as stored in the word database ([databaseLabel]: a value of the database, never translated).
 * [storedName] is the value saved in game word filters ("c:NOM"): it must never change.
 * [labelRes] / [pluralRes]: the displayed names (« nom », « Noms »).
 */
enum class Category(val databaseLabel: String, @StringRes val labelRes: Int, @StringRes val pluralRes: Int, val storedName: String) {
    NOUN("nom", R.string.word_category_noun, R.string.word_category_nouns, "NOM"),
    VERB("verbe", R.string.word_category_verb, R.string.word_category_verbs, "VERBE"),
    PARTICLE("mot outil", R.string.word_category_particle, R.string.word_category_particles, "OUTIL"),
    PROPER_NOUN("nom propre", R.string.word_category_proper_noun, R.string.word_category_proper_nouns, "PROPRE")
    ;

    /** The displayed name, in lower case: « nom », « mot outil ». */
    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)

    /** The displayed name of the group: « Noms », « Mots outils ». */
    val plural: String
        @Composable @ReadOnlyComposable
        get() = stringResource(pluralRes)

    companion object {
        fun fromLabel(text: String?): Category = entries.firstOrNull { it.databaseLabel == text } ?: NOUN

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
enum class Status(@StringRes val labelRes: Int) {
    NEW(R.string.word_status_new),
    LEARNING(R.string.word_status_learning),
    LEARNED(R.string.word_status_learned);

    val label: String
        @Composable @ReadOnlyComposable
        get() = stringResource(labelRes)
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
