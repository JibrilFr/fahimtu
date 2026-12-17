package io.github.jibrilfr.fahimtu.ui.coran

/**
 * La prononciation d'un mot **tel qu'il est écrit dans le verset** (cahier des charges, §9 ; audit n° 15),
 * générée par règles à partir de l'arabe vocalisé, dans les deux styles de l'appli :
 * française (« al-hamdou ») et académique (« al-ḥamdu »).
 *
 * C'est le transcripteur du pipeline (`pipeline/phonetique.py`, qui écrit la phonétique des formes de base),
 * adapté au texte du verset : voyelles finales prononcées (« rabbi »), tâ marbûta lue « t » (« as-salâta »),
 * alif de liaison muet après un préfixe (« wal-qamari », « wach-chamsi »), lettres marquées muettes,
 * shadda d'assimilation en tête de mot non doublée, lettres isolées en début de sourate (« alif lâm mîm »)
 * et, au dernier mot du verset, la lecture à la pause (« ar-rahîm »).
 */
object PhonetiqueVerset {
    private const val FATHA = 'َ'
    private const val DAMMA = 'ُ'
    private const val KASRA = 'ِ'
    private const val FATHATAN = 'ً'
    private const val DAMMATAN = 'ٌ'
    private const val KASRATAN = 'ٍ'
    private const val SHADDA = 'ّ'
    private const val SUKUN = 'ْ'
    private const val SUKUN_U = 'ۡ'
    private const val ALIF_SUSCRIT = 'ٰ'
    private const val MADDA = 'ٓ'
    private const val HAMZA_HAUT = 'ٔ'
    private const val TATWEEL = 'ـ'
    private const val ALIF = 'ا'
    private const val ALIF_WASLA = 'ٱ'
    private const val ALIF_MAQSOURA = 'ى'
    private const val ALIF_MADDA = 'آ'
    private const val LAM = 'ل'
    private const val WAW = 'و'
    private const val YA = 'ي'
    private const val TA_MARBOUTA = 'ة'
    private const val HAMZA = 'ء'
    private const val PETIT_WAW = 'ۥ'
    private const val PETIT_YA = 'ۦ'

    private val SIGNES: Set<Char> = (
        "ًٌٍَُِّْٰٕٖٓٔٗ٘" +
            "ۣ۪ۭۜ۟۠ۡۢۧۨ۫۬"
        ).toSet()

    /** Petits zéros : la lettre qui les porte ne se prononce pas (أُو۟لَٰٓئِكَ). */
    private val MUETTES = setOf('۟', '۠')
    private val VOYELLES_ET_TANWIN = setOf(FATHA, DAMMA, KASRA, FATHATAN, DAMMATAN, KASRATAN)
    private val TANWIN = setOf(FATHATAN, DAMMATAN, KASRATAN)

    /** Lettre : (français, académique). */
    private val CONSONNES: Map<Char, Pair<String, String>> = mapOf(
        'ب' to ("b" to "b"), 'ت' to ("t" to "t"), 'ث' to ("th" to "ṯ"), 'ج' to ("dj" to "ǧ"),
        'ح' to ("h" to "ḥ"), 'خ' to ("kh" to "ḫ"), 'د' to ("d" to "d"), 'ذ' to ("dh" to "ḏ"),
        'ر' to ("r" to "r"), 'ز' to ("z" to "z"), 'س' to ("s" to "s"), 'ش' to ("ch" to "š"),
        'ص' to ("s" to "ṣ"), 'ض' to ("d" to "ḍ"), 'ط' to ("t" to "ṭ"), 'ظ' to ("dh" to "ẓ"),
        'ع' to ("‘" to "ʿ"), 'غ' to ("gh" to "ġ"), 'ف' to ("f" to "f"), 'ق' to ("q" to "q"),
        'ك' to ("k" to "k"), 'ل' to ("l" to "l"), 'م' to ("m" to "m"), 'ن' to ("n" to "n"),
        'ه' to ("h" to "h"), 'و' to ("w" to "w"), 'ي' to ("y" to "y"), 'ء' to ("'" to "ʾ"),
        'أ' to ("'" to "ʾ"), 'إ' to ("'" to "ʾ"), 'ؤ' to ("'" to "ʾ"), 'ئ' to ("'" to "ʾ"),
    )
    private val HAMZAS = setOf('ء', 'أ', 'إ', 'ؤ', 'ئ')
    private val SOLAIRES = "تثدذرزسشصضطظلن".toSet()
    private val BREVES = mapOf('a' to ("a" to "a"), 'i' to ("i" to "i"), 'u' to ("ou" to "u"))
    private val LONGUES = mapOf('a' to ("â" to "ā"), 'i' to ("î" to "ī"), 'u' to ("oû" to "ū"))

    /** Les lettres isolées qui ouvrent certaines sourates, lues par leur nom. */
    private val LETTRES_ISOLEES = mapOf(
        "الم" to ("alif lâm mîm" to "alif lām mīm"), "المص" to ("alif lâm mîm sâd" to "alif lām mīm ṣād"),
        "الر" to ("alif lâm râ" to "alif lām rā"), "المر" to ("alif lâm mîm râ" to "alif lām mīm rā"),
        "كهيعص" to ("kâf hâ yâ ‘ayn sâd" to "kāf hā yā ʿayn ṣād"), "طه" to ("tâ hâ" to "ṭā hā"),
        "طسم" to ("tâ sîn mîm" to "ṭā sīn mīm"), "طس" to ("tâ sîn" to "ṭā sīn"), "يس" to ("yâ sîn" to "yā sīn"),
        "ص" to ("sâd" to "ṣād"), "حم" to ("hâ mîm" to "ḥā mīm"), "عسق" to ("‘ayn sîn qâf" to "ʿayn sīn qāf"),
        "ق" to ("qâf" to "qāf"), "ن" to ("noûn" to "nūn"),
    )

    private class Lettre(var c: Char, var s: String)

    private fun Pair<String, String>.style(acad: Boolean) = if (acad) second else first

    private fun voyelle(s: String): Char? = when {
        FATHA in s || FATHATAN in s -> 'a'
        KASRA in s || KASRATAN in s -> 'i'
        DAMMA in s || DAMMATAN in s -> 'u'
        else -> null
    }

    /** Découpe en lettres suivies de leurs signes ; un tatweel qui porte une hamza devient une hamza (سَـَٔاتِيكُم). */
    private fun lettres(mot: String): MutableList<Lettre> {
        val brut = mutableListOf<Lettre>()
        for (c in mot) {
            if (c in SIGNES) brut.lastOrNull()?.let { it.s += c } else brut.add(Lettre(c, ""))
        }
        val res = mutableListOf<Lettre>()
        for (l in brut) {
            if (l.c == TATWEEL) {
                if (HAMZA_HAUT in l.s) res.add(Lettre(HAMZA, l.s.replace(HAMZA_HAUT.toString(), "")))
                else res.lastOrNull()?.let { it.s += l.s }
            } else {
                res.add(l)
            }
        }
        return res
    }

    /**
     * Transcrit [mot] (arabe vocalisé du verset). [pause] : dernier mot du verset, lu à la pause.
     * [lettresIsolees] : premier mot d'une sourate qui s'ouvre sur des lettres isolées.
     */
    fun transcrire(mot: String, academique: Boolean = false, pause: Boolean = false, lettresIsolees: Boolean = false): String {
        val acad = academique
        val squelette = mot.trimStart(TATWEEL).filter { it !in SIGNES && it != TATWEEL }
        if (lettresIsolees) LETTRES_ISOLEES[squelette]?.let { return it.style(acad) }
        val l = lettres(mot).filterNot { lt -> lt.s.any { it in MUETTES } }.toMutableList()
        if (pause && l.isNotEmpty()) {
            val derniere = l.last()
            if ((derniere.c == ALIF || derniere.c == ALIF_MAQSOURA) && l.size > 1 && FATHATAN in l[l.size - 2].s) {
                // -an à la pause : â (هُدًى → houdâ)
                l[l.size - 2].s = l[l.size - 2].s.replace(FATHATAN, FATHA)
            } else {
                if (derniere.c == PETIT_WAW || derniere.c == PETIT_YA) l.removeAt(l.lastIndex)
                l.lastOrNull()?.let { lt -> lt.s = lt.s.filter { it !in VOYELLES_ET_TANWIN } }
            }
        }
        if (squelette.replace(ALIF_WASLA, ALIF) == "الله") {
            val v = l.lastOrNull()?.let { voyelle(it.s) }
            return (if (acad) "Allāh" else "Allâh") + (v?.let { BREVES.getValue(it).style(acad) } ?: "")
        }
        return transcrireLettres(l, acad)
    }

    private fun transcrireLettres(l: MutableList<Lettre>, acad: Boolean): String {
        val out = mutableListOf<String>()
        var i = 0
        var derniere: Char? = null // dernière voyelle brève prononcée, pour les longues

        fun ajouterVoyelle(v: Char, longue: Boolean = false) {
            out.add((if (longue) LONGUES else BREVES).getValue(v).style(acad))
            derniere = if (longue) null else v
        }

        fun longueA() = LONGUES.getValue('a').style(acad)

        // --- début de mot : alif sans hamza (article, alif de liaison)
        if (l.isNotEmpty() && (l[0].c == ALIF || l[0].c == ALIF_WASLA) && voyelle(l[0].s) == null && MADDA !in l[0].s) {
            if (l.size > 1 && l[1].c == LAM) {
                if (l.size > 2 && SHADDA in l[2].s && l[2].c in SOLAIRES && voyelle(l[1].s) == null) {
                    out.add("a" + CONSONNES.getValue(l[2].c).style(acad) + "-")
                    i = 2
                    l[2].s = l[2].s.replace(SHADDA.toString(), "")
                } else if (voyelle(l[1].s) == null && SHADDA !in l[1].s) {
                    out.add("al-"); i = 2
                } else {
                    out.add("a"); i = 1
                }
            } else {
                out.add("i"); i = 1
            }
            derniere = null
        }

        while (i < l.size) {
            var c = l[i].c
            val s = l[i].s
            val v = voyelle(s)
            val prec = l.getOrNull(i - 1)
            val precNue = prec != null && prec.c in CONSONNES && voyelle(prec.s) == null &&
                SUKUN !in prec.s && SUKUN_U !in prec.s && out.isNotEmpty()

            // petits waw / ya coraniques : allongent la voyelle précédente
            if (c == PETIT_WAW || c == PETIT_YA) {
                val d = derniere
                if (out.isNotEmpty() && (d == 'u' || d == 'i')) { out[out.lastIndex] = LONGUES.getValue(d).style(acad); derniere = null }
                i++; continue
            }
            // alif de liaison après un préfixe (و ف ب ل ك) : muet ; l'article garde son « l » (wal-qamari, wach-chamsi)
            if (c == ALIF_WASLA && i > 0) {
                val suite = l.getOrNull(i + 1)
                if (suite != null && suite.c == LAM && voyelle(suite.s) == null && SHADDA !in suite.s) {
                    val apres = l.getOrNull(i + 2)
                    if (apres != null && SHADDA in apres.s && apres.c in SOLAIRES) {
                        out.add(CONSONNES.getValue(apres.c).style(acad) + "-")
                        apres.s = apres.s.replace(SHADDA.toString(), "")
                    } else {
                        out.add("l-")
                    }
                    derniere = null; i += 2; continue
                }
                derniere = null; i++; continue
            }
            // waw / ya qui portent le petit alif : â (ٱلصَّلَوٰة → as-salâ)
            if ((c == WAW || c == YA) && ALIF_SUSCRIT in s && v == null && SHADDA !in s) {
                if (derniere == 'a' && out.isNotEmpty()) out[out.lastIndex] = longueA() else out.add(longueA())
                derniere = null; i++; continue
            }
            // ى : a long après fatha, i long après kasra, sinon ya consonne
            if (c == ALIF_MAQSOURA) {
                if (prec != null && FATHATAN in prec.s) { i++; continue } // support muet du tanwîn (هُدًى)
                if (v != null || SHADDA in s || SUKUN in s || SUKUN_U in s) {
                    c = YA
                } else if (derniere == 'i' && out.isNotEmpty()) {
                    out[out.lastIndex] = LONGUES.getValue('i').style(acad); derniere = null; i++; continue
                } else if (!(derniere == 'a' || precNue)) {
                    c = YA
                }
            }
            // آ : hamza (sauf en début de mot) + â
            if (c == ALIF_MADDA) {
                if (out.isNotEmpty()) out.add(CONSONNES.getValue(HAMZA).style(acad))
                ajouterVoyelle('a', longue = true)
                i++; continue
            }
            // alif : allongement ou voyelle portée
            if (c == ALIF || c == ALIF_WASLA || c == ALIF_MAQSOURA) {
                when {
                    derniere == 'a' && out.isNotEmpty() -> { out[out.lastIndex] = longueA(); derniere = null }
                    (precNue || MADDA in s) && c != ALIF_WASLA -> out.add(longueA())
                    v != null -> ajouterVoyelle(v)
                }
                i++; continue
            }
            // tâ marbûta : « t » + voyelle dans le verset ; à la pause « a » (« t » après un â : salât)
            if (c == TA_MARBOUTA) {
                when {
                    v != null -> {
                        out.add("t"); ajouterVoyelle(v)
                        if (s.any { it in TANWIN }) { out.add("n"); derniere = null }
                    }
                    out.isNotEmpty() && out.last() == longueA() -> out.add("t")
                    derniere != 'a' -> out.add("a")
                }
                i++; continue
            }
            // ya / waw final sans signe après une consonne sans voyelle : i long / ou long implicites
            if ((c == YA || c == WAW) && s.isEmpty() && i == l.lastIndex && precNue) {
                out.add(LONGUES.getValue(if (c == YA) 'i' else 'u').style(acad)); derniere = null
                i++; continue
            }
            // waw / ya de prolongation
            if (c == WAW && v == null && SHADDA !in s && derniere == 'u' && out.isNotEmpty()) {
                out[out.lastIndex] = LONGUES.getValue('u').style(acad); derniere = null; i++; continue
            }
            if (c == YA && v == null && SHADDA !in s && derniere == 'i' && out.isNotEmpty()) {
                out[out.lastIndex] = LONGUES.getValue('i').style(acad); derniere = null; i++; continue
            }
            val paire = CONSONNES[c]
            if (paire == null) { i++; continue }
            var cons = paire.style(acad)
            // hamza en tout début de mot : on ne l'écrit pas (ard, ism)
            if (out.isEmpty() && c in HAMZAS) cons = ""
            // shadda : lettre doublée, sauf en tête de mot (assimilation avec le mot d'avant : مِّن → min)
            if (SHADDA in s && out.isNotEmpty()) cons += cons
            out.add(cons)
            derniere = null
            if (v != null) {
                ajouterVoyelle(v)
                if (s.any { it in TANWIN }) { out.add("n"); derniere = null }
            }
            if (ALIF_SUSCRIT in s && (v == 'a' || v == null)) {
                if (v == 'a') out[out.lastIndex] = longueA() else out.add(longueA())
                derniere = null
            }
            i++
        }

        var res = out.joinToString("")
        // Le nom d'Allah après un préfixe : lillâhi, billâhi.
        res = res.replace(Regex("llah(?=$|[aiou])"), if (acad) "llāh" else "llâh")
        if (!acad) {
            if (res.endsWith("iyy")) res = res.dropLast(3) + "î"
            else if (res.endsWith("ouww")) res = res.dropLast(4) + "oû"
        }
        return res
    }
}
