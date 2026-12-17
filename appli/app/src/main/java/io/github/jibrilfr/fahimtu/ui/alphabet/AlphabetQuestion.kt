package io.github.jibrilfr.fahimtu.ui.alphabet

import io.github.jibrilfr.fahimtu.data.Category
import io.github.jibrilfr.fahimtu.data.Word
import io.github.jibrilfr.fahimtu.ui.AppContext
import java.io.File
import kotlin.random.Random

/** A question of an alphabet exercise: a sound to hear or a text to read, and choices. */
data class AlphabetQuestion(
    val sound: File?,
    val arabic: String?,
    val prompt: String,
    val choices: List<String>,
    val arabicChoices: Boolean,
    val correctIndex: Int,
    val explanation: String? = null,
    /** The word of the database, to listen to it after the answer (« Mots » sound pack). */
    val wordId: Int? = null
)

/** The exercises of a letter family lesson. */
internal fun familyQuestions(ctx: AppContext, family: LetterFamily, random: Random, academic: Boolean): List<AlphabetQuestion> {
    val here = family.letterNumbers.map(::letter)
    if (here.size == 1) return singleLetterQuestions(ctx, here.first(), random, academic)
    // The decoys: the family first, then the letters already seen, if needed the next ones.
    val before = LETTERS.filter { it.number < family.letterNumbers.first() }
    val after = LETTERS.filter { it.number > family.letterNumbers.last() && it.number - family.letterNumbers.last() <= 4 }
    // Three types of questions, as many of each: hear (0), read (1), find (2).
    val types = List(6) { it % 3 }.shuffled(random)
    val offset = random.nextInt(3)
    val questions = List(6) { i ->
        val letter = here[i % here.size]
        // Each letter with different vowels: never the same question twice.
        val vowel = Vowel.entries[(i / here.size + offset) % 3]
        // In French writing, the strong letter carries its clarification (« ta (t appuyé) »): ت and ط stay distinct.
        val reading = letter.transcriptionWithHint(vowel, academic)
        // Never two choices written the same way.
        val seen = mutableSetOf(reading)
        val decoys = (here.filter { it != letter }.shuffled(random) + before.shuffled(random) + after.shuffled(random))
            .filter { seen.add(it.transcriptionWithHint(vowel, academic)) }.take(3)
        val choices = (decoys + letter).shuffled(random)
        val correctIndex = choices.indexOf(letter)
        val sound = ctx.syllableSound(letter, vowel)
        val explanation =
            "${inlineArabic(letter.syllable(vowel))} = « $reading » : ${letter.nameWithHint(academic)}, " +
                "avec ${vowel.arabicName} (${vowel.markDescription()})."
        when (if (types[i] == 0 && sound == null) 2 else types[i]) {
            0 -> AlphabetQuestion(
                sound,
                null,
                "Quelle syllabe entends-tu ?",
                choices.map { it.syllable(vowel) },
                true,
                correctIndex,
                explanation
            )

            1 -> AlphabetQuestion(
                null,
                letter.syllable(vowel),
                "Comment se lit cette syllabe ?",
                choices.map { it.transcriptionWithHint(vowel, academic) },
                false,
                correctIndex,
                explanation
            )

            else -> AlphabetQuestion(
                null,
                null,
                "Où lis-tu « $reading » ?",
                choices.map { it.syllable(vowel) },
                true,
                correctIndex,
                explanation
            )
        }
    }
    return questions.shuffled(random)
}

/** The small mark of the vowel, in words. */
private fun Vowel.markDescription() = when (this) {
    Vowel.A -> "un trait dessus"
    Vowel.I -> "un trait dessous"
    Vowel.U -> "un petit ${inlineArabic("و")} dessus"
}

/**
 * The alif lesson has only one letter: the questions are about the vowel it carries (أَ, إِ, أُ),
 * each one only once, without decoys taken from letters not seen yet.
 */
private fun singleLetterQuestions(ctx: AppContext, letter: Letter, random: Random, academic: Boolean): List<AlphabetQuestion> =
    Vowel.entries.flatMap { vowel ->
        val order = Vowel.entries.shuffled(random)
        val correctIndex = order.indexOf(vowel)
        val reading = letter.transcription(vowel, academic)
        val explanation =
            "${inlineArabic(letter.syllable(vowel))} = « $reading » : ${vowel.arabicName} (${vowel.markDescription()}), " +
                "avec la hamza sur le alif."
        val sound = ctx.syllableSound(letter, vowel)
        val order2 = Vowel.entries.shuffled(random)
        listOf(
            if (sound != null) {
                AlphabetQuestion(
                    sound,
                    null,
                    "Quelle syllabe entends-tu ?",
                    order.map { letter.syllable(it) },
                    true,
                    correctIndex,
                    explanation
                )
            } else {
                AlphabetQuestion(null, null, "Où lis-tu « $reading » ?", order.map { letter.syllable(it) }, true, correctIndex, explanation)
            },
            AlphabetQuestion(
                null,
                letter.syllable(vowel),
                "Comment se lit cette syllabe ?",
                order2.map { letter.transcription(it, academic) },
                false,
                order2.indexOf(vowel),
                explanation
            )
        )
    }.shuffled(random)

/** The exercises of the vowels and signs lesson. */
internal fun vowelQuestions(random: Random, academic: Boolean): List<AlphabetQuestion> {
    // The Arabic, its reading (French, academic) and the explanation shown after the answer.
    val items = listOf(
        listOf("بَ", "ba", "ba", "Fatha, un trait dessus : a."),
        listOf("بِ", "bi", "bi", "Kasra, un trait dessous : i."),
        listOf("بُ", "bou", "bu", "Damma, un petit ${inlineArabic("و")} dessus : {ou}."),
        listOf("بَا", "bâ", "bā", "Fatha suivie de ${inlineArabic("ا")} : {â}, un « a » long."),
        listOf("بِي", "bî", "bī", "Kasra suivie de ${inlineArabic("ي")} : {î}, un « i » long."),
        listOf("بُو", "boû", "bū", "Damma suivie de ${inlineArabic("و")} : {oû}, un « {ou} » long."),
        listOf("مِنْ", "min", "min", "Le soukoun sur ${inlineArabic("ن")} : pas de voyelle après."),
        listOf("رَبّ", "rabb", "rabb", "La shadda sur ${inlineArabic("ب")} : la lettre est doublée."),
        listOf("كِتَابٌ", "kitâboun", "kitābun", "Le tanwin en fin de mot : la damma doublée se lit « {ou}n »."),
        listOf("قُلْ", "qoul", "qul", "Damma sur ${inlineArabic("ق")}, puis soukoun sur ${inlineArabic("ل")} : pas de voyelle après."),
        listOf("نُورٌ", "noûroun", "nūrun", "${inlineArabic("و")} allonge le « {ou} », puis le tanwin ajoute « {ou}n »."),
        listOf("دِينِ", "dîni", "dīni", "${inlineArabic("ي")} allonge le « i », puis une kasra : « i ».")
    )
    val reading = { item: List<String> -> if (academic) item[2] else item[1] }
    return items.shuffled(random).take(8).map { item ->
        val others = items.filter { it != item }.map(reading).shuffled(random).take(3)
        val choices = (others + reading(item)).shuffled(random)
        AlphabetQuestion(
            null,
            item[0],
            "Comment se lit ceci ?",
            choices,
            false,
            choices.indexOf(reading(item)),
            explanation = "${inlineArabic(item[0])} = « ${reading(item)} ». ${styleText(item[3], academic)}"
        )
    }
}

/** The signs of the « Signes en plus » card that can be found in the words to read (ة, hamza, madda, ى, small alif). */
private const val EXTRA_SIGNS = "\u0629\u0621\u0623\u0625\u0622\u0624\u0626\u0649\u0670"

/** The letters and signs seen in the lessons, and those of the « Signes en plus » card: a word only uses them. */
private val KNOWN_SIGNS: Set<Char> = (
    LETTERS.map { it.arabic.first() } + EXTRA_SIGNS.toList() +
        // fatha, damma, kasra, soukoun, the three tanwin, shadda
        "\u064E\u064F\u0650\u0652\u064B\u064C\u064D\u0651".toList()
    ).toSet()

/** The word only contains signs already presented; ى only at the end of a word (where it reads « â »). */
private fun isReadable(arabic: String): Boolean {
    if (!arabic.all { it in KNOWN_SIGNS }) return false
    val i = arabic.indexOf('ى')
    return i < 0 || i == arabic.lastIndex
}

/** Reading real words: frequent nouns of the vocabulary list, to read then to listen to. */
internal fun wordQuestions(ctx: AppContext, random: Random, academic: Boolean): List<AlphabetQuestion> {
    val reading = { word: Word -> if (academic) word.academicPhonetic else word.frenchPhonetic }
    val words = ctx.database.words
        .filter { it.category == Category.NOUN && (it.tier ?: 999) <= 80 && reading(it).isNotBlank() && isReadable(it.arabic) }
        .distinctBy(reading)
    // The words without an extra sign first: we start with the simplest.
    val picked = words.shuffled(random).take(10).sortedBy { word -> word.arabic.any { it in EXTRA_SIGNS } }
    return picked.map { word ->
        val others = words.filter { it.id != word.id }.shuffled(random).take(3)
        val choices = (others + word).shuffled(random)
        AlphabetQuestion(
            null,
            word.arabic,
            "Comment se lit ce mot ?",
            choices.map(reading),
            false,
            choices.indexOf(word),
            explanation = "${inlineArabic(word.arabic)} = ${reading(word)} : « ${word.meaning} »",
            wordId = word.id
        )
    }
}
