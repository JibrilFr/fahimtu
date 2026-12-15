"""Phonétique générée par règles à partir de l'arabe vocalisé.

Deux styles (cahier des charges, annexe B) :
- « fr »  : française, lisible sans apprentissage (qalb, qouloûb, ach-chams) ;
- « acad » : académique, norme DIN 31635 (qalb, qulūb, aš-šams).

Le générateur vise la forme de citation des mots (fiches) : il lit la forme
« à la pause » (tâ marbûta = a, pas de voyelle de cas ajoutée).

Lancer ce fichier exécute les tests : python pipeline/phonetique.py
"""

FATHA, DAMMA, KASRA = "َ", "ُ", "ِ"
FATHATAN, DAMMATAN, KASRATAN = "ً", "ٌ", "ٍ"
SHADDA, SUKUN, SUKUN_U = "ّ", "ْ", "ۡ"
ALIF_SUSCRIT = "ٰ"  # petit alif (alif khanjariya)
MADDA = "ٓ"
HAMZA_HAUT, HAMZA_BAS = "ٔ", "ٕ"
PETIT_WAW, PETIT_YA = "ۥ", "ۦ"
SIGNES = set(FATHA + DAMMA + KASRA + FATHATAN + DAMMATAN + KASRATAN + SHADDA + SUKUN + SUKUN_U
             + ALIF_SUSCRIT + MADDA + HAMZA_HAUT + HAMZA_BAS + "ۣۭٖ۟۠ۢۧۨٗ٘")

CONSONNES = {
    # lettre : (français, académique)
    "ب": ("b", "b"), "ت": ("t", "t"), "ث": ("th", "ṯ"), "ج": ("dj", "ǧ"), "ح": ("h", "ḥ"),
    "خ": ("kh", "ḫ"), "د": ("d", "d"), "ذ": ("dh", "ḏ"), "ر": ("r", "r"), "ز": ("z", "z"),
    "س": ("s", "s"), "ش": ("ch", "š"), "ص": ("s", "ṣ"), "ض": ("d", "ḍ"), "ط": ("t", "ṭ"),
    "ظ": ("dh", "ẓ"), "ع": ("‘", "ʿ"), "غ": ("gh", "ġ"), "ف": ("f", "f"), "ق": ("q", "q"),
    "ك": ("k", "k"), "ل": ("l", "l"), "م": ("m", "m"), "ن": ("n", "n"), "ه": ("h", "h"),
    "و": ("w", "w"), "ي": ("y", "y"), "ء": ("'", "ʾ"), "أ": ("'", "ʾ"), "إ": ("'", "ʾ"),
    "ؤ": ("'", "ʾ"), "ئ": ("'", "ʾ"), "ٔ": ("'", "ʾ"),
}
SOLAIRES = set("تثدذرزسشصضطظلن")
VOYELLES = {"a": ("a", "a"), "i": ("i", "i"), "u": ("ou", "u")}
LONGUES = {"a": ("â", "ā"), "i": ("î", "ī"), "u": ("oû", "ū")}

EXCEPTIONS = {
    "اللَّه": ("Allâh", "Allāh"),
    "ٱللَّه": ("Allâh", "Allāh"),
    "اللَّهُمَّ": ("Allâhoumma", "Allāhumma"),
}


def _lettres(mot):
    """Découpe en [lettre, signes] (les signes suivent leur lettre)."""
    res = []
    for c in mot:
        if c == "ـ":  # tatweel
            continue
        if c in SIGNES and res:
            res[-1][1] += c
        elif c in SIGNES:
            continue
        else:
            res.append([c, ""])
    return res


def _voyelle(signes):
    if FATHA in signes or FATHATAN in signes:
        return "a"
    if KASRA in signes or KASRATAN in signes:
        return "i"
    if DAMMA in signes or DAMMATAN in signes:
        return "u"
    return None


def transcrire(mot, style="fr"):
    """Transcrit un mot arabe vocalisé. style = 'fr' ou 'acad'."""
    k = 0 if style == "fr" else 1
    mot = mot.strip()
    if mot in EXCEPTIONS:
        return EXCEPTIONS[mot][k]
    L = _lettres(mot)
    out = []          # morceaux produits
    i = 0
    derniere_voyelle = None  # dernière voyelle brève prononcée (a/i/u) pour les longues

    def ajouter_voyelle(v, longue=False):
        nonlocal derniere_voyelle
        out.append((LONGUES if longue else VOYELLES)[v][k])
        derniere_voyelle = None if longue else v

    # --- début de mot : alif sans hamza (article, hamzat al-wasl)
    if L and L[0][0] in ("ا", "ٱ") and _voyelle(L[0][1]) is None and MADDA not in L[0][1]:
        if len(L) > 1 and L[1][0] == "ل":
            # article al- (ou allaḏī…) : solaire si la lettre suivante porte la shadda
            if len(L) > 2 and SHADDA in L[2][1] and L[2][0] in SOLAIRES and _voyelle(L[1][1]) is None:
                c = CONSONNES[L[2][0]][k]
                out.append("a" + c + "-")
                i = 2  # la solaire sera écrite (une fois) par la boucle, la shadda étant « consommée »
                L[2][1] = L[2][1].replace(SHADDA, "")
            elif _voyelle(L[1][1]) is None and SHADDA not in L[1][1]:
                out.append("al-")
                i = 2
            else:
                out.append("a")
                i = 1
        else:
            out.append("i")  # voyelle d'appui : ism, ibn, istaghfara
            i = 1
        derniere_voyelle = None

    while i < len(L):
        c, s = L[i]
        v = _voyelle(s)
        fin = i == len(L) - 1

        # consonne précédente sans aucun signe : fatha implicite devant un alif (قالَ, كِتاب)
        prec_nue = i > 0 and L[i - 1][0] in CONSONNES and L[i - 1][1] == "" and out

        # alif : allongement, madda, ou support de hamza initiale
        if c in ("ا", "ٱ", "ى", "آ"):
            madda = MADDA in s or c == "آ"
            if derniere_voyelle == "a" and out:   # a + alif = â (avec ou sans madda)
                out[-1] = LONGUES["a"][k]
                derniere_voyelle = None
            elif prec_nue and c != "ٱ":
                out.append(LONGUES["a"][k])
            elif madda:                            # ʾā : hamza (sauf en début de mot) + â
                if out:
                    out.append(CONSONNES["ء"][k])
                ajouter_voyelle("a", longue=True)
            elif v:
                ajouter_voyelle(v)
            i += 1
            continue

        # tâ marbûta à la pause
        if c == "ة":
            if derniere_voyelle != "a":
                out.append("a")
            i += 1
            continue

        # waw / ya de prolongation (lettre sans voyelle après la voyelle brève correspondante)
        if c == "و" and v is None and SHADDA not in s and derniere_voyelle == "u" and out:
            out[-1] = LONGUES["u"][k]
            derniere_voyelle = None
            i += 1
            continue
        if c == "ي" and v is None and SHADDA not in s and derniere_voyelle == "i" and out:
            out[-1] = LONGUES["i"][k]
            derniere_voyelle = None
            i += 1
            continue

        if c not in CONSONNES:
            i += 1
            continue

        cons = CONSONNES[c][k]
        # hamza en tout début de mot : on ne l'écrit pas (ard, ism)
        if not out and c in "ءأإؤئ":
            cons = ""
        if SHADDA in s:
            cons = cons * 2
        out.append(cons)
        derniere_voyelle = None
        if v:
            ajouter_voyelle(v)
            if s.count(FATHATAN) or s.count(KASRATAN) or s.count(DAMMATAN):
                out.append("n")
                derniere_voyelle = None
        if ALIF_SUSCRIT in s:  # petit alif : a long
            if v == "a" or v is None:
                if v == "a":
                    out[-1] = LONGUES["a"][k]
                else:
                    out.append(LONGUES["a"][k])
                derniere_voyelle = None
        if PETIT_WAW in s or (i + 1 < len(L) and L[i + 1][0] == "ۥ"):
            pass
        i += 1

    res = "".join(out)
    return res


TESTS = [
    # (arabe, français, académique)
    ("قَلْب", "qalb", "qalb"),
    ("قُلُوب", "qouloûb", "qulūb"),
    ("شَمْس", "chams", "šams"),
    ("خَيْر", "khayr", "ḫayr"),
    ("الشَّمْس", "ach-chams", "aš-šams"),
    ("القَمَر", "al-qamar", "al-qamar"),
    ("رَحِيم", "rahîm", "raḥīm"),
    ("رَحْمَة", "rahma", "raḥma"),
    ("رَحْمٰن", "rahmân", "raḥmān"),
    ("قالَ", "qâla", "qāla"),
    ("يَوْم", "yawm", "yawm"),
    ("دُنْيا", "dounyâ", "dunyā"),
    ("عِلْم", "‘ilm", "ʿilm"),
    ("اللَّه", "Allâh", "Allāh"),
    ("مِن", "min", "min"),
    ("فِي", "fî", "fī"),
    ("الَّذِي", "alladhî", "allaḏī"),
    ("سَأَلَ", "sa'ala", "saʾala"),
    ("عَظِيم", "‘adhîm", "ʿaẓīm"),
    ("كِتاب", "kitâb", "kitāb"),
    ("أَرْض", "ard", "arḍ"),
    ("سَمَآء", "samâ'", "samāʾ"),
    ("اسْم", "ism", "ism"),
    ("رَبّ", "rabb", "rabb"),
    ("مُؤْمِن", "mou'min", "muʾmin"),
    ("عَلَى", "‘alâ", "ʿalā"),
    ("إِنّ", "inn", "inn"),
    ("وَجَدَ", "wadjada", "waǧada"),
    ("ظَلَمَ", "dhalama", "ẓalama"),
    ("دِين", "dîn", "dīn"),
    ("آيَة", "âya", "āya"),
    ("قُرْآن", "qour'ân", "qurʾān"),
]


if __name__ == "__main__":
    import sys
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    echecs = 0
    for ar, fr, acad in TESTS:
        r_fr, r_ac = transcrire(ar, "fr"), transcrire(ar, "acad")
        ok = r_fr == fr and r_ac == acad
        echecs += not ok
        print(f"{'ok ' if ok else 'ÉCHEC'} {ar:10} fr={r_fr:12} (attendu {fr:12}) acad={r_ac:10} (attendu {acad})")
    print(f"\n{len(TESTS) - echecs}/{len(TESTS)} tests réussis")
    sys.exit(1 if echecs else 0)
