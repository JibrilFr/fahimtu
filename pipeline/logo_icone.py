"""Transforme « فهم » (Amiri Bold) en tracé vectoriel centré dans une icône Android de 108 dp.

Usage : python pipeline/logo_icone.py sources/polices/Amiri-Bold.ttf sortie.json
La police (licence OFL) se télécharge depuis https://github.com/google/fonts/raw/main/ofl/amiri/Amiri-Bold.ttf
Le tracé (« d ») va dans appli/app/src/main/res/drawable/ic_launcher_premier_plan.xml et ic_launcher_monochrome.xml.
Dépendances : fonttools, uharfbuzz.
"""
import sys, json, uharfbuzz as hb
from fontTools.ttLib import TTFont
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.pens.boundsPen import BoundsPen

police, sortie = sys.argv[1], sys.argv[2]
texte = "فهم"
data = open(police, "rb").read()
face = hb.Face(data); font = hb.Font(face)
buf = hb.Buffer(); buf.add_str(texte); buf.guess_segment_properties()
hb.shape(font, buf, {})
tt = TTFont(police); gs = tt.getGlyphSet(); upem = tt["head"].unitsPerEm
noms = tt.getGlyphOrder()
x = 0; places = []
for info, pos in zip(buf.glyph_infos, buf.glyph_positions):
    places.append((noms[info.codepoint], x + pos.x_offset, pos.y_offset)); x += pos.x_advance
# boîte de l'encre
bp = BoundsPen(gs)
for n, dx, dy in places:
    gs[n].draw(TransformPen(bp, (1, 0, 0, 1, dx, dy)))
x0, y0, x1, y1 = bp.bounds
# taille validée : 76 px dans une maquette de 132 px, dont la partie visible de l'icône = 72 dp
taille_dp = 76 * 72 / 132
s = taille_dp / upem
cx, cy = 54, 54 + 1.0   # centre de l'icône, encre très légèrement abaissée (correction optique)
tx = cx - (x0 + x1) / 2 * s
ty = cy + (y0 + y1) / 2 * s
pen = SVGPathPen(gs, ntos=lambda v: ("%.2f" % v).rstrip("0").rstrip("."))
for n, dx, dy in places:
    gs[n].draw(TransformPen(pen, (s, 0, 0, -s, tx + dx * s, ty - dy * s)))
d = pen.getCommands()
l, h = (x1 - x0) * s, (y1 - y0) * s
coins = [((tx + X * s) - 54, (ty - Y * s) - 54) for X in (x0, x1) for Y in (y0, y1)]
r = max((a * a + b * b) ** 0.5 for a, b in coins)
json.dump({"d": d, "largeur": l, "hauteur": h, "rayon_max": r, "glyphes": [p[0] for p in places]}, open(sortie, "w"))
print("largeur %.1f dp, hauteur %.1f dp, coin le plus loin %.1f dp du centre (zone sûre : 33)" % (l, h, r))
