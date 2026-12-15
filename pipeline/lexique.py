"""Construit le lexique : un mot de base (lemme) par entrée, avec fréquence, rang,
couverture, catégorie, racine, formes rencontrées et sens mot à mot regroupés."""
import collections
import csv
import re

from commun import DONNEES, norm_racine

FONCTION = ("PRON", "DEM", "REL", "T", "LOC")
PALIERS = (0.80, 0.90, 0.95)


def categorie_auto(tronc_tags, pos):
    if pos == "V":
        return "verbe"
    if "PN" in tronc_tags:
        return "nom propre"
    if pos == "N" and not any(t in tronc_tags for t in FONCTION):
        return "nom"
    return "mot outil"


def charger_corrections():
    """donnees/categories_corrections.csv : lemme;categorie;raison"""
    p = DONNEES / "categories_corrections.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {r["lemme"]: r for r in csv.DictReader(f, delimiter=";")}


# ---------------------------------------------------------------- normalisation des gloses
_PAR = re.compile(r"\([^)]*\)|\[[^\]]*\]")
_PONCT = re.compile(r"[.,;:!?«»\"“”]+")
_DEBUT_EN = re.compile(r"^(and|so|then|but|indeed|surely|verily|the|a|an)\s+", re.I)
_DEBUT_FR = re.compile(r"^(et|puis|alors|or|mais|certes|le|la|les|l[’']|un|une|des|du|de|d[’'])\s*", re.I)


def norm_glose(texte, langue):
    t = _PAR.sub(" ", texte or "")
    t = _PONCT.sub(" ", t).strip().lower()
    t = re.sub(r"\s+", " ", t)
    deb = _DEBUT_EN if langue == "en" else _DEBUT_FR
    for _ in range(3):
        t2 = deb.sub("", t).strip()
        if t2 == t:
            break
        t = t2
    return t or (texte or "").strip().lower()


# ---------------------------------------------------------------- formes
_FIN_CAS = re.compile("[ًٌٍَُِْۭۡۢ]+$")
_NOMBRE = re.compile(r"^[MF]?[SDP]?$")
_PERSONNE = re.compile(r"^[123][MF]?[SDP]$")


def forme_sans_cas(forme):
    """Retire la voyelle de cas finale. Après l'article, le texte othmanien écrit
    la hamza sur un trait d'allongement (ٱلْـَٔايَٰت) : on la remet en ء (ءَايَٰت)."""
    if forme.startswith("ـ"):
        forme = "ء" + forme[1:].replace("ٔ", "", 1)
    return _FIN_CAS.sub("", forme)


def forme_verbale(m):
    """Verbe + pronom sujet collé (قُلْ + تُمْ = قُلْتُمْ), sans préfixes ni pronom complément.
    Le pronom sujet est le suffixe qui suit le verbe et porte la même personne que lui."""
    segs = m.segments
    t = m.tronc
    i = segs.index(t)
    pers = next((x for x in t.traits if _PERSONNE.match(x)), None)
    forme = t.forme
    if i + 1 < len(segs):
        s = segs[i + 1]
        if s.suff and "PRON" in s.traits and pers in s.traits:
            forme += s.forme
    return forme


def description_forme(tags, pos):
    """Étiquette lisible d'une forme : « pluriel », « passé, il », etc."""
    if pos == "V":
        aspect = "passé" if "PERF" in tags else "présent" if "IMPF" in tags else "impératif" if "IMPV" in tags else ""
        pers = next((t for t in tags if _PERSONNE.match(t)), "")
        passif = " (passif)" if "PASS" in tags else ""
        return f"{aspect} {pers}{passif}".strip()
    nombre = next((t for t in tags if t in ("MS", "FS", "M", "F", "MD", "FD", "MP", "FP", "D", "P")), "")
    if nombre.endswith("P"):
        return "pluriel"
    if nombre.endswith("D"):
        return "duel"
    return "singulier"


# ---------------------------------------------------------------- lexique
# Lemmes que le corpus écrit pareil mais qui viennent de racines différentes
# (عَصا : « désobéir » عصي et « bâton » عصو). On les sépare : « عَصا|عصي ».
MULTI = set()


def _cle_racine(c, racine):
    if c in MULTI:
        return f"{c}|{racine or '-'}"
    return c


def cle(m):
    """Clé du mot de base d'un mot du Coran (avec la racine si le lemme est ambigu)."""
    return _cle_racine(m.cle, m.tronc.racine)


def cle_segment(g):
    """Clé d'un segment principal (pour un second mot soudé, comme مَا dans مِمَّا)."""
    return _cle_racine(g.lemme, g.racine) if g.lemme else None


def construire(mots, qul_fr, qul_en):
    corrections = charger_corrections()
    total = len(mots)
    # Lemmes ambigus : plusieurs racines, ou des occurrences avec et sans racine (نَعَم « bétail » / « oui »)
    racines_de = collections.defaultdict(set)
    for m in mots.values():
        racines_de[m.cle].add(m.tronc.racine)
    MULTI.clear()
    MULTI.update(c for c, rs in racines_de.items() if len(rs) > 1)
    lex = {}
    for k, m in mots.items():
        t = m.tronc
        cle = _cle_racine(m.cle, t.racine)
        d = lex.get(cle)
        if d is None:
            d = lex[cle] = {
                "lemme": cle, "occurrences": 0, "racines": collections.Counter(), "pos": collections.Counter(),
                "categories": collections.Counter(), "refs": [], "formes": collections.Counter(),
                "gloses_en": collections.Counter(), "gloses_fr": collections.Counter(),
                "ex_en": {}, "ex_fr": {},
            }
        d["occurrences"] += 1
        d["racines"][t.racine] += 1
        d["pos"][t.pos] += 1
        tags = t.tags()
        d["categories"][categorie_auto(tags, t.pos)] += 1
        d["refs"].append(k)
        if t.pos == "N":
            d["formes"][(forme_sans_cas(t.forme), description_forme(tags, t.pos))] += 1
        elif t.pos == "V":
            d["formes"][(forme_verbale(m), description_forme(tags, t.pos))] += 1
        en = norm_glose(qul_en.get(k, ""), "en")
        fr = norm_glose(qul_fr.get(k, ""), "fr")
        d["gloses_en"][en] += 1
        d["gloses_fr"][fr] += 1
        d["ex_en"].setdefault(en, k)
        d["ex_fr"].setdefault(fr, k)

    classes = sorted(lex.values(), key=lambda d: (-d["occurrences"], d["lemme"]))
    cumul = 0
    for rang, d in enumerate(classes, 1):
        cumul += d["occurrences"]
        d["rang"] = rang
        d["couverture_cumulee"] = cumul / total
        d["racine"] = d["racines"].most_common(1)[0][0]
        d["pos_principal"] = d["pos"].most_common(1)[0][0]
        cat = d["categories"].most_common(1)[0][0]
        d["categorie_auto"] = cat
        corr = corrections.get(d["lemme"])
        d["categorie"] = corr["categorie"] if corr else cat
        d["categorie_corrigee"] = bool(corr)
    for p in PALIERS:
        n = next(d["rang"] for d in classes if d["couverture_cumulee"] >= p)
        for d in classes:
            d.setdefault("palier", None)
            if d["palier"] is None and d["rang"] <= n:
                d["palier"] = int(p * 100)
    return classes


def palier_limites(classes):
    return {int(p * 100): next(d["rang"] for d in classes if d["couverture_cumulee"] >= p) for p in PALIERS}


def racine_lettres(r):
    """« قلب » -> « ق ل ب »."""
    return " ".join(r) if r else ""


def cle_racine(r):
    return norm_racine(r or "")
