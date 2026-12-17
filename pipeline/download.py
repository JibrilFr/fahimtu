"""Downloads the public sources of phase 0 into sources/.

Usage: python pipeline/download.py [--force]

Files already present are not downloaded again (unless --force).
A manifest (sources/manifeste.json) keeps, for each file, its address,
its download date and its SHA-256 hash.

The QUL word-by-word translations require a free account: they are downloaded
by hand (see pipeline/README.md). This script only checks that they are there.

Downloads go through curl (present on Windows 10 and later): the Python of
some machines rejects these sites' certificates.

The folder names in sources/ stay in French: they hold files already downloaded.
"""

import hashlib
import json
import re
import subprocess
import sys
import time
import urllib.parse
from datetime import UTC, datetime
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SOURCES = ROOT / "sources"
UA = "fahimtu/0.1 (projet open source, script de preparation des donnees)"
FORCE = "--force" in sys.argv

QURANENC = ["french_hameedullah", "french_rashid", "french_montada", "french_mokhtasar"]
KAZIMIRSKI = ["dictionnairearab01bibeuoft", "dictionnairearab02bibeuoft"]
QUL_MD5 = {
    "french-wbw-translation.json.zip": "29349d71945d9d0c3876ca438bcc878b",
    "english-wbw-translation.json.zip": "23318878f6b9824c939087131b38d7df",
}

manifest_path = SOURCES / "manifeste.json"
manifest = json.loads(manifest_path.read_text(encoding="utf-8")) if manifest_path.exists() else {}


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for block in iter(lambda: f.read(1 << 20), b""):
            h.update(block)
    return h.hexdigest()


def curl(url, dest=None):
    """Downloads url to dest (or returns the text if dest is None)."""
    cmd = ["curl", "-sSL", "--fail", "--retry", "3", "-A", UA, url]
    if dest:
        dest.parent.mkdir(parents=True, exist_ok=True)
        cmd[1:1] = ["-o", str(dest)]
        subprocess.run(cmd, check=True)
        return None
    return subprocess.run(cmd, check=True, capture_output=True).stdout.decode("utf-8")


def record(dest, url):
    manifest[str(dest.relative_to(SOURCES)).replace("\\", "/")] = {
        "url": url,
        "date": datetime.now(UTC).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sha256": sha256(dest),
    }


def fetch_file(url, dest):
    if dest.exists() and not FORCE:
        print(f"  déjà là : {dest.relative_to(ROOT)}")
        return
    print(f"  télécharge : {dest.relative_to(ROOT)}")
    curl(url, dest)
    record(dest, url)


def morphology():
    print("Morphologie du Coran (Quranic Arabic Corpus, version corrigée mustafa0x)")
    fetch_file(
        "https://raw.githubusercontent.com/mustafa0x/quran-morphology/master/quran-morphology.txt",
        SOURCES / "morphologie" / "quran-morphology.txt",
    )


def tanzil():
    print("Texte du Coran, écriture othmanienne (Tanzil)")
    fetch_file(
        "https://tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt-2&agree=true",
        SOURCES / "tanzil" / "quran-uthmani.txt",
    )


def quranenc():
    print("Traductions françaises (QuranEnc)")
    for key in QURANENC:
        dest = SOURCES / "quranenc" / f"{key}.json"
        if dest.exists() and not FORCE:
            print(f"  déjà là : {dest.relative_to(ROOT)}")
            continue
        print(f"  télécharge : {key} (114 sourates)")
        verses = []
        for s in range(1, 115):
            url = f"https://quranenc.com/api/v1/translation/sura/{key}/{s}"
            verses += json.loads(curl(url))["result"]
            time.sleep(0.3)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(json.dumps(verses, ensure_ascii=False), encoding="utf-8")
        record(dest, f"https://quranenc.com/api/v1/translation/sura/{key}/{{1..114}}")


def kazimirski():
    print("Dictionnaire Kazimirski, texte numérisé (archive.org)")
    for ident in KAZIMIRSKI:
        for suffix in ["_hocr_searchtext.txt.gz", "_hocr_pageindex.json.gz"]:
            fetch_file(
                f"https://archive.org/download/{ident}/{ident}{suffix}", SOURCES / "kazimirski" / f"{ident}{suffix}"
            )


def almanac():
    print("Index des pages de Kazimirski par racine (Arabic Almanac)")
    fetch_file(
        "https://raw.githubusercontent.com/ejtaal/mr/master/mawrid-configs.js",
        SOURCES / "almanac" / "mawrid-configs.js",
    )


def wiki_api(params):
    q = urllib.parse.urlencode({"format": "json", "formatversion": "2", **params})
    return json.loads(curl("https://fr.wiktionary.org/w/api.php?" + q))


def wiktionary():
    print("Sens des racines arabes (Wiktionnaire français)")
    dest = SOURCES / "wiktionnaire" / "racines.json"
    if dest.exists() and not FORCE:
        print(f"  déjà là : {dest.relative_to(ROOT)}")
        return
    # 1. all the "Racine:arabe/…" pages
    titles, cont = [], {}
    while True:
        d = wiki_api(
            {
                "action": "query",
                "list": "allpages",
                "apnamespace": "118",
                "apprefix": "arabe/",
                "aplimit": "500",
                **cont,
            }
        )
        titles += [p["title"] for p in d["query"]["allpages"]]
        if "continue" not in d:
            break
        cont = {"apcontinue": d["continue"]["apcontinue"]}
        time.sleep(1)

    def contents(title_list):
        res = {}
        for i in range(0, len(title_list), 50):
            d = wiki_api(
                {
                    "action": "query",
                    "prop": "revisions",
                    "rvprop": "content",
                    "rvslots": "main",
                    "titles": "|".join(title_list[i : i + 50]),
                }
            )
            for p in d["query"]["pages"]:
                if "revisions" in p:
                    res[p["title"]] = p["revisions"][0]["slots"]["main"]["content"]
            time.sleep(1)
        return res

    pages = contents(titles)
    # 2. the template of each root (e.g. Modèle:ar-ktb), which carries the meaning
    template_of = {}
    for title, text in pages.items():
        m = re.search(r"\{\{ar-racine/page\|(ar-[^}|]+)\}\}", text) or re.search(r"\{\{(ar-[^}|]+)\|\*\*\*\}\}", text)
        if m:
            template_of[title] = m.group(1)
    templates = contents(sorted({"Modèle:" + m for m in template_of.values()}))
    output = []
    for title, template in sorted(template_of.items()):
        output.append(
            {
                "racine": title.split("/", 1)[1],
                "page": title,
                "modele": template,
                "texte_page": pages[title],
                "texte_modele": templates.get("Modèle:" + template, ""),
            }
        )
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(json.dumps(output, ensure_ascii=False, indent=1), encoding="utf-8")
    record(dest, "https://fr.wiktionary.org/w/api.php (pages Racine:arabe/* et leurs modèles)")
    print(f"  {len(output)} racines")


def qul():
    print("Mots à mots QUL (téléchargement manuel, compte gratuit)")
    for name, md5 in QUL_MD5.items():
        p = SOURCES / "qul" / name
        if not p.exists():
            print(f"  MANQUANT : sources/qul/{name} (voir pipeline/README.md)")
            continue
        ok = hashlib.md5(p.read_bytes()).hexdigest() == md5
        print(f"  {'ok' if ok else 'EMPREINTE DIFFÉRENTE'} : sources/qul/{name}")
        if str(p.relative_to(SOURCES)).replace("\\", "/") not in manifest:
            record(p, "https://qul.tarteel.ai/resources/translation/ (téléchargement manuel)")


if __name__ == "__main__":
    for step in (morphology, tanzil, quranenc, kazimirski, almanac, wiktionary, qul):
        step()
        manifest_path.parent.mkdir(parents=True, exist_ok=True)
        manifest_path.write_text(json.dumps(manifest, ensure_ascii=False, indent=1), encoding="utf-8")
    print("Terminé.")
