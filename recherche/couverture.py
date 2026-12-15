"""Calcul de la couverture du Coran par fréquence de mots (premier essai, 15/12/2026).

Données : quran-morphology.txt, de https://github.com/mustafa0x/quran-morphology
(version corrigée du Quranic Arabic Corpus v0.4, https://corpus.quran.com, GPL).
Le fichier de données n'est pas inclus ici : le télécharger puis lancer
    python couverture.py chemin/vers/quran-morphology.txt

Sorties : nombre de mots, lemmes et racines ; répartition par catégorie ;
courbe de couverture en « mots entiers » (comptage retenu) et en « segments »
(comptage écarté) ; les 40 mots les plus fréquents.
Script exploratoire : il sera remplacé par le pipeline de données (phase 0).
"""
import sys, collections
sys.stdout.reconfigure(encoding="utf-8")
path = sys.argv[1]
words = collections.OrderedDict()  # (s,a,w) -> list of segments
for line in open(path, encoding="utf-8"):
    line = line.rstrip("\n")
    if not line or line.startswith("#"):
        continue
    parts = line.split("\t")
    if len(parts) < 4:
        continue
    loc, form, pos, feats = parts
    s, a, w, seg = loc.split(":")
    f = feats.split("|")
    lem = next((x[4:] for x in f if x.startswith("LEM:")), None)
    root = next((x[5:] for x in f if x.startswith("ROOT:")), None)
    words.setdefault((s, a, w), []).append(dict(form=form, pos=pos, f=f, lem=lem, root=root))

def stem(segs):
    # main segment: first segment that is neither PREF nor SUFF
    for sg in segs:
        if "PREF" not in sg["f"] and "SUFF" not in sg["f"]:
            return sg
    return segs[0]

def cat(sg):
    f = sg["f"]
    if sg["pos"] == "V":
        return "verbe"
    if "PN" in f:
        return "nom propre"
    if sg["pos"] == "N" and not any(t in f for t in ("PRON", "DEM", "REL", "T", "LOC")):
        return "nom/adjectif"
    return "mot outil"

ntok = len(words)
cnt = collections.Counter()
catof = {}
roots = collections.Counter()
for k, segs in words.items():
    sg = stem(segs)
    key = sg["lem"] or sg["form"]
    cnt[key] += 1
    catof[key] = cat(sg)
    if sg["root"]:
        roots[sg["root"]] += 1

print("mots (tokens):", ntok, " lemmes distincts:", len(cnt), " racines:", len(roots))
bycat = collections.Counter()
for k, c in cnt.items():
    bycat[catof[k]] += c
print("répartition des occurrences:", {k: f"{v/ntok:.1%}" for k, v in bycat.items()})
print("lemmes par catégorie:", collections.Counter(catof.values()))

def curve(counter, total, label):
    ranked = counter.most_common()
    acc = 0
    marks = [50, 100, 200, 300, 400, 500, 750, 1000, 1500, 2000]
    out = []
    for i, (k, c) in enumerate(ranked, 1):
        acc += c
        if i in marks:
            out.append(f"{i}:{acc/total:.1%}")
    print(label, " | ".join(out))
    acc = 0
    for target in (0.5, 0.6, 0.7, 0.8, 0.9, 0.95):
        a2 = 0
        for i, (k, c) in enumerate(ranked, 1):
            a2 += c
            if a2 / total >= target:
                print(f"   {int(target*100)}% -> {i} lemmes")
                break

curve(cnt, ntok, "TOUS les mots     :")
content = collections.Counter({k: c for k, c in cnt.items() if catof[k] in ("nom/adjectif", "verbe")})
curve(content, ntok, "Noms+verbes seuls (part du texte total):")
print("TOP 40:", ", ".join(f"{k}({c},{catof[k][:4]})" for k, c in cnt.most_common(40)))

# Variante B : chaque segment compte (préfixes و ب ال ل, pronoms suffixes...)
seg = collections.Counter()
nseg = 0
for k, segs in words.items():
    for sg in segs:
        nseg += 1
        if sg["lem"]:
            key = sg["lem"]
        else:
            key = "PRON_SUFF:" + "|".join(x for x in sg["f"] if x[:1].isdigit())
        seg[key] += 1
print("\nVariante B (segments):", nseg, "unités,", len(seg), "éléments distincts")
curve(seg, nseg, "SEGMENTS          :")
