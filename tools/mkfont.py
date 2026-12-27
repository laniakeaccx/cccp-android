"""Cortex Command bitmap fonts (Data/Base.rte/GUIs/Skins/Menus/Font*.png) -> pixel-exact TTF.

Needs Pillow and fontTools, and an imported/build game checkout in cccp/.
Run from anywhere: python3 tools/mkfont.py
"""

from pathlib import Path

from PIL import Image, ImageDraw, ImageFont
from fontTools.fontBuilder import FontBuilder
from fontTools.pens.ttGlyphPen import TTGlyphPen

U = 100
ROOT = Path(__file__).resolve().parent.parent
SOURCE = ROOT / "cccp/Data/Base.rte/GUIs/Skins/Menus"
OUTPUT = ROOT / "app/src/main/res/font"


def build(src, out, name):
    im = Image.open(src).convert("RGBA")
    W, H = im.size
    key = im.getpixel((0, 0))
    rows = [y for y in range(H) if im.getpixel((0, y)) == key]
    pitch = rows[1] - rows[0]
    glyphs = {}
    code = 32
    ink = lambda x, y: (lambda p: p[3] > 128 and p[0] > 150 and p[1] > 90)(
        im.getpixel((x, y))
    )
    for y0 in rows:
        xs = [x for x in range(W) if im.getpixel((x, y0)) == key]
        for a, b in zip(xs, xs[1:]):
            if code < 127:
                glyphs[code] = (
                    [
                        (x - a - 1, y)
                        for y in range(min(pitch, H - y0))
                        for x in range(a + 1, b)
                        if ink(x, y0 + y)
                    ],
                    b - a - 1,
                )
            code += 1
    b0 = max(y for _, y in glyphs[ord("H")][0]) + 1
    ex = {
        0xB7: [".", "", "", "#"],
        0xD7: ["#.#", ".#.", "#.#"],
        0x2026: ["#.#.#"],
        0x2013: ["####", "", ""],
        0x2014: ["######", "", ""],
    }
    top_of = {0xB7: 4, 0xD7: 4, 0x2026: 1, 0x2013: 3, 0x2014: 3}
    ex[0xB7] = ["##", "##"]
    for c, art in ex.items():
        px = [
            (x, b0 - top_of[c] - (1 if c == 0xB7 else 0) + j)
            for j, r in enumerate(art)
            for x, ch in enumerate(r)
            if ch == "#"
        ]
        glyphs[c] = (px, max(len(r) for r in art) + 2)
    base = max(y for _, y in glyphs[ord("H")][0]) + 1
    top = min(y for _, y in glyphs[ord("H")][0])
    desc = max(max((y for _, y in g[0]), default=0) for g in glyphs.values()) + 1 - base
    order = [".notdef"] + ["c%d" % c for c in glyphs]
    pens = {".notdef": TTGlyphPen(None).glyph()}
    metrics = {".notdef": (5 * U, 0)}
    for c, (px, w) in glyphs.items():
        p = TTGlyphPen(None)
        for x, y in px:
            l, t = x * U, (base - y) * U
            p.moveTo((l, t - U))
            p.lineTo((l, t))
            p.lineTo((l + U, t))
            p.lineTo((l + U, t - U))
            p.closePath()
        pens["c%d" % c] = p.glyph()
        adv = 4 if c == 32 else max((x for x, _ in px), default=w - 2) + 2
        metrics["c%d" % c] = (adv * U, min((x for x, _ in px), default=0) * U)
    em = pitch - 1
    fb = FontBuilder(em * U, isTTF=True)
    fb.setupGlyphOrder(order)
    fb.setupCharacterMap({c: "c%d" % c for c in glyphs})
    fb.setupGlyf(pens)
    fb.setupHorizontalMetrics(metrics)
    asc = (base - top + 1) * U
    d = max(desc, 1) * U
    fb.setupHorizontalHeader(ascent=asc, descent=-d)
    fb.setupOS2(sTypoAscender=asc, sTypoDescender=-d, usWinAscent=asc, usWinDescent=d)
    fb.setupNameTable({"familyName": name, "styleName": "Regular"})
    fb.setupPost()
    fb.save(out)
    print(name, "em px", em, "cap", base - top, "desc", desc, "glyphs", len(glyphs))


def preview():
    out = Path("/tmp/cccp-font-preview.png")
    image = Image.new("RGB", (900, 200), (12, 20, 39))
    draw = ImageDraw.Draw(image)
    for i, (font, size) in enumerate([("cc_large", 48), ("cc_small", 36)]):
        draw.text(
            (10, 10 + i * 90),
            "Settings  Resolution 1714 x 771 (Default)\nThe quick brown fox, 8 GB · Mali-G710",
            font=ImageFont.truetype(str(OUTPUT / f"{font}.ttf"), size),
            fill=(252, 209, 19),
        )
    image.save(out)
    print("preview:", out)


if __name__ == "__main__":
    OUTPUT.mkdir(parents=True, exist_ok=True)
    build(SOURCE / "FontLarge.png", OUTPUT / "cc_large.ttf", "CC Large")
    build(SOURCE / "FontSmall.png", OUTPUT / "cc_small.ttf", "CC Small")
    preview()
