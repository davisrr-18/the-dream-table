"""Milestone 1 of 1.6.2: the chosen shape (C, projection table) as a vanilla block model with animated textures.

usage: python3 curseforge/concepts.py  (writes curseforge/concepts/, preview.gif and preview.png)
Throwaway: delete it once the model is in the mod's assets.
"""
import json, math, random
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
from render import default_uv, render

OUT = Path(__file__).resolve().parent / "concepts"
TEXTURES = OUT / "assets/the_dream_table/textures/block/concept"
FONT = "/home/davisr/.local/share/fonts/JetBrainsMono/fonts/ttf/JetBrainsMonoNL-ExtraBold.ttf"
FRAMES, TICKS = 16, 2  # every animated texture loops in FRAMES * TICKS game ticks


def hexes(*codes):
    return [tuple(bytes.fromhex(c)) + (255,) for c in codes]


NAVY, BLUE, SKY, CYAN, ICE, WHITE = hexes("0b2a55", "1b4f8a", "2b6da7", "38befb", "8ee0ff", "ffffff")


def canvas(color=(0, 0, 0, 0)):
    image = Image.new("RGBA", (16, 16), color)
    return image, ImageDraw.Draw(image)


def speckle(codes, seed):
    dark, mid, light = hexes(*codes)
    image, d = canvas(mid)
    rng = random.Random(seed)
    for _ in range(46):
        d.point((rng.randrange(16), rng.randrange(16)), fill=rng.choice((dark, light)))
    d.line([0, 0, 15, 0], fill=light)
    d.line([0, 15, 15, 15], fill=dark)
    return image


def brass():
    dark, mid, light, shine = hexes("8a5f1c", "c99332", "f2cd70", "ffeeb8")
    image, d = canvas(mid)
    d.line([0, 0, 15, 0], fill=light)
    d.line([0, 15, 15, 15], fill=dark)
    for x in range(1, 16, 5):
        d.point((x, 1), fill=shine)
        d.point((x + 2, 14), fill=light)
    return image


def lapis():
    image = speckle(("10296b", "1d46a8", "3f74d8"), "lapis")
    ImageDraw.Draw(image).point([(3, 3), (11, 6), (6, 11)], fill=ICE)
    return image


def blueprint(frame):
    """The plan on the top: grid, a house outline, and a scan line that crosses it and lights the ink it touches."""
    image, d = canvas(NAVY)
    for i in range(1, 16, 3):
        d.line([i, 0, i, 15], fill=BLUE)
        d.line([0, i, 15, i], fill=BLUE)
    ink = Image.new("1", (16, 16))
    pen = ImageDraw.Draw(ink)
    pen.rectangle([2, 2, 13, 13], outline=1)
    pen.rectangle([5, 5, 10, 10], outline=1)
    for a, b in (((2, 2), (5, 5)), ((13, 2), (10, 5)), ((2, 13), (5, 10)), ((13, 13), (10, 10))):
        pen.line([a, b], fill=1)
    scan = frame * 16 // FRAMES
    for x in range(16):
        for y in range(16):
            near = (scan - y) % 16
            if ink.getpixel((x, y)):
                image.putpixel((x, y), WHITE if near < 2 else ICE if near < 5 else SKY)
            elif near == 0:
                image.putpixel((x, y), SKY)
    return image


def core(frame):
    """Energy rising in the pillar: bright bands that climb and sway."""
    image, _ = canvas()
    for x in range(16):
        for y in range(16):
            wave = math.sin((y + frame) * math.pi / 4 + 1.6 * math.sin(x * math.pi / 8))
            color = WHITE if wave > 0.75 else ICE if wave > 0.1 else CYAN if wave > -0.65 else SKY
            image.putpixel((x, y), color)
    return image


def rune(frame):
    """A slate rib with a cyan channel; a pulse climbs it. The channel repeats every pixel column pair of a face."""
    image = speckle(("141a28", "232b3d", "333f56"), "rune")
    pulse = 15 - frame * 16 // FRAMES
    for y in range(1, 15):
        near = abs(y - pulse)
        color = WHITE if near == 0 else ICE if near < 3 else SKY
        for x in range(4, 12):
            image.putpixel((x, y), color if 5 < x < 10 else BLUE)
    return image


def crystal(frame):
    image, d = canvas(CYAN)
    d.rectangle([0, 0, 15, 15], outline=SKY)
    glint = (frame * 32 // FRAMES) - 8
    for y in range(16):
        for x in range(16):
            near = x + y - glint * 2
            if 0 <= near < 6:
                image.putpixel((x, y), WHITE if 2 <= near < 4 else ICE)
    return image


def beam(frame):
    """Light going up from the lens to the hologram: cut-out columns with bright pieces that climb."""
    image, _ = canvas()
    for y in range(16):
        for x, phase in ((2, 0), (6, 5), (7, 11), (8, 3), (9, 13), (13, 8)):
            step = (y + frame + phase) % 8
            if x in (7, 8):
                image.putpixel((x, y), WHITE if step < 2 else ICE if step < 6 else CYAN)
            elif step < 3:
                image.putpixel((x, y), CYAN if step else ICE)
    return image


def cube(frame):
    """The hologram block: a bright frame, see-through faces and a line that sweeps them."""
    image, d = canvas()
    d.rectangle([0, 0, 15, 15], outline=ICE)
    d.rectangle([1, 1, 14, 14], outline=CYAN)
    for x, y in ((0, 0), (15, 0), (0, 15), (15, 15), (1, 1), (14, 1), (1, 14), (14, 14)):
        d.point((x, y), fill=WHITE)
    sweep = 15 - frame * 16 // FRAMES
    for x in range(2, 14):
        if (x + sweep) % 2 == 0:
            d.point((x, sweep), fill=ICE)
    d.rectangle([6, 6, 9, 9], outline=CYAN)
    return image


ANIMATED = {"blueprint": blueprint, "core": core, "rune": rune, "crystal": crystal, "beam": beam, "cube": cube}


def make_textures():
    TEXTURES.mkdir(parents=True, exist_ok=True)
    for old in TEXTURES.iterdir():
        old.unlink()
    still = {"slate": speckle(("1b2130", "2a3244", "3d475e"), "slate"), "brass": brass(), "lapis": lapis()}
    for name, image in still.items():
        image.save(TEXTURES / f"{name}.png")
    for name, draw in ANIMATED.items():
        strip = Image.new("RGBA", (16, 16 * FRAMES))
        for frame in range(FRAMES):
            strip.paste(draw(frame), (0, frame * 16))
        strip.save(TEXTURES / f"{name}.png")
        (TEXTURES / f"{name}.png.mcmeta").write_text(json.dumps({"animation": {"frametime": TICKS}}) + "\n")
    return list(still) + list(ANIMATED)


def box(a, b, tex, turned=0, glows=False, full=False, faces=("north", "east", "south", "west", "up", "down")):
    """One element. `turned` rotates it around its own vertical axis, `full` stretches the whole texture over each face."""
    element = {"from": list(a), "to": list(b), "faces": {}}
    for face in faces:
        u1, v1, u2, v2 = [0, 0, 16, 16] if full else default_uv(face, a, b)
        # slide parts that stick out of the block back inside the texture
        du = -min(u1, u2) if min(u1, u2) < 0 else min(0, 16 - max(u1, u2))
        dv = -min(v1, v2) if min(v1, v2) < 0 else min(0, 16 - max(v1, v2))
        element["faces"][face] = {"uv": [round(n, 3) for n in (u1 + du, v1 + dv, u2 + du, v2 + dv)], "texture": "#" + tex}
    if turned:
        element["rotation"] = {"angle": turned, "axis": "y", "origin": [(a[0] + b[0]) / 2, a[1], (a[2] + b[2]) / 2]}
    if glows:
        element["shade"] = False
    return element


def projector():
    sides = ("north", "east", "south", "west")
    # plinth with lapis inlays, brass step, the energy pillar and its four rune ribs
    parts = [box((1, 0, 1), (15, 2, 15), "slate"), box((3, 2, 3), (13, 3, 13), "brass"),
             box((6, 3, 6), (10, 9, 10), "core", glows=True), box((6, 3, 6), (10, 9, 10), "core", turned=45, glows=True)]
    for x, z in ((6, 0.7), (6, 15), (0.7, 6), (15, 6)):
        parts.append(box((x, 0.5, z), (x + (4 if z in (0.7, 15) else 0.3), 1.5, z + (0.3 if z in (0.7, 15) else 4)), "lapis"))
    for x in (3.25, 10.75):
        for z in (3.25, 10.75):
            parts.append(box((x, 3, z), (x + 2, 9, z + 2), "rune", full=True, faces=sides + ("up",)))
    # collar, slab with lapis band, brass rim, the plan and the lens
    parts += [box((3, 9, 3), (13, 10, 13), "brass"), box((0.5, 10, 0.5), (15.5, 12, 15.5), "slate"),
              box((4, 10.5, 0.25), (12, 11.5, 0.5), "lapis"), box((4, 10.5, 15.5), (12, 11.5, 15.75), "lapis"),
              box((0.25, 10.5, 4), (0.5, 11.5, 12), "lapis"), box((15.5, 10.5, 4), (15.75, 11.5, 12), "lapis"),
              box((0, 12, 0), (16, 13, 1.25), "brass"), box((0, 12, 14.75), (16, 13, 16), "brass"),
              box((0, 12, 1.25), (1.25, 13, 14.75), "brass"), box((14.75, 12, 1.25), (16, 13, 14.75), "brass"),
              box((1.25, 12, 1.25), (14.75, 12.5, 14.75), "blueprint", glows=True, full=True, faces=("up",)),
              box((6, 12.5, 6), (10, 13, 10), "brass"),
              box((7, 13, 7), (9, 13.5, 9), "crystal", glows=True, full=True)]
    # corner emitters, each with a crystal floating above it
    for x in (0, 13.5):
        for z in (0, 13.5):
            parts += [box((x, 13, z), (x + 2.5, 14, z + 2.5), "brass"),
                      box((x + 0.9, 15, z + 0.9), (x + 1.6, 15.8, z + 1.6), "crystal", turned=45, glows=True, full=True),
                      box((x + 0.35, 15.8, z + 0.35), (x + 2.15, 17.4, z + 2.15), "crystal", turned=45, glows=True, full=True),
                      box((x + 0.9, 17.4, z + 0.9), (x + 1.6, 18.6, z + 1.6), "crystal", turned=45, glows=True, full=True)]
    # the hologram: a stem of light and a see-through block turning corner-first above the lens
    for angle in (45, -45):
        parts.append(box((6, 13.5, 8), (10, 16.5, 8), "beam", turned=angle, glows=True, full=True, faces=("north", "south")))
    return parts


def idle():
    """The block hologram over the lens: shown only while the player has no build selected on this table."""
    return [box((5.5, 16.5, 5.5), (10.5, 21.5, 10.5), "cube", turned=45, glows=True, full=True),
            box((7.25, 18.25, 7.25), (8.75, 19.75, 8.75), "crystal", turned=45, glows=True, full=True)]


def example_build():
    """Stand-in for the farm miniature (not a real farm), at its width of 1.4 blocks and its height of 1.5 blocks."""
    size, left, floor = 4.4, -3, 24
    parts = []

    def block(x, y, z, tex):
        a = (left + x * size, floor + y * size, left + z * size)
        element = box(a, tuple(n + size for n in a), tex, full=True)
        parts.append(element)

    for x in range(5):
        for z in range(5):
            block(x, 0, z, "water" if x == 2 else "dirt")
            if x in (1, 3):
                for y in range(1, 3 if z % 2 else 2):
                    block(x, y, z, "leaves")
    block(0, 1, 0, "planks")
    block(4, 1, 4, "planks")
    return parts


EXAMPLE = {"dirt": "minecraft:block/dirt", "water": "minecraft:block/blue_wool", "leaves": "minecraft:block/lime_wool",
           "planks": "minecraft:block/oak_planks"}


def sparkles(image, frame):
    """Rough stand-in for the particles the block would spawn in game; the model itself does not draw these."""
    d = ImageDraw.Draw(image)
    rng = random.Random(7)
    for _ in range(14):
        x, start, phase = rng.randrange(90, image.width - 90), rng.randrange(110, 260), rng.randrange(FRAMES)
        age = (frame + phase) % FRAMES
        y = start - age * 5
        r = 3 if age < FRAMES // 2 else 2
        d.rectangle([x - r, y - r, x + r, y + r], fill=ICE[:3] if age % 4 else WHITE[:3])


if __name__ == "__main__":
    names = make_textures()
    body, hologram = projector(), idle()
    for element in body + hologram:
        assert element.get("rotation", {}).get("angle", 0) in (-45, -22.5, 0, 22.5, 45), element
        assert all(-16 <= n <= 32 for n in element["from"] + element["to"]), element
    textures = {"particle": "#slate", **{n: f"the_dream_table:block/concept/{n}" for n in names}}

    def model(elements, extra={}):
        return {"parent": "minecraft:block/block", "render_type": "minecraft:cutout",
                "textures": {**textures, **extra}, "elements": elements}

    for old in OUT.glob("*.json"):
        old.unlink()
    (OUT / "c_projector.json").write_text(json.dumps(model(body), indent="\t") + "\n")
    (OUT / "c_projector_idle.json").write_text(json.dumps(model(hologram), indent="\t") + "\n")
    states = (("No build selected", model(body + hologram)), ("Build selected (example)", model(body + example_build(), EXAMPLE)))
    size = 560
    font = ImageFont.truetype(FONT, 22)
    shots = []
    for frame in range(FRAMES):
        sheet = Image.new("RGB", (size * 2, size), (20, 23, 32))
        for column, (title, shown) in enumerate(states):
            view = Image.new("RGB", (size, size), (20, 23, 32))
            shot = render(shown, size=size, yaw=205, pitch=18, scale=0.36, lift=10.0, frame=frame)
            view.paste(shot, (0, 0), shot)
            sparkles(view, frame)
            ImageDraw.Draw(view).text((20, 16), title, font=font, fill=(244, 236, 223))
            sheet.paste(view, (column * size, 0))
        shots.append(sheet)
    shots[0].save(OUT / "preview.png")
    shots[0].save(OUT / "preview.gif", save_all=True, append_images=shots[1:], duration=TICKS * 50, loop=0)
    assert Image.open(OUT / "preview.gif").n_frames == FRAMES
    print(OUT / "preview.gif")
