"""Word-by-word timings of Mishary Alafasy's recitation.

Usage: python pipeline/audio/timings.py [--check]

Source: public quran.com API (v4), recitation no. 7 (Mishary Rashid al-Afasy, murattal).
Two timings exist, each relative to ITS own audio file:

1. Per verse ("recitations/7/by_chapter"): relative to the files of one verse
   https://verses.quran.com/Alafasy/mp3/SSSVVV.mp3, byte for byte identical to the
   EveryAyah ones https://everyayah.com/data/Alafasy_128kbps/SSSVVV.mp3 (checked by SHA-256).
   This is the timing kept, because the app plays the verses from EveryAyah (§14).
   -> build/audio/minutage_alafasy.json

2. Per surah ("qdc/audio/reciters/7/audio_files"): relative to the files of one surah
   without gaps between verses https://download.quranicaudio.com/qdc/mishari_al_afasy/murattal/N.mp3
   -> build/audio/minutage_alafasy_sourates.json (kept in reserve)

The raw API answers are kept in sources/audio/qurancom/ (not downloaded again).
--check cuts three words with ffmpeg and checks their duration, then checks the edges
(silence after the last word, sound at the start of the first one) on all the verses already downloaded.
The output JSON keys stay in French: build_database.py reads them.
"""

import json
import sqlite3
import sys
from collections import defaultdict

from audio_common import AUDIO_BUILD, AUDIO_SOURCES, DATABASE, curl, duration, ffmpeg

API = "https://api.quran.com/api"
RECITATION = 7
VERSE_URL = "https://everyayah.com/data/Alafasy_128kbps/{s:03d}{v:03d}.mp3"
VERSE_URL_FALLBACK = "https://verses.quran.com/Alafasy/mp3/{s:03d}{v:03d}.mp3"
RAW_DIR = AUDIO_SOURCES / "qurancom"


def load_cached(url, dest):
    if not dest.exists():
        print(f"  télécharge {dest.relative_to(AUDIO_SOURCES)}")
        text = curl(url)
        json.loads(text)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(text, encoding="utf-8")
    return json.loads(dest.read_text(encoding="utf-8"))


def raw_verses(s):
    url = f"{API}/v4/recitations/{RECITATION}/by_chapter/{s}?fields=segments&per_page=300"
    d = load_cached(url, RAW_DIR / f"verset_{RECITATION}" / f"{s:03d}.json")
    assert d["pagination"]["next_page"] is None, f"sourate {s} : plusieurs pages"
    return d["audio_files"]


def raw_surah(s):
    url = f"{API}/qdc/audio/reciters/{RECITATION}/audio_files?chapter={s}&segments=true"
    return load_cached(url, RAW_DIR / f"sourate_{RECITATION}" / f"{s:03d}.json")["audio_files"][0]


def words_per_verse():
    con = sqlite3.connect(DATABASE)
    n = defaultdict(int)
    for s, v, p in con.execute("SELECT sourate, verset, max(position) FROM mot GROUP BY sourate, verset"):
        n[(s, v)] = p
    return n


def verse_segments(segs):
    """Per-verse segments: [first_word_0, end_word_excluded, start_ms, end_ms].

    A segment sometimes covers several words (end - start > 1): we then keep
    [first_word, start_ms, end_ms, last_word]."""
    output = []
    for seg in segs:
        if len(seg) != 4:
            continue
        a, b, d, f = (int(round(float(x))) for x in seg)
        if b <= a or f <= d:
            continue
        output.append([a + 1, d, f] if b == a + 1 else [a + 1, d, f, b])
    return output


def surah_segments(segs):
    """Per-surah segments: [word, start_ms, end_ms]; incomplete entries ([1]) are ignored."""
    output = []
    for seg in segs:
        if len(seg) != 3:
            continue
        p, d, f = (int(round(float(x))) for x in seg)
        if f > d:
            output.append([p, d, f])
    return output


def check(verse, start, end, word_count, stats, key):
    """Checks: segments inside the verse, in order, and all the words covered."""
    covered = set()
    previous_end = None
    for seg in verse:
        p, d, f = seg[:3]
        last = seg[3] if len(seg) == 4 else p
        covered.update(range(p, last + 1))
        if d < start - 100 or f > end + 100:
            stats["hors_verset"].append(key)
        if previous_end is not None and d < previous_end - 100:
            stats["non_monotone"].append(key)
        previous_end = f
        if len(seg) == 4:
            stats["segments_multi"] += 1
    expected = set(range(1, word_count + 1))
    stats["mots"] += len(expected)
    stats["mots_couverts"] += len(expected & covered)
    stats["mots_isoles"] += len(expected & {s[0] for s in verse if len(s) == 3})
    if expected - covered:
        stats["versets_incomplets"].append(key)


def new_stats():
    return {
        "mots": 0,
        "mots_couverts": 0,
        "mots_isoles": 0,
        "segments_multi": 0,
        "hors_verset": [],
        "non_monotone": [],
        "versets_incomplets": [],
    }


def build():
    word_counts = words_per_verse()
    by_verse = {
        "recitateur": "Mishary Rashid Alafasy (murattal)",
        "source_minutage": f"api.quran.com v4, recitations/{RECITATION}/by_chapter (segments)",
        "url_modele": VERSE_URL.replace("{s:03d}", "{SSS}").replace("{v:03d}", "{VVV}"),
        "url_secours": VERSE_URL_FALLBACK.replace("{s:03d}", "{SSS}").replace("{v:03d}", "{VVV}"),
        "format": "sourates[s].versets[v-1] = [debut_ms, fin_ms, [[mot, debut_ms, fin_ms(, dernier_mot)], ...]] ; "
        "temps relatifs au fichier MP3 du verset ; debut/fin = début du premier mot et fin du dernier",
        "sourates": {},
    }
    by_surah = {
        "recitateur": "Mishary Rashid Alafasy (murattal)",
        "source_minutage": f"api.quran.com qdc/audio/reciters/{RECITATION}/audio_files (segments)",
        "format": "sourates[s] = {url, versets: [[debut_ms, fin_ms, [[mot, debut_ms, fin_ms], ...]], ...]} ; "
        "temps relatifs au fichier MP3 de la sourate",
        "sourates": {},
    }
    st_v, st_s = new_stats(), new_stats()
    for s in range(1, 115):
        verses = []
        for af in sorted(raw_verses(s), key=lambda a: int(a["verse_key"].split(":")[1])):
            v = int(af["verse_key"].split(":")[1])
            assert v == len(verses) + 1, af["verse_key"]
            assert af["url"] == f"Alafasy/mp3/{s:03d}{v:03d}.mp3", af["url"]
            segs = verse_segments(af["segments"] or [])
            start = segs[0][1] if segs else 0
            end = segs[-1][2] if segs else 0
            check(segs, start, end, word_counts[(s, v)], st_v, f"{s}:{v}")
            verses.append([start, end, segs])
        by_verse["sourates"][str(s)] = {"versets": verses}

        raw = raw_surah(s)
        verses = []
        for vt in sorted(raw["verse_timings"], key=lambda t: int(t["verse_key"].split(":")[1])):
            v = int(vt["verse_key"].split(":")[1])
            segs = surah_segments(vt["segments"] or [])
            start, end = int(vt["timestamp_from"]), int(vt["timestamp_to"])
            check(segs, start, end, word_counts[(s, v)], st_s, f"{s}:{v}")
            verses.append([start, end, segs])
        by_surah["sourates"][str(s)] = {"url": raw["audio_url"], "versets": verses}

    AUDIO_BUILD.mkdir(parents=True, exist_ok=True)
    for name, d in (("minutage_alafasy.json", by_verse), ("minutage_alafasy_sourates.json", by_surah)):
        (AUDIO_BUILD / name).write_text(json.dumps(d, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
    report = {}
    for name, st in (("par_verset", st_v), ("par_sourate", st_s)):
        r = {k: (len(x) if isinstance(x, list) else x) for k, x in st.items()}
        r["couverture_pct"] = round(100 * st["mots_couverts"] / st["mots"], 3)
        r["couverture_mot_seul_pct"] = round(100 * st["mots_isoles"] / st["mots"], 3)
        r["exemples_incomplets"] = st["versets_incomplets"][:15]
        r["exemples_hors_verset"] = st["hors_verset"][:10]
        r["exemples_non_monotones"] = st["non_monotone"][:10]
        report[name] = r
    (AUDIO_BUILD / "minutage_controle.json").write_text(
        json.dumps(report, ensure_ascii=False, indent=1), encoding="utf-8"
    )
    print(json.dumps(report, ensure_ascii=False, indent=1))


def listening_check():
    """Cuts 3 words in the EveryAyah files and checks that the duration is plausible."""
    m = json.loads((AUDIO_BUILD / "minutage_alafasy.json").read_text(encoding="utf-8"))
    folder = AUDIO_BUILD / "controle"
    for s, v, p in ((1, 2, 2), (2, 255, 1), (112, 1, 4)):
        src = AUDIO_SOURCES / "alafasy" / "versets" / f"{s:03d}{v:03d}.mp3"
        if not src.exists():
            curl(VERSE_URL.format(s=s, v=v), src)
        start, end, segs = m["sourates"][str(s)]["versets"][v - 1]
        seg = next(x for x in segs if x[0] == p)
        output = folder / f"{s:03d}{v:03d}_{p}.wav"
        output.parent.mkdir(parents=True, exist_ok=True)
        ffmpeg("-i", src, "-ss", f"{seg[1] / 1000:.3f}", "-to", f"{seg[2] / 1000:.3f}", output)
        verse_duration = duration(src)
        print(
            f"{s}:{v} mot {p} : {seg[1]}–{seg[2]} ms, extrait {duration(output):.3f} s, "
            f"verset [{start}–{end}] ms, fichier {verse_duration:.3f} s, "
            f"{'OK' if end <= verse_duration * 1000 + 50 else 'FIN APRÈS LE FICHIER'}"
        )


def edge_check():
    """Automatic check on all the verses already downloaded (by pack_words.py):
    just after the end of the last word there must be silence; just before, sound."""
    from pack_words import energy, mean_db

    m = json.loads((AUDIO_BUILD / "minutage_alafasy.json").read_text(encoding="utf-8"))
    end_ok_count = start_ok_count = n = 0
    bad = []
    for f in sorted((AUDIO_SOURCES / "alafasy" / "versets").glob("*.mp3")):
        s, v = int(f.stem[:3]), int(f.stem[3:])
        start, end, segs = m["sourates"][str(s)]["versets"][v - 1]
        db = energy(s, v)
        level = mean_db(db, start / 1000, end / 1000)
        n += 1
        end_ok = (
            mean_db(db, end / 1000 + 0.10, end / 1000 + 0.35) < level - 12
            and mean_db(db, end / 1000 - 0.30, end / 1000 - 0.05) > level - 10
        )
        start_ok = mean_db(db, start / 1000 + 0.02, start / 1000 + 0.20) > level - 20
        end_ok_count += end_ok
        start_ok_count += start_ok
        if not (end_ok and start_ok):
            bad.append(f"{s}:{v}")
    print(
        f"Bords contrôlés sur {n} versets : "
        f"fin du dernier mot cohérente {end_ok_count} ({100 * end_ok_count / max(n, 1):.1f} %), "
        f"son présent au début du premier mot {start_ok_count} ({100 * start_ok_count / max(n, 1):.1f} %)"
    )
    print("À vérifier :", ", ".join(bad[:30]))
    return n, end_ok_count, start_ok_count, bad


if __name__ == "__main__":
    build()
    if "--check" in sys.argv:
        listening_check()
        edge_check()
