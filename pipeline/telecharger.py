"""Télécharge les sources publiques de la phase 0 dans sources/.

Usage : python pipeline/telecharger.py [--force]

Les fichiers déjà présents ne sont pas retéléchargés (sauf --force).
Un manifeste (sources/manifeste.json) garde pour chaque fichier son adresse,
sa date de téléchargement et son empreinte SHA-256.

Les mots à mots de QUL demandent un compte gratuit : ils se téléchargent à la
main (voir pipeline/README.md). Ce script vérifie seulement leur présence.

Les téléchargements passent par curl (présent sur Windows 10 et plus) : le
Python de certaines machines refuse les certificats de ces sites.
"""
import hashlib
import json
import subprocess
import sys
import time
import urllib.parse
from datetime import datetime, timezone
from pathlib import Path

RACINE = Path(__file__).resolve().parent.parent
SOURCES = RACINE / "sources"
UA = "fahimtu/0.1 (projet open source, script de preparation des donnees)"
FORCE = "--force" in sys.argv

QURANENC = ["french_hameedullah", "french_rashid", "french_montada", "french_mokhtasar"]
KAZIMIRSKI = ["dictionnairearab01bibeuoft", "dictionnairearab02bibeuoft"]
QUL_MD5 = {
    "french-wbw-translation.json.zip": "29349d71945d9d0c3876ca438bcc878b",
    "english-wbw-translation.json.zip": "23318878f6b9824c939087131b38d7df",
}

manifeste_path = SOURCES / "manifeste.json"
manifeste = json.loads(manifeste_path.read_text(encoding="utf-8")) if manifeste_path.exists() else {}


def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for bloc in iter(lambda: f.read(1 << 20), b""):
            h.update(bloc)
    return h.hexdigest()


def curl(url, dest=None):
    """Télécharge url vers dest (ou renvoie le texte si dest est None)."""
    cmd = ["curl", "-sSL", "--fail", "--retry", "3", "-A", UA, url]
    if dest:
        dest.parent.mkdir(parents=True, exist_ok=True)
        cmd[1:1] = ["-o", str(dest)]
        subprocess.run(cmd, check=True)
        return None
    return subprocess.run(cmd, check=True, capture_output=True).stdout.decode("utf-8")


def noter(dest, url):
    manifeste[str(dest.relative_to(SOURCES)).replace("\\", "/")] = {
        "url": url,
        "date": datetime.now(timezone.utc).strftime("%Y-%m-%dT%H:%M:%SZ"),
        "sha256": sha256(dest),
    }


def fichier(url, dest):
    if dest.exists() and not FORCE:
        print(f"  déjà là : {dest.relative_to(RACINE)}")
        return
    print(f"  télécharge : {dest.relative_to(RACINE)}")
    curl(url, dest)
    noter(dest, url)


def morphologie():
    print("Morphologie du Coran (Quranic Arabic Corpus, version corrigée mustafa0x)")
    fichier("https://raw.githubusercontent.com/mustafa0x/quran-morphology/master/quran-morphology.txt",
            SOURCES / "morphologie" / "quran-morphology.txt")


def tanzil():
    print("Texte du Coran, écriture othmanienne (Tanzil)")
    fichier("https://tanzil.net/pub/download/index.php?quranType=uthmani&outType=txt-2&agree=true",
            SOURCES / "tanzil" / "quran-uthmani.txt")


def quranenc():
    print("Traductions françaises (QuranEnc)")
    for cle in QURANENC:
        dest = SOURCES / "quranenc" / f"{cle}.json"
        if dest.exists() and not FORCE:
            print(f"  déjà là : {dest.relative_to(RACINE)}")
            continue
        print(f"  télécharge : {cle} (114 sourates)")
        versets = []
        for s in range(1, 115):
            url = f"https://quranenc.com/api/v1/translation/sura/{cle}/{s}"
            versets += json.loads(curl(url))["result"]
            time.sleep(0.3)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(json.dumps(versets, ensure_ascii=False), encoding="utf-8")
        noter(dest, f"https://quranenc.com/api/v1/translation/sura/{cle}/{{1..114}}")


def kazimirski():
    print("Dictionnaire Kazimirski, texte numérisé (archive.org)")
    for ident in KAZIMIRSKI:
        for suffixe in ["_hocr_searchtext.txt.gz", "_hocr_pageindex.json.gz"]:
            fichier(f"https://archive.org/download/{ident}/{ident}{suffixe}",
                    SOURCES / "kazimirski" / f"{ident}{suffixe}")


def almanac():
    print("Index des pages de Kazimirski par racine (Arabic Almanac)")
    fichier("https://raw.githubusercontent.com/ejtaal/mr/master/mawrid-configs.js",
            SOURCES / "almanac" / "mawrid-configs.js")


def wiki_api(params):
    q = urllib.parse.urlencode({"format": "json", "formatversion": "2", **params})
    return json.loads(curl("https://fr.wiktionary.org/w/api.php?" + q))


def wiktionnaire():
    print("Sens des racines arabes (Wiktionnaire français)")
    dest = SOURCES / "wiktionnaire" / "racines.json"
    if dest.exists() and not FORCE:
        print(f"  déjà là : {dest.relative_to(RACINE)}")
        return
    # 1. toutes les pages « Racine:arabe/… »
    titres, suite = [], {}
    while True:
        d = wiki_api({"action": "query", "list": "allpages", "apnamespace": "118",
                      "apprefix": "arabe/", "aplimit": "500", **suite})
        titres += [p["title"] for p in d["query"]["allpages"]]
        if "continue" not in d:
            break
        suite = {"apcontinue": d["continue"]["apcontinue"]}
        time.sleep(1)

    def contenus(liste):
        res = {}
        for i in range(0, len(liste), 50):
            d = wiki_api({"action": "query", "prop": "revisions", "rvprop": "content",
                          "rvslots": "main", "titles": "|".join(liste[i:i + 50])})
            for p in d["query"]["pages"]:
                if "revisions" in p:
                    res[p["title"]] = p["revisions"][0]["slots"]["main"]["content"]
            time.sleep(1)
        return res

    pages = contenus(titres)
    # 2. le modèle de chaque racine (ex. Modèle:ar-ktb), qui porte le sens
    import re
    modele_de = {}
    for titre, texte in pages.items():
        m = re.search(r"\{\{ar-racine/page\|(ar-[^}|]+)\}\}", texte) or re.search(r"\{\{(ar-[^}|]+)\|\*\*\*\}\}", texte)
        if m:
            modele_de[titre] = m.group(1)
    modeles = contenus(sorted({"Modèle:" + m for m in modele_de.values()}))
    sortie = []
    for titre, modele in sorted(modele_de.items()):
        sortie.append({"racine": titre.split("/", 1)[1], "page": titre, "modele": modele,
                       "texte_page": pages[titre], "texte_modele": modeles.get("Modèle:" + modele, "")})
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_text(json.dumps(sortie, ensure_ascii=False, indent=1), encoding="utf-8")
    noter(dest, "https://fr.wiktionary.org/w/api.php (pages Racine:arabe/* et leurs modèles)")
    print(f"  {len(sortie)} racines")


def qul():
    print("Mots à mots QUL (téléchargement manuel, compte gratuit)")
    for nom, md5 in QUL_MD5.items():
        p = SOURCES / "qul" / nom
        if not p.exists():
            print(f"  MANQUANT : sources/qul/{nom} (voir pipeline/README.md)")
            continue
        ok = hashlib.md5(p.read_bytes()).hexdigest() == md5
        print(f"  {'ok' if ok else 'EMPREINTE DIFFÉRENTE'} : sources/qul/{nom}")
        if str(p.relative_to(SOURCES)).replace("\\", "/") not in manifeste:
            noter(p, "https://qul.tarteel.ai/resources/translation/ (téléchargement manuel)")


if __name__ == "__main__":
    for etape in (morphologie, tanzil, quranenc, kazimirski, almanac, wiktionnaire, qul):
        etape()
        manifeste_path.parent.mkdir(parents=True, exist_ok=True)
        manifeste_path.write_text(json.dumps(manifeste, ensure_ascii=False, indent=1), encoding="utf-8")
    print("Terminé.")
