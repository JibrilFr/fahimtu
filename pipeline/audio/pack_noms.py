"""Pack « Noms des lettres » : le nom de chacune des 28 lettres (alif, bâ', tâ'…).

Usage : python pipeline/audio/pack_noms.py [--force]

Source : Wikimedia Commons, « حروف الأبجدية العربية Arabic alphabet.ogg », voix d'Ibraheem alex
(Wikipédia arabe, 2011), licence GFDL 1.2 ou toute version ultérieure (sans sections invariantes).
Un seul fichier de 49,6 s : les 28 noms à la suite, dans l'ordre alphabétique habituel (hijâ'î),
séparés par des silences de 0,6 à 1,2 s. Le fichier va dans sources/audio/noms/ (empreinte SHA-1
de Commons vérifiée).

Découpage : silencedetect (-50 dB, 0,15 s) ; deux sons séparés de moins de 0,3 s restent ensemble
(la fin de « yâ' ») et les éclats de moins de 20 ms sont ignorés. Il doit y avoir exactement 28 sons.
Ordre vérifié le 17/12/2026 : l'énergie au-dessus de 4 kHz au début de chaque son est forte aux
rangs 4, 11, 12, 13, 14 et 20 (thâ', zây, sîn, shîn, ṣâd, fâ'), comme dans l'ordre hijâ'î
(dans l'ordre abjad, ce serait aux rangs 7, 15, 17, 18, 21, 23 et 24).

Sortie : 80 ms gardées avant et après chaque nom, loudnorm -18 LUFS, fondu 10 ms, MP3 mono
64 kb/s 44,1 kHz, nommés noms/{rang:02d}_nom.mp3 (01 = alif … 28 = yâ'), comme le pack Alphabet.
Le zip contient aussi CREDITS.txt (auteur, source, modifications) et LICENCE-GFDL-1.3.txt.

Sorties : build/audio/packs/noms/ + manifest.json, build/audio/packs/pack-noms-v1.zip.
"""
import hashlib
import re
import sys
import zipfile

from commun_audio import BUILD_AUDIO, SOURCES_AUDIO, curl, duree, ecrire_pack, ffmpeg, normaliser_encoder

FORCE = "--force" in sys.argv
VERSION = "1"
PAGE = "https://commons.wikimedia.org/wiki/File:%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg"
URL_OGG = ("https://upload.wikimedia.org/wikipedia/commons/8/8d/"
           "%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg")
SHA1_OGG = "1b701ad51c74d263e2e8923bcf2203977cb39755"   # donné par l'API de Commons (imageinfo)
URL_GFDL = "https://www.gnu.org/licenses/fdl-1.3.txt"
OGG = SOURCES_AUDIO / "noms" / "arabic_alphabet.ogg"
GFDL = SOURCES_AUDIO / "noms" / "fdl-1.3.txt"
PACK = BUILD_AUDIO / "packs" / "noms"
ZIP = BUILD_AUDIO / "packs" / f"pack-noms-v{VERSION}.zip"
MARGE = 0.080

NOMS = ["alif", "bâ'", "tâ'", "thâ'", "jîm", "ḥâ'", "khâ'", "dâl", "dhâl", "râ'", "zây", "sîn", "shîn", "ṣâd",
        "ḍâd", "ṭâ'", "ẓâ'", "ʿayn", "ghayn", "fâ'", "qâf", "kâf", "lâm", "mîm", "nûn", "hâ'", "wâw", "yâ'"]

CREDITS = f"""Fahimtu - pack « Noms des lettres », version {VERSION}
====================================================

Les noms des 28 lettres de l'alphabet arabe (alif, bâ', tâ'... yâ'), un fichier par lettre :
01_nom.mp3 = alif ... 28_nom.mp3 = yâ'.

Œuvre d'origine
---------------
Titre : حروف الأبجدية العربية (Arabic alphabet)
Auteur : Ibraheem alex, sur Wikipédia en arabe (https://ar.wikipedia.org/wiki/User:Ibraheem_alex)
Date : 28 octobre 2011 (téléversé sur Wikipédia en arabe), transféré sur Wikimedia Commons en 2016
Source : {PAGE}
Licence : GNU Free Documentation License, version 1.2 ou toute version ultérieure publiée par la
Free Software Foundation, sans sections invariantes, sans textes de première ni de quatrième de
couverture. Ce pack est distribué sous la GFDL version 1.3 (texte complet : LICENCE-GFDL-1.3.txt).

Modifications (historique)
--------------------------
2026-12-17, projet Fahimtu (https://github.com/JibrilFr/fahimtu) :
- découpage du fichier d'origine en 28 fichiers, un par nom de lettre, aux silences ;
  80 ms de silence gardées avant et après chaque nom, fondus de 10 ms ;
- normalisation du volume à -18 LUFS (loudnorm), passage en mono ;
- encodage en MP3 64 kb/s, 44,1 kHz.
Rien d'autre n'est changé : la voix et la prononciation sont celles de l'enregistrement d'origine.
Script : pipeline/audio/pack_noms.py du dépôt JibrilFr/fahimtu.

Un problème avec un son, ou une demande de retrait : fahimtu.rule960@passmail.com.
"""


def sha1(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for bloc in iter(lambda: f.read(1 << 20), b""):
            h.update(bloc)
    return h.hexdigest()


def preparer():
    if not OGG.exists():
        print("Télécharge l'enregistrement de Commons (~400 Ko)…")
        curl(URL_OGG, OGG)
    if sha1(OGG) != SHA1_OGG:
        raise SystemExit("L'empreinte du fichier de Commons a changé : vérifie la page avant de continuer.")
    if not GFDL.exists():
        curl(URL_GFDL, GFDL)


def segments():
    """Les 28 sons (début, fin) en secondes, d'après silencedetect."""
    sortie = ffmpeg("-i", OGG, "-af", "silencedetect=noise=-50dB:d=0.15", "-f", "null", "-")
    debuts = [float(x) for x in re.findall(r"silence_start: ([\d.]+)", sortie)]
    fins = [float(x) for x in re.findall(r"silence_end: ([\d.]+)", sortie)]
    total = duree(OGG)
    # Les sons sont entre la fin d'un silence et le début du suivant.
    if not debuts or debuts[0] > 0.01:
        fins.insert(0, 0.0)
    else:
        debuts.pop(0)
    if len(debuts) < len(fins):
        debuts.append(total)
    sons = [[a, b] for a, b in zip(fins, debuts) if b - a >= 0.020]
    fusion = []
    for s in sons:
        if fusion and s[0] - fusion[-1][1] < 0.3:
            fusion[-1][1] = s[1]
        else:
            fusion.append(s)
    if len(fusion) != 28:
        raise SystemExit(f"{len(fusion)} sons trouvés au lieu de 28 : vérifie le découpage.")
    return fusion, total


def main():
    preparer()
    sons, total = segments()
    for i, (a, b) in enumerate(sons, 1):
        dest = PACK / f"{i:02d}_nom.mp3"
        print(f"  {i:02d} {NOMS[i - 1]:6} {a:7.3f} → {b:7.3f} ({b - a:.2f} s)")
        if dest.exists() and not FORCE:
            continue
        t0 = max(0.0, a - MARGE)
        t1 = min(total, b + MARGE)
        normaliser_encoder(OGG, f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS", dest, t1 - t0, fondu=0.010)
    manifeste = ecrire_pack(PACK, "noms", VERSION, ZIP, {
        "source": f"Wikimedia Commons, Ibraheem alex (GFDL 1.2 ou ultérieure) : {PAGE}",
        "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS",
        "nommage": "{rang de la lettre dans l'ordre traditionnel, 01 = alif … 28 = yâ'}_nom.mp3"})
    # Les crédits et le texte de la licence voyagent avec les sons.
    (PACK / "CREDITS.txt").write_text(CREDITS, encoding="utf-8")
    with zipfile.ZipFile(ZIP, "a", zipfile.ZIP_DEFLATED) as z:
        z.write(PACK / "CREDITS.txt", "noms/CREDITS.txt")
        z.write(GFDL, "noms/LICENCE-GFDL-1.3.txt")
    print(f"Pack noms : {manifeste['nombre']} fichiers, {ZIP.stat().st_size / 1e3:.0f} Ko")


if __name__ == "__main__":
    main()
