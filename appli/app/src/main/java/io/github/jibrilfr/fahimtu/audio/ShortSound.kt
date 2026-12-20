package io.github.jibrilfr.fahimtu.audio

import io.github.jibrilfr.fahimtu.data.Reference
import io.github.jibrilfr.fahimtu.data.VerseTiming

/** A short sound of the app, to know which button is playing (it then shows a square, to stop it). */
sealed interface ShortSound {
    /** A word of the « Mots » pack; [only]: without the words around it. */
    data class Word(val id: Int, val only: Boolean = false) : ShortSound

    /** A word of the Quran said on its own. */
    data class SingleWord(val reference: Reference) : ShortSound

    /** A whole verse, one word after the other. */
    data class WordByWord(val surah: Int, val verse: Int) : ShortSound

    /** A word in its verse, cut out of the recitation with the words around it. */
    data class VerseWord(val reference: Reference) : ShortSound

    /** A sound of the Alphabet, under a second. */
    data class LetterSound(val path: String) : ShortSound
}

private const val WORDS_BEFORE = 2
private const val MAX_BEFORE_MS = 6_000

/**
 * The part of the verse to play to hear the word at [position] (from 1): the 2 words before and the word after, like the
 * clips of the « Mots » pack (pipeline/audio/pack_words.py). Never outside the verse: nothing before its first word,
 * nothing after its last one. Only 1 word before when 2 would be too long. Null if the word has no timing.
 */
fun VerseTiming.partAround(position: Int): IntRange? {
    val i = words.indexOfFirst { it.first == position }
    if (i < 0) return null
    var first = maxOf(0, i - WORDS_BEFORE)
    while (first < i - 1 && words[i].second - words[first].second > MAX_BEFORE_MS) first++
    return words[first].second..words[minOf(i + 1, words.lastIndex)].third
}
