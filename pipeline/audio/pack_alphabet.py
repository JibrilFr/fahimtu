"""Pack « Alphabet » : les 84 sons (28 lettres × fatha / kasra / damma).

Usage : python pipeline/audio/pack_alphabet.py [--force] [--par-son]

Source : dataset Hugging Face « Reinjin/Pelafalan_Huruf_Hijaiyah » (licence AFL-3.0),
enregistré par des élèves du Pondok Tahfidz Yanbu'ul Qur'an (Kudus, Indonésie).
Le fichier dataset.zip (~240 Mo) va dans sources/audio/alphabet/ (empreinte SHA-256 vérifiée),
puis il est décompressé dans sources/audio/alphabet/dataset/ : 84 dossiers, ~106 prises chacun,
WAV mono 16 kHz, nommées « {élève}_{étiquette}[_n].wav ».

Présélection automatique (à valider à l'oreille) :
- chaque prise est mesurée en trames de 10 ms : bruit de fond (10e centile), partie sonore,
  durée sonore, rapport signal / bruit, écrêtage, plusieurs sons séparés, son coupé au bord ;
- score = rapport signal / bruit (plafonné à 45 dB) moins des pénalités (durée hors
  0,25–1,2 s, écrêtage, plusieurs sons, son coupé, trop faible, durée loin de la durée
  habituelle de ce son) ;
- par défaut, on garde **la même voix pour les 84 sons** quand c'est possible : l'élève dont
  les meilleures prises sont les meilleures en moyenne et valides pour le plus de sons. Pour un
  son où sa prise n'est pas valide, on prend la meilleure prise toutes voix confondues.
  --par-son prend simplement la meilleure prise de chaque son.
Sortie : silences rognés (50 ms gardées avant, 80 ms après), loudnorm -18 LUFS, fondu 10 ms,
MP3 mono 64 kb/s, nommés alphabet/{index:02d}_{voyelle}.mp3 (voyelle a / i / ou).

Sorties : build/audio/packs/alphabet/ + manifest.json, build/audio/packs/pack-alphabet-v1.zip,
build/audio/alphabet_selection.csv.
"""
import array
import csv
import hashlib
import json
import math
import re
import sys
import wave
import zipfile
from collections import defaultdict
from statistics import median

from commun_audio import BUILD_AUDIO, SOURCES_AUDIO, curl, ecrire_pack, normaliser_encoder

FORCE = "--force" in sys.argv
PAR_SON = "--par-son" in sys.argv
VERSION = "1"
URL_ZIP = "https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah/resolve/main/dataset.zip"
SHA256_ZIP = "1d04802682ac6c0b1e36373de6254e506ec69998ebbe31e538d2b7743c218585"
ZIP = SOURCES_AUDIO / "alphabet" / "dataset.zip"
DOSSIER = SOURCES_AUDIO / "alphabet" / "dataset"
PACK = BUILD_AUDIO / "packs" / "alphabet"
TRAME = 0.010

# Étiquette du dataset (translittération indonésienne) -> (rang dans l'ordre traditionnel, lettre, nom)
LETTRES = {
    "alif": (1, "ا", "alif"),       # avec voyelle, c'est en fait la hamza : أَ إِ أُ
    "ba": (2, "ب", "bâ'"),
    "ta": (3, "ت", "tâ'"),
    "tsa": (4, "ث", "thâ'"),        # « ts » = th anglais de « think »
    "jim": (5, "ج", "jîm"),
    "hah": (6, "ح", "hâ' (ḥ)"),     # h minuscule = ح (le h profond) ; voir « Ha » plus bas
    "kha": (7, "خ", "khâ'"),
    "dal": (8, "د", "dâl"),
    "dzal": (9, "ذ", "dhâl"),       # « dz » = th anglais de « this »
    "ra": (10, "ر", "râ'"),
    "zay": (11, "ز", "zây"),
    "sin": (12, "س", "sîn"),
    "shin": (13, "ش", "shîn"),
    "sad": (14, "ص", "sâd"),
    "dad": (15, "ض", "dâd"),
    "tah": (16, "ط", "tâ' (ṭ)"),
    "zah": (17, "ظ", "zâ' (ẓ)"),
    "ain": (18, "ع", "'ayn"),
    "ghaiin": (19, "غ", "ghayn"),
    "fa": (20, "ف", "fâ'"),
    "qaf": (21, "ق", "qâf"),
    "kaf": (22, "ك", "kâf"),
    "lam": (23, "ل", "lâm"),
    "mim": (24, "م", "mîm"),
    "nun": (25, "ن", "nûn"),
    "Ha": (26, "ه", "hâ' (h)"),     # H majuscule = ه (le h léger) ; confirmé par l'ordre des dossiers (76-78)
    "waw": (27, "و", "wâw"),
    "ya": (28, "ي", "yâ'"),
}
VOYELLES = {"fathah": ("a", "َ"), "kasroh": ("i", "ِ"), "dommah": ("ou", "ُ")}


def preparer():
    if not ZIP.exists():
        print("Télécharge dataset.zip (~240 Mo)…")
        curl(URL_ZIP, ZIP)
    h = hashlib.sha256()
    with open(ZIP, "rb") as f:
        for bloc in iter(lambda: f.read(1 << 20), b""):
            h.update(bloc)
    if h.hexdigest() != SHA256_ZIP:
        print("Attention : l'empreinte de dataset.zip a changé (nouvelle version du dataset ?)")
    if not DOSSIER.exists() or FORCE:
        with zipfile.ZipFile(ZIP) as z:
            for nom in z.namelist():   # extraction prudente : pas de chemins absolus ni de « .. »
                if nom.startswith("/") or ".." in nom.split("/"):
                    raise ValueError(f"Chemin suspect dans le zip : {nom}")
            z.extractall(DOSSIER)


def sons():
    """Liste des 84 dossiers : (dossier, lettre_cle, voyelle_cle)."""
    liste = []
    for d in sorted(DOSSIER.iterdir()):
        m = re.fullmatch(r"(\d+)\. (\w+?)_(fathah|kasroh|dommah)", d.name)
        if not m:
            continue
        cle = m.group(2)
        if cle not in LETTRES:
            raise ValueError(f"Étiquette inconnue : {d.name}")
        liste.append((d, cle, m.group(3)))
    assert len(liste) == 84, len(liste)
    return liste


def analyser(path):
    """Mesures d'une prise (WAV 16 bits mono)."""
    with wave.open(str(path)) as w:
        sr, n, ch, larg = w.getframerate(), w.getnframes(), w.getnchannels(), w.getsampwidth()
        brut = w.readframes(n)
    if larg != 2:
        return None
    a = array.array("h")
    a.frombytes(brut)
    if ch == 2:
        a = a[::2]
    t = int(sr * TRAME)
    db = []
    for i in range(0, len(a) - t + 1, t):
        bloc = a[i:i + t]
        rms = math.sqrt(sum(x * x for x in bloc) / t) / 32768
        db.append(20 * math.log10(rms) if rms > 1e-7 else -140.0)
    if len(db) < 10:
        return None
    bruit = sorted(db)[len(db) // 10]
    haut = max(db)
    seuil = max(bruit + 10, haut - 35)
    sonores = [i for i, x in enumerate(db) if x > seuil]
    # Regroupe les trames sonores en sons (écart < 150 ms)
    groupes = []
    for i in sonores:
        if groupes and i - groupes[-1][1] <= 15:
            groupes[-1][1] = i
        else:
            groupes.append([i, i])
    # Les petits groupes très faibles (bruits) ne comptent pas comme un son
    forts = [g for g in groupes if g[1] - g[0] >= 4 and max(db[g[0]:g[1] + 1]) > haut - 20]
    if not forts:
        forts = groupes
    debut, fin = forts[0][0], forts[-1][1] + 1
    crete = max(abs(min(a)), abs(max(a))) / 32768
    voix = [db[i] for i in range(debut, fin)]
    return {
        "duree_fichier": len(a) / sr,
        "debut": debut * TRAME, "fin": fin * TRAME, "duree": (fin - debut) * TRAME,
        "bruit_db": round(bruit, 1),
        "snr_db": round(10 * math.log10(sum(10 ** (x / 10) for x in voix) / len(voix)) - bruit, 1),
        "crete_db": round(20 * math.log10(crete), 1) if crete > 0 else -140.0,
        "ecretage": sum(1 for x in a if x >= 32700 or x <= -32700),
        "plusieurs_sons": len(forts) > 1,
        "coupe_bord": debut <= 1 or fin >= len(db) - 1,
    }


def noter(m, duree_typique):
    penalites = []
    if not 0.25 <= m["duree"] <= 1.2:
        penalites.append(("durée hors 0,25–1,2 s", 25))
    if m["ecretage"] > 2:
        penalites.append(("écrêté", 20))
    if m["plusieurs_sons"]:
        penalites.append(("plusieurs sons", 15))
    if m["coupe_bord"]:
        penalites.append(("coupé au bord", 10))
    if m["crete_db"] < -30:
        penalites.append(("trop faible", 10))
    ecart = abs(math.log(max(m["duree"], 0.05) / duree_typique))
    score = min(m["snr_db"], 45) - sum(p for _, p in penalites) - 8 * ecart
    return round(score, 1), [n for n, _ in penalites]


def main():
    preparer()
    cache_path = BUILD_AUDIO / "alphabet_mesures.json"
    cache = json.loads(cache_path.read_text(encoding="utf-8")) if cache_path.exists() and not FORCE else {}
    prises = {}   # (lettre, voyelle) -> liste de prises
    for d, cle, voy in sons():
        etiquette = d.name.split(". ", 1)[1]
        liste = []
        for f in sorted(d.glob("*.wav")):
            rel = f.relative_to(DOSSIER).as_posix()
            if rel not in cache:
                cache[rel] = analyser(f)
            m = cache[rel]
            if m is None:
                continue
            eleve = re.sub(rf"_{re.escape(etiquette)}(_\d+)?$", "", f.stem).strip()
            liste.append({"fichier": rel, "eleve": eleve, **m})
        typique = median(p["duree"] for p in liste)
        for p in liste:
            p["score"], p["defauts"] = noter(p, typique)
        liste.sort(key=lambda p: -p["score"])
        prises[(cle, voy)] = liste
        print(f"  {d.name} : {len(liste)} prises, meilleure {liste[0]['score']}")
    BUILD_AUDIO.mkdir(parents=True, exist_ok=True)
    cache_path.write_text(json.dumps(cache), encoding="utf-8")

    # Choix de la voix commune
    meilleures = defaultdict(dict)   # élève -> son -> meilleure prise de cet élève
    for son, liste in prises.items():
        for p in liste:
            if son not in meilleures[p["eleve"]]:   # la liste est triée : la première est la meilleure
                meilleures[p["eleve"]][son] = p
    def valide(p):
        return p is not None and not p["defauts"] and p["score"] >= 15
    classement = sorted(meilleures, key=lambda e: (
        -sum(valide(meilleures[e].get(s)) for s in prises),
        -sum(meilleures[e].get(s, {"score": 0})["score"] for s in prises) / len(prises)))
    voix = None if PAR_SON else classement[0]
    if voix:
        nb_valides = sum(valide(meilleures[voix].get(s)) for s in prises)
        print(f"Voix commune : {voix} ({nb_valides}/84 sons valides)")
        print("Suivantes :", ", ".join(f"{e} ({sum(valide(meilleures[e].get(s)) for s in prises)})"
                                       for e in classement[1:6]))

    lignes = []
    choisis = {}
    for (cle, voy), liste in sorted(prises.items(), key=lambda x: (LETTRES[x[0][0]][0], list(VOYELLES).index(x[0][1]))):
        p = meilleures[voix].get((cle, voy)) if voix else None
        origine = "voix commune"
        if not valide(p):
            p, origine = liste[0], "meilleure prise (toutes voix)"
        autres = [x for x in liste if x is not p][:2]
        rang, lettre, nom = LETTRES[cle]
        v, signe = VOYELLES[voy]
        sortie = f"alphabet/{rang:02d}_{v}.mp3"
        choisis[sortie] = p
        lignes.append([f"{rang:02d}_{v}", lettre + signe, nom, v, sortie, p["fichier"], p["score"],
                       round(p["duree"], 2), p["snr_db"], " ; ".join(p["defauts"]), origine,
                       *(x for a in autres for x in (a["fichier"], a["score"])),
                       liste[0]["fichier"], liste[0]["score"]])

    with open(BUILD_AUDIO / "alphabet_selection.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["son", "syllabe", "lettre", "voyelle", "fichier_pack", "prise_choisie", "score",
                    "duree_s", "snr_db", "defauts", "origine", "suivante_1", "score_1", "suivante_2",
                    "score_2", "meilleure_toutes_voix", "score_meilleure"])
        w.writerows(lignes)

    notes_path = BUILD_AUDIO / "alphabet_encodes.json"   # fichier du pack -> prise encodée
    notes = json.loads(notes_path.read_text(encoding="utf-8")) if notes_path.exists() and not FORCE else {}
    for sortie, p in choisis.items():
        dest = PACK.parent / sortie
        if dest.exists() and notes.get(sortie) == p["fichier"]:
            continue
        t0 = max(0.0, p["debut"] - 0.05)
        t1 = min(p["duree_fichier"], p["fin"] + 0.08)
        normaliser_encoder(DOSSIER / p["fichier"], f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS",
                           dest, t1 - t0, fondu=0.010)
        notes[sortie] = p["fichier"]
    notes_path.write_text(json.dumps(notes, ensure_ascii=False, indent=1), encoding="utf-8")
    manifeste = ecrire_pack(PACK, "alphabet", VERSION, BUILD_AUDIO / "packs" / "pack-alphabet-v1.zip", {
        "source": "Hugging Face Reinjin/Pelafalan_Huruf_Hijaiyah (AFL-3.0)",
        "voix": voix or "meilleure prise par son",
        "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS",
        "nommage": "{rang de la lettre dans l'ordre traditionnel, 01 = alif … 28 = yâ'}_{a|i|ou}.mp3"})
    print(f"Pack alphabet : {manifeste['nombre']} fichiers, {manifeste['taille_totale'] / 1e6:.2f} Mo")


if __name__ == "__main__":
    main()
