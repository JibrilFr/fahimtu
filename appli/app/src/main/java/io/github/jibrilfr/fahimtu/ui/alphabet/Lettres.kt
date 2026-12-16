package io.github.jibrilfr.fahimtu.ui.alphabet

/**
 * Les 28 lettres, dans l'ordre alphabétique traditionnel (celui du pack son : 01 = alif … 28 = yâ').
 * [lieeApres] : la lettre se lie à la suivante (sinon, comme ا د ذ ر ز و, elle n'a que 2 formes).
 */
data class Lettre(val numero: Int, val arabe: String, val nom: String, val son: String, val astuce: String, val lieeApres: Boolean = true) {
    val isolee get() = arabe
    val debut get() = if (lieeApres) "${arabe}ـ" else arabe
    val milieu get() = if (lieeApres) "ـ${arabe}ـ" else "ـ$arabe"
    val fin get() = "ـ$arabe"

    /** La syllabe avec une voyelle : a, i ou ou. */
    fun syllabe(voyelle: Voyelle) = arabe + voyelle.signe
    fun transcription(voyelle: Voyelle) = (if (numero == 1) "" else son) + voyelle.son
}

enum class Voyelle(val code: String, val signe: String, val son: String, val nom: String) {
    A("a", "َ", "a", "fatha"),
    I("i", "ِ", "i", "kasra"),
    OU("ou", "ُ", "ou", "damma"),
}

val LETTRES = listOf(
    Lettre(1, "ا", "alif", "", "Porte une voyelle, ou allonge un « a » : بَا = bâ.", lieeApres = false),
    Lettre(2, "ب", "bâ'", "b", "Comme le b français. Un point dessous."),
    Lettre(3, "ت", "tâ'", "t", "Comme le t français. Deux points dessus."),
    Lettre(4, "ث", "thâ'", "th", "Le « th » anglais de « think ». Trois points dessus."),
    Lettre(5, "ج", "jîm", "dj", "« dj », comme dans « djinn »."),
    Lettre(6, "ح", "ḥâ'", "ḥ", "Un h soufflé du fond de la gorge, comme pour embuer une vitre."),
    Lettre(7, "خ", "khâ'", "kh", "Un r raclé, comme la jota espagnole ou le « ch » allemand de « Bach »."),
    Lettre(8, "د", "dâl", "d", "Comme le d français.", lieeApres = false),
    Lettre(9, "ذ", "dhâl", "dh", "Le « th » anglais de « this ».", lieeApres = false),
    Lettre(10, "ر", "râ'", "r", "Un r roulé, du bout de la langue.", lieeApres = false),
    Lettre(11, "ز", "zây", "z", "Comme le z français.", lieeApres = false),
    Lettre(12, "س", "sîn", "s", "Comme le s de « sel »."),
    Lettre(13, "ش", "chîn", "ch", "Comme le ch de « chat »."),
    Lettre(14, "ص", "ṣâd", "ṣ", "Un s « emphatique » : la langue s'aplatit, le son est plus grave."),
    Lettre(15, "ض", "ḍâd", "ḍ", "Un d emphatique, grave. La lettre propre à l'arabe."),
    Lettre(16, "ط", "ṭâ'", "ṭ", "Un t emphatique, grave."),
    Lettre(17, "ظ", "ẓâ'", "ẓ", "Le « th » de « this », en emphatique (grave)."),
    Lettre(18, "ع", "'ayn", "'", "Une contraction du fond de la gorge. Sans équivalent en français : écoute bien."),
    Lettre(19, "غ", "ghayn", "gh", "Le r grasseyé du français, comme dans « Paris »."),
    Lettre(20, "ف", "fâ'", "f", "Comme le f français. Un point dessus."),
    Lettre(21, "ق", "qâf", "q", "Un k pris tout au fond de la gorge. Deux points dessus."),
    Lettre(22, "ك", "kâf", "k", "Comme le k français."),
    Lettre(23, "ل", "lâm", "l", "Comme le l français."),
    Lettre(24, "م", "mîm", "m", "Comme le m français."),
    Lettre(25, "ن", "noûn", "n", "Comme le n français. Un point dessus."),
    Lettre(26, "ه", "hâ'", "h", "Un h expiré, comme dans le « hop ! » anglais."),
    Lettre(27, "و", "wâw", "w", "Comme « w », ou allonge un « ou » : بُو = boû.", lieeApres = false),
    Lettre(28, "ي", "yâ'", "y", "Comme « y », ou allonge un « i » : بِي = bî. Deux points dessous."),
)

/** Les familles de formes : on apprend une forme, puis les points qui changent tout (cahier des charges, §10). */
data class Famille(val cle: String, val titre: String, val lettres: List<Int>, val explication: String)

val FAMILLES = listOf(
    Famille("f1", "ا", listOf(1), "Le alif : un trait vertical. Il ne se lie jamais à la lettre qui suit."),
    Famille("f2", "ب ت ث", listOf(2, 3, 4), "La même forme de barque, seuls les points changent : 1 dessous, 2 dessus, 3 dessus."),
    Famille("f3", "ج ح خ", listOf(5, 6, 7), "Une même forme : un point dessous (jîm), aucun (ḥâ'), un point dessus (khâ')."),
    Famille("f4", "د ذ", listOf(8, 9), "Un petit crochet, avec ou sans point. Ne se lie pas à la lettre qui suit."),
    Famille("f5", "ر ز", listOf(10, 11), "Une virgule qui descend sous la ligne, avec ou sans point. Ne se lie pas à la suite."),
    Famille("f6", "س ش", listOf(12, 13), "Trois petites dents : sans point (s) ou avec trois points (ch)."),
    Famille("f7", "ص ض", listOf(14, 15), "Une boucle couchée suivie d'une petite dent ; un point en plus pour ḍâd."),
    Famille("f8", "ط ظ", listOf(16, 17), "Une boucle avec une hampe ; un point en plus pour ẓâ'."),
    Famille("f9", "ع غ", listOf(18, 19), "Une forme de petit 3 ; un point dessus pour ghayn."),
    Famille("f10", "ف ق", listOf(20, 21), "Une petite tête ronde : un point (f) ou deux (q)."),
    Famille("f11", "ك ل", listOf(22, 23), "Deux lettres hautes : kâf a un petit signe dedans, lâm descend en crochet."),
    Famille("f12", "م ن", listOf(24, 25), "Mîm : une petite boucle. Noûn : une coupe avec un point."),
    Famille("f13", "ه و ي", listOf(26, 27, 28), "Les trois dernières. Wâw et yâ' servent aussi à allonger « ou » et « i »."),
)

fun lettre(numero: Int) = LETTRES[numero - 1]
