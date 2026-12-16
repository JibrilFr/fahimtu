"""Outils communs aux scripts audio : chemins, téléchargements (curl), ffmpeg, manifestes."""
import hashlib
import json
import subprocess
import sys
import time
import zipfile
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent.parent
SOURCES_AUDIO = RACINE / "sources" / "audio"
BUILD_AUDIO = RACINE / "build" / "audio"
BASE = RACINE / "build" / "fahimtu.sqlite"

# User-Agent générique, sans information personnelle
UA = "fahimtu/0.1 (projet open source, preparation audio)"
PAUSE = 0.3  # secondes entre deux téléchargements, pour ménager les sites

if hasattr(sys.stdout, "reconfigure"):
    sys.stdout.reconfigure(encoding="utf-8")


def curl(url, dest=None, pause=PAUSE):
    """Télécharge url vers dest (fichier temporaire puis renommage), ou renvoie le texte."""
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
    """Lit un JSON déjà téléchargé, sinon le télécharge (idempotent)."""
    dest = Path(dest)
    if not dest.exists():
        texte = curl(url)
        json.loads(texte)  # vérifie avant d'écrire
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(texte, encoding="utf-8")
    return json.loads(dest.read_text(encoding="utf-8"))


def ffmpeg(*args):
    """Lance ffmpeg (silencieux) et renvoie sa sortie d'erreur (où ffmpeg écrit ses mesures)."""
    r = subprocess.run(["ffmpeg", "-hide_banner", "-nostdin", "-y", *map(str, args)],
                       capture_output=True)
    sortie = r.stderr.decode("utf-8", "replace")
    if r.returncode != 0:
        raise RuntimeError(f"ffmpeg a échoué : {' '.join(map(str, args))}\n{sortie[-1500:]}")
    return sortie


def duree(path):
    r = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration",
                        "-of", "csv=p=0", str(path)], capture_output=True, check=True)
    return float(r.stdout.decode().strip())


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for bloc in iter(lambda: f.read(1 << 20), b""):
            h.update(bloc)
    return h.hexdigest()


def ecrire_pack(dossier, nom_pack, version, zip_path, extra=None):
    """Écrit manifest.json (version, fichiers, tailles, SHA-256) et le zip du pack."""
    dossier = Path(dossier)
    fichiers = sorted(p for p in dossier.rglob("*.mp3"))
    liste = [{"fichier": p.relative_to(dossier.parent).as_posix(),
              "taille": p.stat().st_size, "sha256": sha256(p)} for p in fichiers]
    manifeste = {"pack": nom_pack, "version": version,
                 "nombre": len(liste), "taille_totale": sum(f["taille"] for f in liste),
                 **(extra or {}), "fichiers": liste}
    (dossier / "manifest.json").write_text(json.dumps(manifeste, ensure_ascii=False, indent=1),
                                           encoding="utf-8")
    zip_path = Path(zip_path)
    zip_path.parent.mkdir(parents=True, exist_ok=True)
    # Les MP3 sont déjà compressés : on les range sans recompresser (ZIP_STORED)
    with zipfile.ZipFile(zip_path, "w", zipfile.ZIP_STORED) as z:
        z.write(dossier / "manifest.json", f"{dossier.name}/manifest.json")
        for p in fichiers:
            z.write(p, p.relative_to(dossier.parent).as_posix())
    return manifeste
