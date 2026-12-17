"""Roots: Kazimirski page (through the Arabic Almanac index) and Wiktionary meaning.

Kazimirski (1860, public domain) is digitized on archive.org in 2 volumes.
The Arabic Almanac numbers the pages of both volumes in sequence, with an offset
of 10; volume 1 has 1,393 printed pages. In the scans, leaf =
printed page + 10 (checked on both volumes).

Command line: python pipeline/roots.py كتب  -> prints the text of the
Kazimirski pages where the root starts (for a manual check).
"""

import bisect
import gzip
import json
import re
import sys

from common import SOURCES

ALMANAC_OFFSET = 10
VOLUME1_PAGES = 1393
LEAF_OFFSET = 10
VOLUMES = {1: "dictionnairearab01bibeuoft", 2: "dictionnairearab02bibeuoft"}


def almanac_key(root):
    """Spelling of roots in the Almanac: hamza written ا, ى -> ي."""
    return "".join("ا" if c in "أإآءؤئٱ" else ("ي" if c == "ى" else c) for c in root if c != " ")


class Kazimirski:
    def __init__(self):
        js = (SOURCES / "almanac" / "mawrid-configs.js").read_text(encoding="utf-8")
        idx = {int(i): r for i, r in re.findall(r"all_indexes\['kz'\]\[(\d+)\]=\"([^\"]*)\"", js)}
        self.pages = sorted(p for p, r in idx.items() if r)
        self.first_roots = [idx[p] for p in self.pages]
        self._texts = {}

    def almanac_page(self, root):
        """Page (Almanac numbering) where the root starts."""
        key = almanac_key(root)
        i = bisect.bisect_right(self.first_roots, key) - 1
        # the index is not strictly sorted everywhere: step back if needed
        while i > 0 and self.first_roots[i] > key:
            i -= 1
        return self.pages[max(i, 0)]

    def reference(self, root):
        """(volume, printed page) in Kazimirski."""
        p = self.almanac_page(root) - ALMANAC_OFFSET
        return (1, p) if p <= VOLUME1_PAGES else (2, p - VOLUME1_PAGES)

    def _volume(self, volume):
        if volume not in self._texts:
            b = SOURCES / "kazimirski" / VOLUMES[volume]
            idx = json.load(gzip.open(str(b) + "_hocr_pageindex.json.gz", "rt", encoding="utf-8"))
            txt = gzip.open(str(b) + "_hocr_searchtext.txt.gz", "rt", encoding="utf-8").read()
            self._texts[volume] = (idx, txt)
        return self._texts[volume]

    def text(self, root, page_count=2):
        volume, page = self.reference(root)
        idx, txt = self._volume(volume)
        parts = []
        for p in range(page, page + page_count):
            f = p + LEAF_OFFSET
            if 0 <= f < len(idx):
                parts.append(f"[tome {volume}, page {p}]\n" + txt[idx[f][0] : idx[f][1]])
        return "\n".join(parts)

    def link(self, root):
        volume, page = self.reference(root)
        return f"https://archive.org/details/{VOLUMES[volume]}/page/n{page + LEAF_OFFSET}/mode/1up"


def load_wiktionary():
    """{normalized root: {'meaning': ..., 'biberstein': (volume, page) or None, 'page': title}}"""
    p = SOURCES / "wiktionnaire" / "racines.json"
    if not p.exists():
        return {}
    res = {}
    for e in json.loads(p.read_text(encoding="utf-8")):
        m = re.search(r"\|\s*\*\*\*\s*=\s*([^\n|]+)", e["texte_modele"])
        b = re.search(r"R:Biberstein\s*(\d)\|(\d+)", e["texte_modele"])
        if not m:
            continue
        meaning = re.sub(r"\{\{[^}]*\}\}|\[\[|\]\]", "", m.group(1)).strip()
        res[almanac_key(e["racine"])] = {
            "meaning": meaning,
            "biberstein": (int(b.group(1)), int(b.group(2))) if b else None,
            "page": e["page"],
        }
    return res


if __name__ == "__main__":
    if hasattr(sys.stdout, "reconfigure"):
        sys.stdout.reconfigure(encoding="utf-8")
    k = Kazimirski()
    for r in sys.argv[1:]:
        print(f"=== {r} : {k.reference(r)} — {k.link(r)}")
        print(k.text(r))
