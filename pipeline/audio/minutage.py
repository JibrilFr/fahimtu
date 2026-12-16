"""Minutage mot par mot de la récitation de Mishary Alafasy.

Usage : python pipeline/audio/minutage.py [--controle]

Source : API publique de quran.com (v4), récitation n° 7 (Mishary Rashid al-Afasy, murattal).
Deux minutages existent, chacun relatif à SON fichier audio :

1. Par verset (« recitations/7/by_chapter ») : relatif aux fichiers d'un verset
   https://verses.quran.com/Alafasy/mp3/SSSVVV.mp3, octet pour octet identiques à ceux
   d'EveryAyah https://everyayah.com/data/Alafasy_128kbps/SSSVVV.mp3 (vérifié par SHA-256).
   C'est le minutage retenu, car l'appli lit les versets depuis EveryAyah (§14).
   -> build/audio/minutage_alafasy.json

2. Par sourate (« qdc/audio/reciters/7/audio_files ») : relatif aux fichiers d'une sourate
   sans blanc entre versets https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/N.mp3
   -> build/audio/minutage_alafasy_sourates.json (en réserve)

Les réponses brutes de l'API sont gardées dans sources/audio/qurancom/ (pas retéléchargées).
--controle découpe trois mots avec ffmpeg et vérifie leur durée, puis contrôle les bords
(silence après le dernier mot, son au début du premier) sur tous les versets déjà téléchargés.
"""
import json
import sqlite3
import sys
from collections import defaultdict

from commun_audio import BASE, BUILD_AUDIO, SOURCES_AUDIO, curl, duree, ffmpeg

API = "https://api.quran.com/api"
RECITATION = 7
URL_VERSET = "https://everyayah.com/data/Alafasy_128kbps/{s:03d}{v:03d}.mp3"
URL_VERSET_SECOURS = "https://verses.quran.com/Alafasy/mp3/{s:03d}{v:03d}.mp3"
DOSSIER_BRUT = SOURCES_AUDIO / "qurancom"


def charger(url, dest):
    if not dest.exists():
        print(f"  télécharge {dest.relative_to(SOURCES_AUDIO)}")
        texte = curl(url)
        json.loads(texte)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(texte, encoding="utf-8")
    return json.loads(dest.read_text(encoding="utf-8"))


def brut_versets(s):
    url = f"{API}/v4/recitations/{RECITATION}/by_chapter/{s}?fields=segments&per_page=300"
    d = charger(url, DOSSIER_BRUT / f"verset_{RECITATION}" / f"{s:03d}.json")
    assert d["pagination"]["next_page"] is None, f"sourate {s} : plusieurs pages"
    return d["audio_files"]


def brut_sourate(s):
    url = f"{API}/qdc/audio/reciters/{RECITATION}/audio_files?chapter={s}&segments=true"
    return charger(url, DOSSIER_BRUT / f"sourate_{RECITATION}" / f"{s:03d}.json")["audio_files"][0]


def mots_par_verset():
    con = sqlite3.connect(BASE)
    n = defaultdict(int)
    for s, v, p in con.execute("SELECT sourate, verset, max(position) FROM mot GROUP BY sourate, verset"):
        n[(s, v)] = p
    return n


def segments_verset(segs):
    """Segments par verset : [debut_mot_0, fin_mot_exclue, debut_ms, fin_ms].

    Un segment couvre parfois plusieurs mots (fin - debut > 1) : on garde alors
    [premier_mot, debut_ms, fin_ms, dernier_mot]."""
    sortie = []
    for seg in segs:
        if len(seg) != 4:
            continue
        a, b, d, f = (int(round(float(x))) for x in seg)
        if b <= a or f <= d:
            continue
        sortie.append([a + 1, d, f] if b == a + 1 else [a + 1, d, f, b])
    return sortie


def segments_sourate(segs):
    """Segments par sourate : [mot, debut_ms, fin_ms] ; les entrées incomplètes ([1]) sont ignorées."""
    sortie = []
    for seg in segs:
        if len(seg) != 3:
            continue
        p, d, f = (int(round(float(x))) for x in seg)
        if f > d:
            sortie.append([p, d, f])
    return sortie


def controler(verset, debut, fin, nb_mots, stats, cle):
    """Contrôles : segments dans le verset, dans l'ordre, et tous les mots couverts."""
    couverts = set()
    prec_fin = None
    for seg in verset:
        p, d, f = seg[:3]
        dernier = seg[3] if len(seg) == 4 else p
        couverts.update(range(p, dernier + 1))
        if d < debut - 100 or f > fin + 100:
            stats["hors_verset"].append(cle)
        if prec_fin is not None and d < prec_fin - 100:
            stats["non_monotone"].append(cle)
        prec_fin = f
        if len(seg) == 4:
            stats["segments_multi"] += 1
    attendus = set(range(1, nb_mots + 1))
    stats["mots"] += len(attendus)
    stats["mots_couverts"] += len(attendus & couverts)
    stats["mots_isoles"] += len(attendus & {s[0] for s in verset if len(s) == 3})
    if attendus - couverts:
        stats["versets_incomplets"].append(cle)


def nouvelles_stats():
    return {"mots": 0, "mots_couverts": 0, "mots_isoles": 0, "segments_multi": 0,
            "hors_verset": [], "non_monotone": [], "versets_incomplets": []}


def construire():
    nb = mots_par_verset()
    par_verset = {"recitateur": "Mishary Rashid Alafasy (murattal)",
                  "source_minutage": f"api.quran.com v4, recitations/{RECITATION}/by_chapter (segments)",
                  "url_modele": URL_VERSET.replace("{s:03d}", "{SSS}").replace("{v:03d}", "{VVV}"),
                  "url_secours": URL_VERSET_SECOURS.replace("{s:03d}", "{SSS}").replace("{v:03d}", "{VVV}"),
                  "format": "sourates[s].versets[v-1] = [debut_ms, fin_ms, [[mot, debut_ms, fin_ms(, dernier_mot)], ...]] ; "
                            "temps relatifs au fichier MP3 du verset ; debut/fin = début du premier mot et fin du dernier",
                  "sourates": {}}
    par_sourate = {"recitateur": "Mishary Rashid Alafasy (murattal)",
                   "source_minutage": f"api.quran.com qdc/audio/reciters/{RECITATION}/audio_files (segments)",
                   "format": "sourates[s] = {url, versets: [[debut_ms, fin_ms, [[mot, debut_ms, fin_ms], ...]], ...]} ; "
                             "temps relatifs au fichier MP3 de la sourate",
                   "sourates": {}}
    st_v, st_s = nouvelles_stats(), nouvelles_stats()
    for s in range(1, 115):
        versets = []
        for af in sorted(brut_versets(s), key=lambda a: int(a["verse_key"].split(":")[1])):
            v = int(af["verse_key"].split(":")[1])
            assert v == len(versets) + 1, af["verse_key"]
            assert af["url"] == f"Alafasy/mp3/{s:03d}{v:03d}.mp3", af["url"]
            segs = segments_verset(af["segments"] or [])
            debut = segs[0][1] if segs else 0
            fin = segs[-1][2] if segs else 0
            controler(segs, debut, fin, nb[(s, v)], st_v, f"{s}:{v}")
            versets.append([debut, fin, segs])
        par_verset["sourates"][str(s)] = {"versets": versets}

        brut = brut_sourate(s)
        versets = []
        for vt in sorted(brut["verse_timings"], key=lambda t: int(t["verse_key"].split(":")[1])):
            v = int(vt["verse_key"].split(":")[1])
            segs = segments_sourate(vt["segments"] or [])
            debut, fin = int(vt["timestamp_from"]), int(vt["timestamp_to"])
            controler(segs, debut, fin, nb[(s, v)], st_s, f"{s}:{v}")
            versets.append([debut, fin, segs])
        par_sourate["sourates"][str(s)] = {"url": brut["audio_url"], "versets": versets}

    BUILD_AUDIO.mkdir(parents=True, exist_ok=True)
    for nom, d in (("minutage_alafasy.json", par_verset), ("minutage_alafasy_sourates.json", par_sourate)):
        (BUILD_AUDIO / nom).write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")),
                                       encoding="utf-8")
    rapport = {}
    for nom, st in (("par_verset", st_v), ("par_sourate", st_s)):
        r = {k: (len(x) if isinstance(x, list) else x) for k, x in st.items()}
        r["couverture_pct"] = round(100 * st["mots_couverts"] / st["mots"], 3)
        r["couverture_mot_seul_pct"] = round(100 * st["mots_isoles"] / st["mots"], 3)
        r["exemples_incomplets"] = st["versets_incomplets"][:15]
        r["exemples_hors_verset"] = st["hors_verset"][:10]
        r["exemples_non_monotones"] = st["non_monotone"][:10]
        rapport[nom] = r
    (BUILD_AUDIO / "minutage_controle.json").write_text(json.dumps(rapport, ensure_ascii=False, indent=1),
                                                        encoding="utf-8")
    print(json.dumps(rapport, ensure_ascii=False, indent=1))


def controle_ecoute():
    """Découpe 3 mots dans les fichiers EveryAyah et vérifie que la durée est plausible."""
    m = json.loads((BUILD_AUDIO / "minutage_alafasy.json").read_text(encoding="utf-8"))
    dossier = BUILD_AUDIO / "controle"
    for s, v, p in ((1, 2, 2), (2, 255, 1), (112, 1, 4)):
        src = SOURCES_AUDIO / "alafasy" / "versets" / f"{s:03d}{v:03d}.mp3"
        if not src.exists():
            curl(URL_VERSET.format(s=s, v=v), src)
        debut, fin, segs = m["sourates"][str(s)]["versets"][v - 1]
        seg = next(x for x in segs if x[0] == p)
        sortie = dossier / f"{s:03d}{v:03d}_{p}.wav"
        sortie.parent.mkdir(parents=True, exist_ok=True)
        ffmpeg("-i", src, "-ss", f"{seg[1] / 1000:.3f}", "-to", f"{seg[2] / 1000:.3f}", sortie)
        d_verset = duree(src)
        print(f"{s}:{v} mot {p} : {seg[1]}–{seg[2]} ms, extrait {duree(sortie):.3f} s, "
              f"verset [{debut}–{fin}] ms, fichier {d_verset:.3f} s, "
              f"{'OK' if fin <= d_verset * 1000 + 50 else 'FIN APRÈS LE FICHIER'}")


def controle_bords():
    """Contrôle automatique sur tous les versets déjà téléchargés (par pack_mots.py) :
    juste après la fin du dernier mot, il doit y avoir du silence ; juste avant, du son."""
    from pack_mots import energie, moyenne_db
    m = json.loads((BUILD_AUDIO / "minutage_alafasy.json").read_text(encoding="utf-8"))
    ok_fin = ok_debut = n = 0
    mauvais = []
    for f in sorted((SOURCES_AUDIO / "alafasy" / "versets").glob("*.mp3")):
        s, v = int(f.stem[:3]), int(f.stem[3:])
        debut, fin, segs = m["sourates"][str(s)]["versets"][v - 1]
        db = energie(s, v)
        niveau = moyenne_db(db, debut / 1000, fin / 1000)
        n += 1
        fin_ok = moyenne_db(db, fin / 1000 + 0.10, fin / 1000 + 0.35) < niveau - 12 \
            and moyenne_db(db, fin / 1000 - 0.30, fin / 1000 - 0.05) > niveau - 10
        debut_ok = moyenne_db(db, debut / 1000 + 0.02, debut / 1000 + 0.20) > niveau - 20
        ok_fin += fin_ok
        ok_debut += debut_ok
        if not (fin_ok and debut_ok):
            mauvais.append(f"{s}:{v}")
    print(f"Bords contrôlés sur {n} versets : fin du dernier mot cohérente {ok_fin} ({100 * ok_fin / max(n, 1):.1f} %), "
          f"son présent au début du premier mot {ok_debut} ({100 * ok_debut / max(n, 1):.1f} %)")
    print("À vérifier :", ", ".join(mauvais[:30]))
    return n, ok_fin, ok_debut, mauvais


if __name__ == "__main__":
    construire()
    if "--controle" in sys.argv:
        controle_ecoute()
        controle_bords()
