"""Coverage of the Quran by word frequency (first attempt, 15/12/2026).

Data: quran-morphology.txt, from https://github.com/mustafa0x/quran-morphology
(corrected version of the Quranic Arabic Corpus v0.4, https://corpus.quran.com, GPL).
The data file is not included here: download it, then run
    python research/coverage.py path/to/quran-morphology.txt

Outputs: number of words, lemmas and roots; split by category;
coverage curve in "whole words" (the counting kept) and in "segments"
(the counting rejected); the 40 most frequent words.
Exploration script: replaced by the data pipeline (phase 0).
"""

import collections
import sys

sys.stdout.reconfigure(encoding="utf-8")
path = sys.argv[1]
words = collections.OrderedDict()  # (s, a, w) -> list of segments
with open(path, encoding="utf-8") as f:
    for line in f:
        line = line.rstrip("\n")
        if not line or line.startswith("#"):
            continue
        parts = line.split("\t")
        if len(parts) < 4:
            continue
        loc, form, pos, feats = parts
        s, a, w, seg = loc.split(":")
        features = feats.split("|")
        lem = next((x[4:] for x in features if x.startswith("LEM:")), None)
        root = next((x[5:] for x in features if x.startswith("ROOT:")), None)
        words.setdefault((s, a, w), []).append(dict(form=form, pos=pos, f=features, lem=lem, root=root))


def stem(segs):
    # main segment: first segment that is neither PREF nor SUFF
    for sg in segs:
        if "PREF" not in sg["f"] and "SUFF" not in sg["f"]:
            return sg
    return segs[0]


def category(sg):
    f = sg["f"]
    if sg["pos"] == "V":
        return "verbe"
    if "PN" in f:
        return "nom propre"
    if sg["pos"] == "N" and not any(t in f for t in ("PRON", "DEM", "REL", "T", "LOC")):
        return "nom/adjectif"
    return "mot outil"


token_count = len(words)
counts = collections.Counter()
category_of = {}
roots = collections.Counter()
for segs in words.values():
    sg = stem(segs)
    key = sg["lem"] or sg["form"]
    counts[key] += 1
    category_of[key] = category(sg)
    if sg["root"]:
        roots[sg["root"]] += 1

print("mots (tokens):", token_count, " lemmes distincts:", len(counts), " racines:", len(roots))
by_category = collections.Counter()
for k, c in counts.items():
    by_category[category_of[k]] += c
print("répartition des occurrences:", {k: f"{v / token_count:.1%}" for k, v in by_category.items()})
print("lemmes par catégorie:", collections.Counter(category_of.values()))


def curve(counter, total, label):
    ranked = counter.most_common()
    acc = 0
    marks = [50, 100, 200, 300, 400, 500, 750, 1000, 1500, 2000]
    out = []
    for i, (_k, c) in enumerate(ranked, 1):
        acc += c
        if i in marks:
            out.append(f"{i}:{acc / total:.1%}")
    print(label, " | ".join(out))
    for target in (0.5, 0.6, 0.7, 0.8, 0.9, 0.95):
        acc = 0
        for i, (_k, c) in enumerate(ranked, 1):
            acc += c
            if acc / total >= target:
                print(f"   {int(target * 100)}% -> {i} lemmes")
                break


curve(counts, token_count, "TOUS les mots     :")
content = collections.Counter({k: c for k, c in counts.items() if category_of[k] in ("nom/adjectif", "verbe")})
curve(content, token_count, "Noms+verbes seuls (part du texte total):")
print("TOP 40:", ", ".join(f"{k}({c},{category_of[k][:4]})" for k, c in counts.most_common(40)))

# Variant B: each segment counts (prefixes و ب ال ل, suffix pronouns...)
segment_counts = collections.Counter()
segment_total = 0
for segs in words.values():
    for sg in segs:
        segment_total += 1
        if sg["lem"]:
            key = sg["lem"]
        else:
            key = "PRON_SUFF:" + "|".join(x for x in sg["f"] if x[:1].isdigit())
        segment_counts[key] += 1
print("\nVariante B (segments):", segment_total, "unités,", len(segment_counts), "éléments distincts")
curve(segment_counts, segment_total, "SEGMENTS          :")
