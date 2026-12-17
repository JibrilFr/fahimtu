package io.github.jibrilfr.fahimtu.ui.alphabet

/**
 * Isole un bout d'arabe glissé dans une phrase française : sans ces marques, « ا, ي ou و » s'affiche dans le
 * désordre (l'algorithme bidirectionnel range la virgule et les espaces avec l'arabe). La marque du début
 * garde aussi la phrase en sens français quand elle commence par de l'arabe.
 */
fun ar(arabe: String) = "‎$arabe‎"

/**
 * Les 28 lettres, dans l'ordre alphabétique traditionnel (celui du pack son : 01 = alif … 28 = yâ').
 * La prononciation s'écrit de deux façons, comme partout dans l'appli (réglage Phonétique) : « française »
 * (dj, h, ch…, celle de `pipeline/phonetique.py`) ou « académique » (ǧ, ḥ, š…).
 * [lieeApres] : la lettre se lie à la suivante (sinon, comme ا د ذ ر ز و, elle n'a que 2 formes).
 * [precisionFr] : pour une lettre « forte » qui s'écrit comme une autre en écriture française (ح et ه : « h »,
 * ط et ت : « t »…), une courte précision (« h du fond de la gorge », « t appuyé ») ; [precisionCourteFr] pour la
 * grille. L'écriture académique n'en a pas besoin : elle les distingue déjà (ḥ, ṭ…).
 */
data class Lettre(
    val numero: Int,
    val arabe: String,
    val nomFr: String,
    val nomAcad: String,
    val sonFr: String,
    val sonAcad: String,
    /** Conseil de prononciation. {â}, {î}, {oû} : voyelles longues, écrites selon le réglage. */
    private val astuceBrute: String,
    val lieeApres: Boolean = true,
    private val precisionFr: String? = null,
    private val precisionCourteFr: String? = null,
) {
    val isolee get() = arabe
    val debut get() = if (lieeApres) "${arabe}ـ" else arabe
    val milieu get() = if (lieeApres) "ـ${arabe}ـ" else "ـ$arabe"
    val fin get() = "ـ$arabe"

    fun nom(acad: Boolean) = if (acad) nomAcad else nomFr
    fun son(acad: Boolean) = if (acad) sonAcad else sonFr
    fun astuce(acad: Boolean) = styler(astuceBrute, acad)

    /** « h du fond de la gorge », seulement en écriture française. */
    fun precision(acad: Boolean): String? = if (acad) null else precisionFr

    /** « gorge », « appuyé » : la précision en un mot, sous le nom dans la grille. */
    fun precisionCourte(acad: Boolean): String? = if (acad) null else precisionCourteFr

    /** Le nom suivi de sa précision : « hâ' (h du fond de la gorge) ». */
    fun nomPrecis(acad: Boolean) = nom(acad) + (precision(acad)?.let { " ($it)" } ?: "")

    /** La lecture d'une syllabe suivie de la précision : « ta (t appuyé) ». */
    fun transcriptionPrecise(voyelle: Voyelle, acad: Boolean) = transcription(voyelle, acad) + (precision(acad)?.let { " ($it)" } ?: "")

    /**
     * La syllabe avec une voyelle : a, i ou ou. Un alif qui porte une voyelle prend la hamza : أَ, إِ, أُ
     * (jamais une voyelle posée sur un alif nu).
     */
    fun syllabe(voyelle: Voyelle) = if (numero == 1) {
        when (voyelle) {
            Voyelle.A -> "أَ"
            Voyelle.I -> "إِ"
            Voyelle.OU -> "أُ"
        }
    } else {
        arabe + voyelle.signe
    }

    fun transcription(voyelle: Voyelle, acad: Boolean) = (if (numero == 1) "" else son(acad)) + voyelle.son(acad)
}

enum class Voyelle(val code: String, val signe: String, private val sonFr: String, private val sonAcad: String, val nom: String) {
    A("a", "َ", "a", "a", "fatha"),
    I("i", "ِ", "i", "i", "kasra"),
    OU("ou", "ُ", "ou", "u", "damma");

    fun son(acad: Boolean) = if (acad) sonAcad else sonFr
}

/** Remplace {â}, {î}, {oû} et {ou} par leur écriture selon le réglage Phonétique. */
fun styler(texte: String, acad: Boolean): String = texte
    .replace("{â}", if (acad) "ā" else "â")
    .replace("{î}", if (acad) "ī" else "î")
    .replace("{oû}", if (acad) "ū" else "oû")
    .replace("{ou}", if (acad) "u" else "ou")

val LETTRES = listOf(
    Lettre(1, "ا", "alif", "alif", "", "",
        "Il allonge un « a » : ${ar("بَا")} = b{â}. Pour porter lui-même une voyelle, il prend un petit signe, la hamza " +
            "${ar("ء")} : ${ar("أَ")} (a), ${ar("إِ")} (i), ${ar("أُ")} ({ou}).", lieeApres = false),
    Lettre(2, "ب", "bâ'", "bāʾ", "b", "b", "Comme le b français. Un point dessous."),
    Lettre(3, "ت", "tâ'", "tāʾ", "t", "t", "Comme le t français. Deux points dessus."),
    Lettre(4, "ث", "thâ'", "ṯāʾ", "th", "ṯ", "Le « th » anglais de « think ». Trois points dessus."),
    Lettre(5, "ج", "djîm", "ǧīm", "dj", "ǧ", "« dj », comme dans « djinn »."),
    Lettre(6, "ح", "hâ'", "ḥāʾ", "h", "ḥ", "Un h soufflé du fond de la gorge, comme pour embuer une vitre.",
        precisionFr = "h du fond de la gorge", precisionCourteFr = "gorge"),
    Lettre(7, "خ", "khâ'", "ḫāʾ", "kh", "ḫ", "Un r raclé, comme la jota espagnole ou le « ch » allemand de « Bach »."),
    Lettre(8, "د", "dâl", "dāl", "d", "d", "Comme le d français.", lieeApres = false),
    Lettre(9, "ذ", "dhâl", "ḏāl", "dh", "ḏ", "Le « th » anglais de « this ».", lieeApres = false),
    Lettre(10, "ر", "râ'", "rāʾ", "r", "r", "Un r roulé, du bout de la langue.", lieeApres = false),
    Lettre(11, "ز", "zây", "zāy", "z", "z", "Comme le z français.", lieeApres = false),
    Lettre(12, "س", "sîn", "sīn", "s", "s", "Comme le s de « sel »."),
    Lettre(13, "ش", "chîn", "šīn", "ch", "š", "Comme le ch de « chat »."),
    Lettre(14, "ص", "sâd", "ṣād", "s", "ṣ", "Un s « emphatique » : la langue s’aplatit, le son est plus grave.",
        precisionFr = "s appuyé", precisionCourteFr = "appuyé"),
    Lettre(15, "ض", "dâd", "ḍād", "d", "ḍ", "Un d emphatique, grave. La lettre propre à l’arabe.",
        precisionFr = "d appuyé", precisionCourteFr = "appuyé"),
    Lettre(16, "ط", "tâ'", "ṭāʾ", "t", "ṭ", "Un t emphatique, grave.",
        precisionFr = "t appuyé", precisionCourteFr = "appuyé"),
    Lettre(17, "ظ", "dhâ'", "ẓāʾ", "dh", "ẓ", "Le « th » de « this », en emphatique (grave).",
        precisionFr = "dh appuyé", precisionCourteFr = "appuyé"),
    Lettre(18, "ع", "‘ayn", "ʿayn", "‘", "ʿ", "Une contraction du fond de la gorge. Sans équivalent en français : écoute bien."),
    Lettre(19, "غ", "ghayn", "ġayn", "gh", "ġ", "Le r grasseyé du français, comme dans « Paris »."),
    Lettre(20, "ف", "fâ'", "fāʾ", "f", "f", "Comme le f français. Un point dessus."),
    Lettre(21, "ق", "qâf", "qāf", "q", "q", "Un k pris tout au fond de la gorge. Deux points dessus."),
    Lettre(22, "ك", "kâf", "kāf", "k", "k", "Comme le k français."),
    Lettre(23, "ل", "lâm", "lām", "l", "l", "Comme le l français."),
    Lettre(24, "م", "mîm", "mīm", "m", "m", "Comme le m français."),
    Lettre(25, "ن", "noûn", "nūn", "n", "n", "Comme le n français. Un point dessus."),
    Lettre(26, "ه", "hâ'", "hāʾ", "h", "h", "Un h expiré, léger, comme dans le « hop ! » anglais."),
    Lettre(27, "و", "wâw", "wāw", "w", "w", "Comme « w », ou allonge un « {ou} » : ${ar("بُو")} = b{oû}.", lieeApres = false),
    Lettre(28, "ي", "yâ'", "yāʾ", "y", "y", "Comme « y », ou allonge un « i » : ${ar("بِي")} = b{î}. Deux points dessous."),
)

/** Les familles de formes : on apprend une forme, puis les points qui changent tout (cahier des charges, §10). */
data class Famille(val cle: String, val titre: String, val lettres: List<Int>, private val explicationBrute: (Boolean) -> String) {
    /** Le numéro de la leçon (1 à 13). */
    val rang: Int get() = FAMILLES.indexOf(this) + 1

    fun explication(acad: Boolean) = explicationBrute(acad)

    /** Les noms des lettres : « bâ', tâ', thâ' » ; « hâ' (gorge) » pour une lettre forte en écriture française. */
    fun noms(acad: Boolean) = lettres.joinToString(", ") { n ->
        lettre(n).let { l -> l.nom(acad) + (l.precisionCourte(acad)?.let { " ($it)" } ?: "") }
    }
}

private fun n(numero: Int, acad: Boolean) = lettre(numero).nom(acad)

val FAMILLES = listOf(
    Famille("f1", "ا", listOf(1)) { "Le alif : un trait vertical. Il ne se lie jamais à la lettre qui suit." },
    Famille("f2", "ب ت ث", listOf(2, 3, 4)) { "La même forme de barque, seuls les points changent : 1 dessous, 2 dessus, 3 dessus." },
    Famille("f3", "ج ح خ", listOf(5, 6, 7)) { a ->
        "Une même forme : un point dessous (${n(5, a)}), aucun (${n(6, a)}), un point dessus (${n(7, a)})."
    },
    Famille("f4", "د ذ", listOf(8, 9)) { "Un petit crochet, avec ou sans point. Ne se lie pas à la lettre qui suit." },
    Famille("f5", "ر ز", listOf(10, 11)) { "Une virgule qui descend sous la ligne, avec ou sans point. Ne se lie pas à la lettre qui suit." },
    Famille("f6", "س ش", listOf(12, 13)) { a -> "Trois petites dents : sans point (${n(12, a)}) ou avec trois points (${n(13, a)})." },
    Famille("f7", "ص ض", listOf(14, 15)) { a -> "Une boucle couchée suivie d’une petite dent ; un point en plus pour ${n(15, a)}." },
    Famille("f8", "ط ظ", listOf(16, 17)) { a -> "Une boucle avec une hampe ; un point en plus pour ${n(17, a)}." },
    Famille("f9", "ع غ", listOf(18, 19)) { a -> "Une forme de petit 3 ; un point dessus pour ${n(19, a)}." },
    Famille("f10", "ف ق", listOf(20, 21)) { a -> "Une petite tête ronde : un point (${n(20, a)}) ou deux (${n(21, a)})." },
    Famille("f11", "ك ل", listOf(22, 23)) { a -> "Deux lettres hautes : ${n(22, a)} a un petit signe dedans, ${n(23, a)} descend en crochet." },
    Famille("f12", "م ن", listOf(24, 25)) { a -> "${n(24, a).replaceFirstChar { it.uppercase() }} : une petite boucle. ${n(25, a).replaceFirstChar { it.uppercase() }} : une coupe avec un point." },
    Famille("f13", "ه و ي", listOf(26, 27, 28)) { a ->
        "Les trois dernières. ${n(27, a).replaceFirstChar { it.uppercase() }} et ${n(28, a)} servent aussi à allonger « ${if (a) "u" else "ou"} » et « i »."
    },
)

fun lettre(numero: Int) = LETTRES[numero - 1]
