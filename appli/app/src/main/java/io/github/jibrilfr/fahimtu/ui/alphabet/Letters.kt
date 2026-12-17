package io.github.jibrilfr.fahimtu.ui.alphabet

/**
 * Isolates a bit of Arabic slipped into a French sentence: without these marks, « ا, ي ou و » is displayed out of
 * order (the bidirectional algorithm groups the comma and the spaces with the Arabic). The mark at the start also
 * keeps the sentence in French direction when it begins with Arabic.
 */
fun inlineArabic(arabic: String) = "\u200E$arabic\u200E"

/**
 * The 28 letters, in the traditional alphabetical order (the one of the sound pack: 01 = alif … 28 = yâ').
 * The pronunciation is written in two ways, as everywhere in the app (Phonetics setting): « French »
 * (dj, h, ch…, the one of `pipeline/phonetique.py`) or « academic » (ǧ, ḥ, š…).
 * [joinsNext]: the letter joins the next one (otherwise, like ا د ذ ر ز و, it only has 2 forms).
 * [frenchHint]: for a « strong » letter written like another one in French writing (ح and ه: « h »,
 * ط and ت: « t »…), a short clarification (« h du fond de la gorge », « t appuyé »); [frenchShortHint] for the
 * grid. The academic writing does not need it: it already tells them apart (ḥ, ṭ…).
 */
data class Letter(
    val number: Int,
    val arabic: String,
    val frenchName: String,
    val academicName: String,
    val frenchSound: String,
    val academicSound: String,
    /** Pronunciation tip. {â}, {î}, {oû}: long vowels, written according to the setting. */
    private val rawTip: String,
    val joinsNext: Boolean = true,
    private val frenchHint: String? = null,
    private val frenchShortHint: String? = null
) {
    val isolatedForm get() = arabic
    val initialForm get() = if (joinsNext) "${arabic}ـ" else arabic
    val medialForm get() = if (joinsNext) "ـ${arabic}ـ" else "ـ$arabic"
    val finalForm get() = "ـ$arabic"

    fun name(academic: Boolean) = if (academic) academicName else frenchName

    fun sound(academic: Boolean) = if (academic) academicSound else frenchSound

    fun tip(academic: Boolean) = styleText(rawTip, academic)

    /** « h du fond de la gorge », only in French writing. */
    fun hint(academic: Boolean): String? = if (academic) null else frenchHint

    /** « gorge », « appuyé »: the clarification in one word, under the name in the grid. */
    fun shortHint(academic: Boolean): String? = if (academic) null else frenchShortHint

    /** The name followed by its clarification: « hâ' (h du fond de la gorge) ». */
    fun nameWithHint(academic: Boolean) = name(academic) + (hint(academic)?.let { " ($it)" } ?: "")

    /** The reading of a syllable followed by the clarification: « ta (t appuyé) ». */
    fun transcriptionWithHint(vowel: Vowel, academic: Boolean) = transcription(vowel, academic) + (hint(academic)?.let { " ($it)" } ?: "")

    /**
     * The syllable with a vowel: a, i or ou. An alif that carries a vowel takes the hamza: أَ, إِ, أُ
     * (never a vowel placed on a bare alif).
     */
    fun syllable(vowel: Vowel) = if (number == 1) {
        when (vowel) {
            Vowel.A -> "أَ"
            Vowel.I -> "إِ"
            Vowel.U -> "أُ"
        }
    } else {
        arabic + vowel.mark
    }

    fun transcription(vowel: Vowel, academic: Boolean) = (if (number == 1) "" else sound(academic)) + vowel.sound(academic)
}

/** The three short vowels. [code] is the one of the sound file names of the Alphabet pack (« 02_ou.mp3 »). */
enum class Vowel(
    val code: String,
    val mark: String,
    private val frenchSound: String,
    private val academicSound: String,
    val arabicName: String
) {
    A("a", "َ", "a", "a", "fatha"),
    I("i", "ِ", "i", "i", "kasra"),
    U("ou", "ُ", "ou", "u", "damma");

    fun sound(academic: Boolean) = if (academic) academicSound else frenchSound
}

/** Replaces {â}, {î}, {oû} and {ou} with their writing according to the Phonetics setting. */
fun styleText(text: String, academic: Boolean): String = text
    .replace("{â}", if (academic) "ā" else "â")
    .replace("{î}", if (academic) "ī" else "î")
    .replace("{oû}", if (academic) "ū" else "oû")
    .replace("{ou}", if (academic) "u" else "ou")

val LETTERS = listOf(
    Letter(
        1,
        "ا",
        "alif",
        "alif",
        "",
        "",
        "Il allonge un « a » : ${inlineArabic("بَا")} = b{â}. Pour porter lui-même une voyelle, il prend un petit signe, la hamza " +
            "${inlineArabic("ء")} : ${inlineArabic("أَ")} (a), ${inlineArabic("إِ")} (i), ${inlineArabic("أُ")} ({ou}).",
        joinsNext = false
    ),
    Letter(2, "ب", "bâ'", "bāʾ", "b", "b", "Comme le b français. Un point dessous."),
    Letter(3, "ت", "tâ'", "tāʾ", "t", "t", "Comme le t français. Deux points dessus."),
    Letter(4, "ث", "thâ'", "ṯāʾ", "th", "ṯ", "Le « th » anglais de « think ». Trois points dessus."),
    Letter(5, "ج", "djîm", "ǧīm", "dj", "ǧ", "« dj », comme dans « djinn »."),
    Letter(
        6,
        "ح",
        "hâ'",
        "ḥāʾ",
        "h",
        "ḥ",
        "Un h soufflé du fond de la gorge, comme pour embuer une vitre.",
        frenchHint = "h du fond de la gorge",
        frenchShortHint = "gorge"
    ),
    Letter(7, "خ", "khâ'", "ḫāʾ", "kh", "ḫ", "Un r raclé, comme la jota espagnole ou le « ch » allemand de « Bach »."),
    Letter(8, "د", "dâl", "dāl", "d", "d", "Comme le d français.", joinsNext = false),
    Letter(9, "ذ", "dhâl", "ḏāl", "dh", "ḏ", "Le « th » anglais de « this ».", joinsNext = false),
    Letter(10, "ر", "râ'", "rāʾ", "r", "r", "Un r roulé, du bout de la langue.", joinsNext = false),
    Letter(11, "ز", "zây", "zāy", "z", "z", "Comme le z français.", joinsNext = false),
    Letter(12, "س", "sîn", "sīn", "s", "s", "Comme le s de « sel »."),
    Letter(13, "ش", "chîn", "šīn", "ch", "š", "Comme le ch de « chat »."),
    Letter(
        14,
        "ص",
        "sâd",
        "ṣād",
        "s",
        "ṣ",
        "Un s « emphatique » : la langue s’aplatit, le son est plus grave.",
        frenchHint = "s appuyé",
        frenchShortHint = "appuyé"
    ),
    Letter(
        15,
        "ض",
        "dâd",
        "ḍād",
        "d",
        "ḍ",
        "Un d emphatique, grave. La lettre propre à l’arabe.",
        frenchHint = "d appuyé",
        frenchShortHint = "appuyé"
    ),
    Letter(
        16,
        "ط",
        "tâ'",
        "ṭāʾ",
        "t",
        "ṭ",
        "Un t emphatique, grave.",
        frenchHint = "t appuyé",
        frenchShortHint = "appuyé"
    ),
    Letter(
        17,
        "ظ",
        "dhâ'",
        "ẓāʾ",
        "dh",
        "ẓ",
        "Le « th » de « this », en emphatique (grave).",
        frenchHint = "dh appuyé",
        frenchShortHint = "appuyé"
    ),
    Letter(18, "ع", "‘ayn", "ʿayn", "‘", "ʿ", "Une contraction du fond de la gorge. Sans équivalent en français : écoute bien."),
    Letter(19, "غ", "ghayn", "ġayn", "gh", "ġ", "Le r grasseyé du français, comme dans « Paris »."),
    Letter(20, "ف", "fâ'", "fāʾ", "f", "f", "Comme le f français. Un point dessus."),
    Letter(21, "ق", "qâf", "qāf", "q", "q", "Un k pris tout au fond de la gorge. Deux points dessus."),
    Letter(22, "ك", "kâf", "kāf", "k", "k", "Comme le k français."),
    Letter(23, "ل", "lâm", "lām", "l", "l", "Comme le l français."),
    Letter(24, "م", "mîm", "mīm", "m", "m", "Comme le m français."),
    Letter(25, "ن", "noûn", "nūn", "n", "n", "Comme le n français. Un point dessus."),
    Letter(26, "ه", "hâ'", "hāʾ", "h", "h", "Un h expiré, léger, comme dans le « hop ! » anglais."),
    Letter(
        27,
        "و",
        "wâw",
        "wāw",
        "w",
        "w",
        "Comme « w », ou allonge un « {ou} » : ${inlineArabic("بُو")} = b{oû}.",
        joinsNext = false
    ),
    Letter(28, "ي", "yâ'", "yāʾ", "y", "y", "Comme « y », ou allonge un « i » : ${inlineArabic("بِي")} = b{î}. Deux points dessous.")
)

/** The families of shapes: you learn a shape, then the dots that change everything (specifications, §10). */
data class LetterFamily(val key: String, val title: String, val letterNumbers: List<Int>, private val rawExplanation: (Boolean) -> String) {
    /** The number of the lesson (1 to 13). */
    val lessonNumber: Int get() = FAMILIES.indexOf(this) + 1

    fun explanation(academic: Boolean) = rawExplanation(academic)

    /** The names of the letters: « bâ', tâ', thâ' »; « hâ' (gorge) » for a strong letter in French writing. */
    fun names(academic: Boolean) = letterNumbers.joinToString(", ") { n ->
        letter(n).let { l -> l.name(academic) + (l.shortHint(academic)?.let { " ($it)" } ?: "") }
    }
}

private fun letterName(number: Int, academic: Boolean) = letter(number).name(academic)

val FAMILIES = listOf(
    LetterFamily("f1", "ا", listOf(1)) { "Le alif : un trait vertical. Il ne se lie jamais à la lettre qui suit." },
    LetterFamily("f2", "ب ت ث", listOf(2, 3, 4)) {
        "La même forme de barque, seuls les points changent : 1 dessous, 2 dessus, 3 dessus."
    },
    LetterFamily("f3", "ج ح خ", listOf(5, 6, 7)) { a ->
        "Une même forme : un point dessous (${letterName(5, a)}), aucun (${letterName(6, a)}), un point dessus (${letterName(7, a)})."
    },
    LetterFamily("f4", "د ذ", listOf(8, 9)) { "Un petit crochet, avec ou sans point. Ne se lie pas à la lettre qui suit." },
    LetterFamily("f5", "ر ز", listOf(10, 11)) {
        "Une virgule qui descend sous la ligne, avec ou sans point. Ne se lie pas à la lettre qui suit."
    },
    LetterFamily("f6", "س ش", listOf(12, 13)) { a ->
        "Trois petites dents : sans point (${letterName(12, a)}) ou avec trois points (${letterName(13, a)})."
    },
    LetterFamily("f7", "ص ض", listOf(14, 15)) { a ->
        "Une boucle couchée suivie d’une petite dent ; un point en plus pour ${letterName(15, a)}."
    },
    LetterFamily("f8", "ط ظ", listOf(16, 17)) { a -> "Une boucle avec une hampe ; un point en plus pour ${letterName(17, a)}." },
    LetterFamily("f9", "ع غ", listOf(18, 19)) { a -> "Une forme de petit 3 ; un point dessus pour ${letterName(19, a)}." },
    LetterFamily("f10", "ف ق", listOf(20, 21)) { a ->
        "Une petite tête ronde : un point (${letterName(20, a)}) ou deux (${letterName(21, a)})."
    },
    LetterFamily("f11", "ك ل", listOf(22, 23)) { a ->
        "Deux lettres hautes : ${letterName(22, a)} a un petit signe dedans, ${letterName(23, a)} descend en crochet."
    },
    LetterFamily("f12", "م ن", listOf(24, 25)) { a ->
        "${letterName(24, a).replaceFirstChar { it.uppercase() }} : une petite boucle. " +
            "${letterName(25, a).replaceFirstChar { it.uppercase() }} : une coupe avec un point."
    },
    LetterFamily("f13", "ه و ي", listOf(26, 27, 28)) { a ->
        "Les trois dernières. ${letterName(27, a).replaceFirstChar { it.uppercase() }} et ${letterName(28, a)} " +
            "servent aussi à allonger « ${if (a) "u" else "ou"} » et « i »."
    }
)

fun letter(number: Int) = LETTERS[number - 1]
