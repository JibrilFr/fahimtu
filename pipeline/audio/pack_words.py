"""« Words » pack: a short recited clip (Mishary Alafasy) for each of the first 1,956 words, heard in its verse.

Usage: python pipeline/audio/pack_words.py [--force] [--limit N]

Requirements: build/fahimtu.sqlite (pipeline/build_database.py) and build/audio/minutage_alafasy.json
(pipeline/audio/timings.py).

Method:
1. For each base word (lemma) with a tier, list its occurrences where it is the
   main "mot" (part with role "mot") and has a timing of its own.
2. Rank the occurrences. First those that sound like the base word of the card, apart from the ending (version 3 of the
   pack, see word_forms.py: « il a dit », not « je dis »), then:
   - level 0: the word is alone (no prefix or suffix attached);
   - level 1: only the article ال attached;
   - level 2: other attached parts (و, ب, pronouns…): clip marked as doubtful.
   Then: end of verse first (the reciter stops), then duration closest to the
   word's typical duration (avoid clips that are too short or very stretched).
3. For words without an occurrence at the end of a verse, listen (energy measurement) to the 3
   best occurrences and keep the one followed by a real pause, if there is one.
4. Keep the context (version 2 of the pack): the 2 words before and the word after, in the same verse. Nothing after
   the word if the reciter pauses there (the clip then ends cleanly); only 1 word before if 2 would be too long.
5. Cut in the verse's EveryAyah file: inner bounds snapped to the nearest energy dip
   (±50 ms), silences trimmed, 60 ms margin where there is a pause, 25 ms otherwise
   (the segments are contiguous: 60 ms would bite into the next word), short fade (longer where the
   recitation goes on), two-pass loudnorm (-18 LUFS), mono, MP3 64 kb/s.
   The manifest says where the word itself starts and ends in its clip: the listening game plays only that part.
Attached pronouns (ـهُ, ـكُمْ…) never exist on their own: they are ignored.

6. Next to each clip, the same word said on its own (`{lemma_id}-seul.mp3`, QuranHive: run quran_words.py first).

Outputs: build/audio/packs/v3/mots/{lemma_id}.mp3 + manifest.json, build/audio/packs/pack-mots-v3.zip,
build/audio/mots_selection.csv, build/audio/mots_douteux.csv, build/audio/mots_ignores.csv.
The pack folder and file names, and the cached JSON keys, stay in French: the app and earlier builds use them.
"""

import array
import csv
import json
import math
import sqlite3
import subprocess
import sys
from collections import defaultdict
from concurrent.futures import ThreadPoolExecutor
from statistics import median

from quran_words import cached
from word_forms import same_form

from audio_common import AUDIO_BUILD, AUDIO_SOURCES, DATABASE, curl, normalize_encode, write_pack

FORCE = "--force" in sys.argv
LIMIT = int(sys.argv[sys.argv.index("--limit") + 1]) if "--limit" in sys.argv else None  # for testing
VERSION = "3"
VERSE_URL = "https://everyayah.com/data/Alafasy_128kbps/{s:03d}{v:03d}.mp3"
VERSES_DIR = AUDIO_SOURCES / "alafasy" / "versets"
PACK = AUDIO_BUILD / "packs" / "v3" / "mots"
SR = 16000  # analysis sample rate (energy measurements only)
FRAME = 0.010  # 10 ms analysis frames
EDGE_MARGIN = 0.060
INNER_MARGIN = 0.025
SNAP_RADIUS = 0.050
FADE = 0.015
FLOWING_FADE_IN = 0.040  # the recitation was already going on before the clip
FLOWING_FADE_OUT = 0.150  # … or goes on after it
WORDS_BEFORE = 2
MAX_BEFORE_MS = 6000  # beyond (very stretched vowels), only one word before
SHORT_MS = 250
LONG_MS = 3000
LISTEN_COUNT = 3
ENCODERS = 6
MAX_EXTENSION = 1.5


def verse_audio(s, v):
    dest = VERSES_DIR / f"{s:03d}{v:03d}.mp3"
    if not dest.exists():
        print(f"  télécharge {dest.name}")
        curl(VERSE_URL.format(s=s, v=v), dest)
    return dest


_energy_cache = {}


def energy(s, v):
    """Energy (RMS, dB) of the verse in 10 ms frames, computed once per verse."""
    if (s, v) not in _energy_cache:
        src = verse_audio(s, v)
        pcm = subprocess.run(
            ["ffmpeg", "-v", "error", "-nostdin", "-i", str(src), "-ac", "1", "-ar", str(SR), "-f", "s16le", "-"],
            capture_output=True,
            check=True,
        ).stdout
        a = array.array("h")
        a.frombytes(pcm[: len(pcm) // 2 * 2])
        n = int(SR * FRAME)
        db = []
        for i in range(0, len(a) - n + 1, n):
            block = a[i : i + n]
            rms = math.sqrt(sum(x * x for x in block) / n) / 32768
            db.append(20 * math.log10(rms) if rms > 1e-6 else -120.0)
        _energy_cache[(s, v)] = db
        if len(_energy_cache) > 64:
            _energy_cache.pop(next(iter(_energy_cache)))
    return _energy_cache[(s, v)]


def mean_db(db, t0, t1):
    i0, i1 = max(0, int(t0 / FRAME)), min(len(db), max(int(t1 / FRAME), int(t0 / FRAME) + 1))
    if i1 <= i0:
        return -120.0
    lin = [10 ** (x / 20) for x in db[i0:i1]]
    m = math.sqrt(sum(x * x for x in lin) / len(lin))
    return 20 * math.log10(m) if m > 1e-6 else -120.0


def energy_dip(db, t, radius=SNAP_RADIUS):
    """Instant of lowest energy around t (±radius)."""
    i0, i1 = max(0, int((t - radius) / FRAME)), min(len(db), int((t + radius) / FRAME) + 1)
    if i1 <= i0:
        return t
    i = min(range(i0, i1), key=lambda k: (db[k], abs(k * FRAME - t)))
    return i * FRAME + FRAME / 2


def measure(c):
    """Acoustic measurements of an occurrence: snapped bounds, pauses before / after, trimmed silences.

    In this timing, a breathing silence is counted in the segment of the word before it:
    a pause after the word therefore shows as a silent segment end."""
    db = energy(c["s"], c["v"])
    d, f = c["debut"] / 1000, c["fin"] / 1000
    if not c["premier"]:
        d = energy_dip(db, d)
    if not c["dernier"]:
        f = energy_dip(db, f)
    f = min(f, len(db) * FRAME)
    level = mean_db(db, d, f)
    timing_end = f
    if c["dernier"]:
        # In ~8 % of the verses, the timing stops the last word too early (stretched final
        # vowel): extend by 1.5 s at most, then trim the silence. If the sound goes on
        # beyond that, keep the timing's end (case reported as doubtful).
        f_max = min(len(db) * FRAME, f + MAX_EXTENSION)
        if f_max < len(db) * FRAME and mean_db(db, f_max - 0.1, f_max) > level - 30:
            c["fin_incertaine"] = True
        else:
            f = f_max
    pause_before = c["premier"] or mean_db(db, d - 0.08, d) < level - 15
    pause_after = c["dernier"] or mean_db(db, f - 0.08, f) < level - 15
    # Trim the silences at the start and end of the segment (threshold: 30 dB below the word level)
    i0, i1 = int(d / FRAME), max(int(d / FRAME) + 1, int(f / FRAME))
    voiced = [i for i in range(i0, min(i1, len(db))) if db[i] > level - 30]
    if voiced:
        d2, f2 = voiced[0] * FRAME, (voiced[-1] + 1) * FRAME
        if d2 - d > 0.03:
            d, pause_before = d2, pause_before or d2 - d > 0.08
        if f - f2 > 0.03:
            f, pause_after = f2, pause_after or f - f2 > 0.08
    # The keys stay in French: they are cached in build/audio/mots_selection.json.
    c.update(
        t0=d,
        t1=f,
        niveau_db=round(level, 1),
        prolonge_ms=max(0, round((f - timing_end) * 1000)),
        chute_fin_db=round(level - mean_db(db, f - 0.04, f), 1),
        chute_debut_db=round(level - mean_db(db, d, d + 0.04), 1),
        pause_avant=pause_before,
        pause_apres=pause_after,
        duree_fichier=len(db) * FRAME,
    )
    return c


def candidates():
    con = sqlite3.connect(DATABASE)
    lemmas = {
        i: (a, cat, meaning)
        for i, a, cat, meaning in con.execute(
            "SELECT id, arabe, categorie, sens FROM lemme WHERE palier IS NOT NULL ORDER BY id"
        )
    }
    m = json.loads((AUDIO_BUILD / "minutage_alafasy.json").read_text(encoding="utf-8"))
    word_counts = {
        (s, v): n for s, v, n in con.execute("SELECT sourate, verset, max(position) FROM mot GROUP BY sourate, verset")
    }
    by_lemma = defaultdict(list)
    for s, v, p, form, parts in con.execute("SELECT sourate, verset, position, forme, morceaux FROM mot"):
        pieces = json.loads(parts)
        main_parts = [x for x in pieces if x[1] == "mot"]
        for piece in main_parts:
            lid = piece[3]
            if lid not in lemmas:
                continue
            others = [x for x in pieces if x is not piece]
            if not others:
                level = 0
            elif all(x[1] == "prefixe" and (x[2] or "").startswith("ال|") for x in others):
                level = 1
            else:
                level = 2
            _, _, segs = m["sourates"][str(s)]["versets"][v - 1]
            seg = next((x for x in segs if x[0] == p and len(x) == 3), None)
            if seg is None:
                continue
            by_lemma[lid].append(
                {
                    "lemme": lid,
                    "s": s,
                    "v": v,
                    "p": p,
                    "forme": form,
                    "meme_forme": same_form(piece[0], lemmas[lid][0]),
                    "niveau": level,
                    "debut": seg[1],
                    "fin": seg[2],
                    "duree": seg[2] - seg[1],
                    "premier": seg is segs[0],
                    "dernier": seg is segs[-1] and p == word_counts[(s, v)],
                }
            )
    return lemmas, by_lemma


def choose(lid, arabic, occ):
    """Returns the chosen occurrence, or None if the word has no clean clip."""
    if arabic.startswith("ـ"):  # attached pronoun: never pronounced alone
        return None
    if not occ:
        return None
    occ = [o for o in occ if o["meme_forme"]] or occ
    best_level = min(o["niveau"] for o in occ)
    occ = [o for o in occ if o["niveau"] == best_level]
    typical = median(o["duree"] for o in occ)

    def sort_key(o):
        out_of_range = not (SHORT_MS + 50 <= o["duree"] <= 2500)
        # at almost equal duration (100 ms steps), an already downloaded verse saves a download
        downloaded = (VERSES_DIR / f"{o['s']:03d}{o['v']:03d}.mp3").exists()
        # « yawman » at the end of a verse is said « yawmâ »: the other endings are closer to the base word.
        long_ending = "\u064b" in o["forme"][-3:]
        return (
            long_ending,
            not o["dernier"],
            out_of_range,
            round(abs(o["duree"] - typical) / 100),
            not downloaded,
            o["s"],
            o["v"],
        )

    occ.sort(key=sort_key)
    if occ[0]["dernier"]:
        return measure(occ[0])
    # No end of verse: listen to the best ones and prefer a real pause after the word
    measured = [measure(o) for o in occ[:LISTEN_COUNT]]
    measured.sort(key=lambda o: (not o["pause_apres"], not o["pause_avant"], -o["chute_fin_db"] - o["chute_debut_db"]))
    return measured[0]


def context_range(segs, i, pause_after):
    """Indexes of the first and last segments of the clip of the word `segs[i]` ([position, start_ms, end_ms])."""
    first = max(0, i - WORDS_BEFORE)
    while first < i - 1 and segs[i][1] - segs[first][1] > MAX_BEFORE_MS:
        first += 1
    last = i if pause_after or i + 1 >= len(segs) else i + 1
    return first, last


def clip_bounds(c, segs, word_count):
    """The bounds of the clip in the verse file, with its fades, and those of the word in the clip (seconds)."""
    i = next(k for k, x in enumerate(segs) if x[0] == c["p"])
    first, last = context_range(segs, i, c["pause_apres"])

    def neighbour(k):
        return measure(
            {
                "s": c["s"],
                "v": c["v"],
                "debut": segs[k][1],
                "fin": segs[k][2],
                "premier": k == 0,
                "dernier": k == len(segs) - 1 and segs[k][-1 if len(segs[k]) == 4 else 0] == word_count,
            }
        )

    a = c if first == i else neighbour(first)
    b = c if last == i else neighbour(last)
    t0 = max(0.0, a["t0"] - (EDGE_MARGIN if a["pause_avant"] else INNER_MARGIN))
    t1 = min(c["duree_fichier"], b["t1"] + (EDGE_MARGIN if b["pause_apres"] else INNER_MARGIN))
    word_start = max(t0, c["t0"] - (EDGE_MARGIN if c["pause_avant"] else INNER_MARGIN))
    word_end = min(t1, c["t1"] + (EDGE_MARGIN if c["pause_apres"] else INNER_MARGIN))
    return {
        "t0": t0,
        "t1": t1,
        "fade_in": FADE if a["pause_avant"] else FLOWING_FADE_IN,
        "fade_out": FADE if b["pause_apres"] else FLOWING_FADE_OUT,
        "word": (word_start - t0, word_end - t0),
        "before": i - first,
        "after": last - i,
    }


def encode(c, clip, dest):
    t0, t1 = clip["t0"], clip["t1"]
    normalize_encode(
        verse_audio(c["s"], c["v"]),
        f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS",
        dest,
        t1 - t0,
        fade=clip["fade_in"],
        fade_out=clip["fade_out"],
    )


def main():
    lemmas, by_lemma = candidates()
    selection_path = AUDIO_BUILD / "mots_selection.json"
    previous = {}
    if selection_path.exists() and not FORCE:
        previous = {int(k): v for k, v in json.loads(selection_path.read_text(encoding="utf-8")).items()}
    selection, ignored, doubtful = {}, [], []
    if LIMIT:
        lemmas = dict(list(lemmas.items())[:LIMIT])
    timings = json.loads((AUDIO_BUILD / "minutage_alafasy.json").read_text(encoding="utf-8"))["sourates"]
    con = sqlite3.connect(DATABASE)
    word_counts = {
        (s, v): n for s, v, n in con.execute("SELECT sourate, verset, max(position) FROM mot GROUP BY sourate, verset")
    }
    details, jobs = {}, []
    pool = ThreadPoolExecutor(ENCODERS)
    for n, (lid, (arabic, cat, meaning)) in enumerate(lemmas.items(), 1):
        dest = PACK / f"{lid}.mp3"
        if n % 100 == 0:
            print(f"{n}/{len(lemmas)}", flush=True)
        # The occurrences already chosen are kept (--force chooses them again).
        c = previous.get(lid)
        if c is None:
            c = choose(lid, arabic, by_lemma.get(lid, []))
            if c is None:
                reason = "pronom collé, jamais seul" if arabic.startswith("ـ") else "aucune occurrence minutée"
                ignored.append((lid, arabic, cat, reason))
                continue
        clip = clip_bounds(c, timings[str(c["s"])]["versets"][c["v"] - 1][2], word_counts[(c["s"], c["v"])])
        single, spoken = PACK / f"{lid}-seul.mp3", cached(c["s"], c["v"], c["p"])
        if spoken.exists() and (FORCE or not single.exists()):
            PACK.mkdir(parents=True, exist_ok=True)
            single.write_bytes(spoken.read_bytes())
        # The energies are measured here, one verse at a time; only the encoding runs in parallel.
        if FORCE or not dest.exists():
            jobs.append(pool.submit(encode, c, clip, dest))
        c["duree_extrait_ms"] = round((clip["t1"] - clip["t0"]) * 1000)
        c["mots_avant"], c["mots_apres"] = clip["before"], clip["after"]
        # French keys: read by the app.
        details[str(lid)] = {"mot_debut_ms": round(clip["word"][0] * 1000), "mot_fin_ms": round(clip["word"][1] * 1000)}
        selection[lid] = c
        reasons = []
        sound_ms = round((c["t1"] - c["t0"]) * 1000)
        if sound_ms < SHORT_MS:
            reasons.append("très court")
        if sound_ms > LONG_MS:
            reasons.append("très long (voyelle étirée)")
        if not c["pause_apres"]:
            reasons.append("pas en fin de verset, enchaîné au mot suivant")
        if c.get("fin_incertaine"):
            reasons.append("fin du mot incertaine (le son continue après le minutage)")
        if not c["meme_forme"]:
            reasons.append("autre forme que le mot de la carte")
        if c["niveau"] == 2:
            reasons.append("morceaux collés")
        if c["chute_fin_db"] < 6 and not c["pause_apres"]:
            reasons.append("coupé en plein son")
        if reasons:
            # Listening priority: 1 = likely defect, 2 = cut in mid-sound, 3 = simply run on
            serious = ("très court", "très long", "fin du mot incertaine", "morceaux collés")
            priority = (
                1 if any(r.startswith(serious) for r in reasons) else (2 if "coupé en plein son" in reasons else 3)
            )
            doubtful.append(
                (
                    priority,
                    lid,
                    arabic,
                    meaning,
                    f"{c['s']}:{c['v']}:{c['p']}",
                    c["forme"],
                    sound_ms,
                    " ; ".join(reasons),
                    VERSE_URL.format(s=c["s"], v=c["v"]),
                )
            )
    for job in jobs:
        job.result()  # an error in an encoding stops everything
    pool.shutdown()
    selection_path.write_text(json.dumps(selection, ensure_ascii=False), encoding="utf-8")
    # Clips of words no longer chosen are removed from the pack
    for p in PACK.glob("*.mp3"):
        if int(p.stem.removesuffix("-seul")) not in selection:
            p.unlink()

    with open(AUDIO_BUILD / "mots_selection.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(
            [
                "lemme_id",
                "arabe",
                "occurrence",
                "forme",
                "niveau",
                "fin_de_verset",
                "pause_apres",
                "duree_segment_ms",
                "duree_extrait_ms",
                "fichier",
            ]
        )
        for lid, c in selection.items():
            w.writerow(
                [
                    lid,
                    lemmas[lid][0],
                    f"{c['s']}:{c['v']}:{c['p']}",
                    c["forme"],
                    c["niveau"],
                    int(c["dernier"]),
                    int(c["pause_apres"]),
                    c["duree"],
                    c["duree_extrait_ms"],
                    f"mots/{lid}.mp3",
                ]
            )
    with open(AUDIO_BUILD / "mots_douteux.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(
            [
                "priorite",
                "lemme_id",
                "arabe",
                "sens",
                "occurrence",
                "forme",
                "duree_son_ms",
                "raisons",
                "verset_complet",
                "fichier",
            ]
        )
        w.writerows(sorted((*d, f"mots/{d[1]}.mp3") for d in doubtful))
    with open(AUDIO_BUILD / "mots_ignores.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(["lemme_id", "arabe", "categorie", "raison"])
        w.writerows(ignored)

    manifest = write_pack(
        PACK,
        "mots",
        VERSION,
        AUDIO_BUILD / "packs" / "pack-mots-v3.zip",
        {
            "recitateur": "Mishary Rashid Alafasy",
            "mots_seuls": "QuranHive (Hugging Face, CC BY 4.0)",
            "source": "EveryAyah (Alafasy_128kbps), découpé avec le minutage de quran.com",
            "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS",
            "contexte": "2 mots avant, 1 mot après ; mot_debut_ms et mot_fin_ms situent le mot dans l'extrait",
        },
        details,
    )
    print(f"Extraits : {len(selection)} / {len(lemmas)} ; ignorés : {len(ignored)} ; douteux : {len(doubtful)}")
    print(f"Pack : {manifest['taille_totale'] / 1e6:.1f} Mo")
    levels = defaultdict(int)
    for c in selection.values():
        levels[(c["niveau"], c["dernier"], c["pause_apres"])] += 1
    print("(niveau, fin de verset, pause après) :", dict(sorted(levels.items())))


if __name__ == "__main__":
    main()
