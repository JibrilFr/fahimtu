"""« Alphabet » pack: the 84 sounds (28 letters × fatha / kasra / damma).

Usage: python pipeline/audio/pack_alphabet.py [--force] [--per-sound]

Source: Hugging Face dataset « Reinjin/Pelafalan_Huruf_Hijaiyah » (AFL-3.0 license),
recorded by students of the Pondok Tahfidz Yanbu'ul Qur'an (Kudus, Indonesia).
The dataset.zip file (~240 MB) goes into sources/audio/alphabet/ (SHA-256 hash checked),
then it is unzipped into sources/audio/alphabet/dataset/: 84 folders, ~106 takes each,
mono 16 kHz WAV, named « {student}_{label}[_n].wav ».

Automatic preselection (to be validated by ear):
- each take is measured in 10 ms frames: background noise (10th percentile), voiced part,
  voiced duration, signal-to-noise ratio, clipping, several separate sounds, sound cut at the edge;
- score = signal-to-noise ratio (capped at 45 dB) minus penalties (duration outside
  0.25–1.2 s, clipping, several sounds, cut sound, too quiet, duration far from the
  usual duration of this sound);
- by default, **the same voice is kept for the 84 sounds** when possible: the student whose
  best takes are the best on average and valid for the most sounds. For a sound where
  their take is not valid, the best take across all voices is used.
  --per-sound simply takes the best take of each sound.
Output: silences trimmed (50 ms kept before, 80 ms after), loudnorm -18 LUFS, 10 ms fade,
mono MP3 64 kb/s, named alphabet/{index:02d}_{vowel}.mp3 (vowel a / i / ou).

Outputs: build/audio/packs/alphabet/ + manifest.json, build/audio/packs/pack-alphabet-v1.zip,
build/audio/alphabet_selection.csv.
The pack folder and file names, and the cached JSON keys, stay in French: the app and earlier builds use them.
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

from audio_common import AUDIO_BUILD, AUDIO_SOURCES, curl, normalize_encode, write_pack

FORCE = "--force" in sys.argv
PER_SOUND = "--per-sound" in sys.argv
VERSION = "1"
URL_ZIP = "https://huggingface.co/datasets/Reinjin/Pelafalan_Huruf_Hijaiyah/resolve/main/dataset.zip"
SHA256_ZIP = "1d04802682ac6c0b1e36373de6254e506ec69998ebbe31e538d2b7743c218585"
ZIP = AUDIO_SOURCES / "alphabet" / "dataset.zip"
DATASET_DIR = AUDIO_SOURCES / "alphabet" / "dataset"
PACK = AUDIO_BUILD / "packs" / "alphabet"
FRAME = 0.010

# Dataset label (Indonesian transliteration) -> (rank in the traditional order, letter, name)
LETTERS = {
    "alif": (1, "ا", "alif"),  # with a vowel, it is actually the hamza: أَ إِ أُ
    "ba": (2, "ب", "bâ'"),
    "ta": (3, "ت", "tâ'"),
    "tsa": (4, "ث", "thâ'"),  # "ts" = English th as in "think"
    "jim": (5, "ج", "jîm"),
    "hah": (6, "ح", "hâ' (ḥ)"),  # lowercase h = ح (the deep h); see "Ha" below
    "kha": (7, "خ", "khâ'"),
    "dal": (8, "د", "dâl"),
    "dzal": (9, "ذ", "dhâl"),  # "dz" = English th as in "this"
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
    "Ha": (26, "ه", "hâ' (h)"),  # uppercase H = ه (the light h); confirmed by the folder order (76-78)
    "waw": (27, "و", "wâw"),
    "ya": (28, "ي", "yâ'"),
}
VOWELS = {"fathah": ("a", "َ"), "kasroh": ("i", "ِ"), "dommah": ("ou", "ُ")}


def prepare():
    if not ZIP.exists():
        print("Télécharge dataset.zip (~240 Mo)…")
        curl(URL_ZIP, ZIP)
    h = hashlib.sha256()
    with open(ZIP, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    if h.hexdigest() != SHA256_ZIP:
        print("Attention : l'empreinte de dataset.zip a changé (nouvelle version du dataset ?)")
    if not DATASET_DIR.exists() or FORCE:
        with zipfile.ZipFile(ZIP) as z:
            for name in z.namelist():  # careful extraction: no absolute paths nor ".."
                if name.startswith("/") or ".." in name.split("/"):
                    raise ValueError(f"Chemin suspect dans le zip : {name}")
            z.extractall(DATASET_DIR)


def sounds():
    """List of the 84 folders: (folder, letter_key, vowel_key)."""
    items = []
    for d in sorted(DATASET_DIR.iterdir()):
        m = re.fullmatch(r"(\d+)\. (\w+?)_(fathah|kasroh|dommah)", d.name)
        if not m:
            continue
        key = m.group(2)
        if key not in LETTERS:
            raise ValueError(f"Étiquette inconnue : {d.name}")
        items.append((d, key, m.group(3)))
    assert len(items) == 84, len(items)
    return items


def analyze(path):
    """Measurements of a take (16-bit mono WAV)."""
    with wave.open(str(path)) as w:
        sr, n, ch, sample_width = w.getframerate(), w.getnframes(), w.getnchannels(), w.getsampwidth()
        raw = w.readframes(n)
    if sample_width != 2:
        return None
    a = array.array("h")
    a.frombytes(raw)
    if ch == 2:
        a = a[::2]
    t = int(sr * FRAME)
    db = []
    for i in range(0, len(a) - t + 1, t):
        block = a[i : i + t]
        rms = math.sqrt(sum(x * x for x in block) / t) / 32768
        db.append(20 * math.log10(rms) if rms > 1e-7 else -140.0)
    if len(db) < 10:
        return None
    noise = sorted(db)[len(db) // 10]
    top = max(db)
    threshold = max(noise + 10, top - 35)
    voiced = [i for i, x in enumerate(db) if x > threshold]
    # Group the voiced frames into sounds (gap < 150 ms)
    groups = []
    for i in voiced:
        if groups and i - groups[-1][1] <= 15:
            groups[-1][1] = i
        else:
            groups.append([i, i])
    # Small, very quiet groups (noises) do not count as a sound
    strong = [g for g in groups if g[1] - g[0] >= 4 and max(db[g[0] : g[1] + 1]) > top - 20]
    if not strong:
        strong = groups
    start, end = strong[0][0], strong[-1][1] + 1
    peak = max(abs(min(a)), abs(max(a))) / 32768
    voice = [db[i] for i in range(start, end)]
    return {
        "duree_fichier": len(a) / sr,
        "debut": start * FRAME,
        "fin": end * FRAME,
        "duree": (end - start) * FRAME,
        "bruit_db": round(noise, 1),
        "snr_db": round(10 * math.log10(sum(10 ** (x / 10) for x in voice) / len(voice)) - noise, 1),
        "crete_db": round(20 * math.log10(peak), 1) if peak > 0 else -140.0,
        "ecretage": sum(1 for x in a if x >= 32700 or x <= -32700),
        "plusieurs_sons": len(strong) > 1,
        "coupe_bord": start <= 1 or end >= len(db) - 1,
    }


def score_take(m, typical_duration):
    penalties = []
    if not 0.25 <= m["duree"] <= 1.2:
        penalties.append(("durée hors 0,25–1,2 s", 25))
    if m["ecretage"] > 2:
        penalties.append(("écrêté", 20))
    if m["plusieurs_sons"]:
        penalties.append(("plusieurs sons", 15))
    if m["coupe_bord"]:
        penalties.append(("coupé au bord", 10))
    if m["crete_db"] < -30:
        penalties.append(("trop faible", 10))
    deviation = abs(math.log(max(m["duree"], 0.05) / typical_duration))
    score = min(m["snr_db"], 45) - sum(p for _, p in penalties) - 8 * deviation
    return round(score, 1), [n for n, _ in penalties]


def main():
    prepare()
    cache_path = AUDIO_BUILD / "alphabet_mesures.json"
    cache = json.loads(cache_path.read_text(encoding="utf-8")) if cache_path.exists() and not FORCE else {}
    takes = {}  # (letter, vowel) -> list of takes
    for d, key, vowel in sounds():
        label = d.name.split(". ", 1)[1]
        items = []
        for f in sorted(d.glob("*.wav")):
            rel = f.relative_to(DATASET_DIR).as_posix()
            if rel not in cache:
                cache[rel] = analyze(f)
            m = cache[rel]
            if m is None:
                continue
            student = re.sub(rf"_{re.escape(label)}(_\d+)?$", "", f.stem).strip()
            items.append({"fichier": rel, "eleve": student, **m})
        typical = median(p["duree"] for p in items)
        for p in items:
            p["score"], p["defauts"] = score_take(p, typical)
        items.sort(key=lambda p: -p["score"])
        takes[(key, vowel)] = items
        print(f"  {d.name} : {len(items)} prises, meilleure {items[0]['score']}")
    AUDIO_BUILD.mkdir(parents=True, exist_ok=True)
    cache_path.write_text(json.dumps(cache), encoding="utf-8")

    # Choice of the common voice
    best = defaultdict(dict)  # student -> sound -> best take of this student
    for sound, items in takes.items():
        for p in items:
            if sound not in best[p["eleve"]]:  # the list is sorted: the first one is the best
                best[p["eleve"]][sound] = p

    def is_valid(p):
        return p is not None and not p["defauts"] and p["score"] >= 15

    ranking = sorted(
        best,
        key=lambda e: (
            -sum(is_valid(best[e].get(s)) for s in takes),
            -sum(best[e].get(s, {"score": 0})["score"] for s in takes) / len(takes),
        ),
    )
    voice = None if PER_SOUND else ranking[0]
    if voice:
        valid_count = sum(is_valid(best[voice].get(s)) for s in takes)
        print(f"Voix commune : {voice} ({valid_count}/84 sons valides)")
        print("Suivantes :", ", ".join(f"{e} ({sum(is_valid(best[e].get(s)) for s in takes)})" for e in ranking[1:6]))

    rows = []
    chosen = {}
    for (key, vowel), items in sorted(takes.items(), key=lambda x: (LETTERS[x[0][0]][0], list(VOWELS).index(x[0][1]))):
        p = best[voice].get((key, vowel)) if voice else None
        origin = "voix commune"
        if not is_valid(p):
            p, origin = items[0], "meilleure prise (toutes voix)"
        others = [x for x in items if x is not p][:2]
        rank, letter, name = LETTERS[key]
        v, sign = VOWELS[vowel]
        output = f"alphabet/{rank:02d}_{v}.mp3"
        chosen[output] = p
        rows.append(
            [
                f"{rank:02d}_{v}",
                letter + sign,
                name,
                v,
                output,
                p["fichier"],
                p["score"],
                round(p["duree"], 2),
                p["snr_db"],
                " ; ".join(p["defauts"]),
                origin,
                *(x for a in others for x in (a["fichier"], a["score"])),
                items[0]["fichier"],
                items[0]["score"],
            ]
        )

    with open(AUDIO_BUILD / "alphabet_selection.csv", "w", newline="", encoding="utf-8-sig") as f:
        w = csv.writer(f)
        w.writerow(
            [
                "son",
                "syllabe",
                "lettre",
                "voyelle",
                "fichier_pack",
                "prise_choisie",
                "score",
                "duree_s",
                "snr_db",
                "defauts",
                "origine",
                "suivante_1",
                "score_1",
                "suivante_2",
                "score_2",
                "meilleure_toutes_voix",
                "score_meilleure",
            ]
        )
        w.writerows(rows)

    encoded_path = AUDIO_BUILD / "alphabet_encodes.json"  # pack file -> encoded take
    encoded = json.loads(encoded_path.read_text(encoding="utf-8")) if encoded_path.exists() and not FORCE else {}
    for output, p in chosen.items():
        dest = PACK.parent / output
        if dest.exists() and encoded.get(output) == p["fichier"]:
            continue
        t0 = max(0.0, p["debut"] - 0.05)
        t1 = min(p["duree_fichier"], p["fin"] + 0.08)
        normalize_encode(
            DATASET_DIR / p["fichier"],
            f"atrim=start={t0:.3f}:end={t1:.3f},asetpts=PTS-STARTPTS",
            dest,
            t1 - t0,
            fade=0.010,
        )
        encoded[output] = p["fichier"]
    encoded_path.write_text(json.dumps(encoded, ensure_ascii=False, indent=1), encoding="utf-8")
    manifest = write_pack(
        PACK,
        "alphabet",
        VERSION,
        AUDIO_BUILD / "packs" / "pack-alphabet-v1.zip",
        {
            "source": "Hugging Face Reinjin/Pelafalan_Huruf_Hijaiyah (AFL-3.0)",
            "voix": voice or "meilleure prise par son",
            "format": "MP3 mono 64 kb/s, 44,1 kHz, -18 LUFS",
            "nommage": "{rang de la lettre dans l'ordre traditionnel, 01 = alif … 28 = yâ'}_{a|i|ou}.mp3",
        },
    )
    print(f"Pack alphabet : {manifest['nombre']} fichiers, {manifest['taille_totale'] / 1e6:.2f} Mo")


if __name__ == "__main__":
    main()
