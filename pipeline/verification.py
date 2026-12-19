"""Prepares the meaning review files (one per batch of words), and merges
the results.

  python pipeline/verification.py prepare 443 10          -> build/verification/batch_01.json …
  python pipeline/verification.py prepare_rest 55 90 10   -> batches of the words not reviewed yet
  python pipeline/verification.py merge                   -> data/verified_meanings.json

Each review file gathers, for each word: its word-by-word meanings (QUL French and
English, grouped and counted), two example verses with two French translations,
its forms, its root (Wiktionary meaning, Kazimirski page) and the root's family.
The reviewer cross-checks these sources and writes the chosen meaning in
data/meanings/batch_XX.json (the JSON keys stay in French: see pipeline/verification_guidelines.md).
"""

import collections
import sys

import lexicon
import phonetics
import roots
from common import BUILD, DATA, load_morphology, load_qul, load_quranenc, load_tanzil, read_json, write_json


def prepare(word_count, batch_count):
    words = load_morphology()
    qfr, qen = load_qul("french"), load_qul("english")
    ranked = lexicon.build(words, qfr, qen)
    tanzil = load_tanzil()
    hamidullah = load_quranenc("french_hameedullah")
    maach = load_quranenc("french_rashid")
    kaz = roots.Kazimirski()
    wik = roots.load_wiktionary()

    family = collections.defaultdict(list)
    for d in ranked:
        if d["root"]:
            family[d["root"]].append(d)

    def example(ref):
        s, a, w = ref
        return {
            "ref": f"{s}:{a}",
            "mot_n": w,
            "mot_arabe": words[ref].form,
            "verset_arabe": tanzil[(s, a)],
            "hamidullah": hamidullah[(s, a)]["translation"],
            "maach": maach[(s, a)]["translation"],
            "qul_fr_du_mot": qfr.get(ref, ""),
            "qul_en_du_mot": qen.get(ref, ""),
        }

    chosen = ranked[:word_count]
    roots_done = set()
    batches = [[] for _ in range(batch_count)]
    root_batches = [[] for _ in range(batch_count)]
    for i, d in enumerate(chosen):
        batch = i % batch_count  # comb distribution: each batch gets frequent and rare words
        en = d["glosses_en"].most_common(8)
        fr = d["glosses_fr"].most_common(8)
        example_refs = [d["ex_en"][en[0][0]]]
        if len(en) > 1 and en[1][1] >= 3:
            example_refs.append(d["ex_en"][en[1][0]])
        entry = {
            "rang": d["rank"],
            "lemme": d["lemma"],
            "racine": lexicon.root_letters(d["root"]),
            "categorie_proposee": d["category"],
            "nature_corpus": dict(d["pos"]),
            "occurrences": d["occurrences"],
            "phonetique": phonetics.transcribe(d["lemma"], "fr"),
            "gloses_anglaises_qul": [[g, c] for g, c in en],
            "gloses_francaises_qul": [[g, c] for g, c in fr],
            "formes": [[f, desc, c] for (f, desc), c in d["forms"].most_common(5)],
            "exemples": [example(r) for r in example_refs],
        }
        batches[batch].append(entry)
        r = d["root"]
        if r and r not in roots_done:
            roots_done.add(r)
            w = wik.get(roots.almanac_key(r))
            volume, page = kaz.reference(r)
            root_batches[batch].append(
                {
                    "racine": lexicon.root_letters(r),
                    "wiktionnaire": w["meaning"] if w else None,
                    "kazimirski": f"tome {volume}, page {page}",
                    "commande_kazimirski": f"python pipeline/roots.py {r}",
                    "famille": [
                        [f["lemma"], f["occurrences"], f["glosses_en"].most_common(1)[0][0]] for f in family[r][:10]
                    ],
                }
            )
    for i in range(batch_count):
        write_json(BUILD / "verification" / f"batch_{i + 1:02d}.json", {"mots": batches[i], "racines": root_batches[i]})
        print(f"batch_{i + 1:02d} : {len(batches[i])} mots, {len(root_batches[i])} racines")


def suspicious_form(d):
    """True if the base form of a verb does not look like a past tense "he" (أَحْبَبْ, يَشْعُرُ, مَلَكَتْ…)."""
    if d["category"] != "verbe":
        return False
    a = d["lemma"].split("|")[0]
    ending_ok = a.endswith("َ") or a.endswith("ى") or a.endswith("ا")
    is_present = a[:2] in ("يَ", "يُ", "تُ", "نُ") or a.startswith("أُ")
    return (not ending_ok) or is_present or a.endswith("تْ") or a.endswith("ت")


def prepare_rest(medium_size, rare_size, first_number, tier_limit=1956):
    """Batches for all the words not reviewed yet:
    - words up to the 95 % tier (rank <= tier_limit): batches of medium_size, full review file;
    - rarer words: batches of rare_size, light review file (one translation, all the verses if there are few)."""
    words = load_morphology()
    qfr, qen = load_qul("french"), load_qul("english")
    ranked = lexicon.build(words, qfr, qen)
    tanzil = load_tanzil()
    hamidullah = load_quranenc("french_hameedullah")
    maach = load_quranenc("french_rashid")
    kaz = roots.Kazimirski()
    wik = roots.load_wiktionary()
    verified = read_json(DATA / "verified_meanings.json", {"mots": {}, "racines": {}})
    done_words = set(verified["mots"])
    done_roots = set(verified["racines"])

    family = collections.defaultdict(list)
    for d in ranked:
        if d["root"]:
            family[d["root"]].append(d)

    def example(ref, full):
        s, a, w = ref
        e = {
            "ref": f"{s}:{a}",
            "mot_n": w,
            "mot_arabe": words[ref].form,
            "verset_arabe": tanzil[(s, a)],
            "hamidullah": hamidullah[(s, a)]["translation"],
            "qul_fr_du_mot": qfr.get(ref, ""),
            "qul_en_du_mot": qen.get(ref, ""),
        }
        if full:
            e["maach"] = maach[(s, a)]["translation"]
        return e

    def entry(d, full):
        en = d["glosses_en"].most_common(8 if full else 5)
        fr = d["glosses_fr"].most_common(8 if full else 5)
        if d["occurrences"] <= 3:
            example_refs = d["refs"][:3]
        else:
            example_refs = [d["ex_en"][en[0][0]]]
            if len(en) > 1 and (en[1][1] >= 3 or d["occurrences"] <= 8):
                example_refs.append(d["ex_en"][en[1][0]])
        e = {
            "rang": d["rank"],
            "lemme": d["lemma"],
            "racine": lexicon.root_letters(d["root"]),
            "categorie_proposee": d["category"],
            "nature_corpus": dict(d["pos"]),
            "occurrences": d["occurrences"],
            "phonetique": phonetics.transcribe(d["lemma"].split("|")[0], "fr", d["category"] == "verbe"),
            "gloses_anglaises_qul": [[g, c] for g, c in en],
            "gloses_francaises_qul": [[g, c] for g, c in fr],
            "formes": [[f, desc, c] for (f, desc), c in d["forms"].most_common(5)],
            "exemples": [example(r, full) for r in example_refs],
        }
        if suspicious_form(d):
            e["forme_de_base_a_verifier"] = True
        return e

    def root_entry(r):
        w = wik.get(roots.almanac_key(r))
        volume, page = kaz.reference(r)
        fam = []
        for f in family[r][:10]:
            v = verified["mots"].get(f["lemma"])
            fam.append([f["lemma"], f["occurrences"], v["sens"] if v else f["glosses_en"].most_common(1)[0][0]])
        return {
            "racine": lexicon.root_letters(r),
            "wiktionnaire": w["meaning"] if w else None,
            "kazimirski": f"tome {volume}, page {page}",
            "commande_kazimirski": f"python pipeline/roots.py {r}",
            "famille": fam,
        }

    remaining = [d for d in ranked if d["lemma"] not in done_words]
    groups = [
        ([d for d in remaining if d["rank"] <= tier_limit], medium_size, True),
        ([d for d in remaining if d["rank"] > tier_limit], rare_size, False),
    ]
    number = first_number
    roots_done = set(done_roots)
    for items, size, full in groups:
        batch_count = max(1, -(-len(items) // size))
        batches = [[] for _ in range(batch_count)]
        root_batches = [[] for _ in range(batch_count)]
        for i, d in enumerate(items):
            k = i % batch_count
            batches[k].append(entry(d, full))
            r = d["root"]
            letters = lexicon.root_letters(r)
            if r and letters not in roots_done:
                roots_done.add(letters)
                root_batches[k].append(root_entry(r))
        for k in range(batch_count):
            name = f"batch_{number:02d}"
            write_json(BUILD / "verification" / f"{name}.json", {"mots": batches[k], "racines": root_batches[k]})
            number += 1
        print(
            f"{'palier 95 %' if full else 'mots rares'} : {len(items)} mots en {batch_count} lots "
            f"(batch_{number - batch_count:02d} à batch_{number - 1:02d})"
        )


THEMES = {
    "Allah et ses attributs",
    "Foi et culte",
    "Au-delà",
    "Univers et nature",
    "Animaux",
    "Corps humain",
    "Personnes et famille",
    "Temps",
    "Lieux et habitat",
    "Objets et nourriture",
    "Qualités et sentiments",
    "Parole et savoir",
}
CATEGORIES = {"nom", "verbe", "mot outil", "nom propre"}
CONFIDENCES = {"haute", "moyenne", "basse"}
METHODS = {"sources concordantes", "vérifié par recherche"}
ENGLISH_WORDS = {"the", "and", "of", "to", "with", "which", "who", "when", "not", "is", "are", "be", "they", "you"}


def check(e, batch):
    """List of the anomalies of a reviewed entry."""
    problems = []
    s = e.get("sens") or ""
    if not s.strip():
        problems.append("sens vide")
    if len(s) > 45:
        problems.append(f"sens long ({len(s)} car.)")
    if set(s.lower().replace(",", " ").split()) & ENGLISH_WORDS:
        problems.append(f"mot anglais ? « {s} »")
    if e.get("categorie") not in CATEGORIES:
        problems.append(f"catégorie {e.get('categorie')!r}")
    if e.get("theme") not in THEMES and e.get("theme") is not None:
        problems.append(f"thème {e.get('theme')!r}")
    if e.get("confiance") not in CONFIDENCES:
        problems.append(f"confiance {e.get('confiance')!r}")
    if e.get("methode") not in METHODS:
        problems.append(f"méthode {e.get('methode')!r}")
    for sc in e.get("sens_contexte") or []:
        if not sc.get("sens"):
            problems.append("sens_contexte sans sens")
    base_form = e.get("forme_de_base")
    if base_form and not any("\u0621" <= c <= "\u064a" for c in base_form):
        problems.append(f"forme_de_base sans lettre arabe : {base_form!r}")
    return [f"{batch} · {e.get('lemme')} : {x}" for x in problems]


def merge():
    meanings, root_results, problems = {}, {}, []
    files = sorted((DATA / "meanings").glob("batch_*.json")) + [DATA / "meanings" / "corrections.json"]
    for p in files:
        if not p.exists():
            continue
        is_correction = p.name == "corrections.json"
        d = read_json(p, {})
        prepared = read_json(BUILD / "verification" / p.name, {})
        expected = [m["lemme"] for m in prepared.get("mots", [])]
        received = [m.get("lemme") for m in d.get("mots", [])]
        if expected and expected != received:
            missing = set(expected) - set(received)
            problems.append(f"{p.name} : liste différente de l'entrée (manquants : {sorted(missing)[:5]})")
        for e in d.get("mots", []):
            if e.get("lemme") in meanings and not is_correction:
                problems.append(f"doublon {e['lemme']} ({p.name})")
            problems += check(e, p.stem)
            meanings[e["lemme"]] = e
        for r in d.get("racines", []):
            if not (r.get("sens") or "").strip():
                problems.append(f"{p.stem} · racine {r.get('racine')} : sens vide")
            root_results[r["racine"]] = r
    # harmonization rule (validated): no « déjà connu en français » on proper names
    for e in meanings.values():
        if e.get("categorie") == "nom propre":
            e["deja_connu_fr"] = None
    explanation = (
        "Sens vérifiés (méthode : pipeline/verification_guidelines.md). "
        "Produit par pipeline/verification.py à partir de data/meanings/."
    )
    write_json(
        DATA / "verified_meanings.json", {"_explication": explanation, "mots": meanings, "racines": root_results}
    )
    print(f"{len(meanings)} mots, {len(root_results)} racines")
    print(f"{len(problems)} anomalie(s)" + (" :" if problems else ""))
    for x in problems:
        print("  -", x)


if __name__ == "__main__":
    if sys.argv[1] == "prepare":
        prepare(int(sys.argv[2]), int(sys.argv[3]))
    elif sys.argv[1] == "prepare_rest":
        prepare_rest(int(sys.argv[2]), int(sys.argv[3]), int(sys.argv[4]))
    elif sys.argv[1] == "merge":
        merge()
    else:
        sys.exit(f"Commande inconnue : {sys.argv[1]} (prepare, prepare_rest ou merge)")
