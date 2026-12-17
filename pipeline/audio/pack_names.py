"""« Letter names » pack: the name of each of the 28 letters (alif, bâ', tâ'…).

Usage: python pipeline/audio/pack_names.py [--force]

Source: Wikimedia Commons, « Noms des lettres » : le nom de chacune des 28 lettres (alif, bâ', tâ'…).

Usage : python pipeline/audio/pack_noms.py [--force]

Source : Wikimedia Commons, « حروف الأبجدية العربية Arabic alphabet.ogg », voice of Ibraheem alex
(Arabic Wikipedia, 2011), license GFDL 1.2 or any later version (no invariant sections).
A single 49.6 s file: the 28 names one after the other, in the usual alphabetical order (hijâ'î),
separated by 0.6 to 1.2 s silences. The file goes into sources/audio/noms/ (Commons SHA-1 hash
checked).

Cutting: silencedetect (-50 dB, 0.15 s); two sounds less than 0.3 s apart stay together
(the end of « yâ' ») and bursts shorter than 20 ms are ignored. There must be exactly 28 sounds.
Order checked on 17/12/2026: the energy above 4 kHz at the start of each sound is high at
ranks 4, 11, 12, 13, 14 and 20 (thâ', zây, sîn, shîn, ṣâd, fâ'), as in the hijâ'î order
(in the abjad order, it would be at ranks 7, 15, 17, 18, 21, 23 and 24).

Output: 80 ms kept before and after each name, loudnorm -18 LUFS, 10 ms fade, mono MP3
64 kb/s 44.1 kHz, named noms/{rank:02d}_nom.mp3 (01 = alif … 28 = yâ'), like the Alphabet pack.
The zip also contains CREDITS.txt (author, source, changes) and LICENCE-GFDL-1.3.txt.
The pack folder and file names are read by the app: never rename them.

Outputs: build/audio/packs/noms/ + manifest.json, build/audio/packs/pack-noms-v1.zip.
"""

import hashlib
import re
import sys
import zipfile

from audio_common import AUDIO_BUILD, AUDIO_SOURCES, curl, duration, ffmpeg, normalize_encode, write_pack

FORCE = "--force" in sys.argv
VERSION = "1"
PAGE = "https://commons.wikimedia.org/wiki/File:%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg"
URL_OGG = (
    "https://upload.wikimedia.org/wikipedia/commons/8/8d/"
    "%D8%AD%D8%B1%D9%88%D9%81_%D8%A7%D9%84%D8%A3%D8%A8%D8%AC%D8%AF%D9%8A%D8%A9_%D8%A7%D9%84%D8%B9%D8%B1%D8%A8%D9%8A%D8%A9_Arabic_alphabet.ogg"
)
SHA1_OGG = "1b701ad51c74d263e2e8923bcf2203977cb39755"  # given by the Commons API (imageinfo)
URL_GFDL = "https://www.gnu.org/licenses/fdl-1.3.txt"
OGG = AUDIO_SOURCES / "noms" / "arabic_alphabet.ogg"
GFDL = AUDIO_SOURCES / "noms" / "fdl-1.3.txt"
PACK = AUDIO_BUILD / "packs" / "noms"
ZIP = AUDIO_BUILD / "packs" / f"pack-noms-v{VERSION}.zip"
MARGIN = 0.080

NAMES = [
    "alif",
    "bâ'",
    "tâ'",
    "thâ'",
    "jîm",
    "ḥâ'",
    "khâ'",
    "dâl",
    "dhâl",
    "râ'",
    "zây",
    "sîn",
    "shîn",
    "ṣâd",
    "ḍâd",
    "ṭâ'",
    "ẓâ'",
    "ʿayn",
    "ghayn",
    "fâ'",
    "qâf",
    "kâf",
    "lâm",
    "mîm",
    "nûn",
    "hâ'",
    "wâw",
    "yâ'",
]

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
Script : pipeline/audio/pack_names.py du dépôt JibrilFr/fahimtu.

Un problème avec un son, ou une demande de retrait : fahimtu.rule960@passmail.com.
"""


def sha1(path):
    h = hashlib.sha1()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def prepare():
    if not OGG.exists():
        print("Télécharge l'enregistrement de Commons (~400 Ko)…")
        curl(URL_OGG, OGG)
    if sha1(OGG) != SHA1_OGG:
        raise SystemExit("L'empreinte du fichier de Commons a changé : vérifie la page avant de continuer.")
    if not GFDL.exists():
        curl(URL_GFDL, GFDL)


def segments():
    """The 28 sounds (start, end) in seconds, from silencedetect."""
    output = ffmpeg("-i", OGG, "-af", "silencedetect=noise=-50dB:d=0.15", "-f", "null", "-")
    starts = [float(x) for x in re.findall(r"silence_start: ([\d.]+)", output)]
    ends = [float(x) for x in re.findall(r"silence_end: ([\d.]+)", output)]
    total = duration(OGG)
    # The sounds are between the end of a silence and the start of the next one.
    if not starts or starts[0] > 0.01:
        ends.insert(0, 0.0)
    else:
        starts.pop(0)
    if len(starts) < len(ends):
        starts.append(total)
    sounds = [[a, b] for a, b in zip(ends, starts, strict=False) if b - a >= 0.020]
    merged = []
    for s in sounds:
        if merged and s[0] - merged[-1][1] < 0.3:
            merged[-1][1] = s[1]
        else:
            merged.append(s)
    if len(merged) != 28:
        raise SystemExit(f"{len(merged)} sons trouvés au lieu de 28 : vérifie le découpage.")
    return merged, total


def main():
    prepare()
    sounds, total = segments()
    for i, (a, b) in enumerate(sounds, 1):
        dest = PACK / f"{i:02d}_nom.mp3"
        print(f"  {i:02d} {NAMES[i - 1]:6} {a:7.3f} → {b:7.3f} ({b - a:.2f} s)")
        if dest.exists() and not FORCE:
            continue
        t0 = max(0.0, a - MARGIN)
        t1 = min(total, b + MARGIN)
        normalize_encode(OGG, f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS", dest, t1 - t0, fade=0.010)
    manifest = write_pack(
        PACK,
        "noms",
        VERSION,
        ZIP,
        {
            "source": f"Wikimedia Commons, Ibraheem alex (GFDL 1.2 ou ultérieure) : {PAGE}",
            "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS",
            "nommage": "{rang de la lettre dans l'ordre traditionnel, 01 = alif … 28 = yâ'}_nom.mp3",
        },
    )
    # The credits and the license text travel with the sounds.
    (PACK / "CREDITS.txt").write_text(CREDITS, encoding="utf-8")
    with zipfile.ZipFile(ZIP, "a", zipfile.ZIP_DEFLATED) as z:
        z.write(PACK / "CREDITS.txt", "noms/CREDITS.txt")
        z.write(GFDL, "noms/LICENCE-GFDL-1.3.txt")
    print(f"Pack noms : {manifest['nombre']} fichiers, {ZIP.stat().st_size / 1e3:.0f} Ko")


if __name__ == "__main__":
    main()
