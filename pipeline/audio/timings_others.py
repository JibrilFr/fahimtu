"""Word-by-word timings of the other reciters (Al-Husary, Al-Minshawi, Abdul Basit).

Same source and same format as `timings.py` (Alafasy): public quran.com v4 API,
times relative to the MP3 file of each verse. The report `build/audio/RAPPORT.md` checked that these files
are identical to the EveryAyah ones the app plays (same SHA-256 hash).

    python pipeline/audio/timings_others.py

Produces `build/audio/minutage_{name}.json`, read by `pipeline/build_database.py`.
"""

import json
import subprocess
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
RAW_DIR = ROOT / "sources" / "audio" / "qurancom"
OUTPUT_DIR = ROOT / "build" / "audio"
API = "https://api.quran.com/api/v4"

# quran.com id -> (short name, EveryAyah folder whose files are identical)
RECITERS = {
    6: ("husary", "Husary_64kbps"),
    9: ("minshawi", "Minshawy_Murattal_128kbps"),
    2: ("abdul_basit", "Abdul_Basit_Murattal_192kbps"),
}


def download(url: str) -> str:
    r = subprocess.run(
        ["curl", "-sSfL", "-A", "Mozilla/5.0 (preparation de donnees)", url], capture_output=True, check=True
    )
    return r.stdout.decode("utf-8")


def verses(reciter_id: int, s: int):
    dest = RAW_DIR / f"verset_{reciter_id}" / f"{s:03d}.json"
    if not dest.exists():
        text = download(f"{API}/recitations/{reciter_id}/by_chapter/{s}?fields=segments&per_page=300")
        json.loads(text)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(text, encoding="utf-8")
        time.sleep(0.3)
    d = json.loads(dest.read_text(encoding="utf-8"))
    assert d["pagination"]["next_page"] is None, f"{reciter_id} sourate {s} : plusieurs pages"
    return d["audio_files"]


def main():
    for reciter_id, (name, folder) in RECITERS.items():
        print(f"{name}…")
        surahs = {}
        missing = 0
        for s in range(1, 115):
            items = []
            for f in sorted(verses(reciter_id, s), key=lambda f: int(f["verse_key"].split(":")[1])):
                segs = [g for g in (f.get("segments") or []) if len(g) >= 4]
                if not segs:
                    missing += 1
                words = []
                for first_word, last_word, start, end in (g[:4] for g in segs):
                    m = [first_word + 1, int(start), int(end)]
                    if last_word - first_word > 1:
                        m.append(last_word)
                    words.append(m)
                words.sort(key=lambda m: m[1])
                items.append([words[0][1] if words else 0, words[-1][2] if words else 0, words])
            surahs[str(s)] = {"versets": items}
        (OUTPUT_DIR / f"minutage_{name}.json").write_text(
            json.dumps(
                {
                    "recitateur": name,
                    "source_minutage": f"api.quran.com v4, recitations/{reciter_id}/by_chapter (segments)",
                    "url_modele": f"https://everyayah.com/data/{folder}/{{SSS}}{{VVV}}.mp3",
                    "sourates": surahs,
                },
                ensure_ascii=False,
                separators=(",", ":"),
            ),
            encoding="utf-8",
        )
        print(f"  {name} : versets sans minutage = {missing}")


if __name__ == "__main__":
    main()
