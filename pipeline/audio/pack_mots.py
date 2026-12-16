"""Pack « Mots » : un court extrait récité (Mishary Alafasy) pour chacun des 1 956 premiers mots.

Usage : python pipeline/audio/pack_mots.py [--force]

Prérequis : build/fahimtu.sqlite (pipeline/construire.py) et build/audio/minutage_alafasy.json
(pipeline/audio/minutage.py).

Méthode :
1. Pour chaque mot de base (lemme) avec un palier, on liste ses occurrences où il est le
   « mot » principal (morceau de rôle « mot ») et a un minutage à lui seul.
2. On classe les occurrences :
   - niveau 0 : le mot est seul (aucun préfixe ni suffixe collé) ;
   - niveau 1 : seulement l'article ال collé ;
   - niveau 2 : d'autres morceaux collés (و, ب, pronoms…) : extrait marqué douteux.
   Puis : fin de verset d'abord (le récitateur s'arrête), puis durée la plus proche de la
   durée typique du mot (on évite les extraits trop courts ou très étirés).
3. Pour les mots sans occurrence en fin de verset, on écoute (mesure d'énergie) les 3
   meilleures occurrences et on garde celle suivie d'une vraie pause, s'il y en a une.
4. Découpe dans le fichier EveryAyah du verset : bornes intérieures recalées sur le creux
   d'énergie le plus proche (±50 ms), silences rognés, marge de 60 ms là où il y a une pause,
   25 ms sinon (les segments sont jointifs : 60 ms mordraient sur le mot voisin), fondu 15 ms,
   loudnorm en deux passes (-18 LUFS), mono, MP3 64 kb/s.
Les pronoms collés (ـهُ, ـكُمْ…) n'existent jamais seuls : ils sont ignorés.

Sorties : build/audio/packs/mots/{lemme_id}.mp3 + manifest.json, build/audio/packs/pack-mots-v1.zip,
build/audio/mots_selection.csv, build/audio/mots_douteux.csv, build/audio/mots_ignores.csv.
"""
import array
import csv
import json
import math
import sqlite3
import subprocess
import sys
from collections import defaultdict
from statistics import median

from commun_audio import BASE, BUILD_AUDIO, SOURCES_AUDIO, curl, ecrire_pack, normaliser_encoder

FORCE = "--force" in sys.argv
LIMITE = int(sys.argv[sys.argv.index("--limite") + 1]) if "--limite" in sys.argv else None  # pour tester
VERSION = "1"
URL_VERSET = "https://everyayah.com/data/Alafasy_128kbps/{s:03d}{v:03d}.mp3"
DOSSIER_VERSETS = SOURCES_AUDIO / "alafasy" / "versets"
PACK = BUILD_AUDIO / "packs" / "mots"
SR = 16000          # fréquence d'analyse (mesures d'énergie seulement)
TRAME = 0.010       # trames d'analyse de 10 ms
MARGE_BORD = 0.060
MARGE_INTERIEURE = 0.025
RECALAGE = 0.050
FONDU = 0.015
COURT_MS = 250
LONG_MS = 3000
NB_ECOUTES = 3
PROLONGATION_MAX = 1.5


def verset_audio(s, v):
    dest = DOSSIER_VERSETS / f"{s:03d}{v:03d}.mp3"
    if not dest.exists():
        print(f"  télécharge {dest.name}")
        curl(URL_VERSET.format(s=s, v=v), dest)
    return dest


_cache_energie = {}


def energie(s, v):
    """Énergie (RMS, dB) du verset par trames de 10 ms, calculée une fois par verset."""
    if (s, v) not in _cache_energie:
        src = verset_audio(s, v)
        pcm = subprocess.run(["ffmpeg", "-v", "error", "-nostdin", "-i", str(src), "-ac", "1",
                              "-ar", str(SR), "-f", "s16le", "-"], capture_output=True, check=True).stdout
        a = array.array("h")
        a.frombytes(pcm[: len(pcm) // 2 * 2])
        n = int(SR * TRAME)
        db = []
        for i in range(0, len(a) - n + 1, n):
            bloc = a[i:i + n]
            rms = math.sqrt(sum(x * x for x in bloc) / n) / 32768
            db.append(20 * math.log10(rms) if rms > 1e-6 else -120.0)
        _cache_energie[(s, v)] = db
        if len(_cache_energie) > 64:
            _cache_energie.pop(next(iter(_cache_energie)))
    return _cache_energie[(s, v)]


def moyenne_db(db, t0, t1):
    i0, i1 = max(0, int(t0 / TRAME)), min(len(db), max(int(t1 / TRAME), int(t0 / TRAME) + 1))
    if i1 <= i0:
        return -120.0
    lin = [10 ** (x / 20) for x in db[i0:i1]]
    m = math.sqrt(sum(x * x for x in lin) / len(lin))
    return 20 * math.log10(m) if m > 1e-6 else -120.0


def creux(db, t, rayon=RECALAGE):
    """Instant de plus faible énergie autour de t (±rayon)."""
    i0, i1 = max(0, int((t - rayon) / TRAME)), min(len(db), int((t + rayon) / TRAME) + 1)
    if i1 <= i0:
        return t
    i = min(range(i0, i1), key=lambda k: (db[k], abs(k * TRAME - t)))
    return i * TRAME + TRAME / 2


def mesurer(c):
    """Mesures acoustiques d'une occurrence : bornes recalées, pauses avant / après, silences rognés.

    Dans ce minutage, un silence de respiration est compté dans le segment du mot qui le
    précède : une pause après le mot se voit donc comme une fin de segment silencieuse."""
    db = energie(c["s"], c["v"])
    d, f = c["debut"] / 1000, c["fin"] / 1000
    if not c["premier"]:
        d = creux(db, d)
    if not c["dernier"]:
        f = creux(db, f)
    f = min(f, len(db) * TRAME)
    niveau = moyenne_db(db, d, f)
    fin_minutage = f
    if c["dernier"]:
        # Dans ~8 % des versets, le minutage arrête le dernier mot trop tôt (voyelle finale
        # étirée) : on prolonge jusqu'à 1,5 s au plus, puis on rogne le silence. Si le son
        # continue au-delà, on garde la fin du minutage (cas signalé comme douteux).
        f_max = min(len(db) * TRAME, f + PROLONGATION_MAX)
        if f_max < len(db) * TRAME and moyenne_db(db, f_max - 0.1, f_max) > niveau - 30:
            c["fin_incertaine"] = True
        else:
            f = f_max
    pause_avant = c["premier"] or moyenne_db(db, d - 0.08, d) < niveau - 15
    pause_apres = c["dernier"] or moyenne_db(db, f - 0.08, f) < niveau - 15
    # Rogne les silences au début et à la fin du segment (seuil : 30 dB sous le niveau du mot)
    i0, i1 = int(d / TRAME), max(int(d / TRAME) + 1, int(f / TRAME))
    sonores = [i for i in range(i0, min(i1, len(db))) if db[i] > niveau - 30]
    if sonores:
        d2, f2 = sonores[0] * TRAME, (sonores[-1] + 1) * TRAME
        if d2 - d > 0.03:
            d, pause_avant = d2, pause_avant or d2 - d > 0.08
        if f - f2 > 0.03:
            f, pause_apres = f2, pause_apres or f - f2 > 0.08
    c.update(t0=d, t1=f, niveau_db=round(niveau, 1), prolonge_ms=max(0, round((f - fin_minutage) * 1000)),
             chute_fin_db=round(niveau - moyenne_db(db, f - 0.04, f), 1),
             chute_debut_db=round(niveau - moyenne_db(db, d, d + 0.04), 1),
             pause_avant=pause_avant, pause_apres=pause_apres,
             duree_fichier=len(db) * TRAME)
    return c


def candidats():
    con = sqlite3.connect(BASE)
    lemmes = {i: (a, cat, sens) for i, a, cat, sens in con.execute(
        "SELECT id, arabe, categorie, sens FROM lemme WHERE palier IS NOT NULL ORDER BY id")}
    m = json.loads((BUILD_AUDIO / "minutage_alafasy.json").read_text(encoding="utf-8"))
    nb_mots = {(s, v): n for s, v, n in con.execute(
        "SELECT sourate, verset, max(position) FROM mot GROUP BY sourate, verset")}
    par_lemme = defaultdict(list)
    for s, v, p, forme, morceaux in con.execute(
            "SELECT sourate, verset, position, forme, morceaux FROM mot"):
        pieces = json.loads(morceaux)
        principaux = [x for x in pieces if x[1] == "mot"]
        for piece in principaux:
            lid = piece[3]
            if lid not in lemmes:
                continue
            autres = [x for x in pieces if x is not piece]
            if not autres:
                niveau = 0
            elif all(x[1] == "prefixe" and (x[2] or "").startswith("ال|") for x in autres):
                niveau = 1
            else:
                niveau = 2
            _, _, segs = m["sourates"][str(s)]["versets"][v - 1]
            seg = next((x for x in segs if x[0] == p and len(x) == 3), None)
            if seg is None:
                continue
            par_lemme[lid].append({"lemme": lid, "s": s, "v": v, "p": p, "forme": forme,
                                   "niveau": niveau, "debut": seg[1], "fin": seg[2],
                                   "duree": seg[2] - seg[1],
                                   "premier": seg is segs[0], "dernier": seg is segs[-1] and p == nb_mots[(s, v)]})
    return lemmes, par_lemme


def choisir(lid, arabe, occ):
    """Renvoie l'occurrence retenue, ou None si le mot n'a pas d'extrait propre."""
    if arabe.startswith("ـ"):     # pronom collé : jamais prononcé seul
        return None
    if not occ:
        return None
    meilleur_niveau = min(o["niveau"] for o in occ)
    occ = [o for o in occ if o["niveau"] == meilleur_niveau]
    typique = median(o["duree"] for o in occ)

    def cle(o):
        hors = not (COURT_MS + 50 <= o["duree"] <= 2500)
        # à durée presque égale (tranches de 100 ms), un verset déjà téléchargé évite un téléchargement
        deja = (DOSSIER_VERSETS / f"{o['s']:03d}{o['v']:03d}.mp3").exists()
        return (not o["dernier"], hors, round(abs(o["duree"] - typique) / 100), not deja, o["s"], o["v"])

    occ.sort(key=cle)
    if occ[0]["dernier"]:
        return mesurer(occ[0])
    # Pas de fin de verset : on écoute les meilleures et on préfère une vraie pause après le mot
    mesurees = [mesurer(o) for o in occ[:NB_ECOUTES]]
    mesurees.sort(key=lambda o: (not o["pause_apres"], not o["pause_avant"],
                                 -o["chute_fin_db"] - o["chute_debut_db"]))
    return mesurees[0]


def encoder(c, dest):
    marge_g = MARGE_BORD if c["pause_avant"] else MARGE_INTERIEURE
    marge_d = MARGE_BORD if c["pause_apres"] else MARGE_INTERIEURE
    t0 = max(0.0, c["t0"] - marge_g)
    t1 = min(c["duree_fichier"], c["t1"] + marge_d)
    src = verset_audio(c["s"], c["v"])
    d = t1 - t0
    normaliser_encoder(src, f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS", dest, d, fondu=FONDU)
    return round(d * 1000)


def main():
    lemmes, par_lemme = candidats()
    selection_path = BUILD_AUDIO / "mots_selection.json"
    ancienne = {}
    if selection_path.exists() and not FORCE:
        ancienne = {int(k): v for k, v in json.loads(selection_path.read_text(encoding="utf-8")).items()}
    selection, ignores, douteux = {}, [], []
    if LIMITE:
        lemmes = dict(list(lemmes.items())[:LIMITE])
    for n, (lid, (arabe, cat, sens)) in enumerate(lemmes.items(), 1):
        dest = PACK / f"{lid}.mp3"
        if lid in ancienne and dest.exists():
            c = ancienne[lid]
        else:
            c = choisir(lid, arabe, par_lemme.get(lid, []))
            if c is None:
                raison = "pronom collé, jamais seul" if arabe.startswith("ـ") else "aucune occurrence minutée"
                ignores.append((lid, arabe, cat, raison))
                continue
            c["duree_extrait_ms"] = encoder(c, dest)
            if n % 50 == 0:
                print(f"{n}/{len(lemmes)}")
        selection[lid] = c
        raisons = []
        son_ms = round((c["t1"] - c["t0"]) * 1000)
        if son_ms < COURT_MS:
            raisons.append("très court")
        if son_ms > LONG_MS:
            raisons.append("très long (voyelle étirée)")
        if not c["pause_apres"]:
            raisons.append("pas en fin de verset, enchaîné au mot suivant")
        if c.get("fin_incertaine"):
            raisons.append("fin du mot incertaine (le son continue après le minutage)")
        if c["niveau"] == 2:
            raisons.append("morceaux collés")
        if c["chute_fin_db"] < 6 and not c["pause_apres"]:
            raisons.append("coupé en plein son")
        if raisons:
            # Priorité d'écoute : 1 = défaut probable, 2 = coupe en plein son, 3 = simplement enchaîné
            graves = ("très court", "très long", "fin du mot incertaine", "morceaux collés")
            priorite = 1 if any(r.startswith(graves) for r in raisons) else (2 if "coupé en plein son" in raisons else 3)
            douteux.append((priorite, lid, arabe, sens, f"{c['s']}:{c['v']}:{c['p']}", c["forme"], son_ms,
                            " ; ".join(raisons), URL_VERSET.format(s=c["s"], v=c["v"])))
    selection_path.write_text(json.dumps(selection, ensure_ascii=False), encoding="utf-8")
    # Les extraits de mots qui ne sont plus retenus sont retirés du pack
    for p in PACK.glob("*.mp3"):
        if int(p.stem) not in selection:
            p.unlink()

    with open(BUILD_AUDIO / "mots_selection.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["lemme_id", "arabe", "occurrence", "forme", "niveau", "fin_de_verset",
                    "pause_apres", "duree_segment_ms", "duree_extrait_ms", "fichier"])
        for lid, c in selection.items():
            w.writerow([lid, lemmes[lid][0], f"{c['s']}:{c['v']}:{c['p']}", c["forme"], c["niveau"],
                        int(c["dernier"]), int(c["pause_apres"]), c["duree"], c["duree_extrait_ms"],
                        f"mots/{lid}.mp3"])
    with open(BUILD_AUDIO / "mots_douteux.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["priorite", "lemme_id", "arabe", "sens", "occurrence", "forme", "duree_son_ms", "raisons",
                    "verset_complet", "fichier"])
        w.writerows(sorted((*d, f"mots/{d[1]}.mp3") for d in douteux))
    with open(BUILD_AUDIO / "mots_ignores.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["lemme_id", "arabe", "categorie", "raison"])
        w.writerows(ignores)

    manifeste = ecrire_pack(PACK, "mots", VERSION, BUILD_AUDIO / "packs" / "pack-mots-v1.zip", {
        "recitateur": "Mishary Rashid Alafasy",
        "source": "EveryAyah (Alafasy_128kbps), découpé avec le minutage de quran.com",
        "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS"})
    print(f"Extraits : {len(selection)} / {len(lemmes)} ; ignorés : {len(ignores)} ; douteux : {len(douteux)}")
    print(f"Pack : {manifeste['taille_totale'] / 1e6:.1f} Mo")
    niveaux = defaultdict(int)
    for c in selection.values():
        niveaux[(c["niveau"], c["dernier"], c["pause_apres"])] += 1
    print("(niveau, fin de verset, pause après) :", dict(sorted(niveaux.items())))


if __name__ == "__main__":
    main()
