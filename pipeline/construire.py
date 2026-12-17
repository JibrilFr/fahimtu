"""Construit la base de données de l'appli : build/fahimtu.sqlite

Usage : python pipeline/construire.py

Entrées : sources/ (téléchargées par telecharger.py) et donnees/ (notre travail).
Sorties : build/fahimtu.sqlite et build/rapport.json (chiffres de contrôle).
"""
import csv
import json
import re
import sqlite3
from datetime import datetime, timezone

from commun import (BUILD, DONNEES, QURANENC, SOURCES, charger_morphologie, charger_qul, charger_quranenc,
                    charger_tanzil, ecrire_json, lire_json, sans_voyelles)
import lexique
import notes
import phonetique
import racines as rac
import typographie

# Les textes français de la base (sens, notes, explications…) : apostrophe typographique ’ partout, comme dans les
# traductions (voir typographie.py). Jamais les phonétiques ni les noms translittérés des sourates.
fr = typographie.apostrophes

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

LICENCES = {
    "Tanzil": None,  # lu dans le fichier source (bloc obligatoire)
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


def bloc_tanzil():
    lignes = [l.rstrip("\n") for l in open(SOURCES / "tanzil" / "quran-uthmani.txt", encoding="utf-8")
              if l.startswith("#")]
    return "\n".join(lignes)


# ---------------------------------------------------------------- morceaux d'un mot
def charger_morceaux():
    d = lire_json(DONNEES / "morceaux.json", {})
    res = {}
    for typ in ("prefixes", "suffixes", "marques"):
        for e in d.get(typ, []):
            res[e["cle"]] = dict(e, type=typ[:-1])
    return res


def cle_morceau(g):
    tags = g.tags()
    if g.pref:
        return f"{g.lemme}|{tags[0]}" if tags else g.lemme
    if "PRON" in tags:
        pers = next((t for t in tags if t[:1] in "123"), "")
        return f"PRON|{pers}"
    for t in ("ADDR", "DIST", "EMPH", "ATT", "VOC"):
        if t in tags:
            return t
    return None


def marques_tronc(t):
    tags = t.tags()
    nu = sans_voyelles(t.forme)
    res = []
    if t.pos == "V":
        for a in ("PERF", "IMPF", "IMPV", "PASS"):
            if a in tags:
                res.append(a)
    elif t.pos == "N" and not any(x in tags for x in ("PRON", "DEM", "REL", "PN")):
        if "MP" in tags and (nu.endswith("ون") or nu.endswith("ين")):
            res.append("PLURIEL_M")
        elif "FP" in tags and nu.endswith("ات"):
            res.append("PLURIEL_F")
        elif any(x in tags for x in ("MP", "FP", "P")):
            res.append("PLURIEL_BRISE")
        elif any(x in tags for x in ("MD", "FD", "D")):
            res.append("DUEL")
        elif "F" in tags and nu.endswith("ة"):
            res.append("FEMININ")
        if "INDEF" in tags:
            res.append("INDEFINI")
    return res


def morceaux_du_mot(m, morceaux, id_de):
    """[[forme, rôle, clé, lemme_id], …] dans l'ordre du mot.
    Rôle : prefixe, mot, suffixe. Clé : le morceau expliqué (préfixe, suffixe) ou les
    marques de forme du mot principal (« PLURIEL_BRISE+INDEFINI »). lemme_id : pour
    le mot principal, et pour un second mot soudé (مِمَّا = مِن + مَا, يَوْمَئِذٍ)."""
    t = m.tronc
    res = []
    for g in m.segments:
        if g is t:
            res.append([g.forme, "mot", "+".join(marques_tronc(g)) or None, id_de.get(lexique.cle(m))])
        elif not g.pref and not g.suff and g.lemme:
            res.append([g.forme, "mot", "+".join(marques_tronc(g)) or None, id_de.get(lexique.cle_segment(g))])
        else:
            role = "prefixe" if g.pref or m.segments.index(g) < m.segments.index(t) else "suffixe"
            k = cle_morceau(g)
            res.append([g.forme, role, k if k in morceaux else None, None])
    return res


# ---------------------------------------------------------------- sourates
def charger_sourates():
    p = DONNEES / "sourates.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {int(r["numero"]): r for r in csv.DictReader(f, delimiter=";")}


def charger_erreurs():
    """donnees/erreurs_sources.csv : erreurs constatées dans les sources.
    Colonnes : source;sourate;verset;probleme;action;texte_corrige;source_correction.
    action = « remplacer » (texte corrigé, provenance indiquée) ou « retirer »."""
    p = DONNEES / "erreurs_sources.csv"
    if not p.exists():
        return {}
    with open(p, encoding="utf-8", newline="") as f:
        return {(r["source"], int(r["sourate"]), int(r["verset"])): r for r in csv.DictReader(f, delimiter=";")}


# ---------------------------------------------------------------- versets d'exemple
LONGUEUR_IDEALE = 90   # caractères de la traduction : lisible sur une carte
VOISINAGE = 50         # mots de rangs proches, donc souvent vus dans la même séance


def choisir_exemples(occ, longueur):
    """Un verset d'exemple par mot de base : {lemme_id: « sourate:verset:position »}.

    Le verset idéal a une traduction d'environ LONGUEUR_IDEALE caractères. Deux mots de rangs proches (vus dans
    la même séance) ne reçoivent pas le même verset s'ils en ont un autre, et un verset déjà pris coûte un peu,
    pour varier les exemples. Les mots qui ont le moins de versets choisissent en premier."""
    par_lemme = {}
    for lid, s, a, w in sorted(occ):
        par_lemme.setdefault(lid, []).append((s, a, w))
    pris = {}  # (sourate, verset) -> rangs des mots qui l'ont pris
    choix = {}
    for lid in sorted(par_lemme, key=lambda l: (len({(s, a) for s, a, _ in par_lemme[l]}), l)):
        def cout(o):
            s, a, w = o
            c = abs(longueur.get((s, a), 10**6) - LONGUEUR_IDEALE)
            rangs = pris.get((s, a))
            if rangs:
                ecart = min(abs(lid - r) for r in rangs)
                if ecart <= VOISINAGE:
                    c += 10**4 * (VOISINAGE + 1 - ecart)
                c += 15 * len(rangs)
            return (c, s, a, w)
        s, a, w = min(par_lemme[lid], key=cout)
        pris.setdefault((s, a), []).append(lid)
        choix[lid] = f"{s}:{a}:{w}"
    return choix


# ---------------------------------------------------------------- construction
def main():
    BUILD.mkdir(exist_ok=True)
    print("Lecture des sources…")
    mots = charger_morphologie()
    qfr, qen = charger_qul("french"), charger_qul("english")
    tanzil = charger_tanzil()
    classes = lexique.construire(mots, qfr, qen)
    verifies = lire_json(DONNEES / "sens_verifies.json", {"mots": {}, "racines": {}})
    morceaux = charger_morceaux()
    kaz = rac.Kazimirski()
    wik = rac.charger_wiktionnaire()
    sourates = charger_sourates()
    formes_de_base = {}
    if (DONNEES / "formes_de_base.csv").exists():
        with open(DONNEES / "formes_de_base.csv", encoding="utf-8", newline="") as f:
            formes_de_base = {r["lemme"]: r["arabe"] for r in csv.DictReader(f, delimiter=";")}

    chemin = BUILD / "fahimtu.sqlite"
    if chemin.exists():
        chemin.unlink()
    db = sqlite3.connect(chemin)
    db.executescript(SCHEMA)

    print("Métadonnées et licences…")
    maintenant = datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ")
    db.executemany("INSERT INTO meta VALUES (?, ?)", [
        ("nom_appli", "Fahimtu"), ("contact", "fahimtu.rule960@passmail.com"),
        ("version_donnees", "0.1.0"), ("date", maintenant),
        ("comptage", fr("mots entiers : un mot est compris si l'on connaît son mot de base")),
    ])
    lic = dict(LICENCES, Tanzil=bloc_tanzil())
    db.executemany("INSERT INTO licence VALUES (?, ?)", lic.items())

    print("Versets et traductions…")
    nb_versets = {}
    for (s, a), t in tanzil.items():
        nb_versets[s] = max(nb_versets.get(s, 0), a)
    db.executemany("INSERT INTO verset VALUES (?, ?, ?)", [(s, a, t) for (s, a), t in sorted(tanzil.items())])
    for n in range(1, 115):
        so = sourates.get(n, {})
        db.execute("INSERT INTO sourate VALUES (?, ?, ?, ?, ?)", (n, so.get("nom"), fr(so.get("sens")), nb_versets[n], so.get("nom_arabe")))
    erreurs = charger_erreurs()
    for cle, nom in QURANENC.items():
        tr = charger_quranenc(cle)
        lignes_tr = []
        for (s, a), v in sorted(tr.items()):
            err = erreurs.get((cle, s, a))
            if err and err.get("action") == "remplacer":
                # erreur de la source réparée avec le vrai texte du traducteur (provenance dans le CSV)
                lignes_tr.append((nom, s, a, typographie.nettoyer(err["texte_corrige"]), fr(v.get("footnotes")) or None))
            elif err:
                lignes_tr.append((nom, s, a, None, fr("Traduction indisponible : " + err["probleme"])))
            else:
                # Typographie harmonisée (espaces, guillemets), sans toucher aux mots : voir typographie.py.
                lignes_tr.append((nom, s, a, typographie.nettoyer(v["translation"]), fr(v.get("footnotes")) or None))
        db.executemany("INSERT INTO traduction VALUES (?, ?, ?, ?, ?)", lignes_tr)

    print("Racines…")
    racine_id = {}
    sens_racines = verifies.get("racines", {})
    for d in classes:
        r = d["racine"]
        if not r or r in racine_id:
            continue
        lettres = lexique.racine_lettres(r)
        v = sens_racines.get(lettres)
        w = wik.get(rac._cle_almanac(r))
        if v:
            sens, conf, verif, src = v["sens"], v.get("confiance"), 1, json.dumps(v.get("sources", []), ensure_ascii=False)
        elif w:
            sens, conf, verif, src = w["sens"], None, 0, json.dumps(["Wiktionnaire"], ensure_ascii=False)
        else:
            sens, conf, verif, src = None, None, 0, None
        tome, page = kaz.reference(r)
        cur = db.execute("INSERT INTO racine (racine, lettres, sens, confiance, verifie, sources, kazimirski, lien_kazimirski)"
                         " VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                         (r, lettres, fr(sens), conf, verif, src, f"tome {tome}, page {page}", kaz.lien(r)))
        racine_id[r] = cur.lastrowid

    print("Mots de base (lemmes)…")
    jargon = []  # remarques de travail repérées dans les textes affichés
    id_de = {}
    stats = {"lemmes": len(classes), "verifies": 0, "confiance": {}}
    for d in classes:
        lid = d["rang"]
        id_de[d["lemme"]] = lid
        v = verifies["mots"].get(d["lemme"])
        cat = (v or {}).get("categorie") or d["categorie"]
        verbe = cat == "verbe"
        # forme affichée : celle de la vérification si elle est donnée, sinon le lemme sans « |racine »
        arabe = ((v or {}).get("arabe") or (v or {}).get("forme_de_base") or formes_de_base.get(d["lemme"])
                 or d["lemme"].split("|")[0])
        # La note affichée dans la fiche : jamais de remarque de travail interne (voir pipeline/notes.py).
        note, retire = notes.separer((v or {}).get("note"))
        if retire:
            jargon.append(f"note de {d['lemme']} : « {retire} »")
        for champ, texte in [("sens", (v or {}).get("sens")), ("deja_connu_fr", (v or {}).get("deja_connu_fr"))] + \
                [("sens_contexte", sc.get("sens")) for sc in (v or {}).get("sens_contexte") or []]:
            if notes.interne(texte):
                jargon.append(f"{champ} de {d['lemme']} : « {texte} » (laissé tel quel, à corriger dans donnees/)")
        if v:
            stats["verifies"] += 1
            stats["confiance"][v.get("confiance")] = stats["confiance"].get(v.get("confiance"), 0) + 1
        db.execute("INSERT INTO lemme VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, NULL)", (
            lid, arabe, sans_voyelles(arabe).lstrip("ـ"), racine_id.get(d["racine"]), cat,
            d["occurrences"], round(d["couverture_cumulee"], 6), d["palier"],
            phonetique.transcrire(arabe, "fr", verbe), phonetique.transcrire(arabe, "acad", verbe),
            fr((v or {}).get("sens")), (v or {}).get("confiance"), (v or {}).get("methode"), 1 if v else 0,
            json.dumps((v or {}).get("sources", []), ensure_ascii=False) if v else None,
            (v or {}).get("theme"), fr((v or {}).get("deja_connu_fr")), fr(note),
            1 if d["lemme"].startswith("ـ") else 0,
        ))
        for i, sc in enumerate((v or {}).get("sens_contexte") or []):
            db.execute("INSERT INTO sens_contexte VALUES (?, ?, ?, ?, ?)",
                       (lid, i + 1, fr(sc.get("sens")), sc.get("part"), sc.get("exemple")))
        for (forme, desc), n in d["formes"].most_common(12):
            if n >= 2 or len(d["formes"]) <= 4:
                db.execute("INSERT INTO forme VALUES (?, ?, ?, ?)", (lid, forme, fr(desc), n))

    print("Mots du Coran (occurrences)…")
    lignes = []
    for (s, a, w), m in mots.items():
        lignes.append((s, a, w, m.forme, id_de[lexique.cle(m)], json.dumps(morceaux_du_mot(m, morceaux, id_de), ensure_ascii=False),
                       fr(qfr.get((s, a, w))), qen.get((s, a, w))))
    db.executemany("INSERT INTO mot VALUES (?, ?, ?, ?, ?, ?, ?, ?)", lignes)

    # Occurrences de chaque mot de base, y compris les pronoms collés (rangés dans les morceaux) :
    # c'est ce que l'appli lit pour « Dans le Coran » et pour le verset d'exemple.
    print("Occurrences et versets d'exemple…")
    occ = set()
    for s, a, w, _f, lid, js, _fr, _en in lignes:
        occ.add((lid, s, a, w))
        for morceau in json.loads(js):
            if morceau[3] is not None:
                occ.add((morceau[3], s, a, w))
    db.executemany("INSERT INTO occurrence VALUES (?, ?, ?, ?)", sorted(occ))
    # Verset d'exemple : une traduction de Hamidullah d'environ 90 caractères, lisible sur une carte
    # sans être un bout de phrase sorti de son contexte.
    longueur = {(s, a): len(t) for s, a, t in db.execute(
        "SELECT sourate, verset, texte FROM traduction WHERE source = 'Hamidullah'") if t}
    db.executemany("UPDATE lemme SET exemple = ? WHERE id = ?",
                   [(ex, lid) for lid, ex in choisir_exemples(occ, longueur).items()])

    # Minutage mot par mot de la récitation d'Alafasy (préparé par pipeline/audio/minutage.py) :
    # temps relatifs au fichier MP3 de chaque verset. Sert à allumer chaque mot pendant la récitation.
    fichiers_minutage = {n: BUILD / "audio" / f"minutage_{n}.json" for n in ("alafasy", "husary", "minshawi", "abdul_basit")}
    if any(f.exists() for f in fichiers_minutage.values()):
        print("Minutage des récitations…")
        db.execute("CREATE TABLE minutage_verset (recitateur TEXT, sourate INTEGER, verset INTEGER, debut INTEGER, fin INTEGER, mots TEXT,"
                   " PRIMARY KEY (recitateur, sourate, verset))")
        lignes_mn = []
        for nom, f in fichiers_minutage.items():
            if not f.exists():
                continue
            mn = json.loads(f.read_text(encoding="utf-8"))
            for so, d in mn["sourates"].items():
                for i, (debut, fin, mots_v) in enumerate(d["versets"]):
                    # mots : « position,début,fin;… » (compact, lu par l'appli)
                    compact = ";".join(f"{m[0]},{m[1]},{m[2]}" for m in mots_v)
                    lignes_mn.append((nom, int(so), i + 1, debut, fin, compact))
        db.executemany("INSERT INTO minutage_verset VALUES (?, ?, ?, ?, ?, ?)", lignes_mn)

    for k, e in morceaux.items():
        if notes.interne(e.get("nom")) or notes.interne(e.get("explication")):
            jargon.append(f"morceau {k} : « {e.get('explication')} » (laissé tel quel, à corriger dans donnees/morceaux.json)")
    for (lettres, sens_r) in db.execute("SELECT lettres, sens FROM racine"):
        if notes.interne(sens_r):
            jargon.append(f"sens de la racine {lettres} : « {sens_r} » (laissé tel quel, à corriger dans donnees/)")
    db.executemany("INSERT INTO morceau VALUES (?, ?, ?, ?, ?)",
                   [(k, e["type"], e.get("arabe"), fr(e["nom"]), fr(e["explication"])) for k, e in morceaux.items()])
    db.commit()

    # ------------------------------------------------------------ contrôles
    print("Contrôles…")
    q = lambda sql: db.execute(sql).fetchone()[0]
    rapport = {
        "date": maintenant,
        "mots_du_coran": q("SELECT COUNT(*) FROM mot"),
        "versets": q("SELECT COUNT(*) FROM verset"),
        "lemmes": stats["lemmes"],
        "paliers": lexique.palier_limites(classes),
        "lemmes_verifies": stats["verifies"],
        "confiance": stats["confiance"],
        "racines": q("SELECT COUNT(*) FROM racine"),
        "racines_avec_sens_verifie": q("SELECT COUNT(*) FROM racine WHERE verifie = 1"),
        "racines_avec_sens_wiktionnaire_seul": q("SELECT COUNT(*) FROM racine WHERE verifie = 0 AND sens IS NOT NULL"),
        "traductions": q("SELECT COUNT(*) FROM traduction"),
        "mots_sans_sens_fr_qul": q("SELECT COUNT(*) FROM mot WHERE sens_fr IS NULL"),
        "morceaux_reconnus": 0, "morceaux_inconnus": 0,
        "sourates_sans_nom": q("SELECT COUNT(*) FROM sourate WHERE nom IS NULL"),
        "taille_octets": 0,
    }
    inconnus = {}
    for (js,) in db.execute("SELECT morceaux FROM mot"):
        for forme, role, cle, _lid in json.loads(js):
            if role != "mot":
                if cle:
                    rapport["morceaux_reconnus"] += 1
                else:
                    rapport["morceaux_inconnus"] += 1
                    inconnus[forme] = inconnus.get(forme, 0) + 1
    rapport["morceaux_inconnus_detail"] = dict(sorted(inconnus.items(), key=lambda x: -x[1])[:20])
    rapport["jargon_interne_ecarte"] = len(jargon)
    db.execute("VACUUM")
    db.close()
    rapport["taille_octets"] = chemin.stat().st_size
    ecrire_json(BUILD / "rapport.json", rapport)
    print(json.dumps(rapport, ensure_ascii=False, indent=1))
    if jargon:
        # Les notes sont filtrées (seule l'astuce entre dans la base) ; le reste est à ranger dans
        # « note_interne » (python pipeline/notes.py separer) ou à corriger à la main.
        print(f"\nATTENTION : {len(jargon)} texte(s) contenaient des remarques de travail internes :")
        for x in jargon[:50]:
            print("  -", x)
        if len(jargon) > 50:
            print(f"  … et {len(jargon) - 50} autres")


if __name__ == "__main__":
    main()
