"""Racines : page de Kazimirski (via l'index de l'Arabic Almanac) et sens du Wiktionnaire.

Kazimirski (1860, domaine public) est numérisé sur archive.org en 2 tomes.
L'Arabic Almanac numérote les pages des 2 tomes à la suite, avec un décalage
de 10 ; le tome 1 compte 1 393 pages imprimées. Dans les scans, feuillet =
page imprimée + 10 (vérifié sur les 2 tomes).

En ligne de commande : python pipeline/racines.py كتب  -> affiche le texte
des pages de Kazimirski où commence la racine (pour une vérification manuelle).
"""
import bisect
import gzip
import json
import re
import sys

from commun import SOURCES

DECALAGE_ALMANAC = 10
PAGES_TOME1 = 1393
DECALAGE_FEUILLET = 10
TOMES = {1: "dictionnairearab01bibeuoft", 2: "dictionnairearab02bibeuoft"}


def _cle_almanac(racine):
    """Graphie des racines dans l'Almanac : hamza écrite ا, ى -> ي."""
    return "".join("ا" if c in "أإآءؤئٱ" else ("ي" if c == "ى" else c) for c in racine if c != " ")


class Kazimirski:
    def __init__(self):
        js = (SOURCES / "almanac" / "mawrid-configs.js").read_text(encoding="utf-8")
        idx = {int(i): r for i, r in re.findall(r"all_indexes\['kz'\]\[(\d+)\]=\"([^\"]*)\"", js)}
        self.pages = sorted(p for p, r in idx.items() if r)
        self.premieres = [idx[p] for p in self.pages]
        self._textes = {}

    def page_almanac(self, racine):
        """Page (numérotation Almanac) où commence la racine."""
        cle = _cle_almanac(racine)
        i = bisect.bisect_right(self.premieres, cle) - 1
        # l'index n'est pas strictement trié partout : on recule si besoin
        while i > 0 and self.premieres[i] > cle:
            i -= 1
        return self.pages[max(i, 0)]

    def reference(self, racine):
        """(tome, page imprimée) dans Kazimirski."""
        p = self.page_almanac(racine) - DECALAGE_ALMANAC
        return (1, p) if p <= PAGES_TOME1 else (2, p - PAGES_TOME1)

    def _tome(self, tome):
        if tome not in self._textes:
            b = SOURCES / "kazimirski" / TOMES[tome]
            idx = json.load(gzip.open(str(b) + "_hocr_pageindex.json.gz", "rt", encoding="utf-8"))
            txt = gzip.open(str(b) + "_hocr_searchtext.txt.gz", "rt", encoding="utf-8").read()
            self._textes[tome] = (idx, txt)
        return self._textes[tome]

    def texte(self, racine, nb_pages=2):
        tome, page = self.reference(racine)
        idx, txt = self._tome(tome)
        morceaux = []
        for p in range(page, page + nb_pages):
            f = p + DECALAGE_FEUILLET
            if 0 <= f < len(idx):
                morceaux.append(f"[tome {tome}, page {p}]\n" + txt[idx[f][0]:idx[f][1]])
        return "\n".join(morceaux)

    def lien(self, racine):
        tome, page = self.reference(racine)
        return f"https://archive.org/details/{TOMES[tome]}/page/n{page + DECALAGE_FEUILLET}/mode/1up"


def charger_wiktionnaire():
    """{racine normalisée : {'sens': ..., 'biberstein': (tome, page) ou None, 'page': titre}}"""
    p = SOURCES / "wiktionnaire" / "racines.json"
    if not p.exists():
        return {}
    res = {}
    for e in json.loads(p.read_text(encoding="utf-8")):
        m = re.search(r"\|\s*\*\*\*\s*=\s*([^\n|]+)", e["texte_modele"])
        b = re.search(r"R:Biberstein\s*(\d)\|(\d+)", e["texte_modele"])
        if not m:
            continue
        sens = re.sub(r"\{\{[^}]*\}\}|\[\[|\]\]", "", m.group(1)).strip()
        res[_cle_almanac(e["racine"])] = {
            "sens": sens,
            "biberstein": (int(b.group(1)), int(b.group(2))) if b else None,
            "page": e["page"],
        }
    return res


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    k = Kazimirski()
    for r in sys.argv[1:]:
        print(f"=== {r} : {k.reference(r)} — {k.lien(r)}")
        print(k.texte(r))
