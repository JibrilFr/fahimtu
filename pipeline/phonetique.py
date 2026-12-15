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


def transcrire(mot, style="fr", verbe=False):
    """Transcrit un mot arabe vocalisé. style = 'fr' ou 'acad'.
    verbe=True : un « ال » initial n'est pas l'article (الْتَقَى = iltaqâ)."""
    k = 0 if style == "fr" else 1
    mot = mot.strip().lstrip("ـ")  # pronoms collés notés « ـهُمْ »
    if mot in EXCEPTIONS:
        return EXCEPTIONS[mot][k]
    squelette = "".join(c for c in mot if c not in SIGNES).replace("ٱ", "ا")
    if squelette == "الله":  # quel que soit l'ordre des signes (shadda puis fatha, ou l'inverse)
        return EXCEPTIONS["اللَّه"][k]
    L = _lettres(mot)
    if verbe and L and L[0][0] in ("ا", "ٱ") and len(L) > 1 and L[1][0] == "ل":
        L[0][0] = "VERBE"  # neutralise la détection de l'article ci-dessous
        out_init = "i"
    else:
        out_init = None
    out = []          # morceaux produits
    i = 0
    derniere_voyelle = None  # dernière voyelle brève prononcée (a/i/u) pour les longues

    def ajouter_voyelle(v, longue=False):
        nonlocal derniere_voyelle
        out.append((LONGUES if longue else VOYELLES)[v][k])
        derniere_voyelle = None if longue else v

    if out_init:
        out.append(out_init)
        i = 1
    # --- début de mot : alif sans hamza (article, hamzat al-wasl)
    elif L and L[0][0] in ("ا", "ٱ") and _voyelle(L[0][1]) is None and MADDA not in L[0][1]:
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

        # consonne précédente sans voyelle ni soukoun : fatha implicite devant un alif (قالَ, كِتاب, أَمّا)
        prec_nue = (i > 0 and L[i - 1][0] in CONSONNES and _voyelle(L[i - 1][1]) is None
                    and SUKUN not in L[i - 1][1] and SUKUN_U not in L[i - 1][1] and out)

        # petits waw / ya coraniques : allongent la voyelle précédente
        if c in ("ۥ", "ۦ"):
            if out and derniere_voyelle in ("u", "i"):
                out[-1] = LONGUES[derniere_voyelle][k]
                derniere_voyelle = None
            i += 1
            continue

        # ى : a long après fatha, i long après kasra, sinon ya consonne (شَيْء, بُنَيّ, خِزْي)
        if c == "ى":
            if i > 0 and FATHATAN in L[i - 1][1]:  # support muet du tanwîn (هُدًى)
                i += 1
                continue
            if v or SHADDA in s or SUKUN in s or SUKUN_U in s:
                c = "ي"
            elif derniere_voyelle == "i" and out:
                out[-1] = LONGUES["i"][k]
                derniere_voyelle = None
                i += 1
                continue
            elif not (derniere_voyelle == "a" or prec_nue):
                c = "ي"

        # آ (alif madda) : hamza (sauf en début de mot) + â (آمَنَ, مَآب, قُرْآن)
        if c == "آ":
            if out:
                out.append(CONSONNES["ء"][k])
            ajouter_voyelle("a", longue=True)
            i += 1
            continue

        # alif : allongement ou voyelle portée
        if c in ("ا", "ٱ", "ى"):
            if derniere_voyelle == "a" and out:   # a + alif = â
                out[-1] = LONGUES["a"][k]
                derniere_voyelle = None
            elif (prec_nue or MADDA in s) and c != "ٱ":
                out.append(LONGUES["a"][k])
            elif v:
                ajouter_voyelle(v)
            i += 1
            continue

        # tâ marbûta à la pause : « a », mais « t » après un â (salât, zakât, hayât)
        if c == "ة":
            if out and out[-1] == LONGUES["a"][k]:
                out.append("t")
            elif derniere_voyelle != "a":
                out.append("a")
            i += 1
            continue

        # ya / waw final sans signe après une consonne sans voyelle : i long / ou long implicites (مُتَّقي)
        if c in ("ي", "و") and s == "" and i == len(L) - 1 and prec_nue:
            out.append(LONGUES["i" if c == "ي" else "u"][k])
            derniere_voyelle = None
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
    if k == 0:  # style français : forme usuelle à la pause (nabî, walî, ‘adoû)
        if res.endswith("iyy"):
            res = res[:-3] + "î"
        elif res.endswith("ouww"):
            res = res[:-4] + "oû"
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
    ("\u0627\u0644\u0644\u0651\u064e\u0647", "Allâh", "Allāh"),
    ("مِن", "min", "min"),
    ("فِي", "fî", "fī"),
    ("الَّذِي", "alladhî", "allaḏī"),
    ("سَأَلَ", "sa'ala", "saʾala"),
    ("عَظِيم", "‘adhîm", "ʿaẓīm"),
    ("كِتاب", "kitâb", "kitāb"),
    ("أَرْض", "ard", "arḍ"),
    ("سَماء", "samâ'", "samāʾ"),
    ("مَآب", "ma'âb", "maʾāb"),
    ("شَىْء", "chay'", "šayʾ"),
    ("خِزْى", "khizy", "ḫizy"),
    ("هُدًى", "houdan", "hudan"),
    ("ـهُمْ", "houm", "hum"),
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
    ("بُنَىّ", "bounayy", "bunayy"),
    ("نَبِيّ", "nabî", "nabiyy"),
    ("عَدُوّ", "‘adoû", "ʿaduww"),
    ("حَياة", "hayât", "ḥayāt"),
    ("مُتَّقي", "mouttaqî", "muttaqī"),
    ("صَلاة", "salât", "ṣalāt"),
    ("زَكاة", "zakât", "zakāt"),
    ("أَحَبَّ", "ahabba", "aḥabba"),
    ("أَمّا", "ammâ", "ammā"),
    ("فِى", "fî", "fī"),
    ("اهْتَدَى", "ihtadâ", "ihtadā"),
    ("قُوَّة", "qouwwa", "quwwa"),
    ("مَسْجِد", "masdjid", "masǧid"),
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
