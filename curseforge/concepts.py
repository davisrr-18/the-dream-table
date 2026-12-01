"""Milestone 1 of 1.6.2: three shapes for the new table, as vanilla block models with their own 16x16 textures.

usage: python3 curseforge/concepts.py  (writes curseforge/concepts/ and sheet.png)
Throwaway: delete it once the chosen model is in the mod's assets.
"""
import json, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from render import render

OUT = Path(__file__).resolve().parent / "concepts"
TEXTURES = OUT / "assets/the_dream_table/textures/block/concept"
FONT = "/home/davisr/.local/share/fonts/JetBrainsMono/fonts/ttf/JetBrainsMonoNL-ExtraBold.ttf"


def hexes(*codes):
    return [tuple(bytes.fromhex(c)) + (255,) for c in codes]


def canvas(color):
    image = Image.new("RGBA", (16, 16), color)
    return image, ImageDraw.Draw(image)


def wood(codes, upright=False):
    """Planks 4 pixels tall: dark seam, grain in short runs, a light top edge."""
    seam, dark, mid, light = hexes(*codes)
    image, d = canvas(mid)
    rng = random.Random(codes[2])
    for row in range(4):
        y = row * 4
        d.line([0, y, 15, y], fill=light)
        d.line([0, y + 3, 15, y + 3], fill=seam)
        for line in (y + 1, y + 2):
            for _ in range(3):
                x = rng.randrange(16)
                d.line([x, line, x + rng.randrange(2, 5), line], fill=rng.choice((dark, dark, light)))
        d.point(((row * 7 + 3) % 16, y + 1), fill=seam)
    return image.transpose(Image.Transpose.ROTATE_90) if upright else image


def speckle(codes, bevel=True):
    dark, mid, light = hexes(*codes)
    image, d = canvas(mid)
    rng = random.Random(codes[1])
    for _ in range(46):
        d.point((rng.randrange(16), rng.randrange(16)), fill=rng.choice((dark, light)))
    if bevel:
        d.line([0, 0, 15, 0], fill=light)
        d.line([0, 15, 15, 15], fill=dark)
    return image


def blueprint():
    """A floor plan on grid paper: a house outline, rooms, a door arc and a dimension line."""
    paper, grid, ink, shine = hexes("1f5791", "2b6da7", "eaf4ff", "38befb")
    image, d = canvas(paper)
    for i in range(3, 16, 4):
        d.line([i, 0, i, 15], fill=grid)
        d.line([0, i, 15, i], fill=grid)
    d.rectangle([2, 2, 12, 11], outline=ink)
    d.line([7, 2, 7, 7], fill=ink)
    d.line([7, 7, 12, 7], fill=ink)
    d.line([4, 11, 5, 11], fill=paper)
    d.point([(4, 10), (5, 9), (6, 9)], fill=shine)
    d.rectangle([9, 4, 10, 5], fill=shine)
    d.line([2, 13, 12, 13], fill=shine)
    d.line([14, 2, 14, 11], fill=shine)
    for p in ((2, 14), (12, 14), (2, 12), (12, 12), (15, 2), (15, 11)):
        d.point(p, fill=shine)
    return image


def ruler():
    base, mark, light = hexes("d9a441", "6b4a16", "f6d47a")
    image, d = canvas(base)
    for y in range(16):
        if y % 4 == 0:
            d.line([0, y, 15, y], fill=light)
    for x in range(0, 16, 2):
        d.line([x, 0, x, 2 if x % 4 == 0 else 1], fill=mark)
    return image


def paper_end():
    edge, base, light = hexes("b7a98d", "ddd3c0", "f4ecdf")
    image, d = canvas(base)
    for inset, color in ((0, edge), (2, light), (4, edge), (6, light)):
        d.rectangle([inset, inset, 15 - inset, 15 - inset], outline=color)
    return image


def roll():
    edge, base, light, band = hexes("b7a98d", "ddd3c0", "f4ecdf", "2b6da7")
    image, d = canvas(base)
    d.line([0, 0, 15, 0], fill=light)
    d.line([0, 15, 15, 15], fill=edge)
    d.rectangle([6, 0, 8, 15], fill=band)
    return image


def glow():
    rim, base, core = hexes("38befb", "8ee0ff", "ffffff")
    image, d = canvas(rim)
    d.rectangle([2, 2, 13, 13], fill=base)
    d.rectangle([5, 5, 10, 10], fill=core)
    return image


def make_textures():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    for name, image in {
        "walnut": wood(("2e1b12", "4a2d1d", "5f3b25", "7a5033")),
        "walnut_upright": wood(("2e1b12", "4a2d1d", "5f3b25", "7a5033"), upright=True),
        "birch": wood(("7d6038", "a98a56", "c2a36c", "d9bd85")),
        "slate": speckle(("1b2130", "2a3244", "3d475e")),
        "lapis": speckle(("10296b", "1d46a8", "3f74d8")),
        "brass": speckle(("8a5f1c", "c99332", "f2cd70")),
        "blueprint": blueprint(), "ruler": ruler(), "paper_end": paper_end(), "roll": roll(), "glow": glow(),
    }.items():
        image.save(TEXTURES / f"{name}.png")


def uv_for(face, a, b):
    """Vanilla's position-based UV, slid back inside 0..16 for parts that stick out of the block."""
    from render import default_uv
    u1, v1, u2, v2 = default_uv(face, a, b)

    def inside(low, high):
        shift = -low if low < 0 else min(0, 16 - high)
        return low + shift, high + shift

    (u1, u2), (v1, v2) = inside(u1, u2), inside(v1, v2)
    return [round(n, 3) for n in (u1, v1, u2, v2)]


def box(a, b, tex, tilt=None, glows=False, uv=None, **per_face):
    """One element; `per_face` swaps the texture of a face, `uv` maps a face to its own rectangle."""
    element = {"from": list(a), "to": list(b), "faces": {}}
    for face in ("north", "east", "south", "west", "up", "down"):
        element["faces"][face] = {"uv": (uv or {}).get(face) or uv_for(face, a, b), "texture": "#" + per_face.get(face, tex)}
    if tilt:
        element["rotation"] = {"angle": tilt, "axis": "x", "origin": [8, 11, 8]}
    if glows:
        element["shade"] = False
    return element


def drafting():
    """A: a draughtsman's table. Two trestle sides, a tilted board with the plan, a brass ruler, a rolled plan below."""
    t = -22.5
    parts = []
    for x in (1.5, 12.5):
        parts += [box((x, 0, 1.5), (x + 2, 1.5, 14.5), "walnut"),
                  box((x + 0.25, 1.5, 3), (x + 1.75, 9.2, 5), "walnut_upright"),
                  box((x + 0.25, 1.5, 10.5), (x + 1.75, 12.2, 12.5), "walnut_upright")]
    parts += [
        box((3.5, 3, 3.5), (12.5, 4, 4.5), "walnut"),
        box((3.5, 3, 11), (12.5, 4, 12), "walnut"),
        box((3.5, 4, 5), (12.5, 4.6, 11), "birch"),
        box((3, 4.6, 6.4), (13, 6.8, 8.6), "roll", east="paper_end", west="paper_end",
            uv={f: [0, 0, 16, 16] for f in ("north", "south", "up", "down", "east", "west")}),
        box((0, 10.5, 1), (16, 12, 15), "walnut", tilt=t),
        box((1.5, 12, 3), (14.5, 12.3, 13.7), "blueprint", tilt=t, uv={"up": [0, 0, 16, 16]}),
        box((0, 12, 1), (16, 13.4, 2.2), "birch", tilt=t),
        box((0.6, 12.3, 5.2), (15.4, 12.75, 6.7), "ruler", tilt=t, uv={"up": [0, 0, 16, 6]}),
        box((0, 12.2, 4.8), (1.3, 13, 7.1), "brass", tilt=t),
        box((2.5, 12.3, 12.4), (4, 13.3, 13.9), "brass", tilt=t),
        box((12, 12.3, 12.4), (13.5, 13.3, 13.9), "brass", tilt=t),
    ]
    return parts


def workbench():
    """B: a low bench. Plan lying flat inside a lapis frame, four legs, a drawer, rolls and a small hologram block."""
    parts = [box((x, 0, z), (x + 3, 9, z + 3), "walnut_upright") for x in (0.5, 12.5) for z in (0.5, 12.5)]
    parts += [
        box((1.5, 2.5, 1.5), (14.5, 3.5, 14.5), "birch"),
        box((2.5, 3.5, 3), (13.5, 5.5, 5), "roll", east="paper_end", west="paper_end",
            uv={f: [0, 0, 16, 16] for f in ("north", "south", "up", "down", "east", "west")}),
        box((2, 6, 1), (14, 9, 15), "walnut"),
        box((5, 6.7, 0.6), (11, 8.4, 1), "birch"),
        box((7, 7.2, 0.2), (9, 7.9, 0.6), "brass"),
        box((0, 9, 0), (16, 11, 16), "birch"),
        box((0, 11, 0), (16, 12, 2), "lapis"), box((0, 11, 14), (16, 12, 16), "lapis"),
        box((0, 11, 2), (2, 12, 14), "lapis"), box((14, 11, 2), (16, 12, 14), "lapis"),
        box((2, 11, 2), (14, 11.2, 14), "blueprint", uv={"up": [0, 0, 16, 16]}),
    ]
    parts += [box((x, 12, z), (x + 2, 12.5, z + 2), "brass") for x in (0, 14) for z in (0, 14)]
    parts += [box((8.2, 12.4, 8.2), (11.2, 15.4, 11.2), "glow", glows=True)]
    return parts


def projector():
    """C: a projection table. Slate plinth, a glowing core between four ribs, a slate top with emitters at the corners."""
    parts = [
        box((1, 0, 1), (15, 2, 15), "slate"),
        box((3, 2, 3), (13, 3, 13), "brass"),
        box((5.5, 3, 5.5), (10.5, 9, 10.5), "glow", glows=True),
    ]
    parts += [box((x, 3, z), (x + 2, 9, z + 2), "walnut_upright") for x in (3.5, 10.5) for z in (3.5, 10.5)]
    parts += [
        box((3, 9, 3), (13, 10, 13), "brass"),
        box((0, 10, 0), (16, 12.5, 16), "slate"),
        box((1.5, 12.5, 1.5), (14.5, 12.8, 14.5), "blueprint", uv={"up": [0, 0, 16, 16]}),
        box((6.5, 12.8, 6.5), (9.5, 13.2, 9.5), "glow", glows=True),
    ]
    for x in (0, 13.5):
        for z in (0, 13.5):
            parts += [box((x, 12.5, z), (x + 2.5, 14, z + 2.5), "brass"),
                      box((x + 0.6, 14, z + 0.6), (x + 1.9, 16, z + 1.9), "glow", glows=True)]
    return parts


CONCEPTS = [("a_drafting", "A  Drafting table", drafting), ("b_workbench", "B  Plan workbench", workbench),
            ("c_projector", "C  Projection table", projector)]
NAMES = ("walnut", "walnut_upright", "birch", "slate", "lapis", "brass", "blueprint", "ruler", "paper_end", "roll", "glow")

if __name__ == "__main__":
    make_textures()
    size, head = 480, 56
    sheet = Image.new("RGB", (size * 3, head + size * 2), (28, 32, 42))
    draw, font = ImageDraw.Draw(sheet), ImageFont.truetype(FONT, 26)
    for column, (name, title, build) in enumerate(CONCEPTS):
        elements = build()
        for element in elements:
            angle = element.get("rotation", {}).get("angle", 0)
            assert angle in (-45, -22.5, 0, 22.5, 45), (name, angle)
            assert all(-16 <= n <= 32 for n in element["from"] + element["to"]), (name, element)
        used = {face["texture"][1:] for element in elements for face in element["faces"].values()}
        model = {"parent": "minecraft:block/block",
                 "textures": {"particle": "#walnut", **{n: f"the_dream_table:block/concept/{n}" for n in NAMES if n in used | {"walnut"}}},
                 "elements": elements}
        (OUT / f"{name}.json").write_text(json.dumps(model, indent="\t") + "\n")
        draw.text((column * size + 24, 14), title, font=font, fill=(244, 236, 223))
        # front-right as in the inventory, then the other front corner
        for row, yaw in enumerate((225, 135)):
            shot = render(model, size=size, yaw=yaw, scale=0.56, lift=0.5)
            sheet.paste(shot, (column * size, head + row * size), shot)
    sheet.save(OUT / "sheet.png")
    print(OUT / "sheet.png")
