"""Shared tools for the audio scripts: paths, downloads (curl), ffmpeg, manifests."""

import hashlib
import json
import subprocess
import sys
import time
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent.parent
AUDIO_SOURCES = ROOT / "sources" / "audio"
AUDIO_BUILD = ROOT / "build" / "audio"
DATABASE = ROOT / "build" / "fahimtu.sqlite"

# Generic User-Agent, without personal information
UA = "fahimtu/0.1 (projet open source, preparation audio)"
PAUSE = 0.3  # seconds between two downloads, to spare the sites

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")


def curl(url, dest=None, pause=PAUSE):
    """Downloads url to dest (temporary file then rename), or returns the text."""
    cmd = ["curl", "-sSL", "--fail", "--retry", "3", "--retry-delay", "2", "-A", UA, url]
    try:
        if dest is None:
            return subprocess.run(cmd, check=True, capture_output=True).stdout.decode("utf-8")
        dest = Path(dest)
        dest.parent.mkdir(parents=True, exist_ok=True)
        tmp = dest.with_name(dest.name + ".part")
        subprocess.run(cmd[:1] + ["-o", str(tmp)] + cmd[1:], check=True)
        tmp.replace(dest)
        return None
    finally:
        time.sleep(pause)


def json_cache(url, dest):
    """Reads an already downloaded JSON, otherwise downloads it (idempotent)."""
    dest = Path(dest)
    if not dest.exists():
        text = curl(url)
        json.loads(text)  # check before writing
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(text, encoding="utf-8")
    return json.loads(dest.read_text(encoding="utf-8"))


def ffmpeg(*args):
    """Runs ffmpeg (quietly) and returns its error output (where ffmpeg writes its measurements)."""
    r = subprocess.run(["ffmpeg", "-hide_banner", "-nostdin", "-y", *map(str, args)], capture_output=True)
    output = r.stderr.decode("utf-8", "replace")
    if r.returncode != 0:
        raise RuntimeError(f"ffmpeg a échoué : {' '.join(map(str, args))}\n{output[-1500:]}")
    return output


def duration(path):
    r = subprocess.run(
        ["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
        capture_output=True,
        check=True,
    )
    return float(r.stdout.decode().strip())


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def write_pack(folder, pack_name, version, zip_path, extra=None, details=None):
    """Writes manifest.json (version, files, sizes, SHA-256) and the pack zip.

    `details`: more keys for some files, by file name without extension.

    The manifest keys (French) are read by the app: never rename them."""
    folder = Path(folder)
    files = sorted(p for p in folder.rglob("*.mp3"))
    items = [
        {
            "fichier": p.relative_to(folder.parent).as_posix(),
            "taille": p.stat().st_size,
            "sha256": sha256(p),
            **(details or {}).get(p.stem, {}),
        }
        for p in files
    ]
    manifest = {
        "pack": pack_name,
        "version": version,
        "nombre": len(items),
        "taille_totale": sum(f["taille"] for f in items),
        **(extra or {}),
        "fichiers": items,
    }
    (folder / "manifest.json").write_text(json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")
    zip_path = Path(zip_path)
    zip_path.parent.mkdir(parents=True, exist_ok=True)
    # MP3 files are already compressed: store them without recompressing (ZIP_STORED)
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_STORED) as z:
        z.write(folder / "manifest.json", f"{folder.name}/manifest.json")
        for p in files:
            z.write(p, p.relative_to(folder.parent).as_posix())
    return manifest


def normalize_encode(src, cut_filter, dest, duration_s, target=-18, fade=0.015, bitrate="64k", sr=44100, fade_out=None):
    """Cuts (ffmpeg filter `cut_filter`), normalizes and encodes to mono MP3.

    Normalization: two-pass loudnorm (target in LUFS); for clips too short for the
    loudnorm measurement (< 0.4 s), mean volume brought to target - 1 dB, peak <= -2 dB.
    Fade in of `fade` seconds, fade out of `fade_out` seconds (by default, the same)."""
    fade_out = fade if fade_out is None else fade_out
    output = ffmpeg(
        "-i",
        src,
        "-af",
        f"{cut_filter},volumedetect,loudnorm=I={target}:TP=-2:LRA=11:print_format=json",
        "-f",
        "null",
        "-",
    )
    measure = json.loads(output[output.rindex("{") : output.rindex("}") + 1])
    if float(measure["input_i"]) > -70:
        norm = (
            f"loudnorm=I={target}:TP=-2:LRA=11:linear=true:"
            f"measured_I={measure['input_i']}:measured_TP={measure['input_tp']}:"
            f"measured_LRA={measure['input_lra']}:measured_thresh={measure['input_thresh']}:"
            f"offset={measure['target_offset']}"
        )
    else:
        mean = float(output.split("mean_volume:")[1].split("dB")[0])
        peak = float(output.split("max_volume:")[1].split("dB")[0])
        norm = f"volume={min(target - 1 - mean, -2 - peak):.1f}dB"
    fades = f"afade=t=in:d={fade},afade=t=out:st={max(0.0, duration_s - fade_out):.3f}:d={fade_out}"
    Path(dest).parent.mkdir(parents=True, exist_ok=True)
    ffmpeg(
        "-i",
        src,
        "-af",
        f"{cut_filter},{norm},aresample={sr},{fades}",
        "-ac",
        "1",
        "-c:a",
        "libmp3lame",
        "-b:a",
        bitrate,
        "-map_metadata",
        "-1",
        dest,
    )
