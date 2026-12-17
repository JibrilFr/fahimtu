"""Turns « فهم » (Amiri Bold) into a vector path centered in a 108 dp Android icon.

Usage: python pipeline/logo_icon.py sources/polices/Amiri-Bold.ttf output.json
The font (OFL license) can be downloaded from https://github.com/google/fonts/raw/main/ofl/amiri/Amiri-Bold.ttf
The path ("d") goes into appli/app/src/main/res/drawable/ic_launcher_premier_plan.xml and ic_launcher_monochrome.xml.
Dependencies: fonttools, uharfbuzz.
"""

import json
import sys

import uharfbuzz as hb
from fontTools.pens.boundsPen import BoundsPen
from fontTools.pens.svgPathPen import SVGPathPen
from fontTools.pens.transformPen import TransformPen
from fontTools.ttLib import TTFont

font_path, output_path = sys.argv[1], sys.argv[2]
text = "فهم"
with open(font_path, "rb") as f:
    data = f.read()
face = hb.Face(data)
font = hb.Font(face)
buf = hb.Buffer()
buf.add_str(text)
buf.guess_segment_properties()
hb.shape(font, buf, {})
tt = TTFont(font_path)
glyph_set = tt.getGlyphSet()
upem = tt["head"].unitsPerEm
glyph_names = tt.getGlyphOrder()
x = 0
placed = []
for info, pos in zip(buf.glyph_infos, buf.glyph_positions, strict=True):
    placed.append((glyph_names[info.codepoint], x + pos.x_offset, pos.y_offset))
    x += pos.x_advance
# ink bounding box
bounds_pen = BoundsPen(glyph_set)
for name, dx, dy in placed:
    glyph_set[name].draw(TransformPen(bounds_pen, (1, 0, 0, 1, dx, dy)))
x0, y0, x1, y1 = bounds_pen.bounds
# validated size: 76 px in a 132 px mockup, where the visible part of the icon = 72 dp
size_dp = 76 * 72 / 132
scale = size_dp / upem
cx, cy = 54, 54 + 1.0  # icon center, ink very slightly lowered (optical correction)
tx = cx - (x0 + x1) / 2 * scale
ty = cy + (y0 + y1) / 2 * scale
pen = SVGPathPen(glyph_set, ntos=lambda v: f"{v:.2f}".rstrip("0").rstrip("."))
for name, dx, dy in placed:
    glyph_set[name].draw(TransformPen(pen, (scale, 0, 0, -scale, tx + dx * scale, ty - dy * scale)))
d = pen.getCommands()
width, height = (x1 - x0) * scale, (y1 - y0) * scale
corners = [((tx + X * scale) - 54, (ty - Y * scale) - 54) for X in (x0, x1) for Y in (y0, y1)]
max_radius = max((a * a + b * b) ** 0.5 for a, b in corners)
with open(output_path, "w") as f:
    # The output keys stay as they were (French): the file is read by hand when updating the icon.
    json.dump(
        {"d": d, "largeur": width, "hauteur": height, "rayon_max": max_radius, "glyphes": [p[0] for p in placed]}, f
    )
print(
    f"largeur {width:.1f} dp, hauteur {height:.1f} dp, coin le plus loin {max_radius:.1f} dp du centre (zone sûre : 33)"
)
