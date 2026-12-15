"""Outils communs au pipeline : chemins, lecture des sources, aides pour l'arabe."""
import collections
import json
import re
import sys
import unicodedata
import zipfile
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
SOURCES = RACINE / "sources"
DONNEES = RACINE / "donnees"
BUILD = RACINE / "build"

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

# ---------------------------------------------------------------- arabe
HARAKAT = "ًٌٍَُِّْٰٕٖۣٓٔٗ٘ۖۗۘۙۚۛۜ۟۠ۡۢۤۥۦ۪ۭۧۨ۫۬"
_HARAKAT_RE = re.compile(f"[{HARAKAT}ـ]")


def sans_voyelles(texte):
    """Retire voyelles, signes coraniques et tatweel (pour la recherche)."""
    t = _HARAKAT_RE.sub("", texte)
    return t.replace("ٱ", "ا")  # alif wasla -> alif


def norm_racine(r):
    """Normalise une racine pour comparer des sources : hamzas unifiées, ى -> ي."""
    return "".join("ء" if c in "أإآؤئءٱ" else ("ي" if c == "ى" else c) for c in r if c not in " -")


# ---------------------------------------------------------------- morphologie
# Forme canonique des pronoms collés, par personne (étiquettes du corpus)
PRONOMS_COLLES = {
    "1S": "ـي", "1P": "ـنَا",
    "2MS": "ـكَ", "2FS": "ـكِ", "2D": "ـكُمَا", "2MP": "ـكُمْ", "2FP": "ـكُنَّ",
    "3MS": "ـهُ", "3FS": "ـهَا", "3D": "ـهُمَا", "3MP": "ـهُمْ", "3FP": "ـهُنَّ",
}
# Forme canonique des pronoms isolés
PRONOMS_ISOLES = {
    "1S": "أَنَا", "1P": "نَحْنُ",
    "2MS": "أَنتَ", "2FS": "أَنتِ", "2D": "أَنتُمَا", "2MP": "أَنتُمْ", "2FP": "أَنتُنَّ",
    "3MS": "هُوَ", "3FS": "هِيَ", "3D": "هُمَا", "3MP": "هُمْ", "3FP": "هُنَّ",
}


class Segment:
    __slots__ = ("forme", "pos", "traits", "lemme", "racine", "pref", "suff")

    def __init__(self, forme, pos, traits):
        self.forme = forme
        self.pos = pos
        self.traits = traits
        self.lemme = next((t[4:] for t in traits if t.startswith("LEM:")), None)
        self.racine = next((t[5:] for t in traits if t.startswith("ROOT:")), None)
        self.pref = "PREF" in traits
        self.suff = "SUFF" in traits

    def tags(self):
        """Étiquettes sans LEM/ROOT/PREF/SUFF."""
        return [t for t in self.traits if not t.startswith(("LEM:", "ROOT:")) and t not in ("PREF", "SUFF")]


class Mot:
    __slots__ = ("s", "a", "w", "segments")

    def __init__(self, s, a, w):
        self.s, self.a, self.w = s, a, w
        self.segments = []

    @property
    def ref(self):
        return f"{self.s}:{self.a}:{self.w}"

    @property
    def forme(self):
        return "".join(g.forme for g in self.segments)

    @property
    def tronc(self):
        """Le segment principal : le premier qui n'est ni préfixe ni suffixe."""
        for g in self.segments:
            if not g.pref and not g.suff:
                return g
        return self.segments[0]

    @property
    def cle(self):
        """Clé du mot de base. Les pronoms n'ont pas de lemme dans le corpus. On les
        regroupe par personne, en séparant :
        - les pronoms collés après une préposition (لَهُمْ, بِهِ) : ـهُمْ, ـهُ… ;
        - les pronoms isolés (هُوَ, وَهُمْ, أَنتَ) : هُوَ, هُمْ, أَنتَ…"""
        t = self.tronc
        if t.lemme:
            return t.lemme
        if "PRON" in t.traits:
            pers = next((x for x in t.traits if x[:1] in "123" and len(x) <= 3), None)
            i = self.segments.index(t)
            apres_preposition = i > 0 and self.segments[i - 1].pref and "P" in self.segments[i - 1].tags()
            table = PRONOMS_COLLES if apres_preposition else PRONOMS_ISOLES
            if pers in table:
                return table[pers]
        return t.forme


def charger_morphologie():
    chemin = SOURCES / "morphologie" / "quran-morphology.txt"
    mots = collections.OrderedDict()
    with open(chemin, encoding="utf-8") as f:
        for ligne in f:
            ligne = ligne.rstrip("\n")
            if not ligne or ligne.startswith("#"):
                continue
            parties = ligne.split("\t")
            if len(parties) < 4:
                continue
            loc, forme, pos, traits = parties
            s, a, w, _ = (int(x) for x in loc.split(":"))
            k = (s, a, w)
            if k not in mots:
                mots[k] = Mot(s, a, w)
            mots[k].segments.append(Segment(forme, pos, traits.split("|")))
    return mots


# ---------------------------------------------------------------- autres sources
def charger_tanzil():
    """{(s, a): texte} à partir du fichier Tanzil « s|a|texte »."""
    versets = {}
    for ligne in open(SOURCES / "tanzil" / "quran-uthmani.txt", encoding="utf-8"):
        ligne = ligne.rstrip("\n")
        if not ligne or ligne.startswith("#"):
            continue
        s, a, texte = ligne.split("|", 2)
        versets[(int(s), int(a))] = texte
    return versets


def charger_qul(langue):
    """{(s, a, w): texte} pour 'french' ou 'english'."""
    z = SOURCES / "qul" / f"{langue}-wbw-translation.json.zip"
    with zipfile.ZipFile(z) as zf:
        d = json.loads(zf.read(zf.namelist()[0]).decode("utf-8"))
    return {tuple(int(x) for x in k.split(":")): v for k, v in d.items()}


QURANENC = {
    "french_hameedullah": "Hamidullah",
    "french_rashid": "Rachid Maach",
    "french_montada": "Montada (Noor International)",
    "french_mokhtasar": "Al-Mukhtasar (explication)",
}


def charger_quranenc(cle):
    d = json.loads((SOURCES / "quranenc" / f"{cle}.json").read_text(encoding="utf-8"))
    return {(int(v["sura"]), int(v["aya"])): v for v in d}


def ecrire_json(chemin, obj):
    chemin.parent.mkdir(parents=True, exist_ok=True)
    chemin.write_text(json.dumps(obj, ensure_ascii=False, indent=1), encoding="utf-8")


def lire_json(chemin, defaut=None):
    if not chemin.exists():
        return defaut
    return json.loads(chemin.read_text(encoding="utf-8"))


def nfc(t):
    return unicodedata.normalize("NFC", t)
