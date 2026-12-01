"""Draws a vanilla block model JSON as the inventory does (orthographic, rotation [30, yaw, 0]) with world face shading.

usage: python3 curseforge/render.py [model.json] [-o out.png] [--size 512] [--yaw 225] [--check]
"""
import argparse, io, json, math, sys, zipfile
from functools import lru_cache
from pathlib import Path
from PIL import Image

_PARENT = Path(__file__).resolve().parent.parent
_MARKER = Path("common/src/main/resources/assets/the_dream_table/textures/block/dream_table")
ROOT = _PARENT if (_PARENT / _MARKER).is_dir() else _PARENT / "v1.21.1"
MODEL = ROOT / "common/src/main/resources/assets/the_dream_table/models/block/dream_table.json"
ASSETS = ROOT / "common/src/main/resources/assets"
GAME_JAR = Path.home() / ".gradle/caches/fabric-loom/1.21.1/minecraft-client.jar"
SHADE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}
NORMALS = {"up": (0, 1, 0), "down": (0, -1, 0), "north": (0, 0, -1), "south": (0, 0, 1), "east": (1, 0, 0), "west": (-1, 0, 0)}


@lru_cache(maxsize=None)
def texture(name, frame=0):
    space, path = name.split(":") if ":" in name else ("minecraft", name)
    if space == "minecraft":
        with zipfile.ZipFile(GAME_JAR) as jar:
            image = Image.open(io.BytesIO(jar.read(f"assets/minecraft/textures/{path}.png"))).convert("RGBA")
    else:
        image = Image.open(ASSETS / space / "textures" / f"{path}.png").convert("RGBA")
    # animated textures are a vertical strip of square frames
    top = frame % max(1, image.height // image.width) * image.width
    return image.crop((0, top, image.width, top + image.width)) if image.height > image.width else image


def corners(face, a, b):
    """Top-left, top-right and bottom-left of a face, seen from outside."""
    (x1, y1, z1), (x2, y2, z2) = a, b
    return {
        "north": ((x2, y2, z1), (x1, y2, z1), (x2, y1, z1)),
        "south": ((x1, y2, z2), (x2, y2, z2), (x1, y1, z2)),
        "west": ((x1, y2, z1), (x1, y2, z2), (x1, y1, z1)),
        "east": ((x2, y2, z2), (x2, y2, z1), (x2, y1, z2)),
        "up": ((x1, y2, z1), (x2, y2, z1), (x1, y2, z2)),
        "down": ((x1, y1, z2), (x2, y1, z2), (x1, y1, z1)),
    }[face]


def default_uv(face, a, b):
    (x1, y1, z1), (x2, y2, z2) = a, b
    return {
        "north": (16 - x2, 16 - y2, 16 - x1, 16 - y1),
        "south": (x1, 16 - y2, x2, 16 - y1),
        "west": (z1, 16 - y2, z2, 16 - y1),
        "east": (16 - z2, 16 - y2, 16 - z1, 16 - y1),
        "up": (x1, z1, x2, z2),
        "down": (x1, 16 - z2, x2, 16 - z1),
    }[face]


def turn(point, axis, degrees):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    x, y, z = point
    if axis == "x":
        return x, y * c - z * s, y * s + z * c
    if axis == "y":
        return x * c + z * s, y, -x * s + z * c
    return x * c - y * s, x * s + y * c, z


def faces(model):
    """Every face as (three corners in model space, normal, texture, uv, uv rotation, glows)."""
    textures = model["textures"]

    def resolve(ref):
        while ref.startswith("#"):
            ref = textures[ref[1:]]
        return ref

    for element in model["elements"]:
        a, b = element["from"], element["to"]
        spin = element.get("rotation")

        def place(p):
            if not spin:
                return p
            origin = spin["origin"]
            moved = turn([p[i] - origin[i] for i in range(3)], spin["axis"], spin["angle"])
            return tuple(moved[i] + origin[i] for i in range(3))

        for name, face in element["faces"].items():
            normal = turn(NORMALS[name], spin["axis"], spin["angle"]) if spin else NORMALS[name]
            yield ([place(p) for p in corners(name, a, b)], normal, resolve(face["texture"]),
                   face.get("uv") or default_uv(name, a, b), face.get("rotation", 0), element.get("shade", True) is False)


def render(model, size=512, yaw=225, pitch=30, scale=0.625, lift=0.0, supersample=2, frame=0):
    """RGBA image. `scale` is how much of the canvas one block edge takes, `lift` moves the view up in model units."""
    big = size * supersample
    unit = big * scale / 16

    def view(v):
        return turn(turn(v, "y", yaw), "x", pitch)

    def project(p):
        x, y, z = view((p[0] - 8, p[1] - 8 - lift, p[2] - 8))
        return big / 2 + x * unit, big / 2 - y * unit, z

    image = Image.new("RGBA", (big, big))
    out = image.load()
    depth = [-math.inf] * (big * big)
    for points, normal, name, uv, rotation, glows in faces(model):
        if view(normal)[2] <= 1e-6:
            continue
        tex = texture(name, frame)
        pixels = tex.load()
        light = 1.0 if glows else SHADE[max(NORMALS, key=lambda n: sum(i * j for i, j in zip(NORMALS[n], normal)))]
        p0, p1, p2 = map(project, points)
        ax, ay, bx, by = p1[0] - p0[0], p1[1] - p0[1], p2[0] - p0[0], p2[1] - p0[1]
        det = ax * by - ay * bx
        if abs(det) < 1e-9:
            continue
        xs = (p0[0], p1[0], p2[0], p1[0] + bx)
        ys = (p0[1], p1[1], p2[1], p1[1] + by)
        for py in range(max(0, int(min(ys))), min(big, int(max(ys)) + 1)):
            for px in range(max(0, int(min(xs))), min(big, int(max(xs)) + 1)):
                dx, dy = px + 0.5 - p0[0], py + 0.5 - p0[1]
                s, t = (dx * by - dy * bx) / det, (dy * ax - dx * ay) / det
                if not (0 <= s < 1 and 0 <= t < 1):
                    continue
                z = p0[2] + s * (p1[2] - p0[2]) + t * (p2[2] - p0[2])
                if z <= depth[py * big + px]:
                    continue
                u, v = {0: (s, t), 90: (t, 1 - s), 180: (1 - s, 1 - t), 270: (1 - t, s)}[rotation]
                tx = int((uv[0] + u * (uv[2] - uv[0])) / 16 * tex.width)
                ty = int((uv[1] + v * (uv[3] - uv[1])) / 16 * tex.height)
                r, g, b, alpha = pixels[min(max(tx, 0), tex.width - 1), min(max(ty, 0), tex.height - 1)]
                if alpha < 26:
                    continue
                depth[py * big + px] = z
                out[px, py] = (int(r * light), int(g * light), int(b * light), 255)
    return image.resize((size, size), Image.LANCZOS)


def check():
    """Self-check: a cube shows north on the right, east on the left and up on top, each with its own shade."""
    cube = {"textures": {"t": "minecraft:block/white_concrete"},
            "elements": [{"from": [0, 0, 0], "to": [16, 16, 16], "faces": {n: {"texture": "#t"} for n in NORMALS}}]}
    image = render(cube, size=100, supersample=1)
    right, left, top = (image.getpixel(p)[0] for p in ((68, 60), (32, 60), (50, 28)))
    assert top > right > left > 0, (top, right, left)
    assert image.getpixel((2, 2))[3] == 0


if __name__ == "__main__":
    args = argparse.ArgumentParser()
    args.add_argument("model", nargs="?", default=MODEL, type=Path)
    args.add_argument("-o", "--out", default="table.png")
    args.add_argument("--size", default=512, type=int)
    args.add_argument("--yaw", default=225, type=float)
    args.add_argument("--check", action="store_true")
    options = args.parse_args()
    if options.check:
        check()
        sys.exit(print("render check ok"))
    render(json.loads(options.model.read_text()), options.size, options.yaw).save(options.out)
