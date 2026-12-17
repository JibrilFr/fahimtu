"""Shared pipeline tools: paths, source readers, Arabic helpers."""

import collections
import json
import re
import sys
import unicodedata
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "sources"
DATA = ROOT / "data"
BUILD = ROOT / "build"

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")

# ---------------------------------------------------------------- Arabic
HARAKAT = "ًٌٍَُِّْٰٕٖۣٓٔٗ٘ۖۗۘۙۚۛۜ۟۠ۡۢۤۥۦ۪ۭۧۨ۫۬"
_HARAKAT_RE = re.compile(f"[{HARAKAT}ـ]")


def strip_vowels(text):
    """Removes vowels, Quranic marks and tatweel (for search)."""
    t = _HARAKAT_RE.sub("", text)
    return t.replace("ٱ", "ا")  # alif wasla -> alif


def normalize_root(r):
    """Normalizes a root to compare sources: unified hamzas, ى -> ي."""
    return "".join("ء" if c in "أإآؤئءٱ" else ("ي" if c == "ى" else c) for c in r if c not in " -")


# ---------------------------------------------------------------- morphology
# Canonical form of attached pronouns, by person (corpus tags)
ATTACHED_PRONOUNS = {
    "1S": "ـي",
    "1P": "ـنَا",
    "2MS": "ـكَ",
    "2FS": "ـكِ",
    "2D": "ـكُمَا",
    "2MP": "ـكُمْ",
    "2FP": "ـكُنَّ",
    "3MS": "ـهُ",
    "3FS": "ـهَا",
    "3D": "ـهُمَا",
    "3MP": "ـهُمْ",
    "3FP": "ـهُنَّ",
}
# Canonical form of independent pronouns
INDEPENDENT_PRONOUNS = {
    "1S": "أَنَا",
    "1P": "نَحْنُ",
    "2MS": "أَنتَ",
    "2FS": "أَنتِ",
    "2D": "أَنتُمَا",
    "2MP": "أَنتُمْ",
    "2FP": "أَنتُنَّ",
    "3MS": "هُوَ",
    "3FS": "هِيَ",
    "3D": "هُمَا",
    "3MP": "هُمْ",
    "3FP": "هُنَّ",
}


class Segment:
    __slots__ = ("form", "pos", "features", "lemma", "root", "prefix", "suffix")

    def __init__(self, form, pos, features):
        self.form = form
        self.pos = pos
        self.features = features
        self.lemma = next((t[4:] for t in features if t.startswith("LEM:")), None)
        self.root = next((t[5:] for t in features if t.startswith("ROOT:")), None)
        self.prefix = "PREF" in features
        self.suffix = "SUFF" in features

    def tags(self):
        """Tags without LEM/ROOT/PREF/SUFF."""
        return [t for t in self.features if not t.startswith(("LEM:", "ROOT:")) and t not in ("PREF", "SUFF")]


class Word:
    __slots__ = ("s", "a", "w", "segments")

    def __init__(self, s, a, w):
        self.s, self.a, self.w = s, a, w
        self.segments = []

    @property
    def ref(self):
        return f"{self.s}:{self.a}:{self.w}"

    @property
    def form(self):
        return "".join(g.form for g in self.segments)

    @property
    def stem(self):
        """The main segment: the first one that is neither a prefix nor a suffix."""
        for g in self.segments:
            if not g.prefix and not g.suffix:
                return g
        return self.segments[0]

    @property
    def key(self):
        """Key of the base word. Pronouns have no lemma in the corpus. They are
        grouped by person, keeping apart:
        - pronouns attached after a preposition (لَهُمْ, بِهِ): ـهُمْ, ـهُ…;
        - independent pronouns (هُوَ, وَهُمْ, أَنتَ): هُوَ, هُمْ, أَنتَ…"""
        t = self.stem
        if t.lemma:
            return t.lemma
        if "PRON" in t.features:
            person = next((x for x in t.features if x[:1] in "123" and len(x) <= 3), None)
            i = self.segments.index(t)
            after_preposition = i > 0 and self.segments[i - 1].prefix and "P" in self.segments[i - 1].tags()
            table = ATTACHED_PRONOUNS if after_preposition else INDEPENDENT_PRONOUNS
            if person in table:
                return table[person]
        return t.form


def load_morphology():
    path = SOURCES / "morphologie" / "quran-morphology.txt"
    words = collections.OrderedDict()
    with open(path, encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            parts = line.split("\t")
            if len(parts) < 4:
                continue
            loc, form, pos, features = parts
            s, a, w, _ = (int(x) for x in loc.split(":"))
            k = (s, a, w)
            if k not in words:
                words[k] = Word(s, a, w)
            words[k].segments.append(Segment(form, pos, features.split("|")))
    return words


# ---------------------------------------------------------------- other sources
def load_tanzil():
    """{(s, a): text} from the Tanzil file "s|a|text"."""
    verses = {}
    with open(SOURCES / "tanzil" / "quran-uthmani.txt", encoding="utf-8") as f:
        for line in f:
            line = line.rstrip("\n")
            if not line or line.startswith("#"):
                continue
            s, a, text = line.split("|", 2)
            verses[(int(s), int(a))] = text
    return verses


def load_qul(language):
    """{(s, a, w): text} for 'french' or 'english'."""
    z = SOURCES / "qul" / f"{language}-wbw-translation.json.zip"
    with zipfile.ZipFile(z) as zf:
        d = json.loads(zf.read(zf.namelist()[0]).decode("utf-8"))
    return {tuple(int(x) for x in k.split(":")): v for k, v in d.items()}


# QuranEnc translation key -> translator name stored in the database
QURANENC = {
    "french_hameedullah": "Hamidullah",
    "french_rashid": "Rachid Maach",
    "french_montada": "Montada (Noor International)",
    "french_mokhtasar": "Al-Mukhtasar (explication)",
}


def load_quranenc(key):
    d = json.loads((SOURCES / "quranenc" / f"{key}.json").read_text(encoding="utf-8"))
    return {(int(v["sura"]), int(v["aya"])): v for v in d}


def write_json(path, obj):
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_text(json.dumps(obj, ensure_ascii=False, indent=1), encoding="utf-8")


def read_json(path, default=None):
    if not path.exists():
        return default
    return json.loads(path.read_text(encoding="utf-8"))


def nfc(t):
    return unicodedata.normalize("NFC", t)
