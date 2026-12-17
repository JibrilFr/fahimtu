"""Builds the app database: build/fahimtu.sqlite

Usage: python pipeline/build_database.py

Inputs: sources/ (downloaded by download.py) and data/ (our own work).
Outputs: build/fahimtu.sqlite and build/rapport.json (check figures).

The table and column names (in French) are read by the app: never rename them.
"""

import csv
import json
import sqlite3
from datetime import UTC, datetime

import lexicon
import notes
import phonetics
import roots
import typography
from common import (
    BUILD,
    DATA,
    QURANENC,
    SOURCES,
    load_morphology,
    load_qul,
    load_quranenc,
    load_tanzil,
    read_json,
    strip_vowels,
    write_json,
)

# The French texts of the database (meanings, notes, explanations…): typographic apostrophe ’ everywhere, as in the
# translations (see typography.py). Never the phonetics nor the transliterated surah names.
french_text = typography.apostrophes

SCHEMA = """
CREATE TABLE meta (cle TEXT PRIMARY KEY, valeur TEXT);
CREATE TABLE licence (source TEXT PRIMARY KEY, texte TEXT);
CREATE TABLE sourate (numero INTEGER PRIMARY KEY, nom TEXT, sens TEXT, nb_versets INTEGER, nom_arabe TEXT);
CREATE TABLE verset (sourate INTEGER, verset INTEGER, texte TEXT, PRIMARY KEY (sourate, verset));
CREATE TABLE traduction (source TEXT, sourate INTEGER, verset INTEGER, texte TEXT, notes TEXT,
                         PRIMARY KEY (source, sourate, verset));
CREATE TABLE racine (id INTEGER PRIMARY KEY, racine TEXT UNIQUE, lettres TEXT, sens TEXT, confiance TEXT,
                     verifie INTEGER, sources TEXT, kazimirski TEXT, lien_kazimirski TEXT);
CREATE TABLE lemme (id INTEGER PRIMARY KEY, arabe TEXT, arabe_nu TEXT, racine_id INTEGER, categorie TEXT,
                    occurrences INTEGER, couverture_cumulee REAL, palier INTEGER,
                    phonetique_fr TEXT, phonetique_acad TEXT,
                    sens TEXT, confiance TEXT, methode TEXT, verifie INTEGER, sources TEXT,
                    theme TEXT, deja_connu_fr TEXT, note TEXT, lecon_petits_mots INTEGER,
                    exemple TEXT);
CREATE TABLE sens_contexte (lemme_id INTEGER, ordre INTEGER, sens TEXT, part REAL, exemple TEXT);
CREATE TABLE forme (lemme_id INTEGER, forme TEXT, description TEXT, occurrences INTEGER);
CREATE TABLE mot (sourate INTEGER, verset INTEGER, position INTEGER, forme TEXT, lemme_id INTEGER,
                  morceaux TEXT, sens_fr TEXT, sens_en TEXT, PRIMARY KEY (sourate, verset, position));
CREATE TABLE morceau (cle TEXT PRIMARY KEY, type TEXT, arabe TEXT, nom TEXT, explication TEXT);
CREATE TABLE occurrence (lemme_id INTEGER, sourate INTEGER, verset INTEGER, position INTEGER);
CREATE INDEX mot_lemme ON mot (lemme_id);
CREATE INDEX occurrence_lemme ON occurrence (lemme_id);
CREATE INDEX lemme_racine ON lemme (racine_id);
CREATE INDEX lemme_nu ON lemme (arabe_nu);
"""

LICENSES = {
    "Tanzil": None,  # read from the source file (mandatory block)
    "Quranic Arabic Corpus": "Morphologie : Quranic Arabic Corpus (corpus.quran.com), licence GNU GPL. "
    "Version corrigée de mustafa0x/quran-morphology.",
    "QuranEnc": "Traductions françaises : QuranEnc (quranenc.com) — Hamidullah, Rachid Maach, Montada (Noor "
    "International), Al-Mukhtasar. Reproduites sans modification du texte, avec citation de la source ; "
    "seule la typographie est harmonisée (espaces avant la ponctuation, guillemets).",
    "QUL": "Mot à mot français et anglais : Quranic Universal Library (qul.tarteel.ai). Licence non confirmée "
    "par QUL à ce jour.",
    "Kazimirski": "Dictionnaire arabe-français de A. de Biberstein Kazimirski (1860), domaine public, "
    "numérisé par archive.org.",
    "Wiktionnaire": "Sens de certaines racines : Wiktionnaire français, licence CC BY-SA 4.0.",
}


def tanzil_license_block():
    with open(SOURCES / "tanzil" / "quran-uthmani.txt", encoding="utf-8") as f:
        return "\n".join(line.rstrip("\n") for line in f if line.startswith("#"))


# ---------------------------------------------------------------- parts of a word
def load_word_parts():
    d = read_json(DATA / "word_parts.json", {})
    res = {}
    for kind in ("prefixes", "suffixes", "marques"):
        for e in d.get(kind, []):
            res[e["cle"]] = dict(e, type=kind[:-1])
    return res


def part_key(g):
    tags = g.tags()
    if g.prefix:
        return f"{g.lemma}|{tags[0]}" if tags else g.lemma
    if "PRON" in tags:
        person = next((t for t in tags if t[:1] in "123"), "")
        return f"PRON|{person}"
    for t in ("ADDR", "DIST", "EMPH", "ATT", "VOC"):
        if t in tags:
            return t
    return None


def stem_marks(t):
    tags = t.tags()
    bare = strip_vowels(t.form)
    res = []
    if t.pos == "V":
        for a in ("PERF", "IMPF", "IMPV", "PASS"):
            if a in tags:
                res.append(a)
    elif t.pos == "N" and not any(x in tags for x in ("PRON", "DEM", "REL", "PN")):
        if "MP" in tags and (bare.endswith("ون") or bare.endswith("ين")):
            res.append("PLURIEL_M")
        elif "FP" in tags and bare.endswith("ات"):
            res.append("PLURIEL_F")
        elif any(x in tags for x in ("MP", "FP", "P")):
            res.append("PLURIEL_BRISE")
        elif any(x in tags for x in ("MD", "FD", "D")):
            res.append("DUEL")
        elif "F" in tags and bare.endswith("ة"):
            res.append("FEMININ")
        if "INDEF" in tags:
            res.append("INDEFINI")
    return res


def word_parts_of(m, parts, id_of):
    """[[form, role, key, lemma_id], …] in the order of the word (stored as JSON in the database).
    Role: "prefixe", "mot", "suffixe". Key: the explained part (prefix, suffix) or the
    form marks of the main word ("PLURIEL_BRISE+INDEFINI"). lemma_id: for
    the main word, and for a second fused word (مِمَّا = مِن + مَا, يَوْمَئِذٍ)."""
    t = m.stem
    res = []
    for g in m.segments:
        if g is t:
            res.append([g.form, "mot", "+".join(stem_marks(g)) or None, id_of.get(lexicon.key(m))])
        elif not g.prefix and not g.suffix and g.lemma:
            res.append([g.form, "mot", "+".join(stem_marks(g)) or None, id_of.get(lexicon.segment_key(g))])
        else:
            role = "prefixe" if g.prefix or m.segments.index(g) < m.segments.index(t) else "suffixe"
            k = part_key(g)
            res.append([g.form, role, k if k in parts else None, None])
    return res


# ---------------------------------------------------------------- surahs
def load_surahs():
    p = DATA / "surahs.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {int(r["numero"]): r for r in csv.DictReader(f, delimiter=";")}


def load_source_errors():
    """data/source_errors.csv: errors found in the sources.
    Columns: source;sourate;verset;probleme;action;texte_corrige;source_correction.
    action = "remplacer" (corrected text, origin given) or "retirer" (removed)."""
    p = DATA / "source_errors.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {(r["source"], int(r["sourate"]), int(r["verset"])): r for r in csv.DictReader(f, delimiter=";")}


# ---------------------------------------------------------------- example verses
IDEAL_LENGTH = 90  # characters of the translation: readable on a card
NEIGHBORHOOD = 50  # words of close ranks, often seen in the same session


def choose_examples(occ, length):
    """One example verse per base word: {lemma_id: "surah:verse:position"}.

    The ideal verse has a translation of about IDEAL_LENGTH characters. Two words of close ranks (seen in
    the same session) do not get the same verse if they have another one, and a verse already taken costs a bit,
    to vary the examples. The words with the fewest verses choose first."""
    by_lemma = {}
    for lid, s, a, w in sorted(occ):
        by_lemma.setdefault(lid, []).append((s, a, w))
    taken = {}  # (surah, verse) -> ranks of the words that took it
    choice = {}

    def cost(o, lid):
        s, a, w = o
        c = abs(length.get((s, a), 10**6) - IDEAL_LENGTH)
        ranks = taken.get((s, a))
        if ranks:
            gap = min(abs(lid - r) for r in ranks)
            if gap <= NEIGHBORHOOD:
                c += 10**4 * (NEIGHBORHOOD + 1 - gap)
            c += 15 * len(ranks)
        return (c, s, a, w)

    for lid in sorted(by_lemma, key=lambda item: (len({(s, a) for s, a, _ in by_lemma[item]}), item)):
        s, a, w = min(by_lemma[lid], key=lambda o: cost(o, lid))
        taken.setdefault((s, a), []).append(lid)
        choice[lid] = f"{s}:{a}:{w}"
    return choice


# ---------------------------------------------------------------- build
def main():
    BUILD.mkdir(exist_ok=True)
    print("Lecture des sources…")
    words = load_morphology()
    qfr, qen = load_qul("french"), load_qul("english")
    tanzil = load_tanzil()
    ranked = lexicon.build(words, qfr, qen)
    verified = read_json(DATA / "verified_meanings.json", {"mots": {}, "racines": {}})
    parts = load_word_parts()
    kaz = roots.Kazimirski()
    wik = roots.load_wiktionary()
    surahs = load_surahs()
    base_forms = {}
    if (DATA / "base_forms.csv").exists():
        with open(DATA / "base_forms.csv", encoding="utf-8", newline="") as f:
            base_forms = {r["lemme"]: r["arabe"] for r in csv.DictReader(f, delimiter=";")}

    path = BUILD / "fahimtu.sqlite"
    if path.exists():
        path.unlink()
    db = sqlite3.connect(path)
    db.executescript(SCHEMA)

    print("Métadonnées et licences…")
    now = datetime.now(UTC).strftime("%Y-%m-%dT%H:%M:%SZ")
    db.executemany(
        "INSERT INTO meta VALUES (?, ?)",
        [
            ("nom_appli", "Fahimtu"),
            ("contact", "fahimtu.rule960@passmail.com"),
            ("version_donnees", "0.1.0"),
            ("date", now),
            ("comptage", french_text("mots entiers : un mot est compris si l'on connaît son mot de base")),
        ],
    )
    licenses = dict(LICENSES, Tanzil=tanzil_license_block())
    db.executemany("INSERT INTO licence VALUES (?, ?)", licenses.items())

    print("Versets et traductions…")
    verse_counts = {}
    for s, a in tanzil:
        verse_counts[s] = max(verse_counts.get(s, 0), a)
    db.executemany("INSERT INTO verset VALUES (?, ?, ?)", [(s, a, t) for (s, a), t in sorted(tanzil.items())])
    for n in range(1, 115):
        surah = surahs.get(n, {})
        db.execute(
            "INSERT INTO sourate VALUES (?, ?, ?, ?, ?)",
            (n, surah.get("nom"), french_text(surah.get("sens")), verse_counts[n], surah.get("nom_arabe")),
        )
    errors = load_source_errors()
    for key, name in QURANENC.items():
        translation = load_quranenc(key)
        translation_rows = []
        for (s, a), v in sorted(translation.items()):
            err = errors.get((key, s, a))
            if err and err.get("action") == "remplacer":
                # source error fixed with the translator's real text (origin in the CSV)
                translation_rows.append(
                    (name, s, a, typography.clean(err["texte_corrige"]), french_text(v.get("footnotes")) or None)
                )
            elif err:
                translation_rows.append((name, s, a, None, french_text("Traduction indisponible : " + err["probleme"])))
            else:
                # Harmonized typography (spaces, quotes), without touching the words: see typography.py.
                translation_rows.append(
                    (name, s, a, typography.clean(v["translation"]), french_text(v.get("footnotes")) or None)
                )
        db.executemany("INSERT INTO traduction VALUES (?, ?, ?, ?, ?)", translation_rows)

    print("Racines…")
    root_id = {}
    root_meanings = verified.get("racines", {})
    for d in ranked:
        r = d["root"]
        if not r or r in root_id:
            continue
        letters = lexicon.root_letters(r)
        v = root_meanings.get(letters)
        w = wik.get(roots.almanac_key(r))
        if v:
            meaning, confidence, verified_flag, src = (
                v["sens"],
                v.get("confiance"),
                1,
                json.dumps(v.get("sources", []), ensure_ascii=False),
            )
        elif w:
            meaning, confidence, verified_flag, src = (
                w["meaning"],
                None,
                0,
                json.dumps(["Wiktionnaire"], ensure_ascii=False),
            )
        else:
            meaning, confidence, verified_flag, src = None, None, 0, None
        volume, page = kaz.reference(r)
        cur = db.execute(
            "INSERT INTO racine (racine, lettres, sens, confiance, verifie, sources, kazimirski, lien_kazimirski)"
            " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
            (
                r,
                letters,
                french_text(meaning),
                confidence,
                verified_flag,
                src,
                f"tome {volume}, page {page}",
                kaz.link(r),
            ),
        )
        root_id[r] = cur.lastrowid

    print("Mots de base (lemmes)…")
    internal_remarks = []  # working remarks found in the displayed texts
    id_of = {}
    stats = {"lemmes": len(ranked), "verifies": 0, "confiance": {}}
    for d in ranked:
        lid = d["rank"]
        id_of[d["lemma"]] = lid
        v = verified["mots"].get(d["lemma"])
        cat = (v or {}).get("categorie") or d["category"]
        is_verb = cat == "verbe"
        # displayed form: the reviewed one if given, otherwise the lemma without |root
        arabic = (
            (v or {}).get("arabe")
            or (v or {}).get("forme_de_base")
            or base_forms.get(d["lemma"])
            or d["lemma"].split("|")[0]
        )
        # The note shown on the word card: never an internal working remark (see pipeline/notes.py).
        note, removed = notes.split_note((v or {}).get("note"))
        if removed:
            internal_remarks.append(f"note de {d['lemma']} : « {removed} »")
        for field, text in [("sens", (v or {}).get("sens")), ("deja_connu_fr", (v or {}).get("deja_connu_fr"))] + [
            ("sens_contexte", sc.get("sens")) for sc in (v or {}).get("sens_contexte") or []
        ]:
            if notes.is_internal(text):
                internal_remarks.append(
                    f"{field} de {d['lemma']} : « {text} » (laissé tel quel, à corriger dans data/)"
                )
        if v:
            stats["verifies"] += 1
            stats["confiance"][v.get("confiance")] = stats["confiance"].get(v.get("confiance"), 0) + 1
        db.execute(
            "INSERT INTO lemme VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)",
            (
                lid,
                arabic,
                strip_vowels(arabic).lstrip("ـ"),
                root_id.get(d["root"]),
                cat,
                d["occurrences"],
                round(d["cumulative_coverage"], 6),
                d["tier"],
                phonetics.transcribe(arabic, "fr", is_verb),
                phonetics.transcribe(arabic, "acad", is_verb),
                french_text((v or {}).get("sens")),
                (v or {}).get("confiance"),
                (v or {}).get("methode"),
                1 if v else 0,
                json.dumps((v or {}).get("sources", []), ensure_ascii=False) if v else None,
                (v or {}).get("theme"),
                french_text((v or {}).get("deja_connu_fr")),
                french_text(note),
                1 if d["lemma"].startswith("ـ") else 0,
            ),
        )
        for i, sc in enumerate((v or {}).get("sens_contexte") or []):
            db.execute(
                "INSERT INTO sens_contexte VALUES (?, ?, ?, ?, ?)",
                (lid, i + 1, french_text(sc.get("sens")), sc.get("part"), sc.get("exemple")),
            )
        for (form, desc), n in d["forms"].most_common(12):
            if n >= 2 or len(d["forms"]) <= 4:
                db.execute("INSERT INTO forme VALUES (?, ?, ?, ?)", (lid, form, french_text(desc), n))

    print("Mots du Coran (occurrences)…")
    rows = []
    for (s, a, w), m in words.items():
        rows.append(
            (
                s,
                a,
                w,
                m.form,
                id_of[lexicon.key(m)],
                json.dumps(word_parts_of(m, parts, id_of), ensure_ascii=False),
                french_text(qfr.get((s, a, w))),
                qen.get((s, a, w)),
            )
        )
    db.executemany("INSERT INTO mot VALUES (?, ?, ?, ?, ?, ?, ?, ?)", rows)

    # Occurrences of each base word, including attached pronouns (stored in the parts):
    # this is what the app reads for « Dans le Coran » and for the example verse.
    print("Occurrences et versets d'exemple…")
    occ = set()
    for s, a, w, _form, lid, js, _french, _en in rows:
        occ.add((lid, s, a, w))
        for part in json.loads(js):
            if part[3] is not None:
                occ.add((part[3], s, a, w))
    db.executemany("INSERT INTO occurrence VALUES (?, ?, ?, ?)", sorted(occ))
    # Example verse: a Hamidullah translation of about 90 characters, readable on a card
    # without being a sentence fragment out of context.
    length = {
        (s, a): len(t)
        for s, a, t in db.execute("SELECT sourate, verset, texte FROM traduction WHERE source = 'Hamidullah'")
        if t
    }
    db.executemany(
        "UPDATE lemme SET exemple = ? WHERE id = ?", [(ex, lid) for lid, ex in choose_examples(occ, length).items()]
    )

    # Word-by-word timings of the recitations (prepared by pipeline/audio/timings.py and timings_others.py):
    # times relative to the MP3 file of each verse. Used to highlight each word during the recitation.
    timing_files = {n: BUILD / "audio" / f"minutage_{n}.json" for n in ("alafasy", "husary", "minshawi", "abdul_basit")}
    if any(f.exists() for f in timing_files.values()):
        print("Minutage des récitations…")
        db.execute(
            "CREATE TABLE minutage_verset (recitateur TEXT, sourate INTEGER, verset INTEGER, debut INTEGER,"
            " fin INTEGER, mots TEXT, PRIMARY KEY (recitateur, sourate, verset))"
        )
        timing_rows = []
        for name, f in timing_files.items():
            if not f.exists():
                continue
            timings = json.loads(f.read_text(encoding="utf-8"))
            for surah, d in timings["sourates"].items():
                for i, (start, end, verse_words) in enumerate(d["versets"]):
                    # words: "position,start,end;…" (compact, read by the app)
                    compact = ";".join(f"{m[0]},{m[1]},{m[2]}" for m in verse_words)
                    timing_rows.append((name, int(surah), i + 1, start, end, compact))
        db.executemany("INSERT INTO minutage_verset VALUES (?, ?, ?, ?, ?, ?)", timing_rows)

    for k, e in parts.items():
        if notes.is_internal(e.get("nom")) or notes.is_internal(e.get("explication")):
            internal_remarks.append(
                f"morceau {k} : « {e.get('explication')} » (laissé tel quel, à corriger dans data/word_parts.json)"
            )
    for letters, root_meaning in db.execute("SELECT lettres, sens FROM racine"):
        if notes.is_internal(root_meaning):
            internal_remarks.append(
                f"sens de la racine {letters} : « {root_meaning} » (laissé tel quel, à corriger dans data/)"
            )
    db.executemany(
        "INSERT INTO morceau VALUES (?, ?, ?, ?, ?)",
        [
            (k, e["type"], e.get("arabe"), french_text(e["nom"]), french_text(e["explication"]))
            for k, e in parts.items()
        ],
    )
    db.commit()

    # ------------------------------------------------------------ checks
    print("Contrôles…")

    def count(sql):
        return db.execute(sql).fetchone()[0]

    report = {
        "date": now,
        "mots_du_coran": count("SELECT COUNT(*) FROM mot"),
        "versets": count("SELECT COUNT(*) FROM verset"),
        "lemmes": stats["lemmes"],
        "paliers": lexicon.tier_limits(ranked),
        "lemmes_verifies": stats["verifies"],
        "confiance": stats["confiance"],
        "racines": count("SELECT COUNT(*) FROM racine"),
        "racines_avec_sens_verifie": count("SELECT COUNT(*) FROM racine WHERE verifie = 1"),
        "racines_avec_sens_wiktionnaire_seul": count(
            "SELECT COUNT(*) FROM racine WHERE verifie = 0 AND sens IS NOT NULL"
        ),
        "traductions": count("SELECT COUNT(*) FROM traduction"),
        "mots_sans_sens_fr_qul": count("SELECT COUNT(*) FROM mot WHERE sens_fr IS NULL"),
        "morceaux_reconnus": 0,
        "morceaux_inconnus": 0,
        "sourates_sans_nom": count("SELECT COUNT(*) FROM sourate WHERE nom IS NULL"),
        "taille_octets": 0,
    }
    unknown = {}
    for (js,) in db.execute("SELECT morceaux FROM mot"):
        for form, role, key, _lid in json.loads(js):
            if role != "mot":
                if key:
                    report["morceaux_reconnus"] += 1
                else:
                    report["morceaux_inconnus"] += 1
                    unknown[form] = unknown.get(form, 0) + 1
    report["morceaux_inconnus_detail"] = dict(sorted(unknown.items(), key=lambda x: -x[1])[:20])
    report["jargon_interne_ecarte"] = len(internal_remarks)
    db.execute("VACUUM")
    db.close()
    report["taille_octets"] = path.stat().st_size
    write_json(BUILD / "rapport.json", report)
    print(json.dumps(report, ensure_ascii=False, indent=1))
    if internal_remarks:
        # Notes are filtered (only the tip goes into the database); the rest should be moved to
        # "note_interne" (python pipeline/notes.py split) or fixed by hand.
        print(f"\nATTENTION : {len(internal_remarks)} texte(s) contenaient des remarques de travail internes :")
        for x in internal_remarks[:50]:
            print("  -", x)
        if len(internal_remarks) > 50:
            print(f"  … et {len(internal_remarks) - 50} autres")


if __name__ == "__main__":
    main()
