"""The Quran read word by word (QuranHive): one sound per word of each verse, each word said on its own.

Usage: python pipeline/audio/quran_words.py [--force]

Source: https://huggingface.co/datasets/quranhive/quran_word_by_word_audio (CC BY 4.0). 1.6 GB, downloaded once into
sources/audio/quranhive/. Outside the main archive: the corrected words (`fixes/`), which replace those of the
archive, and the first verse. Their level is already that of the recitation of the app (measured over 250 words).

The app does not download everything: it asks for the bytes of one word, or of one verse. So:
- build/audio/mots-coran/{SSS}.mp3s: all the words of a surah, one MP3 after the other (mono, 64 kb/s);
- appli/app/src/main/assets/mots_coran.idx: the size of each word, in the order of the Quran (3 bytes each, big-endian;
  0: no sound). The place of a word in the file of its surah is the sum of the sizes before it.

Encoded words are kept in build/audio/mots-coran/cache/: the script can be stopped and run again.
"""

import json
import re
import sqlite3
import subprocess
import sys
import zipfile
from concurrent.futures import ThreadPoolExecutor

from audio_common import AUDIO_BUILD, AUDIO_SOURCES, DATABASE, ROOT, curl

REPO = "https://huggingface.co/datasets/quranhive/quran_word_by_word_audio"
SOURCE = AUDIO_SOURCES / "quranhive"
OUT = AUDIO_BUILD / "mots-coran"
CACHE = OUT / "cache"
INDEX = ROOT / "appli" / "app" / "src" / "main" / "assets" / "mots_coran.idx"
ENCODERS = 10
FORCE = "--force" in sys.argv


def word_file(surah, verse, position):
    return f"{surah:03d}_{verse:03d}_{position:03d}.mp3"


def cached(surah, verse, position):
    """The encoded sound of a word (it may not exist: see `main`)."""
    return CACHE / f"{surah:03d}" / word_file(surah, verse, position)


def index_bytes(sizes):
    """The sizes of the words as the app reads them."""
    # 2 bytes are not enough: the stretched letters that open some surahs last more than 10 seconds.
    return b"".join(size.to_bytes(3, "big") for size in sizes)


def loose_words():
    """The words outside the archive (corrected words, first verse): file name -> path on disk."""
    listing = json.loads(curl(REPO.replace("/datasets/", "/api/datasets/")))
    found = {}
    for sibling in listing["siblings"]:
        name = sibling["rfilename"]
        if re.fullmatch(r"(fixes/)?\d{3}_\d{3}_\d{3}\.mp3", name):
            dest = SOURCE / name
            if not dest.exists():
                curl(f"{REPO}/resolve/main/{name}", dest)
            found[dest.name] = dest
    return found


def encode(data, dest):
    dest.parent.mkdir(parents=True, exist_ok=True)
    r = subprocess.run(
        ["ffmpeg", "-v", "error", "-i", "pipe:0", "-ac", "1", "-c:a", "libmp3lame", "-b:a", "64k"]
        + ["-map_metadata", "-1", "-f", "mp3", "pipe:1"],
        input=data,
        capture_output=True,
    )
    if r.returncode != 0 or not r.stdout:
        raise RuntimeError(f"{dest.name} : {r.stderr.decode('utf-8', 'replace')[-300:]}")
    tmp = dest.with_suffix(".part")
    tmp.write_bytes(r.stdout)
    tmp.replace(dest)


def main():
    archive = SOURCE / "mots.zip"
    if not archive.exists():
        curl(f"{REPO}/resolve/main/qh-quran-word-audio-files.zip", archive)
    loose = loose_words()
    con = sqlite3.connect(DATABASE)
    words = con.execute("SELECT sourate, verset, position FROM mot ORDER BY sourate, verset, position").fetchall()
    with zipfile.ZipFile(archive) as z:
        entries = {i.filename.rsplit("/", 1)[-1]: i for i in z.infolist()}
        missing = []
        surah_now = 0
        with ThreadPoolExecutor(ENCODERS) as pool:
            jobs = []
            for s, v, p in words:
                if s != surah_now:
                    # One surah at a time: its sounds are not all held in memory.
                    for j in jobs:
                        j.result()
                    jobs = []
                    surah_now = s
                    print(f"sourate {s}", flush=True)
                name, dest = word_file(s, v, p), cached(s, v, p)
                if dest.exists() and not FORCE:
                    continue
                if name in loose:
                    data = loose[name].read_bytes()
                elif name in entries:
                    data = z.read(entries[name])
                else:
                    missing.append(name)
                    continue
                jobs.append(pool.submit(encode, data, dest))
            for j in jobs:
                j.result()

    sizes = []
    files = {}
    for s, v, p in words:
        f = cached(s, v, p)
        data = f.read_bytes() if f.exists() else b""
        sizes.append(len(data))
        files.setdefault(s, []).append(data)
    for s, parts in files.items():
        (OUT / f"{s:03d}.mp3s").write_bytes(b"".join(parts))
    INDEX.write_bytes(index_bytes(sizes))
    print(f"Mots : {len(words)} ; sans son : {len(missing)} {missing[:10]} ; {sum(sizes) / 1e6:.0f} Mo")


if __name__ == "__main__":
    main()
