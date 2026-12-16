"""Minutage mot par mot des autres récitateurs (Al-Husary, Al-Minshawi, Abdul Basit).

Même source et même format que `minutage.py` (Alafasy) : API publique de quran.com v4,
temps relatifs au fichier MP3 de chaque verset. Le rapport `build/audio/RAPPORT.md` a vérifié que ces fichiers
sont identiques à ceux d'EveryAyah que l'appli lit (même empreinte SHA-256).

    python pipeline/audio/minutage_autres.py

Produit `build/audio/minutage_{nom}.json`, lu par `pipeline/construire.py`.
"""
import json
import subprocess
import time
from pathlib import Path

RACINE = Path(__file__).resolve().parents[2]
BRUT = RACINE / "sources" / "audio" / "qurancom"
SORTIE = RACINE / "build" / "audio"
API = "https://api.quran.com/api/v4"

# id quran.com → (nom court, dossier EveryAyah dont le fichier est identique)
RECITATEURS = {
    6: ("husary", "Husary_64kbps"),
    9: ("minshawi", "Minshawy_Murattal_128kbps"),
    2: ("abdul_basit", "Abdul_Basit_Murattal_192kbps"),
}


def telecharger(url: str) -> str:
    r = subprocess.run(["curl", "-sSfL", "-A", "Mozilla/5.0 (preparation de donnees)", url], capture_output=True, check=True)
    return r.stdout.decode("utf-8")


def versets(id_rec: int, s: int):
    dest = BRUT / f"verset_{id_rec}" / f"{s:03d}.json"
    if not dest.exists():
        texte = telecharger(f"{API}/recitations/{id_rec}/by_chapter/{s}?fields=segments&per_page=300")
        json.loads(texte)
        dest.parent.mkdir(parents=True, exist_ok=True)
        dest.write_text(texte, encoding="utf-8")
        time.sleep(0.3)
    d = json.loads(dest.read_text(encoding="utf-8"))
    assert d["pagination"]["next_page"] is None, f"{id_rec} sourate {s} : plusieurs pages"
    return d["audio_files"]


def main():
    for id_rec, (nom, dossier) in RECITATEURS.items():
        print(f"{nom}…")
        sourates = {}
        manquants = 0
        for s in range(1, 115):
            liste = []
            for f in sorted(versets(id_rec, s), key=lambda f: int(f["verse_key"].split(":")[1])):
                segs = [g for g in (f.get("segments") or []) if len(g) >= 4]
                if not segs:
                    manquants += 1
                mots = []
                for debut_mot, fin_mot, debut, fin in (g[:4] for g in segs):
                    m = [debut_mot + 1, int(debut), int(fin)]
                    if fin_mot - debut_mot > 1:
                        m.append(fin_mot)
                    mots.append(m)
                mots.sort(key=lambda m: m[1])
                liste.append([mots[0][1] if mots else 0, mots[-1][2] if mots else 0, mots])
            sourates[str(s)] = {"versets": liste}
        (SORTIE / f"minutage_{nom}.json").write_text(json.dumps({
            "recitateur": nom,
            "source_minutage": f"api.quran.com v4, recitations/{id_rec}/by_chapter (segments)",
            "url_modele": f"https://everyayah.com/data/{dossier}/{{SSS}}{{VVV}}.mp3",
            "sourates": sourates,
        }, ensure_ascii=False, separators=(",", ":")), encoding="utf-8")
        print(f"  {nom} : versets sans minutage = {manquants}")


if __name__ == "__main__":
    main()
