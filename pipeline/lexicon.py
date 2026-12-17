"""Builds the lexicon: one base word (lemma) per entry, with frequency, rank,
coverage, category, root, forms found and grouped word-by-word meanings."""

import collections
import csv
import re

from common import DATA, normalize_root

FUNCTION_TAGS = ("PRON", "DEM", "REL", "T", "LOC")
TIERS = (0.80, 0.90, 0.95)


def auto_category(stem_tags, pos):
    # The category values are stored in the database: they stay in French.
    if pos == "V":
        return "verbe"
    if "PN" in stem_tags:
        return "nom propre"
    if pos == "N" and not any(t in stem_tags for t in FUNCTION_TAGS):
        return "nom"
    return "mot outil"


def load_corrections():
    """data/category_corrections.csv: lemme;categorie;raison"""
    p = DATA / "category_corrections.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {r["lemme"]: r for r in csv.DictReader(f, delimiter=";")}


# ---------------------------------------------------------------- gloss normalization
_BRACKETS = re.compile(r"\([^)]*\)|\[[^\]]*\]")
_PUNCTUATION = re.compile(r"[.,;:!?«»\"“”]+")
_START_EN = re.compile(r"^(and|so|then|but|indeed|surely|verily|the|a|an)\s+", re.I)
_START_FR = re.compile(r"^(et|puis|alors|or|mais|certes|le|la|les|l[’']|un|une|des|du|de|d[’'])\s*", re.I)


def normalize_gloss(text, language):
    t = _BRACKETS.sub(" ", text or "")
    t = _PUNCTUATION.sub(" ", t).strip().lower()
    t = re.sub(r"\s+", " ", t)
    start = _START_EN if language == "en" else _START_FR
    for _ in range(3):
        t2 = start.sub("", t).strip()
        if t2 == t:
            break
        t = t2
    return t or (text or "").strip().lower()


# ---------------------------------------------------------------- forms
_CASE_ENDING = re.compile("[ًٌٍَُِْۭۡۢ]+$")
_NUMBER = re.compile(r"^[MF]?[SDP]?$")
_PERSON = re.compile(r"^[123][MF]?[SDP]$")


def form_without_case(form):
    """Removes the final case vowel. After the article, the Uthmani text writes
    the hamza on a lengthening stroke (ٱلْـَٔايَٰت): it is turned back into ء (ءَايَٰت)."""
    if form.startswith("ـ"):
        form = "ء" + form[1:].replace("ٔ", "", 1)
    return _CASE_ENDING.sub("", form)


def verb_form(m):
    """Verb + attached subject pronoun (قُلْ + تُمْ = قُلْتُمْ), without prefixes or object pronoun.
    The subject pronoun is the suffix that follows the verb and has the same person."""
    segs = m.segments
    t = m.stem
    i = segs.index(t)
    person = next((x for x in t.features if _PERSON.match(x)), None)
    form = t.form
    if i + 1 < len(segs):
        s = segs[i + 1]
        if s.suffix and "PRON" in s.features and person in s.features:
            form += s.form
    return form


def form_description(tags, pos):
    """Readable label of a form, stored in the database: « pluriel », « passé, il », etc."""
    if pos == "V":
        aspect = "passé" if "PERF" in tags else "présent" if "IMPF" in tags else "impératif" if "IMPV" in tags else ""
        person = next((t for t in tags if _PERSON.match(t)), "")
        passive = " (passif)" if "PASS" in tags else ""
        return f"{aspect} {person}{passive}".strip()
    number = next((t for t in tags if t in ("MS", "FS", "M", "F", "MD", "FD", "MP", "FP", "D", "P")), "")
    if number.endswith("P"):
        return "pluriel"
    if number.endswith("D"):
        return "duel"
    return "singulier"


# ---------------------------------------------------------------- lexicon
# Lemmas that the corpus spells the same way but that come from different roots
# (عَصا: "to disobey" عصي and "stick" عصو). They are kept apart: "عَصا|عصي".
MULTI_ROOT = set()


def _key_with_root(c, root):
    if c in MULTI_ROOT:
        return f"{c}|{root or '-'}"
    return c


def key(m):
    """Base word key of a Quran word (with the root if the lemma is ambiguous)."""
    return _key_with_root(m.key, m.stem.root)


def segment_key(g):
    """Key of a main segment (for a second fused word, like مَا in مِمَّا)."""
    return _key_with_root(g.lemma, g.root) if g.lemma else None


def build(words, qul_fr, qul_en):
    corrections = load_corrections()
    total = len(words)
    # Ambiguous lemmas: several roots, or occurrences with and without a root (نَعَم "cattle" / "yes")
    roots_of = collections.defaultdict(set)
    for m in words.values():
        roots_of[m.key].add(m.stem.root)
    MULTI_ROOT.clear()
    MULTI_ROOT.update(c for c, rs in roots_of.items() if len(rs) > 1)
    lex = {}
    for k, m in words.items():
        t = m.stem
        lemma_key = _key_with_root(m.key, t.root)
        d = lex.get(lemma_key)
        if d is None:
            d = lex[lemma_key] = {
                "lemma": lemma_key,
                "occurrences": 0,
                "roots": collections.Counter(),
                "pos": collections.Counter(),
                "categories": collections.Counter(),
                "refs": [],
                "forms": collections.Counter(),
                "glosses_en": collections.Counter(),
                "glosses_fr": collections.Counter(),
                "ex_en": {},
                "ex_fr": {},
            }
        d["occurrences"] += 1
        d["roots"][t.root] += 1
        d["pos"][t.pos] += 1
        tags = t.tags()
        d["categories"][auto_category(tags, t.pos)] += 1
        d["refs"].append(k)
        if t.pos == "N":
            d["forms"][(form_without_case(t.form), form_description(tags, t.pos))] += 1
        elif t.pos == "V":
            d["forms"][(verb_form(m), form_description(tags, t.pos))] += 1
        en = normalize_gloss(qul_en.get(k, ""), "en")
        fr = normalize_gloss(qul_fr.get(k, ""), "fr")
        d["glosses_en"][en] += 1
        d["glosses_fr"][fr] += 1
        d["ex_en"].setdefault(en, k)
        d["ex_fr"].setdefault(fr, k)

    ranked = sorted(lex.values(), key=lambda d: (-d["occurrences"], d["lemma"]))
    cumulative = 0
    for rank, d in enumerate(ranked, 1):
        cumulative += d["occurrences"]
        d["rank"] = rank
        d["cumulative_coverage"] = cumulative / total
        d["root"] = d["roots"].most_common(1)[0][0]
        d["main_pos"] = d["pos"].most_common(1)[0][0]
        cat = d["categories"].most_common(1)[0][0]
        d["auto_category"] = cat
        corr = corrections.get(d["lemma"])
        d["category"] = corr["categorie"] if corr else cat
        d["category_corrected"] = bool(corr)
    for p in TIERS:
        n = next(d["rank"] for d in ranked if d["cumulative_coverage"] >= p)
        for d in ranked:
            d.setdefault("tier", None)
            if d["tier"] is None and d["rank"] <= n:
                d["tier"] = int(p * 100)
    return ranked


def tier_limits(ranked):
    return {int(p * 100): next(d["rank"] for d in ranked if d["cumulative_coverage"] >= p) for p in TIERS}


def root_letters(r):
    """« قلب » -> « ق ل ب »."""
    return " ".join(r) if r else ""


def root_key(r):
    return normalize_root(r or "")
